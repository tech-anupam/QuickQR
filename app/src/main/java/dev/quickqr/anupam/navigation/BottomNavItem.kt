package dev.quickqr.anupam.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.ui.graphics.vector.ImageVector

enum class BottomNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
) {
    HOME(Routes.HOME, "Home", Icons.Outlined.Home, Icons.Rounded.Home),
    MY_QR(Routes.MY_QR, "My QR", Icons.Outlined.QrCode2, Icons.Rounded.QrCode2),
    SCAN(Routes.SCANNER, "Scan", Icons.Outlined.QrCodeScanner, Icons.Rounded.QrCodeScanner),
    TRASH(Routes.TRASH, "Trash", Icons.Rounded.DeleteOutline, Icons.Rounded.Delete)
}
