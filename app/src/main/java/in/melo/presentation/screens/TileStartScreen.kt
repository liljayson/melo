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
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import `in`.melo.MeloModel
import `in`.melo.R
import `in`.melo.data.Music
import `in`.melo.presentation.components.MiniPlayerHeight
import `in`.melo.presentation.components.SmartImage
import `in`.melo.presentation.navigation.Screen
import `in`.melo.presentation.navigation.navigateSafely
import `in`.melo.presentation.navigation.navigateToTopLevelSafely
import `in`.melo.presentation.navigation.openMusic

private const val COLUMNS = 6
private const val PREFS = "tile_start"
private const val KEY = "layout"

/** Tile sizes in grid cells: small, medium and wide. */
private enum class TileSize(val w: Int, val h: Int) { S(1, 1), M(2, 2), W(4, 2) }

private data class Tile(val id: String, val size: TileSize)

private data class TileContent(val label: String, val open: () -> Unit, val music: Music? = null)

private val defaultTiles = listOf(
    Tile("recent0", TileSize.W), Tile("library", TileSize.M),
    Tile("search", TileSize.M), Tile("recent1", TileSize.M), Tile("recent2", TileSize.M),
    Tile("recent3", TileSize.W), Tile("explore", TileSize.M),
    Tile("history", TileSize.M), Tile("equalizer", TileSize.M), Tile("settings", TileSize.M),
)

private fun loadTiles(context: Context): List<Tile> {
    val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        ?.split(',')
        ?.mapNotNull { entry ->
            val id = entry.substringBefore(':')
            val size = TileSize.entries.firstOrNull { it.name == entry.substringAfter(':') }
            if (size != null && defaultTiles.any { it.id == id }) Tile(id, size) else null
        }
        ?.distinctBy(Tile::id)
        .orEmpty()
    return saved + defaultTiles.filter { tile -> saved.none { it.id == tile.id } }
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

/** A start screen of tiles: tap to open, hold to drag and resize. */
@Composable
fun TileStartScreen(model: MeloModel, navController: NavHostController, paddingValues: PaddingValues) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val recent by model.recent.collectAsStateWithLifecycle()
    var tiles by remember { mutableStateOf(loadTiles(context)) }
    var editing by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<String?>(null) }
    var dragged by remember { mutableStateOf<String?>(null) }

    fun page(label: String, route: String, topLevel: Boolean) = TileContent(label, {
        if (topLevel) navController.navigateToTopLevelSafely(route) else navController.navigateSafely(route)
    })
    val contents = buildMap {
        put("library", page(stringResource(R.string.nav_bar_library), Screen.Library.route, true))
        put("search", page(stringResource(R.string.nav_bar_search), Screen.Search.route, true))
        put("explore", page(stringResource(R.string.nav_bar_explore), Screen.Explore.route, true))
        put("history", page(stringResource(R.string.history_title), Screen.History.route, false))
        put("equalizer", page(stringResource(R.string.pipeline_equalizer), Screen.Equalizer.route, false))
        put("settings", page(stringResource(R.string.common_settings), Screen.Settings.route, false))
        recent.take(4).forEachIndexed { index, item ->
            put("recent$index", TileContent(item.title, { navController.openMusic(model.ui, item) }, item))
        }
    }
    val visible = tiles.filter { it.id in contents }
    val positions = pack(visible)
    val currentVisible by rememberUpdatedState(visible)
    val currentPositions by rememberUpdatedState(positions)
    val colors = MaterialTheme.colorScheme

    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(colors.primaryContainer, colors.surface)))
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 8.dp, end = 8.dp, top = 24.dp, bottom = paddingValues.calculateBottomPadding() + MiniPlayerHeight + 16.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            val chosen = selected
            if (editing) {
                if (chosen != null) {
                    TextButton(onClick = {
                        tiles = tiles.map { tile ->
                            if (tile.id != chosen) tile
                            else tile.copy(size = TileSize.entries[(tile.size.ordinal + 1) % TileSize.entries.size])
                        }
                        saveTiles(context, tiles)
                    }) { Text(stringResource(R.string.audio_cache_sort_size)) }
                }
                TextButton(onClick = { editing = false; selected = null }) { Text(stringResource(R.string.common_done)) }
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val gap = 4.dp
            val cell = (maxWidth - gap * (COLUMNS - 1)) / COLUMNS
            val step = cell + gap
            val stepPx = with(LocalDensity.current) { step.toPx() }
            val rows = visible.maxOfOrNull { positions.getValue(it.id).second + it.size.h } ?: 0
            Box(Modifier.fillMaxWidth().height(step * rows)) {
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
                                .offset(x = step * column, y = step * row)
                                .size(
                                    width = cell * tile.size.w + gap * (tile.size.w - 1),
                                    height = cell * tile.size.h + gap * (tile.size.h - 1),
                                )
                                .zIndex(if (dragged == tile.id) 1f else 0f)
                                .background(colors.primary.copy(alpha = if (dragged == tile.id) 1f else 0.85f))
                                .then(
                                    if (editing && selected == tile.id) Modifier.border(BorderStroke(3.dp, colors.onSurface))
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
                                .pointerInput(tile.id, stepPx) {
                                    var pointer = Offset.Zero
                                    var lastOver: String? = null
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { start ->
                                            val (c, r) = currentPositions.getValue(tile.id)
                                            pointer = Offset(c * stepPx, r * stepPx) + start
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
                                                    pointer.y >= r * stepPx && pointer.y < (r + other.size.h) * stepPx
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
                            val music = content.music
                            if (music != null) {
                                SmartImage(
                                    model = music.imageUrl ?: music.artwork.takeIf { it != 0 },
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Text(
                                text = if (tile.size == TileSize.S) content.label.take(1) else content.label,
                                color = colors.onPrimary,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .then(if (music != null) Modifier.fillMaxWidth().background(colors.primary.copy(alpha = 0.85f)) else Modifier)
                                    .padding(8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
