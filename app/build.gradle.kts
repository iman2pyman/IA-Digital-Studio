import java.net.URL

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.iadigital.studio"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.iadigital.studio"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")

    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
}

val studioFontFiles = mapOf(
    "vazirmatn.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/vazirmatn/Vazirmatn%5Bwght%5D.ttf",
    "notosansarabic.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/notosansarabic/NotoSansArabic%5Bwdth%2Cwght%5D.ttf",
    "notonaskharabic.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/notonaskharabic/NotoNaskhArabic%5Bwght%5D.ttf",
    "lalezar.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/lalezar/Lalezar-Regular.ttf",
    "markazitext.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/markazitext/MarkaziText%5Bwght%5D.ttf"
)
val studioFontLicenses = mapOf(
    "OFL-Vazirmatn.txt" to "https://raw.githubusercontent.com/google/fonts/main/ofl/vazirmatn/OFL.txt",
    "OFL-NotoSansArabic.txt" to "https://raw.githubusercontent.com/google/fonts/main/ofl/notosansarabic/OFL.txt",
    "OFL-NotoNaskhArabic.txt" to "https://raw.githubusercontent.com/google/fonts/main/ofl/notonaskharabic/OFL.txt",
    "OFL-Lalezar.txt" to "https://raw.githubusercontent.com/google/fonts/main/ofl/lalezar/OFL.txt",
    "OFL-MarkaziText.txt" to "https://raw.githubusercontent.com/google/fonts/main/ofl/markazitext/OFL.txt"
)
val studioFontsDirectory = layout.projectDirectory.dir("src/main/assets/fonts")

val downloadStudioFonts by tasks.registering {
    val fontFiles = studioFontFiles.keys.map { studioFontsDirectory.file(it) }
    val licenseFiles = studioFontLicenses.keys.map { studioFontsDirectory.file(it) }
    outputs.files(fontFiles + licenseFiles)
    outputs.upToDateWhen {
        fontFiles.all { it.asFile.isFile && it.asFile.length() > 10_000L } &&
            licenseFiles.all { it.asFile.isFile && it.asFile.length() > 1_000L }
    }
    doLast {
        val targetDirectory = studioFontsDirectory.asFile
        targetDirectory.mkdirs()
        (studioFontFiles + studioFontLicenses).forEach { (fileName, sourceUrl) ->
            val minimumSize = if (fileName.endsWith(".ttf")) 10_000L else 1_000L
            val target = targetDirectory.resolve(fileName)
            if (!target.isFile || target.length() <= minimumSize) {
                val temporary = target.resolveSibling("$fileName.download")
                try {
                    URL(sourceUrl).openStream().use { input ->
                        temporary.outputStream().use { output -> input.copyTo(output) }
                    }
                    check(temporary.length() > minimumSize) { "Downloaded font resource is empty or invalid: $fileName" }
                    check(temporary.renameTo(target)) { "Could not install font resource: $fileName" }
                } finally {
                    temporary.delete()
                }
            }
        }
    }
}

tasks.named("preBuild").configure {
    dependsOn(downloadStudioFonts)
}
