package com.aura.music.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.aura.music.MainViewModel
import com.aura.music.data.toTrack
import com.aura.music.ui.components.ScreenHeader
import com.aura.music.ui.components.TrackColumn

@Composable
fun PlaylistsScreen(vm: MainViewModel, nav: NavController) {
    val playlists by vm.playlists.collectAsState()
    var showCreate by remember { mutableStateOf(false) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            ScreenHeader("Плейлисты", "${playlists.size} шт.") {
                FilledTonalButton(onClick = { showCreate = true }) {
                    Icon(Icons.Rounded.Add, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Новый")
                }
            }
        }
        item {
            ListCard(Icons.Rounded.History, "История прослушиваний", "Последние 200 треков") { nav.navigate("history") }
        }
        items(playlists) { p ->
            ListCard(Icons.AutoMirrored.Rounded.QueueMusic, p.name, "${p.trackCount} треков") { nav.navigate("playlist/${p.id}") }
        }
    }
    if (showCreate) NameDialog("Новый плейлист", onDismiss = { showCreate = false }) {
        vm.createPlaylist(it); showCreate = false
    }
}

@Composable
private fun ListCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Surface(
        shape = shape, color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(Modifier.clickable(onClick = onClick).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(56.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun NameDialog(title: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name, onValueChange = { name = it }, singleLine = true,
                placeholder = { Text("Название") }, shape = RoundedCornerShape(20.dp)
            )
        },
        confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { onConfirm(name) }) { Text("Создать") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
        shape = RoundedCornerShape(32.dp)
    )
}

@Composable
fun PlaylistDetailScreen(vm: MainViewModel, id: Long, nav: NavController) {
    val rows by remember(id) { vm.playlistTracks(id) }.collectAsState(initial = emptyList())
    val playlists by vm.playlists.collectAsState()
    val name = playlists.firstOrNull { it.id == id }?.name ?: "Плейлист"
    val tracks = remember(rows) { rows.map { it.toTrack() } }
    var confirmDelete by remember { mutableStateOf(false) }

    TrackColumn(
        tracks = tracks, vm = vm, emptyText = "Плейлист пуст. Добавляйте треки через меню ⋮",
        modifier = Modifier.fillMaxSize(),
        onRemove = { index -> vm.removeFromPlaylist(rows[index].rowId) }
    ) {
        ScreenHeader(name, "${tracks.size} треков") {
            IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Назад") }
            IconButton(onClick = { vm.shuffleAll(tracks) }) { Icon(Icons.Rounded.Shuffle, "Перемешать") }
            IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Rounded.Delete, "Удалить плейлист") }
        }
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Удалить плейлист?") },
        text = { Text("Плейлист «$name» будет удалён.") },
        confirmButton = {
            TextButton(onClick = { confirmDelete = false; vm.deletePlaylist(id); nav.popBackStack() }) { Text("Удалить") }
        },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Отмена") } },
        shape = RoundedCornerShape(32.dp)
    )
}

@Composable
fun HistoryScreen(vm: MainViewModel, nav: NavController) {
    val history by vm.history.collectAsState()
    TrackColumn(
        tracks = history, vm = vm, emptyText = "История пока пуста",
        modifier = Modifier.fillMaxSize()
    ) {
        ScreenHeader("История", "${history.size} треков") {
            IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Назад") }
            IconButton(onClick = { vm.clearHistory() }) { Icon(Icons.Rounded.Delete, "Очистить") }
        }
    }
}

@Composable
fun AddToPlaylistDialog(vm: MainViewModel) {
    val track by vm.playlistPickerTrack.collectAsState()
    val playlists by vm.playlists.collectAsState()
    val t = track ?: return
    var creating by remember { mutableStateOf(false) }
    if (creating) {
        NameDialog("Новый плейлист", onDismiss = { creating = false }) {
            vm.createPlaylist(it, t); creating = false; vm.playlistPickerTrack.value = null
        }
        return
    }
    AlertDialog(
        onDismissRequest = { vm.playlistPickerTrack.value = null },
        title = { Text("Добавить в плейлист") },
        text = {
            LazyColumn {
                item {
                    ListItem(
                        headlineContent = { Text("Создать новый…") },
                        leadingContent = { Icon(Icons.Rounded.Add, null) },
                        modifier = Modifier.clickable { creating = true }
                    )
                }
                items(playlists) { p ->
                    ListItem(
                        headlineContent = { Text(p.name) },
                        supportingContent = { Text("${p.trackCount} треков") },
                        leadingContent = { Icon(Icons.AutoMirrored.Rounded.QueueMusic, null) },
                        modifier = Modifier.clickable {
                            vm.addToPlaylist(p.id, t); vm.playlistPickerTrack.value = null
                        }
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = { vm.playlistPickerTrack.value = null }) { Text("Отмена") } },
        shape = RoundedCornerShape(32.dp)
    )
}
