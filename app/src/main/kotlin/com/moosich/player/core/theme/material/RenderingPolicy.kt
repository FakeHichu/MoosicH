package com.moosich.player.core.theme.material

/** Manual requests are ceilings. Auto never selects Ultra. */
internal enum class RenderQuality { AUTO, ULTRA, BALANCED, LITE, BATTERY_SAVER }

internal enum class BackgroundReliability { KNOWN_UNIFORM, UNKNOWN, UNRELIABLE }

private const val RENDER_EFFECT_API = 31
private const val RUNTIME_SHADER_API = 33

/**
 * Inject a snapshot when conditions change. Acceleration refers to the drawing
 * environment, not a device's advertised capabilities. An artwork average or
 * changing image is not a known uniform backing.
 */
internal data class RenderEnvironment(
    val sdkInt: Int,
    val hardwareAccelerated: Boolean,
    val powerSave: Boolean = false,
    val requireOpaque: Boolean = false,
    val background: BackgroundReliability = BackgroundReliability.UNKNOWN
) {
    init {
        require(sdkInt >= 23) { "MoosicH requires API 23 or higher" }
    }

    fun decide(requested: RenderQuality): RenderDecision {
        val tier = when {
            powerSave || requested == RenderQuality.BATTERY_SAVER -> RenderTier.BATTERY_SAVER
            requested == RenderQuality.LITE || !hardwareAccelerated || sdkInt < RENDER_EFFECT_API ->
                RenderTier.LITE
            requested == RenderQuality.ULTRA && sdkInt >= RUNTIME_SHADER_API -> RenderTier.ULTRA
            else -> RenderTier.BALANCED
        }
        return RenderDecision(
            tier,
            forceOpaque = requireOpaque || background != BackgroundReliability.KNOWN_UNIFORM ||
                tier == RenderTier.BATTERY_SAVER
        )
    }
}
