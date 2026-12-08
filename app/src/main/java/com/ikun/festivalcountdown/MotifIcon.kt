package com.ikun.festivalcountdown

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * 线条风格的节日图标（对标空间 decor.tsx 的 MotifIcon）。
 * 用 Canvas 画线条，不用 emoji 做主图标。
 * motif 取自 Festivals.kt 的 motifFor(name)。
 */
@Composable
fun MotifIcon(motif: String, color: Color, iconSize: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(iconSize)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.42f
        val stroke = Stroke(width = minOf(w, h) * 0.09f, cap = StrokeCap.Round)
        val thin = Stroke(width = minOf(w, h) * 0.06f, cap = StrokeCap.Round)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float, s: Stroke = stroke) {
            drawLine(color, Offset(cx + x1 * r, cy + y1 * r), Offset(cx + x2 * r, cy + y2 * r), strokeWidth = s.width, cap = StrokeCap.Round)
        }
        fun circle(x: Float, y: Float, rad: Float, s: Stroke = stroke) {
            drawCircle(color, radius = rad * r, center = Offset(cx + x * r, cy + y * r), style = s)
        }
        when (motif) {
            "snow" -> { // 雪花：六瓣
                for (i in 0 until 6) {
                    val a = Math.PI * i / 3.0
                    val dx = cos(a).toFloat(); val dy = sin(a).toFloat()
                    line(dx * 0.25f, dy * 0.25f, dx, dy)
                    line(dx * 0.6f, dy * 0.6f, dx * 0.6f + dy * 0.3f, dy * 0.6f - dx * 0.3f, thin)
                    line(dx * 0.6f, dy * 0.6f, dx * 0.6f - dy * 0.3f, dy * 0.6f + dx * 0.3f, thin)
                }
                circle(0f, 0f, 0.12f, thin)
            }
            "dumpling", "bowl", "tangyuan" -> { // 饺子 / 碗 / 汤圆：半圆 + 波浪边
                val path = Path().apply {
                    moveTo(cx - r, cy + r * 0.3f)
                    arcTo(androidx.compose.ui.geometry.Rect(cx - r, cy - r * 0.7f, cx + r, cy + r * 0.3f), 0f, 180f, false)
                    close()
                }
                drawPath(path, color, style = stroke)
                for (i in -2..2) line(i * 0.35f, -0.55f, i * 0.35f, -0.25f, thin)
                line(-0.7f, 0.55f, 0.7f, 0.55f, thin)
            }
            "lantern" -> {
                drawCircle(color, radius = r * 0.85f, center = Offset(cx, cy), style = stroke)
                line(0f, -1f, 0f, -0.7f, thin); line(0f, 0.7f, 0f, 1f, thin)
                line(-0.45f, -0.6f, 0.45f, -0.6f, thin); line(-0.45f, 0.6f, 0.45f, 0.6f, thin)
                line(-0.85f, 0f, 0.85f, 0f, thin)
            }
            "moon", "mooncake" -> {
                circle(0f, 0f, 0.85f)
                circle(-0.3f, -0.25f, 0.14f, thin); circle(0.3f, 0.2f, 0.1f, thin)
            }
            "tree" -> {
                val path = Path().apply {
                    moveTo(cx, cy - r); lineTo(cx + r * 0.7f, cy + r * 0.2f); lineTo(cx + r * 0.35f, cy + r * 0.2f)
                    lineTo(cx + r * 0.8f, cy + r * 0.9f); lineTo(cx - r * 0.8f, cy + r * 0.9f); lineTo(cx - r * 0.35f, cy + r * 0.2f)
                    lineTo(cx - r * 0.7f, cy + r * 0.2f); close()
                }
                drawPath(path, color, style = stroke)
                line(0f, 0.9f, 0f, 1.15f, thin)
            }
            "firework" -> {
                for (i in 0 until 8) {
                    val a = Math.PI * i / 4.0
                    val dx = cos(a).toFloat(); val dy = sin(a).toFloat()
                    line(dx * 0.3f, dy * 0.3f, dx, dy)
                }
                circle(0f, 0f, 0.12f, thin)
            }
            "star" -> {
                val path = Path()
                for (i in 0 until 10) {
                    val a = -Math.PI / 2 + Math.PI * i / 5.0
                    val rad = if (i % 2 == 0) r else r * 0.45f
                    val x = cx + cos(a).toFloat() * rad; val y = cy + sin(a).toFloat() * rad
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close(); drawPath(path, color, style = stroke)
            }
            "stars" -> {
                circle(-0.45f, -0.3f, 0.3f, thin); circle(0.45f, 0.35f, 0.22f, thin)
                line(0.1f, -0.7f, 0.35f, -0.7f, thin); line(0.22f, -0.82f, 0.22f, -0.58f, thin)
            }
            "rose", "flower", "carnation" -> {
                circle(0f, -0.15f, 0.45f)
                circle(0f, -0.15f, 0.18f, thin)
                line(0f, 0.3f, 0f, 1f, thin); line(0f, 0.6f, -0.5f, 0.35f, thin)
            }
            "sprout", "willow" -> {
                line(0f, 1f, 0f, 0.1f)
                val p1 = Path().apply { moveTo(cx, cy - r * 0.1f); quadraticBezierTo(cx - r * 0.8f, cy - r * 0.7f, cx - r * 0.9f, cy - r * 0.1f); quadraticBezierTo(cx - r * 0.3f, cy + r * 0.2f, cx, cy - r * 0.1f) }
                drawPath(p1, color, style = thin)
                val p2 = Path().apply { moveTo(cx, cy - r * 0.1f); quadraticBezierTo(cx + r * 0.8f, cy - r * 0.7f, cx + r * 0.9f, cy - r * 0.1f); quadraticBezierTo(cx + r * 0.3f, cy + r * 0.2f, cx, cy - r * 0.1f) }
                drawPath(p2, color, style = thin)
            }
            "boat" -> {
                val path = Path().apply {
                    moveTo(cx - r, cy); lineTo(cx + r, cy); lineTo(cx + r * 0.6f, cy + r * 0.6f); lineTo(cx - r * 0.6f, cy + r * 0.6f); close()
                }
                drawPath(path, color, style = stroke)
                line(0f, 0f, 0f, -1f); line(0f, -1f, 0.7f, -0.4f); line(0f, -1f, 0f, -0.4f)
            }
            "zongzi" -> {
                val path = Path().apply {
                    moveTo(cx, cy - r); lineTo(cx + r * 0.8f, cy + r * 0.7f); lineTo(cx - r * 0.8f, cy + r * 0.7f); close()
                }
                drawPath(path, color, style = stroke)
                line(0f, -1f, 0f, 0.7f, thin); line(-0.4f, 0.7f, 0.4f, 0.7f, thin)
            }
            "dragon" -> {
                val path = Path().apply {
                    moveTo(cx - r, cy + r * 0.5f)
                    quadraticBezierTo(cx - r * 0.5f, cy - r, cx + r * 0.2f, cy - r * 0.2f)
                    quadraticBezierTo(cx + r * 0.8f, cy + r * 0.4f, cx + r, cy - r * 0.3f)
                }
                drawPath(path, color, style = stroke)
                circle(0.55f, -0.55f, 0.14f, thin)
            }
            "fu" -> { // 福字方框
                drawCircle(color, radius = r, center = Offset(cx, cy), style = stroke)
                line(-0.45f, -0.7f, 0.45f, -0.7f); line(0f, -0.7f, 0f, -0.2f, thin)
                line(-0.45f, -0.2f, 0.45f, -0.2f, thin); line(-0.3f, 0.2f, 0.3f, 0.2f, thin)
                line(0f, 0.2f, 0f, 0.8f, thin)
            }
            "flag" -> {
                line(-0.6f, -1f, -0.6f, 1f)
                val path = Path().apply { moveTo(cx - r * 0.6f, cy - r); lineTo(cx + r * 0.8f, cy - r * 0.6f); lineTo(cx - r * 0.6f, cy - r * 0.2f); close() }
                drawPath(path, color, style = stroke)
            }
            "gear" -> {
                circle(0f, 0f, 0.55f); circle(0f, 0f, 0.2f, thin)
                for (i in 0 until 8) {
                    val a = Math.PI * i / 4.0
                    val dx = cos(a).toFloat(); val dy = sin(a).toFloat()
                    line(dx * 0.55f, dy * 0.55f, dx * 0.9f, dy * 0.9f)
                }
            }
            "torch" -> {
                circle(0f, -0.5f, 0.35f)
                line(-0.35f, -0.1f, 0.35f, -0.1f, thin); line(-0.2f, 0.1f, 0.2f, 0.1f, thin)
                line(0f, 0.1f, 0f, 1f)
            }
            "pinwheel" -> {
                for (i in 0 until 4) {
                    val a = Math.PI * i / 2.0 + Math.PI / 4
                    val dx = cos(a).toFloat(); val dy = sin(a).toFloat()
                    line(0f, 0f, dx * 0.8f, dy * 0.8f)
                }
                circle(0f, 0f, 0.15f, thin); line(0f, 0f, 0.6f, 1f, thin)
            }
            "shield" -> {
                val path = Path().apply {
                    moveTo(cx, cy - r); lineTo(cx + r * 0.8f, cy - r * 0.6f); lineTo(cx + r * 0.8f, cy + r * 0.2f)
                    quadraticBezierTo(cx + r * 0.8f, cy + r * 0.8f, cx, cy + r); quadraticBezierTo(cx - r * 0.8f, cy + r * 0.8f, cx - r * 0.8f, cy + r * 0.2f)
                    lineTo(cx - r * 0.8f, cy - r * 0.6f); close()
                }
                drawPath(path, color, style = stroke)
                line(0f, -0.4f, 0f, 0.4f, thin)
            }
            "book" -> {
                line(-0.8f, -0.7f, 0f, -0.4f); line(0.8f, -0.7f, 0f, -0.4f)
                line(-0.8f, -0.7f, -0.8f, 0.8f); line(0.8f, -0.7f, 0.8f, 0.8f)
                line(-0.8f, 0.8f, 0f, 1f); line(0.8f, 0.8f, 0f, 1f); line(0f, -0.4f, 0f, 1f, thin)
            }
            "pumpkin" -> {
                circle(0f, 0.1f, 0.8f)
                line(0f, -0.7f, 0f, -1f, thin); line(-0.5f, -0.5f, -0.5f, 0.7f, thin); line(0.5f, -0.5f, 0.5f, 0.7f, thin)
            }
            "apple" -> {
                circle(-0.25f, 0.15f, 0.5f, thin); circle(0.25f, 0.15f, 0.5f, thin)
                line(0f, -0.3f, 0.3f, -0.9f, thin)
            }
            "clock" -> {
                circle(0f, 0f, 0.9f)
                line(0f, 0f, 0f, -0.55f); line(0f, 0f, 0.45f, 0.15f)
            }
            "tie" -> {
                val path = Path().apply {
                    moveTo(cx - r * 0.3f, cy - r); lineTo(cx + r * 0.3f, cy - r); lineTo(cx + r * 0.5f, cy - r * 0.4f)
                    lineTo(cx, cy + r); lineTo(cx - r * 0.5f, cy - r * 0.4f); close()
                }
                drawPath(path, color, style = stroke)
            }
            "heart" -> {
                val path = Path().apply {
                    moveTo(cx, cy + r * 0.8f)
                    cubicTo(cx - r * 1.1f, cy - r * 0.1f, cx - r * 0.6f, cy - r, cx, cy - r * 0.3f)
                    cubicTo(cx + r * 0.6f, cy - r, cx + r * 1.1f, cy - r * 0.1f, cx, cy + r * 0.8f)
                }
                drawPath(path, color, style = stroke)
            }
            "gift" -> {
                line(-0.9f, -0.2f, 0.9f, -0.2f); line(-0.9f, 0.2f, 0.9f, 0.2f, thin)
                line(-0.75f, -0.2f, -0.75f, 0.9f, thin); line(0.75f, -0.2f, 0.75f, 0.9f, thin)
                line(0f, -0.2f, 0f, 0.9f, thin)
                circle(-0.3f, -0.55f, 0.25f, thin); circle(0.3f, -0.55f, 0.25f, thin)
            }
            "jester" -> {
                circle(0f, 0.3f, 0.55f)
                line(-0.3f, -0.2f, -0.7f, -0.9f, thin); line(0.3f, -0.2f, 0.7f, -0.9f, thin)
                circle(-0.7f, -0.9f, 0.14f, thin); circle(0.7f, -0.9f, 0.14f, thin)
            }
            "riverlantern" -> {
                val path = Path().apply {
                    moveTo(cx - r * 0.8f, cy + r * 0.3f); lineTo(cx + r * 0.8f, cy + r * 0.3f)
                    lineTo(cx + r * 0.5f, cy + r * 0.8f); lineTo(cx - r * 0.5f, cy + r * 0.8f); close()
                }
                drawPath(path, color, style = stroke)
                line(0f, 0.3f, 0f, -0.6f, thin); circle(0f, -0.75f, 0.2f, thin)
            }
            "chrysanthemum" -> {
                for (i in 0 until 8) {
                    val a = Math.PI * i / 4.0
                    val dx = cos(a).toFloat(); val dy = sin(a).toFloat()
                    line(dx * 0.25f, dy * 0.25f, dx * 0.9f, dy * 0.9f, thin)
                }
                circle(0f, 0f, 0.22f)
            }
            else -> { // calendar（自定义倒计时默认）
                line(-0.8f, -0.4f, 0.8f, -0.4f); line(-0.8f, -0.4f, -0.8f, 0.9f, thin)
                line(0.8f, -0.4f, 0.8f, 0.9f, thin); line(-0.8f, 0.9f, 0.8f, 0.9f, thin)
                line(-0.4f, -0.9f, -0.4f, -0.4f, thin); line(0.4f, -0.9f, 0.4f, -0.4f, thin)
                line(-0.4f, 0.2f, 0.4f, 0.2f, thin)
            }
        }
    }
}

