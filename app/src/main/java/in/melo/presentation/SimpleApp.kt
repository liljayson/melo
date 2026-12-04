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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import `in`.melo.MeloModel
import `in`.melo.R
import `in`.melo.data.MusicKind
import `in`.melo.presentation.components.SmartImage
import `in`.melo.presentation.screens.TileStartScreen

private const val START = "start"
private const val SEARCH = "find"
private const val PLAYER = "player"

/** The whole app in three pages: tile start screen, search and player. */
@Composable
fun SimpleApp(model: MeloModel) {
    val discovery by model.discovery.collectAsStateWithLifecycle()
    val account by model.account.collectAsStateWithLifecycle()
    val guest by model.guest.collectAsStateWithLifecycle()
    // No sign-in screen: without an account the app runs as a guest.
    LaunchedEffect(discovery.spotifyEnabled, guest, account.restoring) {
        if (!discovery.spotifyEnabled && !guest && !account.restoring) model.continueWithoutAccount()
    }
    val navController = rememberNavController()
    val route = navController.currentBackStackEntryAsState().value?.destination?.route
    val player by model.ui.stablePlayerState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val message by model.message.collectAsStateWithLifecycle()
    LaunchedEffect(message) {
        message?.let { snackbar.showSnackbar(it); model.consumeMessage() }
    }
    fun open(page: String) {
        navController.navigate(page) { launchSingleTop = true }
    }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).navigationBarsPadding().imePadding(),
    ) {
        Box(Modifier.weight(1f)) {
            NavHost(navController, startDestination = START) {
                composable(START) { TileStartScreen(model, { open(SEARCH) }, { open(PLAYER) }) }
                composable(SEARCH) { SimpleSearch(model) { open(PLAYER) } }
                composable(PLAYER) { SimplePlayer(model) }
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
        }
        val song = player.currentSong
        if (song != null && route != PLAYER) {
            Row(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHigh).clickable { open(PLAYER) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SmartImage(model = song.albumArtUriString, contentDescription = null, modifier = Modifier.size(56.dp))
                Text(
                    song.title,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                )
                PlayPauseButton(model, player.isPlaying)
            }
        }
    }
}

@Composable
private fun PlayPauseButton(model: MeloModel, playing: Boolean) {
    IconButton(onClick = { model.ui.playPause() }, modifier = Modifier.size(64.dp)) {
        Icon(
            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = stringResource(if (playing) R.string.melo_pause else R.string.common_play),
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(40.dp),
        )
    }
}

@Composable
private fun SimpleSearch(model: MeloModel, openPlayer: () -> Unit) {
    val discovery by model.discovery.collectAsStateWithLifecycle()
    val tracks = discovery.results.filter { it.kind == MusicKind.Track }
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp)) {
        Text(
            stringResource(R.string.common_search),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier.padding(vertical = 16.dp),
        )
        OutlinedTextField(
            value = discovery.query,
            onValueChange = { model.search(it) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (discovery.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        discovery.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        LazyColumn(Modifier.fillMaxSize()) {
            items(tracks, key = { it.id }) { item ->
                Row(
                    Modifier.fillMaxWidth().clickable { model.ui.playTrack(item); openPlayer() }.padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SmartImage(model = item.imageUrl, contentDescription = null, modifier = Modifier.size(56.dp))
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(item.title, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            item.subtitle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SimplePlayer(model: MeloModel) {
    val player by model.ui.stablePlayerState.collectAsStateWithLifecycle()
    val position by model.ui.currentPlaybackPosition.collectAsStateWithLifecycle()
    val song = player.currentSong
    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        SmartImage(model = song?.albumArtUriString, contentDescription = null, modifier = Modifier.fillMaxWidth().aspectRatio(1f))
        Text(
            song?.title.orEmpty(),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(song?.displayArtist.orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        val duration = player.totalDuration
        LinearProgressIndicator(
            progress = { if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { model.ui.previousSong() }, modifier = Modifier.size(64.dp)) {
                Icon(Icons.Rounded.SkipPrevious, stringResource(R.string.melo_previous), tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(40.dp))
            }
            PlayPauseButton(model, player.isPlaying)
            IconButton(onClick = { model.ui.nextSong() }, modifier = Modifier.size(64.dp)) {
                Icon(Icons.Rounded.SkipNext, stringResource(R.string.melo_next), tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(40.dp))
            }
        }
    }
}
