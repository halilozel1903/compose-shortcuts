package io.github.halilozel1903.shortcuts.sample

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** The line icons of the app, on a 24 by 24 grid. */
object Icons {
    val Add = icon("M12 5V19M5 12H19")
    val Back = icon("M19 12H5M11 6L5 12L11 18")
    val Notes = icon("M6 4H18V20H6ZM9 9H15M9 13H15")
    val Pin = icon("M9 4H15L14 10L17 14H7L10 10ZM12 14V20")
    val Archive = icon("M4 5H20V9H4ZM6 9V19H18V9M10 13H14")
    val Copy = icon("M9 9H19V19H9ZM15 9V5H5V15H9")
    val Keyboard = icon("M3 7H21V17H3ZM7 10.5H7.01M10.5 10.5H10.51M14 10.5H14.01M17 10.5H17.01M8 14H16")

    private fun icon(path: String): ImageVector = ImageVector.Builder(
        defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
    ).addPath(
        addPathNodes(path),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.8f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ).build()
}
