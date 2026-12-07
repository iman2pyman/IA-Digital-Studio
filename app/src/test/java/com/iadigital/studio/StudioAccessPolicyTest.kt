package com.iadigital.studio

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioAccessPolicyTest {

    @Test
    fun freePlanCanUseBasicAndCreativePresetFeatures() {
        val free = StudioEntitlement(plan = StudioPlan.FREE, active = true)

        assertTrue(StudioAccessPolicy.canUse(StudioFeature.BASIC_PHOTO_EDITING, free))
        assertTrue(StudioAccessPolicy.canUse(StudioFeature.BASIC_VIDEO_TRIM, free))
        assertTrue(StudioAccessPolicy.canUse(StudioFeature.CREATIVE_PHOTO_PRESETS, free))
    }

    @Test
    fun freePlanCannotUsePremiumFeatures() {
        val free = StudioEntitlement(plan = StudioPlan.FREE, active = true)

        assertFalse(StudioAccessPolicy.canUse(StudioFeature.ADVANCED_COLOR_CONTROLS, free))
        assertFalse(StudioAccessPolicy.canUse(StudioFeature.MULTI_CLIP_TIMELINE, free))
        assertFalse(StudioAccessPolicy.canUse(StudioFeature.ADVANCED_VIDEO_RENDER, free))
        assertFalse(StudioAccessPolicy.canUse(StudioFeature.BATCH_EXPORT, free))
    }

    @Test
    fun activePremiumEntitlementAllowsPremiumFeaturesBeforeExpiry() {
        val premium = StudioEntitlement(
            plan = StudioPlan.PREMIUM,
            active = true,
            productId = "ia-studio-premium",
            expiresAtEpochMillis = 2_000L
        )

        assertTrue(
            StudioAccessPolicy.canUse(
                StudioFeature.MULTI_CLIP_TIMELINE,
                premium,
                nowEpochMillis = 1_999L
            )
        )
    }

    @Test
    fun expiredPremiumEntitlementDoesNotUnlockFeatures() {
        val expired = StudioEntitlement(
            plan = StudioPlan.PREMIUM,
            active = true,
            expiresAtEpochMillis = 2_000L
        )

        assertFalse(
            StudioAccessPolicy.canUse(
                StudioFeature.MULTI_CLIP_TIMELINE,
                expired,
                nowEpochMillis = 2_000L
            )
        )
    }

    @Test
    fun inactivePremiumEntitlementDoesNotUnlockFeatures() {
        val inactive = StudioEntitlement(
            plan = StudioPlan.PREMIUM,
            active = false
        )

        assertFalse(StudioAccessPolicy.canUse(StudioFeature.BATCH_EXPORT, inactive))
    }

    @Test
    fun premiumWithoutExpiryRemainsValidWhenActive() {
        val premium = StudioEntitlement(plan = StudioPlan.PREMIUM, active = true)

        assertTrue(
            StudioAccessPolicy.canUse(
                StudioFeature.ADVANCED_VIDEO_RENDER,
                premium,
                nowEpochMillis = 123_456L
            )
        )
    }
}
