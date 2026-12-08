package dev.quickqr.anupam.feature.studio

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.quickqr.anupam.core.model.CanvasElement
import dev.quickqr.anupam.core.model.ColorMapPattern
import dev.quickqr.anupam.core.model.ErrorCorrection
import dev.quickqr.anupam.core.model.EyeBallStyle
import dev.quickqr.anupam.core.model.EyeStyle
import dev.quickqr.anupam.core.model.LogoClearZoneShape
import dev.quickqr.anupam.core.model.ModuleSizeMode
import dev.quickqr.anupam.core.model.ModuleStyle
import dev.quickqr.anupam.core.model.QrAnimationEffect
import dev.quickqr.anupam.core.model.QrBrush
import dev.quickqr.anupam.core.model.QrFrameStyle
import dev.quickqr.anupam.core.model.QrProject
import dev.quickqr.anupam.core.model.QrTemplatePresets
import dev.quickqr.anupam.core.qr.ModuleShapeRegistry
import dev.quickqr.anupam.core.qr.QrBrushEvaluator
import dev.quickqr.anupam.core.qr.QrCodeCanvas
import dev.quickqr.anupam.core.qr.QrSceneBuilder
import dev.quickqr.anupam.core.qr.QrSvgCatalog
import dev.quickqr.anupam.core.qr.QrSvgCategory
import dev.quickqr.anupam.core.ui.components.CustomColorPickerDialog
import dev.quickqr.anupam.core.ui.components.DashedUploadPill
import dev.quickqr.anupam.core.ui.components.EmeraldToggleSwitch
import dev.quickqr.anupam.core.ui.components.HexColorPill
import dev.quickqr.anupam.core.ui.components.PillStepper
import dev.quickqr.anupam.core.ui.components.QrSvgIcon
import dev.quickqr.anupam.core.ui.components.SegmentedCapsuleToggle
import java.io.File
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class BrushMode(val label: String) {
    SOLID("Solid"),
    LINEAR("Linear"),
    RADIAL("Radial"),
    SWEEP("Sweep"),
    MAP("Map"),
    IMAGE("Image")
}

private data class ColorThemePalette(
    val id: String,
    val name: String,
    val fg: Long,
    val eyeFrame: Long,
    val eyeBall: Long,
    val bg: Long = 0xFFFFFFFF,
    val brush: QrBrush? = null
)

