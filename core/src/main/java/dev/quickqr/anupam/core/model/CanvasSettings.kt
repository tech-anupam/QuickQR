package dev.quickqr.anupam.core.model

import kotlinx.serialization.Serializable

@Serializable
data class CanvasSettings(
    val width: Int = 1024,
    val height: Int = 1024,
    val backgroundColor: Long = 0xFFFFFFFF,
    val backgroundGradientStart: Long? = null,
    val backgroundGradientEnd: Long? = null
)
