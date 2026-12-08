package dev.quickqr.anupam.feature.create

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.quickqr.anupam.core.database.QuickQrDatabase
import dev.quickqr.anupam.core.database.repository.QrProjectRepository
import dev.quickqr.anupam.core.model.ErrorCorrection
import dev.quickqr.anupam.core.model.EyeBallStyle
import dev.quickqr.anupam.core.model.EyeStyle
import dev.quickqr.anupam.core.model.LogoClearZoneShape
import dev.quickqr.anupam.core.model.ModuleStyle
import dev.quickqr.anupam.core.model.QrAnimationConfig
import dev.quickqr.anupam.core.model.QrAnimationEffect
import dev.quickqr.anupam.core.model.QrBrush
import dev.quickqr.anupam.core.model.QrProject
import dev.quickqr.anupam.core.model.QrSettings
import dev.quickqr.anupam.core.model.QrType
import dev.quickqr.anupam.core.qr.QrSvgCatalog
import dev.quickqr.anupam.core.qr.QrTypeEncoder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

enum class CreateStyleMode(val title: String, val studioTab: String?) {
    DEFAULT("Standard", null),
    SHAPES("QR Shapes", "MODULES"),
    ANIMATED("Animated", "CANVAS"),
    BACKGROUND("Colors & BG", "COLORS"),
    LOGO("App Logo", "CENTER")
}

data class CreateUiState(
    val step: Int = 0,
    val selectedType: QrType? = null,
    val styleMode: CreateStyleMode = CreateStyleMode.DEFAULT,
    val fields: Map<String, String> = emptyMap(),
    val error: String? = null,
    val isLoading: Boolean = false
)

class CreateViewModel(application: Application) : AndroidViewModel(application) {
    private val database = QuickQrDatabase.getInstance(application)
    private val repo = QrProjectRepository(database)

    private val _uiState = MutableStateFlow(CreateUiState())
    val uiState: StateFlow<CreateUiState> = _uiState

    fun applyInitialArgs(typeName: String?, styleName: String?) {
        val styleMode = CreateStyleMode.entries.firstOrNull {
            it.name.equals(styleName, ignoreCase = true)
        } ?: CreateStyleMode.DEFAULT
        val type = QrType.entries.firstOrNull {
            it.name.equals(typeName, ignoreCase = true)
        }
        if (type != null) {
            _uiState.value = CreateUiState(
                step = 1,
                selectedType = type,
                styleMode = styleMode
            )
        } else if (styleMode != CreateStyleMode.DEFAULT) {
            _uiState.value = _uiState.value.copy(styleMode = styleMode)
        }
    }

    fun selectStyleMode(mode: CreateStyleMode) {
        _uiState.value = _uiState.value.copy(styleMode = mode)
    }

    fun selectType(type: QrType) {
        _uiState.value = _uiState.value.copy(
            selectedType = type,
            step = 1,
            fields = emptyMap(),
            error = null
        )
    }

    fun updateField(key: String, value: String) {
        _uiState.value = _uiState.value.copy(
            fields = _uiState.value.fields + (key to value),
            error = null
        )
    }

    fun back() {
        if (_uiState.value.step > 0) {
            _uiState.value = _uiState.value.copy(step = _uiState.value.step - 1)
        }
    }

    fun createProject(onCreated: (Long, String?) -> Unit) {
        val type = _uiState.value.selectedType ?: return
        val styleMode = _uiState.value.styleMode
        val fields = _uiState.value.fields
        val encodedData = QrTypeEncoder.encode(type, fields)

        if (encodedData.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "Please fill in the required fields.")
            return
        }

        val iconDef = QrSvgCatalog.forQrType(type)
        val initialSettings = when (styleMode) {
            CreateStyleMode.SHAPES -> QrSettings(
                errorCorrection = ErrorCorrection.H,
                moduleStyle = ModuleStyle.LIQUID,
                liquidCornerRadius = 0.44f,
                eyeStyle = EyeStyle.ROUNDED,
                eyeBallStyle = EyeBallStyle.CIRCLE,
                fgColor = 0xFF0369A1,
                moduleBrush = QrBrush.LinearGradient(listOf(0xFF0284C7, 0xFF0369A1), 45f),
                eyeFrameColor = 0xFF0284C7,
                eyeBallColor = 0xFF0369A1
            )
            CreateStyleMode.ANIMATED -> QrSettings(
                errorCorrection = ErrorCorrection.H,
                moduleStyle = ModuleStyle.DOTS,
                eyeStyle = EyeStyle.ROUNDED,
                eyeBallStyle = EyeBallStyle.CIRCLE,
                fgColor = 0xFF4F46E5,
                moduleBrush = QrBrush.LinearGradient(listOf(0xFF4F46E5, 0xFF7C3AED), 135f),
                animationConfig = QrAnimationConfig(effect = QrAnimationEffect.MODULE_REVEAL)
            )
            CreateStyleMode.BACKGROUND -> QrSettings(
                errorCorrection = ErrorCorrection.H,
                moduleStyle = ModuleStyle.ROUNDED,
                eyeStyle = EyeStyle.ROUNDED,
                eyeBallStyle = EyeBallStyle.ROUNDED,
                fgColor = 0xFF111827,
                bgColor = 0xFFFFFFFF
            )
            CreateStyleMode.LOGO -> QrSettings(
                errorCorrection = ErrorCorrection.H,
                moduleStyle = ModuleStyle.ROUNDED,
                eyeStyle = EyeStyle.ROUNDED,
                eyeBallStyle = EyeBallStyle.CIRCLE,
                centerIcon = iconDef.key,
                centerIconColor = iconDef.brandColor,
                centerIconBgColor = 0xFFFFFFFF,
                logoClearZoneShape = LogoClearZoneShape.CIRCLE,
                logoPlateBorderColor = iconDef.brandColor,
                logoPlateBorderWidth = 2.5f
            )
            CreateStyleMode.DEFAULT -> QrSettings(
                errorCorrection = ErrorCorrection.H,
                centerIcon = iconDef.key,
                centerIconColor = iconDef.brandColor,
                centerIconBgColor = 0xFFFFFFFF,
                logoClearZoneShape = LogoClearZoneShape.CIRCLE,
                logoPlateBorderColor = iconDef.brandColor,
                logoPlateBorderWidth = 2f
            )
        }

        _uiState.value = _uiState.value.copy(isLoading = true)
        viewModelScope.launch {
            val project = QrProject(
                name = QrTypeEncoder.defaultProjectName(type),
                qrType = type,
                encodedData = encodedData,
                qrSettings = initialSettings
            )
            val id = repo.save(project)
            _uiState.value = _uiState.value.copy(isLoading = false)
            onCreated(id, styleMode.studioTab)
        }
    }
}
