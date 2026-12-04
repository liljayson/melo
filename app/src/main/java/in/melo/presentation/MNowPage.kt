/*
 * Copyright (C) 2026 Melo Project
 *
 * Licensed under the GNU General Public License, version 3 or later.
 * You may obtain a copy of the License at
 *
 *      https://www.gnu.org/licenses/gpl-3.0.html
 */
package `in`.melo.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import `in`.melo.MeloModel
import `in`.melo.R
import `in`.melo.data.Music
import `in`.melo.data.model.Song
import `in`.melo.data.model.toMusic
import `in`.melo.presentation.screens.W10Bar
import `in`.melo.presentation.screens.W10Body
import `in`.melo.presentation.screens.W10Grey
import `in`.melo.presentation.screens.W10Line
import `in`.melo.presentation.screens.W10Small
import `in`.melo.presentation.screens.W10Title
import kotlinx.coroutines.CancellationException

/** The player; the bar below swaps the cover for the queue, the lyrics or related music. */
@Composable
internal fun NowPage(model: MeloModel, open: (Music) -> Unit) {
    val player by model.ui.stablePlayerState.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(-1) }
    val song = player.currentSong
    if (song == null) {
        Hint(stringResource(R.string.m_nothing))
        return
    }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                0 -> Queue(model)
                1 -> LyricsList(model, song)
                2 -> Related(model, song, open)
                else -> Controls(model, song)
            }
        }
        if (tab >= 0) MiniPlayer(model) { tab = -1 }
        Row(
            Modifier.fillMaxWidth().height(56.dp).background(W10Bar),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(R.string.m_up_next, R.string.m_lyrics, R.string.m_related).forEachIndexed { index, label ->
                Text(
                    stringResource(label),
                    color = if (tab == index) MAccent else Color.White,
                    style = W10Body,
                    modifier = Modifier.clickable { tab = if (tab == index) -1 else index }.padding(8.dp),
                )
            }
        }
    }
}

@Composable
private fun Controls(model: MeloModel, song: Song) {
    val player by model.ui.stablePlayerState.collectAsStateWithLifecycle()
    val favorites by model.favorites.collectAsStateWithLifecycle()
    val likedTracks by model.likedTracks.collectAsStateWithLifecycle()
    val liked = song.id in favorites || likedTracks.any { it.id == song.id }
    Column(Modifier.fillMaxSize()) {
        // The cover takes whatever height the controls leave, so small phones show them all.
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Cover(song.albumArtUriString, minOf(maxWidth - 48.dp, maxHeight))
        }
        Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                OneLine(song.title, W10Title)
                OneLine(song.displayArtist, W10Body, W10Grey)
            }
            IconButton(Glyph.Thumb, R.string.w10_like, if (liked) MAccent else Color.White) { model.ui.toggleFavorite() }
        }
        Progress(model)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(Glyph.Shuffle, R.string.m_shuffle, if (player.isShuffleEnabled) MAccent else Color.White) { model.ui.toggleShuffle() }
            IconButton(Glyph.Previous, R.string.melo_previous) { model.ui.previousSong() }
            val label = stringResource(if (player.isPlaying) R.string.melo_pause else R.string.common_play)
            Box(
                Modifier.size(72.dp).border(2.dp, Color.White, CircleShape).clickable { model.ui.playPause() }
                    .semantics { contentDescription = label },
                contentAlignment = Alignment.Center,
            ) { LineIcon(if (player.isPlaying) Glyph.Pause else Glyph.Play, size = 30.dp) }
            IconButton(Glyph.Next, R.string.melo_next) { model.ui.nextSong() }
            Box(contentAlignment = Alignment.BottomCenter) {
                IconButton(Glyph.Repeat, R.string.m_repeat, if (player.repeatMode != Player.REPEAT_MODE_OFF) MAccent else Color.White) {
                    model.ui.cycleRepeatMode()
                }
                if (player.repeatMode == Player.REPEAT_MODE_ONE) Text("1", color = MAccent, style = W10Small)
            }
        }
    }
}

