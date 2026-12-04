/*
 * Copyright (C) 2026 Melo Project
 *
 * Licensed under the GNU General Public License, version 3 or later.
 * You may obtain a copy of the License at
 *
 *      https://www.gnu.org/licenses/gpl-3.0.html
 */
package `in`.melo.presentation

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.melo.MeloModel
import `in`.melo.R
import `in`.melo.data.Music
import `in`.melo.data.MusicKind
import `in`.melo.presentation.components.SmartImage
import `in`.melo.presentation.screens.W10Bar
import `in`.melo.presentation.screens.W10Grey
import `in`.melo.presentation.screens.W10Head
import `in`.melo.presentation.screens.W10Note
import `in`.melo.presentation.screens.W10Small
import `in`.melo.presentation.screens.W10Tab
import `in`.melo.presentation.screens.WpAccent
import `in`.melo.presentation.screens.WpEntry
import `in`.melo.presentation.screens.WpHero
import `in`.melo.presentation.screens.WpHub
import `in`.melo.presentation.screens.WpSection
import kotlinx.coroutines.launch

private const val ICON_HEART = "M12 20L4 12a5 5 0 0 1 8-6 5 5 0 0 1 8 6z"
private const val ICON_PREVIOUS = "M18 6l-9 6 9 6zM6 5v14"
private const val ICON_NEXT = "M6 6l9 6-9 6zM18 5v14"
private const val ICON_PAUSE = "M8 5v14M16 5v14"
private const val ICON_PLAY = "M8 5l11 7-11 7z"

/** A music hub in the classic phone style: one wide page to swipe through. */
@Composable
fun SimpleApp(model: MeloModel) {
    val discovery by model.discovery.collectAsStateWithLifecycle()
    val account by model.account.collectAsStateWithLifecycle()
    val guest by model.guest.collectAsStateWithLifecycle()
    // No sign-in screen: without an account the app runs as a guest.
    LaunchedEffect(discovery.spotifyEnabled, guest, account.restoring) {
        if (!discovery.spotifyEnabled && !guest && !account.restoring) model.continueWithoutAccount()
    }
    // The design is dark, so the system bars need light icons.
    val view = LocalView.current
    SideEffect {
        (view.context as? Activity)?.window?.let { window ->
            val bars = WindowCompat.getInsetsController(window, view)
            bars.isAppearanceLightStatusBars = false
            bars.isAppearanceLightNavigationBars = false
        }
    }
    val snackbar = remember { SnackbarHostState() }
    val message by model.message.collectAsStateWithLifecycle()
    LaunchedEffect(message) {
        message?.let { snackbar.showSnackbar(it); model.consumeMessage() }
    }
    val recent by model.recent.collectAsStateWithLifecycle()
    val liked by model.likedTracks.collectAsStateWithLifecycle()
    val songs = (recent + liked).filter { it.kind == MusicKind.Track }.distinctBy { it.id }
    val pager = rememberPagerState { 4 }
    val scope = rememberCoroutineScope()
    fun play(item: Music) {
        model.ui.playTrack(item)
        scope.launch { pager.animateScrollToPage(0) }
    }

    Column(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding().navigationBarsPadding().imePadding()) {
        Text("KACHEL PLAYER", color = Color.White, style = W10Head, modifier = Modifier.padding(start = 24.dp, top = 12.dp))
        Text(
            stringResource(R.string.wp_title),
            color = Color.White,
            style = WpHub,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(start = 20.dp),
        )
        Box(Modifier.weight(1f)) {
            // The edge of the next section shows at the right.
            HorizontalPager(pager, Modifier.fillMaxSize(), contentPadding = PaddingValues(end = 48.dp)) { page ->
                Column(Modifier.fillMaxSize().padding(start = 24.dp)) {
                    when (page) {
                        0 -> NowSection(model)
                        1 -> MySection(songs, liked, ::play)
                        2 -> {
                            SectionTitle(stringResource(R.string.wp_recent))
                            SongList(recent.filter { it.kind == MusicKind.Track }, ::play)
                        }
                        else -> SearchSection(model, ::play)
                    }
                }
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
        }
        Transport(model)
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, color = Color.White, style = WpSection, maxLines = 1, softWrap = false, modifier = Modifier.padding(bottom = 12.dp))
}

@Composable
private fun NowSection(model: MeloModel) {
    val player by model.ui.stablePlayerState.collectAsStateWithLifecycle()
    val favorites by model.favorites.collectAsStateWithLifecycle()
    val likedTracks by model.likedTracks.collectAsStateWithLifecycle()
    val song = player.currentSong
    SectionTitle(stringResource(R.string.wp_now))
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).background(WpAccent)) {
            val art = song?.albumArtUriString
            if (art != null) SmartImage(model = art, contentDescription = null, modifier = Modifier.fillMaxSize())
        }
        if (song != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(song.title, color = Color.White, style = WpHero, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(song.displayArtist, color = W10Grey, style = W10Note, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                val isLiked = song.id in favorites || likedTracks.any { it.id == song.id }
                RoundButton(ICON_HEART, R.string.w10_like, if (isLiked) WpAccent else Color.Transparent) { model.ui.toggleFavorite() }
            }
        }
    }
}

