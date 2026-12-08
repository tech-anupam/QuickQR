package dev.quickqr.anupam.feature.create

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.quickqr.anupam.core.model.QrType
import dev.quickqr.anupam.core.qr.QrSvgCatalog
import dev.quickqr.anupam.core.ui.components.LayeredSvgPocketBadge
import dev.quickqr.anupam.core.ui.components.QuickQrTopBar
import dev.quickqr.anupam.core.ui.components.SparklePrimaryPillButton

private data class ComingSoonQrOption(
    val title: String,
    val svgKey: String
)

private val comingSoonOptions = listOf(
    ComingSoonQrOption("PDF File", "PDF"),
    ComingSoonQrOption("Videos", "VIDEO"),
    ComingSoonQrOption("Images", "IMAGE"),
    ComingSoonQrOption("Documents", "CODE"),
    ComingSoonQrOption("Limited-Time QR", "CLOCK"),
    ComingSoonQrOption("Dynamic QR", "LINK")
)

private data class StyleShortcutItem(
    val mode: CreateStyleMode,
    val title: String,
    val subtitle: String,
    val svgKey: String,
    val accent: Color
)

private val styleShortcutItems = listOf(
    StyleShortcutItem(CreateStyleMode.SHAPES, "QR Shapes", "Liquid & dots", "SHAPES", Color(0xFFEC4899)),
    StyleShortcutItem(CreateStyleMode.ANIMATED, "Animated QR", "GIF / WebP", "SPARKLES", Color(0xFF7C3AED)),
    StyleShortcutItem(CreateStyleMode.BACKGROUND, "Backgrounds", "Custom theme", "PALETTE", Color(0xFF0EA5E9)),
    StyleShortcutItem(CreateStyleMode.LOGO, "App Logos", "SVG badge", "QR", Color(0xFF4F46E5))
)

