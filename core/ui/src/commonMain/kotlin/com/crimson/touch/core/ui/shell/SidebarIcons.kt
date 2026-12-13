package com.crimson.touch.core.ui.shell

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Small theme-tinted outline icons for the shared navigation. */
internal enum class SidebarIcon { Home, Anime, Manga, Library, Extensions, Profile }

internal fun SidebarIcon.imageVector(): ImageVector = when (this) {
    SidebarIcon.Home -> homeIcon
    SidebarIcon.Anime -> animeIcon
    SidebarIcon.Manga -> mangaIcon
    SidebarIcon.Library -> libraryIcon
    SidebarIcon.Extensions -> extensionsIcon
    SidebarIcon.Profile -> profileIcon
}

private fun icon(name: String, draw: ImageVector.Builder.() -> Unit): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply(draw).build()

private val homeIcon = icon("Home") {
    path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
        moveTo(3.5f, 10.5f); lineTo(12f, 3.8f); lineTo(20.5f, 10.5f)
        moveTo(5.5f, 9.5f); verticalLineTo(20f); horizontalLineTo(18.5f); verticalLineTo(9.5f)
        moveTo(9.5f, 20f); verticalLineTo(14f); horizontalLineTo(14.5f); verticalLineTo(20f)
    }
}

private val animeIcon = icon("Anime") {
    path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
        moveTo(4f, 5f); horizontalLineTo(20f); verticalLineTo(19f); horizontalLineTo(4f); close()
        moveTo(10f, 9f); lineTo(15.5f, 12f); lineTo(10f, 15f); close()
    }
}

private val mangaIcon = icon("Manga") {
    path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
        moveTo(12f, 6f); curveTo(9f, 4f, 6f, 4.2f, 3.5f, 5.5f); verticalLineTo(19f); curveTo(6.5f, 17.5f, 9.5f, 17.8f, 12f, 20f)
        moveTo(12f, 6f); curveTo(15f, 4f, 18f, 4.2f, 20.5f, 5.5f); verticalLineTo(19f); curveTo(17.5f, 17.5f, 14.5f, 17.8f, 12f, 20f); verticalLineTo(6f)
    }
}

private val libraryIcon = icon("Library") {
    path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
        moveTo(4f, 5f); lineTo(8f, 4f); verticalLineTo(19f); lineTo(4f, 20f); close()
        moveTo(10f, 5f); lineTo(14f, 4f); verticalLineTo(19f); lineTo(10f, 20f); close()
        moveTo(16f, 5f); lineTo(20f, 6f); verticalLineTo(20f); lineTo(16f, 19f); close()
    }
}

private val extensionsIcon = icon("Extensions") {
    path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
        moveTo(5f, 5f); horizontalLineTo(10f); verticalLineTo(7f); curveTo(10f, 9.7f, 14f, 9.7f, 14f, 7f); verticalLineTo(5f); horizontalLineTo(19f); verticalLineTo(10f)
        moveTo(19f, 10f); horizontalLineTo(17f); curveTo(14.3f, 10f, 14.3f, 14f, 17f, 14f); horizontalLineTo(19f); verticalLineTo(19f); horizontalLineTo(14f)
        moveTo(14f, 19f); verticalLineTo(17f); curveTo(14f, 14.3f, 10f, 14.3f, 10f, 17f); verticalLineTo(19f); horizontalLineTo(5f); verticalLineTo(14f)
    }
}

private val profileIcon = icon("Profile") {
    path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
        moveTo(12f, 12f); arcTo(3.5f, 3.5f, 0f, false, true, 12f, 5f); arcTo(3.5f, 3.5f, 0f, false, true, 12f, 12f)
        moveTo(4.5f, 20f); curveTo(5f, 16.5f, 7.8f, 14.5f, 12f, 14.5f); curveTo(16.2f, 14.5f, 19f, 16.5f, 19.5f, 20f); close()
    }
}
