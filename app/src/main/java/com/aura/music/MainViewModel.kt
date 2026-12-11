package com.aura.music

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aura.music.data.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val aura = app as AuraApp
    val settings = aura.settings
    val player = aura.player
    private val dao = aura.db.dao()
    private val local = aura.localRepo
    private val online = aura.onlineRepo

    val localTracks = MutableStateFlow<List<Track>>(emptyList())
    val localLoading = MutableStateFlow(false)

    val onlineResults = MutableStateFlow<List<Track>>(emptyList())
    val onlineLoading = MutableStateFlow(false)
    val onlineError = MutableStateFlow<String?>(null)
    val onlineQuery = MutableStateFlow("")
    private var searchJob: Job? = null

    val favorites: StateFlow<List<Track>> = dao.favorites().map { l -> l.map { it.toTrack() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val favoriteIds: StateFlow<Set<String>> = favorites.map { l -> l.map { it.id }.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())
    val playlists: StateFlow<List<PlaylistInfo>> = dao.playlists()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val history: StateFlow<List<Track>> = dao.history().map { l -> l.map { it.toTrack() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val lyrics = MutableStateFlow<LyricsState>(LyricsState.None)
    private var lyricsJob: Job? = null

    val playlistPickerTrack = MutableStateFlow<Track?>(null)

    init {
        viewModelScope.launch {
            player.current.filterNotNull().distinctUntilChangedBy { it.id }.collect { t ->
                dao.deleteHistoryByTrack(t.id)
                dao.insertHistory(t.toHistory())
                loadLyrics(t)
            }
        }
    }

    fun loadLocal() {
        if (localLoading.value) return
        viewModelScope.launch {
            localLoading.value = true
            try {
                localTracks.value = local.scan()
            } finally {
                localLoading.value = false
            }
        }
    }

    fun searchOnline(query: String) {
        onlineQuery.value = query
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            onlineLoading.value = true
            onlineError.value = null
            try {
                onlineResults.value = if (query.isBlank()) online.trending() else online.search(query.trim())
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                onlineError.value = "Не удалось загрузить: ${e.message ?: "ошибка сети"}"
            } finally {
                onlineLoading.value = false
            }
        }
    }

    private fun loadLyrics(track: Track) {
        lyricsJob?.cancel()
        lyrics.value = LyricsState.Loading
        lyricsJob = viewModelScope.launch { lyrics.value = online.lyrics(track) }
    }

    fun play(tracks: List<Track>, index: Int) = player.play(tracks, index)

    fun shuffleAll(tracks: List<Track>) {
        if (tracks.isNotEmpty()) player.play(tracks, tracks.indices.random(), shuffle = true)
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch {
            if (track.id in favoriteIds.value) dao.removeFavorite(track.id) else dao.addFavorite(track.toFavorite())
        }
    }

    fun createPlaylist(name: String, thenAdd: Track? = null) {
        viewModelScope.launch {
            val id = dao.insertPlaylist(PlaylistEntity(name = name.trim(), createdAt = System.currentTimeMillis()))
            if (thenAdd != null) dao.insertPlaylistTrack(thenAdd.toPlaylistTrack(id))
        }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch {
            dao.deletePlaylistTracks(id)
            dao.deletePlaylist(id)
        }
    }

    fun addToPlaylist(playlistId: Long, track: Track) {
        viewModelScope.launch { dao.insertPlaylistTrack(track.toPlaylistTrack(playlistId)) }
    }

    fun playlistTracks(id: Long): Flow<List<PlaylistTrackEntity>> = dao.playlistTracks(id)

    fun removeFromPlaylist(rowId: Long) {
        viewModelScope.launch { dao.removePlaylistTrack(rowId) }
    }

    fun clearHistory() {
        viewModelScope.launch { dao.clearHistory() }
    }
}
