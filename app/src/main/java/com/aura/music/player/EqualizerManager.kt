package com.aura.music.player

import android.content.Context
import android.content.SharedPreferences
import android.media.audiofx.Equalizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EqBand(val index: Int, val centerHz: Int, val level: Int)

data class EqState(
    val available: Boolean = false,
    val enabled: Boolean = false,
    val minLevel: Int = -1500,
    val maxLevel: Int = 1500,
    val bands: List<EqBand> = emptyList(),
    val presets: List<String> = emptyList()
)

object EqualizerManager {
    private var prefs: SharedPreferences? = null
    private var eq: Equalizer? = null
    private val _state = MutableStateFlow(EqState())
    val state: StateFlow<EqState> = _state.asStateFlow()

    fun init(context: Context) {
        prefs = context.getSharedPreferences("equalizer", Context.MODE_PRIVATE)
    }

    @Synchronized
    fun attach(sessionId: Int) {
        release()
        if (sessionId <= 0) return
        try {
            val e = Equalizer(0, sessionId)
            val range = e.bandLevelRange
            val min = range[0].toInt()
            val max = range[1].toInt()
            val saved = prefs?.getString("levels", null)?.split(",")?.mapNotNull { it.toIntOrNull() }
            for (i in 0 until e.numberOfBands.toInt()) {
                saved?.getOrNull(i)?.let { e.setBandLevel(i.toShort(), it.coerceIn(min, max).toShort()) }
            }
            e.enabled = prefs?.getBoolean("enabled", false) ?: false
            eq = e
            publish()
        } catch (t: Throwable) {
            eq = null
            _state.value = EqState()
        }
    }

    @Synchronized
    fun release() {
        try { eq?.release() } catch (_: Throwable) {}
        eq = null
        _state.value = EqState()
    }

    private fun publish() {
        val e = eq ?: return
        val range = e.bandLevelRange
        val bands = (0 until e.numberOfBands.toInt()).map { i ->
            EqBand(i, e.getCenterFreq(i.toShort()) / 1000, e.getBandLevel(i.toShort()).toInt())
        }
        val presets = (0 until e.numberOfPresets.toInt()).map { e.getPresetName(it.toShort()) }
        _state.value = EqState(true, e.enabled, range[0].toInt(), range[1].toInt(), bands, presets)
        prefs?.edit()
            ?.putString("levels", bands.joinToString(",") { it.level.toString() })
            ?.putBoolean("enabled", e.enabled)
            ?.apply()
    }

    @Synchronized
    fun enable(value: Boolean) {
        val e = eq ?: return
        try { e.enabled = value; publish() } catch (_: Throwable) {}
    }

    @Synchronized
    fun setBandLevel(index: Int, level: Int) {
        val e = eq ?: return
        try {
            val st = _state.value
            e.setBandLevel(index.toShort(), level.coerceIn(st.minLevel, st.maxLevel).toShort())
            publish()
        } catch (_: Throwable) {}
    }

    @Synchronized
    fun usePreset(index: Int) {
        val e = eq ?: return
        try { e.usePreset(index.toShort()); publish() } catch (_: Throwable) {}
    }

    @Synchronized
    fun reset() {
        val e = eq ?: return
        try {
            for (i in 0 until e.numberOfBands.toInt()) e.setBandLevel(i.toShort(), 0)
            publish()
        } catch (_: Throwable) {}
    }
}