@Composable
internal fun TemplatesPanel(project: QrProject, viewModel: StudioViewModel) {
    Text("Tap a Ready-Made Look", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(4.dp))
    Text(
        "Applies matching colors, shapes, and frame in one tap",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(12.dp))

    val rows = remember { QrTemplatePresets.all.chunked(2) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { preset ->
                    val isSelected = project.templateId == preset.id
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                },
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { viewModel.applyTemplatePreset(preset) }
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                shadowElevation = 1.dp,
                                modifier = Modifier.size(84.dp)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize().padding(4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    QrCodeCanvas(
                                        data = project.encodedData,
                                        settings = preset.qrSettings,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = preset.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = preset.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ShapesPanel(
    project: QrProject,
    selectedTarget: EyeTarget,
    viewModel: StudioViewModel
) {
    val settings = project.qrSettings
    val dotStyles = remember {
        listOf(
            ModuleStyle.SQUARE to "Classic",
            ModuleStyle.ROUNDED to "Smooth",
            ModuleStyle.LIQUID to "Liquid",
            ModuleStyle.DOTS to "Dots",
            ModuleStyle.SOFT_DOTS to "Pebbles",
            ModuleStyle.SQUIRCLE to "Squircle",
            ModuleStyle.DIAMOND to "Diamond",
            ModuleStyle.STAR to "Star",
            ModuleStyle.HEXAGON to "Hex",
            ModuleStyle.CROSS to "Plus",
            ModuleStyle.HORIZONTAL_BARS to "H-Bars",
            ModuleStyle.VERTICAL_BARS to "V-Bars"
        )
    }

    Text("QR Pattern Style", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(dotStyles, key = { it.first.name }) { (style, label) ->
            val selected = settings.moduleStyle == style
            ShapePreviewCard(
                label = label,
                selected = selected,
                onClick = { viewModel.updateModuleStyle(style) }
            ) { color ->
                DrawModulePreviewGlyph(style = style, color = color)
            }
        }
    }

    if (settings.moduleStyle == ModuleStyle.LIQUID) {
        Spacer(Modifier.height(10.dp))
        Text(
            "Wave Smoothness: ${(settings.liquidCornerRadius * 100).roundToInt()}%",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
        )
        Slider(
            value = settings.liquidCornerRadius,
            onValueChange = viewModel::updateLiquidCornerRadius,
            valueRange = 0f..0.5f
        )
    }

    Spacer(Modifier.height(16.dp))
    val activeEye = when (selectedTarget) {
        EyeTarget.TOP_LEFT -> settings.topLeftEye
        EyeTarget.TOP_RIGHT -> settings.topRightEye
        EyeTarget.BOTTOM_LEFT -> settings.bottomLeftEye
        EyeTarget.ALL -> null
    }
    val currentFrameStyle = activeEye?.frameStyle ?: settings.eyeStyle
    val currentBallStyle = activeEye?.ballStyle ?: settings.eyeBallStyle

    Text("Corner Box Style", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(EyeStyle.entries.toList(), key = { it.name }) { style ->
            ShapePreviewCard(
                label = friendlyEyeName(style),
                selected = currentFrameStyle == style,
                onClick = { viewModel.updateEyeStyle(style) }
            ) { color ->
                DrawEyeFramePreviewGlyph(style = style, color = color)
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    Text("Corner Center Dot", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(EyeBallStyle.entries.toList(), key = { it.name }) { style ->
            ShapePreviewCard(
                label = friendlyBallName(style),
                selected = currentBallStyle == style,
                onClick = { viewModel.updateEyeBallStyle(style) }
            ) { color ->
                DrawEyeBallPreviewGlyph(style = style, color = color)
            }
        }
    }

    Spacer(Modifier.height(16.dp))
    val hasAdvancedShapes = selectedTarget != EyeTarget.ALL ||
        settings.moduleSizeMode != ModuleSizeMode.UNIFORM ||
        settings.moduleStyle == ModuleStyle.CUSTOM ||
        settings.topLeftEye != null ||
        settings.topRightEye != null ||
        settings.bottomLeftEye != null

    ExpandableAdvancedSection(
        title = "Advanced Shape Options",
        subtitle = "Style individual corners or vary dot sizes",
        initiallyExpanded = hasAdvancedShapes
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Which Corner to Edit", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            OutlinedButton(
                onClick = viewModel::resetSelectedEye,
                shape = RoundedCornerShape(50),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset", style = MaterialTheme.typography.labelSmall)
            }
        }
        Spacer(Modifier.height(8.dp))
        SegmentedCapsuleToggle(
            items = EyeTarget.entries.map { it to it.label },
            selected = selectedTarget,
            onSelected = viewModel::selectEyeTarget
        )

        Spacer(Modifier.height(14.dp))
        Text("Dot Size Effect", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        SegmentedCapsuleToggle(
            items = ModuleSizeMode.entries.map { it to it.displayName },
            selected = settings.moduleSizeMode,
            onSelected = viewModel::updateModuleSizeMode
        )

        if (settings.moduleSizeMode != ModuleSizeMode.UNIFORM) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Effect Strength: ${(settings.moduleSizeVariationStrength * 100).roundToInt()}%",
                    style = MaterialTheme.typography.bodySmall
                )
                if (settings.moduleSizeMode == ModuleSizeMode.NOISE) {
                    FilterChip(
                        selected = false,
                        onClick = viewModel::randomizeModuleSizeSeed,
                        leadingIcon = { Icon(Icons.Filled.Casino, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text("Shuffle", style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            Slider(
                value = settings.moduleSizeVariationStrength,
                onValueChange = viewModel::updateModuleSizeStrength,
                valueRange = 0.05f..1f
            )
        }

        val customShapes = remember { ModuleShapeRegistry.all() }
        if (customShapes.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text("Special Custom Shapes", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                customShapes.forEach { customShape ->
                    val selected = settings.moduleStyle == ModuleStyle.CUSTOM &&
                        settings.customModuleShapeId == customShape.id
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.updateCustomModuleShape(customShape.id) },
                        label = { Text(customShape.displayName, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun ColorsPanel(project: QrProject, viewModel: StudioViewModel) {
    val context = LocalContext.current
    val settings = project.qrSettings

    val palettes = remember {
        listOf(
            ColorThemePalette("classic", "Classic", 0xFF111827, 0xFF111827, 0xFF111827),
            ColorThemePalette(
                "sky",
                "Sky",
                0xFF0369A1,
                0xFF0284C7,
                0xFF0369A1,
                0xFFFFFFFF,
                QrBrush.LinearGradient(listOf(0xFF0284C7, 0xFF0369A1), 45f)
            ),
            ColorThemePalette(
                "mint",
                "Mint",
                0xFF047857,
                0xFF831843,
                0xFF047857,
                0xFFFFFFFF,
                QrBrush.LinearGradient(listOf(0xFF047857, 0xFF0F766E), 135f)
            ),
            ColorThemePalette(
                "crimson",
                "Ruby",
                0xFF7F1D1D,
                0xFF7F1D1D,
                0xFFB91C1C,
                0xFFFFFFFF,
                QrBrush.LinearGradient(listOf(0xFF450A0A, 0xFFB91C1C), 45f)
            ),
            ColorThemePalette(
                "gold",
                "Gold",
                0xFF78350F,
                0xFF78350F,
                0xFF451A03,
                0xFFFFFFFF,
                QrBrush.RadialGradient(listOf(0xFF78350F, 0xFF451A03), 0.5f, 0.5f, 0.85f)
            ),
            ColorThemePalette("violet", "Violet", 0xFF4C1D95, 0xFF6D28D9, 0xFF4C1D95),
            ColorThemePalette("emerald", "Forest", 0xFF064E3B, 0xFF047857, 0xFF064E3B),
            ColorThemePalette("plum", "Berry", 0xFF534873, 0xFF534873, 0xFFB93750)
        )
    }

    Text("One-Tap Color Themes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(palettes, key = { it.id }) { palette ->
            val selected = settings.fgColor == palette.fg && settings.bgColor == palette.bg
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        viewModel.applyPalette(
                            fg = palette.fg,
                            eyeFrame = palette.eyeFrame,
                            eyeBall = palette.eyeBall,
                            bg = palette.bg,
                            brush = palette.brush
                        )
                    }
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(palette.fg), Color(palette.eyeBall))
                            )
                        )
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.White,
                            shape = CircleShape
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color(palette.eyeFrame))
                            .border(2.dp, Color.White, CircleShape)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = palette.name,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }

    Spacer(Modifier.height(16.dp))
    Text("Pick Colors", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(10.dp))

    ColorPickerPillRow(
        title = "QR Dots Color",
        colorLong = settings.fgColor,
        onColorSelected = viewModel::updateFgColor
    )
    Spacer(Modifier.height(10.dp))

    val currentEyeColor = settings.eyeFrameColor ?: settings.fgColor
    ColorPickerPillRow(
        title = "Corner Eyes Color",
        colorLong = currentEyeColor,
        onColorSelected = { picked ->
            viewModel.updateEyeFrameColor(picked)
            viewModel.updateEyeBallColor(picked)
        },
        onClear = if (settings.eyeFrameColor != null || settings.eyeBallColor != null) {
            {
                viewModel.updateEyeFrameColor(null)
                viewModel.updateEyeBallColor(null)
            }
        } else null
    )
    Spacer(Modifier.height(10.dp))

    ColorPickerPillRow(
        title = "Background Color",
        colorLong = settings.bgColor,
        onColorSelected = viewModel::updateBgColor
    )

    Spacer(Modifier.height(16.dp))
    val activeBrush = QrBrushEvaluator.effectiveModuleBrush(settings)
    val initialMode = when (activeBrush) {
        is QrBrush.Solid -> BrushMode.SOLID
        is QrBrush.LinearGradient -> BrushMode.LINEAR
        is QrBrush.RadialGradient -> BrushMode.RADIAL
        is QrBrush.SweepGradient -> BrushMode.SWEEP
        is QrBrush.PositionColorMap -> BrushMode.MAP
        is QrBrush.ImageFill -> BrushMode.IMAGE
    }

    val imageFillPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = copyImageToAppStorage(context, uri, "fill")
            if (savedPath != null) {
                viewModel.updateModuleBrush(QrBrush.ImageFill(savedPath, settings.fgColor))
            }
        }
    }

    ExpandableAdvancedSection(
        title = "Gradients & Photo Fill",
        subtitle = "Apply color fades, heatmaps, or fill dots with an image",
        initiallyExpanded = initialMode != BrushMode.SOLID
    ) {
        var selectedMode by remember(initialMode) { mutableStateOf(initialMode) }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(BrushMode.entries.toList()) { mode ->
                FilterChip(
                    selected = selectedMode == mode,
                    onClick = {
                        selectedMode = mode
                        val baseStart = settings.fgColor
                        val baseEnd = settings.gradientEndColor ?: 0xFF6C47FFL
                        when (mode) {
                            BrushMode.SOLID -> viewModel.updateModuleBrush(QrBrush.Solid(settings.fgColor))
                            BrushMode.LINEAR -> viewModel.updateModuleBrush(QrBrush.LinearGradient(listOf(baseStart, baseEnd), settings.gradientAngle))
                            BrushMode.RADIAL -> viewModel.updateModuleBrush(QrBrush.RadialGradient(listOf(baseStart, baseEnd)))
                            BrushMode.SWEEP -> viewModel.updateModuleBrush(QrBrush.SweepGradient(listOf(baseStart, baseEnd, baseStart)))
                            BrushMode.MAP -> viewModel.updateModuleBrush(
                                QrBrush.PositionColorMap(
                                    listOf(0xFF0D9488, 0xFF0369A1, 0xFF4338CA, 0xFF881337),
                                    ColorMapPattern.DIAGONAL_WAVE
                                )
                            )
                            BrushMode.IMAGE -> {
                                val existing = activeBrush as? QrBrush.ImageFill
                                if (existing != null) {
                                    viewModel.updateModuleBrush(existing)
                                } else {
                                    imageFillPicker.launch("image/*")
                                }
                            }
                        }
                    },
                    label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        when (selectedMode) {
            BrushMode.SOLID -> Unit
            BrushMode.LINEAR, BrushMode.RADIAL, BrushMode.SWEEP -> {
                val colors = when (activeBrush) {
                    is QrBrush.LinearGradient -> activeBrush.colors
                    is QrBrush.RadialGradient -> activeBrush.colors
                    is QrBrush.SweepGradient -> activeBrush.colors
                    else -> listOf(settings.fgColor, 0xFF6C47FFL)
                }
                val startColor = colors.firstOrNull() ?: settings.fgColor
                val endColor = colors.lastOrNull() ?: 0xFF6C47FFL

                GradientPresetRow(
                    presets = listOf(
                        listOf(0xFF0284C7L, 0xFF0369A1L),
                        listOf(0xFF047857L, 0xFF0F766EL),
                        listOf(0xFF450A0AL, 0xFFB91C1CL),
                        listOf(0xFF78350FL, 0xFF451A03L),
                        listOf(0xFF1A1826L, 0xFF6C47FFL)
                    ),
                    onPresetClick = { palette ->
                        val updated = when (selectedMode) {
                            BrushMode.LINEAR -> QrBrush.LinearGradient(palette, (activeBrush as? QrBrush.LinearGradient)?.angleDegrees ?: 45f)
                            BrushMode.RADIAL -> QrBrush.RadialGradient(palette)
                            else -> QrBrush.SweepGradient(palette + palette.first())
                        }
                        viewModel.updateModuleBrush(updated)
                    }
                )
                Spacer(Modifier.height(10.dp))
                ColorPickerPillRow(
                    title = "Start Color",
                    colorLong = startColor,
                    onColorSelected = { c ->
                        val updated = when (selectedMode) {
                            BrushMode.LINEAR -> QrBrush.LinearGradient(listOf(c, endColor), (activeBrush as? QrBrush.LinearGradient)?.angleDegrees ?: 45f)
                            BrushMode.RADIAL -> QrBrush.RadialGradient(listOf(c, endColor))
                            else -> QrBrush.SweepGradient(listOf(c, endColor, c))
                        }
                        viewModel.updateModuleBrush(updated)
                    }
                )
                Spacer(Modifier.height(8.dp))
                ColorPickerPillRow(
                    title = "End Color",
                    colorLong = endColor,
                    onColorSelected = { c ->
                        val updated = when (selectedMode) {
                            BrushMode.LINEAR -> QrBrush.LinearGradient(listOf(startColor, c), (activeBrush as? QrBrush.LinearGradient)?.angleDegrees ?: 45f)
                            BrushMode.RADIAL -> QrBrush.RadialGradient(listOf(startColor, c))
                            else -> QrBrush.SweepGradient(listOf(startColor, c, startColor))
                        }
                        viewModel.updateModuleBrush(updated)
                    }
                )
                if (selectedMode == BrushMode.LINEAR) {
                    val angle = (activeBrush as? QrBrush.LinearGradient)?.angleDegrees ?: 45f
                    Spacer(Modifier.height(8.dp))
                    Text("Angle: ${angle.roundToInt()} deg", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = angle,
                        onValueChange = { deg -> viewModel.updateModuleBrush(QrBrush.LinearGradient(listOf(startColor, endColor), deg)) },
                        valueRange = 0f..360f
                    )
                }
            }
            BrushMode.MAP -> {
                val mapBrush = activeBrush as? QrBrush.PositionColorMap ?: QrBrush.PositionColorMap(
                    listOf(0xFF0D9488, 0xFF0369A1, 0xFF4338CA, 0xFF881337),
                    ColorMapPattern.DIAGONAL_WAVE
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ColorMapPattern.entries.toList()) { pattern ->
                        FilterChip(
                            selected = mapBrush.pattern == pattern,
                            onClick = { viewModel.updateModuleBrush(mapBrush.copy(pattern = pattern)) },
                            label = {
                                Text(
                                    pattern.name.lowercase().replace("_", " ").replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }
            }
            BrushMode.IMAGE -> {
                DashedUploadPill(
                    text = if (activeBrush is QrBrush.ImageFill) "Change Pattern Photo" else "Pick Photo for Dots",
                    onClick = { imageFillPicker.launch("image/*") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (activeBrush is QrBrush.ImageFill) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { viewModel.updateModuleBrush(QrBrush.Solid(settings.fgColor)) },
                        shape = RoundedCornerShape(50)
                    ) {
                        Text("Remove Photo Fill", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
internal fun FramesPanel(project: QrProject, viewModel: StudioViewModel) {
    val settings = project.qrSettings

    Text("Choose Frame", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(QrFrameStyle.entries.toList(), key = { it.name }) { frame ->
            val selected = settings.frameStyle == frame
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(74.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    )
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable { viewModel.updateFrameStyle(frame) }
                    .padding(vertical = 8.dp, horizontal = 6.dp)
            ) {
                Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                    DrawFramePreviewGlyph(
                        frame = frame,
                        accent = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = frame.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    if (settings.frameStyle != QrFrameStyle.NONE) {
        Spacer(Modifier.height(14.dp))
        Text("Quick Banner Texts", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        val suggestions = listOf("Scan Me", "Connect WiFi", "Scan & Pay", "Find Us", "View PDF", "Menu")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(suggestions) { suggestion ->
                FilterChip(
                    selected = settings.frameLabel.equals(suggestion, ignoreCase = true),
                    onClick = { viewModel.updateFrameLabel(suggestion) },
                    label = { Text(suggestion, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = settings.frameLabel,
            onValueChange = viewModel::updateFrameLabel,
            label = { Text("Custom Banner Text") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))
        ColorPickerPillRow(
            title = "Frame Color",
            colorLong = settings.frameColor,
            onColorSelected = viewModel::updateFrameColor
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CenterLogoPanel(project: QrProject, viewModel: StudioViewModel) {
    val context = LocalContext.current
    val settings = project.qrSettings

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = copyImageToAppStorage(context, uri, "logo")
            if (savedPath != null) {
                viewModel.updateLogoUri(savedPath)
            }
        }
    }

    Text("Upload Your Logo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        DashedUploadPill(
            text = if (settings.logoUri != null) "Replace Logo Photo" else "Pick Image from Phone",
            onClick = { logoPicker.launch("image/*") },
            modifier = Modifier.weight(1f)
        )
        if (settings.logoUri != null) {
            OutlinedButton(
                onClick = { viewModel.updateLogoUri(null) },
                shape = RoundedCornerShape(50)
            ) {
                Text("Remove", style = MaterialTheme.typography.labelSmall)
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("App & Brand SVG Logos", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        if (settings.centerIcon != null) {
            OutlinedButton(
                onClick = { viewModel.updateCenterIcon(null) },
                shape = RoundedCornerShape(50),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text("None", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
    Spacer(Modifier.height(8.dp))

    var selectedCategory by remember { mutableStateOf<QrSvgCategory?>(QrSvgCategory.SOCIAL) }
    val categories = remember { listOf<QrSvgCategory?>(null) + QrSvgCategory.entries }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(categories) { cat ->
            FilterChip(
                selected = selectedCategory == cat,
                onClick = { selectedCategory = cat },
                label = { Text(cat?.title ?: "All", style = MaterialTheme.typography.labelSmall) }
            )
        }
    }

    Spacer(Modifier.height(10.dp))
    val filteredIcons = remember(selectedCategory) {
        if (selectedCategory == null) QrSvgCatalog.all
        else QrSvgCatalog.all.filter { it.category == selectedCategory }
    }
    val iconRows = remember(filteredIcons) { filteredIcons.chunked(4) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        iconRows.forEach { rowIcons ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowIcons.forEach { iconDef ->
                    val selected = settings.logoUri == null && settings.centerIcon.equals(iconDef.key, ignoreCase = true)
                    val brandColor = Color(iconDef.brandColor)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (selected) brandColor.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            )
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) brandColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { viewModel.selectSvgLogo(iconDef) }
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            QrSvgIcon(
                                iconDef = iconDef,
                                tint = brandColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = iconDef.title,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                repeat(4 - rowIcons.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }

    val activeOverlay = settings.logoUri != null || settings.centerIcon != null
    if (activeOverlay) {
        Spacer(Modifier.height(14.dp))
        Text("Cutout Shape", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        val activeClearShape = QrSceneBuilder.effectiveClearZoneShape(settings)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LogoClearZoneShape.entries.forEach { shape ->
                FilterChip(
                    selected = activeClearShape == shape,
                    onClick = { viewModel.updateLogoClearZoneShape(shape) },
                    label = { Text(shape.displayName, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            text = "Logo Size: ${(settings.logoSizeRatio * 100).roundToInt()}%",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
        Slider(
            value = settings.logoSizeRatio,
            onValueChange = viewModel::updateLogoSizeRatio,
            valueRange = 0.12f..0.28f
        )

        Spacer(Modifier.height(8.dp))
        ColorPickerPillRow(
            title = "Logo Backing Color",
            colorLong = settings.logoBackgroundColor ?: settings.centerIconBgColor,
            onColorSelected = viewModel::updateCenterIconBgColor
        )
        Spacer(Modifier.height(10.dp))
        ColorPickerPillRow(
            title = "Icon / Border Color",
            colorLong = settings.centerIconColor,
            onColorSelected = { c ->
                viewModel.updateCenterIconColor(c)
                viewModel.updateLogoPlateBorderColor(c)
            }
        )

        Spacer(Modifier.height(14.dp))
        ExpandableAdvancedSection(
            title = "Advanced Logo Options",
            subtitle = "Spacing around cutout and automatic error protection",
            initiallyExpanded = false
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Cutout Padding", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                PillStepper(
                    valueLabel = "${settings.logoPadding.roundToInt()}dp",
                    onDecrement = { viewModel.updateLogoPadding(settings.logoPadding - 1f) },
                    onIncrement = { viewModel.updateLogoPadding(settings.logoPadding + 1f) },
                    canDecrement = settings.logoPadding > 0f,
                    canIncrement = settings.logoPadding < 16f
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Extra scan protection", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text(
                        "Automatically keeps logos scannable even at larger sizes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                EmeraldToggleSwitch(
                    checked = settings.autoEscalateErrorCorrection,
                    onCheckedChange = viewModel::updateAutoEscalateEc
                )
            }
        }
    }
}

@Composable
internal fun MoreSettingsPanel(project: QrProject, viewModel: StudioViewModel) {
    val settings = project.qrSettings

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text("White Border Size", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                text = if (settings.margin >= 4) "Recommended spacing (4 or higher)" else "Very narrow border",
                style = MaterialTheme.typography.bodySmall,
                color = if (settings.margin >= 4) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
            )
        }
        PillStepper(
            valueLabel = "${settings.margin}",
            onDecrement = { viewModel.updateMargin(settings.margin - 1) },
            onIncrement = { viewModel.updateMargin(settings.margin + 1) },
            canDecrement = settings.margin > 0,
            canIncrement = settings.margin < 8
        )
    }

    Spacer(Modifier.height(16.dp))
    Text("Motion Effect (for GIF Export)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    SegmentedCapsuleToggle(
        items = listOf(
            QrAnimationEffect.NONE to "Static",
            QrAnimationEffect.MODULE_REVEAL to "Reveal",
            QrAnimationEffect.GRADIENT_SHIFT to "Glow"
        ),
        selected = settings.animationConfig.effect,
        onSelected = viewModel::updateAnimationEffect
    )

    Spacer(Modifier.height(16.dp))
    Text("Extra Card Labels", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = viewModel::addTextElement,
            shape = RoundedCornerShape(50),
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Add Text", style = MaterialTheme.typography.labelMedium)
        }
        OutlinedButton(
            onClick = viewModel::addShapeElement,
            shape = RoundedCornerShape(50),
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Add Card Box", style = MaterialTheme.typography.labelMedium)
        }
    }

    val extraElements = project.elements.filter { it !is CanvasElement.QrElement }
    if (extraElements.isNotEmpty()) {
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            extraElements.forEach { el ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (el is CanvasElement.TextElement) {
                            OutlinedTextField(
                                value = el.text,
                                onValueChange = { text -> viewModel.updateTextElement(el.id, text = text) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Text("Background Card Box", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        }
                        IconButton(onClick = { viewModel.deleteElement(el.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Remove")
                        }
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(16.dp))
    ExpandableAdvancedSection(
        title = "Advanced Scan Protection",
        subtitle = "Fine-tune error tolerance or allow tight borders",
        initiallyExpanded = settings.margin < 4 || settings.allowUnsafeQuietZone
    ) {
        if (settings.margin < 4 || settings.allowUnsafeQuietZone) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Allow narrow border", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text(
                        "Lets you export with border under 4 modules",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                EmeraldToggleSwitch(
                    checked = settings.allowUnsafeQuietZone,
                    onCheckedChange = viewModel::updateAllowUnsafeQuietZone
                )
            }
            Spacer(Modifier.height(12.dp))
        }

        Text("Damage Tolerance", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            "Higher tolerance helps damaged prints still scan",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        val ecLabels = mapOf(
            ErrorCorrection.L to "Low",
            ErrorCorrection.M to "Med",
            ErrorCorrection.Q to "Good",
            ErrorCorrection.H to "Best"
        )
        SegmentedCapsuleToggle(
            items = ErrorCorrection.entries.map { it to (ecLabels[it] ?: it.name) },
            selected = settings.errorCorrection,
            onSelected = viewModel::updateErrorCorrection
        )
    }
}

@Composable
private fun ExpandableAdvancedSection(
    title: String,
    subtitle: String,
    initiallyExpanded: Boolean,
    content: @Composable () -> Unit
) {
    var expanded by remember(title) { mutableStateOf(initiallyExpanded) }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun ShapePreviewCard(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    preview: @Composable (Color) -> Unit
) {
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(68.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
    ) {
        Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
            preview(tint)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun DrawModulePreviewGlyph(style: ModuleStyle, color: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cells = 3
        val step = size.minDimension / cells
        val pad = step * 0.14f
        val d = step - pad * 2f
        val pattern = listOf(
            true, true, false,
            true, true, true,
            false, true, true
        )
        for (r in 0 until cells) {
            for (c in 0 until cells) {
                if (!pattern[r * cells + c]) continue
                val l = c * step + pad
                val t = r * step + pad
                val cx = l + d / 2f
                val cy = t + d / 2f
                when (style) {
                    ModuleStyle.SQUARE, ModuleStyle.CLASSICAL ->
                        drawRect(color, topLeft = Offset(l, t), size = Size(d, d))
                    ModuleStyle.ROUNDED, ModuleStyle.SQUIRCLE ->
                        drawRoundRect(color, topLeft = Offset(l, t), size = Size(d, d), cornerRadius = CornerRadius(d * 0.35f, d * 0.35f))
                    ModuleStyle.LIQUID -> {
                        val rightOn = c + 1 < cells && pattern[r * cells + c + 1]
                        val bottomOn = r + 1 < cells && pattern[(r + 1) * cells + c]
                        drawCircle(color, radius = d * 0.52f, center = Offset(cx, cy))
                        if (rightOn) {
                            drawRect(color, topLeft = Offset(cx, t), size = Size(step, d))
                        }
                        if (bottomOn) {
                            drawRect(color, topLeft = Offset(l, cy), size = Size(d, step))
                        }
                    }
                    ModuleStyle.DOTS, ModuleStyle.SOFT_DOTS ->
                        drawCircle(color, radius = d * 0.44f, center = Offset(cx, cy))
                    ModuleStyle.DIAMOND -> {
                        val path = Path().apply {
                            moveTo(cx, t)
                            lineTo(l + d, cy)
                            lineTo(cx, t + d)
                            lineTo(l, cy)
                            close()
                        }
                        drawPath(path, color)
                    }
                    ModuleStyle.HEXAGON -> {
                        val path = Path().apply {
                            for (i in 0 until 6) {
                                val angle = Math.toRadians((60 * i - 30).toDouble())
                                val x = cx + (d * 0.5f * cos(angle)).toFloat()
                                val y = cy + (d * 0.5f * sin(angle)).toFloat()
                                if (i == 0) moveTo(x, y) else lineTo(x, y)
                            }
                            close()
                        }
                        drawPath(path, color)
                    }
                    ModuleStyle.STAR -> {
                        val path = Path().apply {
                            for (i in 0 until 8) {
                                val rad = if (i % 2 == 0) d * 0.52f else d * 0.24f
                                val angle = Math.toRadians((45 * i - 90).toDouble())
                                val x = cx + (rad * cos(angle)).toFloat()
                                val y = cy + (rad * sin(angle)).toFloat()
                                if (i == 0) moveTo(x, y) else lineTo(x, y)
                            }
                            close()
                        }
                        drawPath(path, color)
                    }
                    ModuleStyle.CROSS -> {
                        val arm = d * 0.34f
                        drawRect(color, topLeft = Offset(cx - arm / 2f, t), size = Size(arm, d))
                        drawRect(color, topLeft = Offset(l, cy - arm / 2f), size = Size(d, arm))
                    }
                    ModuleStyle.HORIZONTAL_BARS ->
                        drawRoundRect(color, topLeft = Offset(c * step, t + d * 0.1f), size = Size(step, d * 0.8f), cornerRadius = CornerRadius(d * 0.2f, d * 0.2f))
                    ModuleStyle.VERTICAL_BARS ->
                        drawRoundRect(color, topLeft = Offset(l + d * 0.1f, r * step), size = Size(d * 0.8f, step), cornerRadius = CornerRadius(d * 0.2f, d * 0.2f))
                    ModuleStyle.CUSTOM ->
                        drawRoundRect(color, topLeft = Offset(l, t), size = Size(d, d), cornerRadius = CornerRadius(d * 0.45f, d * 0.45f))
                }
            }
        }
    }
}

@Composable
private fun DrawEyeFramePreviewGlyph(style: EyeStyle, color: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val stroke = size.minDimension * 0.16f
        val inset = stroke / 2f
        val boxSize = size.minDimension - stroke
        when (style) {
            EyeStyle.SQUARE ->
                drawRect(color, topLeft = Offset(inset, inset), size = Size(boxSize, boxSize), style = Stroke(stroke))
            EyeStyle.ROUNDED ->
                drawRoundRect(color, topLeft = Offset(inset, inset), size = Size(boxSize, boxSize), cornerRadius = CornerRadius(boxSize * 0.28f, boxSize * 0.28f), style = Stroke(stroke))
            EyeStyle.CIRCLE ->
                drawCircle(color, radius = boxSize / 2f, center = center, style = Stroke(stroke))
            EyeStyle.LEAF -> {
                val r = boxSize * 0.42f
                val path = Path().apply {
                    moveTo(inset, inset + r)
                    quadraticTo(inset, inset, inset + r, inset)
                    lineTo(inset + boxSize, inset)
                    lineTo(inset + boxSize, inset + boxSize - r)
                    quadraticTo(inset + boxSize, inset + boxSize, inset + boxSize - r, inset + boxSize)
                    lineTo(inset, inset + boxSize)
                    close()
                }
                drawPath(path, color, style = Stroke(stroke))
            }
            EyeStyle.SHIELD ->
                drawRoundRect(color, topLeft = Offset(inset, inset), size = Size(boxSize, boxSize), cornerRadius = CornerRadius(boxSize * 0.42f, boxSize * 0.18f), style = Stroke(stroke))
            EyeStyle.OCTAGON -> {
                val c = boxSize * 0.26f
                val path = Path().apply {
                    moveTo(inset + c, inset)
                    lineTo(inset + boxSize - c, inset)
                    lineTo(inset + boxSize, inset + c)
                    lineTo(inset + boxSize, inset + boxSize - c)
                    lineTo(inset + boxSize - c, inset + boxSize)
                    lineTo(inset + c, inset + boxSize)
                    lineTo(inset, inset + boxSize - c)
                    lineTo(inset, inset + c)
                    close()
                }
                drawPath(path, color, style = Stroke(stroke))
            }
        }
        drawCircle(color, radius = boxSize * 0.2f, center = center)
    }
}

@Composable
private fun DrawEyeBallPreviewGlyph(style: EyeBallStyle, color: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val d = size.minDimension * 0.62f
        val l = (size.width - d) / 2f
        val t = (size.height - d) / 2f
        val cx = size.width / 2f
        val cy = size.height / 2f
        when (style) {
            EyeBallStyle.SQUARE ->
                drawRect(color, topLeft = Offset(l, t), size = Size(d, d))
            EyeBallStyle.ROUNDED ->
                drawRoundRect(color, topLeft = Offset(l, t), size = Size(d, d), cornerRadius = CornerRadius(d * 0.32f, d * 0.32f))
            EyeBallStyle.CIRCLE ->
                drawCircle(color, radius = d / 2f, center = Offset(cx, cy))
            EyeBallStyle.DIAMOND -> {
                val path = Path().apply {
                    moveTo(cx, t)
                    lineTo(l + d, cy)
                    lineTo(cx, t + d)
                    lineTo(l, cy)
                    close()
                }
                drawPath(path, color)
            }
            EyeBallStyle.LEAF -> {
                val r = d * 0.45f
                val path = Path().apply {
                    moveTo(l, t + r)
                    quadraticTo(l, t, l + r, t)
                    lineTo(l + d, t)
                    lineTo(l + d, t + d - r)
                    quadraticTo(l + d, t + d, l + d - r, t + d)
                    lineTo(l, t + d)
                    close()
                }
                drawPath(path, color)
            }
            EyeBallStyle.STAR -> {
                val path = Path().apply {
                    for (i in 0 until 8) {
                        val rad = if (i % 2 == 0) d * 0.56f else d * 0.25f
                        val angle = Math.toRadians((45 * i - 90).toDouble())
                        val x = cx + (rad * cos(angle)).toFloat()
                        val y = cy + (rad * sin(angle)).toFloat()
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }
                drawPath(path, color)
            }
            EyeBallStyle.CROSS -> {
                val arm = d * 0.36f
                drawRect(color, topLeft = Offset(cx - arm / 2f, t), size = Size(arm, d))
                drawRect(color, topLeft = Offset(l, cy - arm / 2f), size = Size(d, arm))
            }
        }
    }
}

@Composable
private fun DrawFramePreviewGlyph(frame: QrFrameStyle, accent: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val muted = accent.copy(alpha = 0.28f)
        when (frame) {
            QrFrameStyle.NONE -> {
                drawRoundRect(muted, topLeft = Offset(w * 0.18f, h * 0.18f), size = Size(w * 0.64f, h * 0.64f), cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()), style = Stroke(1.5.dp.toPx()))
            }
            QrFrameStyle.ACTION_CARD -> {
                drawRoundRect(accent, topLeft = Offset(w * 0.12f, h * 0.08f), size = Size(w * 0.76f, h * 0.84f), cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()))
                drawRoundRect(Color.White, topLeft = Offset(w * 0.20f, h * 0.16f), size = Size(w * 0.60f, h * 0.52f), cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()))
            }
            QrFrameStyle.BOTTOM_PILL -> {
                drawRoundRect(muted, topLeft = Offset(w * 0.18f, h * 0.10f), size = Size(w * 0.64f, h * 0.58f), cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()))
                drawRoundRect(accent, topLeft = Offset(w * 0.16f, h * 0.74f), size = Size(w * 0.68f, h * 0.18f), cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()))
            }
            QrFrameStyle.TOP_BADGE -> {
                drawRoundRect(accent, topLeft = Offset(w * 0.16f, h * 0.08f), size = Size(w * 0.68f, h * 0.18f), cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()))
                drawRoundRect(muted, topLeft = Offset(w * 0.18f, h * 0.32f), size = Size(w * 0.64f, h * 0.58f), cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()))
            }
            QrFrameStyle.POLAROID -> {
                drawRoundRect(accent.copy(alpha = 0.22f), topLeft = Offset(w * 0.14f, h * 0.08f), size = Size(w * 0.72f, h * 0.84f), cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()))
                drawRect(accent, topLeft = Offset(w * 0.22f, h * 0.16f), size = Size(w * 0.56f, h * 0.48f))
            }
            QrFrameStyle.ELEGANT_BORDER -> {
                drawRoundRect(accent, topLeft = Offset(w * 0.14f, h * 0.14f), size = Size(w * 0.72f, h * 0.72f), cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()), style = Stroke(2.2.dp.toPx()))
                drawRect(muted, topLeft = Offset(w * 0.26f, h * 0.26f), size = Size(w * 0.48f, h * 0.48f))
            }
            QrFrameStyle.MODERN_CARD -> {
                drawRoundRect(accent.copy(alpha = 0.25f), topLeft = Offset(w * 0.12f, h * 0.08f), size = Size(w * 0.76f, h * 0.84f), cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()))
                drawRoundRect(accent, topLeft = Offset(w * 0.22f, h * 0.16f), size = Size(w * 0.56f, h * 0.14f), cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()))
                drawRect(muted, topLeft = Offset(w * 0.22f, h * 0.36f), size = Size(w * 0.56f, h * 0.48f))
            }
            QrFrameStyle.BALLOON_POP -> {
                drawRoundRect(accent, topLeft = Offset(w * 0.18f, h * 0.08f), size = Size(w * 0.64f, h * 0.20f), cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()))
                drawRect(muted, topLeft = Offset(w * 0.20f, h * 0.34f), size = Size(w * 0.60f, h * 0.54f))
            }
            QrFrameStyle.PHONE_MOCKUP -> {
                drawRoundRect(accent, topLeft = Offset(w * 0.22f, h * 0.06f), size = Size(w * 0.56f, h * 0.88f), cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()), style = Stroke(2.dp.toPx()))
                drawRect(muted, topLeft = Offset(w * 0.30f, h * 0.24f), size = Size(w * 0.40f, h * 0.48f))
            }
        }
    }
}

private fun friendlyEyeName(style: EyeStyle): String = when (style) {
    EyeStyle.SQUARE -> "Square"
    EyeStyle.ROUNDED -> "Rounded"
    EyeStyle.CIRCLE -> "Circle"
    EyeStyle.LEAF -> "Leaf"
    EyeStyle.SHIELD -> "Shield"
    EyeStyle.OCTAGON -> "Octagon"
}

private fun friendlyBallName(style: EyeBallStyle): String = when (style) {
    EyeBallStyle.SQUARE -> "Square"
    EyeBallStyle.ROUNDED -> "Soft"
    EyeBallStyle.CIRCLE -> "Dot"
    EyeBallStyle.DIAMOND -> "Diamond"
    EyeBallStyle.LEAF -> "Leaf"
    EyeBallStyle.STAR -> "Star"
    EyeBallStyle.CROSS -> "Plus"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColorPickerPillRow(
    title: String,
    colorLong: Long,
    onColorSelected: (Long) -> Unit,
    onClear: (() -> Unit)? = null
) {
    var showPicker by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        HexColorPill(
            colorLong = colorLong,
            onClick = { showPicker = true },
            onClear = onClear
        )
    }

    if (showPicker) {
        ModalBottomSheet(
            onDismissRequest = { showPicker = false },
            sheetState = rememberModalBottomSheetState(),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            CustomColorPickerDialog(
                initialColor = Color(colorLong),
                onColorConfirmed = { picked ->
                    onColorSelected(picked)
                    showPicker = false
                }
            )
        }
    }
}

@Composable
private fun GradientPresetRow(
    presets: List<List<Long>>,
    onPresetClick: (List<Long>) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        presets.forEach { palette ->
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(palette.map { Color(it) }))
                    .clickable { onPresetClick(palette) }
            )
        }
    }
}

private fun copyImageToAppStorage(context: Context, uri: Uri, prefix: String): String? {
    return runCatching {
        val dir = File(context.filesDir, "qr_assets")
        if (!dir.exists()) dir.mkdirs()
        val dest = File(dir, "${prefix}_${System.currentTimeMillis()}.png")
        context.contentResolver.openInputStream(uri)?.use { input ->
            dest.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        if (dest.exists() && dest.length() > 0) dest.absolutePath else null
    }.getOrNull()
}
