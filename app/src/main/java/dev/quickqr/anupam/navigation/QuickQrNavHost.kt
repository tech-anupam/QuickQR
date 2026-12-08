package dev.quickqr.anupam.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

    val topLevelRoutes = remember {
        setOf(Routes.HOME, Routes.MY_QR, Routes.TRASH)
    }
    val showBottomBar = currentRoute in topLevelRoutes

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                QuickQrPillBottomBar(
                    navController = navController,
                    currentRoute = currentRoute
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
                    onCreateClick = { navController.navigate(Routes.createRoute()) },
                    onProjectClick = { id -> navController.navigate(Routes.studioRoute(id)) },
                    onScanClick = { navController.navigate(Routes.SCANNER) },
                    onSettingsClick = { navController.navigate(Routes.SETTINGS) },
                    onQuickTypeClick = { qrType ->
                        navController.navigate(Routes.createRoute(type = qrType.name))
                    },
                    onQuickStyleClick = { styleKey ->
                        navController.navigate(Routes.createRoute(style = styleKey))
                    }
                )
            }
            composable(Routes.MY_QR) {
                MyQrScreen(
                    onProjectClick = { id -> navController.navigate(Routes.studioRoute(id)) },
                    onCreateClick = { navController.navigate(Routes.createRoute()) }
                )
            }
            composable(Routes.TRASH) {
                TrashScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable(Routes.SCANNER) {
                ScannerScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onSaveAsProject = { navController.navigate(Routes.createRoute()) }
                )
            }
            composable(
                route = Routes.CREATE,
                arguments = listOf(
                    navArgument("type") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("style") { type = NavType.StringType; nullable = true; defaultValue = null }
                )
            ) { backStackEntry ->
                val initialType = backStackEntry.arguments?.getString("type")
                val initialStyle = backStackEntry.arguments?.getString("style")
                CreateScreen(
                    initialType = initialType,
                    initialStyle = initialStyle,
                    onNavigateBack = { navController.popBackStack() },
                    onProjectCreated = { id ->
                        navController.popBackStack()
                        navController.navigate(Routes.studioRoute(id))
                    },
                    onProjectCreatedWithTab = { id, tab ->
                        navController.popBackStack()
                        navController.navigate(Routes.studioRoute(id, tab))
                    }
                )
            }
            composable(
                route = Routes.STUDIO,
                arguments = listOf(
                    navArgument("projectId") { type = NavType.LongType },
                    navArgument("tab") { type = NavType.StringType; nullable = true; defaultValue = null }
                )
            ) { backStackEntry ->
                val projectId = backStackEntry.arguments?.getLong("projectId") ?: -1L
                val initialTab = backStackEntry.arguments?.getString("tab")
                StudioScreen(
                    projectId = projectId,
                    initialTab = initialTab,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
private fun QuickQrPillBottomBar(
    navController: NavController,
    currentRoute: String?
) {
    val items = BottomNavItem.entries
    val selectedIndex = items.indexOfFirst { it.route == currentRoute }.let { idx ->
        if (idx >= 0) idx else 0
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(14.dp, RoundedCornerShape(50), ambientColor = Color(0xFF4F46E5).copy(alpha = 0.16f))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), RoundedCornerShape(50))
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
            ) {
                val slotWidth = maxWidth / items.size
                val indicatorOffset by animateDpAsState(
                    targetValue = slotWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = 0.74f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "pill_nav_offset"
                )

                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(slotWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF4F46E5), Color(0xFF6C47FF))
                            )
                        )
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { idx, item ->
                        val isSelected = idx == selectedIndex
                        val contentColor by animateColorAsState(
                            targetValue = if (isSelected) Color.White else Color(0xFF64748B),
                            animationSpec = tween(180),
                            label = "pill_tint_$idx"
                        )
                        val popScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.03f else 0.96f,
                            animationSpec = spring(dampingRatio = 0.72f),
                            label = "pill_scale_$idx"
                        )
                        val interaction = remember { MutableInteractionSource() }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    scaleX = popScale
                                    scaleY = popScale
                                }
                                .clip(RoundedCornerShape(50))
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null
                                ) {
                                    if (item == BottomNavItem.SCAN) {
                                        navController.navigate(Routes.SCANNER)
                                    } else {
                                        navController.navigate(item.route) {
                                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isSelected) item.selectedIcon else item.icon,
                                contentDescription = item.label,
                                tint = contentColor,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = item.label,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