/** The menu of the own music; an entry opens its list in the same section. */
@Composable
private fun MySection(songs: List<Music>, liked: List<Music>, play: (Music) -> Unit) {
    var view by rememberSaveable { mutableIntStateOf(-1) }
    BackHandler(enabled = view >= 0) { view = -1 }
    val entries = listOf(R.string.w10_songs, R.string.w10_albums, R.string.w10_artists, R.string.w10_liked)
        .map { stringResource(it).lowercase() }
    if (view < 0) {
        SectionTitle(stringResource(R.string.wp_mine))
        entries.forEachIndexed { index, label ->
            Text(label, color = Color.White, style = WpEntry, modifier = Modifier.fillMaxWidth().clickable { view = index }.padding(vertical = 6.dp))
        }
    } else {
        Box(Modifier.clickable { view = -1 }) { SectionTitle("‹ " + entries[view]) }
        when (view) {
            1 -> SongList(songs.filter { it.album.isNotBlank() }.distinctBy { it.album }, play, { it.album }, { it.subtitle })
            2 -> SongList(songs.distinctBy { it.subtitle }, play, { it.subtitle }, { it.title })
            3 -> SongList(liked, play)
            else -> SongList(songs, play)
        }
    }
}

@Composable
private fun SongList(
    rows: List<Music>,
    play: (Music) -> Unit,
    title: (Music) -> String = { it.title },
    subtitle: (Music) -> String = { it.subtitle },
) {
    LazyColumn(Modifier.fillMaxSize()) {
        if (rows.isEmpty()) item { Text(stringResource(R.string.w10_empty), color = W10Grey, style = W10Note) }
        items(rows, key = { it.id }) { item ->
            Row(
                Modifier.fillMaxWidth().clickable { play(item) }.padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(64.dp).background(WpAccent)) {
                    val art = item.imageUrl
                    if (art != null) SmartImage(model = art, contentDescription = null, modifier = Modifier.fillMaxSize())
                }
                Column {
                    Text(title(item), color = Color.White, style = W10Tab, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(subtitle(item), color = W10Grey, style = W10Small, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun SearchSection(model: MeloModel, play: (Music) -> Unit) {
    val discovery by model.discovery.collectAsStateWithLifecycle()
    SectionTitle(stringResource(R.string.wp_search))
    BasicTextField(
        value = discovery.query,
        onValueChange = { model.search(it) },
        singleLine = true,
        textStyle = W10Tab.copy(color = Color.Black),
        cursorBrush = SolidColor(Color.Black),
        modifier = Modifier.fillMaxWidth().background(Color.White).padding(10.dp),
    )
    if (discovery.loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp), color = WpAccent)
    discovery.error?.let { Text(it, color = W10Grey, style = W10Note) }
    Box(Modifier.padding(top = 8.dp)) {
        val tracks = discovery.results.filter { it.kind == MusicKind.Track }
        if (discovery.query.isNotBlank()) SongList(tracks, play)
    }
}

@Composable
private fun RoundButton(path: String, label: Int, fill: Color = Color.Transparent, run: () -> Unit) {
    val description = stringResource(label)
    Box(
        Modifier.size(48.dp).background(fill, CircleShape).border(2.dp, Color.White, CircleShape)
            .clickable(onClick = run).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { LineIcon(path) }
}

@Composable
private fun Transport(model: MeloModel) {
    val player by model.ui.stablePlayerState.collectAsStateWithLifecycle()
    Row(
        Modifier.fillMaxWidth().height(76.dp).background(W10Bar),
        horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundButton(ICON_PREVIOUS, R.string.melo_previous) { model.ui.previousSong() }
        RoundButton(
            if (player.isPlaying) ICON_PAUSE else ICON_PLAY,
            if (player.isPlaying) R.string.melo_pause else R.string.common_play,
            WpAccent,
        ) { model.ui.playPause() }
        RoundButton(ICON_NEXT, R.string.melo_next) { model.ui.nextSong() }
    }
}

/** The line icons of the design, drawn from the same path data. */
@Composable
private fun LineIcon(path: String, color: Color = Color.White) {
    val shape = remember(path) { PathParser().parsePathString(path).toPath() }
    Canvas(Modifier.size(24.dp)) {
        scale(size.width / 24f, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            drawPath(shape, color, style = Stroke(width = 1.8f))
        }
    }
}
