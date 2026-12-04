/*
 * Copyright (C) 2026 Melo Project
 *
 * Licensed under the GNU General Public License, version 3 or later.
 * You may obtain a copy of the License at
 *
 *      https://www.gnu.org/licenses/gpl-3.0.html
 */
package `in`.melo.presentation.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import `in`.melo.R

private const val COLUMNS = 6
private const val PREFS = "tile_start"
private const val KEY = "layout_w10"

/** Tile sizes in grid cells: small, medium and wide. */
private enum class TileSize(val w: Int, val h: Int) { S(1, 1), M(2, 2), W(4, 2) }

private data class Tile(val id: String, val size: TileSize)

private data class TileContent(val label: String, val open: () -> Unit)

private val defaultTiles = listOf(
    Tile("continue", TileSize.W), Tile("library", TileSize.M), Tile("search", TileSize.M),
    Tile("liked", TileSize.M), Tile("playlists", TileSize.M), Tile("mix", TileSize.W),
    Tile("downloads", TileSize.M), Tile("new", TileSize.M),
)

private fun loadTiles(context: Context): List<Tile> {
    val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) ?: return defaultTiles
    return saved.split(',').mapNotNull { entry ->
        val id = entry.substringBefore(':')
        val size = TileSize.entries.firstOrNull { it.name == entry.substringAfter(':') }
        if (size != null && defaultTiles.any { it.id == id }) Tile(id, size) else null
    }.distinctBy(Tile::id)
}

private fun saveTiles(context: Context, tiles: List<Tile>) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        .putString(KEY, tiles.joinToString(",") { "${it.id}:${it.size.name}" })
        .apply()
}

/** Places each tile in the first free spot, row by row. Returns column and row per tile. */
private fun pack(tiles: List<Tile>): Map<String, Pair<Int, Int>> {
    val used = HashSet<Pair<Int, Int>>()
    val result = HashMap<String, Pair<Int, Int>>()
    for (tile in tiles) {
        var row = 0
        var placed = false
        while (!placed) {
            for (column in 0..COLUMNS - tile.size.w) {
                val cells = (0 until tile.size.w).flatMap { x -> (0 until tile.size.h).map { y -> column + x to row + y } }
                if (cells.none { it in used }) {
                    used.addAll(cells)
                    result[tile.id] = column to row
                    placed = true
                    break
                }
            }
            row++
        }
    }
    return result
}

