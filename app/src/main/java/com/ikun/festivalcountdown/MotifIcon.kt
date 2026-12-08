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
            "snow" -> { // 雪花：原样照抄空间 decor.tsx PATHS.snow（24×24）
                line(0f, -0.75f, 0f, 0.75f)
                line(-0.65f, -0.375f, 0.65f, 0.375f)
                line(0.65f, -0.375f, -0.65f, 0.375f)
                line(-0.25f, -0.583f, 0f, -0.417f, thin); line(0f, -0.417f, 0.25f, -0.583f, thin)
                line(-0.25f, 0.583f, 0f, 0.417f, thin); line(0f, 0.417f, 0.25f, 0.583f, thin)
                line(-0.583f, -0.208f, -0.3f, -0.175f, thin)
                line(0.583f, 0.208f, 0.3f, 0.175f, thin)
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

/** 每节日专属场景插画：每个节日都有自己一眼能认出来的主角，绝不用通用圆圈糊弄。
 * 冬至是盘中饺子（带褶子、盘子、热气、雪花），中秋是圆月+月饼，端午是龙舟+粽子，
 * 春节是灯笼+鞭炮，清明是垂柳+细雨，七夕是星空+鹊桥，圣诞是圣诞树，等等。 */
@Composable
fun SceneIllustration(motif: String, accent: Color, accent2: Color, bg: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width; val h = size.height
        val sw = Stroke(width = 6f, cap = StrokeCap.Round)
        val swThin = Stroke(width = 4f, cap = StrokeCap.Round)
        // 非 snow 分支复用 MotifIcon 的线条画法，需要同一套中心点 / 半径 / 画笔定义
        // （v1.1.2 漏了这几行，导致几百个 Unresolved reference，编译直接失败）
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.42f
        val color = accent
        val stroke = Stroke(width = minOf(w, h) * 0.09f, cap = StrokeCap.Round)
        val thin = Stroke(width = minOf(w, h) * 0.06f, cap = StrokeCap.Round)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float, s: Stroke = stroke) {
            drawLine(color, Offset(cx + x1 * r, cy + y1 * r), Offset(cx + x2 * r, cy + y2 * r), strokeWidth = s.width, cap = StrokeCap.Round)
        }
        fun circle(x: Float, y: Float, rad: Float, s: Stroke = stroke) {
            drawCircle(color, radius = rad * r, center = Offset(cx + x * r, cy + y * r), style = s)
        }
        fun flake(cx: Float, cy: Float, r: Float, col: Color = accent2) {
            for (i in 0 until 6) {
                val a = Math.PI * i / 3.0
                drawLine(col, Offset(cx, cy), Offset(cx + cos(a).toFloat() * r, cy + sin(a).toFloat() * r),
                    strokeWidth = 4f, cap = StrokeCap.Round)
            }
        }
        fun flower(cx: Float, cy: Float, r: Float, col: Color = accent) {
            for (i in 0 until 5) {
                val a = -Math.PI / 2 + Math.PI * 2 * i / 5.0
                drawCircle(col.copy(alpha = 0.85f), radius = r * 0.45f,
                    center = Offset(cx + cos(a).toFloat() * r * 0.6f, cy + sin(a).toFloat() * r * 0.6f))
            }
            drawCircle(accent2, radius = r * 0.3f, center = Offset(cx, cy))
        }
        fun dumplings(cx: Float, cy: Float, r: Float) {
            // 盘子：椭圆 + 盘沿
            drawOval(color = accent.copy(alpha = 0.22f), topLeft = Offset(cx - r * 2.2f, cy + r * 0.55f),
                size = androidx.compose.ui.geometry.Size(r * 4.4f, r * 0.7f))
            drawArc(color = accent.copy(alpha = 0.5f), startAngle = 0f, sweepAngle = 180f, useCenter = false,
                topLeft = Offset(cx - r * 2.2f, cy + r * 0.35f),
                size = androidx.compose.ui.geometry.Size(r * 4.4f, r * 0.7f), style = swThin)
            // 三个饺子：半圆 + 顶部褶子（短竖线），一眼就是饺子
            for (i in -1..1) {
                val dx = cx + i * r * 1.35f
                drawArc(color = accent, startAngle = 180f, sweepAngle = 180f, useCenter = false,
                    topLeft = Offset(dx - r * 0.62f, cy - r * 0.55f),
                    size = androidx.compose.ui.geometry.Size(r * 1.24f, r * 1.1f), style = sw)
                for (k in -1..1) {
                    val px = dx + k * r * 0.3f
                    drawLine(accent, Offset(px, cy - r * 0.55f), Offset(px, cy - r * 0.28f),
                        strokeWidth = 4f, cap = StrokeCap.Round)
                }
            }
            // 热气：波浪竖线
            for (i in -1..1) {
                val x = cx + i * r * 1.2f
                val path = Path().apply {
                    moveTo(x, cy - r * 1.5f)
                    quadraticBezierTo(x + r * 0.25f, cy - r * 1.1f, x, cy - r * 0.7f)
                }
                drawPath(path, accent2.copy(alpha = 0.7f), style = swThin)
            }
        }
        when (motif) {
            "snow" -> { // 冬至：照抄空间 decor.tsx 的 dongzhi 场景，直接算像素坐标画，绝不用 withTransform
                val sx = w / 340f; val sy = h / 230f
                fun X(x: Float) = x * sx
                fun Y(y: Float) = y * sy
                fun rot(x: Float, y: Float, deg: Float): Offset {
                    val a = Math.toRadians(deg.toDouble())
                    val c = cos(a).toFloat(); val sn = sin(a).toFloat()
                    return Offset(x * c - y * sn, x * sn + y * c)
                }
                // 山丘
                val hill1 = Path().apply {
                    moveTo(X(0f), Y(196f)); quadraticBezierTo(X(70f), Y(138f), X(150f), Y(182f))
                    quadraticBezierTo(X(230f), Y(226f), X(340f), Y(176f))
                    lineTo(X(340f), Y(230f)); lineTo(X(0f), Y(230f)); close()
                }
                drawPath(hill1, Color(0xFFA8C8E0).copy(alpha = 0.4f))
                val hill2 = Path().apply {
                    moveTo(X(0f), Y(214f)); quadraticBezierTo(X(90f), Y(168f), X(190f), Y(202f))
                    quadraticBezierTo(X(290f), Y(236f), X(340f), Y(200f))
                    lineTo(X(340f), Y(230f)); lineTo(X(0f), Y(230f)); close()
                }
                drawPath(hill2, Color(0xFF7FB3D5).copy(alpha = 0.45f))
                // 雪花：3 条直径 + 两端折角
                fun sceneFlake(fx: Float, fy: Float, fs: Float, col: Color, alpha: Float = 0.9f) {
                    for (deg in listOf(0f, 60f, 120f)) {
                        val p1 = rot(0f, -16f, deg); val p2 = rot(0f, 16f, deg)
                        drawLine(col.copy(alpha = alpha),
                            Offset(X(fx) + p1.x * fs * sx, Y(fy) + p1.y * fs * sy),
                            Offset(X(fx) + p2.x * fs * sx, Y(fy) + p2.y * fs * sy),
                            strokeWidth = 3f * sx, cap = StrokeCap.Round)
                        for (e in listOf(-1f, 1f)) {
                            val a1 = rot(-6f, e * 11f, deg); val a2 = rot(0f, e * 6f, deg); val a3 = rot(6f, e * 11f, deg)
                            val chev = Path().apply {
                                moveTo(X(fx) + a1.x * fs * sx, Y(fy) + a1.y * fs * sy)
                                lineTo(X(fx) + a2.x * fs * sx, Y(fy) + a2.y * fs * sy)
                                lineTo(X(fx) + a3.x * fs * sx, Y(fy) + a3.y * fs * sy)
                            }
                            drawPath(chev, col.copy(alpha = alpha), style = Stroke(width = 3f * sx, cap = StrokeCap.Round))
                        }
                    }
                }
                sceneFlake(54f, 52f, 1.05f, Color(0xFF7FB3D5))
                sceneFlake(292f, 46f, 0.9f, Color(0xFF7FB3D5))
                sceneFlake(170f, 34f, 0.7f, Color(0xFFA8C8E0))
                sceneFlake(96f, 116f, 0.62f, Color(0xFF7FB3D5), 0.75f)
                sceneFlake(248f, 112f, 0.62f, Color(0xFFA8C8E0), 0.75f)
                // 盘子：椭圆 cx170 cy192 rx102 ry19
                drawOval(color = Color.White, topLeft = Offset(X(68f), Y(173f)),
                    size = androidx.compose.ui.geometry.Size(X(204f), Y(38f)))
                drawOval(color = Color(0xFFA8C8E0), topLeft = Offset(X(68f), Y(173f)),
                    size = androidx.compose.ui.geometry.Size(X(204f), Y(38f)),
                    style = Stroke(width = 3f * sx))
                // 饺子 DumplingShape：本体半椭圆 + 5 道褶弧
                fun dumpling(dx0: Float, dy0: Float, ds: Float, c2: Color) {
                    val ox = X(dx0); val oy = Y(dy0)
                    val body = Path().apply {
                        moveTo(ox - 34f * ds * sx, oy + 14f * ds * sy)
                        arcTo(androidx.compose.ui.geometry.Rect(ox - 36f * ds * sx, oy - 16f * ds * sy, ox + 36f * ds * sx, oy + 44f * ds * sy), 180f, 180f, false)
                        quadraticBezierTo(ox, oy + 24f * ds * sy, ox - 34f * ds * sx, oy + 14f * ds * sy); close()
                    }
                    drawPath(body, Color.White)
                    drawPath(body, c2, style = Stroke(width = 2.5f * sx))
                    for (dx in listOf(-22f, -11f, 0f, 11f, 22f)) {
                        val y = -12f + kotlin.math.abs(dx) * 0.32f
                        val pleat = Path().apply {
                            moveTo(ox + (dx - 5f) * ds * sx, oy + y * ds * sy)
                            quadraticBezierTo(ox + dx * ds * sx, oy + (y - 8f) * ds * sy, ox + (dx + 5f) * ds * sx, oy + y * ds * sy)
                        }
                        drawPath(pleat, c2, style = Stroke(width = 2.6f * sx, cap = StrokeCap.Round))
                    }
                }
                dumpling(116f, 176f, 1.02f, Color(0xFF7FB3D5))
                dumpling(172f, 164f, 1.18f, Color(0xFF5B93B8))
                dumpling(228f, 176f, 1.02f, Color(0xFF7FB3D5))
                // 热气：三条 S 形曲线
                val steam = Path().apply {
                    moveTo(X(128f), Y(118f)); cubicTo(X(124f), Y(106f), X(132f), Y(102f), X(128f), Y(90f))
                    moveTo(X(172f), Y(110f)); cubicTo(X(168f), Y(98f), X(176f), Y(94f), X(172f), Y(82f))
                    moveTo(X(216f), Y(118f)); cubicTo(X(212f), Y(106f), X(220f), Y(102f), X(216f), Y(90f))
                }
                drawPath(steam, Color(0xFF7FB3D5).copy(alpha = 0.8f), style = Stroke(width = 4f * sx, cap = StrokeCap.Round))
                // 圆点
                for ((dx, dy, da) in listOf(Triple(36f, 150f, 0.55f), Triple(312f, 146f, 0.75f), Triple(140f, 64f, 0.95f), Triple(214f, 58f, 0.55f))) {
                    drawCircle(Color(0xFFA8C8E0).copy(alpha = da), radius = 3f * sx, center = Offset(X(dx), Y(dy)))
                }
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
