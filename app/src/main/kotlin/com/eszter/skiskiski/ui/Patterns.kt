package com.eszter.skiskiski.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import com.eszter.skiskiski.logic.ring

/** Every second dot of a grid, faint enough for text to sit on: ticked sets. Clip first. */
fun Modifier.faintDots(colour: Color) = drawBehind {
    val pitch = dotPitchPx()
    dotGrid(SolidColor(colour.copy(alpha = 0.16f)), pitch * 2, pitch * DOT)
}

/** A rounded square of separate dots, 12 across: warm-up sets. */
val dottedSquare = ring(12, corner = 4f)
