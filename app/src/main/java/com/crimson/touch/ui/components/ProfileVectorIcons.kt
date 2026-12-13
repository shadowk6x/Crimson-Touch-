package com.crimson.touch.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom high-precision vector icons for the Profile Bottom Sheet and Header components.
 * Strictly zero emojis used; all drawn with vector geometry and theme stroke paths.
 */
internal object ProfileVectorIcons {

    private fun buildIcon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()

    val Incognito: ImageVector by lazy {
        buildIcon("Incognito") {
            // Hat brim & crown
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 11f); horizontalLineTo(22f)
                moveTo(6f, 11f); lineTo(8f, 5f); horizontalLineTo(16f); lineTo(18f, 11f)
            }
            // Glasses lenses
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.5f, 14.5f); arcTo(2.5f, 2.5f, 0f, true, true, 7.5f, 19.5f); arcTo(2.5f, 2.5f, 0f, true, true, 7.5f, 14.5f)
                moveTo(16.5f, 14.5f); arcTo(2.5f, 2.5f, 0f, true, true, 16.5f, 19.5f); arcTo(2.5f, 2.5f, 0f, true, true, 16.5f, 14.5f)
                moveTo(10f, 17f); horizontalLineTo(14f)
            }
        }
    }

    val RescueMode: ImageVector by lazy {
        buildIcon("RescueMode") {
            // Shield & Lightning bolt
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f); lineTo(4f, 6f); verticalLineTo(11f); curveTo(4f, 16.5f, 7.8f, 20.5f, 12f, 22f); curveTo(16.2f, 20.5f, 20f, 16.5f, 20f, 11f); verticalLineTo(6f); close()
                moveTo(13f, 7f); lineTo(9.5f, 12.5f); horizontalLineTo(13f); lineTo(11f, 17f); lineTo(15f, 11.5f); horizontalLineTo(11.5f); close()
            }
        }
    }

    val OfflineMode: ImageVector by lazy {
        buildIcon("OfflineMode") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.5f, 18f); horizontalLineTo(7f)
                curveTo(4.8f, 18f, 3f, 16.2f, 3f, 14f)
                curveTo(3f, 12f, 4.5f, 10.3f, 6.5f, 10f)
                curveTo(7f, 7.1f, 9.5f, 5f, 12.3f, 5.2f)
                curveTo(15f, 5.4f, 17.1f, 7.4f, 17.5f, 10.1f)
                curveTo(19.5f, 10.3f, 21f, 12f, 21f, 14f)
                curveTo(21f, 16.2f, 19.5f, 18f, 18.5f, 18f)
                moveTo(5f, 4.5f); lineTo(19f, 19.5f)
            }
        }
    }

    val ViewProfile: ImageVector by lazy {
        buildIcon("ViewProfile") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 12f); arcTo(3.5f, 3.5f, 0f, true, false, 12f, 5f); arcTo(3.5f, 3.5f, 0f, true, false, 12f, 12f)
                moveTo(4.5f, 20f); curveTo(5f, 16.2f, 7.8f, 14.5f, 12f, 14.5f); curveTo(16.2f, 14.5f, 19f, 16.2f, 19.5f, 20f)
            }
        }
    }

    val ChangeService: ImageVector by lazy {
        buildIcon("ServiceHub") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.2f, 8.2f); lineTo(10.2f, 10.2f)
                moveTo(15.8f, 8.2f); lineTo(13.8f, 10.2f)
                moveTo(12f, 15.5f); verticalLineTo(14.5f)
                moveTo(9f, 6.5f); arcTo(2f, 2f, 0f, true, true, 5f, 6.5f); arcTo(2f, 2f, 0f, true, true, 9f, 6.5f)
                moveTo(19f, 6.5f); arcTo(2f, 2f, 0f, true, true, 15f, 6.5f); arcTo(2f, 2f, 0f, true, true, 19f, 6.5f)
                moveTo(14f, 18f); arcTo(2f, 2f, 0f, true, true, 10f, 18f); arcTo(2f, 2f, 0f, true, true, 14f, 18f)
                moveTo(14.5f, 12f); arcTo(2.5f, 2.5f, 0f, true, true, 9.5f, 12f); arcTo(2.5f, 2.5f, 0f, true, true, 14.5f, 12f)
            }
        }
    }

    val Extensions: ImageVector by lazy {
        buildIcon("Extensions") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 4f); horizontalLineTo(9f); verticalLineTo(6f); curveTo(9f, 7.7f, 12f, 7.7f, 12f, 6f); verticalLineTo(4f); horizontalLineTo(17f); verticalLineTo(9f)
                horizontalLineTo(15f); curveTo(13.3f, 9f, 13.3f, 12f, 15f, 12f); horizontalLineTo(17f); verticalLineTo(17f); horizontalLineTo(12f)
                verticalLineTo(15f); curveTo(12f, 13.3f, 9f, 13.3f, 9f, 15f); verticalLineTo(17f); horizontalLineTo(4f); verticalLineTo(12f)
                horizontalLineTo(6f); curveTo(7.7f, 12f, 7.7f, 9f, 6f, 9f); horizontalLineTo(4f); close()
            }
        }
    }

    val Downloads: ImageVector by lazy {
        buildIcon("Downloads") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f); verticalLineTo(15f)
                moveTo(12f, 15f); lineTo(7f, 10f)
                moveTo(12f, 15f); lineTo(17f, 10f)
                moveTo(4f, 19f); horizontalLineTo(20f)
            }
        }
    }

    val Activities: ImageVector by lazy {
        buildIcon("Activities") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 11.5f); curveTo(21f, 15.6f, 17.2f, 19f, 12.5f, 19f); curveTo(11f, 19f, 9.6f, 18.6f, 8.4f, 18f); lineTo(3f, 20f); lineTo(4.7f, 15.5f); curveTo(3.6f, 14.3f, 3f, 12.9f, 3f, 11.5f); curveTo(3f, 7.4f, 6.8f, 4f, 11.5f, 4f); curveTo(16.2f, 4f, 21f, 7.4f, 21f, 11.5f); close()
            }
        }
    }

    val Settings: ImageVector by lazy {
        buildIcon("SettingsControls") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6.5f); horizontalLineTo(20f)
                moveTo(4f, 12f); horizontalLineTo(20f)
                moveTo(4f, 17.5f); horizontalLineTo(20f)
                moveTo(10f, 6.5f); arcTo(2f, 2f, 0f, true, true, 6f, 6.5f); arcTo(2f, 2f, 0f, true, true, 10f, 6.5f)
                moveTo(17f, 12f); arcTo(2f, 2f, 0f, true, true, 13f, 12f); arcTo(2f, 2f, 0f, true, true, 17f, 12f)
                moveTo(12f, 17.5f); arcTo(2f, 2f, 0f, true, true, 8f, 17.5f); arcTo(2f, 2f, 0f, true, true, 12f, 17.5f)
            }
        }
    }

    val Bell: ImageVector by lazy {
        buildIcon("Bell") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 8f); curveTo(18f, 4.7f, 15.3f, 2f, 12f, 2f); curveTo(8.7f, 2f, 6f, 4.7f, 6f, 8f); verticalLineTo(13f); lineTo(4f, 16f); horizontalLineTo(20f); lineTo(18f, 13f); close()
                moveTo(9f, 17f); curveTo(9f, 18.7f, 10.3f, 20f, 12f, 20f); curveTo(13.7f, 20f, 15f, 18.7f, 15f, 17f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        buildIcon("ChevronRight") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 5f); lineTo(16f, 12f); lineTo(9f, 19f)
            }
        }
    }

    val Logout: ImageVector by lazy {
        buildIcon("Logout") {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 21f); horizontalLineTo(5f); curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f); verticalLineTo(5f); curveTo(3f, 3.9f, 3.9f, 3f, 5f, 3f); horizontalLineTo(9f)
                moveTo(16f, 17f); lineTo(21f, 12f); lineTo(16f, 7f)
                moveTo(21f, 12f); horizontalLineTo(9f)
            }
        }
    }
}
