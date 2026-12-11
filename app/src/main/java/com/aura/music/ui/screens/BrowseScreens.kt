package com.aura.music.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.aura.music.MainViewModel
import com.aura.music.ui.components.ScreenHeader
import com.aura.music.ui.components.TrackColumn

@Composable
fun LibraryScreen(vm: MainViewModel) {
    val ctx = LocalContext.current
    val perm = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(ctx, perm) == PackageManager.PERMISSION_GRANTED) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(granted) { if (granted) vm.loadLocal() }

    val tracks by vm.localTracks.collectAsState()
    val loading by vm.localLoading.collectAsState()
    var filter by remember { mutableStateOf("") }
    val shown = remember(tracks, filter) {
        if (filter.isBlank()) tracks
        else tracks.filter { it.title.contains(filter, true) || it.artist.contains(filter, true) || it.album.contains(filter, true) }
    }

    if (!granted) {
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Rounded.LibraryMusic, null, Modifier.size(72.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(16.dp))
            Text("Доступ к музыке", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            Text(
                "Разрешите доступ к аудиофайлам, чтобы найти MP3, FLAC, WAV и AAC на устройстве.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
            Button(onClick = { launcher.launch(perm) }, shape = RoundedCornerShape(24.dp)) { Text("Разрешить") }
        }
        return
    }

    TrackColumn(
        tracks = shown, vm = vm,
        emptyText = if (loading) "Сканирование…" else "Музыка не найдена",
        modifier = Modifier.fillMaxSize()
    ) {
        Column {
            ScreenHeader("Библиотека", "${tracks.size} треков на устройстве") {
                IconButton(onClick = { vm.shuffleAll(shown) }) { Icon(Icons.Rounded.Shuffle, "Перемешать") }
                IconButton(onClick = { vm.loadLocal() }) { Icon(Icons.Rounded.Refresh, "Обновить") }
            }
            OutlinedTextField(
                value = filter, onValueChange = { filter = it },
                placeholder = { Text("Фильтр по названию, исполнителю, альбому") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true, shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            )
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 24.dp))
        }
    }
}

@Composable
fun OnlineScreen(vm: MainViewModel) {
    val results by vm.onlineResults.collectAsState()
    val loading by vm.onlineLoading.collectAsState()
    val error by vm.onlineError.collectAsState()
    val savedQuery by vm.onlineQuery.collectAsState()
    var query by remember { mutableStateOf(savedQuery) }
    LaunchedEffect(Unit) { if (results.isEmpty()) vm.searchOnline(savedQuery) }

    TrackColumn(
        tracks = results, vm = vm,
        emptyText = error ?: if (loading) "Загрузка…" else "Ничего не найдено",
        modifier = Modifier.fillMaxSize()
    ) {
        Column {
            ScreenHeader("Онлайн", if (savedQuery.isBlank()) "Популярное в Audius — треки целиком" else "Результаты: $savedQuery")
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                placeholder = { Text("Поиск треков, исполнителей") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { query = ""; vm.searchOnline("") }) { Icon(Icons.Rounded.Close, "Очистить") }
                },
                singleLine = true, shape = RoundedCornerShape(28.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { vm.searchOnline(query) }),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            )
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 24.dp))
        }
    }
}

@Composable
fun FavoritesScreen(vm: MainViewModel) {
    val favs by vm.favorites.collectAsState()
    TrackColumn(
        tracks = favs, vm = vm,
        emptyText = "Здесь появятся треки, отмеченные сердечком",
        modifier = Modifier.fillMaxSize()
    ) {
        ScreenHeader("Избранное", "${favs.size} треков") {
            IconButton(onClick = { vm.shuffleAll(favs) }) { Icon(Icons.Rounded.Shuffle, "Перемешать") }
        }
    }
}
