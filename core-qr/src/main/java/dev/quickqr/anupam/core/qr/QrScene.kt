package dev.quickqr.anupam.core.qr

data class ColoredPathData(
    val path: QrPathData,
    val colorArgb: Long
)

data class EyeRenderSpec(
    val index: Int,
    val outerBounds: QrRect,
    val separatorBounds: QrRect,
    val frameRingPath: QrPathData,
    val ballPath: QrPathData
)

data class QrScene(
    val matrixSize: Int,
    val quietZoneModules: Float,
    val modulePaths: List<QrPathData>,
    val coloredModulePaths: List<ColoredPathData>,
    val eyeSpecs: List<EyeRenderSpec>,
    val hasCenterBadge: Boolean,
    val centerCutoutRadiusModules: Float,
    val logoPlatePath: QrPathData?,
    val coveredDataModuleRatio: Float
) {
    val totalModuleSpan: Float get() = matrixSize + quietZoneModules * 2f
}
