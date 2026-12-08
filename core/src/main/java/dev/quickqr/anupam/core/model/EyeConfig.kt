package dev.quickqr.anupam.core.model

import kotlinx.serialization.Serializable

@Serializable
data class EyeConfig(
    val frameStyle: EyeStyle? = null,
    val ballStyle: EyeBallStyle? = null,
    val frameBrush: QrBrush? = null,
    val ballBrush: QrBrush? = null
)
