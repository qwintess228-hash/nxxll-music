package com.aura.music

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import coil.ImageLoader
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.request.Options
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AudioArtFetcher(private val context: Context, private val uri: Uri) : Fetcher {

    override suspend fun fetch(): FetchResult? {
        val bmp = withContext(Dispatchers.IO) { load() } ?: return null
        return DrawableResult(
            drawable = BitmapDrawable(context.resources, bmp),
            isSampled = false,
            dataSource = DataSource.DISK
        )
    }

    private fun decode(bytes: ByteArray, target: Int = 1000): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= target && bounds.outHeight / (sample * 2) >= target) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun load(): Bitmap? {
        val segs = uri.pathSegments
        val id = segs.getOrNull(segs.size - 2)?.toLongOrNull() ?: return null
        val media = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)

        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(context, media)
            r.embeddedPicture?.let { bytes -> decode(bytes)?.let { return it } }
        } catch (_: Exception) {
        } finally {
            try { r.release() } catch (_: Exception) {}
        }

        if (Build.VERSION.SDK_INT >= 29) {
            try {
                return context.contentResolver.loadThumbnail(media, Size(800, 800), null)
            } catch (_: Exception) {
            }
        }
        return try {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        } catch (_: Exception) {
            null
        }
    }

    class Factory(private val context: Context) : Fetcher.Factory<Uri> {
        override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher? {
            return if (data.scheme == "content" && data.authority == "media" && data.lastPathSegment == "albumart")
                AudioArtFetcher(context, data) else null
        }
    }
}
