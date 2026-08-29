package dev.quickqr.anupam.core.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FullColorPickerSection(
    label: String,
    currentColor: Color,
    onColorSelected: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showModal by remember { mutableStateOf(false) }

    val defaultSwatches = listOf(
        0xFF000000, 0xFF1A1826, 0xFF6C47FF, 0xFFFF6B35, 0xFF00C896,
        0xFF00B0FF, 0xFFE91E63, 0xFFFFD600, 0xFF9C27B0, 0xFFFFFFFF
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(currentColor)
                        .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                )
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = { showModal = true },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Filled.ColorLens, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Custom", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            defaultSwatches.forEach { colorLong ->
                val c = Color(colorLong)
                val isSelected = currentColor.toArgb().toLong() and 0xFFFFFFFFL == colorLong
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(c)
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            shape = CircleShape
                        )
                        .clickable { onColorSelected(colorLong) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        val checkTint = if (colorLong == 0xFFFFFFFFL || colorLong == 0xFFFFD600L) Color.Black else Color.White
                        Icon(Icons.Filled.Check, null, tint = checkTint, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }

    if (showModal) {
        ModalBottomSheet(
            onDismissRequest = { showModal = false },
            sheetState = rememberModalBottomSheetState(),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            CustomColorPickerDialog(
                initialColor = currentColor,
                onColorConfirmed = {
                    onColorSelected(it)
                    showModal = false
                }
            )
        }
    }
}

@Composable
fun CustomColorPickerDialog(
    initialColor: Color,
    onColorConfirmed: (Long) -> Unit
) {
    val hsv = remember(initialColor) {
        val hsvArray = FloatArray(3)
        android.graphics.Color.colorToHSV(initialColor.toArgb(), hsvArray)
        hsvArray
    }

    var hue by remember { mutableFloatStateOf(hsv[0]) }
    var saturation by remember { mutableFloatStateOf(hsv[1]) }
    var value by remember { mutableFloatStateOf(hsv[2]) }

    val activeColor = remember(hue, saturation, value) {
        val argb = android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, value))
        Color(argb)
    }

    var hexText by remember(activeColor) {
        val hex = "#%06X".format(activeColor.toArgb() and 0xFFFFFF)
        mutableStateOf(hex)
    }

    Column(modifier = Modifier.padding(24.dp).fillMaxWidth()) {
        Text("Custom Color Picker", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(activeColor)
                    .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            )
            Spacer(Modifier.width(16.dp))
            OutlinedTextField(
                value = hexText,
                onValueChange = { input ->
                    hexText = input
                    if (input.startsWith("#") && (input.length == 7 || input.length == 9)) {
                        runCatching {
                            val parsed = android.graphics.Color.parseColor(input)
                            val newHsv = FloatArray(3)
                            android.graphics.Color.colorToHSV(parsed, newHsv)
                            hue = newHsv[0]
                            saturation = newHsv[1]
                            value = newHsv[2]
                        }
                    }
                },
                label = { Text("HEX Code") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )
        }

        Spacer(Modifier.height(20.dp))

        Text("Hue: ${hue.toInt()}°", style = MaterialTheme.typography.bodySmall)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Red, Color.Yellow, Color.Green,
                            Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                        )
                    )
                )
        )
        Slider(
            value = hue,
            onValueChange = { hue = it },
            valueRange = 0f..360f,
            colors = SliderDefaults.colors(thumbColor = activeColor)
        )

        Spacer(Modifier.height(8.dp))

        Text("Saturation: ${(saturation * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
        Slider(
            value = saturation,
            onValueChange = { saturation = it },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(thumbColor = activeColor)
        )

        Spacer(Modifier.height(8.dp))

        Text("Brightness: ${(value * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
        Slider(
            value = value,
            onValueChange = { value = it },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(thumbColor = activeColor)
        )

        Spacer(Modifier.height(20.dp))

        androidx.compose.material3.Button(
            onClick = {
                val argb = activeColor.toArgb().toLong() and 0xFFFFFFFFL
                onColorConfirmed(argb)
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Apply Color")
        }
        Spacer(Modifier.height(16.dp))
    }
}
