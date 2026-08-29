package dev.quickqr.anupam.feature.studio

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.quickqr.anupam.core.model.ErrorCorrection
import dev.quickqr.anupam.core.model.ExportFormat
import dev.quickqr.anupam.core.model.EyeBallStyle
import dev.quickqr.anupam.core.model.EyeStyle
import dev.quickqr.anupam.core.model.ModuleStyle
import dev.quickqr.anupam.core.model.QrFrameStyle
import dev.quickqr.anupam.core.model.QrProject
import dev.quickqr.anupam.core.qr.QrEncoder
import dev.quickqr.anupam.core.qr.QrRenderer
import dev.quickqr.anupam.core.ui.components.FullColorPickerSection
import dev.quickqr.anupam.core.ui.components.QuickQrTopBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioScreen(
    projectId: Long,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StudioViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(projectId) { viewModel.loadProject(projectId) }

    LaunchedEffect(uiState.exportResult) {
        val path = uiState.exportResult ?: return@LaunchedEffect
        val file = File(path)
        if (file.exists()) {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "*/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share QR"))
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            StudioTopBar(
                project = uiState.project,
                saveState = uiState.saveState,
                onBack = onNavigateBack,
                onSave = viewModel::saveNow,
                onExport = { viewModel.showExportSheet(true) }
            )
        }
    ) { paddingValues ->
        val project = uiState.project
        if (project == null) {
            Box(Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (uiState.scanabilityWarnings.isNotEmpty()) {
                ScanabilityWarning(warnings = uiState.scanabilityWarnings)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                QrPreviewCard(
                    project = project,
                    modifier = Modifier.size(240.dp)
                )
            }

            StudioTabs(
                activeTab = uiState.activeTab,
                onTabSelected = viewModel::setActiveTab
            )

            StudioPropertiesPanel(
                project = project,
                activeTab = uiState.activeTab,
                viewModel = viewModel,
                modifier = Modifier.weight(1f)
            )
        }

        if (uiState.showExportSheet) {
            ExportBottomSheet(
                isExporting = uiState.isExporting,
                onDismiss = { viewModel.showExportSheet(false) },
                onExport = { format, size, transparent ->
                    viewModel.exportProject(context, format, size, transparent)
                }
            )
        }
    }
}

@Composable
private fun StudioTopBar(
    project: QrProject?,
    saveState: SaveState,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onExport: () -> Unit
) {
    QuickQrTopBar(
        title = project?.name ?: "Design Studio",
        onBack = onBack,
        actions = {
            Text(
                text = when (saveState) {
                    SaveState.SAVED -> "Saved"
                    SaveState.SAVING -> "Saving..."
                    SaveState.UNSAVED -> "Unsaved"
                },
                style = MaterialTheme.typography.labelSmall,
                color = when (saveState) {
                    SaveState.SAVED -> MaterialTheme.colorScheme.tertiary
                    SaveState.SAVING -> MaterialTheme.colorScheme.onSurfaceVariant
                    SaveState.UNSAVED -> MaterialTheme.colorScheme.secondary
                },
                modifier = Modifier.padding(end = 4.dp)
            )
            IconButton(onClick = onSave) { Icon(Icons.Filled.Save, contentDescription = "Save") }
            IconButton(onClick = onExport) { Icon(Icons.Filled.Share, contentDescription = "Export") }
        }
    )
}

@Composable
private fun QrPreviewCard(
    project: QrProject,
    modifier: Modifier = Modifier
) {
    val bitmapState = produceState<android.graphics.Bitmap?>(
        initialValue = null,
        key1 = project.encodedData,
        key2 = project.qrSettings
    ) {
        value = withContext(Dispatchers.Default) {
            runCatching {
                val matrix = QrEncoder.encode(project.encodedData, 600, project.qrSettings.errorCorrection)
                QrRenderer.renderToBitmap(matrix, project.qrSettings, 600)
            }.getOrNull()
        }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            val bmp = bitmapState.value
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "QR Code Preview",
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                CircularProgressIndicator(modifier = Modifier.size(32.dp))
            }
        }
    }
}

