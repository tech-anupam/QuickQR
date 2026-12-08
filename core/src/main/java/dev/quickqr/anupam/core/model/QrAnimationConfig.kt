package dev.quickqr.anupam.core.model

import kotlinx.serialization.Serializable

enum class QrAnimationEffect(val displayName: String) {
    NONE("Static"),
    MODULE_REVEAL("Module Reveal"),
    GRADIENT_SHIFT("Gradient Shift")
}

@Serializable
data class QrAnimationConfig(
    val effect: QrAnimationEffect = QrAnimationEffect.MODULE_REVEAL,
    val frameCount: Int = 12,
    val frameDelayMs: Int = 90,
    val finalFrameHoldMs: Int = 1400
)
