package com.moosich.player.core.theme.material

/** Effective tiers represent policy limits, never performance measurements. */
internal enum class RenderTier { ULTRA, BALANCED, LITE, BATTERY_SAVER }

/** The native fill and static rim are common to every tier. */
internal enum class RenderFeature(val implemented: Boolean) {
    TRANSLUCENCY(true),
    RENDER_EFFECT(false),
    RUNTIME_SHADER(false)
}

/**
 * Pass [forceOpaque] to Frost.resolve along with the actual backing. The resolver
 * can still reject a missing or translucent color. Eligibility alone never selects
 * an effect, establishes backdrop access or guarantees adequate frame time.
 */
internal data class RenderDecision(val tier: RenderTier, val forceOpaque: Boolean) {
    fun isEligible(feature: RenderFeature): Boolean = when (feature) {
        RenderFeature.TRANSLUCENCY -> !forceOpaque
        RenderFeature.RENDER_EFFECT -> tier == RenderTier.BALANCED || tier == RenderTier.ULTRA
        RenderFeature.RUNTIME_SHADER -> tier == RenderTier.ULTRA
    }

    fun canUse(feature: RenderFeature): Boolean = feature.implemented && isEligible(feature)
}
