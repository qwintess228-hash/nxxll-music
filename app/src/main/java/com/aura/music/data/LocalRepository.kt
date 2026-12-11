package com.aura.music.data

import android.content.Context
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LocalRepository(private val context: Context) {

    private val allowed = setOf("mp3", "flac", "wav", "aac", "m4a", "ogg", "opus")

    suspend fun scan(): List<Track> = withContext(Dispatchers.IO) {
        val out = ArrayList<Track>()
        val collection = if (Build.VERSION.SDK_INT >= 29)
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        else MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DISPLAY_NAME
        )
        val selection = "${MediaStore.Audio.Media.DURATION} >= 15000"
        val order = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        context.contentResolver.query(collection, projection, selection, null, order)?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val nameCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            while (c.moveToNext()) {
                val name = c.getString(nameCol) ?: ""
                val ext = name.substringAfterLast('.', "").lowercase()
                if (ext !in allowed) continue
                val id = c.getLong(idCol)
                val uri = android.content.ContentUris.withAppendedId(collection, id).toString()
                val artist = c.getString(artistCol)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Неизвестный исполнитель"
                val album = c.getString(albumCol)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Неизвестный альбом"
                out.add(
                    Track(
                        id = "local:$id",
                        title = c.getString(titleCol)?.takeIf { it.isNotBlank() } ?: name.substringBeforeLast('.'),
                        artist = artist,
                        album = album,
                        uri = uri,
                        artworkUri = "content://media/external/audio/media/$id/albumart",
                        durationMs = c.getLong(durCol),
                        isLocal = true
                    )
                )
            }
        }
        out
    }
}
