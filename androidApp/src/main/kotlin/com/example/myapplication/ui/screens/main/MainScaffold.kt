package com.example.myapplication.ui.screens.main

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CandlestickChart
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.myapplication.ui.LocalBrowseOnly
import com.example.myapplication.ui.LocalContainer
import com.example.myapplication.ui.screens.legal.LegalScreen
import com.example.myapplication.ui.components.GameNoticeHost
import com.example.myapplication.ui.screens.asset.AssetScreen
import com.example.myapplication.ui.screens.learn.LearnScreen
import com.example.myapplication.ui.screens.learn.LessonScreen
import com.example.myapplication.ui.screens.markets.MarketsScreen
import com.example.myapplication.ui.screens.portfolio.PortfolioScreen
import com.example.myapplication.ui.screens.profile.ProfileScreen
import com.example.myapplication.ui.screens.progress.ProgressScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class Tab(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

private val browseTabs = setOf("markets", "learn", "profile")

private val allTabs = listOf(
    Tab("markets", "Rynki", Icons.Outlined.CandlestickChart, Icons.Filled.CandlestickChart),
    Tab("portfolio", "Portfel", Icons.Outlined.PieChart, Icons.Filled.PieChart),
    Tab("progress", "Wyzwania", Icons.Outlined.EmojiEvents, Icons.Filled.EmojiEvents),
    Tab("learn", "Akademia", Icons.Outlined.School, Icons.Filled.School),
    Tab("profile", "Profil", Icons.Outlined.AccountCircle, Icons.Filled.AccountCircle),
)

fun NavHostController.openAsset(symbol: String) = navigate("asset/${Uri.encode(symbol)}")

@Composable
fun MainScaffold() {
    val container = LocalContainer.current
    val browseOnly = LocalBrowseOnly.current
    val tabs = if (browseOnly) allTabs.filter { it.route in browseTabs } else allTabs
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val scope = rememberCoroutineScope()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        scope.launch { runCatching { container.session.onAppForeground() } }
    }
    LaunchedEffect(Unit) {
        while (true) {
            runCatching { container.session.refreshPortfolio() }
            delay(60_000)
        }
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (tabs.any { it.route == route }) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, tonalElevation = 0.dp) {
                        tabs.forEach { tab ->
                            val selected = route == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    nav.navigate(tab.route) {
                                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                            )
                        }
                    }
                }
            },
        ) { padding ->
            val bottomOnly = PaddingValues(bottom = padding.calculateBottomPadding())
            NavHost(
                nav,
                startDestination = "markets",
                modifier = Modifier.padding(bottomOnly).consumeWindowInsets(bottomOnly),
            ) {
                composable("markets") { MarketsScreen(onOpenAsset = { nav.openAsset(it) }) }
                composable("portfolio") {
                    PortfolioScreen(onOpenAsset = { nav.openAsset(it) }, onGoToMarkets = { nav.navigate("markets") })
                }
                composable("progress") { ProgressScreen(onOpenLearn = { nav.navigate("learn") }) }
                composable("learn") { LearnScreen(onOpenLesson = { nav.navigate("lesson/$it") }) }
                composable("profile") { ProfileScreen(onOpenLegal = { nav.navigate("legal/$it") }) }
                composable("legal/{doc}", arguments = listOf(navArgument("doc") { type = NavType.StringType })) { e ->
                    LegalScreen(docId = e.arguments?.getString("doc").orEmpty(), onBack = { nav.popBackStack() })
                }
                composable("asset/{symbol}", arguments = listOf(navArgument("symbol") { type = NavType.StringType })) { e ->
                    val symbol = Uri.decode(e.arguments?.getString("symbol").orEmpty())
                    AssetScreen(symbol = symbol, onBack = { nav.popBackStack() })
                }
                composable("lesson/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
                    LessonScreen(lessonId = e.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() })
                }
            }
        }
        GameNoticeHost(container.game)
    }
}