@Composable
fun CreateScreen(
    onNavigateBack: () -> Unit,
    onProjectCreated: (Long) -> Unit,
    modifier: Modifier = Modifier,
    initialType: String? = null,
    initialStyle: String? = null,
    onProjectCreatedWithTab: ((Long, String?) -> Unit)? = null,
    viewModel: CreateViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(initialType, initialStyle) {
        if (initialType != null || initialStyle != null) {
            viewModel.applyInitialArgs(initialType, initialStyle)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            QuickQrTopBar(
                title = when (uiState.step) {
                    0 -> "Choose QR Type"
                    1 -> uiState.selectedType?.displayName ?: "Enter Details"
                    else -> "Create QR"
                },
                onBack = {
                    if (uiState.step == 0) onNavigateBack()
                    else viewModel.back()
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (uiState.step) {
                0 -> QrTypePicker(
                    selectedStyleMode = uiState.styleMode,
                    onStyleModeSelected = viewModel::selectStyleMode,
                    onTypeSelected = viewModel::selectType
                )
                1 -> DataEntryForm(
                    type = uiState.selectedType ?: QrType.CUSTOM,
                    styleMode = uiState.styleMode,
                    fields = uiState.fields,
                    error = uiState.error,
                    onFieldChange = viewModel::updateField,
                    onGenerate = {
                        viewModel.createProject { id, tab ->
                            if (onProjectCreatedWithTab != null) {
                                onProjectCreatedWithTab(id, tab)
                            } else {
                                onProjectCreated(id)
                            }
                        }
                    },
                    isLoading = uiState.isLoading
                )
            }
        }
    }
}

@Composable
private fun QrTypePicker(
    selectedStyleMode: CreateStyleMode,
    onStyleModeSelected: (CreateStyleMode) -> Unit,
    onTypeSelected: (QrType) -> Unit
) {
    val types = remember {
        listOf(
            QrType.URL,
            QrType.WHATSAPP,
            QrType.INSTAGRAM,
            QrType.YOUTUBE,
            QrType.TELEGRAM,
            QrType.UPI,
            QrType.WIFI,
            QrType.LOCATION,
            QrType.BITCOIN,
            QrType.VCARD,
            QrType.CONTACT,
            QrType.EMAIL,
            QrType.PHONE,
            QrType.SMS,
            QrType.CALENDAR,
            QrType.APP_LINK,
            QrType.TEXT,
            QrType.PLAIN_NUMBER,
            QrType.CUSTOM
        )
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(span = { GridItemSpan(3) }) {
            Column(modifier = Modifier.padding(bottom = 6.dp)) {
                Text(
                    text = "Quick Style Mode",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Pre-pick shapes, animated export, backgrounds, or logos before entering your link",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(styleShortcutItems, key = { it.mode.name }) { item ->
                        val isSelected = selectedStyleMode == item.mode
                        val iconDef = remember(item.svgKey) {
                            QrSvgCatalog.find(item.svgKey) ?: QrSvgCatalog.forQrType(QrType.CUSTOM)
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isSelected) item.accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                            shadowElevation = if (isSelected) 0.dp else 2.dp,
                            modifier = Modifier
                                .width(114.dp)
                                .border(
                                    width = if (isSelected) 1.8.dp else 1.dp,
                                    color = if (isSelected) item.accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    val next = if (isSelected) CreateStyleMode.DEFAULT else item.mode
                                    onStyleModeSelected(next)
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                LayeredSvgPocketBadge(
                                    iconDef = iconDef,
                                    accentColor = item.accent,
                                    size = 54.dp
                                )
                                Spacer(Modifier.height(7.dp))
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) item.accent else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Select QR Type",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        items(types, key = { it.name }) { type ->
            val iconDef = remember(type) { QrSvgCatalog.forQrType(type) }
            Card(
                onClick = { onTypeSelected(type) },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 12.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    LayeredSvgPocketBadge(
                        iconDef = iconDef,
                        accentColor = Color(iconDef.brandColor),
                        size = 52.dp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = type.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        item(span = { GridItemSpan(3) }) {
            Column(modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Attachments & Smart QRs",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFE2E8F0)
                    ) {
                        Text(
                            text = "Coming Soon",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF64748B),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "PDFs, videos, images, documents & limited-time expiring QRs",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }
        }

        items(comingSoonOptions, key = { it.title }) { option ->
            val iconDef = remember(option.svgKey) {
                QrSvgCatalog.find(option.svgKey) ?: QrSvgCatalog.forQrType(QrType.CUSTOM)
            }
            Card(
                enabled = false,
                onClick = {},
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFF1F5F9),
                    disabledContainerColor = Color(0xFFF1F5F9)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.alpha(0.78f)
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 12.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    LayeredSvgPocketBadge(
                        iconDef = iconDef,
                        enabled = false,
                        size = 50.dp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = option.title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF64748B),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFE2E8F0)
                    ) {
                        Text(
                            text = "SOON",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF64748B),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DataEntryForm(
    type: QrType,
    styleMode: CreateStyleMode,
    fields: Map<String, String>,
    error: String?,
    onFieldChange: (String, String) -> Unit,
    onGenerate: () -> Unit,
    isLoading: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        if (styleMode != CreateStyleMode.DEFAULT) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            ) {
                Text(
                    text = "Quick Style Selected: ${styleMode.title}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        if (type == QrType.LOCATION) {
            LocationPickerSection(
                latText = fields["lat"] ?: "",
                lngText = fields["lng"] ?: "",
                onCoordinatesChanged = { lat, lng ->
                    onFieldChange("lat", lat)
                    onFieldChange("lng", lng)
                }
            )
        } else {
            val fieldDefs = getFieldsFor(type)
            fieldDefs.forEach { (key, label) ->
                OutlinedTextField(
                    value = fields[key] ?: "",
                    onValueChange = { onFieldChange(key, it) },
                    label = { Text(label) },
                    singleLine = key != "message" && key != "body" && key != "description",
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
            }
        }

        if (error != null) {
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        Spacer(Modifier.height(8.dp))

        SparklePrimaryPillButton(
            text = "Generate QR",
            onClick = onGenerate,
            enabled = !isLoading,
            isLoading = isLoading,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun getFieldsFor(type: QrType): List<Pair<String, String>> = when (type) {
    QrType.URL -> listOf("url" to "URL *")
    QrType.TEXT -> listOf("text" to "Text *")
    QrType.PHONE -> listOf("phone" to "Phone Number *")
    QrType.SMS -> listOf("phone" to "Phone Number *", "message" to "Message")
    QrType.EMAIL -> listOf("to" to "Email Address *", "subject" to "Subject", "body" to "Body")
    QrType.WIFI -> listOf("ssid" to "Network Name (SSID) *", "password" to "Password", "security" to "Security (WPA/WEP/None)")
    QrType.CONTACT -> listOf("name" to "Full Name *", "phone" to "Phone", "email" to "Email", "org" to "Organization", "url" to "Website")
    QrType.LOCATION -> listOf("lat" to "Latitude *", "lng" to "Longitude *")
    QrType.UPI -> listOf("upiId" to "UPI ID *", "name" to "Name *", "amount" to "Amount (optional)", "note" to "Note (optional)")
    QrType.WHATSAPP -> listOf("phone" to "Phone (with country code) *", "message" to "Pre-filled message")
    QrType.INSTAGRAM -> listOf("username" to "Instagram Username *")
    QrType.YOUTUBE -> listOf("url" to "YouTube URL *")
    QrType.TELEGRAM -> listOf("username" to "Telegram Username *")
    QrType.CALENDAR -> listOf("title" to "Event Title *", "start" to "Start (YYYYMMDDTHHmmss)", "end" to "End (YYYYMMDDTHHmmss)", "location" to "Location", "description" to "Description")
    QrType.APP_LINK -> listOf("url" to "App/Store URL *")
    QrType.BITCOIN -> listOf("address" to "Bitcoin Address *", "amount" to "Amount (BTC, optional)", "label" to "Label")
    QrType.VCARD -> listOf("name" to "Full Name *", "title" to "Job Title", "org" to "Organization", "phone" to "Phone", "email" to "Email", "url" to "Website")
    QrType.PLAIN_NUMBER -> listOf("number" to "Number *")
    QrType.CUSTOM -> listOf("data" to "Custom QR Data *")
}
