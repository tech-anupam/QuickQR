package dev.quickqr.anupam.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.quickqr.anupam.feature.create.CreateScreen
import dev.quickqr.anupam.feature.home.HomeScreen
import dev.quickqr.anupam.feature.myqr.MyQrScreen
import dev.quickqr.anupam.feature.scanner.ScannerScreen
import dev.quickqr.anupam.feature.settings.SettingsScreen
import dev.quickqr.anupam.feature.studio.StudioScreen
import dev.quickqr.anupam.feature.trash.TrashScreen

@Composable
fun QuickQrApp() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }

    val showBottomBar = currentRoute in BottomNavItem.entries.map { it.route }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                QuickQrBottomBar(
                    navController = navController,
                    currentRoute = currentRoute,
                    onScanClick = { navController.navigate(Routes.SCANNER) }
                )
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(paddingValues)
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onCreateClick = { navController.navigate(Routes.CREATE) },
                    onProjectClick = { id -> navController.navigate(Routes.studioRoute(id)) },
                    onScanClick = { navController.navigate(Routes.SCANNER) }
                )
            }
            composable(Routes.MY_QR) {
                MyQrScreen(
                    onProjectClick = { id -> navController.navigate(Routes.studioRoute(id)) },
                    onCreateClick = { navController.navigate(Routes.CREATE) }
                )
            }
            composable(Routes.TRASH) {
                TrashScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen()
            }
            composable(Routes.SCANNER) {
                ScannerScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onSaveAsProject = { navController.navigate(Routes.CREATE) }
                )
            }
            composable(Routes.CREATE) {
                CreateScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onProjectCreated = { id ->
                        navController.popBackStack()
                        navController.navigate(Routes.studioRoute(id))
                    }
                )
            }
            composable(
                route = Routes.STUDIO,
                arguments = listOf(navArgument("projectId") { type = NavType.LongType })
            ) { backStackEntry ->
                val projectId = backStackEntry.arguments?.getLong("projectId") ?: -1L
                StudioScreen(
                    projectId = projectId,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
private fun QuickQrBottomBar(
    navController: NavController,
    currentRoute: String?,
    onScanClick: () -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        NavigationBar(
            modifier = Modifier.align(Alignment.BottomCenter),
            tonalElevation = 2.dp
        ) {
            val items = BottomNavItem.entries.toList()

            items.take(2).forEach { item ->
                NavigationBarItem(
                    selected = currentRoute == item.route,
                    onClick = {
                        navController.navigate(item.route) {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    icon = {
                        Icon(
                            imageVector = if (currentRoute == item.route) item.selectedIcon else item.icon,
                            contentDescription = item.label
                        )
                    },
                    label = { Text(item.label, style = MaterialTheme.typography.labelSmall) }
                )
            }

            NavigationBarItem(
                selected = false,
                onClick = {},
                enabled = false,
                icon = { Box(modifier = Modifier.size(48.dp)) },
                label = { Text("Scan", style = MaterialTheme.typography.labelSmall) }
            )

            items.drop(2).forEach { item ->
                NavigationBarItem(
                    selected = currentRoute == item.route,
                    onClick = {
                        navController.navigate(item.route) {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    icon = {
                        Icon(
                            imageVector = if (currentRoute == item.route) item.selectedIcon else item.icon,
                            contentDescription = item.label
                        )
                    },
                    label = { Text(item.label, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        val fabScale by animateFloatAsState(targetValue = 1f, animationSpec = spring(), label = "fab_scale")

        FloatingActionButton(
            onClick = onScanClick,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-16).dp)
                .size(56.dp)
                .scale(fabScale),
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp, pressedElevation = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.QrCodeScanner,
                contentDescription = "Scan QR",
                modifier = Modifier.size(28.dp),
                tint = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}
