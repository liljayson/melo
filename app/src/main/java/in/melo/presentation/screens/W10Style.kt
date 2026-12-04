/*
 * Copyright (C) 2026 Melo Project
 *
 * Licensed under the GNU General Public License, version 3 or later.
 * You may obtain a copy of the License at
 *
 *      https://www.gnu.org/licenses/gpl-3.0.html
 */
package `in`.melo.presentation.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import `in`.melo.R

/** Colours and text styles of the Windows 10 Mobile design. */
internal val W10Bar = Color(0xFF1F1F1F)
internal val W10Button = Color(0xFF333333)
internal val W10Grey = Color(0xFFAAAAAA)
internal val W10Line = Color(0xFF555555)

@OptIn(ExperimentalTextApi::class)
private fun openSans(weight: FontWeight) =
    Font(R.font.opensans_variable, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))

/** Open Sans, close to the phone design's type. */
private val W10Font = FontFamily(openSans(FontWeight.Light), openSans(FontWeight.Normal), openSans(FontWeight.SemiBold))

private val TinySize = 13.sp
private val BodySize = 16.sp
private val NoteSize = 14.sp
private val HeadSize = 15.sp
private val TabSize = 22.sp
private val TitleSize = 28.sp

internal val W10Small = TextStyle(fontFamily = W10Font, fontSize = TinySize)
internal val W10Body = TextStyle(fontFamily = W10Font, fontSize = BodySize)
internal val W10Note = TextStyle(fontFamily = W10Font, fontSize = NoteSize)
internal val W10Head = TextStyle(fontFamily = W10Font, fontSize = HeadSize, fontWeight = FontWeight.SemiBold)
internal val W10Tab = TextStyle(fontFamily = W10Font, fontSize = TabSize, fontWeight = FontWeight.Light)
internal val W10Title = TextStyle(fontFamily = W10Font, fontSize = TitleSize, fontWeight = FontWeight.Light)
