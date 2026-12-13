package com.crimson.touch.core.ui.shell

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object DetailIcons {
    private fun icon(name: String, draw: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply(draw).build()

    val Back: ImageVector = icon("Back") {
        path(fill = null, stroke = SolidColor(Color.White), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(19f, 12f); lineTo(5f, 12f)
            moveTo(12f, 19f); lineTo(5f, 12f); lineTo(12f, 5f)
        }
    }

    val Search: ImageVector = icon("Search") {
        path(fill = null, stroke = SolidColor(Color.White), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
            moveTo(11f, 19f); arcTo(8f, 8f, 0f, true, false, 11f, 3f); arcTo(8f, 8f, 0f, false, false, 11f, 19f)
            moveTo(21f, 21f); lineTo(16.65f, 16.65f)
        }
    }

    val Bookmark: ImageVector = icon("Bookmark") {
        path(fill = null, stroke = SolidColor(Color.White), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(19f, 21f); lineTo(12f, 16f); lineTo(5f, 21f); verticalLineTo(5f); curveTo(5f, 3.9f, 5.9f, 3f, 7f, 3f); horizontalLineTo(17f); curveTo(18.1f, 3f, 19f, 3.9f, 19f, 5f); close()
        }
    }

    val BookmarkFilled: ImageVector = icon("BookmarkFilled") {
        path(fill = SolidColor(Color.White)) {
            moveTo(17f, 3f); horizontalLineTo(7f); curveTo(5.9f, 3f, 5f, 3.9f, 5f, 5f); verticalLineTo(21f); lineTo(12f, 16f); lineTo(19f, 21f); verticalLineTo(5f); curveTo(19f, 3.9f, 18.1f, 3f, 17f, 3f); close()
        }
    }

    val MoreVert: ImageVector = icon("MoreVert") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 8f); arcTo(2f, 2f, 0f, true, false, 12f, 4f); arcTo(2f, 2f, 0f, false, false, 12f, 8f)
            moveTo(12f, 14f); arcTo(2f, 2f, 0f, true, false, 12f, 10f); arcTo(2f, 2f, 0f, false, false, 12f, 14f)
            moveTo(12f, 20f); arcTo(2f, 2f, 0f, true, false, 12f, 16f); arcTo(2f, 2f, 0f, false, false, 12f, 20f)
        }
    }

    val Clock: ImageVector = icon("Clock") {
        path(fill = null, stroke = SolidColor(Color.White), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(12f, 22f); arcTo(10f, 10f, 0f, true, false, 12f, 2f); arcTo(10f, 10f, 0f, false, false, 12f, 22f)
            moveTo(12f, 6f); verticalLineTo(12f); lineTo(16f, 14f)
        }
    }

    val Play: ImageVector = icon("Play") {
        path(fill = SolidColor(Color.White)) {
            moveTo(8f, 5f); lineTo(19f, 12f); lineTo(8f, 19f); close()
        }
    }

    val PlayDark: ImageVector = icon("PlayDark") {
        path(fill = SolidColor(Color(0xFF0F1115))) {
            moveTo(8f, 5f); lineTo(19f, 12f); lineTo(8f, 19f); close()
        }
    }

    val Plus: ImageVector = icon("Plus") {
        path(fill = null, stroke = SolidColor(Color.White), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
            moveTo(12f, 5f); verticalLineTo(19f); moveTo(5f, 12f); horizontalLineTo(19f)
        }
    }

    val Pause: ImageVector = icon("Pause") {
        path(fill = SolidColor(Color(0xFF0F1115))) {
            moveTo(6f, 5f); horizontalLineTo(10f); verticalLineTo(19f); horizontalLineTo(6f); close()
            moveTo(14f, 5f); horizontalLineTo(18f); verticalLineTo(19f); horizontalLineTo(14f); close()
        }
    }

    val Close: ImageVector = icon("Close") {
        path(fill = null, stroke = SolidColor(Color(0xFF0F1115)), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
            moveTo(18f, 6f); lineTo(6f, 18f); moveTo(6f, 6f); lineTo(18f, 18f)
        }
    }

    val Download: ImageVector = icon("Download") {
        path(fill = null, stroke = SolidColor(Color.White), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(21f, 15f); verticalLineTo(19f); curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f); horizontalLineTo(5f); curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f); verticalLineTo(15f)
            moveTo(7f, 10f); lineTo(12f, 15f); lineTo(17f, 10f)
            moveTo(12f, 15f); verticalLineTo(3f)
        }
    }

    val Share: ImageVector = icon("Share") {
        path(fill = null, stroke = SolidColor(Color.White), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(18f, 8f); arcTo(3f, 3f, 0f, true, false, 18f, 2f); arcTo(3f, 3f, 0f, false, false, 18f, 8f)
            moveTo(6f, 15f); arcTo(3f, 3f, 0f, true, false, 6f, 9f); arcTo(3f, 3f, 0f, false, false, 6f, 15f)
            moveTo(18f, 22f); arcTo(3f, 3f, 0f, true, false, 18f, 16f); arcTo(3f, 3f, 0f, false, false, 18f, 22f)
            moveTo(8.59f, 13.51f); lineTo(15.42f, 17.49f)
            moveTo(15.41f, 6.51f); lineTo(8.59f, 10.49f)
        }
    }

    val Star: ImageVector = icon("Star") {
        path(fill = SolidColor(Color(0xFFFFC107))) {
            moveTo(12f, 2f); lineTo(15.09f, 8.26f); lineTo(22f, 9.27f); lineTo(17f, 14.14f); lineTo(18.18f, 21.02f); lineTo(12f, 17.77f); lineTo(5.82f, 21.02f); lineTo(7f, 14.14f); lineTo(2f, 9.27f); lineTo(8.91f, 8.26f); close()
        }
    }

    val Tv: ImageVector = icon("Tv") {
        path(fill = null, stroke = SolidColor(Color(0xFF8E95A5)), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(20f, 7f); horizontalLineTo(4f); curveTo(2.9f, 7f, 2f, 7.9f, 2f, 9f); verticalLineTo(17f); curveTo(2f, 18.1f, 2.9f, 19f, 4f, 19f); horizontalLineTo(20f); curveTo(21.1f, 19f, 22f, 18.1f, 22f, 17f); verticalLineTo(9f); curveTo(22f, 7.9f, 21.1f, 7f, 20f, 7f); close()
            moveTo(17f, 2f); lineTo(12f, 7f); lineTo(7f, 2f)
        }
    }

    val CheckCircle: ImageVector = icon("CheckCircle") {
        path(fill = null, stroke = SolidColor(Color(0xFF8E95A5)), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(22f, 11.08f); verticalLineTo(12f); arcTo(10f, 10f, 0f, true, true, 16.17f, 3.18f)
            moveTo(22f, 4f); lineTo(12f, 14.01f); lineTo(9f, 11.01f)
        }
    }

    val Calendar: ImageVector = icon("Calendar") {
        path(fill = null, stroke = SolidColor(Color(0xFF8E95A5)), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(19f, 4f); horizontalLineTo(5f); curveTo(3.89f, 4f, 3f, 4.9f, 3f, 6f); verticalLineTo(20f); curveTo(3f, 21.1f, 3.89f, 22f, 5f, 22f); horizontalLineTo(19f); curveTo(20.1f, 22f, 21f, 21.1f, 21f, 20f); verticalLineTo(6f); curveTo(21f, 4.9f, 20.1f, 4f, 19f, 4f); close()
            moveTo(16f, 2f); verticalLineTo(6f); moveTo(8f, 2f); verticalLineTo(6f); moveTo(3f, 10f); horizontalLineTo(21f)
        }
    }

    val Layers: ImageVector = icon("Layers") {
        path(fill = null, stroke = SolidColor(Color(0xFF8E95A5)), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(12f, 2f); lineTo(2f, 7f); lineTo(12f, 12f); lineTo(22f, 7f); close()
            moveTo(2f, 12f); lineTo(12f, 17f); lineTo(22f, 12f)
            moveTo(2f, 17f); lineTo(12f, 22f); lineTo(22f, 17f)
        }
    }

    val ChevronDown: ImageVector = icon("ChevronDown") {
        path(fill = null, stroke = SolidColor(Color(0xFF8E95A5)), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f)
        }
    }

    val ChevronRight: ImageVector = icon("ChevronRight") {
        path(fill = null, stroke = SolidColor(Color(0xFF8E95A5)), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(9f, 18f); lineTo(15f, 12f); lineTo(9f, 6f)
        }
    }

    val ArrowRight: ImageVector = icon("ArrowRight") {
        path(fill = null, stroke = SolidColor(Color.White), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(5f, 12f); horizontalLineTo(19f); moveTo(12f, 5f); lineTo(19f, 12f); lineTo(12f, 19f)
        }
    }

    val Refresh: ImageVector = icon("Refresh") {
        path(fill = null, stroke = SolidColor(Color.White), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(23f, 4f); verticalLineTo(10f); horizontalLineTo(17f)
            moveTo(1f, 20f); verticalLineTo(14f); horizontalLineTo(7f)
            moveTo(3.51f, 9f); arcTo(9f, 9f, 0f, false, true, 18.36f, 5.64f); lineTo(23f, 10f)
            moveTo(1f, 14f); lineTo(5.64f, 18.36f); arcTo(9f, 9f, 0f, false, false, 20.49f, 15f)
        }
    }

    val Filter: ImageVector = icon("Filter") {
        path(fill = null, stroke = SolidColor(Color.White), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(22f, 3f); horizontalLineTo(2f); lineTo(10f, 12.46f); verticalLineTo(19f); lineTo(14f, 21f); verticalLineTo(12.46f); close()
        }
    }

    val Sparkles: ImageVector = icon("Sparkles") {
        path(fill = SolidColor(Color(0xFFE2E6EE))) {
            moveTo(12f, 0f); lineTo(14.5f, 9.5f); lineTo(24f, 12f); lineTo(14.5f, 14.5f); lineTo(12f, 24f); lineTo(9.5f, 14.5f); lineTo(0f, 12f); lineTo(9.5f, 9.5f); close()
        }
    }

    val Flame: ImageVector = icon("Flame") {
        path(fill = null, stroke = SolidColor(Color.White), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(12f, 2f); curveTo(12f, 2f, 7f, 6.5f, 7f, 11f); curveTo(7f, 13.8f, 9.2f, 16f, 12f, 16f); curveTo(14.8f, 16f, 17f, 13.8f, 17f, 11f); curveTo(17f, 6.5f, 12f, 2f, 12f, 2f); close()
        }
    }

    val Compass: ImageVector = icon("Compass") {
        path(fill = null, stroke = SolidColor(Color.White), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(12f, 22f); arcTo(10f, 10f, 0f, true, false, 12f, 2f); arcTo(10f, 10f, 0f, false, false, 12f, 22f)
            moveTo(16.2f, 7.8f); lineTo(14.1f, 14.1f); lineTo(7.8f, 16.2f); lineTo(9.9f, 9.9f); close()
        }
    }

    val Smile: ImageVector = icon("Smile") {
        path(fill = null, stroke = SolidColor(Color.White), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(12f, 22f); arcTo(10f, 10f, 0f, true, false, 12f, 2f); arcTo(10f, 10f, 0f, false, false, 12f, 22f)
            moveTo(8f, 14f); curveTo(8f, 14f, 9.5f, 16f, 12f, 16f); curveTo(14.5f, 16f, 16f, 14f, 16f, 14f)
            moveTo(9f, 9f); verticalLineTo(9.01f); moveTo(15f, 9f); verticalLineTo(9.01f)
        }
    }

    val Heart: ImageVector = icon("Heart") {
        path(fill = null, stroke = SolidColor(Color.White), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(20.84f, 4.61f); curveTo(19.32f, 3.09f, 16.86f, 3.09f, 15.34f, 4.61f); lineTo(12f, 7.95f); lineTo(8.66f, 4.61f); curveTo(7.14f, 3.09f, 4.68f, 3.09f, 3.16f, 4.61f); curveTo(1.64f, 6.13f, 1.64f, 8.59f, 3.16f, 10.11f); lineTo(12f, 18.95f); lineTo(20.84f, 10.11f); curveTo(22.36f, 8.59f, 22.36f, 6.13f, 20.84f, 4.61f); close()
        }
    }

    val HeartFilled: ImageVector = icon("HeartFilled") {
        path(fill = SolidColor(Color.White)) {
            moveTo(20.84f, 4.61f); curveTo(19.32f, 3.09f, 16.86f, 3.09f, 15.34f, 4.61f)
            lineTo(12f, 7.95f); lineTo(8.66f, 4.61f); curveTo(7.14f, 3.09f, 4.68f, 3.09f, 3.16f, 4.61f)
            curveTo(1.64f, 6.13f, 1.64f, 8.59f, 3.16f, 10.11f); lineTo(12f, 18.95f); lineTo(20.84f, 10.11f)
            curveTo(22.36f, 8.59f, 22.36f, 6.13f, 20.84f, 4.61f); close()
        }
    }

    val Wand: ImageVector = icon("Wand") {
        path(fill = null, stroke = SolidColor(Color.White), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(15f, 4f); lineTo(20f, 9f); moveTo(2f, 22f); lineTo(17f, 7f)
            moveTo(18f, 2f); verticalLineTo(4f); moveTo(20f, 4f); horizontalLineTo(22f)
        }
    }

    val Shield: ImageVector = icon("Shield") {
        path(fill = null, stroke = SolidColor(Color.White), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(12f, 22f); curveTo(12f, 22f, 20f, 18f, 20f, 12f); verticalLineTo(5f); lineTo(12f, 2f); lineTo(4f, 5f); verticalLineTo(12f); curveTo(4f, 18f, 12f, 22f, 12f, 22f); close()
        }
    }

    val Volume: ImageVector = icon("Volume") {
        path(fill = null, stroke = SolidColor(Color.White), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(11f, 5f); lineTo(6f, 9f); horizontalLineTo(2f); verticalLineTo(15f); horizontalLineTo(6f); lineTo(11f, 19f); verticalLineTo(5f); close()
            moveTo(15.54f, 8.46f); arcTo(5f, 5f, 0f, false, true, 15.54f, 15.54f)
            moveTo(19.07f, 4.93f); arcTo(10f, 10f, 0f, false, true, 19.07f, 19.07f)
        }
    }
}
