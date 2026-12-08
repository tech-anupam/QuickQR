package dev.quickqr.anupam.feature.studio

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.quickqr.anupam.core.model.ExportFormat
import dev.quickqr.anupam.core.model.QrAnimationEffect
import dev.quickqr.anupam.core.model.QrProject
import dev.quickqr.anupam.core.qr.QrCodeCanvas
import dev.quickqr.anupam.core.ui.components.EmeraldToggleSwitch
import dev.quickqr.anupam.core.ui.components.QuickQrTopBar
import dev.quickqr.anupam.core.ui.components.SegmentedCapsuleToggle
import dev.quickqr.anupam.core.ui.components.SparklePrimaryPillButton
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioScreen(
    projectId: Long,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialTab: String? = null,
    viewModel: StudioViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(projectId, initialTab) {
        viewModel.loadProject(projectId)
        viewModel.setInitialTab(initialTab)
    }

    LaunchedEffect(uiState.exportResult) {
        val path = uiState.exportResult ?: return@LaunchedEffect
        val file = File(path)
        if (file.exists()) {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val mime = when (file.extension.lowercase()) {
                "gif" -> "image/gif"
                "webp" -> "image/webp"
                "svg" -> "image/svg+xml"
                "pdf" -> "application/pdf"
                "jpg", "jpeg" -> "image/jpeg"
                else -> "image/png"
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share QR"))
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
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
            ScanStatusBanner(
                isOk = uiState.scanabilityOk,
                decodePassed = uiState.scanabilityDecodePassed,
                warnings = uiState.scanabilityWarnings,
                onAutoFix = viewModel::autoFixScannability
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                QrPreviewCard(
                    project = project,
                    modifier = Modifier.size(188.dp)
                )
            }

            StudioTabs(
                activeTab = uiState.activeTab,
                onTabSelected = viewModel::setActiveTab
            )

            StudioPropertiesPanel(
                project = project,
                activeTab = uiState.activeTab,
                selectedEyeTarget = uiState.selectedEyeTarget,
                viewModel = viewModel,
                modifier = Modifier.weight(1f)
            )
        }

        if (uiState.showExportSheet) {
            ExportBottomSheet(
                isExporting = uiState.isExporting,
                animationEffect = project.qrSettings.animationConfig.effect,
                onAnimationEffectSelected = viewModel::updateAnimationEffect,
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
private fun ScanStatusBanner(
    isOk: Boolean,
    decodePassed: Boolean,
    warnings: List<String>,
    onAutoFix: () -> Unit
) {
    val cleanOk = decodePassed && isOk && warnings.isEmpty()
    val softWarn = decodePassed && isOk && warnings.isNotEmpty()
    val containerColor = when {
        cleanOk -> Color(0xFFDCFCE7)
        softWarn -> Color(0xFFFEF3C7)
        else -> Color(0xFFFEE2E2)
    }
    val contentColor = when {
        cleanOk -> Color(0xFF166534)
        softWarn -> Color(0xFF92400E)
        else -> Color(0xFF991B1B)
    }
    val label = when {
        cleanOk -> "Ready to scan"
        softWarn -> "Scannable · May need tweaking"
        else -> "Hard to scan"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = containerColor,
                modifier = Modifier.height(34.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (cleanOk) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!cleanOk) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onAutoFix)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Auto Fix",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        if (warnings.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = friendlyScanHint(warnings.first()),
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

private fun friendlyScanHint(raw: String): String {
    val lower = raw.lowercase()
    return when {
        "dark" in lower || "invert" in lower || "contrast" in lower ->
            "Make sure the QR dots are clearly darker than the background."
        "quiet" in lower || "margin" in lower ->
            "Leave a wider clean white border around the QR code."
        "logo" in lower ->
            "Try reducing the center logo size slightly so nothing blocks the pattern."
        "decode" in lower || "scan" in lower ->
            "Cameras may struggle with this combination. Tap Auto Fix for a clean reset."
        else -> raw
    }
}

@Composable
private fun QrPreviewCard(
    project: QrProject,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            QrCodeCanvas(
                project = project,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun StudioTabs(
    activeTab: StudioTab,
    onTabSelected: (StudioTab) -> Unit
) {
    val tabs = listOf(
        Pair(StudioTab.TEMPLATES, "Templates" to Icons.Filled.AutoAwesome),
        Pair(StudioTab.MODULES, "Shapes" to Icons.Filled.GridView),
        Pair(StudioTab.COLORS, "Colors" to Icons.Filled.ColorLens),
        Pair(StudioTab.FRAMES, "Frame" to Icons.Filled.CropFree),
        Pair(StudioTab.CENTER, "Logo" to Icons.Filled.Image),
        Pair(StudioTab.CANVAS, "More" to Icons.Filled.Tune)
    )

    PrimaryScrollableTabRow(
        selectedTabIndex = tabs.indexOfFirst { it.first == activeTab }.coerceAtLeast(0),
        edgePadding = 12.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        tabs.forEach { (tab, info) ->
            val (title, icon) = info
            Tab(
                selected = activeTab == tab,
                onClick = { onTabSelected(tab) },
                text = { Text(title, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                icon = { Icon(icon, contentDescription = title, modifier = Modifier.size(18.dp)) }
            )
        }
    }
}

@Composable
private fun StudioPropertiesPanel(
    project: QrProject,
    activeTab: StudioTab,
    selectedEyeTarget: EyeTarget,
    viewModel: StudioViewModel,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        when (activeTab) {
            StudioTab.TEMPLATES -> TemplatesPanel(project = project, viewModel = viewModel)
            StudioTab.MODULES, StudioTab.EYES -> ShapesPanel(
                project = project,
                selectedTarget = selectedEyeTarget,
                viewModel = viewModel
            )
            StudioTab.COLORS -> ColorsPanel(project = project, viewModel = viewModel)
            StudioTab.FRAMES -> FramesPanel(project = project, viewModel = viewModel)
            StudioTab.CENTER -> CenterLogoPanel(project = project, viewModel = viewModel)
            StudioTab.CANVAS -> MoreSettingsPanel(project = project, viewModel = viewModel)
            StudioTab.EXPORT -> {}
        }
        Spacer(Modifier.height(24.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExportBottomSheet(
    isExporting: Boolean,
    animationEffect: QrAnimationEffect,
    onAnimationEffectSelected: (QrAnimationEffect) -> Unit,
    onDismiss: () -> Unit,
    onExport: (ExportFormat, Int, Boolean) -> Unit
) {
    var selectedFormat by remember { mutableStateOf(ExportFormat.PNG) }
    var selectedSize by remember { mutableStateOf(1024) }
    var transparentBg by remember { mutableStateOf(false) }
    val sizes = listOf(512, 1024, 2048, 4096)
    val isAnimated = selectedFormat == ExportFormat.GIF || selectedFormat == ExportFormat.ANIMATED_WEBP

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
            Text("Save & Share QR", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))

            Text("File Type", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ExportFormat.entries.toList()) { format ->
                    val label = if (format == ExportFormat.ANIMATED_WEBP) "ANIM WEBP" else format.name
                    FilterChip(
                        selected = selectedFormat == format,
                        onClick = { selectedFormat = format },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            if (isAnimated) {
                Spacer(Modifier.height(14.dp))
                Text("Motion Style", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                SegmentedCapsuleToggle(
                    items = listOf(
                        QrAnimationEffect.MODULE_REVEAL to "Reveal",
                        QrAnimationEffect.GRADIENT_SHIFT to "Color Glow"
                    ),
                    selected = if (animationEffect == QrAnimationEffect.NONE) QrAnimationEffect.MODULE_REVEAL else animationEffect,
                    onSelected = onAnimationEffectSelected
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Ends on a steady scannable frame.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            Spacer(Modifier.height(14.dp))
            Text("Quality Size", style = MaterialTheme.typography.titleSmall)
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

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Clear background", style = MaterialTheme.typography.bodyMedium)
                EmeraldToggleSwitch(
                    checked = transparentBg,
                    onCheckedChange = { transparentBg = it }
                )
            }

            Spacer(Modifier.height(20.dp))
            SparklePrimaryPillButton(
                text = "Save & Share",
                onClick = { onExport(selectedFormat, selectedSize, transparentBg) },
                enabled = !isExporting,
                isLoading = isExporting,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}
