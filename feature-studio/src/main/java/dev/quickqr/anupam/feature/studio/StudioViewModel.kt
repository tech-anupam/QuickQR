package dev.quickqr.anupam.feature.studio

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.quickqr.anupam.core.database.QuickQrDatabase
import dev.quickqr.anupam.core.database.repository.QrProjectRepository
import dev.quickqr.anupam.core.export.ExportEngine
import dev.quickqr.anupam.core.export.ExportOptions
import dev.quickqr.anupam.core.model.CanvasElement
import dev.quickqr.anupam.core.model.ErrorCorrection
import dev.quickqr.anupam.core.model.ExportFormat
import dev.quickqr.anupam.core.model.EyeBallStyle
import dev.quickqr.anupam.core.model.EyeConfig
import dev.quickqr.anupam.core.model.EyeStyle
import dev.quickqr.anupam.core.model.LogoClearZoneShape
import dev.quickqr.anupam.core.model.ModuleSizeMode
import dev.quickqr.anupam.core.model.ModuleStyle
import dev.quickqr.anupam.core.model.QrAnimationEffect
import dev.quickqr.anupam.core.model.QrBrush
import dev.quickqr.anupam.core.model.QrFrameStyle
import dev.quickqr.anupam.core.model.QrProject
import dev.quickqr.anupam.core.model.QrSettings
import dev.quickqr.anupam.core.model.QrTemplatePreset
import dev.quickqr.anupam.core.qr.QrSceneBuilder
import dev.quickqr.anupam.core.qr.QrSvgIconDef
import dev.quickqr.anupam.core.qr.ScannabilityChecker
import dev.quickqr.anupam.core.util.IdGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

enum class SaveState { SAVED, SAVING, UNSAVED }
enum class StudioTab { TEMPLATES, FRAMES, MODULES, EYES, COLORS, CENTER, CANVAS, EXPORT }
enum class EyeTarget(val label: String) {
    ALL("All"),
    TOP_LEFT("Top-L"),
    TOP_RIGHT("Top-R"),
    BOTTOM_LEFT("Bot-L")
}