@Composable
private fun Progress(model: MeloModel) {
    val player by model.ui.stablePlayerState.collectAsStateWithLifecycle()
    val position by model.ui.currentPlaybackPosition.collectAsStateWithLifecycle()
    val duration = player.totalDuration
    val done = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    fun time(ms: Long) = "%d:%02d".format(ms / 60_000, ms / 1_000 % 60)
    Column(Modifier.padding(horizontal = 16.dp)) {
        // A tap anywhere on the line jumps there.
        Box(
            Modifier.fillMaxWidth().height(28.dp).pointerInput(duration) {
                detectTapGestures { if (duration > 0) model.ui.seekTo((duration * (it.x / size.width)).toLong()) }
            },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.fillMaxWidth().height(4.dp).background(W10Line)) {
                Box(Modifier.fillMaxWidth(done).fillMaxHeight().background(MAccent))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(time(position), color = W10Grey, style = W10Small)
            Text(time(duration.coerceAtLeast(0)), color = W10Grey, style = W10Small)
        }
    }
}

@Composable
private fun Queue(model: MeloModel) {
    val ui by model.ui.playerUiState.collectAsStateWithLifecycle()
    val player by model.ui.stablePlayerState.collectAsStateWithLifecycle()
    val queue = ui.currentPlaybackQueue
    val state = rememberLazyListState(player.currentMediaItemIndex.coerceAtLeast(0))
    LazyColumn(Modifier.fillMaxSize(), state = state) {
        items(queue.size) { index ->
            val song = queue[index]
            Box(Modifier.background(if (index == player.currentMediaItemIndex) W10Bar else Color.Transparent)) {
                ItemRow(song.title, song.displayArtist, song.albumArtUriString) {
                    model.ui.showAndPlaySong(song, queue, ui.currentQueueSourceName, index)
                }
            }
        }
    }
}

@Composable
private fun LyricsList(model: MeloModel, song: Song) {
    val player by model.ui.stablePlayerState.collectAsStateWithLifecycle()
    val position by model.ui.currentPlaybackPosition.collectAsStateWithLifecycle()
    LaunchedEffect(song.id) { model.ui.loadLyricsForCurrentSong() }
    val synced = player.lyrics?.synced.orEmpty()
    val plain = player.lyrics?.plain.orEmpty()
    val current = synced.indexOfLast { it.time <= position }
    val state = rememberLazyListState()
    LaunchedEffect(current) { if (current >= 0) state.animateScrollToItem((current - 3).coerceAtLeast(0)) }
    Column {
        if (player.isLoadingLyrics) LinearProgressIndicator(Modifier.fillMaxWidth(), color = MAccent)
        else if (synced.isEmpty() && plain.isEmpty()) Hint(stringResource(R.string.m_nothing))
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), state = state) {
            if (synced.isNotEmpty()) items(synced.size) { index ->
                Text(
                    synced[index].line,
                    color = if (index == current) Color.White else W10Grey,
                    style = W10Title,
                    modifier = Modifier.fillMaxWidth().clickable { model.ui.seekTo(synced[index].time.toLong()) }.padding(vertical = 6.dp),
                )
            } else items(plain) { Text(it, color = Color.White, style = W10Body, modifier = Modifier.padding(vertical = 4.dp)) }
        }
    }
}

/** The album and the artists of the song. */
@Composable
private fun Related(model: MeloModel, song: Song, open: (Music) -> Unit) {
    var found by remember(song.id) { mutableStateOf<List<Music>?>(null) }
    LaunchedEffect(song.id) {
        found = try {
            model.trackRelations(song.toMusic())
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            emptyList()
        }
    }
    val list = found
    Column {
        if (list == null) LinearProgressIndicator(Modifier.fillMaxWidth(), color = MAccent)
        else if (list.isEmpty()) Hint(stringResource(R.string.m_nothing))
        else LazyColumn(Modifier.fillMaxSize()) { items(list) { MusicRow(it, open) } }
    }
}
