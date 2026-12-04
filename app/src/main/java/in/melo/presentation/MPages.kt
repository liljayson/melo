/*
 * Copyright (C) 2026 Melo Project
 *
 * Licensed under the GNU General Public License, version 3 or later.
 * You may obtain a copy of the License at
 *
 *      https://www.gnu.org/licenses/gpl-3.0.html
 */
package `in`.melo.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.melo.MeloModel
import `in`.melo.R
import `in`.melo.SearchSource
import `in`.melo.data.Music
import `in`.melo.data.MusicKind
import `in`.melo.data.YouTubeHomeShelf
import `in`.melo.presentation.screens.W10Body
import `in`.melo.presentation.screens.W10Note
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
private fun Busy(busy: Boolean) {
    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp), color = MAccent)
}

/** The shelves of a YouTube Music page: song shelves as rows, the others as covers side by side. */
private fun LazyListScope.shelves(shelves: List<YouTubeHomeShelf>, open: (Music) -> Unit) {
    shelves.filter { it.items.isNotEmpty() }.forEach { shelf ->
        item { Heading(shelf.title) }
        if (shelf.items.all { it.kind == MusicKind.Track }) items(shelf.items.take(4)) { MusicRow(it, open) }
        else item { Tiles(shelf.items, open) }
    }
}