/** 每节日专属场景插画（简化版）：主题色渐变底 + 线条场景。 */
@Composable
fun SceneIllustration(motif: String, accent: Color, accent2: Color, bg: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width; val h = size.height
        // 淡淡的装饰圆点 / 雪花
        for (i in 0 until 8) {
            val x = w * (0.08f + 0.12f * i)
            val y = h * (0.2f + 0.15f * ((i * 7) % 5))
            drawCircle(accent2.copy(alpha = 0.35f), radius = 4f, center = Offset(x, y))
        }
        when (motif) {
            "snow" -> { // 盘中饺子 + 雪花 + 热气（对标空间的冬至场景插画）
                fun flake(cx: Float, cy: Float, r: Float) {
                    for (i in 0 until 6) {
                        val a = Math.PI * i / 3.0
                        drawLine(accent2, Offset(cx, cy),
                            Offset(cx + cos(a).toFloat() * r, cy + sin(a).toFloat() * r),
                            strokeWidth = 4f, cap = StrokeCap.Round)
                    }
                }
                flake(w * 0.14f, h * 0.22f, h * 0.13f)
                flake(w * 0.88f, h * 0.18f, h * 0.10f)
                flake(w * 0.68f, h * 0.12f, h * 0.07f)
                // 热气：三条竖线
                for (i in 0..2) {
                    val x = w * (0.38f + 0.14f * i)
                    drawLine(accent2.copy(alpha = 0.6f), Offset(x, h * 0.28f), Offset(x, h * 0.44f),
                        strokeWidth = 5f, cap = StrokeCap.Round)
                }
                // 盘子
                drawOval(color = accent.copy(alpha = 0.25f),
                    topLeft = Offset(w * 0.18f, h * 0.68f),
                    size = androidx.compose.ui.geometry.Size(w * 0.64f, h * 0.20f))
                // 三个饺子（半圆）
                for (i in 0..2) {
                    val dx = w * (0.30f + 0.17f * i)
                    drawArc(color = accent, startAngle = 180f, sweepAngle = 180f, useCenter = false,
                        topLeft = Offset(dx, h * 0.46f),
                        size = androidx.compose.ui.geometry.Size(w * 0.15f, h * 0.30f),
                        style = Stroke(width = 6f, cap = StrokeCap.Round))
                }
            }
            "moon", "mooncake" -> {
                drawCircle(accent2.copy(alpha = 0.8f), radius = h * 0.32f, center = Offset(w * 0.78f, h * 0.42f))
                drawCircle(bg, radius = h * 0.26f, center = Offset(w * 0.72f, h * 0.38f))
            }
            "tree" -> {
                drawCircle(accent.copy(alpha = 0.85f), radius = h * 0.3f, center = Offset(w * 0.76f, h * 0.4f), style = Stroke(width = 7f))
                drawLine(accent, Offset(w * 0.76f, h * 0.68f), Offset(w * 0.76f, h * 0.92f), strokeWidth = 7f, cap = StrokeCap.Round)
            }
            "lantern" -> {
                drawCircle(accent.copy(alpha = 0.85f), radius = h * 0.26f, center = Offset(w * 0.76f, h * 0.42f), style = Stroke(width = 7f))
                drawLine(accent, Offset(w * 0.76f, h * 0.12f), Offset(w * 0.76f, h * 0.18f), strokeWidth = 6f, cap = StrokeCap.Round)
                drawLine(accent, Offset(w * 0.76f, h * 0.68f), Offset(w * 0.76f, h * 0.92f), strokeWidth = 6f, cap = StrokeCap.Round)
            }
            "firework" -> {
                val cx = w * 0.76f; val cy = h * 0.42f
                for (i in 0 until 8) {
                    val a = Math.PI * i / 4.0
                    drawLine(accent2, Offset(cx, cy), Offset((cx + cos(a).toFloat() * h * 0.36f), (cy + sin(a).toFloat() * h * 0.36f)), strokeWidth = 5f, cap = StrokeCap.Round)
                }
            }
            else -> {
                // 通用：右下角一个大号半透明主题圆 + 弧线
                drawCircle(accent2.copy(alpha = 0.45f), radius = h * 0.34f, center = Offset(w * 0.8f, h * 0.45f))
                drawArc(color = accent.copy(alpha = 0.7f), startAngle = 0f, sweepAngle = 180f, useCenter = false,
                    topLeft = Offset(w * 0.55f, h * 0.3f), size = androidx.compose.ui.geometry.Size(h * 0.5f, h * 0.5f),
                    style = Stroke(width = 6f, cap = StrokeCap.Round))
            }
        }
    }
}
