package dev.quickqr.anupam.feature.create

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.quickqr.anupam.core.model.QrType
import dev.quickqr.anupam.core.ui.components.QuickQrTopBar

@Composable
fun CreateScreen(
    onNavigateBack: () -> Unit,
    onProjectCreated: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CreateViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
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
                0 -> QrTypePicker(onTypeSelected = viewModel::selectType)
                1 -> DataEntryForm(
                    type = uiState.selectedType ?: QrType.CUSTOM,
                    fields = uiState.fields,
                    error = uiState.error,
                    onFieldChange = viewModel::updateField,
                    onGenerate = { viewModel.createProject(onProjectCreated) },
                    isLoading = uiState.isLoading
                )
            }
        }
    }
}

@Composable
private fun QrTypePicker(onTypeSelected: (QrType) -> Unit) {
    val types = QrType.entries.toList()
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(types) { type ->
            Card(
                onClick = { onTypeSelected(type) },
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    dev.quickqr.anupam.core.ui.components.QrTypeBadge(
                        type = type,
                        size = 46.dp,
                        iconSize = 24.dp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = type.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun DataEntryForm(
    type: QrType,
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

        if (error != null) {
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        Spacer(Modifier.height(8.dp))

        Button(
            onClick = onGenerate,
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
            } else {
                Text("Generate QR", style = MaterialTheme.typography.titleSmall)
            }
        }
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
