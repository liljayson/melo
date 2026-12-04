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
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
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
import `in`.melo.presentation.screens.EqualizerScreen
import `in`.melo.presentation.screens.GoogleSignInScreen
import `in`.melo.presentation.screens.W10Bar
import `in`.melo.presentation.screens.W10Head
import `in`.melo.presentation.screens.W10Line
import `in`.melo.presentation.screens.W10Note
import `in`.melo.presentation.screens.W10Tab

internal enum class Page { Start, Explore, Library, Now, Search, Settings }

/** The whole app: a slim YouTube Music client in the style of Windows 10 Mobile. */
@Composable
fun SimpleApp(model: MeloModel) {
    val discovery by model.discovery.collectAsStateWithLifecycle()
    val account by model.account.collectAsStateWithLifecycle()
    val guest by model.guest.collectAsStateWithLifecycle()
    // No sign-in screen at start: without an account the app runs as a guest.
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
    val navigation = rememberNavController()
    NavHost(navigation, startDestination = "main", modifier = Modifier.fillMaxSize().background(Color.Black)) {
        composable("main") {
            MainPages(model, signIn = { navigation.navigate("google") }, equalizer = { navigation.navigate("equalizer") })
        }
        composable("google") { GoogleSignInScreen(model, navigation) }
        composable("equalizer") { EqualizerScreen(navigation, model.ui) }
    }
}

@Composable
private fun MainPages(model: MeloModel, signIn: () -> Unit, equalizer: () -> Unit) {
    var page by rememberSaveable { mutableStateOf(Page.Start) }
    var opened by remember { mutableStateOf<Music?>(null) }
    var drawer by remember { mutableStateOf(false) }
    val player by model.ui.stablePlayerState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val message by model.message.collectAsStateWithLifecycle()
    LaunchedEffect(message) {
        message?.let { model.consumeMessage(); snackbar.showSnackbar(it) }
    }

    fun go(target: Page) {
        page = target
        opened = null
        drawer = false
    }
    /** A track plays at once and its radio follows; everything else opens as a list. */
    fun open(item: Music) {
        if (item.kind == MusicKind.Track) model.ui.playTrack(item) else opened = item
    }

    // A new page slides in from the right, as on the phone.
    val enter = remember { Animatable(1f) }
    LaunchedEffect(page, opened?.id) {
        enter.snapTo(0f)
        enter.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
    }

    BackHandler(enabled = page != Page.Start) { go(Page.Start) }
    BackHandler(enabled = opened != null) { opened = null }
    BackHandler(enabled = drawer) { drawer = false }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
            val title = opened?.title ?: stringResource(
                when (page) {
                    Page.Start -> R.string.m_start
                    Page.Explore -> R.string.m_explore
                    Page.Library -> R.string.m_library
                    Page.Now -> R.string.m_now
                    Page.Search -> R.string.m_search
                    Page.Settings -> R.string.m_settings
                },
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(Glyph.Menu, R.string.m_menu) { drawer = true }
                OneLine(title.uppercase(), W10Head, Color.White, Modifier.weight(1f))
                IconButton(Glyph.Search, R.string.m_search) { go(Page.Search) }
            }
            Box(Modifier.weight(1f).fillMaxWidth().graphicsLayer {
                alpha = enter.value
                translationX = (1f - enter.value) * 48.dp.toPx()
            }) {
                val detail = opened
                if (detail != null) {
                    DetailPage(model, detail)
                } else when (page) {
                    Page.Start -> StartPage(model, ::open, ::go)
                    Page.Explore -> ExplorePage(model, ::open)
                    Page.Library -> LibraryPage(model, ::open, signIn) { name -> go(Page.Search); model.search(name) }
                    Page.Now -> NowPage(model, ::open)
                    Page.Search -> SearchPage(model, ::open)
                    Page.Settings -> SettingsPage(model, signIn, equalizer)
                }
                SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
            }
            if (player.currentSong != null && (page != Page.Now || opened != null)) MiniPlayer(model) { go(Page.Now) }
        }
        if (drawer) Drawer(model, page, ::go, close = { drawer = false }) { drawer = false; opened = it }
    }
}

@Composable
private fun Drawer(model: MeloModel, page: Page, go: (Page) -> Unit, close: () -> Unit, open: (Music) -> Unit) {
    val playlists by model.youTubePlaylists.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).clickable(onClick = close))
    Column(Modifier.fillMaxHeight().width(300.dp).background(W10Bar).pointerInput(Unit) { detectTapGestures {} }.statusBarsPadding().navigationBarsPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.padding(start = 4.dp)) { IconButton(Glyph.Menu, R.string.m_menu, run = close) }
            Text("KACHEL PLAYER", color = Color.White, style = W10Head)
        }
        @Composable
        fun entry(icon: Glyph, label: Int, target: Page) {
            Row(Modifier.fillMaxWidth().height(50.dp).clickable { go(target) }, verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(4.dp).height(28.dp).background(if (page == target) MAccent else Color.Transparent))
                Spacer(Modifier.width(16.dp))
                LineIcon(icon)
                Spacer(Modifier.width(16.dp))
                Text(stringResource(label), color = Color.White, style = W10Note)
            }
        }
        LazyColumn(Modifier.weight(1f)) {
            item {
                entry(Glyph.Search, R.string.m_search, Page.Search)
                entry(Glyph.Home, R.string.m_start, Page.Start)
                entry(Glyph.Compass, R.string.m_explore, Page.Explore)
                entry(Glyph.Library, R.string.m_library, Page.Library)
                entry(Glyph.Note, R.string.m_now, Page.Now)
            }
            if (playlists.isNotEmpty()) item {
                Box(Modifier.padding(horizontal = 16.dp, vertical = 10.dp).fillMaxWidth().height(1.dp).background(W10Line))
            }
            items(playlists.size) { index ->
                val playlist = playlists[index]
                OneLine(playlist.title, W10Tab, Color.White, Modifier.fillMaxWidth().clickable { open(playlist) }.padding(horizontal = 20.dp, vertical = 10.dp))
            }
        }
        entry(Glyph.Gear, R.string.m_settings, Page.Settings)
    }
}
