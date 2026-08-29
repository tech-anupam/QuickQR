package dev.quickqr.anupam.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CurrencyBitcoin
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.quickqr.anupam.core.model.QrType

@Composable
fun QrTypeBadge(
    type: QrType,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    iconSize: Dp = 24.dp
) {
    val (icon, gradient) = getTypeVisuals(type)

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(Brush.linearGradient(gradient)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = type.displayName,
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
}

fun getTypeVisuals(type: QrType): Pair<ImageVector, List<Color>> {
    return when (type) {
        QrType.URL -> Icons.Filled.Link to listOf(Color(0xFF2979FF), Color(0xFF1565C0))
        QrType.TEXT -> Icons.AutoMirrored.Filled.Notes to listOf(Color(0xFF78909C), Color(0xFF455A64))
        QrType.PHONE -> Icons.Filled.Phone to listOf(Color(0xFF00B0FF), Color(0xFF0091EA))
        QrType.SMS -> Icons.Filled.Sms to listOf(Color(0xFF00E676), Color(0xFF00C853))
        QrType.EMAIL -> Icons.Filled.Email to listOf(Color(0xFFFF5252), Color(0xFFD50000))
        QrType.WIFI -> Icons.Filled.Wifi to listOf(Color(0xFF7C4DFF), Color(0xFF651FFF))
        QrType.CONTACT -> Icons.Filled.Person to listOf(Color(0xFFFF4081), Color(0xFFC51162))
        QrType.LOCATION -> Icons.Filled.LocationOn to listOf(Color(0xFFFF6E40), Color(0xFFFF3D00))
        QrType.UPI -> Icons.Filled.CurrencyRupee to listOf(Color(0xFF00E5FF), Color(0xFF00B4D8))
        QrType.WHATSAPP -> Icons.AutoMirrored.Filled.Chat to listOf(Color(0xFF25D366), Color(0xFF128C7E))
        QrType.INSTAGRAM -> Icons.Filled.CameraAlt to listOf(Color(0xFFE040FB), Color(0xFFFF5252))
        QrType.YOUTUBE -> Icons.Filled.PlayCircle to listOf(Color(0xFFFF1744), Color(0xFFD50000))
        QrType.TELEGRAM -> Icons.AutoMirrored.Filled.Send to listOf(Color(0xFF00B0FF), Color(0xFF0288D1))
        QrType.CALENDAR -> Icons.Filled.Event to listOf(Color(0xFFFFAB00), Color(0xFFFF6D00))
        QrType.APP_LINK -> Icons.Filled.Android to listOf(Color(0xFF64DD17), Color(0xFF33691E))
        QrType.BITCOIN -> Icons.Filled.CurrencyBitcoin to listOf(Color(0xFFFFD600), Color(0xFFFF9100))
        QrType.VCARD -> Icons.Filled.Badge to listOf(Color(0xFFAA00FF), Color(0xFF7B1FA2))
        QrType.PLAIN_NUMBER -> Icons.Filled.Numbers to listOf(Color(0xFF6C47FF), Color(0xFF3B28B0))
        QrType.CUSTOM -> Icons.Filled.Code to listOf(Color(0xFFFF6B35), Color(0xFFE65100))
    }
}
