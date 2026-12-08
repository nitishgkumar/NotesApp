package com.app.notesapp.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

// Brand palette. Dynamic colour (Android 12+) overrides these when enabled.
internal val Indigo10 = Color(0xFF0E0F4A)
internal val Indigo20 = Color(0xFF1F2172)
internal val Indigo40 = Color(0xFF3F43B5)
internal val Indigo80 = Color(0xFFBEC2FF)
internal val Indigo90 = Color(0xFFE0E0FF)

internal val Amber30 = Color(0xFF5C4300)
internal val Amber40 = Color(0xFF7A5900)
internal val Amber80 = Color(0xFFF7BE3A)
internal val Amber90 = Color(0xFFFFDEA6)

internal val Neutral10 = Color(0xFF1B1B21)
internal val Neutral20 = Color(0xFF303036)
internal val Neutral90 = Color(0xFFE4E1E9)
internal val Neutral99 = Color(0xFFFFFBFF)

internal val Error40 = Color(0xFFBA1A1A)
internal val Error80 = Color(0xFFFFB4AB)

/** Background tints for note cards, light and dark variants. */
object NoteCardColors {
    val light = listOf(
        Color(0xFFFFFFFF), Color(0xFFFFF4C2), Color(0xFFDDF5DC),
        Color(0xFFD9ECFF), Color(0xFFFFDDE7), Color(0xFFEBDDFF),
    )
    val dark = listOf(
        Color(0xFF2A2A31), Color(0xFF4A4120), Color(0xFF263F2A),
        Color(0xFF1F3550), Color(0xFF4D2734), Color(0xFF3A2C55),
    )
}

/** Card background for the colour at [index] (NoteColor ordinal), matching the current theme. */
@Composable
@ReadOnlyComposable
fun noteCardColor(index: Int): Color {
    val palette = if (LocalIsDarkTheme.current) NoteCardColors.dark else NoteCardColors.light
    return palette[index.coerceIn(0, palette.lastIndex)]
}

/** Swatch shown in the colour picker (always the light variant, so colours are recognisable). */
fun noteSwatchColor(index: Int): Color =
    NoteCardColors.light[index.coerceIn(0, NoteCardColors.light.lastIndex)]
