package dev.quickqr.anupam.core.qr

import android.graphics.Path as AndroidPath
import androidx.compose.ui.graphics.Path as ComposePath
import dev.quickqr.anupam.core.model.QrSettings

data class QrCacheKey(
    val data: String,
    val settings: QrSettings
)

data class QrScaledKey(
    val sceneKey: QrCacheKey,
    val targetWidth: Int,
    val targetHeight: Int
)

class ColoredAndroidPath(
    val path: AndroidPath,
    val colorArgb: Long
)

class ColoredComposePath(
    val path: ComposePath,
    val colorArgb: Long
)

class AndroidPathBundle(
    val modulePaths: List<AndroidPath>,
    val coloredModulePaths: List<ColoredAndroidPath>,
    val eyeFramePaths: List<AndroidPath>,
    val eyeBallPaths: List<AndroidPath>,
    val eyeBounds: List<QrRect>,
    val logoPlatePath: AndroidPath?,
    val matrixOriginX: Float,
    val matrixOriginY: Float,
    val matrixBounds: QrRect,
    val moduleSize: Float,
    val qrRect: QrRect
)

class ComposePathBundle(
    val modulePaths: List<ComposePath>,
    val coloredModulePaths: List<ColoredComposePath>,
    val eyeFramePaths: List<ComposePath>,
    val eyeBallPaths: List<ComposePath>,
    val eyeBounds: List<QrRect>,
    val logoPlatePath: ComposePath?,
    val matrixOriginX: Float,
    val matrixOriginY: Float,
    val matrixBounds: QrRect,
    val moduleSize: Float,
    val qrRect: QrRect
)

object QrPathCache {

    private const val MAX_SCENES = 24
    private const val MAX_BUNDLES = 24

