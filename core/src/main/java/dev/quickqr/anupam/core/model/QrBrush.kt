package dev.quickqr.anupam.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class ColorMapPattern {
    DIAGONAL_WAVE,
    RADIAL_HEATMAP,
    QUADRANT_GRID,
    CHECKER_SPECTRUM
}

@Serializable
sealed class QrBrush {
    @Serializable
    @SerialName("solid")
    data class Solid(val color: Long) : QrBrush()

    @Serializable
    @SerialName("linear")
    data class LinearGradient(
        val colors: List<Long>,
        val angleDegrees: Float = 45f
    ) : QrBrush()

    @Serializable
    @SerialName("radial")
    data class RadialGradient(
        val colors: List<Long>,
        val centerX: Float = 0.5f,
        val centerY: Float = 0.5f,
        val radiusRatio: Float = 0.72f
    ) : QrBrush()

    @Serializable
    @SerialName("sweep")
    data class SweepGradient(
        val colors: List<Long>,
        val centerX: Float = 0.5f,
        val centerY: Float = 0.5f,
        val startAngleDegrees: Float = 0f
    ) : QrBrush()

    @Serializable
    @SerialName("color_map")
    data class PositionColorMap(
        val palette: List<Long>,
        val pattern: ColorMapPattern = ColorMapPattern.DIAGONAL_WAVE,
        val seed: Int = 42
    ) : QrBrush()

    @Serializable
    @SerialName("image_fill")
    data class ImageFill(
        val imageUri: String,
        val fallbackColor: Long = 0xFF1A1826,
        val alpha: Float = 1f
    ) : QrBrush()
}
