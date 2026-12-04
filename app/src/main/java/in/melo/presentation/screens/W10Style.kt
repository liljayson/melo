/*
 * Copyright (C) 2026 Melo Project
 *
 * Licensed under the GNU General Public License, version 3 or later.
 * You may obtain a copy of the License at
 *
 *      https://www.gnu.org/licenses/gpl-3.0.html
 */
package `in`.melo.presentation.screens

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Colours and text styles of the Windows 10 Mobile design. */
internal val W10Accent = Color(0xFF0063B1)
internal val W10Bar = Color(0xFF1F1F1F)
internal val W10Button = Color(0xFF333333)
internal val W10Grey = Color(0xFFAAAAAA)
internal val W10Line = Color(0xFF555555)
internal val W10Gradient = Brush.verticalGradient(0f to Color(0xFF123A5E), 0.55f to Color(0xFF4B2A63), 1f to Color(0xFF111111))

private val TinySize = 12.sp
private val BodySize = 15.sp
private val NoteSize = 14.sp
private val TabSize = 20.sp
private val TitleSize = 24.sp
private val CoverSize = 40.sp

internal val W10Small = TextStyle(fontSize = TinySize)
internal val W10Body = TextStyle(fontSize = BodySize)
internal val W10Note = TextStyle(fontSize = NoteSize)
internal val W10Head = TextStyle(fontSize = BodySize, fontWeight = FontWeight.SemiBold)
internal val W10Tab = TextStyle(fontSize = TabSize, fontWeight = FontWeight.Light)
internal val W10Title = TextStyle(fontSize = TitleSize)
internal val W10Cover = TextStyle(fontSize = CoverSize, fontWeight = FontWeight.Light)

private val HubSize = 96.sp
private val SectionSize = 42.sp
private val EntrySize = 30.sp
private val HeroSize = 26.sp

internal val WpAccent = Color(0xFFA4004F)
internal val WpHub = TextStyle(fontSize = HubSize, fontWeight = FontWeight.Light)
internal val WpSection = TextStyle(fontSize = SectionSize, fontWeight = FontWeight.Light)
internal val WpEntry = TextStyle(fontSize = EntrySize, fontWeight = FontWeight.Light)
internal val WpHero = TextStyle(fontSize = HeroSize, fontWeight = FontWeight.Light)
