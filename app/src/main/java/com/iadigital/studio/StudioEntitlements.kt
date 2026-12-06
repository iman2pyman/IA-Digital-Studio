package com.iadigital.studio

import android.content.Context

/**
 * Central feature entitlement model for the Freemium release.
 *
 * Premium access must come from a verified store purchase. This module deliberately
 * contains no local "unlock" switch and cannot grant paid access on its own.
 */
internal enum class StudioFeature {
    BASIC_PHOTO_EDITING,
    BASIC_VIDEO_TRIM,
    CREATIVE_PHOTO_PRESETS,
    ADVANCED_COLOR_CONTROLS,
    MULTI_CLIP_TIMELINE,
    ADVANCED_VIDEO_RENDER,
    BATCH_EXPORT
}

internal enum class StudioPlan {
    FREE,
    PREMIUM
}

internal data class StudioEntitlement(
    val plan: StudioPlan,
    val active: Boolean,
    val productId: String? = null,
    val expiresAtEpochMillis: Long? = null
) {
    fun isValid(nowEpochMillis: Long = System.currentTimeMillis()): Boolean =
        active && (expiresAtEpochMillis == null || expiresAtEpochMillis > nowEpochMillis)
}

/**
 * Implement this with the selected Android marketplace billing SDK.
 * Implementations must verify purchase state with the marketplace before returning
 * a Premium entitlement. Never trust a client-side preference as purchase proof.
 */
internal interface StudioEntitlementProvider {
    fun current(context: Context): StudioEntitlement
}

internal object NoPurchaseEntitlementProvider : StudioEntitlementProvider {
    override fun current(context: Context): StudioEntitlement =
        StudioEntitlement(plan = StudioPlan.FREE, active = true)
}

internal object StudioAccessPolicy {
    private val premiumFeatures = setOf(
        StudioFeature.ADVANCED_COLOR_CONTROLS,
        StudioFeature.MULTI_CLIP_TIMELINE,
        StudioFeature.ADVANCED_VIDEO_RENDER,
        StudioFeature.BATCH_EXPORT
    )

    fun isPremium(feature: StudioFeature): Boolean = feature in premiumFeatures

    fun canUse(
        feature: StudioFeature,
        entitlement: StudioEntitlement,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (!isPremium(feature)) return true
        return entitlement.plan == StudioPlan.PREMIUM && entitlement.isValid(nowEpochMillis)
    }
}
