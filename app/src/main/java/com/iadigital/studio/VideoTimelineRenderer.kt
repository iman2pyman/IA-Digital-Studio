package com.iadigital.studio

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import java.nio.ByteBuffer

/**
 * Stream-copy timeline renderer. It intentionally accepts only clips with compatible
 * encoded track formats; it does not silently re-encode or degrade source quality.
 */
internal object VideoTimelineRenderer {

    private data class SourceInfo(
        val durationUs: Long,
        val rotation: Int,
        val videoTrack: Int,
        val audioTrack: Int?,
        val videoFormat: MediaFormat,
        val audioFormat: MediaFormat?,
        val maxInputSize: Int
    )

    fun render(context: Context, project: VideoTimelineProject): Result<Uri> {
        if (project.clips.isEmpty()) return Result.failure(IllegalArgumentException("Timeline is empty"))
        val resolver = context.contentResolver
        val sources = mutableListOf<SourceInfo>()
        var outputUri: Uri? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var outputCommitted = false
        try {
            project.clips.forEach { clip ->
                val info = inspectSource(context, clip.uri)
                require(clip.startFraction in 0f..1f && clip.endFraction in 0f..1f && clip.endFraction > clip.startFraction)
                sources += info
            }

            val referenceVideo = sources.first().videoFormat
            val referenceVideoSignature = formatSignature(referenceVideo)
            require(sources.all { formatSignature(it.videoFormat) == referenceVideoSignature }) {
                "Video codec or dimensions differ. Use clips exported with matching video settings."
            }
            val rotations = sources.map { it.rotation }.distinct()
            require(rotations.size == 1) { "Clip orientations differ. Rotate clips to the same orientation before combining." }

            val audioCandidates = project.clips.indices
                .filter { !project.clips[it].muted }
                .mapNotNull { sources[it].audioFormat }
            val referenceAudio = audioCandidates.firstOrNull()
            if (referenceAudio != null) {
                val signature = formatSignature(referenceAudio)
                require(audioCandidates.all { formatSignature(it) == signature }) {
                    "Audio formats differ. Mute incompatible clips or normalize their audio first."
                }
            }

            val maxInputSize = sources.maxOf { it.maxInputSize }.coerceAtLeast(256 * 1024)
            require(maxInputSize <= 128 * 1024 * 1024) {
                "A source reports an unusually large media sample buffer; export the clip with standard settings first."
            }
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, "IA_Studio_Timeline_${System.currentTimeMillis()}.mp4")
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put("relative_path", "Movies/IA Digital Studio")
                    put("is_pending", 1)
                }
            }
            val destinationUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Unable to create output video")
            outputUri = destinationUri
            val output = resolver.openFileDescriptor(destinationUri, "w")
                ?: error("Unable to open output video")
            output.use { descriptor ->
                val activeMuxer = MediaMuxer(descriptor.fileDescriptor, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                muxer = activeMuxer
                try {
                val videoOutputTrack = activeMuxer.addTrack(referenceVideo)
                val audioOutputTrack = referenceAudio?.let { activeMuxer.addTrack(it) }
                val rotation = rotations.first()
                if (rotation in setOf(0, 90, 180, 270)) activeMuxer.setOrientationHint(rotation)
                activeMuxer.start()
                muxerStarted = true

                var timelineOffsetUs = 0L
                val lastPresentationTimeUs = mutableMapOf<Int, Long>()
                var writtenVideoSamples = 0L
                project.clips.forEachIndexed { index, clip ->
                    val source = sources[index]
                    val requestedStartUs = (source.durationUs * clip.startFraction).toLong().coerceAtLeast(0L)
                    val endUs = (source.durationUs * clip.endFraction).toLong().coerceAtMost(source.durationUs)
                    require(endUs > requestedStartUs) { "A clip has an empty trim range" }
                    val seekProbe = MediaExtractor()
                    val effectiveStartUs = try {
                        seekProbe.setDataSource(context, clip.uri, null)
                        seekProbe.selectTrack(source.videoTrack)
                        seekProbe.seekTo(requestedStartUs, MediaExtractor.SEEK_TO_NEXT_SYNC)
                        seekProbe.sampleTime.takeIf { it >= requestedStartUs && it < endUs }
                            ?: error("No keyframe found inside the selected trim range")
                    } finally {
                        seekProbe.release()
                    }
                    val extractor = MediaExtractor()
                    try {
                        extractor.setDataSource(context, clip.uri, null)
                        val selected = mutableMapOf<Int, Int>()
                        for (track in 0 until extractor.trackCount) {
                            val format = extractor.getTrackFormat(track)
                            when {
                                track == source.videoTrack -> {
                                    require(formatSignature(format) == referenceVideoSignature)
                                    extractor.selectTrack(track)
                                    selected[track] = videoOutputTrack
                                }
                                track == source.audioTrack && !clip.muted && audioOutputTrack != null -> {
                                    val expected = referenceAudio ?: continue
                                    require(formatSignature(format) == formatSignature(expected))
                                    extractor.selectTrack(track)
                                    selected[track] = audioOutputTrack
                                }
                            }
                        }
                        require(selected.values.contains(videoOutputTrack)) { "A source video track is missing" }
                        // Start at the requested point so the extractor can expose audio
                        // samples before the next video keyframe; track gates below keep
                        // video keyframe-safe and audio aligned to the requested in-point.
                        extractor.seekTo(requestedStartUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                        val buffer = ByteBuffer.allocate(maxInputSize)
                        val info = MediaCodec.BufferInfo()
                        while (true) {
                            val sourceTrack = extractor.sampleTrackIndex
                            if (sourceTrack < 0) break
                            val sampleTime = extractor.sampleTime
                            if (sampleTime >= endUs) break
                            val outputTrack = selected[sourceTrack]
                            // Video begins at the next usable sync frame; audio must respect the user's requested in-point.
                            val trackStartUs = if (outputTrack == videoOutputTrack) effectiveStartUs else requestedStartUs
                            if (outputTrack != null && sampleTime >= trackStartUs) {
                                buffer.clear()
                                val size = extractor.readSampleData(buffer, 0)
                                if (size < 0) break
                                require(size <= buffer.capacity()) { "A source sample exceeds its declared input buffer size" }
                                buffer.position(0)
                                buffer.limit(size)
                                val outputTimeUs = timelineOffsetUs + (sampleTime - requestedStartUs)
                                val previousTimeUs = lastPresentationTimeUs[outputTrack]
                                require(previousTimeUs == null || outputTimeUs > previousTimeUs) {
                                    "A source track contains non-monotonic timestamps; choose a different clip or export it again."
                                }
                                info.set(0, size, outputTimeUs, extractorSampleToCodecFlags(extractor.sampleFlags))
                                activeMuxer.writeSampleData(outputTrack, buffer, info)
                                lastPresentationTimeUs[outputTrack] = outputTimeUs
                                if (outputTrack == videoOutputTrack) writtenVideoSamples++
                            }
                            extractor.advance()
                        }
                    } finally {
                        extractor.release()
                    }
                    timelineOffsetUs += endUs - requestedStartUs
                }
                require(writtenVideoSamples > 0L) { "No video samples were written to the timeline output" }
                activeMuxer.stop()
                muxerStarted = false
                } finally {
                    if (muxerStarted) runCatching { activeMuxer.stop() }
                    muxerStarted = false
                    runCatching { activeMuxer.release() }
                    muxer = null
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val completed = ContentValues().apply { put("is_pending", 0) }
                resolver.update(destinationUri, completed, null, null)
            }
            outputCommitted = true
            return Result.success(destinationUri)
        } catch (error: Exception) {
            return Result.failure(error)
        } finally {
            if (muxerStarted) runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
            sources.clear()
            val cleanupUri = outputUri
            if (!outputCommitted && cleanupUri != null) {
                runCatching { resolver.delete(cleanupUri, null, null) }
            }
        }
    }


    /**
     * MediaExtractor and MediaCodec have different flag contracts.
     * Encrypted samples cannot be copied without a decryption pipeline.
     */
    private fun extractorSampleToCodecFlags(sampleFlags: Int): Int {
        check(sampleFlags and MediaExtractor.SAMPLE_FLAG_ENCRYPTED == 0) {
            "Encrypted media samples cannot be copied without decryption."
        }
        var codecFlags = 0
        if (sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) {
            codecFlags = codecFlags or MediaCodec.BUFFER_FLAG_KEY_FRAME
        }
        if (sampleFlags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME != 0) {
            codecFlags = codecFlags or MediaCodec.BUFFER_FLAG_PARTIAL_FRAME
        }
        return codecFlags
    }

    private fun inspectSource(context: Context, uri: Uri): SourceInfo {
        val retriever = MediaMetadataRetriever()
        val extractor = MediaExtractor()
        try {
            retriever.setDataSource(context, uri)
            val durationUs = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) * 1000L
            require(durationUs > 0L) { "Unable to read clip duration" }
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            extractor.setDataSource(context, uri, null)
            var videoTrack = -1
            var audioTrack: Int? = null
            var videoFormat: MediaFormat? = null
            var audioFormat: MediaFormat? = null
            var maxInput = 4 * 1024 * 1024
            for (index in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(index)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                when {
                    mime.startsWith("video/") && videoTrack < 0 -> {
                        videoTrack = index
                        videoFormat = format
                    }
                    mime.startsWith("audio/") && audioTrack == null -> {
                        audioTrack = index
                        audioFormat = format
                    }
                }
                if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                    maxInput = maxOf(maxInput, format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE))
                }
            }
            require(videoTrack >= 0 && videoFormat != null) { "A clip has no video track" }
            return SourceInfo(durationUs, rotation, videoTrack, audioTrack, videoFormat!!, audioFormat, maxInput)
        } finally {
            extractor.release()
            retriever.release()
        }
    }

    private fun formatSignature(format: MediaFormat): List<String> {
        val keys = listOf(
            MediaFormat.KEY_MIME,
            MediaFormat.KEY_WIDTH,
            MediaFormat.KEY_HEIGHT,
            MediaFormat.KEY_FRAME_RATE,
            MediaFormat.KEY_PROFILE,
            MediaFormat.KEY_LEVEL,
            MediaFormat.KEY_SAMPLE_RATE,
            MediaFormat.KEY_CHANNEL_COUNT,
            "csd-0",
            "csd-1",
            "csd-2"
        )
        return keys.mapNotNull { key ->
            if (!format.containsKey(key)) null
            else {
                val value = runCatching { format.getByteBuffer(key) }.getOrNull()
                if (value != null) {
                    val copy = value.duplicate()
                    val bytes = ByteArray(copy.remaining())
                    copy.get(bytes)
                    "$key:${bytes.joinToString("") { "%02x".format(it) }}"
                } else "$key:${runCatching { format.getString(key) }.getOrNull() ?: runCatching { format.getInteger(key).toString() }.getOrNull() ?: "present"}"
            }
        }
    }
}
