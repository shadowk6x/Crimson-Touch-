package com.crimson.touch.ui.setup

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
internal fun SetupCardVectorIcon(type: Int, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.0f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val color = Color(0xFFF1F2F3)

        when (type) {
            0 -> {
                val path = Path().apply {
                    moveTo(w * 0.12f, h * 0.25f)
                    lineTo(w * 0.42f, h * 0.25f)
                    lineTo(w * 0.52f, h * 0.38f)
                    lineTo(w * 0.88f, h * 0.38f)
                    lineTo(w * 0.88f, h * 0.80f)
                    lineTo(w * 0.12f, h * 0.80f)
                    close()
                }
                drawPath(path, color, style = stroke)
            }
            1 -> {
                val arrow = Path().apply {
                    moveTo(w * 0.50f, h * 0.15f)
                    lineTo(w * 0.50f, h * 0.65f)
                    moveTo(w * 0.28f, h * 0.45f)
                    lineTo(w * 0.50f, h * 0.65f)
                    lineTo(w * 0.72f, h * 0.45f)
                }
                drawPath(arrow, color, style = stroke)
                drawLine(color, start = Offset(w * 0.20f, h * 0.82f), end = Offset(w * 0.80f, h * 0.82f), strokeWidth = 2.0f, cap = StrokeCap.Round)
            }
            2 -> {
                drawCircle(color, radius = w * 0.38f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
                drawLine(color, start = Offset(w * 0.12f, h * 0.5f), end = Offset(w * 0.88f, h * 0.5f), strokeWidth = 1.8f, cap = StrokeCap.Round)
                val ellipse = Path().apply {
                    addOval(Rect(w * 0.30f, h * 0.12f, w * 0.70f, h * 0.88f))
                }
                drawPath(ellipse, color, style = stroke)
            }
            3 -> {
                val path = Path()
                val c = Offset(w * 0.5f, h * 0.5f)
                val r = w * 0.38f
                path.moveTo(c.x, c.y - r)
                path.quadraticTo(c.x, c.y, c.x + r, c.y)
                path.quadraticTo(c.x, c.y, c.x, c.y + r)
                path.quadraticTo(c.x, c.y, c.x - r, c.y)
                path.quadraticTo(c.x, c.y, c.x, c.y - r)
                path.close()
                drawPath(path, color, style = Stroke(width = 2.0f, cap = StrokeCap.Round))
            }
            4 -> {
                drawLine(color, start = Offset(w * 0.5f, h * 0.22f), end = Offset(w * 0.5f, h * 0.78f), strokeWidth = 2.2f, cap = StrokeCap.Round)
                drawLine(color, start = Offset(w * 0.22f, h * 0.5f), end = Offset(w * 0.78f, h * 0.5f), strokeWidth = 2.2f, cap = StrokeCap.Round)
            }
            5 -> {
                val phone = Path().apply {
                    addRoundRect(RoundRect(rect = Rect(w * 0.24f, h * 0.12f, w * 0.76f, h * 0.88f), cornerRadius = CornerRadius(3f, 3f)))
                }
                drawPath(phone, color, style = stroke)
                drawLine(color, start = Offset(w * 0.42f, h * 0.78f), end = Offset(w * 0.58f, h * 0.78f), strokeWidth = 2.0f, cap = StrokeCap.Round)
            }
            6 -> {
                drawCircle(color, radius = w * 0.20f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
                for (i in 0..5) {
                    val angle = (i * Math.PI / 3).toFloat()
                    val x1 = w * 0.5f + w * 0.25f * kotlin.math.cos(angle)
                    val y1 = h * 0.5f + h * 0.25f * kotlin.math.sin(angle)
                    val x2 = w * 0.5f + w * 0.40f * kotlin.math.cos(angle)
                    val y2 = h * 0.5f + h * 0.40f * kotlin.math.sin(angle)
                    drawLine(color, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = 2.0f, cap = StrokeCap.Round)
                }
            }
            7 -> {
                val shield = Path().apply {
                    moveTo(w * 0.50f, h * 0.12f)
                    lineTo(w * 0.84f, h * 0.24f)
                    lineTo(w * 0.84f, h * 0.56f)
                    cubicTo(w * 0.84f, h * 0.76f, w * 0.65f, h * 0.88f, w * 0.50f, h * 0.92f)
                    cubicTo(w * 0.35f, h * 0.88f, w * 0.16f, h * 0.76f, w * 0.16f, h * 0.56f)
                    lineTo(w * 0.16f, h * 0.24f)
                    close()
                }
                drawPath(shield, color, style = stroke)
            }
            8 -> {
                drawCircle(color, radius = w * 0.40f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
                drawCircle(color, radius = 1.2f, center = Offset(w * 0.5f, h * 0.32f))
                drawLine(color, start = Offset(w * 0.5f, h * 0.46f), end = Offset(w * 0.5f, h * 0.72f), strokeWidth = 2.0f, cap = StrokeCap.Round)
            }
            9 -> {
                val chevron = Path().apply {
                    moveTo(w * 0.35f, h * 0.25f)
                    lineTo(w * 0.65f, h * 0.50f)
                    lineTo(w * 0.35f, h * 0.75f)
                }
                drawPath(chevron, color, style = stroke)
            }
        }
    }
}
