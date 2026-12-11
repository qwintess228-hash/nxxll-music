package com.aura.music.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.media3.common.Player
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import com.aura.music.MainViewModel
import com.aura.music.data.LyricsState
import com.aura.music.ui.components.Artwork
import com.aura.music.ui.components.WavySlider
import com.aura.music.ui.components.formatTime
import com.aura.music.ui.theme.LocalAmoled
import com.aura.music.ui.theme.LocalIsDark
import com.aura.music.ui.theme.seedScheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import androidx.compose.ui.unit.min

private suspend fun extractSeed(ctx: Context, url: String): Int? = withContext(Dispatchers.IO) {
    try {
        val req = ImageRequest.Builder(ctx).data(url).allowHardware(false).size(256).build()
        val bmp = ctx.imageLoader.execute(req).drawable?.toBitmap() ?: return@withContext null
        val p = Palette.from(bmp).generate()
        (p.vibrantSwatch ?: p.dominantSwatch ?: p.mutedSwatch)?.rgb
    } catch (e: Exception) {
        null
    }
}

@Composable
private fun anim(c: Color): Color = animateColorAsState(c, tween(600), label = "scheme").value

@Composable
private fun animatedScheme(t: ColorScheme): ColorScheme = t.copy(
    primary = anim(t.primary), onPrimary = anim(t.onPrimary),
    primaryContainer = anim(t.primaryContainer), onPrimaryContainer = anim(t.onPrimaryContainer),
    secondary = anim(t.secondary), onSecondary = anim(t.onSecondary),
    secondaryContainer = anim(t.secondaryContainer), onSecondaryContainer = anim(t.onSecondaryContainer),
    tertiary = anim(t.tertiary),
    background = anim(t.background), onBackground = anim(t.onBackground),
    surface = anim(t.surface), onSurface = anim(t.onSurface),
    surfaceVariant = anim(t.surfaceVariant), onSurfaceVariant = anim(t.onSurfaceVariant),
    surfaceContainerHighest = anim(t.surfaceContainerHighest)
)

@Composable
fun PlayerScreen(vm: MainViewModel, onClose: () -> Unit, onOpenEq: () -> Unit) {
    val track by vm.player.current.collectAsState()
    val t = track ?: return
    val usePalette by vm.settings.playerColors.collectAsState()
    val ctx = LocalContext.current
    val dark = LocalIsDark.current
    val amoled = LocalAmoled.current
    val base = MaterialTheme.colorScheme

    var seed by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(t.artworkUri) { seed = t.artworkUri?.let { extractSeed(ctx, it) } }

    val s = seed
    val target = remember(s, dark, amoled, base, usePalette) {
        if (usePalette && s != null) seedScheme(s, dark, amoled, base) else base
    }
    val scheme = animatedScheme(target)

    MaterialTheme(colorScheme = scheme, shapes = MaterialTheme.shapes, typography = MaterialTheme.typography) {
        PlayerContent(vm, onClose, onOpenEq)
    }
}

