package com.personal.habitstracker.ui.components

import androidx.compose.ui.graphics.Color

data class HabitColor(val key: String, val color: Color)

val HabitColorPalette: List<HabitColor> = listOf(
    HabitColor("red",    Color(0xFFE53935)),
    HabitColor("pink",   Color(0xFFD81B60)),
    HabitColor("purple", Color(0xFF8E24AA)),
    HabitColor("indigo", Color(0xFF3949AB)),
    HabitColor("blue",   Color(0xFF1E88E5)),
    HabitColor("teal",   Color(0xFF00897B)),
    HabitColor("green",  Color(0xFF43A047)),
    HabitColor("lime",   Color(0xFF7CB342)),
    HabitColor("yellow", Color(0xFFFDD835)),
    HabitColor("orange", Color(0xFFFB8C00)),
    HabitColor("brown",  Color(0xFF6D4C41)),
    HabitColor("grey",   Color(0xFF757575))
)

fun habitColorByKey(key: String): Color =
    HabitColorPalette.find { it.key == key }?.color ?: HabitColorPalette.first().color
