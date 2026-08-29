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
import dev.quickqr.anupam.core.model.EyeStyle
import dev.quickqr.anupam.core.model.ModuleStyle
import dev.quickqr.anupam.core.model.QrFrameStyle
import dev.quickqr.anupam.core.model.QrProject
import dev.quickqr.anupam.core.model.QrSettings
import dev.quickqr.anupam.core.qr.ScannabilityChecker
import dev.quickqr.anupam.core.util.IdGenerator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

enum class SaveState { SAVED, SAVING, UNSAVED }
enum class StudioTab { FRAMES, MODULES, EYES, COLORS, CENTER, CANVAS, EXPORT }

data class StudioUiState(
    val project: QrProject? = null,
    val selectedElementId: String? = null,
    val activeTab: StudioTab = StudioTab.FRAMES,
    val saveState: SaveState = SaveState.SAVED,
    val scanabilityWarnings: List<String> = emptyList(),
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

    fun selectElement(id: String?) {
        _uiState.value = _uiState.value.copy(selectedElementId = id)
    }

    fun updateQrSettings(settings: QrSettings) {
        val project = _uiState.value.project ?: return
        val updated = project.copy(qrSettings = settings)
        _uiState.value = _uiState.value.copy(project = updated, saveState = SaveState.UNSAVED)
        checkScanability(updated)
        scheduleAutosave()
    }

    fun updateModuleStyle(style: ModuleStyle) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(moduleStyle = style))
    }

    fun updateEyeStyle(style: EyeStyle) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(eyeStyle = style))
    }

    fun updateEyeBallStyle(style: EyeBallStyle) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(eyeBallStyle = style))
    }

    fun updateEyeFrameColor(color: Long?) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(eyeFrameColor = color))
    }

    fun updateEyeBallColor(color: Long?) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(eyeBallColor = color))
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

    fun updateCenterIconBgColor(color: Long) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(centerIconBgColor = color))
    }

    fun updateCenterIconColor(color: Long) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(centerIconColor = color))
    }

    fun updateCenterBadgeShape(shape: String) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(centerBadgeShape = shape))
    }

    fun updateErrorCorrection(ec: ErrorCorrection) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(errorCorrection = ec))
    }

    fun updateFgColor(color: Long) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(fgColor = color))
    }

    fun updateBgColor(color: Long) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(bgColor = color))
    }

    fun updateGradient(start: Long?, end: Long?) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(gradientStartColor = start, gradientEndColor = end))
    }

    fun updateMargin(margin: Int) {
        val project = _uiState.value.project ?: return
        updateQrSettings(project.qrSettings.copy(margin = margin))
    }

    fun addTextElement() {
        val project = _uiState.value.project ?: return
        val element = CanvasElement.TextElement(
            id = IdGenerator.next(),
            x = 0.1f,
            y = 0.85f,
            text = "Scan Me",
            fontSize = 18f,
            fontWeight = 600,
            color = 0xFF000000
        )
        val updated = project.copy(elements = project.elements + element)
        _uiState.value = _uiState.value.copy(project = updated, selectedElementId = element.id, saveState = SaveState.UNSAVED)
        scheduleAutosave()
    }

    fun addShapeElement() {
        val project = _uiState.value.project ?: return
        val element = CanvasElement.ShapeElement(
            id = IdGenerator.next(),
            x = 0.3f,
            y = 0.3f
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
        val result = ScannabilityChecker.check(project.encodedData, project.qrSettings)
        _uiState.value = _uiState.value.copy(scanabilityWarnings = result.warnings)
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
        val project = _uiState.value.project
        if (_uiState.value.saveState == SaveState.UNSAVED && project != null) {
            viewModelScope.launch { repo.update(project) }
        }
    }
}
