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
import androidx.compose.ui.graphics.drawscope.withTransform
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
            "snow" -> { // 冬至：原样照抄空间 decor.tsx 的 dongzhi 场景（340×230 虚拟画布）
                val sc = w / 340f
                fun rot(x: Float, y: Float, deg: Float): Offset {
                    val a = Math.toRadians(deg.toDouble())
                    val c = cos(a).toFloat(); val sn = sin(a).toFloat()
                    return Offset(x * c - y * sn, x * sn + y * c)
                }
                withTransform({ scale(sc, sc) }) {
                    // 山丘
                    val hill1 = Path().apply {
                        moveTo(0f, 196f); quadraticBezierTo(70f, 138f, 150f, 182f)
                        quadraticBezierTo(230f, 226f, 340f, 176f)
                        lineTo(340f, 230f); lineTo(0f, 230f); close()
                    }
                    drawPath(hill1, Color(0xFFA8C8E0).copy(alpha = 0.4f))
                    val hill2 = Path().apply {
                        moveTo(0f, 214f); quadraticBezierTo(90f, 168f, 190f, 202f)
                        quadraticBezierTo(290f, 236f, 340f, 200f)
                        lineTo(340f, 230f); lineTo(0f, 230f); close()
                    }
                    drawPath(hill2, Color(0xFF7FB3D5).copy(alpha = 0.45f))
                    // 雪花：3 条直径 + 两端折角，线宽 3
                    fun sceneFlake(fx: Float, fy: Float, fs: Float, col: Color, alpha: Float = 0.9f) {
                        for (deg in listOf(0f, 60f, 120f)) {
                            val p1 = rot(0f, -16f, deg); val p2 = rot(0f, 16f, deg)
                            drawLine(col.copy(alpha = alpha),
                                Offset(fx + p1.x * fs, fy + p1.y * fs), Offset(fx + p2.x * fs, fy + p2.y * fs),
                                strokeWidth = 3f, cap = StrokeCap.Round)
                            for (e in listOf(-1f, 1f)) {
                                val a1 = rot(-6f, e * 11f, deg); val a2 = rot(0f, e * 6f, deg); val a3 = rot(6f, e * 11f, deg)
                                val chev = Path().apply {
                                    moveTo(fx + a1.x * fs, fy + a1.y * fs)
                                    lineTo(fx + a2.x * fs, fy + a2.y * fs)
                                    lineTo(fx + a3.x * fs, fy + a3.y * fs)
                                }
                                drawPath(chev, col.copy(alpha = alpha), style = Stroke(width = 3f, cap = StrokeCap.Round))
                            }
                        }
                    }
                    sceneFlake(54f, 52f, 1.05f, Color(0xFF7FB3D5))
                    sceneFlake(292f, 46f, 0.9f, Color(0xFF7FB3D5))
                    sceneFlake(170f, 34f, 0.7f, Color(0xFFA8C8E0))
                    sceneFlake(96f, 116f, 0.62f, Color(0xFF7FB3D5), 0.75f)
                    sceneFlake(248f, 112f, 0.62f, Color(0xFFA8C8E0), 0.75f)
                    // 盘子：椭圆 cx170 cy192 rx102 ry19，白底 + #a8c8e0 描边
                    drawOval(color = Color.White, topLeft = Offset(68f, 173f),
                        size = androidx.compose.ui.geometry.Size(204f, 38f))
                    drawOval(color = Color(0xFFA8C8E0), topLeft = Offset(68f, 173f),
                        size = androidx.compose.ui.geometry.Size(204f, 38f),
                        style = Stroke(width = 3f))
                    // 饺子 DumplingShape：本体半椭圆 + 5 道褶弧
                    fun dumpling(dx0: Float, dy0: Float, ds: Float, c2: Color) {
                        withTransform({ translate(dx0, dy0); scale(ds, ds) }) {
                            val body = Path().apply {
                                moveTo(-34f, 14f)
                                arcTo(androidx.compose.ui.geometry.Rect(-36f, -16f, 36f, 44f), 180f, 180f, false)
                                quadraticBezierTo(0f, 24f, -34f, 14f); close()
                            }
                            drawPath(body, Color.White)
                            drawPath(body, c2, style = Stroke(width = 2.5f))
                            for (dx in listOf(-22f, -11f, 0f, 11f, 22f)) {
                                val y = -12f + kotlin.math.abs(dx) * 0.32f
                                val pleat = Path().apply {
                                    moveTo(dx - 5f, y); quadraticBezierTo(dx, y - 8f, dx + 5f, y)
                                }
                                drawPath(pleat, c2, style = Stroke(width = 2.6f, cap = StrokeCap.Round))
                            }
                        }
                    }
                    dumpling(116f, 176f, 1.02f, Color(0xFF7FB3D5))
                    dumpling(172f, 164f, 1.18f, Color(0xFF5B93B8))
                    dumpling(228f, 176f, 1.02f, Color(0xFF7FB3D5))
                    // 热气：三条 S 形曲线
                    val steam = Path().apply {
                        moveTo(128f, 118f); cubicTo(124f, 106f, 132f, 102f, 128f, 90f)
                        moveTo(172f, 110f); cubicTo(168f, 98f, 176f, 94f, 172f, 82f)
                        moveTo(216f, 118f); cubicTo(212f, 106f, 220f, 102f, 216f, 90f)
                    }
                    drawPath(steam, Color(0xFF7FB3D5).copy(alpha = 0.8f), style = Stroke(width = 4f, cap = StrokeCap.Round))
                    // 圆点
                    for ((dx, dy, da) in listOf(Triple(36f, 150f, 0.55f), Triple(312f, 146f, 0.75f), Triple(140f, 64f, 0.95f), Triple(214f, 58f, 0.55f))) {
                        drawCircle(Color(0xFFA8C8E0).copy(alpha = da), radius = 3f, center = Offset(dx, dy))
                    }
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

/** 每节日专属场景插画：每个节日都有自己一眼能认出来的主角，绝不用通用圆圈糊弄。
 * 冬至是盘中饺子（带褶子、盘子、热气、雪花），中秋是圆月+月饼，端午是龙舟+粽子，
 * 春节是灯笼+鞭炮，清明是垂柳+细雨，七夕是星空+鹊桥，圣诞是圣诞树，等等。 */
@Composable
fun SceneIllustration(motif: String, accent: Color, accent2: Color, bg: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width; val h = size.height
        val sw = Stroke(width = 6f, cap = StrokeCap.Round)
        val swThin = Stroke(width = 4f, cap = StrokeCap.Round)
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
            "snow" -> { // 冬至：盘中饺子 + 雪花
                flake(w * 0.12f, h * 0.22f, h * 0.16f)
                flake(w * 0.88f, h * 0.18f, h * 0.12f)
                flake(w * 0.70f, h * 0.14f, h * 0.09f)
                dumplings(w * 0.5f, h * 0.52f, h * 0.20f)
            }
            "dumpling", "bowl", "tangyuan" -> { // 除夕/腊八/汤圆：饺子或一碗汤圆
                flake(w * 0.12f, h * 0.25f, h * 0.12f)
                dumplings(w * 0.5f, h * 0.52f, h * 0.20f)
                if (motif == "bowl") {
                    drawArc(color = accent2, startAngle = 0f, sweepAngle = 180f, useCenter = false,
                        topLeft = Offset(w * 0.78f, h * 0.30f),
                        size = androidx.compose.ui.geometry.Size(h * 0.36f, h * 0.36f), style = swThin)
                }
            }
            "moon", "mooncake" -> { // 中秋：大圆月 + 月饼 + 桂花
                drawCircle(accent2.copy(alpha = 0.9f), radius = h * 0.34f, center = Offset(w * 0.74f, h * 0.42f))
                drawCircle(bg, radius = h * 0.27f, center = Offset(w * 0.68f, h * 0.38f))
                drawCircle(accent.copy(alpha = 0.9f), radius = h * 0.20f, center = Offset(w * 0.30f, h * 0.62f), style = sw)
                drawCircle(accent.copy(alpha = 0.6f), radius = h * 0.08f, center = Offset(w * 0.30f, h * 0.62f))
                flower(w * 0.14f, h * 0.28f, h * 0.10f, accent2)
                flower(w * 0.20f, h * 0.78f, h * 0.08f, accent2)
            }
            "fu" -> { // 春节：灯笼 + 鞭炮串
                for (lx in listOf(w * 0.28f, w * 0.62f)) {
                    drawLine(accent2, Offset(lx, h * 0.05f), Offset(lx, h * 0.18f), strokeWidth = 4f, cap = StrokeCap.Round)
                    drawCircle(accent.copy(alpha = 0.9f), radius = h * 0.22f, center = Offset(lx, h * 0.42f), style = sw)
                    drawLine(accent, Offset(lx - h * 0.13f, h * 0.42f), Offset(lx + h * 0.13f, h * 0.42f), strokeWidth = 4f, cap = StrokeCap.Round)
                    drawLine(accent, Offset(lx, h * 0.64f), Offset(lx, h * 0.80f), strokeWidth = 4f, cap = StrokeCap.Round)
                }
                for (i in 0 until 5) { // 鞭炮串
                    drawCircle(accent2, radius = h * 0.05f, center = Offset(w * 0.88f, h * (0.18f + 0.14f * i)))
                }
                drawLine(accent2, Offset(w * 0.88f, h * 0.10f), Offset(w * 0.88f, h * 0.85f), strokeWidth = 3f, cap = StrokeCap.Round)
            }
            "lantern" -> { // 元宵：大花灯 + 汤圆
                drawCircle(accent.copy(alpha = 0.9f), radius = h * 0.30f, center = Offset(w * 0.50f, h * 0.45f), style = sw)
                drawLine(accent, Offset(w * 0.50f, h * 0.15f), Offset(w * 0.50f, h * 0.08f), strokeWidth = 5f, cap = StrokeCap.Round)
                drawLine(accent, Offset(w * 0.50f, h * 0.75f), Offset(w * 0.50f, h * 0.92f), strokeWidth = 5f, cap = StrokeCap.Round)
                drawLine(accent2, Offset(w * 0.32f, h * 0.45f), Offset(w * 0.68f, h * 0.45f), strokeWidth = 4f, cap = StrokeCap.Round)
                drawCircle(accent2.copy(alpha = 0.8f), radius = h * 0.09f, center = Offset(w * 0.84f, h * 0.72f))
                drawCircle(accent2.copy(alpha = 0.8f), radius = h * 0.07f, center = Offset(w * 0.16f, h * 0.78f))
            }
            "dragon" -> { // 龙抬头：龙身 S 形 + 龙头 + 祥云
                val path = Path().apply {
                    moveTo(w * 0.10f, h * 0.70f)
                    cubicTo(w * 0.30f, h * 0.15f, w * 0.55f, h * 0.85f, w * 0.78f, h * 0.35f)
                }
                drawPath(path, accent, style = sw)
                drawCircle(accent, radius = h * 0.14f, center = Offset(w * 0.80f, h * 0.32f), style = sw)
                drawCircle(accent2, radius = h * 0.04f, center = Offset(w * 0.83f, h * 0.28f))
                drawArc(color = accent2.copy(alpha = 0.7f), startAngle = 180f, sweepAngle = 180f, useCenter = false,
                    topLeft = Offset(w * 0.12f, h * 0.62f), size = androidx.compose.ui.geometry.Size(h * 0.30f, h * 0.22f), style = swThin)
                drawArc(color = accent2.copy(alpha = 0.7f), startAngle = 180f, sweepAngle = 180f, useCenter = false,
                    topLeft = Offset(w * 0.60f, h * 0.68f), size = androidx.compose.ui.geometry.Size(h * 0.30f, h * 0.22f), style = swThin)
            }
            "willow" -> { // 清明：垂柳 + 细雨
                for (i in 0 until 4) {
                    val x0 = w * (0.20f + 0.18f * i)
                    val path = Path().apply {
                        moveTo(x0, h * 0.05f)
                        quadraticBezierTo(x0 + w * 0.06f, h * 0.45f, x0 - w * 0.02f, h * 0.85f)
                    }
                    drawPath(path, accent, style = swThin)
                }
                for (i in 0 until 6) {
                    val x = w * (0.10f + 0.15f * i); val y = h * (0.55f + 0.12f * ((i * 3) % 3))
                    drawLine(accent2.copy(alpha = 0.7f), Offset(x, y), Offset(x - w * 0.01f, y + h * 0.10f), strokeWidth = 3f, cap = StrokeCap.Round)
                }
            }
            "boat" -> { // 端午：龙舟 + 粽子 + 水波
                val hull = Path().apply {
                    moveTo(w * 0.12f, h * 0.55f); lineTo(w * 0.88f, h * 0.55f)
                    lineTo(w * 0.78f, h * 0.78f); lineTo(w * 0.22f, h * 0.78f); close()
                }
                drawPath(hull, accent, style = sw)
                drawLine(accent, Offset(w * 0.50f, h * 0.55f), Offset(w * 0.50f, h * 0.18f), strokeWidth = 5f, cap = StrokeCap.Round)
                val sail = Path().apply {
                    moveTo(w * 0.50f, h * 0.20f); lineTo(w * 0.72f, h * 0.50f); lineTo(w * 0.50f, h * 0.50f); close()
                }
                drawPath(sail, accent2.copy(alpha = 0.85f), style = swThin)
                val zong = Path().apply {
                    moveTo(w * 0.82f, h * 0.30f); lineTo(w * 0.94f, h * 0.52f); lineTo(w * 0.70f, h * 0.52f); close()
                }
                drawPath(zong, accent, style = swThin)
                drawLine(accent2, Offset(w * 0.12f, h * 0.88f), Offset(w * 0.88f, h * 0.88f), strokeWidth = 4f, cap = StrokeCap.Round)
            }
            "stars" -> { // 七夕：星空 + 鹊桥
                for (i in 0 until 10) {
                    val x = w * (0.06f + 0.09f * i); val y = h * (0.12f + 0.14f * ((i * 7) % 5))
                    drawCircle(accent2, radius = if (i % 3 == 0) 5f else 3f, center = Offset(x, y))
                }
                val bridge = Path().apply {
                    moveTo(w * 0.10f, h * 0.85f)
                    quadraticBezierTo(w * 0.50f, h * 0.30f, w * 0.90f, h * 0.85f)
                }
                drawPath(bridge, accent, style = sw)
                flake(w * 0.50f, h * 0.30f, h * 0.10f, accent)
            }
            "riverlantern" -> { // 中元：河灯 + 莲花
                drawLine(accent2, Offset(w * 0.10f, h * 0.80f), Offset(w * 0.90f, h * 0.80f), strokeWidth = 4f, cap = StrokeCap.Round)
                val bowl = Path().apply {
                    moveTo(w * 0.35f, h * 0.55f); lineTo(w * 0.65f, h * 0.55f)
                    lineTo(w * 0.58f, h * 0.75f); lineTo(w * 0.42f, h * 0.75f); close()
                }
                drawPath(bowl, accent, style = sw)
                drawLine(accent2, Offset(w * 0.50f, h * 0.55f), Offset(w * 0.50f, h * 0.35f), strokeWidth = 4f, cap = StrokeCap.Round)
                drawCircle(accent2, radius = h * 0.07f, center = Offset(w * 0.50f, h * 0.28f))
                flower(w * 0.82f, h * 0.45f, h * 0.12f, accent2)
            }
            "chrysanthemum" -> { // 重阳：菊花 + 登高山
                flower(w * 0.50f, h * 0.42f, h * 0.30f)
                val hill = Path().apply {
                    moveTo(w * 0.05f, h * 0.90f); lineTo(w * 0.35f, h * 0.60f); lineTo(w * 0.65f, h * 0.90f); close()
                }
                drawPath(hill, accent2.copy(alpha = 0.6f), style = swThin)
            }
            "tree" -> { // 圣诞：圣诞树 + 礼物 + 星星
                val treePath = Path().apply {
                    moveTo(w * 0.50f, h * 0.08f); lineTo(w * 0.68f, h * 0.42f); lineTo(w * 0.58f, h * 0.42f)
                    lineTo(w * 0.76f, h * 0.78f); lineTo(w * 0.24f, h * 0.78f); lineTo(w * 0.42f, h * 0.42f)
                    lineTo(w * 0.32f, h * 0.42f); close()
                }
                drawPath(treePath, accent, style = sw)
                drawLine(accent, Offset(w * 0.50f, h * 0.78f), Offset(w * 0.50f, h * 0.92f), strokeWidth = 6f, cap = StrokeCap.Round)
                drawCircle(accent2, radius = h * 0.06f, center = Offset(w * 0.44f, h * 0.35f))
                drawCircle(accent2, radius = h * 0.06f, center = Offset(w * 0.58f, h * 0.60f))
                drawCircle(accent2, radius = h * 0.06f, center = Offset(w * 0.40f, h * 0.62f))
                flake(w * 0.50f, h * 0.05f, h * 0.06f, accent2)
                drawCircle(accent2.copy(alpha = 0.8f), radius = h * 0.07f, center = Offset(w * 0.84f, h * 0.80f))
            }
            "firework" -> { // 元旦/跨年：三簇烟花
                for ((fx, fy, fr) in listOf(Triple(0.28f, 0.38f, 0.30f), Triple(0.62f, 0.30f, 0.24f), Triple(0.82f, 0.55f, 0.18f))) {
                    val cx = w * fx; val cy = h * fy; val r = h * fr
                    for (i in 0 until 8) {
                        val a = Math.PI * i / 4.0
                        drawLine(if (i % 2 == 0) accent else accent2, Offset(cx, cy),
                            Offset(cx + cos(a).toFloat() * r, cy + sin(a).toFloat() * r), strokeWidth = 5f, cap = StrokeCap.Round)
                    }
                }
            }
            "flag" -> { // 国庆/建党：红旗 + 金星
                drawLine(accent, Offset(w * 0.30f, h * 0.08f), Offset(w * 0.30f, h * 0.92f), strokeWidth = 6f, cap = StrokeCap.Round)
                val flagPath = Path().apply {
                    moveTo(w * 0.30f, h * 0.10f); lineTo(w * 0.78f, h * 0.22f); lineTo(w * 0.30f, h * 0.38f); close()
                }
                drawPath(flagPath, accent, style = sw)
                flake(w * 0.44f, h * 0.22f, h * 0.05f, accent2)
            }
            "gear" -> { // 劳动节：齿轮 + 麦穗
                drawCircle(accent, radius = h * 0.28f, center = Offset(w * 0.38f, h * 0.45f), style = sw)
                drawCircle(accent, radius = h * 0.10f, center = Offset(w * 0.38f, h * 0.45f), style = swThin)
                for (i in 0 until 8) {
                    val a = Math.PI * i / 4.0
                    drawLine(accent, Offset(w * 0.38f + cos(a).toFloat() * h * 0.28f, h * 0.45f + sin(a).toFloat() * h * 0.28f),
                        Offset(w * 0.38f + cos(a).toFloat() * h * 0.40f, h * 0.45f + sin(a).toFloat() * h * 0.40f), strokeWidth = 6f, cap = StrokeCap.Round)
                }
                drawLine(accent2, Offset(w * 0.72f, h * 0.85f), Offset(w * 0.72f, h * 0.30f), strokeWidth = 4f, cap = StrokeCap.Round)
                for (i in 0 until 3) {
                    drawCircle(accent2, radius = h * 0.06f, center = Offset(w * (0.66f + 0.06f * (i % 2)), h * (0.35f + 0.15f * i)))
                }
            }
            "rose", "flower", "carnation" -> { // 情人/妇女/母亲：花束
                flower(w * 0.32f, h * 0.40f, h * 0.24f)
                flower(w * 0.62f, h * 0.50f, h * 0.20f, accent2)
                drawLine(accent, Offset(w * 0.32f, h * 0.62f), Offset(w * 0.45f, h * 0.90f), strokeWidth = 5f, cap = StrokeCap.Round)
                drawLine(accent, Offset(w * 0.62f, h * 0.68f), Offset(w * 0.45f, h * 0.90f), strokeWidth = 5f, cap = StrokeCap.Round)
                if (motif == "rose") {
                    val heart = Path().apply {
                        moveTo(w * 0.82f, h * 0.30f)
                        cubicTo(w * 0.72f, h * 0.18f, w * 0.86f, h * 0.12f, w * 0.82f, h * 0.22f)
                        cubicTo(w * 0.86f, h * 0.12f, w * 0.94f, h * 0.18f, w * 0.82f, h * 0.30f)
                    }
                    drawPath(heart, accent2, style = swThin)
                }
            }
            "sprout" -> { // 植树：树苗 + 阳光
                drawLine(accent, Offset(w * 0.50f, h * 0.90f), Offset(w * 0.50f, h * 0.45f), strokeWidth = 6f, cap = StrokeCap.Round)
                val leafL = Path().apply {
                    moveTo(w * 0.50f, h * 0.55f)
                    quadraticBezierTo(w * 0.30f, h * 0.35f, w * 0.28f, h * 0.28f)
                    quadraticBezierTo(w * 0.48f, h * 0.32f, w * 0.50f, h * 0.55f)
                }
                drawPath(leafL, accent, style = swThin)
                val leafR = Path().apply {
                    moveTo(w * 0.50f, h * 0.55f)
                    quadraticBezierTo(w * 0.70f, h * 0.35f, w * 0.72f, h * 0.28f)
                    quadraticBezierTo(w * 0.52f, h * 0.32f, w * 0.50f, h * 0.55f)
                }
                drawPath(leafR, accent, style = swThin)
                drawCircle(accent2, radius = h * 0.12f, center = Offset(w * 0.82f, h * 0.20f))
            }
            "torch" -> { // 青年：火炬
                drawCircle(accent, radius = h * 0.22f, center = Offset(w * 0.50f, h * 0.30f), style = sw)
                drawLine(accent, Offset(w * 0.42f, h * 0.48f), Offset(w * 0.58f, h * 0.48f), strokeWidth = 5f, cap = StrokeCap.Round)
                drawLine(accent, Offset(w * 0.50f, h * 0.48f), Offset(w * 0.50f, h * 0.90f), strokeWidth = 6f, cap = StrokeCap.Round)
                for (i in -1..1) {
                    drawLine(accent2, Offset(w * (0.50f + 0.18f * i), h * 0.10f), Offset(w * (0.50f + 0.18f * i), h * 0.02f), strokeWidth = 4f, cap = StrokeCap.Round)
                }
            }
            "pinwheel" -> { // 儿童：风车 + 气球
                for (i in 0 until 4) {
                    val a = Math.PI * i / 2.0 + Math.PI / 4
                    drawLine(accent, Offset(w * 0.38f, h * 0.45f),
                        Offset(w * 0.38f + cos(a).toFloat() * h * 0.28f, h * 0.45f + sin(a).toFloat() * h * 0.28f), strokeWidth = 6f, cap = StrokeCap.Round)
                }
                drawLine(accent, Offset(w * 0.38f, h * 0.45f), Offset(w * 0.55f, h * 0.92f), strokeWidth = 5f, cap = StrokeCap.Round)
                drawCircle(accent2, radius = h * 0.16f, center = Offset(w * 0.78f, h * 0.30f))
                drawLine(accent2, Offset(w * 0.78f, h * 0.46f), Offset(w * 0.78f, h * 0.62f), strokeWidth = 4f, cap = StrokeCap.Round)
            }
            "star" -> { // 建党：大金星
                val path = Path()
                for (i in 0 until 10) {
                    val a = -Math.PI / 2 + Math.PI * i / 5.0
                    val rad = if (i % 2 == 0) h * 0.38f else h * 0.17f
                    val x = w * 0.50f + cos(a).toFloat() * rad; val y = h * 0.48f + sin(a).toFloat() * rad
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close(); drawPath(path, accent, style = sw)
                drawCircle(accent2, radius = h * 0.05f, center = Offset(w * 0.82f, h * 0.25f))
                drawCircle(accent2, radius = h * 0.04f, center = Offset(w * 0.16f, h * 0.70f))
            }
            "shield" -> { // 建军：军徽盾 + 星
                val path = Path().apply {
                    moveTo(w * 0.50f, h * 0.10f); lineTo(w * 0.72f, h * 0.20f); lineTo(w * 0.72f, h * 0.50f)
                    quadraticBezierTo(w * 0.72f, h * 0.78f, w * 0.50f, h * 0.90f)
                    quadraticBezierTo(w * 0.28f, h * 0.78f, w * 0.28f, h * 0.50f)
                    lineTo(w * 0.28f, h * 0.20f); close()
                }
                drawPath(path, accent, style = sw)
                flake(w * 0.50f, h * 0.45f, h * 0.10f, accent2)
            }
            "book" -> { // 教师：书本 + 苹果 + 粉笔
                val bookPath = Path().apply {
                    moveTo(w * 0.18f, h * 0.30f); lineTo(w * 0.50f, h * 0.45f); lineTo(w * 0.82f, h * 0.30f)
                    lineTo(w * 0.82f, h * 0.80f); lineTo(w * 0.50f, h * 0.92f); lineTo(w * 0.18f, h * 0.80f); close()
                }
                drawPath(bookPath, accent, style = sw)
                drawLine(accent, Offset(w * 0.50f, h * 0.45f), Offset(w * 0.50f, h * 0.92f), strokeWidth = 4f, cap = StrokeCap.Round)
                drawCircle(accent2, radius = h * 0.10f, center = Offset(w * 0.86f, h * 0.18f))
            }
            "pumpkin" -> { // 万圣：南瓜灯 + 蝙蝠
                drawCircle(accent, radius = h * 0.30f, center = Offset(w * 0.50f, h * 0.55f), style = sw)
                drawLine(accent, Offset(w * 0.50f, h * 0.25f), Offset(w * 0.50f, h * 0.12f), strokeWidth = 5f, cap = StrokeCap.Round)
                drawCircle(accent2, radius = h * 0.04f, center = Offset(w * 0.42f, h * 0.48f))
                drawCircle(accent2, radius = h * 0.04f, center = Offset(w * 0.58f, h * 0.48f))
                drawLine(accent2, Offset(w * 0.44f, h * 0.62f), Offset(w * 0.56f, h * 0.62f), strokeWidth = 4f, cap = StrokeCap.Round)
                drawArc(color = accent2.copy(alpha = 0.8f), startAngle = 180f, sweepAngle = 180f, useCenter = false,
                    topLeft = Offset(w * 0.78f, h * 0.10f), size = androidx.compose.ui.geometry.Size(h * 0.22f, h * 0.16f), style = swThin)
            }
            "apple" -> { // 平安夜：苹果 + 铃铛 + 蜡烛
                drawCircle(accent, radius = h * 0.26f, center = Offset(w * 0.40f, h * 0.55f), style = sw)
                drawLine(accent, Offset(w * 0.40f, h * 0.29f), Offset(w * 0.52f, h * 0.14f), strokeWidth = 5f, cap = StrokeCap.Round)
                drawArc(color = accent2, startAngle = 180f, sweepAngle = 180f, useCenter = false,
                    topLeft = Offset(w * 0.68f, h * 0.45f), size = androidx.compose.ui.geometry.Size(h * 0.20f, h * 0.20f), style = swThin)
                drawLine(accent2, Offset(w * 0.78f, h * 0.65f), Offset(w * 0.78f, h * 0.80f), strokeWidth = 4f, cap = StrokeCap.Round)
                drawCircle(accent2, radius = h * 0.05f, center = Offset(w * 0.78f, h * 0.82f))
            }
            "clock" -> { // 跨年：大钟 + 烟花
                drawCircle(accent, radius = h * 0.34f, center = Offset(w * 0.45f, h * 0.48f), style = sw)
                drawLine(accent, Offset(w * 0.45f, h * 0.48f), Offset(w * 0.45f, h * 0.22f), strokeWidth = 6f, cap = StrokeCap.Round)
                drawLine(accent, Offset(w * 0.45f, h * 0.48f), Offset(w * 0.62f, h * 0.58f), strokeWidth = 6f, cap = StrokeCap.Round)
                flake(w * 0.82f, h * 0.22f, h * 0.10f, accent2)
                flake(w * 0.15f, h * 0.75f, h * 0.08f, accent2)
            }
            "tie" -> { // 父亲：领带 + 衬衫领
                drawLine(accent2, Offset(w * 0.20f, h * 0.20f), Offset(w * 0.50f, h * 0.38f), strokeWidth = 5f, cap = StrokeCap.Round)
                drawLine(accent2, Offset(w * 0.80f, h * 0.20f), Offset(w * 0.50f, h * 0.38f), strokeWidth = 5f, cap = StrokeCap.Round)
                val tiePath = Path().apply {
                    moveTo(w * 0.44f, h * 0.38f); lineTo(w * 0.56f, h * 0.38f); lineTo(w * 0.60f, h * 0.55f)
                    lineTo(w * 0.50f, h * 0.90f); lineTo(w * 0.40f, h * 0.55f); close()
                }
                drawPath(tiePath, accent, style = sw)
            }
            "jester" -> { // 愚人：小丑帽 + 彩带
                val hat = Path().apply {
                    moveTo(w * 0.38f, h * 0.55f); lineTo(w * 0.50f, h * 0.15f); lineTo(w * 0.62f, h * 0.55f); close()
                }
                drawPath(hat, accent, style = sw)
                drawCircle(accent2, radius = h * 0.06f, center = Offset(w * 0.50f, h * 0.12f))
                for (i in 0 until 5) {
                    drawCircle(accent2.copy(alpha = 0.7f), radius = h * 0.04f,
                        center = Offset(w * (0.15f + 0.17f * i), h * (0.75f + 0.08f * ((i * 3) % 2))))
                }
            }
            "gift" -> { // 礼物：礼盒 + 蝴蝶结
                drawCircle(accent, radius = h * 0.10f, center = Offset(w * 0.42f, h * 0.28f), style = swThin)
                drawCircle(accent, radius = h * 0.10f, center = Offset(w * 0.58f, h * 0.28f), style = swThin)
                val box = Path().apply {
                    moveTo(w * 0.28f, h * 0.40f); lineTo(w * 0.72f, h * 0.40f)
                    lineTo(w * 0.72f, h * 0.85f); lineTo(w * 0.28f, h * 0.85f); close()
                }
                drawPath(box, accent, style = sw)
                drawLine(accent2, Offset(w * 0.50f, h * 0.40f), Offset(w * 0.50f, h * 0.85f), strokeWidth = 4f, cap = StrokeCap.Round)
            }
            "heart" -> { // 爱心
                val path = Path().apply {
                    moveTo(w * 0.50f, h * 0.85f)
                    cubicTo(w * 0.18f, h * 0.50f, w * 0.28f, h * 0.15f, w * 0.50f, h * 0.38f)
                    cubicTo(w * 0.72f, h * 0.15f, w * 0.82f, h * 0.50f, w * 0.50f, h * 0.85f)
                }
                drawPath(path, accent, style = sw)
            }
            else -> { // 自定义倒计时：日历
                val cal = Path().apply {
                    moveTo(w * 0.28f, h * 0.25f); lineTo(w * 0.72f, h * 0.25f)
                    lineTo(w * 0.72f, h * 0.85f); lineTo(w * 0.28f, h * 0.85f); close()
                }
                drawPath(cal, accent, style = sw)
                drawLine(accent, Offset(w * 0.38f, h * 0.15f), Offset(w * 0.38f, h * 0.30f), strokeWidth = 5f, cap = StrokeCap.Round)
                drawLine(accent, Offset(w * 0.62f, h * 0.15f), Offset(w * 0.62f, h * 0.30f), strokeWidth = 5f, cap = StrokeCap.Round)
                drawLine(accent2, Offset(w * 0.28f, h * 0.42f), Offset(w * 0.72f, h * 0.42f), strokeWidth = 4f, cap = StrokeCap.Round)
                drawCircle(accent2, radius = h * 0.06f, center = Offset(w * 0.40f, h * 0.60f))
            }
        }
    }
}
