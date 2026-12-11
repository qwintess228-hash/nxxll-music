package com.aura.music.online

import com.aura.music.data.LrcLine
import com.aura.music.data.LyricsState
import com.aura.music.data.Track
import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

data class HostsDto(val data: List<String>?)
data class TracksDto(val data: List<AudiusTrackDto>?)
data class AudiusUserDto(val name: String?)
data class ArtworkDto(
    @SerializedName("150x150") val small: String?,
    @SerializedName("480x480") val medium: String?,
    @SerializedName("1000x1000") val large: String?
)
data class AudiusTrackDto(
    val id: String?,
    val title: String?,
    val duration: Int?,
    val genre: String?,
    val user: AudiusUserDto?,
    val artwork: ArtworkDto?,
    @SerializedName("is_streamable") val isStreamable: Boolean?
)
data class LrcDto(val plainLyrics: String?, val syncedLyrics: String?)

interface AudiusApi {
    @GET
    suspend fun hosts(@Url url: String): HostsDto

    @GET
    suspend fun tracks(
        @Url url: String,
        @Query("query") query: String?,
        @Query("app_name") app: String,
        @Query("limit") limit: Int
    ): TracksDto
}

interface LrcApi {
    @GET("api/search")
    suspend fun search(@Query("q") q: String): List<LrcDto>
}

class OnlineRepository {
    private val app = "NxxllMusic"

    private val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            chain.proceed(chain.request().newBuilder().header("User-Agent", "NxxllMusic/1.0 (Android)").build())
        }
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val api: AudiusApi = Retrofit.Builder()
        .baseUrl("https://api.audius.co/")
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(AudiusApi::class.java)

    private val lrc: LrcApi = Retrofit.Builder()
        .baseUrl("https://lrclib.net/")
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(LrcApi::class.java)

    @Volatile
    private var host: String? = null

    private suspend fun resolveHost(): String {
        host?.let { return it }
        val h = try {
            api.hosts("https://api.audius.co").data?.filter { it.startsWith("http") }?.randomOrNull()
        } catch (e: Exception) {
            null
        } ?: "https://discoveryprovider.audius.co"
        host = h.trimEnd('/')
        return host!!
    }

    private suspend fun load(path: String, query: String?): List<Track> {
        var lastError: Exception? = null
        repeat(2) {
            try {
                val h = resolveHost()
                val dto = api.tracks("$h$path", query, app, 40)
                return dto.data.orEmpty().mapNotNull { it.toTrack(h) }
            } catch (e: Exception) {
                lastError = e
                host = null
            }
        }
        throw lastError ?: IllegalStateException("Unknown error")
    }

    suspend fun search(query: String): List<Track> = load("/v1/tracks/search", query)

    suspend fun trending(): List<Track> = load("/v1/tracks/trending", null)

    private fun AudiusTrackDto.toTrack(h: String): Track? {
        val tid = id ?: return null
        if (isStreamable == false) return null
        return Track(
            id = "audius:$tid",
            title = title ?: "Без названия",
            artist = user?.name ?: "Неизвестный исполнитель",
            album = genre ?: "Audius",
            uri = "$h/v1/tracks/$tid/stream?app_name=$app",
            artworkUri = artwork?.large ?: artwork?.medium ?: artwork?.small,
            durationMs = (duration ?: 0) * 1000L,
            isLocal = false
        )
    }

    suspend fun lyrics(track: Track): LyricsState {
        return try {
            val title = track.title.replace(Regex("\\(.*?\\)|\\[.*?]"), "").trim()
            val artist = if (track.artist.startsWith("Неизвестный")) "" else track.artist
            val results = lrc.search("$artist $title".trim())
            val best = results.firstOrNull { !it.syncedLyrics.isNullOrBlank() }
                ?: results.firstOrNull { !it.plainLyrics.isNullOrBlank() }
            if (best == null) LyricsState.None
            else {
                val synced = best.syncedLyrics?.let { parseLrc(it) }.orEmpty()
                val plain = best.plainLyrics?.takeIf { it.isNotBlank() }
                    ?: synced.joinToString("\n") { it.text }
                LyricsState.Found(plain, synced)
            }
        } catch (e: Exception) {
            LyricsState.None
        }
    }

    private fun parseLrc(text: String): List<LrcLine> {
        val re = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
        val out = ArrayList<LrcLine>()
        for (line in text.lines()) {
            val matches = re.findAll(line).toList()
            if (matches.isEmpty()) continue
            val body = re.replace(line, "").trim()
            for (m in matches) {
                val min = m.groupValues[1].toLong()
                val sec = m.groupValues[2].toLong()
                val frac = m.groupValues[3].padEnd(3, '0').take(3).toLong()
                out.add(LrcLine(min * 60_000 + sec * 1000 + frac, body))
            }
        }
        return out.sortedBy { it.timeMs }
    }
}
