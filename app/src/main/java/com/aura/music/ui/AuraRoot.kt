package com.aura.music.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.aura.music.MainViewModel
import com.aura.music.ui.components.MiniPlayer
import com.aura.music.ui.screens.*

private data class Tab(val route: String, val label: String, val icon: ImageVector)

@Composable
fun AuraRoot(vm: MainViewModel) {
    val nav = rememberNavController()
    val current by vm.player.current.collectAsState()
    var expanded by rememberSaveable { mutableStateOf(false) }
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route ?: "library"
    BackHandler(enabled = expanded) { expanded = false }

    val tabs = listOf(
        Tab("library", "Моя музыка", Icons.Rounded.LibraryMusic),
        Tab("online", "Онлайн", Icons.Rounded.Cloud),
        Tab("favorites", "Избранное", Icons.Rounded.Favorite),
        Tab("playlists", "Плейлисты", Icons.AutoMirrored.Rounded.QueueMusic),
        Tab("settings", "Настройки", Icons.Rounded.Settings)
    )

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                Column {
                    AnimatedVisibility(visible = current != null && !expanded) {
                        MiniPlayer(vm, onClick = { expanded = true })
                    }
                    NavigationBar {
                        tabs.forEach { tab ->
                            val selected = route == tab.route ||
                                (tab.route == "playlists" && (route == "history" || route.startsWith("playlist/"))) ||
                                (tab.route == "settings" && route == "equalizer")
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    nav.navigate(tab.route) {
                                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon, tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }
            }
        ) { inner ->
            NavHost(nav, startDestination = "library", modifier = Modifier.padding(inner)) {
                composable("library") { LibraryScreen(vm) }
                composable("online") { OnlineScreen(vm) }
                composable("favorites") { FavoritesScreen(vm) }
                composable("playlists") { PlaylistsScreen(vm, nav) }
                composable("history") { HistoryScreen(vm, nav) }
                composable(
                    "playlist/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.LongType })
                ) { entry -> PlaylistDetailScreen(vm, entry.arguments?.getLong("id") ?: 0L, nav) }
                composable("settings") { SettingsScreen(vm, nav) }
                composable("equalizer") { EqualizerScreen(nav) }
            }
        }

        AnimatedVisibility(
            visible = expanded && current != null,
            enter = slideInVertically(tween(450, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(300)),
            exit = slideOutVertically(tween(350, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(250))
        ) {
            PlayerScreen(
                vm = vm,
                onClose = { expanded = false },
                onOpenEq = {
                    expanded = false
                    nav.navigate("equalizer") { launchSingleTop = true }
                }
            )
        }
    }
    AddToPlaylistDialog(vm)
}
