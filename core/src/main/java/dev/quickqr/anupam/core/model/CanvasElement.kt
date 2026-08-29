package dev.quickqr.anupam.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed class CanvasElement {
    abstract val id: String
    abstract val x: Float
    abstract val y: Float
    abstract val width: Float
    abstract val height: Float
    abstract val rotation: Float
    abstract val opacity: Float
    abstract val zIndex: Int
    abstract val locked: Boolean
    abstract val visible: Boolean

    @Serializable
    @SerialName("qr")
    data class QrElement(
        override val id: String = "qr-main",
        override val x: Float = 0.05f,
        override val y: Float = 0.05f,
        override val width: Float = 0.9f,
        override val height: Float = 0.9f,
        override val rotation: Float = 0f,
        override val opacity: Float = 1f,
        override val zIndex: Int = 0,
        override val locked: Boolean = false,
        override val visible: Boolean = true
    ) : CanvasElement()

    @Serializable
    @SerialName("text")
    data class TextElement(
        override val id: String,
        override val x: Float,
        override val y: Float,
        override val width: Float = 0.5f,
        override val height: Float = 0.1f,
        override val rotation: Float = 0f,
        override val opacity: Float = 1f,
        override val zIndex: Int = 1,
        override val locked: Boolean = false,
        override val visible: Boolean = true,
        val text: String = "Text",
        val fontSize: Float = 16f,
        val fontWeight: Int = 400,
        val color: Long = 0xFF000000,
        val textAlign: String = "CENTER",
        val letterSpacing: Float = 0f
    ) : CanvasElement()

    @Serializable
    @SerialName("shape")
    data class ShapeElement(
        override val id: String,
        override val x: Float,
        override val y: Float,
        override val width: Float = 0.2f,
        override val height: Float = 0.2f,
        override val rotation: Float = 0f,
        override val opacity: Float = 1f,
        override val zIndex: Int = 1,
        override val locked: Boolean = false,
        override val visible: Boolean = true,
        val shapeType: String = "RECTANGLE",
        val fillColor: Long = 0xFF6C47FF,
        val strokeColor: Long? = null,
        val strokeWidth: Float = 0f,
        val cornerRadius: Float = 0f
    ) : CanvasElement()

    @Serializable
    @SerialName("image")
    data class ImageElement(
        override val id: String,
        override val x: Float,
        override val y: Float,
        override val width: Float = 0.3f,
        override val height: Float = 0.3f,
        override val rotation: Float = 0f,
        override val opacity: Float = 1f,
        override val zIndex: Int = 1,
        override val locked: Boolean = false,
        override val visible: Boolean = true,
        val uri: String = ""
    ) : CanvasElement()
}
