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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import `in`.melo.MeloModel
import `in`.melo.R
import `in`.melo.data.Music
import `in`.melo.data.MusicKind
import `in`.melo.presentation.components.SmartImage
import `in`.melo.presentation.screens.TileStartScreen
import `in`.melo.presentation.screens.W10Accent
import `in`.melo.presentation.screens.W10Bar
import `in`.melo.presentation.screens.W10Body
import `in`.melo.presentation.screens.W10Cover
import `in`.melo.presentation.screens.W10Gradient
import `in`.melo.presentation.screens.W10Grey
import `in`.melo.presentation.screens.W10Head
import `in`.melo.presentation.screens.W10Line
import `in`.melo.presentation.screens.W10Note
import `in`.melo.presentation.screens.W10Small
import `in`.melo.presentation.screens.W10Tab
import `in`.melo.presentation.screens.W10Title
import kotlinx.coroutines.launch

private const val START = "start"
private const val SEARCH = "find"
private const val PLAYER = "player"
private const val LIBRARY = "music"
private const val LIKED = "liked"

private const val ICON_MENU = "M3 6h18M3 12h18M3 18h18"
private const val ICON_SEARCH = "M10 4a6 6 0 1 0 0 12 6 6 0 0 0 0-12zM15 15l6 6"
private const val ICON_HEART = "M12 20L4 12a5 5 0 0 1 8-6 5 5 0 0 1 8 6z"
private const val ICON_MORE = "M5 12h.1M12 12h.1M19 12h.1"
private const val ICON_PREVIOUS = "M18 6l-9 6 9 6zM6 5v14"
private const val ICON_NEXT = "M6 6l9 6-9 6zM18 5v14"
private const val ICON_PAUSE = "M8 5v14M16 5v14"
private const val ICON_PLAY = "M8 5l11 7-11 7z"

/** The app as drawn in the design: start screen, music, search and player. */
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
    val navController = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val message by model.message.collectAsStateWithLifecycle()
    LaunchedEffect(message) {
        message?.let { snackbar.showSnackbar(it); model.consumeMessage() }
    }
    val recent by model.recent.collectAsStateWithLifecycle()
    val liked by model.likedTracks.collectAsStateWithLifecycle()
    val player by model.ui.stablePlayerState.collectAsStateWithLifecycle()
    val soonText = stringResource(R.string.w10_soon)
    val soon: () -> Unit = { scope.launch { snackbar.showSnackbar(soonText) } }

    fun open(page: String) {
        navController.navigate(page) { launchSingleTop = true }
    }
    fun home() {
        navController.popBackStack(START, inclusive = false)
    }
    fun play(item: Music) {
        model.ui.playTrack(item)
        open(PLAYER)
    }
    fun playOrSearch(item: Music?) {
        if (item == null) open(SEARCH) else play(item)
    }
    val songs = (recent + liked).filter { it.kind == MusicKind.Track }.distinctBy { it.id }
    val tiles = mapOf<String, () -> Unit>(
        "continue" to { if (player.currentSong != null) open(PLAYER) else playOrSearch(songs.firstOrNull()) },
        "library" to { open(LIBRARY) },
        "search" to { open(SEARCH) },
        "liked" to { open(LIKED) },
        "playlists" to soon,
        "mix" to { playOrSearch(songs.randomOrNull()) },
        "downloads" to soon,
        "new" to { open(SEARCH) },
    )

    Box(Modifier.fillMaxSize().background(Color.Black).navigationBarsPadding().imePadding()) {
        NavHost(navController, startDestination = START) {
            composable(START) { TileStartScreen(tiles) }
            composable(LIBRARY) { MusicPage(songs, ::home, { open(SEARCH) }, soon, ::play) }
            composable(LIKED) { MusicPage(liked, ::home, { open(SEARCH) }, soon, ::play, R.string.w10_liked) }
            composable(SEARCH) { SearchPage(model, ::home, ::play) }
            composable(PLAYER) { PlayerPage(model, ::home, soon) }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 56.dp))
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

@Composable
private fun IconTap(path: String, label: Int, color: Color = Color.White, modifier: Modifier = Modifier, run: () -> Unit) {
    val description = stringResource(label)
    Box(
        modifier.size(56.dp).clickable(onClick = run).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { LineIcon(path, color) }
}

@Composable
private fun Header(title: String, home: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTap(ICON_MENU, R.string.w10_menu, modifier = Modifier.size(44.dp), run = home)
        Text(title, color = Color.White, style = W10Head)
    }
}

@Composable
private fun CommandBar(content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(56.dp).background(W10Bar).padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
    ) { content() }
}