    private val sceneCache = object : LinkedHashMap<QrCacheKey, Pair<QrMatrix, QrScene>>(MAX_SCENES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<QrCacheKey, Pair<QrMatrix, QrScene>>?): Boolean = size > MAX_SCENES
    }

    private val androidCache = object : LinkedHashMap<QrScaledKey, AndroidPathBundle>(MAX_BUNDLES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<QrScaledKey, AndroidPathBundle>?): Boolean = size > MAX_BUNDLES
    }

    private val composeCache = object : LinkedHashMap<QrScaledKey, ComposePathBundle>(MAX_BUNDLES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<QrScaledKey, ComposePathBundle>?): Boolean = size > MAX_BUNDLES
    }

    @Synchronized
    fun getOrCreateScene(data: String, settings: QrSettings): Pair<QrMatrix, QrScene> {
        val key = QrCacheKey(data, settings)
        sceneCache[key]?.let { return it }
        val effectiveEc = QrSceneBuilder.effectiveErrorCorrection(settings)
        val matrix = QrEncoder.encodeMatrix(data, effectiveEc)
        val scene = QrSceneBuilder.build(matrix, settings)
        val pair = matrix to scene
        sceneCache[key] = pair
        return pair
    }

    @Synchronized
    fun getOrCreateSceneForMatrix(
        cacheKey: QrCacheKey,
        matrix: QrMatrix
    ): QrScene {
        sceneCache[cacheKey]?.let { return it.second }
        val scene = QrSceneBuilder.build(matrix, cacheKey.settings)
        sceneCache[cacheKey] = matrix to scene
        return scene
    }

    @Synchronized
    fun getOrCreateAndroidBundle(
        data: String,
        settings: QrSettings,
        matrix: QrMatrix,
        width: Int,
        height: Int
    ): AndroidPathBundle {
        val sceneKey = QrCacheKey(data, settings)
        val scaledKey = QrScaledKey(sceneKey, width, height)
        androidCache[scaledKey]?.let { return it }

        val scene = getOrCreateSceneForMatrix(sceneKey, matrix)
        val sizeMin = minOf(width, height).toFloat()
        val qrRect = QrSceneBuilder.calculateQrRect(settings.frameStyle, sizeMin)
        val moduleSize = minOf(qrRect.width, qrRect.height) / scene.totalModuleSpan
        val matrixPx = scene.matrixSize * moduleSize
        val originX = qrRect.centerX - matrixPx * 0.5f
        val originY = qrRect.centerY - matrixPx * 0.5f

        val modPaths = scene.modulePaths.map { it.toAndroidPath(moduleSize, originX, originY) }
        val coloredMods = scene.coloredModulePaths.map { ColoredAndroidPath(it.path.toAndroidPath(moduleSize, originX, originY), it.colorArgb) }
        val eyeFrames = scene.eyeSpecs.map { it.frameRingPath.toAndroidPath(moduleSize, originX, originY) }
        val eyeBalls = scene.eyeSpecs.map { it.ballPath.toAndroidPath(moduleSize, originX, originY) }
        val eyeBounds = scene.eyeSpecs.map { spec ->
            QrRect(
                originX + spec.outerBounds.left * moduleSize,
                originY + spec.outerBounds.top * moduleSize,
                originX + spec.outerBounds.right * moduleSize,
                originY + spec.outerBounds.bottom * moduleSize
            )
        }
        val platePath = scene.logoPlatePath?.toAndroidPath(moduleSize, originX, originY)
        val matrixBounds = QrRect(originX, originY, originX + matrixPx, originY + matrixPx)

        val bundle = AndroidPathBundle(
            modulePaths = modPaths,
            coloredModulePaths = coloredMods,
            eyeFramePaths = eyeFrames,
            eyeBallPaths = eyeBalls,
            eyeBounds = eyeBounds,
            logoPlatePath = platePath,
            matrixOriginX = originX,
            matrixOriginY = originY,
            matrixBounds = matrixBounds,
            moduleSize = moduleSize,
            qrRect = qrRect
        )
        androidCache[scaledKey] = bundle
        return bundle
    }

    @Synchronized
    fun getOrCreateComposeBundle(
        data: String,
        settings: QrSettings,
        width: Int,
        height: Int
    ): Pair<QrScene, ComposePathBundle> {
        val sceneKey = QrCacheKey(data, settings)
        val (matrix, scene) = getOrCreateScene(data, settings)
        val scaledKey = QrScaledKey(sceneKey, width, height)
        composeCache[scaledKey]?.let { return scene to it }

        val sizeMin = minOf(width, height).toFloat()
        val qrRect = QrSceneBuilder.calculateQrRect(settings.frameStyle, sizeMin)
        val moduleSize = minOf(qrRect.width, qrRect.height) / scene.totalModuleSpan
        val matrixPx = scene.matrixSize * moduleSize
        val originX = qrRect.centerX - matrixPx * 0.5f
        val originY = qrRect.centerY - matrixPx * 0.5f

        val modPaths = scene.modulePaths.map { it.toComposePath(moduleSize, originX, originY) }
        val coloredMods = scene.coloredModulePaths.map { ColoredComposePath(it.path.toComposePath(moduleSize, originX, originY), it.colorArgb) }
        val eyeFrames = scene.eyeSpecs.map { it.frameRingPath.toComposePath(moduleSize, originX, originY) }
        val eyeBalls = scene.eyeSpecs.map { it.ballPath.toComposePath(moduleSize, originX, originY) }
        val eyeBounds = scene.eyeSpecs.map { spec ->
            QrRect(
                originX + spec.outerBounds.left * moduleSize,
                originY + spec.outerBounds.top * moduleSize,
                originX + spec.outerBounds.right * moduleSize,
                originY + spec.outerBounds.bottom * moduleSize
            )
        }
        val platePath = scene.logoPlatePath?.toComposePath(moduleSize, originX, originY)
        val matrixBounds = QrRect(originX, originY, originX + matrixPx, originY + matrixPx)

        val bundle = ComposePathBundle(
            modulePaths = modPaths,
            coloredModulePaths = coloredMods,
            eyeFramePaths = eyeFrames,
            eyeBallPaths = eyeBalls,
            eyeBounds = eyeBounds,
            logoPlatePath = platePath,
            matrixOriginX = originX,
            matrixOriginY = originY,
            matrixBounds = matrixBounds,
            moduleSize = moduleSize,
            qrRect = qrRect
        )
        composeCache[scaledKey] = bundle
        return scene to bundle
    }

    @Synchronized
    fun clear() {
        sceneCache.clear()
        androidCache.clear()
        composeCache.clear()
    }
}