@Composable
private fun PlayerContent(vm: MainViewModel, onClose: () -> Unit, onOpenEq: () -> Unit) {
    val track by vm.player.current.collectAsState()
    val t = track ?: return
    val playing by vm.player.isPlaying.collectAsState()
    val buffering by vm.player.buffering.collectAsState()
    val position by vm.player.position.collectAsState()
    val duration by vm.player.duration.collectAsState()
    val shuffle by vm.player.shuffle.collectAsState()
    val repeat by vm.player.repeat.collectAsState()
    val favIds by vm.favoriteIds.collectAsState()
    val lyrics by vm.lyrics.collectAsState()
    var showLyrics by remember { mutableStateOf(false) }
    val isFav = t.id in favIds
    val cs = MaterialTheme.colorScheme

    Column(
        Modifier.fillMaxSize().background(cs.background).statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Rounded.KeyboardArrowDown, "Свернуть", tint = cs.onBackground) }
            Text(
                "Сейчас играет", Modifier.weight(1f), textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium, color = cs.onBackground
            )
            IconButton(onClick = { showLyrics = !showLyrics }) {
                Icon(
                    if (showLyrics) Icons.Rounded.Image else Icons.AutoMirrored.Rounded.Notes, "Текст песни",
                    tint = if (showLyrics) cs.primary else cs.onBackground
                )
            }
        }

        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val side = min(maxWidth, maxHeight)
            AnimatedContent(
                targetState = showLyrics,
                transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) },
                label = "artLyrics"
            ) { lyr ->
                if (lyr) {
                    LyricsPanel(lyrics, position, { vm.player.seekTo(it) }, Modifier.fillMaxSize())
                } else {
                    val scale by animateFloatAsState(if (playing) 1f else 0.88f, spring(dampingRatio = 0.7f), label = "artScale")
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Artwork(
                            t.artworkUri, Modifier.size(side).scale(scale),
                            RoundedCornerShape(40.dp), iconSize = 96.dp
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    t.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = cs.onBackground
                )
                Text(
                    t.artist, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium, color = cs.onSurfaceVariant
                )
            }
            FilledTonalIconButton(onClick = { vm.toggleFavorite(t) }) {
                Icon(
                    if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Избранное",
                    tint = if (isFav) cs.primary else cs.onSecondaryContainer
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        WavySlider(
            progress = if (duration > 0) position.toFloat() / duration else 0f,
            onSeek = { f -> vm.player.seekTo((f * duration).toLong()) },
            isPlaying = playing,
            color = cs.primary, trackColor = cs.surfaceVariant
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime(position), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
            Text(formatTime(duration), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
        }

        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.player.toggleShuffle() }) {
                Icon(Icons.Rounded.Shuffle, "Перемешать", tint = if (shuffle) cs.primary else cs.onSurfaceVariant)
            }
            IconButton(onClick = { vm.player.previous() }, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Rounded.SkipPrevious, "Назад", Modifier.size(36.dp), tint = cs.onBackground)
            }
            val corner by animateDpAsState(if (playing) 24.dp else 36.dp, spring(), label = "corner")
            Box(
                Modifier.size(width = 96.dp, height = 72.dp)
                    .clip(RoundedCornerShape(corner)).background(cs.primary)
                    .clickable { vm.player.togglePlay() },
                contentAlignment = Alignment.Center
            ) {
                if (buffering) CircularProgressIndicator(Modifier.size(32.dp), color = cs.onPrimary, strokeWidth = 3.dp)
                else Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Играть/Пауза", Modifier.size(40.dp), tint = cs.onPrimary)
            }
            IconButton(onClick = { vm.player.next() }, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Rounded.SkipNext, "Далее", Modifier.size(36.dp), tint = cs.onBackground)
            }
            IconButton(onClick = { vm.player.cycleRepeat() }) {
                Icon(
                    if (repeat == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, "Повтор",
                    tint = if (repeat != Player.REPEAT_MODE_OFF) cs.primary else cs.onSurfaceVariant
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.Center) {
            TextButton(onClick = onOpenEq) {
                Icon(Icons.Rounded.Equalizer, null, tint = cs.onSurfaceVariant)
                Spacer(Modifier.width(8.dp))
                Text("Эквалайзер", color = cs.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun LyricsPanel(state: LyricsState, positionMs: Long, onSeek: (Long) -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Box(modifier.clip(RoundedCornerShape(32.dp)).background(cs.surfaceVariant.copy(alpha = 0.5f)), contentAlignment = Alignment.Center) {
        when (state) {
            is LyricsState.Loading -> CircularProgressIndicator(color = cs.primary)
            is LyricsState.None -> Text("Текст песни не найден", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
            is LyricsState.Found -> {
                if (state.synced.isNotEmpty()) {
                    val listState = rememberLazyListState()
                    val active = state.synced.indexOfLast { it.timeMs <= positionMs }
                    LaunchedEffect(active) { if (active >= 0) listState.animateScrollToItem(max(0, active - 2)) }
                    LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(24.dp)) {
                        itemsIndexed(state.synced) { i, line ->
                            Text(
                                line.text.ifBlank { "♪" },
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (i == active) cs.onBackground else cs.onBackground.copy(alpha = 0.35f),
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                    .clickable { onSeek(line.timeMs) }.padding(vertical = 8.dp)
                            )
                        }
                    }
                } else {
                    Text(
                        state.plain, color = cs.onBackground, style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)
                    )
                }
            }
        }
    }
}