@Composable
private fun SongRow(title: String, subtitle: String, image: Any?, run: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = run).padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(52.dp).background(W10Gradient)) {
            if (image != null) SmartImage(model = image, contentDescription = null, modifier = Modifier.fillMaxSize())
        }
        Column {
            Text(title, color = Color.White, style = W10Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = W10Grey, style = W10Small, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Songs, albums and artists, taken from what was played and liked on this device. */
@Composable
private fun MusicPage(
    songs: List<Music>,
    home: () -> Unit,
    search: () -> Unit,
    more: () -> Unit,
    play: (Music) -> Unit,
    title: Int? = null,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        Header(if (title == null) stringResource(R.string.w10_music) else stringResource(title).uppercase(), home)
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            listOf(R.string.w10_songs, R.string.w10_albums, R.string.w10_artists).forEachIndexed { index, label ->
                Column(Modifier.clickable { tab = index }) {
                    Text(stringResource(label), color = if (tab == index) Color.White else W10Grey, style = W10Tab)
                    Box(Modifier.padding(top = 6.dp).size(width = 48.dp, height = 3.dp).background(if (tab == index) W10Accent else Color.Transparent))
                }
            }
        }
        val rows = when (tab) {
            1 -> songs.filter { it.album.isNotBlank() }.distinctBy { it.album }
            2 -> songs.distinctBy { it.subtitle }
            else -> songs
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(top = 10.dp)) {
            if (rows.isEmpty()) {
                item { Text(stringResource(R.string.w10_empty), color = W10Grey, style = W10Note, modifier = Modifier.padding(16.dp)) }
            }
            items(rows, key = { it.id }) { item ->
                // An album or artist row plays the latest song from it.
                val name = when (tab) {
                    1 -> item.album
                    2 -> item.subtitle
                    else -> item.title
                }
                SongRow(name, if (tab == 2) item.title else item.subtitle, item.imageUrl) { play(item) }
            }
        }
        CommandBar {
            IconTap(ICON_SEARCH, R.string.w10_search, run = search)
            IconTap(ICON_MORE, R.string.w10_more, run = more)
        }
    }
}

@Composable
private fun SearchPage(model: MeloModel, home: () -> Unit, play: (Music) -> Unit) {
    val discovery by model.discovery.collectAsStateWithLifecycle()
    val tracks = discovery.results.filter { it.kind == MusicKind.Track }
    Column(Modifier.fillMaxSize()) {
        Header(stringResource(R.string.w10_search).uppercase(), home)
        BasicTextField(
            value = discovery.query,
            onValueChange = { model.search(it) },
            singleLine = true,
            textStyle = W10Tab.copy(color = Color.White),
            cursorBrush = SolidColor(Color.White),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).border(2.dp, W10Accent).padding(12.dp),
        )
        if (discovery.loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp), color = W10Accent)
        discovery.error?.let { Text(it, color = W10Grey, style = W10Note, modifier = Modifier.padding(16.dp)) }
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(top = 10.dp)) {
            items(tracks, key = { it.id }) { item -> SongRow(item.title, item.subtitle, item.imageUrl) { play(item) } }
        }
    }
}

private fun clock(ms: Long): String = "${ms / 60_000}:${(ms / 1000 % 60).toString().padStart(2, '0')}"

@Composable
private fun PlayerPage(model: MeloModel, home: () -> Unit, more: () -> Unit) {
    val player by model.ui.stablePlayerState.collectAsStateWithLifecycle()
    val position by model.ui.currentPlaybackPosition.collectAsStateWithLifecycle()
    val favorites by model.favorites.collectAsStateWithLifecycle()
    val likedTracks by model.likedTracks.collectAsStateWithLifecycle()
    val song = player.currentSong
    val isLiked = song != null && (song.id in favorites || likedTracks.any { it.id == song.id })
    Column(Modifier.fillMaxSize()) {
        Header(stringResource(R.string.w10_now), home)
        // Scrolls on short screens so the buttons stay reachable.
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().aspectRatio(1f).background(W10Gradient)) {
                val art = song?.albumArtUriString
                if (art != null) {
                    SmartImage(model = art, contentDescription = null, modifier = Modifier.fillMaxSize())
                } else {
                    Text("cover", color = Color.White, style = W10Cover, modifier = Modifier.align(Alignment.BottomStart).padding(24.dp))
                }
            }
            Column(Modifier.padding(horizontal = 24.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Column {
                    Text(song?.title.orEmpty(), color = Color.White, style = W10Title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(song?.displayArtist.orEmpty(), color = W10Grey, style = W10Note, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val duration = player.totalDuration
                    val done = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
                    Box(Modifier.fillMaxWidth().height(2.dp).background(W10Line)) {
                        Box(Modifier.fillMaxWidth(done).fillMaxHeight().background(W10Accent))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(clock(position), color = W10Grey, style = W10Small)
                        Text(clock(duration.coerceAtLeast(0L)), color = W10Grey, style = W10Small)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally)) {
                    IconTap(ICON_PREVIOUS, R.string.melo_previous) { model.ui.previousSong() }
                    IconTap(
                        if (player.isPlaying) ICON_PAUSE else ICON_PLAY,
                        if (player.isPlaying) R.string.melo_pause else R.string.common_play,
                        modifier = Modifier.border(2.dp, Color.White, CircleShape),
                    ) { model.ui.playPause() }
                    IconTap(ICON_NEXT, R.string.melo_next) { model.ui.nextSong() }
                }
            }
        }
        CommandBar {
            IconTap(ICON_HEART, R.string.w10_like, if (isLiked) W10Accent else Color.White) { model.ui.toggleFavorite() }
            IconTap(ICON_MORE, R.string.w10_settings, run = more)
        }
    }
}