@Composable
private fun StudioTabs(
    activeTab: StudioTab,
    onTabSelected: (StudioTab) -> Unit
) {
    val tabs = listOf(
        Pair(StudioTab.FRAMES, "Frames" to Icons.Filled.ViewCarousel),
        Pair(StudioTab.MODULES, "Modules" to Icons.Filled.CropSquare),
        Pair(StudioTab.EYES, "Eyes" to Icons.Filled.RemoveRedEye),
        Pair(StudioTab.COLORS, "Colors" to Icons.Filled.ColorLens),
        Pair(StudioTab.CENTER, "Badge" to Icons.Filled.Image),
        Pair(StudioTab.CANVAS, "Settings" to Icons.Filled.Tune)
    )

    ScrollableTabRow(
        selectedTabIndex = tabs.indexOfFirst { it.first == activeTab }.coerceAtLeast(0),
        edgePadding = 12.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        tabs.forEach { (tab, info) ->
            val (title, icon) = info
            Tab(
                selected = activeTab == tab,
                onClick = { onTabSelected(tab) },
                text = { Text(title, style = MaterialTheme.typography.labelSmall) },
                icon = { Icon(icon, contentDescription = title, modifier = Modifier.size(18.dp)) }
            )
        }
    }
}

@Composable
private fun StudioPropertiesPanel(
    project: QrProject,
    activeTab: StudioTab,
    viewModel: StudioViewModel,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        when (activeTab) {
            StudioTab.FRAMES -> FramesPanel(project = project, viewModel = viewModel)
            StudioTab.MODULES -> ModulesPanel(project = project, viewModel = viewModel)
            StudioTab.EYES -> EyesPanel(project = project, viewModel = viewModel)
            StudioTab.COLORS -> ColorsPanel(project = project, viewModel = viewModel)
            StudioTab.CENTER -> CenterLogoPanel(project = project, viewModel = viewModel)
            StudioTab.CANVAS -> SettingsPanel(project = project, viewModel = viewModel)
            StudioTab.EXPORT -> {}
        }
    }
}

