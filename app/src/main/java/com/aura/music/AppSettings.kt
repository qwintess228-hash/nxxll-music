package com.aura.music

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(prefs.getInt("theme", 0))
    val themeMode: StateFlow<Int> = _themeMode.asStateFlow()
    private val _dynamicColor = MutableStateFlow(prefs.getBoolean("dynamic", true))
    val dynamicColor: StateFlow<Boolean> = _dynamicColor.asStateFlow()
    private val _playerColors = MutableStateFlow(prefs.getBoolean("playerColors", true))
    val playerColors: StateFlow<Boolean> = _playerColors.asStateFlow()

    fun setThemeMode(v: Int) { _themeMode.value = v; prefs.edit().putInt("theme", v).apply() }
    fun setDynamicColor(v: Boolean) { _dynamicColor.value = v; prefs.edit().putBoolean("dynamic", v).apply() }
    fun setPlayerColors(v: Boolean) { _playerColors.value = v; prefs.edit().putBoolean("playerColors", v).apply() }
}
