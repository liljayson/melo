/*
 * Copyright (C) 2026 Melo Project
 *
 * Licensed under the GNU General Public License, version 3 or later.
 * You may obtain a copy of the License at
 *
 *      https://www.gnu.org/licenses/gpl-3.0.html
 */
package `in`.melo.presentation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.melo.MeloModel
import `in`.melo.R
import `in`.melo.data.Music
import `in`.melo.data.MusicKind
import `in`.melo.presentation.components.SmartImage
import `in`.melo.presentation.screens.W10Bar
import `in`.melo.presentation.screens.W10Body
import `in`.melo.presentation.screens.W10Button
import `in`.melo.presentation.screens.W10Grey
import `in`.melo.presentation.screens.W10Line
import `in`.melo.presentation.screens.W10Note
import `in`.melo.presentation.screens.W10Small
import `in`.melo.presentation.screens.W10Tab
import `in`.melo.presentation.screens.W10Title

internal val MAccent = Color(0xFF0078D7)

/** The line icons of the design, as path data on a 24 grid. */
internal enum class Glyph(val path: String, val filled: Boolean = false) {
    Menu("M3 6h18M3 12h18M3 18h18"),
    Search("M10 4a6 6 0 1 0 0 12 6 6 0 0 0 0-12zM15 15l6 6"),
    Play("M7 4l13 8-13 8z", true),
    Pause("M7 5h3v14H7zM14 5h3v14h-3z", true),
    Previous("M6 5h2v14H6zM20 5v14L9 12z", true),
    Next("M16 5h2v14h-2zM4 5l11 7-11 7z", true),
    Shuffle("M3 7h4l10 10h4M3 17h4L17 7h4M18 4l3 3-3 3M18 14l3 3-3 3"),
    Repeat("M5 11V8h13l-3-3M19 13v3H6l3 3"),
    Heart("M12 20S4 15 4 9a4 4 0 0 1 8-1 4 4 0 0 1 8 1c0 6-8 11-8 11z"),
    Thumb("M7 11v9H4v-9zM7 11l4-7c2 0 2 2 1 6h7l-2 10H7"),
    Home("M4 11l8-7 8 7v9H4z"),
    Compass("M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM15 9l-2 4-4 2 2-4z"),
    Library("M5 4v16M10 4v16M14 5l5 15"),
    Note("M9 18V5l10-2v13M9 18a3 3 0 1 1-6 0 3 3 0 0 1 6 0zM19 16a3 3 0 1 1-6 0 3 3 0 0 1 6 0z"),
    Gear("M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6zM12 3v3M12 18v3M3 12h3M18 12h3M6 6l2 2M16 16l2 2M18 6l-2 2M8 16l-2 2"),
}

@Composable
internal fun LineIcon(glyph: Glyph, color: Color = Color.White, size: Dp = 24.dp) {
    val shape = remember(glyph) { PathParser().parsePathString(glyph.path).toPath() }
    Canvas(Modifier.size(size)) {
        scale(this.size.width / 24f, pivot = Offset.Zero) {
            drawPath(shape, color, style = if (glyph.filled) Fill else Stroke(width = 1.7f))
        }
    }
}

@Composable
internal fun IconButton(glyph: Glyph, label: Int, color: Color = Color.White, run: () -> Unit) {
    val description = stringResource(label)
    Box(
        Modifier.size(48.dp).clickable(onClick = run).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { LineIcon(glyph, color) }
}

@Composable
internal fun OneLine(text: String, style: TextStyle, color: Color = Color.White, modifier: Modifier = Modifier) {
    Text(text, color = color, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = modifier)
}

/** The phone's touch feedback: what is pressed sinks in a little. */
@Composable
internal fun Modifier.press(run: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val size by animateFloatAsState(if (pressed) 0.96f else 1f, label = "press")
    return graphicsLayer { scaleX = size; scaleY = size }.clickable(interactionSource = source, indication = null, onClick = run)
}

/** A group letter in an accent frame, as in the phone's long lists. */
@Composable
internal fun LetterTile(letter: Char) {
    Box(
        Modifier.padding(horizontal = 16.dp, vertical = 8.dp).size(52.dp).border(2.dp, MAccent).padding(6.dp),
        contentAlignment = Alignment.BottomStart,
    ) { Text(letter.lowercase(), color = Color.White, style = W10Title) }
}

/** The large light headings with a line under the chosen one. */
@Composable
internal fun Pivot(labels: List<String>, chosen: Int, choose: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        labels.forEachIndexed { index, label ->
            Column(Modifier.width(IntrinsicSize.Max).clickable { choose(index) }.padding(top = 4.dp)) {
                Text(label, color = if (index == chosen) Color.White else W10Grey, style = W10Tab, maxLines = 1, softWrap = false)
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().height(3.dp).background(if (index == chosen) MAccent else Color.Transparent))
            }
        }
    }
}

