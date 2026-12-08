package dev.quickqr.anupam.core.model

enum class ExportFormat(val extension: String, val mimeType: String) {
    PNG("png", "image/png"),
    JPG("jpg", "image/jpeg"),
    WEBP("webp", "image/webp"),
    SVG("svg", "image/svg+xml"),
    PDF("pdf", "application/pdf"),
    GIF("gif", "image/gif"),
    ANIMATED_WEBP("webp", "image/webp")
}
