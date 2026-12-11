package com.aura.music.ui.screens

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.aura.music.MainViewModel
import com.aura.music.player.EqualizerManager
import com.aura.music.ui.components.ScreenHeader

@Composable
fun SettingsScreen(vm: MainViewModel, nav: NavController) {
    val mode by vm.settings.themeMode.collectAsState()
    val dynamic by vm.settings.dynamicColor.collectAsState()
    val playerColors by vm.settings.playerColors.collectAsState()
    val modes = listOf("Системная", "Светлая", "Тёмная", "AMOLED")

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
        ScreenHeader("Настройки")
        SectionCard("Тема") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(modes.size) { i ->
                    FilterChip(
                        selected = mode == i, onClick = { vm.settings.setThemeMode(i) },
                        label = { Text(modes[i]) }, shape = RoundedCornerShape(16.dp)
                    )
                }
            }
            if (Build.VERSION.SDK_INT >= 31) {
                SwitchRow("Динамические цвета (Material You)", "Цвета из обоев системы", dynamic) { vm.settings.setDynamicColor(it) }
            }
            SwitchRow("Цвета плеера из обложки", "Палитра экрана плеера строится по обложке", playerColors) { vm.settings.setPlayerColors(it) }
        }
        SectionCard("Звук") {
            Row(
                Modifier.fillMaxWidth().clickable { nav.navigate("equalizer") }.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Equalizer, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(16.dp))
                Column {
                    Text("Эквалайзер", style = MaterialTheme.typography.titleMedium)
                    Text("Полосы и пресеты", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        SectionCard("О приложении") {
            Text("Nxxll Music 1.0.0", style = MaterialTheme.typography.titleMedium)
            Text(
                "Локальная музыка через MediaStore, полные треки онлайн через Audius, тексты песен через LRCLIB.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun EqualizerScreen(nav: NavController) {
    val st by EqualizerManager.state.collectAsState()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
        ScreenHeader("Эквалайзер") {
            IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Назад") }
        }
        if (!st.available) {
            Text(
                "Эквалайзер станет доступен после запуска воспроизведения любого трека.",
                modifier = Modifier.padding(24.dp), style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
        SectionCard("Состояние") {
            SwitchRow("Включить эквалайзер", "Применяется ко всему воспроизведению", st.enabled) { EqualizerManager.enable(it) }
            TextButton(onClick = { EqualizerManager.reset() }) { Text("Сбросить полосы") }
        }
        if (st.presets.isNotEmpty()) {
            SectionCard("Пресеты") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(st.presets.size) { i ->
                        AssistChip(onClick = { EqualizerManager.usePreset(i) }, label = { Text(st.presets[i]) }, shape = RoundedCornerShape(16.dp))
                    }
                }
            }
        }
        SectionCard("Полосы") {
            st.bands.forEach { b ->
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (b.centerHz >= 1000) "%.1f кГц".format(b.centerHz / 1000f) else "${b.centerHz} Гц")
                        Text("%+.1f дБ".format(b.level / 100f), color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = b.level.toFloat(),
                        onValueChange = { EqualizerManager.setBandLevel(b.index, it.toInt()) },
                        valueRange = st.minLevel.toFloat()..st.maxLevel.toFloat(),
                        enabled = st.enabled
                    )
                }
            }
        }
        }
    }
}
