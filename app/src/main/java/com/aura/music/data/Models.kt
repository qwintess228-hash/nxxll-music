package com.aura.music.data

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val uri: String,
    val artworkUri: String?,
    val durationMs: Long,
    val isLocal: Boolean
)

data class LrcLine(val timeMs: Long, val text: String)

sealed class LyricsState {
    object Loading : LyricsState()
    object None : LyricsState()
    data class Found(val plain: String, val synced: List<LrcLine>) : LyricsState()
}