data class StudioUiState(
    val project: QrProject? = null,
    val selectedElementId: String? = null,
    val activeTab: StudioTab = StudioTab.TEMPLATES,
    val selectedEyeTarget: EyeTarget = EyeTarget.ALL,
    val saveState: SaveState = SaveState.SAVED,
    val scanabilityWarnings: List<String> = emptyList(),
    val scanabilityOk: Boolean = true,
    val scanabilityDecodePassed: Boolean = true,
    val scanabilityScore: Int = 100,
    val exportResult: String? = null,
    val isExporting: Boolean = false,
    val showExportSheet: Boolean = false,
    val showLayersPanel: Boolean = false
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {
    private val database = QuickQrDatabase.getInstance(application)
    private val repo = QrProjectRepository(database)

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState

    private var autosaveJob: Job? = null
    private var scanCheckJob: Job? = null

    fun loadProject(projectId: Long) {
        viewModelScope.launch {
            val project = if (projectId == -1L) null else repo.getById(projectId)
            _uiState.value = _uiState.value.copy(project = project, saveState = SaveState.SAVED)
            project?.let { checkScanability(it) }
        }
    }

    fun setActiveTab(tab: StudioTab) {
        _uiState.value = _uiState.value.copy(activeTab = tab)
    }

    fun selectEyeTarget(target: EyeTarget) {
        _uiState.value = _uiState.value.copy(selectedEyeTarget = target)
    }

    fun selectElement(id: String?) {
        _uiState.value = _uiState.value.copy(selectedElementId = id)
    }

    fun updateQrSettings(settings: QrSettings) {
        val project = _uiState.value.project ?: return
        val effectiveEc = QrSceneBuilder.effectiveErrorCorrection(settings)
        val normalized = if (effectiveEc != settings.errorCorrection) {
            settings.copy(errorCorrection = effectiveEc)
        } else {
            settings
        }
        val updated = project.copy(qrSettings = normalized)
        _uiState.value = _uiState.value.copy(project = updated, saveState = SaveState.UNSAVED)
        checkScanability(updated)
        scheduleAutosave()
    }

    fun applyTemplatePreset(preset: QrTemplatePreset) {
        val project = _uiState.value.project ?: return
        val mergedSettings = preset.qrSettings.copy(
            logoUri = project.qrSettings.logoUri ?: preset.qrSettings.logoUri
        )
        val effectiveEc = QrSceneBuilder.effectiveErrorCorrection(mergedSettings)
        val updated = project.copy(
            templateId = preset.id,
            qrSettings = mergedSettings.copy(errorCorrection = effectiveEc),
            canvasSettings = preset.canvasSettings,
            elements = preset.elements
        )
        _uiState.value = _uiState.value.copy(project = updated, saveState = SaveState.UNSAVED)
        checkScanability(updated)
        scheduleAutosave()
    }

    fun updateModuleStyle(style: ModuleStyle) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(moduleStyle = style))
    }

    fun updateCustomModuleShape(shapeId: String) {
        val project = _uiState.value.project ?: return
        updateQrSettings(
            project.qrSettings.copy(
                moduleStyle = ModuleStyle.CUSTOM,
                customModuleShapeId = shapeId
            )
        )
    }

    fun updateLiquidCornerRadius(radius: Float) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(liquidCornerRadius = radius.coerceIn(0f, 0.5f)))
    }

    fun updateModuleSizeMode(mode: ModuleSizeMode) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(moduleSizeMode = mode))
    }

    fun updateModuleSizeStrength(strength: Float) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(moduleSizeVariationStrength = strength.coerceIn(0f, 1f)))
    }

    fun randomizeModuleSizeSeed() {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(moduleSizeSeed = Random.nextInt(1, 999999)))
    }

    fun updateAllowUnsafeQuietZone(allow: Boolean) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(allowUnsafeQuietZone = allow))
    }

    fun updateEyeStyle(style: EyeStyle) {
        val project = _uiState.value.project ?: return
        val s = project.qrSettings
        val next = when (_uiState.value.selectedEyeTarget) {
            EyeTarget.ALL -> s.copy(
                eyeStyle = style,
                topLeftEye = s.topLeftEye?.copy(frameStyle = null),
                topRightEye = s.topRightEye?.copy(frameStyle = null),
                bottomLeftEye = s.bottomLeftEye?.copy(frameStyle = null)
            )
            EyeTarget.TOP_LEFT -> s.copy(topLeftEye = (s.topLeftEye ?: EyeConfig()).copy(frameStyle = style))
            EyeTarget.TOP_RIGHT -> s.copy(topRightEye = (s.topRightEye ?: EyeConfig()).copy(frameStyle = style))
            EyeTarget.BOTTOM_LEFT -> s.copy(bottomLeftEye = (s.bottomLeftEye ?: EyeConfig()).copy(frameStyle = style))
        }
        updateQrSettings(next)
    }

    fun updateEyeBallStyle(style: EyeBallStyle) {
        val project = _uiState.value.project ?: return
        val s = project.qrSettings
        val next = when (_uiState.value.selectedEyeTarget) {
            EyeTarget.ALL -> s.copy(
                eyeBallStyle = style,
                topLeftEye = s.topLeftEye?.copy(ballStyle = null),
                topRightEye = s.topRightEye?.copy(ballStyle = null),
                bottomLeftEye = s.bottomLeftEye?.copy(ballStyle = null)
            )
            EyeTarget.TOP_LEFT -> s.copy(topLeftEye = (s.topLeftEye ?: EyeConfig()).copy(ballStyle = style))
            EyeTarget.TOP_RIGHT -> s.copy(topRightEye = (s.topRightEye ?: EyeConfig()).copy(ballStyle = style))
            EyeTarget.BOTTOM_LEFT -> s.copy(bottomLeftEye = (s.bottomLeftEye ?: EyeConfig()).copy(ballStyle = style))
        }
        updateQrSettings(next)
    }

    fun updateEyeFrameColor(color: Long?) {
        val brush = color?.let { QrBrush.Solid(it) }
        updateEyeFrameBrush(brush, color)
    }

    fun updateEyeBallColor(color: Long?) {
        val brush = color?.let { QrBrush.Solid(it) }
        updateEyeBallBrush(brush, color)
    }

    fun updateEyeFrameBrush(brush: QrBrush?, legacyColor: Long? = null) {
        val project = _uiState.value.project ?: return
        val s = project.qrSettings
        val next = when (_uiState.value.selectedEyeTarget) {
            EyeTarget.ALL -> s.copy(
                eyeFrameColor = legacyColor,
                eyeFrameBrush = brush,
                topLeftEye = s.topLeftEye?.copy(frameBrush = null),
                topRightEye = s.topRightEye?.copy(frameBrush = null),
                bottomLeftEye = s.bottomLeftEye?.copy(frameBrush = null)
            )
            EyeTarget.TOP_LEFT -> s.copy(topLeftEye = (s.topLeftEye ?: EyeConfig()).copy(frameBrush = brush))
            EyeTarget.TOP_RIGHT -> s.copy(topRightEye = (s.topRightEye ?: EyeConfig()).copy(frameBrush = brush))
            EyeTarget.BOTTOM_LEFT -> s.copy(bottomLeftEye = (s.bottomLeftEye ?: EyeConfig()).copy(frameBrush = brush))
        }
        updateQrSettings(next)
    }

    fun updateEyeBallBrush(brush: QrBrush?, legacyColor: Long? = null) {
        val project = _uiState.value.project ?: return
        val s = project.qrSettings
        val next = when (_uiState.value.selectedEyeTarget) {
            EyeTarget.ALL -> s.copy(
                eyeBallColor = legacyColor,
                eyeBallBrush = brush,
                topLeftEye = s.topLeftEye?.copy(ballBrush = null),
                topRightEye = s.topRightEye?.copy(ballBrush = null),
                bottomLeftEye = s.bottomLeftEye?.copy(ballBrush = null)
            )
            EyeTarget.TOP_LEFT -> s.copy(topLeftEye = (s.topLeftEye ?: EyeConfig()).copy(ballBrush = brush))
            EyeTarget.TOP_RIGHT -> s.copy(topRightEye = (s.topRightEye ?: EyeConfig()).copy(ballBrush = brush))
            EyeTarget.BOTTOM_LEFT -> s.copy(bottomLeftEye = (s.bottomLeftEye ?: EyeConfig()).copy(ballBrush = brush))
        }
        updateQrSettings(next)
    }

    fun resetSelectedEye() {
        val project = _uiState.value.project ?: return
        val s = project.qrSettings
        val next = when (_uiState.value.selectedEyeTarget) {
            EyeTarget.ALL -> s.copy(
                eyeFrameColor = null,
                eyeBallColor = null,
                eyeFrameBrush = null,
                eyeBallBrush = null,
                topLeftEye = null,
                topRightEye = null,
                bottomLeftEye = null
            )
            EyeTarget.TOP_LEFT -> s.copy(topLeftEye = null)
            EyeTarget.TOP_RIGHT -> s.copy(topRightEye = null)
            EyeTarget.BOTTOM_LEFT -> s.copy(bottomLeftEye = null)
        }
        updateQrSettings(next)
    }

    fun updateFrameStyle(style: QrFrameStyle) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(frameStyle = style))
    }

    fun updateFrameLabel(label: String) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(frameLabel = label))
    }

    fun updateFrameColor(color: Long) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(frameColor = color))
    }

    fun updateCenterIcon(icon: String?) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(centerIcon = icon))
    }

    fun selectSvgLogo(iconDef: QrSvgIconDef) {
        val project = _uiState.value.project ?: return
        updateQrSettings(
            project.qrSettings.copy(
                centerIcon = iconDef.key,
                logoUri = null,
                centerIconColor = iconDef.brandColor,
                logoPlateBorderColor = iconDef.brandColor,
                logoPlateBorderWidth = 2.5f
            )
        )
    }

    fun setInitialTab(tabName: String?) {
        val target = when (tabName?.uppercase()) {
            "SHAPES", "MODULES" -> StudioTab.MODULES
            "COLORS", "BACKGROUND" -> StudioTab.COLORS
            "FRAME", "FRAMES" -> StudioTab.FRAMES
            "LOGO", "CENTER" -> StudioTab.CENTER
            "MORE", "CANVAS", "ANIMATED" -> StudioTab.CANVAS
            else -> null
        }
        if (target != null) {
            _uiState.value = _uiState.value.copy(activeTab = target)
        }
    }

    fun updateLogoUri(uri: String?) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(logoUri = uri))
    }

    fun updateLogoClearZoneShape(shape: LogoClearZoneShape) {
        val project = _uiState.value.project ?: return
        val legacyShape = when (shape) {
            LogoClearZoneShape.CIRCLE -> "CIRCLE"
            LogoClearZoneShape.HEXAGON -> "HEXAGON"
            else -> "ROUNDED_SQUARE"
        }
        updateQrSettings(
            project.qrSettings.copy(
                logoClearZoneShape = shape,
                centerBadgeShape = legacyShape
            )
        )
    }

    fun updateLogoSizeRatio(ratio: Float) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(logoSizeRatio = ratio.coerceIn(0.10f, 0.28f)))
    }

    fun updateLogoPadding(padding: Float) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(logoPadding = padding.coerceIn(0f, 16f)))
    }

    fun updateCenterIconBgColor(color: Long) {
        val project = _uiState.value.project ?: return
        updateQrSettings(
            project.qrSettings.copy(
                centerIconBgColor = color,
                logoBackgroundColor = color
            )
        )
    }

    fun updateCenterIconColor(color: Long) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(centerIconColor = color))
    }

    fun updateLogoPlateBorderColor(color: Long?) {
        val project = _uiState.value.project ?: return
        updateQrSettings(
            project.qrSettings.copy(
                logoPlateBorderColor = color,
                logoPlateBorderWidth = if (color != null) 3f else 0f
            )
        )
    }

    fun updateAutoEscalateEc(enabled: Boolean) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(autoEscalateErrorCorrection = enabled))
    }

    fun updateCenterBadgeShape(shape: String) {
        val clearShape = when (shape.uppercase()) {
            "CIRCLE" -> LogoClearZoneShape.CIRCLE
            "HEXAGON" -> LogoClearZoneShape.HEXAGON
            "SQUIRCLE" -> LogoClearZoneShape.SQUIRCLE
            "DIAMOND" -> LogoClearZoneShape.DIAMOND
            else -> LogoClearZoneShape.ROUNDED_SQUARE
        }
        updateLogoClearZoneShape(clearShape)
    }

    fun updateErrorCorrection(ec: ErrorCorrection) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(errorCorrection = ec))
    }

    fun updateFgColor(color: Long) {
        val project = _uiState.value.project ?: return
        updateQrSettings(
            project.qrSettings.copy(
                fgColor = color,
                moduleBrush = QrBrush.Solid(color),
                gradientStartColor = null,
                gradientEndColor = null
            )
        )
    }

    fun updateBgColor(color: Long) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(bgColor = color))
    }

    fun updateModuleBrush(brush: QrBrush?) {
        val project = _uiState.value.project ?: return
        val next = when (brush) {
            null -> project.qrSettings.copy(
                moduleBrush = null,
                gradientStartColor = null,
                gradientEndColor = null
            )
            is QrBrush.Solid -> project.qrSettings.copy(
                fgColor = brush.color,
                moduleBrush = brush,
                gradientStartColor = null,
                gradientEndColor = null
            )
            is QrBrush.LinearGradient -> project.qrSettings.copy(
                moduleBrush = brush,
                gradientStartColor = brush.colors.firstOrNull(),
                gradientEndColor = brush.colors.lastOrNull(),
                gradientAngle = brush.angleDegrees
            )
            else -> project.qrSettings.copy(
                moduleBrush = brush,
                gradientStartColor = null,
                gradientEndColor = null
            )
        }
        updateQrSettings(next)
    }

    fun updateGradient(start: Long?, end: Long?) {
        if (start == null || end == null) {
            updateModuleBrush(null)
        } else {
            updateModuleBrush(QrBrush.LinearGradient(listOf(start, end), 45f))
        }
    }

    fun updateMargin(margin: Int) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(margin = margin.coerceIn(0, 8)))
    }

    fun updateAnimationEffect(effect: QrAnimationEffect) {
        val project = _uiState.value.project ?: return
        updateQrSettings(
            project.qrSettings.copy(
                animationConfig = project.qrSettings.animationConfig.copy(effect = effect)
            )
        )
    }

    fun applyPalette(
        fg: Long,
        eyeFrame: Long,
        eyeBall: Long,
        bg: Long,
        brush: QrBrush? = null
    ) {
        val project = _uiState.value.project ?: return
        val s = project.qrSettings
        val linear = brush as? QrBrush.LinearGradient
        updateQrSettings(
            s.copy(
                fgColor = fg,
                bgColor = bg,
                moduleBrush = brush ?: QrBrush.Solid(fg),
                eyeFrameColor = eyeFrame,
                eyeFrameBrush = QrBrush.Solid(eyeFrame),
                eyeBallColor = eyeBall,
                eyeBallBrush = QrBrush.Solid(eyeBall),
                topLeftEye = s.topLeftEye?.copy(frameBrush = null, ballBrush = null),
                topRightEye = s.topRightEye?.copy(frameBrush = null, ballBrush = null),
                bottomLeftEye = s.bottomLeftEye?.copy(frameBrush = null, ballBrush = null),
                gradientStartColor = linear?.colors?.firstOrNull(),
                gradientEndColor = linear?.colors?.lastOrNull(),
                gradientAngle = linear?.angleDegrees ?: 0f
            )
        )
    }

    fun autoFixScannability() {
        val project = _uiState.value.project ?: return
        val s = project.qrSettings
        val contrastOk = androidx.core.graphics.ColorUtils.calculateContrast(
            s.fgColor.toInt(),
            s.bgColor.toInt()
        ) >= 4.5 && android.graphics.Color.luminance(s.fgColor.toInt()) < android.graphics.Color.luminance(s.bgColor.toInt())
        val needsFullColorReset = !contrastOk || !_uiState.value.scanabilityDecodePassed
        val safeFg = if (needsFullColorReset) 0xFF111827L else s.fgColor
        val safeBg = if (needsFullColorReset) 0xFFFFFFFFL else s.bgColor
        updateQrSettings(
            s.copy(
                fgColor = safeFg,
                bgColor = safeBg,
                moduleBrush = if (needsFullColorReset) QrBrush.Solid(safeFg) else s.moduleBrush,
                eyeFrameColor = if (needsFullColorReset) null else s.eyeFrameColor,
                eyeFrameBrush = if (needsFullColorReset) null else s.eyeFrameBrush,
                eyeBallColor = if (needsFullColorReset) null else s.eyeBallColor,
                eyeBallBrush = if (needsFullColorReset) null else s.eyeBallBrush,
                topLeftEye = if (needsFullColorReset) null else s.topLeftEye,
                topRightEye = if (needsFullColorReset) null else s.topRightEye,
                bottomLeftEye = if (needsFullColorReset) null else s.bottomLeftEye,
                gradientStartColor = if (needsFullColorReset) null else s.gradientStartColor,
                gradientEndColor = if (needsFullColorReset) null else s.gradientEndColor,
                margin = maxOf(s.margin, 4),
                allowUnsafeQuietZone = false,
                errorCorrection = ErrorCorrection.H,
                autoEscalateErrorCorrection = true,
                logoSizeRatio = s.logoSizeRatio.coerceAtMost(0.22f),
                moduleSizeMode = if (!_uiState.value.scanabilityDecodePassed) ModuleSizeMode.UNIFORM else s.moduleSizeMode,
                moduleStyle = if (!_uiState.value.scanabilityDecodePassed && s.moduleStyle == ModuleStyle.CUSTOM) ModuleStyle.ROUNDED else s.moduleStyle
            )
        )
    }

    fun addTextElement() {
        val project = _uiState.value.project ?: return
        val current = if (project.elements.size == 1 && project.elements[0] is CanvasElement.QrElement) {
            listOf(
                CanvasElement.QrElement(
                    id = project.elements[0].id,
                    x = 0.14f,
                    y = 0.08f,
                    width = 0.72f,
                    height = 0.72f,
                    zIndex = 0
                )
            )
        } else {
            project.elements
        }
        val element = CanvasElement.TextElement(
            id = IdGenerator.next(),
            x = 0.1f,
            y = 0.84f,
            width = 0.8f,
            height = 0.09f,
            zIndex = (current.maxOfOrNull { it.zIndex } ?: 0) + 1,
            text = "Scan Me",
            fontSize = 22f,
            fontWeight = 700,
            color = project.qrSettings.fgColor
        )
        val updated = project.copy(elements = current + element)
        _uiState.value = _uiState.value.copy(project = updated, selectedElementId = element.id, saveState = SaveState.UNSAVED)
        scheduleAutosave()
    }

    fun addShapeElement() {
        val project = _uiState.value.project ?: return
        val element = CanvasElement.ShapeElement(
            id = IdGenerator.next(),
            x = 0.05f,
            y = 0.05f,
            width = 0.90f,
            height = 0.90f,
            zIndex = (project.elements.minOfOrNull { it.zIndex } ?: 1) - 1,
            shapeType = "ROUNDED_RECT",
            fillColor = 0xFFFFFFFF,
            strokeColor = project.qrSettings.frameColor,
            strokeWidth = 4f,
            cornerRadius = 0.06f
        )
        val updated = project.copy(elements = project.elements + element)
        _uiState.value = _uiState.value.copy(project = updated, selectedElementId = element.id, saveState = SaveState.UNSAVED)
        scheduleAutosave()
    }

    fun moveElement(id: String, dx: Float, dy: Float) {
        val project = _uiState.value.project ?: return
        val elements = project.elements.map { el ->
            if (el.id != id || el.locked) return@map el
            when (el) {
                is CanvasElement.QrElement -> el.copy(x = (el.x + dx).coerceIn(0f, 1f), y = (el.y + dy).coerceIn(0f, 1f))
                is CanvasElement.TextElement -> el.copy(x = (el.x + dx).coerceIn(0f, 1f), y = (el.y + dy).coerceIn(0f, 1f))
                is CanvasElement.ShapeElement -> el.copy(x = (el.x + dx).coerceIn(0f, 1f), y = (el.y + dy).coerceIn(0f, 1f))
                is CanvasElement.ImageElement -> el.copy(x = (el.x + dx).coerceIn(0f, 1f), y = (el.y + dy).coerceIn(0f, 1f))
            }
        }
        _uiState.value = _uiState.value.copy(project = project.copy(elements = elements), saveState = SaveState.UNSAVED)
        scheduleAutosave()
    }

    fun deleteElement(id: String) {
        val project = _uiState.value.project ?: return
        val elements = project.elements.filter { it.id != id }
        _uiState.value = _uiState.value.copy(
            project = project.copy(elements = elements),
            selectedElementId = null,
            saveState = SaveState.UNSAVED
        )
        scheduleAutosave()
    }

    fun duplicateElement(id: String) {
        val project = _uiState.value.project ?: return
        val original = project.elements.find { it.id == id } ?: return
        val clone: CanvasElement = when (original) {
            is CanvasElement.QrElement -> original.copy(id = IdGenerator.next(), x = original.x + 0.05f, y = original.y + 0.05f)
            is CanvasElement.TextElement -> original.copy(id = IdGenerator.next(), x = original.x + 0.05f, y = original.y + 0.05f)
            is CanvasElement.ShapeElement -> original.copy(id = IdGenerator.next(), x = original.x + 0.05f, y = original.y + 0.05f)
            is CanvasElement.ImageElement -> original.copy(id = IdGenerator.next(), x = original.x + 0.05f, y = original.y + 0.05f)
        }
        val updated = project.copy(elements = project.elements + clone)
        _uiState.value = _uiState.value.copy(project = updated, selectedElementId = clone.id, saveState = SaveState.UNSAVED)
        scheduleAutosave()
    }

    fun reorderElement(id: String, bringForward: Boolean) {
        val project = _uiState.value.project ?: return
        val elements = project.elements.toMutableList()
        val idx = elements.indexOfFirst { it.id == id }
        if (idx == -1) return
        if (bringForward && idx < elements.size - 1) {
            val tmp = elements[idx]; elements[idx] = elements[idx + 1]; elements[idx + 1] = tmp
        } else if (!bringForward && idx > 0) {
            val tmp = elements[idx]; elements[idx] = elements[idx - 1]; elements[idx - 1] = tmp
        }
        _uiState.value = _uiState.value.copy(project = project.copy(elements = elements), saveState = SaveState.UNSAVED)
        scheduleAutosave()
    }

    fun updateTextElement(id: String, text: String? = null, fontSize: Float? = null, color: Long? = null) {
        val project = _uiState.value.project ?: return
        val elements = project.elements.map { el ->
            if (el.id != id || el !is CanvasElement.TextElement) return@map el
            el.copy(
                text = text ?: el.text,
                fontSize = fontSize ?: el.fontSize,
                color = color ?: el.color
            )
        }
        _uiState.value = _uiState.value.copy(project = project.copy(elements = elements), saveState = SaveState.UNSAVED)
        scheduleAutosave()
    }

    fun renameProject(name: String) {
        val project = _uiState.value.project ?: return
        _uiState.value = _uiState.value.copy(project = project.copy(name = name), saveState = SaveState.UNSAVED)
        scheduleAutosave()
    }

    fun saveNow() {
        val project = _uiState.value.project ?: return
        _uiState.value = _uiState.value.copy(saveState = SaveState.SAVING)
        viewModelScope.launch {
            repo.update(project)
            _uiState.value = _uiState.value.copy(saveState = SaveState.SAVED)
        }
    }

    fun exportProject(context: Context, format: ExportFormat, size: Int, transparent: Boolean) {
        val project = _uiState.value.project ?: return
        _uiState.value = _uiState.value.copy(isExporting = true)
        viewModelScope.launch {
            val options = ExportOptions(format = format, size = size, transparentBackground = transparent)
            val result = ExportEngine.export(context, project, options)
            result.onSuccess { file ->
                _uiState.value = _uiState.value.copy(isExporting = false, exportResult = file.absolutePath, showExportSheet = false)
            }.onFailure {
                _uiState.value = _uiState.value.copy(isExporting = false, exportResult = null)
            }
        }
    }

    fun showExportSheet(show: Boolean) {
        _uiState.value = _uiState.value.copy(showExportSheet = show)
    }

    fun showLayersPanel(show: Boolean) {
        _uiState.value = _uiState.value.copy(showLayersPanel = show)
    }

    private fun checkScanability(project: QrProject) {
        scanCheckJob?.cancel()
        scanCheckJob = viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                ScannabilityChecker.check(project.encodedData, project.qrSettings)
            }
            _uiState.value = _uiState.value.copy(
                scanabilityWarnings = result.warnings,
                scanabilityOk = result.isOk,
                scanabilityDecodePassed = result.decodePassed,
                scanabilityScore = result.scorePercent
            )
        }
    }

    private fun scheduleAutosave() {
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(2000)
            saveNow()
        }
    }

    override fun onCleared() {
        super.onCleared()
        autosaveJob?.cancel()
        scanCheckJob?.cancel()
        val project = _uiState.value.project
        if (_uiState.value.saveState == SaveState.UNSAVED && project != null) {
            viewModelScope.launch { repo.update(project) }
        }
    }
}
