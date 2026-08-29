package dev.quickqr.anupam.core.model

import kotlinx.serialization.Serializable

@Serializable
data class QrSettings(
    val errorCorrection: ErrorCorrection = ErrorCorrection.H,
    val moduleStyle: ModuleStyle = ModuleStyle.ROUNDED,
    val eyeStyle: EyeStyle = EyeStyle.ROUNDED,
    val eyeBallStyle: EyeBallStyle = EyeBallStyle.ROUNDED,
    val fgColor: Long = 0xFF1A1826,
    val bgColor: Long = 0xFFFFFFFF,
    val eyeFrameColor: Long? = null,
    val eyeBallColor: Long? = null,
    val gradientStartColor: Long? = null,
    val gradientEndColor: Long? = null,
    val gradientAngle: Float = 0f,
    val margin: Int = 4,
    val frameStyle: QrFrameStyle = QrFrameStyle.NONE,
    val frameLabel: String = "SCAN ME",
    val frameColor: Long = 0xFF6C47FF,
    val frameTextColor: Long = 0xFFFFFFFF,
    val centerIcon: String? = null,
    val centerBadgeShape: String = "ROUNDED_SQUARE",
    val centerIconBgColor: Long = 0xFFFFFFFF,
    val centerIconColor: Long = 0xFF6C47FF,
    val logoUri: String? = null,
    val logoSizeRatio: Float = 0.22f,
    val logoPadding: Float = 4f,
    val logoBackgroundColor: Long? = 0xFFFFFFFF,
    val rotation: Float = 0f
)