/** The start screen of the design: tap a tile to open it, hold to drag, resize or unpin. */
@Composable
fun TileStartScreen(actions: Map<String, () -> Unit>) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var tiles by remember { mutableStateOf(loadTiles(context)) }
    var editing by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<String?>(null) }
    var dragged by remember { mutableStateOf<String?>(null) }

    val labels = mapOf(
        "continue" to stringResource(R.string.w10_continue), "library" to stringResource(R.string.w10_library),
        "search" to stringResource(R.string.w10_search), "liked" to stringResource(R.string.w10_liked),
        "playlists" to stringResource(R.string.w10_playlists), "mix" to stringResource(R.string.w10_mix),
        "downloads" to stringResource(R.string.w10_downloads), "new" to stringResource(R.string.w10_new),
    )
    val contents = labels.mapValues { (id, label) -> TileContent(label) { actions[id]?.invoke() } }
    val visible = tiles.filter { it.id in contents }
    val positions = pack(visible)
    val currentVisible by rememberUpdatedState(visible)
    val currentPositions by rememberUpdatedState(positions)

    Column(Modifier.fillMaxSize()) {
    Column(
        Modifier
            .weight(1f)
            .fillMaxWidth()
            .background(W10Gradient)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 8.dp, end = 8.dp, top = 40.dp, bottom = 8.dp),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val gap = 4.dp
            val cell = (maxWidth - gap * (COLUMNS - 1)) / COLUMNS
            val step = cell + gap
            val rowHeight = cell * 0.93f
            val rowStep = rowHeight + gap
            val stepPx = with(LocalDensity.current) { step.toPx() }
            val rowPx = with(LocalDensity.current) { rowStep.toPx() }
            val rows = visible.maxOfOrNull { positions.getValue(it.id).second + it.size.h } ?: 0
            Box(Modifier.fillMaxWidth().height(rowStep * rows)) {
                visible.forEach { tile ->
                    key(tile.id) {
                        val content = contents.getValue(tile.id)
                        val (column, row) = positions.getValue(tile.id)
                        val currentContent by rememberUpdatedState(content)
                        val tap = {
                            if (editing) selected = tile.id else currentContent.open()
                        }
                        Box(
                            Modifier
                                .offset(x = step * column, y = rowStep * row)
                                .size(
                                    width = cell * tile.size.w + gap * (tile.size.w - 1),
                                    height = rowHeight * tile.size.h + gap * (tile.size.h - 1),
                                )
                                .zIndex(if (dragged == tile.id) 1f else 0f)
                                .background(W10Accent.copy(alpha = if (dragged == tile.id) 1f else 0.85f))
                                .then(
                                    if (editing && selected == tile.id) Modifier.border(BorderStroke(3.dp, Color.White))
                                    else Modifier,
                                )
                                .semantics(mergeDescendants = true) {
                                    role = Role.Button
                                    onClick { tap(); true }
                                }
                                .pointerInput(tile.id) {
                                    // The empty long press keeps a held tile from also counting as a tap.
                                    detectTapGestures(onLongPress = {}, onTap = { tap() })
                                }
                                .pointerInput(tile.id, stepPx, rowPx) {
                                    var pointer = Offset.Zero
                                    var lastOver: String? = null
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { start ->
                                            val (c, r) = currentPositions.getValue(tile.id)
                                            pointer = Offset(c * stepPx, r * rowPx) + start
                                            lastOver = null
                                            editing = true
                                            selected = tile.id
                                            dragged = tile.id
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                        onDrag = { change, amount ->
                                            change.consume()
                                            pointer += amount
                                            val over = currentVisible.firstOrNull { other ->
                                                val (c, r) = currentPositions.getValue(other.id)
                                                pointer.x >= c * stepPx && pointer.x < (c + other.size.w) * stepPx &&
                                                    pointer.y >= r * rowPx && pointer.y < (r + other.size.h) * rowPx
                                            }?.id
                                            if (over != null && over != tile.id && over != lastOver) {
                                                val list = tiles.toMutableList()
                                                val from = list.indexOfFirst { it.id == tile.id }
                                                val to = list.indexOfFirst { it.id == over }
                                                list.add(to, list.removeAt(from))
                                                tiles = list
                                            }
                                            lastOver = over
                                        },
                                        onDragEnd = { dragged = null; saveTiles(context, tiles) },
                                        onDragCancel = { dragged = null; saveTiles(context, tiles) },
                                    )
                                },
                        ) {
                            Text(
                                text = if (tile.size == TileSize.S) content.label.take(1) else content.label,
                                color = Color.White,
                                style = W10Small,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
    Column(Modifier.fillMaxWidth().background(W10Bar).padding(8.dp)) {
        Text(
            stringResource(if (editing) R.string.w10_hint_drag else R.string.w10_hint_hold),
            color = W10Grey,
            style = W10Small,
        )
        if (editing) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)) {
                val chosen = selected?.takeIf { id -> tiles.any { it.id == id } }
                if (chosen != null) {
                    BarButton(stringResource(R.string.w10_size)) {
                        tiles = tiles.map { tile ->
                            if (tile.id != chosen) tile
                            else tile.copy(size = TileSize.entries[(tile.size.ordinal + 1) % TileSize.entries.size])
                        }
                        saveTiles(context, tiles)
                    }
                    BarButton(stringResource(R.string.w10_unpin)) {
                        tiles = tiles.filterNot { it.id == chosen }
                        selected = null
                        saveTiles(context, tiles)
                    }
                }
                BarButton(stringResource(R.string.w10_reset)) { tiles = defaultTiles; selected = null; saveTiles(context, tiles) }
                BarButton(stringResource(R.string.w10_done)) { editing = false; selected = null }
            }
        }
    }
    }
}

@Composable
private fun BarButton(label: String, run: () -> Unit) {
    Box(
        Modifier.height(44.dp).background(W10Button).clickable(onClick = run).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = Color.White, style = W10Small, maxLines = 1) }
}