@Composable
private fun FramesPanel(project: QrProject, viewModel: StudioViewModel) {
    val settings = project.qrSettings

    Text("Frame Mockup Style", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(QrFrameStyle.entries.toList()) { style ->
            FilterChip(
                selected = settings.frameStyle == style,
                onClick = { viewModel.updateFrameStyle(style) },
                label = { Text(style.displayName, style = MaterialTheme.typography.labelSmall) }
            )
        }
    }

    if (settings.frameStyle != QrFrameStyle.NONE) {
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = settings.frameLabel,
            onValueChange = viewModel::updateFrameLabel,
            label = { Text("Frame Text Label") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(Modifier.height(16.dp))
        FullColorPickerSection(
            label = "Frame Background Color",
            currentColor = Color(settings.frameColor),
            onColorSelected = viewModel::updateFrameColor
        )
    }
}

@Composable
private fun ModulesPanel(project: QrProject, viewModel: StudioViewModel) {
    val settings = project.qrSettings

    Text("Module Shape Pattern", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    val rows = ModuleStyle.entries.chunked(3)
    rows.forEach { rowStyles ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            rowStyles.forEach { style ->
                FilterChip(
                    selected = settings.moduleStyle == style,
                    onClick = { viewModel.updateModuleStyle(style) },
                    label = { Text(style.name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun EyesPanel(project: QrProject, viewModel: StudioViewModel) {
    val settings = project.qrSettings

    Text("Outer Eye Frame Shape", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(EyeStyle.entries.toList()) { style ->
            FilterChip(
                selected = settings.eyeStyle == style,
                onClick = { viewModel.updateEyeStyle(style) },
                label = { Text(style.name, style = MaterialTheme.typography.labelSmall) }
            )
        }
    }

    Spacer(Modifier.height(16.dp))
    Text("Inner Eye Ball (Pupil) Shape", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(EyeBallStyle.entries.toList()) { style ->
            FilterChip(
                selected = settings.eyeBallStyle == style,
                onClick = { viewModel.updateEyeBallStyle(style) },
                label = { Text(style.name, style = MaterialTheme.typography.labelSmall) }
            )
        }
    }

    Spacer(Modifier.height(20.dp))
    FullColorPickerSection(
        label = "Eye Frame Color",
        currentColor = settings.eyeFrameColor?.let { Color(it) } ?: Color(settings.fgColor),
        onColorSelected = { viewModel.updateEyeFrameColor(it) }
    )

    Spacer(Modifier.height(16.dp))
    FullColorPickerSection(
        label = "Eye Pupil Color",
        currentColor = settings.eyeBallColor?.let { Color(it) } ?: Color(settings.fgColor),
        onColorSelected = { viewModel.updateEyeBallColor(it) }
    )
}

@Composable
private fun ColorsPanel(project: QrProject, viewModel: StudioViewModel) {
    val settings = project.qrSettings

    FullColorPickerSection(
        label = "QR Foreground Color",
        currentColor = Color(settings.fgColor),
        onColorSelected = { viewModel.updateFgColor(it) }
    )

    Spacer(Modifier.height(20.dp))

    FullColorPickerSection(
        label = "Background Color",
        currentColor = Color(settings.bgColor),
        onColorSelected = { viewModel.updateBgColor(it) }
    )

    Spacer(Modifier.height(20.dp))
    Text("Linear Gradient Presets", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    val gradientPresets = listOf(
        Pair(0xFF6C47FF, 0xFFFF6B35),
        Pair(0xFF00C896, 0xFF009688),
        Pair(0xFFE91E63, 0xFFFF9800),
        Pair(0xFF7C4DFF, 0xFF00E5FF),
        Pair(0xFF1A1826, 0xFF6C47FF)
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        gradientPresets.forEach { (start, end) ->
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(start), Color(end))))
                    .clickable { viewModel.updateGradient(start, end) }
            )
        }
        OutlinedButton(
            onClick = { viewModel.updateGradient(null, null) },
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 10.dp)
        ) {
            Text("Clear", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun CenterLogoPanel(project: QrProject, viewModel: StudioViewModel) {
    val settings = project.qrSettings

    Text("Center Badge Symbol", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))

    val badges = listOf("None", "Link", "WiFi", "UPI", "WhatsApp", "Star", "Heart")
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(badges) { badge ->
            val isNone = badge == "None"
            val selected = if (isNone) settings.centerIcon == null else settings.centerIcon.equals(badge, ignoreCase = true)
            FilterChip(
                selected = selected,
                onClick = { viewModel.updateCenterIcon(if (isNone) null else badge) },
                label = { Text(badge, style = MaterialTheme.typography.labelSmall) }
            )
        }
    }

    if (settings.centerIcon != null) {
        Spacer(Modifier.height(16.dp))
        Text("Badge Background Shape", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val shapes = listOf(
                "ROUNDED_SQUARE" to "Rounded Square",
                "CIRCLE" to "Circle",
                "HEXAGON" to "Hexagon"
            )
            shapes.forEach { (shapeKey, shapeLabel) ->
                FilterChip(
                    selected = settings.centerBadgeShape == shapeKey,
                    onClick = { viewModel.updateCenterBadgeShape(shapeKey) },
                    label = { Text(shapeLabel, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        FullColorPickerSection(
            label = "Badge Icon Color",
            currentColor = Color(settings.centerIconColor),
            onColorSelected = viewModel::updateCenterIconColor
        )

        Spacer(Modifier.height(16.dp))
        FullColorPickerSection(
            label = "Badge Background Color",
            currentColor = Color(settings.centerIconBgColor),
            onColorSelected = viewModel::updateCenterIconBgColor
        )
    }
}

@Composable
private fun SettingsPanel(
    project: QrProject,
    viewModel: StudioViewModel
) {
    val settings = project.qrSettings

    Text("Margin Padding: ${settings.margin}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Slider(
        value = settings.margin.toFloat(),
        onValueChange = { viewModel.updateMargin(it.toInt()) },
        valueRange = 0f..8f,
        steps = 7
    )

    Spacer(Modifier.height(16.dp))
    Text("Error Correction Level", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(6.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(ErrorCorrection.entries.toList()) { ec ->
            FilterChip(
                selected = settings.errorCorrection == ec,
                onClick = { viewModel.updateErrorCorrection(ec) },
                label = { Text(ec.name, style = MaterialTheme.typography.labelSmall) }
            )
        }
    }
}

@Composable
private fun ScanabilityWarning(warnings: List<String>) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = warnings.first(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                overflow = TextOverflow.Ellipsis,
                maxLines = 2
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExportBottomSheet(
    isExporting: Boolean,
    onDismiss: () -> Unit,
    onExport: (ExportFormat, Int, Boolean) -> Unit
) {
    var selectedFormat by remember { mutableStateOf(ExportFormat.PNG) }
    var selectedSize by remember { mutableStateOf(1024) }
    var transparentBg by remember { mutableStateOf(false) }
    val sizes = listOf(512, 1024, 2048, 4096)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text("Export QR Design", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))

            Text("Format", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ExportFormat.entries.toList()) { format ->
                    FilterChip(
                        selected = selectedFormat == format,
                        onClick = { selectedFormat = format },
                        label = { Text(format.name) }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("Resolution", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sizes) { size ->
                    FilterChip(
                        selected = selectedSize == size,
                        onClick = { selectedSize = size },
                        label = { Text("${size}px") }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Checkbox(
                    checked = transparentBg,
                    onCheckedChange = { transparentBg = it }
                )
                Text("Transparent background", style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { onExport(selectedFormat, selectedSize, transparentBg) },
                enabled = !isExporting,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isExporting) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Filled.Share, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Export & Share")
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