@Composable
internal fun Chips(labels: List<String>, chosen: Int, choose: (Int) -> Unit) {
    LazyRow(
        Modifier.fillMaxWidth().padding(top = 12.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(labels.size) { index ->
            val on = index == chosen
            Text(
                labels[index],
                color = Color.White,
                style = W10Body,
                modifier = Modifier.clickable { choose(index) }.background(if (on) MAccent else Color.Transparent)
                    .border(2.dp, if (on) MAccent else W10Line).padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
internal fun Heading(text: String) {
    OneLine(text, W10Tab, Color.White, Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp))
}

@Composable
internal fun Hint(text: String) {
    Text(text, color = W10Grey, style = W10Note, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
}

@Composable
internal fun Cover(url: String?, size: Dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).background(W10Button)) {
        if (url != null) SmartImage(model = url, contentDescription = null, modifier = Modifier.fillMaxSize())
    }
}

@Composable
internal fun ItemRow(title: String, subtitle: String, imageUrl: String?, run: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().press(run).padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Cover(imageUrl, 52.dp)
        Column(Modifier.weight(1f)) {
            OneLine(title, W10Body)
            if (subtitle.isNotBlank()) OneLine(subtitle, W10Small, W10Grey)
        }
    }
}

@Composable
internal fun MusicRow(item: Music, open: (Music) -> Unit) = ItemRow(item.title, item.subtitle, item.imageUrl) { open(item) }

/** A row with a square of the accent colour in place of a cover. */
@Composable
internal fun ActionRow(glyph: Glyph, label: String, run: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().press(run).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(52.dp).background(MAccent), contentAlignment = Alignment.Center) { LineIcon(glyph) }
        Text(label, color = Color.White, style = W10Body)
    }
}

@Composable
internal fun Tiles(items: List<Music>, open: (Music) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(items.size) { index ->
            val item = items[index]
            Column(Modifier.width(140.dp).press { open(item) }) {
                Cover(item.imageUrl, 140.dp)
                OneLine(item.title, W10Note, Color.White, Modifier.padding(top = 4.dp))
                if (item.kind != MusicKind.Artist) OneLine(item.subtitle, W10Small, W10Grey)
            }
        }
    }
}

@Composable
internal fun MiniPlayer(model: MeloModel, expand: () -> Unit) {
    val player by model.ui.stablePlayerState.collectAsStateWithLifecycle()
    val position by model.ui.currentPlaybackPosition.collectAsStateWithLifecycle()
    val song = player.currentSong ?: return
    val done = if (player.totalDuration > 0) (position.toFloat() / player.totalDuration).coerceIn(0f, 1f) else 0f
    Column(Modifier.fillMaxWidth().background(W10Bar)) {
        Box(Modifier.fillMaxWidth().height(2.dp).background(W10Line)) {
            Box(Modifier.fillMaxWidth(done).fillMaxHeight().background(MAccent))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).clickable(onClick = expand), verticalAlignment = Alignment.CenterVertically) {
                Cover(song.albumArtUriString, 64.dp)
                Column(Modifier.padding(start = 12.dp)) {
                    OneLine(song.title, W10Body)
                    OneLine(song.displayArtist, W10Small, W10Grey)
                }
            }
            IconButton(
                if (player.isPlaying) Glyph.Pause else Glyph.Play,
                if (player.isPlaying) R.string.melo_pause else R.string.common_play,
            ) { model.ui.playPause() }
            IconButton(Glyph.Next, R.string.melo_next) { model.ui.nextSong() }
        }
    }
}
