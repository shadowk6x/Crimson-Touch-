package com.crimson.touch.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom Compose ImageVector icons for the Discover screen.
 * Absolutely zero emojis used; pure vector geometry.
 */
internal object DiscoverVectorIcons {

    private fun buildIcon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()

    /** Filter Sliders (Control knobs) */
    val FilterSliders: ImageVector by lazy {
        buildIcon("FilterSliders") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Top line & slider
                moveTo(3f, 7f); horizontalLineTo(10f)
                moveTo(14f, 7f); horizontalLineTo(21f)
                // Middle line & slider
                moveTo(3f, 17f); horizontalLineTo(14f)
                moveTo(18f, 17f); horizontalLineTo(21f)
            }
            // Slider knobs
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 4f); verticalLineTo(10f)
                moveTo(14f, 14f); verticalLineTo(20f)
            }
        }
    }

    /** Up & Down selector arrows (⇅) */
    val UpDownSelector: ImageVector by lazy {
        buildIcon("UpDownSelector") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Up arrow
                moveTo(9f, 6f); lineTo(12f, 3f); lineTo(15f, 6f)
                // Down arrow
                moveTo(9f, 18f); lineTo(12f, 21f); lineTo(15f, 18f)
            }
        }
    }

    /** Small Calendar icon for card year metadata */
    val CalendarIcon: ImageVector by lazy {
        buildIcon("CalendarIcon") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Body
                moveTo(4f, 5f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(4f); close()
                // Top header line
                moveTo(4f, 9f); horizontalLineTo(20f)
                // Pins
                moveTo(8f, 3f); verticalLineTo(6f)
                moveTo(16f, 3f); verticalLineTo(6f)
            }
        }
    }

    /** Small TV / Format icon for card format metadata */
    val FormatTvIcon: ImageVector by lazy {
        buildIcon("FormatTvIcon") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Screen body
                moveTo(3f, 6f); horizontalLineTo(21f); verticalLineTo(17f); horizontalLineTo(3f); close()
                // Stand
                moveTo(10f, 20f); horizontalLineTo(14f)
                moveTo(12f, 17f); verticalLineTo(20f)
            }
        }
    }

    /** Magnifying glass search lens */
    val SearchLens: ImageVector by lazy {
        buildIcon("SearchLens") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Circle
                moveTo(11f, 19f)
                curveTo(15.4183f, 19f, 19f, 15.4183f, 19f, 11f)
                curveTo(19f, 6.58172f, 15.4183f, 3f, 11f, 3f)
                curveTo(6.58172f, 3f, 3f, 6.58172f, 3f, 11f)
                curveTo(3f, 15.4183f, 6.58172f, 19f, 11f, 19f)
                close()
                // Handle
                moveTo(21f, 21f); lineTo(16.65f, 16.65f)
            }
        }
    }

    /** Sparkle vector star icon */
    val SparkleIcon: ImageVector by lazy {
        buildIcon("SparkleIcon") {
            path(
                fill = SolidColor(Color.White),
                stroke = null
            ) {
                moveTo(12f, 2f)
                curveTo(12f, 7.52285f, 16.4771f, 12f, 22f, 12f)
                curveTo(16.4771f, 12f, 12f, 16.4771f, 12f, 22f)
                curveTo(12f, 16.4771f, 7.52285f, 12f, 2f, 12f)
                curveTo(7.52285f, 12f, 12f, 7.52285f, 12f, 2f)
                close()
            }
        }
    }

    /** Close 'X' icon */
    val CloseIcon: ImageVector by lazy {
        buildIcon("CloseIcon") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 6f); lineTo(6f, 18f)
                moveTo(6f, 6f); lineTo(18f, 18f)
            }
        }
    }
}
