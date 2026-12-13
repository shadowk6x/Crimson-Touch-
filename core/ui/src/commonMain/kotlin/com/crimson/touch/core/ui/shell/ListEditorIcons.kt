package com.crimson.touch.core.ui.shell

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Pixel-perfect vector icons for the List Editor screen.
 * Strictly uses Compose ImageVector paths (zero text/emojis).
 */
object ListEditorIcons {

    private fun icon(name: String, draw: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply(draw).build()

    val Back: ImageVector = icon("Back") {
        path(
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(19f, 12f); lineTo(5f, 12f)
            moveTo(12f, 19f); lineTo(5f, 12f); lineTo(12f, 5f)
        }
    }

    val Layers: ImageVector = icon("Layers") {
        path(
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 2f); lineTo(2f, 7f); lineTo(12f, 12f); lineTo(22f, 7f); lineTo(12f, 2f); close()
            moveTo(2f, 12f); lineTo(12f, 17f); lineTo(22f, 12f)
            moveTo(2f, 17f); lineTo(12f, 22f); lineTo(22f, 17f)
        }
    }

    val MoreVert: ImageVector = icon("MoreVert") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 8f); arcTo(2f, 2f, 0f, true, false, 12f, 4f); arcTo(2f, 2f, 0f, false, false, 12f, 8f)
            moveTo(12f, 14f); arcTo(2f, 2f, 0f, true, false, 12f, 10f); arcTo(2f, 2f, 0f, false, false, 12f, 14f)
            moveTo(12f, 20f); arcTo(2f, 2f, 0f, true, false, 12f, 16f); arcTo(2f, 2f, 0f, false, false, 12f, 20f)
        }
    }

    val Book: ImageVector = icon("Book") {
        path(
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(4f, 19.5f); curveTo(4f, 18.12f, 5.12f, 17f, 6.5f, 17f); horizontalLineTo(20f)
            moveTo(4f, 4.5f); curveTo(4f, 3.12f, 5.12f, 2f, 6.5f, 2f); horizontalLineTo(20f); verticalLineTo(22f); horizontalLineTo(6.5f); curveTo(5.12f, 22f, 4f, 20.88f, 4f, 19.5f); close()
        }
    }

    val ChevronDown: ImageVector = icon("ChevronDown") {
        path(
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2.5f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f)
        }
    }

    val Volume: ImageVector = icon("Volume") {
        path(
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(4f, 4f); horizontalLineTo(8f); verticalLineTo(20f); horizontalLineTo(4f); close()
            moveTo(10f, 4f); horizontalLineTo(14f); verticalLineTo(20f); horizontalLineTo(10f); close()
            moveTo(16f, 4f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(16f); close()
            moveTo(6f, 8f); horizontalLineTo(6.01f)
            moveTo(12f, 8f); horizontalLineTo(12.01f)
            moveTo(18f, 8f); horizontalLineTo(18.01f)
        }
    }

    val Star: ImageVector = icon("Star") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 2f); lineTo(15.09f, 8.26f); lineTo(22f, 9.27f); lineTo(17f, 14.14f); lineTo(18.18f, 21.02f); lineTo(12f, 17.77f); lineTo(5.82f, 21.02f); lineTo(7f, 14.14f); lineTo(2f, 9.27f); lineTo(8.91f, 8.26f); close()
        }
    }

    val Calendar: ImageVector = icon("Calendar") {
        path(
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(19f, 4f); horizontalLineTo(5f); curveTo(3.89f, 4f, 3f, 4.89f, 3f, 6f); verticalLineTo(20f); curveTo(3f, 21.1f, 3.89f, 22f, 5f, 22f); horizontalLineTo(19f); curveTo(20.1f, 22f, 21f, 21.1f, 21f, 20f); verticalLineTo(6f); curveTo(21f, 4.89f, 20.1f, 4f, 19f, 4f); close()
            moveTo(16f, 2f); verticalLineTo(6f)
            moveTo(8f, 2f); verticalLineTo(6f)
            moveTo(3f, 10f); horizontalLineTo(21f)
        }
    }

    val CheckCircle: ImageVector = icon("CheckCircle") {
        path(
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(22f, 11.08f); verticalLineTo(12f); arcTo(10f, 10f, 0f, true, true, 16.17f, 3.18f)
            moveTo(22f, 4f); lineTo(12f, 14.01f); lineTo(9f, 11.01f)
        }
    }

    val Refresh: ImageVector = icon("Refresh") {
        path(
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(23f, 4f); verticalLineTo(10f); horizontalLineTo(17f)
            moveTo(1f, 20f); verticalLineTo(14f); horizontalLineTo(7f)
            moveTo(3.51f, 9f); arcTo(9f, 9f, 0f, false, true, 18f, 5.64f); lineTo(23f, 10f)
            moveTo(1f, 14f); lineTo(6f, 18.36f); arcTo(9f, 9f, 0f, false, false, 20.49f, 15f)
        }
    }

    val EditPencil: ImageVector = icon("EditPencil") {
        path(
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(17f, 3f); arcTo(2.828f, 2.828f, 0f, true, true, 21f, 7f); lineTo(7.5f, 20.5f); lineTo(2f, 22f); lineTo(3.5f, 16.5f); close()
        }
    }

    val Lock: ImageVector = icon("Lock") {
        path(
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(19f, 11f); horizontalLineTo(5f); curveTo(3.89f, 11f, 3f, 11.89f, 3f, 13f); verticalLineTo(20f); curveTo(3f, 21.11f, 3.89f, 22f, 5f, 22f); horizontalLineTo(19f); curveTo(20.11f, 22f, 21f, 21.11f, 21f, 20f); verticalLineTo(13f); curveTo(21f, 11.89f, 20.11f, 11f, 19f, 11f); close()
            moveTo(7f, 11f); verticalLineTo(7f); arcTo(5f, 5f, 0f, false, true, 17f, 7f); verticalLineTo(11f)
        }
    }

    val Home: ImageVector = icon("Home") {
        path(
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(3f, 9f); lineTo(12f, 2f); lineTo(21f, 9f); verticalLineTo(20f); curveTo(21f, 21.1f, 20.1f, 22f, 19f, 22f); horizontalLineTo(5f); curveTo(3.9f, 22f, 3f, 21.1f, 3f, 20f); close()
            moveTo(9f, 22f); verticalLineTo(12f); horizontalLineTo(15f); verticalLineTo(22f)
        }
    }

    val Trash: ImageVector = icon("Trash") {
        path(
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(3f, 6f); horizontalLineTo(21f)
            moveTo(19f, 6f); verticalLineTo(20f); curveTo(19f, 21.1f, 18.1f, 22f, 17f, 22f); horizontalLineTo(7f); curveTo(5.9f, 22f, 5f, 21.1f, 5f, 20f); verticalLineTo(6f)
            moveTo(8f, 6f); verticalLineTo(4f); curveTo(8f, 2.9f, 8.9f, 2f, 10f, 2f); horizontalLineTo(14f); curveTo(15.1f, 2f, 16f, 2.9f, 16f, 4f); verticalLineTo(6f)
        }
    }

    val Save: ImageVector = icon("Save") {
        path(
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(19f, 21f); horizontalLineTo(5f); curveTo(3.89f, 21f, 3f, 20.1f, 3f, 19f); verticalLineTo(5f); curveTo(3f, 3.89f, 3.89f, 3f, 5f, 3f); horizontalLineTo(16f); lineTo(21f, 8f); verticalLineTo(19f); curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f); close()
            moveTo(17f, 21f); verticalLineTo(13f); horizontalLineTo(7f); verticalLineTo(21f)
            moveTo(7f, 3f); verticalLineTo(8f); horizontalLineTo(15f)
        }
    }
}