@Composable
internal fun StartPage(model: MeloModel, open: (Music) -> Unit, go: (Page) -> Unit) {
    val home by model.youTubeHome.collectAsStateWithLifecycle()
    val online by model.online.collectAsStateWithLifecycle()
    val account by model.youTubeAccount.collectAsStateWithLifecycle()
    LaunchedEffect(online, account) { model.refreshYouTubeHomeCategories(force = true) }
    val filtered = home.selected != null
    val rows = if (filtered) home.shelves else home.personalizedShelves
    val busy = if (filtered) home.loading else home.personalizedLoading
    val error = if (filtered) home.error else home.personalizedError
    Column {
        Pivot(
            listOf(stringResource(R.string.m_start), stringResource(R.string.m_explore), stringResource(R.string.m_library)),
            0,
        ) { if (it == 1) go(Page.Explore) else if (it == 2) go(Page.Library) }
        if (home.chips.isNotEmpty()) {
            Chips(home.chips.map { it.title }, home.chips.indexOfFirst { it.params == home.selected?.params }) {
                model.selectYouTubeHomeCategory(home.chips[it])
            }
        }
        Busy(busy)
        LazyColumn(Modifier.fillMaxSize()) {
            if (error != null) item { Hint(error) }
            if (rows.isEmpty() && !busy) item {
                ActionRow(Glyph.Repeat, stringResource(R.string.m_retry)) { model.refreshYouTubeHomeCategories(force = true) }
            }
            shelves(rows, open)
            // Reaching the end asks for the next part of the page.
            if (rows.isNotEmpty()) item(key = "more-${rows.size}") {
                LaunchedEffect(Unit) { if (filtered) model.loadMoreYouTubeHomeCategory() else model.loadMoreYouTubeHomeFeed() }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
internal fun ExplorePage(model: MeloModel, open: (Music) -> Unit) {
    val explore by model.youTubeExplore.collectAsStateWithLifecycle()
    val online by model.online.collectAsStateWithLifecycle()
    LaunchedEffect(online) { model.refreshYouTubeExplore() }
    val selected = explore.selected
    BackHandler(enabled = selected != null) { model.closeYouTubeExploreCategory() }
    Column {
        if (selected != null) {
            Heading(selected.title)
            Busy(explore.loadingCategory)
            LazyColumn(Modifier.fillMaxSize()) {
                explore.categoryError?.let { item { Hint(it) } }
                shelves(explore.shelves, open)
            }
        } else {
            Busy(explore.loading)
            LazyColumn(Modifier.fillMaxSize()) {
                explore.error?.let { item { Hint(it) } }
                if (explore.sections.isEmpty() && !explore.loading) item {
                    ActionRow(Glyph.Repeat, stringResource(R.string.m_retry)) { model.refreshYouTubeExplore(force = true) }
                }
                explore.sections.forEach { section ->
                    item { Heading(section.title) }
                    items(section.categories.chunked(2)) { pair ->
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { category ->
                                Box(
                                    Modifier.weight(1f).height(72.dp).background(MAccent)
                                        .clickable { model.selectYouTubeExploreCategory(category) }.padding(10.dp),
                                    contentAlignment = Alignment.BottomStart,
                                ) { Text(category.title, color = Color.White, style = W10Body, maxLines = 2) }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun LibraryPage(model: MeloModel, open: (Music) -> Unit, signIn: () -> Unit, find: (String) -> Unit) {
    val account by model.youTubeAccount.collectAsStateWithLifecycle()
    val online by model.online.collectAsStateWithLifecycle()
    val playlists by model.youTubePlaylists.collectAsStateWithLifecycle()
    val library by model.library.collectAsStateWithLifecycle()
    val liked by model.likedTracks.collectAsStateWithLifecycle()
    val recent by model.recent.collectAsStateWithLifecycle()
    val loading by model.youTubeLoading.collectAsStateWithLifecycle()
    LaunchedEffect(online, account) { model.refreshYouTubeLibrary() }
    val pager = rememberPagerState { 4 }
    val scope = rememberCoroutineScope()
    var showLiked by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = showLiked) { showLiked = false }
    val songs = (liked + recent + library.tracks).filter { it.kind == MusicKind.Track }.distinctBy { it.id }
    Column {
        Pivot(
            listOf(R.string.m_playlists, R.string.w10_songs, R.string.w10_albums, R.string.w10_artists).map { stringResource(it) },
            pager.currentPage,
        ) { showLiked = false; scope.launch { pager.animateScrollToPage(it) } }
        Busy(loading)
        HorizontalPager(pager, Modifier.fillMaxSize(), userScrollEnabled = !showLiked) { shown ->
        LazyColumn(Modifier.fillMaxSize()) {
            when {
                showLiked -> {
                    item { Heading(stringResource(R.string.m_liked)) }
                    if (liked.isEmpty()) item { Hint(stringResource(R.string.m_nothing)) }
                    items(liked) { MusicRow(it, open) }
                }
                shown == 0 -> {
                    item { ActionRow(Glyph.Heart, stringResource(R.string.m_liked)) { showLiked = true } }
                    if (account == null) item { ActionRow(Glyph.Library, stringResource(R.string.m_sign_in), signIn) }
                    items((playlists + library.items.filter { it.kind == MusicKind.Playlist }).distinctBy { it.id }) { MusicRow(it, open) }
                }
                shown == 1 -> {
                    if (songs.isEmpty()) item { Hint(stringResource(R.string.m_nothing)) }
                    // Sorted, with a letter before each group.
                    songs.sortedBy { it.title.lowercase() }
                        .groupBy { song -> song.title.firstOrNull()?.takeIf { it.isLetter() }?.uppercaseChar() ?: '#' }
                        .forEach { (letter, group) ->
                            item { LetterTile(letter) }
                            items(group) { MusicRow(it, open) }
                        }
                }
                shown == 2 -> {
                    val saved = library.items.filter { it.kind == MusicKind.Album }
                    val names = songs.filter { it.album.isNotBlank() }.distinctBy { it.album }
                        .filter { song -> saved.none { it.title == song.album } }
                    if (saved.isEmpty() && names.isEmpty()) item { Hint(stringResource(R.string.m_nothing)) }
                    items(saved) { MusicRow(it, open) }
                    items(names) { song -> ItemRow(song.album, song.subtitle, song.imageUrl) { find(song.album) } }
                }
                else -> {
                    val saved = library.items.filter { it.kind == MusicKind.Artist }
                    val names = songs.filter { it.subtitle.isNotBlank() }.distinctBy { it.subtitle }
                        .filter { song -> saved.none { it.title == song.subtitle } }
                    if (saved.isEmpty() && names.isEmpty()) item { Hint(stringResource(R.string.m_nothing)) }
                    items(saved) { MusicRow(it, open) }
                    items(names) { song -> ItemRow(song.subtitle, "", song.imageUrl) { find(song.subtitle) } }
                }
            }
        }
        }
    }
}

@Composable
internal fun SearchPage(model: MeloModel, open: (Music) -> Unit) {
    val discovery by model.discovery.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { model.setSearchSource(SearchSource.YouTubeMusic) }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val kinds = listOf(null, MusicKind.Track, MusicKind.Album, MusicKind.Playlist, MusicKind.Artist)
    val results = discovery.results.filter { kinds[filter] == null || it.kind == kinds[filter] }
    Column {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).background(Color.White).border(2.dp, MAccent).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = discovery.query,
                onValueChange = { model.search(it) },
                singleLine = true,
                textStyle = W10Body.copy(color = Color.Black),
                cursorBrush = SolidColor(Color.Black),
                modifier = Modifier.weight(1f),
            )
            LineIcon(Glyph.Search, Color.Black, 20.dp)
        }
        Chips(
            listOf(R.string.m_all, R.string.w10_songs, R.string.w10_albums, R.string.m_playlists, R.string.w10_artists)
                .map { stringResource(it) },
            filter,
        ) { filter = it }
        Busy(discovery.loading)
        LazyColumn(Modifier.fillMaxSize()) {
            discovery.error?.let { item { Text(it, color = Color.White, style = W10Note, modifier = Modifier.padding(16.dp)) } }
            items(results) { MusicRow(it, open) }
            if (discovery.hasMore && results.isNotEmpty()) item(key = "more-${discovery.results.size}") {
                LaunchedEffect(Unit) { model.searchNext() }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/** An album, playlist or artist: shuffle on top, then its songs. */
@Composable
internal fun DetailPage(model: MeloModel, item: Music) {
    var tracks by remember(item.id) { mutableStateOf<List<Music>?>(null) }
    var attempt by remember(item.id) { mutableIntStateOf(0) }
    LaunchedEffect(item.id, attempt) {
        tracks = null
        tracks = try {
            model.tracksOf(item)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            model.showMessage(failure.message ?: failure.javaClass.simpleName)
            emptyList()
        }
    }
    val list = tracks
    Column {
        Busy(list == null)
        LazyColumn(Modifier.fillMaxSize()) {
            item { Cover(item.imageUrl, 180.dp, Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) }
            if (list != null && list.isEmpty()) item { ActionRow(Glyph.Repeat, stringResource(R.string.m_retry)) { attempt++ } }
            if (!list.isNullOrEmpty()) {
                item { ActionRow(Glyph.Shuffle, stringResource(R.string.m_shuffle)) { model.play(list.shuffled()) } }
                items(list.size) { index ->
                    val track = list[index]
                    ItemRow(track.title, track.subtitle, track.imageUrl ?: item.imageUrl) { model.play(list, index) }
                }
            }
        }
    }
}

@Composable
internal fun SettingsPage(model: MeloModel, signIn: () -> Unit, equalizer: () -> Unit) {
    val account by model.youTubeAccount.collectAsStateWithLifecycle()
    Column {
        val name = account?.name
        if (name == null) ActionRow(Glyph.Library, stringResource(R.string.m_sign_in), signIn)
        else {
            Hint(name)
            ActionRow(Glyph.Library, stringResource(R.string.m_sign_out)) { model.disconnectGoogle() }
        }
        ActionRow(Glyph.Gear, stringResource(R.string.m_equalizer), equalizer)
    }
}
