package com.crimson.touch.feature.management

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object ManagementVectorIcons {

    val ChevronLeft: ImageVector by lazy {
        ImageVector.Builder(
            name = "ChevronLeft",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 18f)
                lineTo(9f, 12f)
                lineTo(15f, 6f)
            }
        }.build()
    }

    val ChevronRight: ImageVector by lazy {
        ImageVector.Builder(
            name = "ChevronRight",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 6f)
                lineTo(15f, 12f)
                lineTo(9f, 18f)
            }
        }.build()
    }

    val Search: ImageVector by lazy {
        ImageVector.Builder(
            name = "Search",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 19f)
                arcTo(8f, 8f, 0f, true, true, 11f, 3f)
                arcTo(8f, 8f, 0f, true, true, 11f, 19f)
                close()
                moveTo(21f, 21f)
                lineTo(16.65f, 16.65f)
            }
        }.build()
    }

    val Plus: ImageVector by lazy {
        ImageVector.Builder(
            name = "Plus",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 5f)
                lineTo(12f, 19f)
                moveTo(5f, 12f)
                lineTo(19f, 12f)
            }
        }.build()
    }

    val Filter: ImageVector by lazy {
        ImageVector.Builder(
            name = "Filter",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6f)
                lineTo(20f, 6f)
                moveTo(7f, 12f)
                lineTo(17f, 12f)
                moveTo(10f, 18f)
                lineTo(14f, 18f)
            }
        }.build()
    }

    val VerifiedCheck: ImageVector by lazy {
        ImageVector.Builder(
            name = "VerifiedCheck",
            defaultWidth = 16.dp,
            defaultHeight = 16.dp,
            viewportWidth = 16f,
            viewportHeight = 16f
        ).apply {
            path(fill = SolidColor(Color(0xFF8E95A5))) {
                moveTo(8f, 0f)
                lineTo(9.8f, 1.4f)
                lineTo(12.1f, 1.1f)
                lineTo(12.8f, 3.3f)
                lineTo(15f, 4.2f)
                lineTo(14.6f, 6.5f)
                lineTo(16f, 8.3f)
                lineTo(14.6f, 10.1f)
                lineTo(15f, 12.4f)
                lineTo(12.8f, 13.3f)
                lineTo(12.1f, 15.5f)
                lineTo(9.8f, 15.2f)
                lineTo(8f, 16.6f)
                lineTo(6.2f, 15.2f)
                lineTo(3.9f, 15.5f)
                lineTo(3.2f, 13.3f)
                lineTo(1f, 12.4f)
                lineTo(1.4f, 10.1f)
                lineTo(0f, 8.3f)
                lineTo(1.4f, 6.5f)
                lineTo(1f, 4.2f)
                lineTo(3.2f, 3.3f)
                lineTo(3.9f, 1.1f)
                lineTo(6.2f, 1.4f)
                close()
            }
            path(
                stroke = SolidColor(Color(0xFF0B0C10)),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.8f, 8.2f)
                lineTo(7f, 10.4f)
                lineTo(11.2f, 5.8f)
            }
        }.build()
    }

    val Globe: ImageVector by lazy {
        ImageVector.Builder(
            name = "Globe",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 22f)
                arcTo(10f, 10f, 0f, true, false, 12f, 2f)
                arcTo(10f, 10f, 0f, true, false, 12f, 22f)
                close()
                moveTo(2f, 12f)
                lineTo(22f, 12f)
                moveTo(12f, 2f)
                arcTo(15.3f, 15.3f, 0f, false, true, 16.5f, 12f)
                arcTo(15.3f, 15.3f, 0f, false, true, 12f, 22f)
                arcTo(15.3f, 15.3f, 0f, false, true, 7.5f, 12f)
                arcTo(15.3f, 15.3f, 0f, false, true, 12f, 2f)
                close()
            }
        }.build()
    }

    val Folder: ImageVector by lazy {
        ImageVector.Builder(
            name = "Folder",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(22f, 19f)
                arcTo(2f, 2f, 0f, false, true, 20f, 21f)
                lineTo(4f, 21f)
                arcTo(2f, 2f, 0f, false, true, 2f, 19f)
                lineTo(2f, 5f)
                arcTo(2f, 2f, 0f, false, true, 4f, 3f)
                lineTo(9f, 3f)
                lineTo(11f, 6f)
                lineTo(20f, 6f)
                arcTo(2f, 2f, 0f, false, true, 22f, 8f)
                close()
            }
        }.build()
    }

    val Key: ImageVector by lazy {
        ImageVector.Builder(
            name = "Key",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 2f)
                lineTo(10.5f, 12.5f)
                moveTo(15.5f, 7.5f)
                lineTo(18.5f, 10.5f)
                moveTo(13f, 10f)
                lineTo(16f, 13f)
                moveTo(8f, 12f)
                arcTo(5f, 5f, 0f, true, true, 3f, 17f)
                arcTo(5f, 5f, 0f, false, true, 8f, 12f)
                close()
            }
        }.build()
    }

    val Eye: ImageVector by lazy {
        ImageVector.Builder(
            name = "Eye",
            defaultWidth = 20.dp,
            defaultHeight = 20.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color(0xFF8E95A5)),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(1f, 12f)
                curveTo(1f, 12f, 5f, 4f, 12f, 4f)
                curveTo(19f, 4f, 23f, 12f, 23f, 12f)
                curveTo(23f, 12f, 19f, 20f, 12f, 20f)
                curveTo(5f, 20f, 1f, 12f, 1f, 12f)
                close()
                moveTo(12f, 15f)
                arcTo(3f, 3f, 0f, true, false, 12f, 9f)
                arcTo(3f, 3f, 0f, false, false, 12f, 15f)
                close()
            }
        }.build()
    }

    val EyeOff: ImageVector by lazy {
        ImageVector.Builder(
            name = "EyeOff",
            defaultWidth = 20.dp,
            defaultHeight = 20.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color(0xFF8E95A5)),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(1f, 1f)
                lineTo(23f, 23f)
                moveTo(9.88f, 9.88f)
                arcTo(3f, 3f, 0f, false, false, 14.12f, 14.12f)
                moveTo(10.73f, 5.08f)
                curveTo(11.15f, 5.03f, 11.57f, 5f, 12f, 5f)
                curveTo(19f, 5f, 23f, 12f, 23f, 12f)
                curveTo(22.18f, 13.45f, 21.07f, 14.82f, 19.73f, 15.95f)
                moveTo(6.61f, 6.61f)
                curveTo(4.62f, 7.96f, 2.91f, 9.78f, 1f, 12f)
                curveTo(1f, 12f, 5f, 19f, 12f, 19f)
                curveTo(13.52f, 19f, 14.98f, 18.64f, 16.31f, 18f)
            }
        }.build()
    }

    val Lightning: ImageVector by lazy {
        ImageVector.Builder(
            name = "Lightning",
            defaultWidth = 18.dp,
            defaultHeight = 18.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13f, 2f)
                lineTo(3f, 14f)
                lineTo(12f, 14f)
                lineTo(11f, 22f)
                lineTo(21f, 10f)
                lineTo(12f, 10f)
                close()
            }
        }.build()
    }

    val BoxOutline: ImageVector by lazy {
        ImageVector.Builder(
            name = "BoxOutline",
            defaultWidth = 48.dp,
            defaultHeight = 48.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color(0xFF6B7280)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 16f)
                lineTo(21f, 8f)
                arcTo(2f, 2f, 0f, false, false, 20f, 6.27f)
                lineTo(13f, 2.27f)
                arcTo(2f, 2f, 0f, false, false, 11f, 2.27f)
                lineTo(4f, 6.27f)
                arcTo(2f, 2f, 0f, false, false, 3f, 8f)
                lineTo(3f, 16f)
                arcTo(2f, 2f, 0f, false, false, 4f, 17.73f)
                lineTo(11f, 21.73f)
                arcTo(2f, 2f, 0f, false, false, 13f, 21.73f)
                lineTo(20f, 17.73f)
                arcTo(2f, 2f, 0f, false, false, 21f, 16f)
                close()
                moveTo(3.27f, 6.96f)
                lineTo(12f, 12.01f)
                lineTo(20.73f, 6.96f)
                moveTo(12f, 22.08f)
                lineTo(12f, 12f)
            }
        }.build()
    }

    val Broadcast: ImageVector by lazy {
        ImageVector.Builder(
            name = "Broadcast",
            defaultWidth = 18.dp,
            defaultHeight = 18.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color(0xFF8E95A5)),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.93f, 4.93f)
                arcTo(10f, 10f, 0f, false, true, 19.07f, 4.93f)
                moveTo(7.76f, 7.76f)
                arcTo(6f, 6f, 0f, false, true, 16.24f, 7.76f)
                moveTo(12f, 12f)
                arcTo(2f, 2f, 0f, true, true, 12f, 12.01f)
                moveTo(12f, 14f)
                lineTo(12f, 21f)
            }
        }.build()
    }

    val Download: ImageVector by lazy {
        ImageVector.Builder(
            name = "Download",
            defaultWidth = 20.dp,
            defaultHeight = 20.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 15f)
                lineTo(21f, 19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                lineTo(5f, 21f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                lineTo(3f, 15f)
                moveTo(7f, 10f)
                lineTo(12f, 15f)
                lineTo(17f, 10f)
                moveTo(12f, 15f)
                lineTo(12f, 3f)
            }
        }.build()
    }

    val MoreVert: ImageVector by lazy {
        ImageVector.Builder(
            name = "MoreVert",
            defaultWidth = 20.dp,
            defaultHeight = 20.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color(0xFF8E95A5))) {
                moveTo(12f, 8f)
                arcTo(2f, 2f, 0f, true, false, 12f, 4f)
                arcTo(2f, 2f, 0f, false, false, 12f, 8f)
                close()
                moveTo(12f, 14f)
                arcTo(2f, 2f, 0f, true, false, 12f, 10f)
                arcTo(2f, 2f, 0f, false, false, 12f, 14f)
                close()
                moveTo(12f, 20f)
                arcTo(2f, 2f, 0f, true, false, 12f, 16f)
                arcTo(2f, 2f, 0f, false, false, 12f, 20f)
                close()
            }
        }.build()
    }

    val MoreHoriz: ImageVector by lazy {
        ImageVector.Builder(
            name = "MoreHoriz",
            defaultWidth = 20.dp,
            defaultHeight = 20.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color(0xFF8E95A5))) {
                moveTo(8f, 12f)
                arcTo(2f, 2f, 0f, true, false, 4f, 12f)
                arcTo(2f, 2f, 0f, false, false, 8f, 12f)
                close()
                moveTo(14f, 12f)
                arcTo(2f, 2f, 0f, true, false, 10f, 12f)
                arcTo(2f, 2f, 0f, false, false, 14f, 12f)
                close()
                moveTo(20f, 12f)
                arcTo(2f, 2f, 0f, true, false, 16f, 12f)
                arcTo(2f, 2f, 0f, false, false, 20f, 12f)
                close()
            }
        }.build()
    }

    val ArrowDown: ImageVector by lazy {
        ImageVector.Builder(
            name = "ArrowDown",
            defaultWidth = 14.dp,
            defaultHeight = 14.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color(0xFF00E676)),
                strokeLineWidth = 2.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 5f)
                lineTo(12f, 19f)
                moveTo(19f, 12f)
                lineTo(12f, 19f)
                lineTo(5f, 12f)
            }
        }.build()
    }

    val Close: ImageVector by lazy {
        ImageVector.Builder(
            name = "Close",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 6f)
                lineTo(6f, 18f)
                moveTo(6f, 6f)
                lineTo(18f, 18f)
            }
        }.build()
    }
}
