package com.ikun.festivalcountdown.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.DashPathEffect
import android.graphics.PathEffect
import android.graphics.Typeface
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.cos
import kotlin.math.sin
import android.os.SystemClock
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.ikun.festivalcountdown.MainActivity
import com.ikun.festivalcountdown.R
import com.ikun.festivalcountdown.data.FestivalTheme
import com.ikun.festivalcountdown.data.Store
import com.ikun.festivalcountdown.data.motifFor
import com.ikun.festivalcountdown.data.sceneFor
import com.ikun.festivalcountdown.data.themeFor
import com.ikun.festivalcountdown.data.upcomingFestivals
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.time.temporal.ChronoUnit

/** 每个桌面实例都可以独立选择样式和目标节日。所有天数仍由手机本机计算。 */
class CountdownWidgetProvider : AppWidgetProvider() {
    companion object {
        const val ACTION_WIDGET_REFRESH = "com.ikun.festivalcountdown.ACTION_WIDGET_REFRESH"
        const val ACTION_WIDGET_TICK = "com.ikun.festivalcountdown.ACTION_WIDGET_TICK"
        private val DATE_FMT = DateTimeFormatter.ofPattern("yyyy年M月d日")
        // 空间原版：正文 #1f1b16、次要文字 #7a6f5f
        private val TEXT_COLOR = 0xFF1F1B16.toInt()
        private val DIM_COLOR = 0xFF7A6F5F.toInt()
        private val DATE_WEEK_FMT = DateTimeFormatter.ofPattern("yyyy年M月d日 EEEE", Locale.CHINESE)
        private val MD_FMT = DateTimeFormatter.ofPattern("M月d日")
        // 行 id 组：root、徽章、图标、节日名、日期、天数（主布局与清单布局共用同一套 id）
        private val ROW_IDS = listOf(
            intArrayOf(R.id.widget_row1, R.id.widget_row1_badge, R.id.widget_row1_icon, R.id.widget_row1_name, R.id.widget_row1_date, R.id.widget_row1_days),
            intArrayOf(R.id.widget_row2, R.id.widget_row2_badge, R.id.widget_row2_icon, R.id.widget_row2_name, R.id.widget_row2_date, R.id.widget_row2_days),
            intArrayOf(R.id.widget_row3, R.id.widget_row3_badge, R.id.widget_row3_icon, R.id.widget_row3_name, R.id.widget_row3_date, R.id.widget_row3_days),
            intArrayOf(R.id.widget_row4, R.id.widget_row4_badge, R.id.widget_row4_icon, R.id.widget_row4_name, R.id.widget_row4_date, R.id.widget_row4_days),
        )

        /** 线条节日图标画成 Bitmap（对标空间 decor.tsx 的 MotifIcon，Canvas 画线，不用 emoji）。 */
        private fun drawMotifBitmap(motif: String, color: Int, sizePx: Int, strokePx: Float? = null): Bitmap {
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                style = Paint.Style.STROKE
                strokeWidth = strokePx ?: sizePx * 0.09f
                strokeCap = Paint.Cap.ROUND
            }
            val cx = sizePx / 2f; val cy = sizePx / 2f; val r = sizePx * 0.42f
            fun line(x1: Float, y1: Float, x2: Float, y2: Float) {
                c.drawLine(cx + x1 * r, cy + y1 * r, cx + x2 * r, cy + y2 * r, paint)
            }
            fun circle(x: Float, y: Float, rad: Float) {
                c.drawCircle(cx + x * r, cy + y * r, rad * r, paint)
            }
            when (motif) {
                "snow" -> { // 雪花小图标：照抄空间 PATHS.snow（24×24）
                    line(0f, -0.75f, 0f, 0.75f)
                    line(-0.65f, -0.375f, 0.65f, 0.375f)
                    line(0.65f, -0.375f, -0.65f, 0.375f)
                    line(-0.25f, -0.583f, 0f, -0.417f); line(0f, -0.417f, 0.25f, -0.583f)
                    line(-0.25f, 0.583f, 0f, 0.417f); line(0f, 0.417f, 0.25f, 0.583f)
                    line(-0.583f, -0.208f, -0.3f, -0.175f)
                    line(0.583f, 0.208f, 0.3f, 0.175f)
                }
                "moon", "mooncake" -> { circle(0f, 0f, 0.85f); circle(-0.3f, -0.25f, 0.14f); circle(0.3f, 0.2f, 0.1f) }
                "lantern" -> { circle(0f, 0f, 0.85f); line(0f, -1f, 0f, -0.7f); line(0f, 0.7f, 0f, 1f); line(-0.85f, 0f, 0.85f, 0f) }
                "tree" -> {
                    val path = Path().apply {
                        moveTo(cx, cy - r); lineTo(cx + r * 0.7f, cy + r * 0.2f); lineTo(cx + r * 0.35f, cy + r * 0.2f)
                        lineTo(cx + r * 0.8f, cy + r * 0.9f); lineTo(cx - r * 0.8f, cy + r * 0.9f); lineTo(cx - r * 0.35f, cy + r * 0.2f)
                        lineTo(cx - r * 0.7f, cy + r * 0.2f); close()
                    }
                    c.drawPath(path, paint); line(0f, 0.9f, 0f, 1.15f)
                }
                "firework" -> {
                    for (i in 0 until 8) {
                        val a = Math.PI * i / 4.0
                        line(0f, 0f, cos(a).toFloat(), sin(a).toFloat())
                    }
                }
                "dumpling", "bowl", "tangyuan" -> {
                    val path = Path().apply {
                        moveTo(cx - r, cy + r * 0.3f)
                        arcTo(RectF(cx - r, cy - r * 0.7f, cx + r, cy + r * 0.3f), 0f, 180f, false)
                        close()
                    }
                    c.drawPath(path, paint); line(-0.7f, 0.55f, 0.7f, 0.55f)
                }
                else -> { circle(0f, 0f, 0.85f); line(-0.85f, 0f, 0.85f, 0f); line(0f, -0.85f, 0f, 0.85f) }
            }
            return bmp
        }

        /**
         * 节日场景插画画成 Bitmap（对标空间 decor.tsx 的 SceneArt，1:1 移植自
         * MotifIcon.kt 的 SceneIllustration：340×230 虚拟画布、绝对像素坐标，
         * 禁止用 withTransform / Canvas.scale 缩放——手机上会画出空白）。
         * scene 取 sceneFor(name) 的键（dongzhi/spring/…/custom），未知一律走 custom。
         * accent3 为可选参数（默认 accent2），老调用方式仍可编译。
         */
        private fun drawSceneBitmap(scene: String, accent: Int, accent2: Int, accent3: Int = accent2, w: Int, h: Int): Bitmap {
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            ScenePainter(Canvas(bmp), w.toFloat(), h.toFloat(), accent, accent2, accent3).draw(scene)
            return bmp
        }

        /** android.graphics 版 SceneIllustration：助手函数与 Compose 版同名同义，便于逐行对照。 */
        private class ScenePainter(
            private val c: Canvas,
            private val w: Float,
            private val h: Float,
            private val a: Int,   // accent
            private val b: Int,   // accent2
            private val c3: Int,  // accent3
        ) {
            private val sx = w / 340f
            private val sy = h / 230f
            fun X(x: Float) = x * sx
            fun Y(y: Float) = y * sy
            private val ink = Color.parseColor("#3A2C1C")
            private val white = Color.WHITE
            private fun C(hex: String): Int = Color.parseColor(hex)
            private fun withAlpha(color: Int, alpha: Float): Int =
                Color.argb((Color.alpha(color) * alpha).toInt(), Color.red(color), Color.green(color), Color.blue(color))

            private fun fillPaint(color: Int, alpha: Float = 1f) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = withAlpha(color, alpha); style = Paint.Style.FILL
            }
            private fun strokePaint(color: Int, sw: Float, alpha: Float = 1f, dash: PathEffect? = null) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = withAlpha(color, alpha); style = Paint.Style.STROKE
                strokeWidth = sw; strokeCap = Paint.Cap.ROUND; pathEffect = dash
            }
            // 旋转一个局部点（绕原点），返回虚拟坐标
            private fun rotPt(x: Float, y: Float, deg: Float): Pair<Float, Float> {
                val rad = Math.toRadians(deg.toDouble())
                val co = cos(rad).toFloat(); val sn = sin(rad).toFloat()
                return (x * co - y * sn) to (x * sn + y * co)
            }
            // 局部点 -> 画布像素：组平移 (ox,oy) + 缩放 s + 旋转 deg
            private fun tp(px: Float, py: Float, ox: Float, oy: Float, s: Float, deg: Float = 0f): Pair<Float, Float> {
                val r = rotPt(px, py, deg)
                return X(ox + r.first * s) to Y(oy + r.second * s)
            }
            // 旋转椭圆路径（像素中心 + 像素半轴 + 旋转角）
            private fun ellipsePathPx(cx: Float, cy: Float, rxPx: Float, ryPx: Float, deg: Float = 0f): Path {
                val p = Path()
                val n = 28
                for (i in 0..n) {
                    val t = 2.0 * Math.PI * i / n
                    val ex = (rxPx * cos(t)).toFloat(); val ey = (ryPx * sin(t)).toFloat()
                    val r = rotPt(ex, ey, deg)
                    val px = cx + r.first; val py = cy + r.second
                    if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                }
                p.close()
                return p
            }
            // 组内椭圆：局部中心 (lx,ly)、半轴 (rx,ry)、总旋转角 deg
            private fun gEllipse(ox: Float, oy: Float, s: Float, lx: Float, ly: Float, rx: Float, ry: Float, deg: Float = 0f): Path {
                val ctr = tp(lx, ly, ox, oy, s, deg)
                return ellipsePathPx(ctr.first, ctr.second, rx * s * sx, ry * s * sy, deg)
            }
            // 场景级椭圆：绝对中心（虚拟坐标）+ 半轴（虚拟单位）
            private fun sEllipse(cx: Float, cy: Float, rx: Float, ry: Float, deg: Float = 0f): Path =
                ellipsePathPx(X(cx), Y(cy), rx * sx, ry * sy, deg)
            private fun fillPath(p: Path, col: Int, alpha: Float = 1f) { c.drawPath(p, fillPaint(col, alpha)) }
            private fun strokePath(p: Path, col: Int, swPx: Float, alpha: Float = 1f, dash: PathEffect? = null) {
                c.drawPath(p, strokePaint(col, swPx, alpha, dash))
            }
            // 虚线描边：间隔已按虚拟单位给出，调用处需乘 s
            private fun dashFx(vararg intervals: Float, s: Float = 1f): PathEffect =
                DashPathEffect(FloatArray(intervals.size) { intervals[it] * s * sx }, 0f)
            // 文字：x,y 为绝对虚拟坐标，size 为虚拟字号，画在基线 y 上，居中
            private fun txt(text: String, x: Float, y: Float, size: Float, col: Int) {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = col; textSize = size * sx; typeface = Typeface.DEFAULT_BOLD
                    textAlign = Paint.Align.CENTER
                }
                c.drawText(text, X(x), Y(y), paint)
            }
            // 采样一段 SVG 圆弧（局部坐标）-> 虚拟坐标点列（按 SVG 规范端点式转中心式）
            private fun arcPts(x0: Float, y0: Float, rx: Float, ry: Float, largeArc: Boolean, sweep: Boolean, x1: Float, y1: Float, n: Int = 24): List<Pair<Float, Float>> {
                var rX = rx; var rY = ry
                val dx2 = (x0 - x1) / 2f; val dy2 = (y0 - y1) / 2f
                val lam = dx2 * dx2 / (rX * rX) + dy2 * dy2 / (rY * rY)
                if (lam > 1f) { val sc = kotlin.math.sqrt(lam); rX *= sc; rY *= sc }
                val num = rX * rX * rY * rY - rX * rX * dy2 * dy2 - rY * rY * dx2 * dx2
                val den = rX * rX * dy2 * dy2 + rY * rY * dx2 * dx2
                val co = if (den == 0f) 0f else kotlin.math.sqrt(maxOf(0f, num / den))
                val sign = if (largeArc != sweep) 1f else -1f
                val cx = (x0 + x1) / 2f + sign * co * (rX * dy2 / rY)
                val cy = (y0 + y1) / 2f + sign * co * (-rY * dx2 / rX)
                fun ang(x: Float, y: Float) = Math.toDegrees(kotlin.math.atan2(y.toDouble(), x.toDouble()))
                val theta1 = ang((x0 - cx) / rX, (y0 - cy) / rY)
                var dTheta = (ang((x1 - cx) / rX, (y1 - cy) / rY) - theta1) % 360.0
                if (!sweep && dTheta > 0) dTheta -= 360.0
                if (sweep && dTheta < 0) dTheta += 360.0
                return (0..n).map { i ->
                    val t = Math.toRadians(theta1 + dTheta * i / n)
                    (cx + rX * cos(t).toFloat()) to (cy + rY * sin(t).toFloat())
                }
            }
            // 把一段 SVG 圆弧追加到 Path（组变换内），moveToStart=true 时从弧起点起笔
            private fun appendArc(path: Path, ox: Float, oy: Float, s: Float, x0: Float, y0: Float, rx: Float, ry: Float, largeArc: Boolean, sweep: Boolean, x1: Float, y1: Float, gDeg: Float = 0f, moveToStart: Boolean = true) {
                arcPts(x0, y0, rx, ry, largeArc, sweep, x1, y1).forEachIndexed { i, pt ->
                    val q = tp(pt.first, pt.second, ox, oy, s, gDeg)
                    if (i == 0 && moveToStart) path.moveTo(q.first, q.second) else path.lineTo(q.first, q.second)
                }
            }
            // 旋转矩形路径：局部左上角 (x,y)、宽高 w/h、组 (ox,oy,s,deg)
            private fun rectPath(x: Float, y: Float, w: Float, h: Float, ox: Float, oy: Float, s: Float, deg: Float = 0f): Path {
                val p = Path()
                listOf(x to y, x + w to y, x + w to y + h, x to y + h).forEachIndexed { i, pt ->
                    val q = tp(pt.first, pt.second, ox, oy, s, deg)
                    if (i == 0) p.moveTo(q.first, q.second) else p.lineTo(q.first, q.second)
                }
                p.close()
                return p
            }
            // 任意多边形路径（局部点列 + 组变换）
            private fun polyPath(pts: List<Pair<Float, Float>>, ox: Float, oy: Float, s: Float, deg: Float = 0f): Path {
                val p = Path()
                pts.forEachIndexed { i, pt ->
                    val q = tp(pt.first, pt.second, ox, oy, s, deg)
                    if (i == 0) p.moveTo(q.first, q.second) else p.lineTo(q.first, q.second)
                }
                p.close()
                return p
            }
            // ---- 基本图形（点位均为画布像素坐标）----
            private fun circle(col: Int, r: Float, ctr: Pair<Float, Float>, alpha: Float = 1f) {
                c.drawCircle(ctr.first, ctr.second, r, fillPaint(col, alpha))
            }
            private fun circleStroke(col: Int, r: Float, ctr: Pair<Float, Float>, sw: Float, alpha: Float = 1f) {
                c.drawCircle(ctr.first, ctr.second, r, strokePaint(col, sw, alpha))
            }
            private fun line(col: Int, p1: Pair<Float, Float>, p2: Pair<Float, Float>, sw: Float, alpha: Float = 1f) {
                c.drawLine(p1.first, p1.second, p2.first, p2.second, strokePaint(col, sw, alpha))
            }
            private fun rect(col: Int, tl: Pair<Float, Float>, w: Float, h: Float, alpha: Float = 1f) {
                c.drawRect(tl.first, tl.second, tl.first + w, tl.second + h, fillPaint(col, alpha))
            }
            private fun roundRect(col: Int, tl: Pair<Float, Float>, w: Float, h: Float, rx: Float, ry: Float, strokeW: Float? = null, alpha: Float = 1f) {
                val rf = RectF(tl.first, tl.second, tl.first + w, tl.second + h)
                if (strokeW == null) c.drawRoundRect(rf, rx, ry, fillPaint(col, alpha))
                else c.drawRoundRect(rf, rx, ry, strokePaint(col, strokeW, alpha))
            }
            private fun oval(col: Int, tl: Pair<Float, Float>, w: Float, h: Float, strokeW: Float? = null, alpha: Float = 1f) {
                val rf = RectF(tl.first, tl.second, tl.first + w, tl.second + h)
                if (strokeW == null) c.drawOval(rf, fillPaint(col, alpha)) else c.drawOval(rf, strokePaint(col, strokeW, alpha))
            }
            // Dots：圆点列，r 缺省 2.2，透明度 0.55+(i%3)*0.2
            private fun dots(pts: List<Pair<Float, Float>>, col: Int, r: Float = 2.2f) {
                pts.forEachIndexed { i, pt ->
                    circle(col, r * sx, X(pt.first) to Y(pt.second), 0.55f + (i % 3) * 0.2f)
                }
            }

            // ---------- 22 个共用积木 ----------
            // Spark：四角星，fill=c（缺省 #f2c14e），op=o（缺省 1）
            private fun spark(ox: Float, oy: Float, s: Float = 1f, col: Int = C("#f2c14e"), o: Float = 1f) {
                val pts = listOf(0f to -9f, 2f to -2f, 9f to 0f, 2f to 2f, 0f to 9f, -2f to 2f, -9f to 0f, -2f to -2f)
                fillPath(polyPath(pts, ox, oy, s), col, o)
            }
            // Firework：12 条线，角 i*PI/6，(cos*8,sin*8)-(cos*30,sin*30)，sw3，交替 c/c2；端点 r3.4 在 38 处；中心 r5
            private fun firework(ox: Float, oy: Float, s: Float, col: Int, col2: Int) {
                for (i in 0 until 12) {
                    val ang = Math.PI * i / 6.0
                    val dx = cos(ang).toFloat(); val dy = sin(ang).toFloat()
                    val cc = if (i % 2 == 0) col else col2
                    line(cc, tp(dx * 8f, dy * 8f, ox, oy, s), tp(dx * 30f, dy * 30f, ox, oy, s), 3f * s * sx)
                    circle(cc, 3.4f * s * sx, tp(dx * 38f, dy * 38f, ox, oy, s))
                }
                circle(col, 5f * s * sx, tp(0f, 0f, ox, oy, s))
            }
            // Lantern：晕 r34 c2 op.22；线 (0,-52)-(0,-26) c2 sw2.5；顶 rect 22x6；椭圆 25x27 fill=c 叠 #fff op.08；
            // 纹 5 条；福 y7 font17 bold c2；底 rect 22x6；须 5 条 y28-44
            private fun lantern(ox: Float, oy: Float, s: Float, col: Int = C("#d92323"), col2: Int = C("#f2c14e")) {
                val ctr = tp(0f, 0f, ox, oy, s)
                circle(col2, 34f * s * sx, ctr, 0.22f)
                line(col2, tp(0f, -52f, ox, oy, s), tp(0f, -26f, ox, oy, s), 2.5f * s * sx)
                rect(col2, tp(-11f, -28f, ox, oy, s), 22f * s * sx, 6f * s * sy)
                fillPath(gEllipse(ox, oy, s, 0f, 0f, 25f, 27f), col)
                fillPath(gEllipse(ox, oy, s, 0f, 0f, 25f, 27f), white, 0.08f)
                for (dx in listOf(-15f, -7.5f, 0f, 7.5f, 15f)) {
                    val p = Path().apply {
                        val m = tp(dx, -26f, ox, oy, s)
                        val q = tp(dx * 1.45f, 0f, ox, oy, s)
                        val e = tp(dx, 26f, ox, oy, s)
                        moveTo(m.first, m.second); quadTo(q.first, q.second, e.first, e.second)
                    }
                    strokePath(p, col2, 1.6f * s * sx, 0.75f)
                }
                txt("福", ox, oy + 7f * s, 17f * s, col2)
                rect(col2, tp(-11f, 22f, ox, oy, s), 22f * s * sx, 6f * s * sy)
                for (dx in listOf(-7f, -3.5f, 0f, 3.5f, 7f)) {
                    line(col2, tp(dx, 28f, ox, oy, s), tp(dx, 44f, ox, oy, s), 2f * s * sx)
                }
            }
            // Snowflake：stroke c sw3 round，3 组 rotate 0/60/120：线 (0,-16)-(0,16)，折角两端
            private fun snowflake(ox: Float, oy: Float, s: Float, col: Int, o: Float = 0.9f) {
                for (deg in listOf(0f, 60f, 120f)) {
                    val p1 = tp(0f, -16f, ox, oy, s, deg); val p2 = tp(0f, 16f, ox, oy, s, deg)
                    line(col, p1, p2, 3f * s * sx, o)
                    for (e in listOf(-1f, 1f)) {
                        val a1 = tp(-6f, e * 11f, ox, oy, s, deg); val a2 = tp(0f, e * 6f, ox, oy, s, deg); val a3 = tp(6f, e * 11f, ox, oy, s, deg)
                        val chev = Path().apply {
                            moveTo(a1.first, a1.second); lineTo(a2.first, a2.second); lineTo(a3.first, a3.second)
                        }
                        strokePath(chev, col, 3f * s * sx, o)
                    }
                }
            }
            // HeartShape：M0 14 C-20 0 -26-10 -17-18 C-10-24 -2-20 0-13 C2-20 10-24 17-18 C26-10 20 0 0 14Z fill=c
            private fun heartShape(ox: Float, oy: Float, s: Float, col: Int, o: Float = 1f) {
                val p = Path().apply {
                    var q = tp(0f, 14f, ox, oy, s); moveTo(q.first, q.second)
                    var c1 = tp(-20f, 0f, ox, oy, s); var c2p = tp(-26f, -10f, ox, oy, s); q = tp(-17f, -18f, ox, oy, s)
                    cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                    c1 = tp(-10f, -24f, ox, oy, s); c2p = tp(-2f, -20f, ox, oy, s); q = tp(0f, -13f, ox, oy, s)
                    cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                    c1 = tp(2f, -20f, ox, oy, s); c2p = tp(10f, -24f, ox, oy, s); q = tp(17f, -18f, ox, oy, s)
                    cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                    c1 = tp(26f, -10f, ox, oy, s); c2p = tp(20f, 0f, ox, oy, s); q = tp(0f, 14f, ox, oy, s)
                    cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                    close()
                }
                fillPath(p, col, o)
            }
            // Flower5：5 椭圆 (0,-13,9,14) rotate 0/72/144/216/288 fill=c，中心 r7 c2
            private fun flower5(ox: Float, oy: Float, s: Float, col: Int, col2: Int) {
                for (i in 0 until 5) {
                    val deg = i * 72f
                    fillPath(gEllipse(ox, oy, s, 0f, -13f, 9f, 14f, deg), col)
                }
                circle(col2, 7f * s * sx, tp(0f, 0f, ox, oy, s))
            }
            // RoseShape：茎 #2e7d4f sw4；叶两片小椭圆；花 r19 c；螺旋 #fff op.55 sw3.4
            private fun roseShape(ox: Float, oy: Float, s: Float, col: Int) {
                val stem = Path().apply {
                    var q = tp(0f, 12f, ox, oy, s); moveTo(q.first, q.second)
                    var c1 = tp(-1f, 30f, ox, oy, s); var c2p = tp(1f, 46f, ox, oy, s); q = tp(0f, 62f, ox, oy, s)
                    cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                }
                strokePath(stem, C("#2e7d4f"), 4f * s * sx)
                fillPath(gEllipse(ox, oy, s, -10f, 36f, 8f, 4f, -30f), C("#3f9e63"))
                fillPath(gEllipse(ox, oy, s, 10f, 44f, 8f, 4f, 30f), C("#2e7d4f"))
                circle(col, 19f * s * sx, tp(0f, 0f, ox, oy, s))
                val spiral = Path().apply {
                    var q = tp(-13f, -6f, ox, oy, s); moveTo(q.first, q.second)
                    appendArc(this, ox, oy, s, -13f, -6f, 14f, 14f, true, true, 12f, 8f, moveToStart = false)
                    appendArc(this, ox, oy, s, 12f, 8f, 9.5f, 9.5f, true, false, -7f, -4f, moveToStart = false)
                    appendArc(this, ox, oy, s, -7f, -4f, 5.5f, 5.5f, true, true, 4f, 3f, moveToStart = false)
                }
                strokePath(spiral, white, 3.4f * s * sx, 0.55f)
            }
            // CarnationShape：茎 #4a7c59 sw4；叶一片小椭圆；下层 5 瓣 op.82/.18 交替；上层 3 瓣 op.82；萼 #4a7c59
            private fun carnationShape(ox: Float, oy: Float, s: Float, col: Int) {
                val stem = Path().apply {
                    var q = tp(0f, 14f, ox, oy, s); moveTo(q.first, q.second)
                    var c1 = tp(-1f, 32f, ox, oy, s); var c2p = tp(1f, 48f, ox, oy, s); q = tp(0f, 64f, ox, oy, s)
                    cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                }
                strokePath(stem, C("#4a7c59"), 4f * s * sx)
                fillPath(gEllipse(ox, oy, s, 9f, 44f, 8f, 4f, 30f), C("#6aa87c"))
                val lowerDx = listOf(-13f, -6f, 1f, 8f, 14f)
                lowerDx.forEachIndexed { i, dx ->
                    val cy = if (i % 2 == 0) -8f else -3f
                    val op = if (i % 2 == 0) 0.82f else 0.18f
                    circle(col, 10.5f * s * sx, tp(dx, cy, ox, oy, s), op)
                }
                for (dx in listOf(-8f, 0f, 8f)) {
                    circle(col, 8.5f * s * sx, tp(dx, -13f, ox, oy, s), 0.82f)
                }
                val calyx = Path().apply {
                    var q = tp(-9f, 2f, ox, oy, s); moveTo(q.first, q.second)
                    val c1 = tp(0f, 9f, ox, oy, s); q = tp(9f, 2f, ox, oy, s)
                    quadTo(c1.first, c1.second, q.first, q.second)
                    q = tp(6f, 14f, ox, oy, s); lineTo(q.first, q.second)
                    q = tp(-6f, 14f, ox, oy, s); lineTo(q.first, q.second)
                    close()
                }
                fillPath(calyx, C("#4a7c59"))
            }
            // CloudShape：椭圆 (-22,4,24,13)(4,-6,28,18)(28,5,22,12) fill=c op.85
            private fun cloudShape(ox: Float, oy: Float, s: Float, col: Int = white, o: Float = 0.85f) {
                fillPath(gEllipse(ox, oy, s, -22f, 4f, 24f, 13f), col, o)
                fillPath(gEllipse(ox, oy, s, 4f, -6f, 28f, 18f), col, o)
                fillPath(gEllipse(ox, oy, s, 28f, 5f, 22f, 12f), col, o)
            }
            // Crescent：M26-34 A40 40 0 1 0 26 34 A32 32 0 1 1 26-34Z fill=c
            private fun crescent(ox: Float, oy: Float, s: Float, col: Int) {
                val p = Path().apply {
                    var q = tp(26f, -34f, ox, oy, s); moveTo(q.first, q.second)
                    appendArc(this, ox, oy, s, 26f, -34f, 40f, 40f, false, false, 26f, 34f, moveToStart = false)
                    appendArc(this, ox, oy, s, 26f, 34f, 32f, 32f, true, true, 26f, -34f, moveToStart = false)
                    close()
                }
                fillPath(p, col)
            }
            // DumplingShape：身 M-34 14 A36 30 0 0 1 34 14 Q0 24 -34 14Z fill=c stroke=c2 sw2.5；5 褶 c2 sw2.6
            private fun dumplingShape(ox: Float, oy: Float, s: Float, col: Int = white, col2: Int = C("#7fb3d5")) {
                val body = Path().apply {
                    var q = tp(-34f, 14f, ox, oy, s); moveTo(q.first, q.second)
                    appendArc(this, ox, oy, s, -34f, 14f, 36f, 30f, false, true, 34f, 14f, moveToStart = false)
                    val qc = tp(0f, 24f, ox, oy, s); q = tp(-34f, 14f, ox, oy, s)
                    quadTo(qc.first, qc.second, q.first, q.second)
                    close()
                }
                fillPath(body, col)
                strokePath(body, col2, 2.5f * s * sx)
                for (dx in listOf(-22f, -11f, 0f, 11f, 22f)) {
                    val y = -12f + kotlin.math.abs(dx) * 0.32f
                    val pleat = Path().apply {
                        var q = tp(dx - 5f, y, ox, oy, s); moveTo(q.first, q.second)
                        val qc = tp(dx, y - 8f, ox, oy, s); q = tp(dx + 5f, y, ox, oy, s)
                        quadTo(qc.first, qc.second, q.first, q.second)
                    }
                    strokePath(pleat, col2, 2.6f * s * sx)
                }
            }
            // BowlShape：气两条 c2 sw4 op.75；沿椭圆 (0,-14,46,13) c2；身 M-48-14 A48 40 0 0 0 48-14 Z c；
            // 高光同弧 #fff op.35 sw3；座 rect(-18,24)36x7 c
            private fun bowlShape(ox: Float, oy: Float, s: Float, col: Int, col2: Int) {
                val steam1 = Path().apply {
                    var q = tp(-14f, -30f, ox, oy, s); moveTo(q.first, q.second)
                    var c1 = tp(-18f, -42f, ox, oy, s); var c2p = tp(-8f, -46f, ox, oy, s); q = tp(-12f, -58f, ox, oy, s)
                    cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                }
                strokePath(steam1, col2, 4f * s * sx, 0.75f)
                val steam2 = Path().apply {
                    var q = tp(8f, -30f, ox, oy, s); moveTo(q.first, q.second)
                    var c1 = tp(4f, -42f, ox, oy, s); var c2p = tp(14f, -46f, ox, oy, s); q = tp(10f, -58f, ox, oy, s)
                    cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                }
                strokePath(steam2, col2, 4f * s * sx, 0.75f)
                fillPath(gEllipse(ox, oy, s, 0f, -14f, 46f, 13f), col2)
                val body = Path().apply {
                    var q = tp(-48f, -14f, ox, oy, s); moveTo(q.first, q.second)
                    appendArc(this, ox, oy, s, -48f, -14f, 48f, 40f, false, false, 48f, -14f, moveToStart = false)
                    close()
                }
                fillPath(body, col)
                val hi = Path().apply {
                    var q = tp(-48f, -14f, ox, oy, s); moveTo(q.first, q.second)
                    appendArc(this, ox, oy, s, -48f, -14f, 48f, 40f, false, false, 48f, -14f, moveToStart = false)
                }
                strokePath(hi, white, 3f * s * sx, 0.35f)
                rect(col, tp(-18f, 24f, ox, oy, s), 36f * s * sx, 7f * s * sy)
            }
            // ZongziShape：三角 (0,-38)(36,26)(-36,26) c；亮面 (0,-38)(36,26)(0,26) #fff op.14；
            // 绳 M-19-4 H19 M-27 12 H27 #f2c14e sw4；梗 M0-38 C-4-50 4-56 10-62 c sw4
            private fun zongziShape(ox: Float, oy: Float, s: Float, col: Int = C("#2e9e5b")) {
                fillPath(polyPath(listOf(0f to -38f, 36f to 26f, -36f to 26f), ox, oy, s), col)
                fillPath(polyPath(listOf(0f to -38f, 36f to 26f, 0f to 26f), ox, oy, s), white, 0.14f)
                val gold = C("#f2c14e")
                line(gold, tp(-19f, -4f, ox, oy, s), tp(19f, -4f, ox, oy, s), 4f * s * sx)
                line(gold, tp(-27f, 12f, ox, oy, s), tp(27f, 12f, ox, oy, s), 4f * s * sx)
                val stem = Path().apply {
                    var q = tp(0f, -38f, ox, oy, s); moveTo(q.first, q.second)
                    var c1 = tp(-4f, -50f, ox, oy, s); var c2p = tp(4f, -56f, ox, oy, s); q = tp(10f, -62f, ox, oy, s)
                    cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                }
                strokePath(stem, col, 4f * s * sx)
            }
            // GiftShape：盒 (-28,-6)56x42 rx4 c；盖 (-33,-20)66x16 rx4 c op.85；带 (-5,-20)10x56 c2；
            // 结 M0-20 C-20-20 -26-34 -18-40 C-10-45 -2-34 0-20 C2-34 10-45 18-40 C26-34 20-20 0-20Z c2 sw5
            private fun giftShape(ox: Float, oy: Float, s: Float, col: Int, col2: Int = C("#f2c14e")) {
                roundRect(col, tp(-28f, -6f, ox, oy, s), 56f * s * sx, 42f * s * sy, 4f * s * sx, 4f * s * sx)
                roundRect(col, tp(-33f, -20f, ox, oy, s), 66f * s * sx, 16f * s * sy, 4f * s * sx, 4f * s * sx, alpha = 0.85f)
                rect(col2, tp(-5f, -20f, ox, oy, s), 10f * s * sx, 56f * s * sy)
                val bow = Path().apply {
                    var q = tp(0f, -20f, ox, oy, s); moveTo(q.first, q.second)
                    var c1 = tp(-20f, -20f, ox, oy, s); var c2p = tp(-26f, -34f, ox, oy, s); q = tp(-18f, -40f, ox, oy, s)
                    cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                    c1 = tp(-10f, -45f, ox, oy, s); c2p = tp(-2f, -34f, ox, oy, s); q = tp(0f, -20f, ox, oy, s)
                    cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                    c1 = tp(2f, -34f, ox, oy, s); c2p = tp(10f, -45f, ox, oy, s); q = tp(18f, -40f, ox, oy, s)
                    cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                    c1 = tp(26f, -34f, ox, oy, s); c2p = tp(20f, -20f, ox, oy, s); q = tp(0f, -20f, ox, oy, s)
                    cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                    close()
                }
                strokePath(bow, col2, 5f * s * sx)
            }

            // PineTree：三角 (0,-78 30,-34 -30,-34)(0,-56 38,-6 -38,-6 op.92)(0,-30 46,28 -46,28 op.85)；
            // 干 (-7,28)14x22 #7a4a21；带 3 条 #f2c14e sw3 dash1 9；球 6 个 r5 交替 #e63946/#f2c14e；顶星 #f2c14e
            private fun pineTree(ox: Float, oy: Float, s: Float, col: Int) {
                fillPath(polyPath(listOf(0f to -78f, 30f to -34f, -30f to -34f), ox, oy, s), col)
                fillPath(polyPath(listOf(0f to -56f, 38f to -6f, -38f to -6f), ox, oy, s), col, 0.92f)
                fillPath(polyPath(listOf(0f to -30f, 46f to 28f, -46f to 28f), ox, oy, s), col, 0.85f)
                rect(C("#7a4a21"), tp(-7f, 28f, ox, oy, s), 14f * s * sx, 22f * s * sy)
                val gold = C("#f2c14e")
                val ribbons = listOf(
                    floatArrayOf(-24f, -40f, 0f, -28f, 24f, -40f),
                    floatArrayOf(-32f, -12f, 0f, 2f, 32f, -12f),
                    floatArrayOf(-38f, 16f, 0f, 30f, 38f, 16f),
                )
                for (rb in ribbons) {
                    val p = Path().apply {
                        var q = tp(rb[0], rb[1], ox, oy, s); moveTo(q.first, q.second)
                        val qc = tp(rb[2], rb[3], ox, oy, s); q = tp(rb[4], rb[5], ox, oy, s)
                        quadTo(qc.first, qc.second, q.first, q.second)
                    }
                    strokePath(p, gold, 3f * s * sx, 1f, dashFx(1f, 9f, s = s))
                }
                val balls = listOf(-14f to -44f, 12f to -30f, -20f to -8f, 18f to 4f, -8f to 16f, 26f to -16f)
                balls.forEachIndexed { i, pt ->
                    circle(if (i % 2 == 0) C("#e63946") else gold, 5f * s * sx, tp(pt.first, pt.second, ox, oy, s))
                }
                val starPts = listOf(0f to -96f, 4f to -84f, 17f to -84f, 7f to -76f, 11f to -63f, 0f to -71f, -11f to -63f, -7f to -76f, -17f to -84f, -4f to -84f)
                fillPath(polyPath(starPts, ox, oy, s), gold)
            }
            // FlagShape：杆 (-62,-64)6x140 #8a6d3b；珠 (-59,-68,r7) c2；旗 M-56-60 C-20-76 22-44 62-60 L62 6 C22-10 -20 22 -56 6Z c；
            // 亮面同旗形 #fff op.13；大星 c2；小星 (2,-48)(12,-36)(12,-20)(2,-8) scale.42 c2
            private fun flagShape(ox: Float, oy: Float, s: Float, col: Int, col2: Int) {
                rect(C("#8a6d3b"), tp(-62f, -64f, ox, oy, s), 6f * s * sx, 140f * s * sy)
                circle(col2, 7f * s * sx, tp(-59f, -68f, ox, oy, s))
                val flag = Path().apply {
                    var q = tp(-56f, -60f, ox, oy, s); moveTo(q.first, q.second)
                    var c1 = tp(-20f, -76f, ox, oy, s); var c2p = tp(22f, -44f, ox, oy, s); q = tp(62f, -60f, ox, oy, s)
                    cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                    q = tp(62f, 6f, ox, oy, s); lineTo(q.first, q.second)
                    c1 = tp(22f, -10f, ox, oy, s); c2p = tp(-20f, 22f, ox, oy, s); q = tp(-56f, 6f, ox, oy, s)
                    cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                    close()
                }
                fillPath(flag, col)
                fillPath(flag, white, 0.13f)
                val starBase = listOf(0f to -29f, 5f to -15f, 20f to -15f, 8f to -6f, 12f to 9f, 0f to 0f, -12f to 9f, -8f to -6f, -20f to -15f, -5f to -15f)
                fun starAt(cx: Float, cy: Float, sc: Float) {
                    val pts = starBase.map { pt -> (cx + pt.first * sc) to (cy + pt.second * sc) }
                    fillPath(polyPath(pts, ox, oy, s), col2)
                }
                starAt(-30f, -19f, 0.92f)
                for (pt in listOf(2f to -48f, 12f to -36f, 12f to -20f, 2f to -8f)) starAt(pt.first, pt.second, 0.42f)
            }
            // Waves：3 条 dy 0/18/36，M-10 y+dy q22-14 44 0 t44 0（8 个浪头，横跨画布），stroke=c sw4 op.5
            private fun waves(y: Float, col: Int, s: Float = 1f) {
                for (dy in listOf(0f, 18f, 36f)) {
                    val p = Path()
                    var cx = -10f
                    var cy = y + dy * s
                    var q = tp(cx, cy, 0f, 0f, 1f); p.moveTo(q.first, q.second)
                    var ctrlX = cx + 22f; var ctrlY = cy - 14f * s
                    var endX = cx + 44f
                    q = tp(ctrlX, ctrlY, 0f, 0f, 1f); var e = tp(endX, cy, 0f, 0f, 1f)
                    p.quadTo(q.first, q.second, e.first, e.second)
                    var prevEndX = endX; var prevCtrlX = ctrlX; var prevCtrlY = ctrlY
                    for (k in 1 until 8) {
                        val ncx = 2 * prevEndX - prevCtrlX
                        val ncy = 2 * cy - prevCtrlY
                        val nex = prevEndX + 44f
                        q = tp(ncx, ncy, 0f, 0f, 1f); e = tp(nex, cy, 0f, 0f, 1f)
                        p.quadTo(q.first, q.second, e.first, e.second)
                        prevCtrlX = ncx; prevCtrlY = ncy; prevEndX = nex
                    }
                    strokePath(p, col, 4f * sx, 0.5f)
                }
            }
            // Hills：后 M0 196 Q70 138 150 182 T340 176 V230 H0Z cBack op.4；前 M0 214 Q90 168 190 202 T340 200 V230 H0Z cFront op.45
            private fun hills(cFront: Int, cBack: Int) {
                val back = Path().apply {
                    moveTo(X(0f), Y(196f)); quadTo(X(70f), Y(138f), X(150f), Y(182f))
                    quadTo(X(230f), Y(226f), X(340f), Y(176f))
                    lineTo(X(340f), Y(230f)); lineTo(X(0f), Y(230f)); close()
                }
                fillPath(back, cBack, 0.4f)
                val front = Path().apply {
                    moveTo(X(0f), Y(214f)); quadTo(X(90f), Y(168f), X(190f), Y(202f))
                    quadTo(X(290f), Y(236f), X(340f), Y(200f))
                    lineTo(X(340f), Y(230f)); lineTo(X(0f), Y(230f)); close()
                }
                fillPath(front, cFront, 0.45f)
            }
            // WillowBranch：5 丝 dx-26,-13,0,13,26；叶 dx-24,-12,0,12,24，dy 30,56,82,104,104，椭圆 rx3.2 ry8 c op.55 rotate ±18
            private fun willow(ox: Float, col: Int, len: Float) {
                val strandDx = listOf(-26f, -13f, 0f, 13f, 26f)
                strandDx.forEachIndexed { i, dx ->
                    val endY = len - (i % 2) * 18f
                    val p = Path().apply {
                        var q = tp(ox + dx, -4f, 0f, 0f, 1f); moveTo(q.first, q.second)
                        val qc = tp(ox + dx * 1.5f, len * 0.55f, 0f, 0f, 1f); q = tp(ox + dx * 1.9f, endY, 0f, 0f, 1f)
                        quadTo(qc.first, qc.second, q.first, q.second)
                    }
                    strokePath(p, col, 3f * sx, 0.75f)
                }
                val leafDx = listOf(-24f, -12f, 0f, 12f, 24f)
                val leafDy = listOf(30f, 56f, 82f, 104f, 104f)
                leafDx.forEachIndexed { i, dx ->
                    val deg = if (i % 2 == 0) 18f else -18f
                    fillPath(ellipsePathPx(X(ox + dx), Y(leafDy[i]), 3.2f * sx, 8f * sy, deg), col, 0.55f)
                }
            }
            // Magpie：尾 #2b3a67；身 rx17 ry11 #33406e rot-18；腹 (3,4,11,7) #fff rot-18；翅 #4a6fa5；
            // 头 (16,-9,r8) #2b3a67；喙 #f59e0b；眼 (18,-11,r1.8) #fff；flip 时左右镜像
            private fun magpie(ox: Float, oy: Float, s: Float, flip: Boolean = false) {
                fun mx(px: Float) = if (flip) -px else px
                fun mDeg(d: Float) = if (flip) -d else d
                fun mp(px: Float, py: Float) = tp(mx(px), py, ox, oy, s)
                fillPath(polyPath(listOf(mx(-6f) to 2f, mx(-34f) to 20f, mx(-28f) to 26f, mx(2f) to 10f), ox, oy, s), C("#2b3a67"))
                fillPath(ellipsePathPx(mp(0f, 0f).first, mp(0f, 0f).second, 17f * s * sx, 11f * s * sy, mDeg(-18f)), C("#33406e"))
                fillPath(ellipsePathPx(mp(3f, 4f).first, mp(3f, 4f).second, 11f * s * sx, 7f * s * sy, mDeg(-18f)), white)
                val wing = Path().apply {
                    var q = mp(-8f, -4f); moveTo(q.first, q.second)
                    var qc = mp(6f, -16f); q = mp(16f, -6f)
                    quadTo(qc.first, qc.second, q.first, q.second)
                    qc = mp(4f, 2f); q = mp(-8f, -4f)
                    quadTo(qc.first, qc.second, q.first, q.second)
                    close()
                }
                fillPath(wing, C("#4a6fa5"))
                circle(C("#2b3a67"), 8f * s * sx, mp(16f, -9f))
                fillPath(polyPath(listOf(mx(23f) to -11f, mx(34f) to -7f, mx(23f) to -4f), ox, oy, s), C("#f59e0b"))
                circle(white, 1.8f * s * sx, mp(18f, -11f))
            }
            // Firecracker：线 (0,-64)-(0,-40) #8a6d3b sw3；4 节 dy-34,-12,10,32 rot ±7，rect 26x22 rx4 c，金带 26x6 #f2c14e；
            // Spark(18,52,.9)(-20,44,.65) 局部
            private fun firecracker(ox: Float, oy: Float, s: Float, col: Int = C("#c2260f")) {
                line(C("#8a6d3b"), tp(0f, -64f, ox, oy, s), tp(0f, -40f, ox, oy, s), 3f * s * sx)
                val dys = listOf(-34f, -12f, 10f, 32f)
                dys.forEachIndexed { i, dy ->
                    val deg = if (i % 2 == 0) 7f else -7f
                    fillPath(rectPath(-13f, dy - 11f, 26f, 22f, ox, oy, s, deg), col)
                    fillPath(rectPath(-13f, dy - 3f, 26f, 6f, ox, oy, s, deg), C("#f2c14e"))
                }
                spark(ox + 18f * s, oy + 52f * s, 0.9f * s)
                spark(ox - 20f * s, oy + 44f * s, 0.65f * s)
            }
            // RedEnvelope：rect(-24,-36)48x72 rx6 #c2260f；口 M-24-36 L0-12 L24-36 #f2c14e sw3；
            // 圆 (0,8,r14) #f2c14e sw2.5；福 y15 font17 bold #f2c14e；整体可旋转 rot
            private fun redEnvelope(ox: Float, oy: Float, s: Float, rot: Float = 0f) {
                val red = C("#c2260f"); val gold = C("#f2c14e")
                fillPath(rectPath(-24f, -36f, 48f, 72f, ox, oy, s, rot), red)
                val mouth = Path().apply {
                    var q = tp(-24f, -36f, ox, oy, s, rot); moveTo(q.first, q.second)
                    q = tp(0f, -12f, ox, oy, s, rot); lineTo(q.first, q.second)
                    q = tp(24f, -36f, ox, oy, s, rot); lineTo(q.first, q.second)
                }
                strokePath(mouth, gold, 3f * s * sx)
                val ctr = tp(0f, 8f, ox, oy, s, rot)
                circleStroke(gold, 14f * s * sx, ctr, 2.5f * s * sx)
                txt("福", ox, oy + 15f * s, 17f * s, gold)
            }

            // 未知 scene 一律走 custom 默认场景，绝不空白
            fun draw(scene: String) {
                val sc = when (scene) {
                    "spring", "chuxi", "yuanxiao", "dragonhead", "qingming", "duanwu", "qixi", "zhongyuan",
                    "zhongqiu", "chongyang", "laba", "dongzhi", "yuandan", "valentine", "women", "treeplanting",
                    "fools", "labor", "youth", "children", "party", "army", "teacher", "national",
                    "halloween", "christmaseve", "christmas", "newyearseve", "mother", "father", "custom" -> scene
                    else -> "custom"
                }
                when (sc) {
                    // 1 spring 春节
                    "spring" -> {
                        firework(52f, 44f, 0.85f, C("#f2c14e"), C("#e63946"))
                        firework(292f, 38f, 0.7f, C("#e63946"), C("#f2c14e"))
                        lantern(58f, 118f, 0.95f, C("#d92323"))
                        lantern(284f, 118f, 0.95f, C("#d92323"))
                        // 菱形 T(170,108)：外框 #c2260f stroke #f2c14e sw5；内框 sw2 dash5 6；福 y24 font64 bold #f7d774
                        val diamond = polyPath(listOf(0f to -66f, 66f to 0f, 0f to 66f, -66f to 0f), 170f, 108f, 1f)
                        fillPath(diamond, C("#c2260f"))
                        strokePath(diamond, C("#f2c14e"), 5f * sx)
                        val inner = polyPath(listOf(0f to -52f, 52f to 0f, 0f to 52f, -52f to 0f), 170f, 108f, 1f)
                        strokePath(inner, C("#f2c14e"), 2f * sx, 1f, dashFx(5f, 6f))
                        txt("福", 170f, 132f, 64f, C("#f7d774"))
                        firecracker(112f, 168f, 0.72f)
                        firecracker(230f, 168f, 0.72f)
                        dots(listOf(96f to 36f, 244f to 30f, 170f to 22f, 30f to 196f, 312f to 196f), C("#f2c14e"), 3f)
                    }
                    // 2 chuxi 除夕
                    "chuxi" -> {
                        lantern(44f, 86f, 0.8f)
                        lantern(298f, 86f, 0.8f)
                        firework(170f, 40f, 0.65f, C("#f2c14e"), C("#e63946"))
                        // 影椭圆 (170,188,104,20) b op.35；盘 (170,182,96,18) 浅色 #fff3e0 stroke=b sw3
                        fillPath(sEllipse(170f, 188f, 104f, 20f), b, 0.35f)
                        fillPath(sEllipse(170f, 182f, 96f, 18f), C("#fff3e0"))
                        strokePath(sEllipse(170f, 182f, 96f, 18f), b, 3f * sx)
                        // 饺子 3 个（白底 + 主题 accent2 描边）
                        dumplingShape(118f, 168f, 0.95f, white, b)
                        dumplingShape(172f, 158f, 1.1f, white, b)
                        dumplingShape(226f, 168f, 0.95f, white, b)
                        redEnvelope(76f, 168f, 0.8f, -10f)
                        redEnvelope(266f, 168f, 0.8f, 10f)
                        spark(128f, 92f, 1f, C("#f2c14e"))
                        spark(216f, 86f, 0.8f, C("#f59e0b"))
                    }
                    // 3 yuanxiao 元宵
                    "yuanxiao" -> {
                        circle(C("#f7d774"), 86f * sx, X(170f) to Y(104f), 0.28f)
                        val rope = Path().apply {
                            moveTo(X(6f), Y(26f))
                            quadTo(X(170f), Y(66f), X(334f), Y(26f))
                        }
                        strokePath(rope, b, 2.5f * sx, 1f, dashFx(2f, 7f))
                        lantern(52f, 92f, 0.82f, C("#e8590c"), C("#f7d774"))
                        lantern(122f, 72f, 0.66f, C("#d92323"), C("#f7d774"))
                        lantern(222f, 72f, 0.66f, C("#e8a317"), C("#fff3c4"))
                        lantern(290f, 92f, 0.82f, C("#d92323"), C("#f7d774"))
                        bowlShape(170f, 184f, 1.05f, C("#c2410c"), C("#fff7ea"))
                        // 汤圆 3 个：#fffdf6 stroke #e8c98a sw2.5
                        for ((tx, ty, tr) in listOf(Triple(146f, 166f, 15f), Triple(176f, 158f, 16f), Triple(202f, 168f, 14f))) {
                            circle(C("#fffdf6"), tr * sx, X(tx) to Y(ty))
                            circleStroke(C("#e8c98a"), tr * sx, X(tx) to Y(ty), 2.5f * sx)
                        }
                        dots(listOf(30f to 170f, 312f to 166f, 92f to 140f, 252f to 138f), C("#f7d774"), 3f)
                    }
                    // 4 dragonhead 龙抬头
                    "dragonhead" -> {
                        cloudShape(66f, 52f, 0.9f, C("#cdeeda"))
                        cloudShape(278f, 44f, 0.75f)
                        // 龙身：#1f7a45 sw26，叠加 #f2c14e sw26 dash4 26 op.8
                        val body = Path().apply {
                            var q = tp(36f, 196f, 0f, 0f, 1f); moveTo(q.first, q.second)
                            var c1 = tp(90f, 150f, 0f, 0f, 1f); var c2p = tp(70f, 108f, 0f, 0f, 1f); q = tp(128f, 96f, 0f, 0f, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(186f, 84f, 0f, 0f, 1f); c2p = tp(196f, 128f, 0f, 0f, 1f); q = tp(244f, 112f, 0f, 0f, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                        }
                        strokePath(body, C("#1f7a45"), 26f * sx)
                        strokePath(body, C("#f2c14e"), 26f * sx, 0.8f, dashFx(4f, 26f))
                        // 龙头 T(262,104)
                        val hx = 262f; val hy = 104f
                        line(C("#d9a441"), tp(-24f, -26f, hx, hy, 1f), tp(-38f, -52f, hx, hy, 1f), 6f * sx)
                        line(C("#d9a441"), tp(-6f, -32f, hx, hy, 1f), tp(-8f, -60f, hx, hy, 1f), 6f * sx)
                        fillPath(gEllipse(hx, hy, 1f, 0f, 0f, 34f, 28f), C("#2e9e5b"))
                        fillPath(gEllipse(hx, hy, 1f, 24f, 8f, 20f, 14f), C("#57b87a"))
                        circle(white, 9f * sx, tp(8f, -10f, hx, hy, 1f))
                        circle(C("#17301f"), 4.5f * sx, tp(10f, -10f, hx, hy, 1f))
                        circle(C("#17301f"), 3.4f * sx, tp(34f, 4f, hx, hy, 1f))
                        val mouth = Path().apply {
                            var q = tp(14f, 20f, hx, hy, 1f); moveTo(q.first, q.second)
                            val qc = tp(30f, 26f, hx, hy, 1f); q = tp(42f, 16f, hx, hy, 1f)
                            quadTo(qc.first, qc.second, q.first, q.second)
                        }
                        strokePath(mouth, white, 3.4f * sx)
                        line(white, tp(40f, 16f, hx, hy, 1f), tp(48f, 12f, hx, hy, 1f), 3.4f * sx)
                        line(white, tp(40f, 20f, hx, hy, 1f), tp(49f, 21f, hx, hy, 1f), 3.4f * sx)
                        val wh1 = Path().apply {
                            var q = tp(-30f, -8f, hx, hy, 1f); moveTo(q.first, q.second)
                            val qc = tp(-48f, -4f, hx, hy, 1f); q = tp(-52f, 12f, hx, hy, 1f)
                            quadTo(qc.first, qc.second, q.first, q.second)
                        }
                        strokePath(wh1, C("#e8590c"), 6f * sx)
                        val wh2 = Path().apply {
                            var q = tp(-28f, 8f, hx, hy, 1f); moveTo(q.first, q.second)
                            val qc = tp(-44f, 18f, hx, hy, 1f); q = tp(-44f, 32f, hx, hy, 1f)
                            quadTo(qc.first, qc.second, q.first, q.second)
                        }
                        strokePath(wh2, C("#e8590c"), 6f * sx)
                        val wh3 = Path().apply {
                            var q = tp(42f, 2f, hx, hy, 1f); moveTo(q.first, q.second)
                            val qc = tp(62f, -4f, hx, hy, 1f); q = tp(68f, 8f, hx, hy, 1f)
                            quadTo(qc.first, qc.second, q.first, q.second)
                        }
                        strokePath(wh3, C("#d9a441"), 3.4f * sx)
                        // 雨 5 条：(x,y)->(x-6,y+16)，#7fb3d5 sw3.4 op.8
                        for ((rx, ry) in listOf(52f to 108f, 86f to 92f, 120f to 116f, 300f to 168f, 262f to 182f)) {
                            line(C("#7fb3d5"), X(rx) to Y(ry), X(rx - 6f) to Y(ry + 16f), 3.4f * sx, 0.8f)
                        }
                        // 芽两株
                        val sprout1 = Path().apply {
                            moveTo(X(60f), Y(214f)); quadTo(X(64f), Y(196f), X(76f), Y(190f))
                        }
                        strokePath(sprout1, C("#3f9e63"), 4.4f * sx)
                        val sprout2 = Path().apply {
                            moveTo(X(76f), Y(214f)); quadTo(X(74f), Y(198f), X(62f), Y(192f))
                        }
                        strokePath(sprout2, C("#3f9e63"), 4.4f * sx)
                        spark(168f, 44f, 1f, C("#f2c14e"))
                    }
                    // 5 qingming 清明
                    "qingming" -> {
                        circle(b, 26f * sx, X(282f) to Y(46f), 0.35f)
                        hills(C("#4a7c59"), C("#8fb996"))
                        willow(52f, C("#5b8e5a"), 132f)
                        willow(118f, C("#7fb069"), 104f)
                        willow(292f, C("#5b8e5a"), 118f)
                        // 雨 6 条：(x,y)->(x-5,y+18)，#8fb6c9 sw2.6 op.75
                        for ((rx, ry) in listOf(168f to 30f, 196f to 52f, 224f to 26f, 150f to 66f, 248f to 60f, 206f to 88f)) {
                            line(C("#8fb6c9"), X(rx) to Y(ry), X(rx - 5f) to Y(ry + 18f), 2.6f * sx, 0.75f)
                        }
                        // 燕子两只 ink sw3
                        val sw1 = Path().apply {
                            moveTo(X(176f), Y(116f))
                            quadTo(X(186f), Y(106f), X(198f), Y(112f))
                            quadTo(X(210f), Y(104f), X(220f), Y(114f))
                            quadTo(X(208f), Y(116f), X(200f), Y(122f))
                            quadTo(X(190f), Y(116f), X(176f), Y(116f))
                            close()
                        }
                        strokePath(sw1, ink, 3f * sx, 0.75f)
                        val sw2 = Path().apply {
                            moveTo(X(232f), Y(140f))
                            quadTo(X(240f), Y(132f), X(249f), Y(137f))
                            quadTo(X(258f), Y(131f), X(266f), Y(138f))
                            quadTo(X(257f), Y(140f), X(251f), Y(144f))
                            quadTo(X(243f), Y(140f), X(232f), Y(140f))
                            close()
                        }
                        strokePath(sw2, ink, 3f * sx, 0.8f)
                        // 白花 4 朵：5 椭圆 (0,-9,6,10) #fff op.9，中心 r4.4 #f2c14e，缩放 .55
                        for ((fx, fy) in listOf(96f to 196f, 150f to 208f, 238f to 198f, 286f to 210f)) {
                            for (i in 0 until 5) {
                                fillPath(gEllipse(fx, fy, 0.55f, 0f, -9f, 6f, 10f, (i * 72).toFloat()), white, 0.9f)
                            }
                            circle(C("#f2c14e"), 4.4f * 0.55f * sx, tp(0f, 0f, fx, fy, 0.55f))
                        }
                    }
                    // 6 duanwu 端午
                    "duanwu" -> {
                        circle(C("#f2c14e"), 17f * sx, X(306f) to Y(34f), 0.55f)
                        // 艾草两条
                        val mug1 = Path().apply {
                            moveTo(X(28f), Y(66f)); quadTo(X(42f), Y(50f), X(58f), Y(60f))
                        }
                        strokePath(mug1, C("#5b8e5a"), 4f * sx)
                        val mug2 = Path().apply {
                            moveTo(X(52f), Y(52f)); quadTo(X(64f), Y(40f), X(78f), Y(48f))
                        }
                        strokePath(mug2, C("#5b8e5a"), 4f * sx)
                        // 龙舟 T(152,138)
                        val bx = 152f; val by = 138f
                        fillPath(polyPath(listOf(-118f to 18f, 118f to 18f, 92f to 54f, -88f to 54f), bx, by, 1f), C("#8a4b21"))
                        fillPath(polyPath(listOf(-118f to 18f, 118f to 18f, 110f to 32f, -108f to 32f), bx, by, 1f), C("#c2260f"))
                        val boatDash = Path().apply {
                            val m = tp(-70f, 40f, bx, by, 1f); moveTo(m.first, m.second)
                            val e = tp(70f, 40f, bx, by, 1f); lineTo(e.first, e.second)
                        }
                        strokePath(boatDash, C("#f2c14e"), 4f * sx, 1f, dashFx(10f, 8f))
                        // 龙头 T(126,2)（相对船身）
                        val hx2 = bx + 126f; val hy2 = by + 2f
                        val head = Path().apply {
                            var q = tp(-16f, 16f, hx2, hy2, 1f); moveTo(q.first, q.second)
                            var c1 = tp(-6f, -8f, hx2, hy2, 1f); var c2p = tp(12f, -20f, hx2, hy2, 1f); q = tp(30f, -16f, hx2, hy2, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            q = tp(22f, -2f, hx2, hy2, 1f); lineTo(q.first, q.second)
                            q = tp(34f, 2f, hx2, hy2, 1f); lineTo(q.first, q.second)
                            q = tp(18f, 10f, hx2, hy2, 1f); lineTo(q.first, q.second)
                            c1 = tp(8f, 20f, hx2, hy2, 1f); c2p = tp(-6f, 22f, hx2, hy2, 1f); q = tp(-16f, 16f, hx2, hy2, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            close()
                        }
                        fillPath(head, C("#2e9e5b"))
                        line(C("#d9a441"), tp(2f, -16f, hx2, hy2, 1f), tp(-4f, -34f, hx2, hy2, 1f), 5f * sx)
                        line(C("#d9a441"), tp(14f, -18f, hx2, hy2, 1f), tp(14f, -36f, hx2, hy2, 1f), 5f * sx)
                        circle(white, 6.5f * sx, tp(12f, -8f, hx2, hy2, 1f))
                        circle(C("#17301f"), 3.2f * sx, tp(13.5f, -8f, hx2, hy2, 1f))
                        val wh = Path().apply {
                            var q = tp(-12f, -4f, hx2, hy2, 1f); moveTo(q.first, q.second)
                            val qc = tp(-28f, -2f, hx2, hy2, 1f); q = tp(-32f, 10f, hx2, hy2, 1f)
                            quadTo(qc.first, qc.second, q.first, q.second)
                        }
                        strokePath(wh, C("#e8590c"), 5.5f * sx)
                        // 鼓
                        circle(C("#c2260f"), 17f * sx, tp(-52f, -6f, bx, by, 1f))
                        circleStroke(C("#f2c14e"), 17f * sx, tp(-52f, -6f, bx, by, 1f), 3.4f * sx)
                        // 划手 4 名
                        for (dx in listOf(-84f, -28f, 6f, 40f)) {
                            circle(C("#f2c9a0"), 9f * sx, tp(dx, -14f, bx, by, 1f))
                            line(C("#33406e"), tp(dx, -4f, bx, by, 1f), tp(dx + 16f, 22f, bx, by, 1f), 5.4f * sx)
                            fillPath(gEllipse(bx, by, 1f, dx + 20f, 28f, 11f, 5.4f, 38f), C("#d9a441"))
                        }
                        // 龙尾
                        val tail = Path().apply {
                            var q = tp(-118f, 18f, bx, by, 1f); moveTo(q.first, q.second)
                            var c1 = tp(-132f, 2f, bx, by, 1f); var c2p = tp(-130f, -16f, bx, by, 1f); q = tp(-118f, -28f, bx, by, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            q = tp(-104f, -14f, bx, by, 1f); lineTo(q.first, q.second)
                            c1 = tp(-112f, -2f, bx, by, 1f); c2p = tp(-112f, 8f, bx, by, 1f); q = tp(-106f, 18f, bx, by, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            close()
                        }
                        fillPath(tail, C("#2e9e5b"))
                        waves(198f, C("#2a9db8"), 0.75f)
                        zongziShape(46f, 92f, 0.85f)
                        // 五彩绳 T(314,92,.78)
                        val ropeCols = listOf("#e63946", "#f59e0b", "#f2c14e", "#2e9e5b", "#2563eb")
                        ropeCols.forEachIndexed { i, hc ->
                            val p = Path().apply {
                                var q = tp(-14f + i * 7f, -34f, 314f, 92f, 0.78f); moveTo(q.first, q.second)
                                val qc = tp(-20f + i * 9f, 6f, 314f, 92f, 0.78f); q = tp(-12f + i * 7f, 40f, 314f, 92f, 0.78f)
                                quadTo(qc.first, qc.second, q.first, q.second)
                            }
                            strokePath(p, C(hc), 4.4f * 0.78f * sx)
                        }
                        circle(C("#c2260f"), 8f * 0.78f * sx, tp(0f, -38f, 314f, 92f, 0.78f))
                        // 艾叶两片
                        val leaf1 = Path().apply {
                            moveTo(X(88f), Y(84f)); quadTo(X(84f), Y(60f), X(96f), Y(46f))
                        }
                        strokePath(leaf1, C("#3f7a45"), 4f * sx)
                        val leaf2 = Path().apply {
                            moveTo(X(100f), Y(86f)); quadTo(X(104f), Y(64f), X(118f), Y(54f))
                        }
                        strokePath(leaf2, C("#3f7a45"), 4f * sx)
                    }

                    // 7 qixi 七夕
                    "qixi" -> {
                        // 银河：#c4a6ff op.28
                        val river = Path().apply {
                            moveTo(X(-10f), Y(196f))
                            var c1 = X(90f) to Y(120f); var c2p = X(150f) to Y(96f); var q = X(240f) to Y(44f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = X(280f) to Y(22f); c2p = X(316f) to Y(8f); q = X(350f) to Y(-4f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            lineTo(X(350f), Y(60f))
                            c1 = X(280f) to Y(96f); c2p = X(200f) to Y(140f); q = X(120f) to Y(200f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = X(80f) to Y(228f); c2p = X(30f) to Y(238f); q = X(-10f) to Y(240f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            close()
                        }
                        fillPath(river, C("#c4a6ff"), 0.28f)
                        dots(listOf(36f to 36f, 84f to 66f, 140f to 30f, 196f to 58f, 262f to 30f, 312f to 70f, 58f to 118f, 300f to 128f, 110f to 96f, 232f to 104f), white, 2.6f)
                        spark(70f, 92f, 1f, C("#f9a8c9"))
                        spark(282f, 96f, 0.85f, C("#f2c14e"))
                        spark(170f, 36f, 0.8f, white)
                        crescent(292f, 48f, 0.72f, C("#f7d774"))
                        // 鹊桥：M28 178 Q170 116 312 178 #f9a8c9 sw4 dash2 10
                        val bridge = Path().apply {
                            moveTo(X(28f), Y(178f)); quadTo(X(170f), Y(116f), X(312f), Y(178f))
                        }
                        strokePath(bridge, C("#f9a8c9"), 4f * sx, 1f, dashFx(2f, 10f))
                        magpie(84f, 152f, 0.95f)
                        magpie(140f, 134f, 1.05f)
                        magpie(198f, 134f, 1.05f, true)
                        magpie(254f, 152f, 0.95f, true)
                        heartShape(170f, 102f, 0.72f, C("#ec4899"))
                        cloudShape(52f, 206f, 0.9f, C("#e6dcfb"))
                        cloudShape(292f, 208f, 0.9f)
                    }
                    // 8 zhongyuan 中元
                    "zhongyuan" -> {
                        circle(C("#e8e6f5"), 34f * sx, X(278f) to Y(52f), 0.85f)
                        circle(C("#c9c6e0"), 7f * sx, X(266f) to Y(44f), 0.7f)
                        cloudShape(70f, 56f, 0.95f, C("#d9dcef"), 0.8f)
                        cloudShape(196f, 86f, 0.8f, white, 0.65f)
                        // 河灯 5 盏
                        for ((lx, ly, ls) in listOf(Triple(70f, 158f, 1f), Triple(150f, 182f, 1.25f), Triple(232f, 156f, 0.95f), Triple(300f, 186f, 0.8f), Triple(112f, 204f, 0.75f))) {
                            circle(C("#f2c14e"), 30f * ls * sx, tp(0f, 0f, lx, ly, ls), 0.2f)
                            val flame = Path().apply {
                                var q = tp(0f, -26f, lx, ly, ls); moveTo(q.first, q.second)
                                var c1 = tp(10f, -12f, lx, ly, ls); var c2p = tp(10f, 2f, lx, ly, ls); q = tp(0f, 12f, lx, ly, ls)
                                cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                                c1 = tp(-10f, 2f, lx, ly, ls); c2p = tp(-10f, -12f, lx, ly, ls); q = tp(0f, -26f, lx, ly, ls)
                                cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                                close()
                            }
                            fillPath(flame, C("#f59e0b"))
                            // 莲瓣左右（两片小椭圆）
                            fillPath(gEllipse(lx, ly, ls, -13f, 8f, 6f, 10f, -20f), C("#e08bb0"))
                            fillPath(gEllipse(lx, ly, ls, 13f, 8f, 6f, 10f, 20f), C("#e08bb0"))
                            val base = Path().apply {
                                var q = tp(-22f, 14f, lx, ly, ls); moveTo(q.first, q.second)
                                val qc = tp(0f, 24f, lx, ly, ls); q = tp(22f, 14f, lx, ly, ls)
                                quadTo(qc.first, qc.second, q.first, q.second)
                                q = tp(14f, 24f, lx, ly, ls); lineTo(q.first, q.second)
                                q = tp(-14f, 24f, lx, ly, ls); lineTo(q.first, q.second)
                                close()
                            }
                            fillPath(base, C("#7fb3b0"))
                        }
                        waves(196f, C("#7f8fc9"), 0.65f)
                        spark(128f, 52f, 0.75f, C("#c9a86a"))
                    }
                    // 9 zhongqiu 中秋
                    "zhongqiu" -> {
                        circle(C("#f7d774"), 82f * sx, X(170f) to Y(104f), 0.32f)
                        circle(C("#f9e29c"), 66f * sx, X(170f) to Y(104f))
                        for ((kx, ky, kr) in listOf(Triple(146f, 84f, 11f), Triple(196f, 122f, 14f), Triple(182f, 76f, 7f))) {
                            circle(C("#ecd28a"), kr * sx, X(kx) to Y(ky))
                        }
                        // 玉兔 T(196,118)
                        val rx = 196f; val ry = 118f
                        fillPath(gEllipse(rx, ry, 1f, 0f, 0f, 17f, 12f, -16f), C("#8a6d3b"), 0.8f)
                        circle(C("#8a6d3b"), 9f * sx, tp(16f, -11f, rx, ry, 1f), 0.8f)
                        fillPath(gEllipse(rx, ry, 1f, 10f, -30f, 4.6f, 15f, -14f), C("#8a6d3b"), 0.8f)
                        fillPath(gEllipse(rx, ry, 1f, 21f, -29f, 4.6f, 14f, 10f), C("#8a6d3b"), 0.8f)
                        line(C("#8a6d3b"), tp(-14f, 8f, rx, ry, 1f), tp(-22f, 16f, rx, ry, 1f), 5f * sx, 0.8f)
                        line(C("#8a6d3b"), tp(8f, 11f, rx, ry, 1f), tp(5f, 20f, rx, ry, 1f), 5f * sx, 0.8f)
                        cloudShape(62f, 172f, 0.95f, C("#f3e3bb"), 0.9f)
                        cloudShape(282f, 176f, 0.95f)
                        // 月饼 T(76,196)
                        val mx = 76f; val my = 196f
                        circle(C("#d99a4e"), 34f * sx, tp(0f, 0f, mx, my, 1f))
                        circleStroke(C("#b97a2e"), 34f * sx, tp(0f, 0f, mx, my, 1f), 4f * sx)
                        circleStroke(C("#b97a2e"), 23f * sx, tp(0f, 0f, mx, my, 1f), 3f * sx)
                        txt("月", mx, my + 9f, 24f, C("#8a5a1e"))
                        for (i in 0 until 8) {
                            val ang = Math.PI * i / 4.0
                            val dx = cos(ang).toFloat() * 29f; val dy = sin(ang).toFloat() * 29f
                            circle(C("#b97a2e"), 3.4f * sx, tp(dx, dy, mx, my, 1f))
                        }
                        // 桂花 T(286,84)
                        val gx = 286f; val gy = 84f
                        val branch = Path().apply {
                            var q = tp(26f, -52f, gx, gy, 1f); moveTo(q.first, q.second)
                            var c1 = tp(8f, -26f, gx, gy, 1f); var c2p = tp(-6f, -4f, gx, gy, 1f); q = tp(-16f, 30f, gx, gy, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                        }
                        strokePath(branch, C("#6b4f2a"), 5f * sx)
                        for ((clx, cly) in listOf(8f to -34f, -6f to -12f, 16f to -16f, -14f to 8f, 2f to 6f)) {
                            fillPath(gEllipse(gx, gy, 1f, clx - 12f, cly + 4f, 13f, 6f, -32f), C("#4a7c59"))
                            for ((ox2, oy2) in listOf(-5f to -5f, 5f to -5f, -5f to 5f, 5f to 5f)) {
                                circle(C("#f2c14e"), 3.6f * sx, tp(clx + ox2, cly + oy2, gx, gy, 1f))
                            }
                        }
                        dots(listOf(40f to 44f, 96f to 26f, 262f to 170f), C("#c9a86a"), 2.6f)
                    }
                    // 10 chongyang 重阳
                    "chongyang" -> {
                        circle(C("#f2c14e"), 26f * sx, X(56f) to Y(48f), 0.6f)
                        // 山：M-6 230 L96 108 L158 178 L228 84 L346 230Z
                        val mount = Path().apply {
                            moveTo(X(-6f), Y(230f))
                            lineTo(X(96f), Y(108f)); lineTo(X(158f), Y(178f)); lineTo(X(228f), Y(84f)); lineTo(X(346f), Y(230f))
                            close()
                        }
                        fillPath(mount, C("#e8cfa0"))
                        // 雪顶两段（两小三角）
                        fillPath(polyPath(listOf(78f to 130f, 96f to 108f, 114f to 130f), 0f, 0f, 1f), white, 0.55f)
                        fillPath(polyPath(listOf(210f to 106f, 228f to 84f, 246f to 106f), 0f, 0f, 1f), white, 0.55f)
                        // 山道：M60 230 C110 196 150 206 196 176 C232 153 262 160 300 138 #b45309 sw5 dash2 11
                        val road = Path().apply {
                            moveTo(X(60f), Y(230f))
                            var c1 = X(110f) to Y(196f); var c2p = X(150f) to Y(206f); var q = X(196f) to Y(176f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = X(232f) to Y(153f); c2p = X(262f) to Y(160f); q = X(300f) to Y(138f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                        }
                        strokePath(road, C("#b45309"), 5f * sx, 1f, dashFx(2f, 11f))
                        // 菊花 4 朵
                        for ((fx, fy, fc) in listOf(Triple(74f, 186f, "#e8a317"), Triple(150f, 200f, "#d97706"), Triple(252f, 196f, "#e8590c"), Triple(306f, 164f, "#f2c14e"))) {
                            line(C("#4a7c59"), tp(0f, 8f, fx, fy, 1f), tp(0f, 34f, fx, fy, 1f), 4.4f * sx)
                            for (i in 0 until 12) {
                                val ang = Math.PI * i / 6.0
                                val dx = cos(ang).toFloat(); val dy = sin(ang).toFloat()
                                line(C(fc), tp(dx * 6f, dy * 6f, fx, fy, 1f), tp(dx * 22f, dy * 22f, fx, fy, 1f), 5f * sx)
                            }
                            circle(C("#8a5a1e"), 7.5f * sx, tp(0f, 0f, fx, fy, 1f))
                        }
                        // 茱萸 T(292,66)
                        val zx = 292f; val zy = 66f
                        val zbranch = Path().apply {
                            var q = tp(20f, -34f, zx, zy, 1f); moveTo(q.first, q.second)
                            var c1 = tp(6f, -16f, zx, zy, 1f); var c2p = tp(-2f, 0f, zx, zy, 1f); q = tp(-6f, 22f, zx, zy, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                        }
                        strokePath(zbranch, C("#6b4f2a"), 4.4f * sx)
                        for ((clx, cly) in listOf(6f to -20f, -4f to -2f, 12f to -6f, 0f to 14f)) {
                            fillPath(gEllipse(zx, zy, 1f, clx - 13f, cly, 13f, 6f, -28f), C("#5b8e5a"))
                            circle(C("#c2260f"), 6f * sx, tp(clx + 6f, cly + 4f, zx, zy, 1f))
                            circle(C("#e63946"), 5f * sx, tp(clx + 15f, cly - 3f, zx, zy, 1f))
                        }
                        // 鸟两条 ink sw3 op.7
                        val bird1 = Path().apply {
                            moveTo(X(128f), Y(52f)); quadTo(X(137f), Y(43f), X(147f), Y(48f))
                        }
                        strokePath(bird1, ink, 3f * sx, 0.7f)
                        val bird2 = Path().apply {
                            moveTo(X(152f), Y(40f)); quadTo(X(160f), Y(32f), X(169f), Y(37f))
                        }
                        strokePath(bird2, ink, 3f * sx, 0.7f)
                    }
                    // 11 laba 腊八
                    "laba" -> {
                        dots(listOf(44f to 44f, 296f to 40f, 70f to 96f, 278f to 100f), b, 3.4f)
                        bowlShape(170f, 168f, 1.5f, C("#9a6b2f"), C("#fff7ea"))
                        // 五谷：椭圆 13x9，逐个旋转 0/24/48/72/96/120/144
                        val grains = listOf(
                            Triple(118f, 138f, "#c2260f"), Triple(150f, 128f, "#e8a317"), Triple(184f, 126f, "#7a4a21"),
                            Triple(216f, 138f, "#5f8f3e"), Triple(166f, 142f, "#e8590c"), Triple(134f, 150f, "#8a5a1e"),
                            Triple(200f, 150f, "#c98a4b"),
                        )
                        grains.forEachIndexed { i, g ->
                            fillPath(sEllipse(g.first, g.second, 13f, 9f, (i * 24).toFloat()), C(g.third))
                        }
                        // 蒜 T(66,186)
                        val gar = Path().apply {
                            var q = tp(0f, -34f, 66f, 186f, 1f); moveTo(q.first, q.second)
                            var c1 = tp(16f, -18f, 66f, 186f, 1f); var c2p = tp(18f, 8f, 66f, 186f, 1f); q = tp(0f, 26f, 66f, 186f, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(-18f, 8f, 66f, 186f, 1f); c2p = tp(-16f, -18f, 66f, 186f, 1f); q = tp(0f, -34f, 66f, 186f, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            close()
                        }
                        fillPath(gar, C("#7fb069"))
                        line(C("#4a7c59"), tp(0f, -34f, 66f, 186f, 1f), tp(0f, 26f, 66f, 186f, 1f), 3f * sx)
                        val garCurve = Path().apply {
                            var q = tp(-11f, -14f, 66f, 186f, 1f); moveTo(q.first, q.second)
                            val qc = tp(0f, -6f, 66f, 186f, 1f); q = tp(11f, -14f, 66f, 186f, 1f)
                            quadTo(qc.first, qc.second, q.first, q.second)
                        }
                        strokePath(garCurve, C("#4a7c59"), 3f * sx)
                        // 第二颗蒜只画竖线（转录如此）
                        line(C("#8fbf7a"), tp(0f, -34f, 278f, 186f, 0.9f), tp(0f, 26f, 278f, 186f, 0.9f), 3f * 0.9f * sx)
                        spark(102f, 70f, 1f, b)
                        spark(242f, 64f, 0.8f, C("#e8a317"))
                    }
                    // 12 dongzhi 冬至：照抄空间 decor.tsx 的 dongzhi 场景，直接算像素坐标画，绝不用缩放变换
                    "dongzhi" -> {
                        // 山丘
                        val hill1 = Path().apply {
                            moveTo(X(0f), Y(196f)); quadTo(X(70f), Y(138f), X(150f), Y(182f))
                            quadTo(X(230f), Y(226f), X(340f), Y(176f))
                            lineTo(X(340f), Y(230f)); lineTo(X(0f), Y(230f)); close()
                        }
                        fillPath(hill1, C("#a8c8e0"), 0.4f)
                        val hill2 = Path().apply {
                            moveTo(X(0f), Y(214f)); quadTo(X(90f), Y(168f), X(190f), Y(202f))
                            quadTo(X(290f), Y(236f), X(340f), Y(200f))
                            lineTo(X(340f), Y(230f)); lineTo(X(0f), Y(230f)); close()
                        }
                        fillPath(hill2, C("#7fb3d5"), 0.45f)
                        // 雪花：3 条直径 + 两端折角
                        fun sceneFlake(fx: Float, fy: Float, fs: Float, col: Int, alpha: Float = 0.9f) {
                            for (deg in listOf(0f, 60f, 120f)) {
                                val p1 = rotPt(0f, -16f, deg); val p2 = rotPt(0f, 16f, deg)
                                line(col, (X(fx) + p1.first * fs * sx) to (Y(fy) + p1.second * fs * sy),
                                    (X(fx) + p2.first * fs * sx) to (Y(fy) + p2.second * fs * sy), 3f * sx, alpha)
                                for (e in listOf(-1f, 1f)) {
                                    val a1 = rotPt(-6f, e * 11f, deg); val a2 = rotPt(0f, e * 6f, deg); val a3 = rotPt(6f, e * 11f, deg)
                                    val chev = Path().apply {
                                        moveTo(X(fx) + a1.first * fs * sx, Y(fy) + a1.second * fs * sy)
                                        lineTo(X(fx) + a2.first * fs * sx, Y(fy) + a2.second * fs * sy)
                                        lineTo(X(fx) + a3.first * fs * sx, Y(fy) + a3.second * fs * sy)
                                    }
                                    strokePath(chev, col, 3f * sx, alpha)
                                }
                            }
                        }
                        sceneFlake(54f, 52f, 1.05f, C("#7fb3d5"))
                        sceneFlake(292f, 46f, 0.9f, C("#7fb3d5"))
                        sceneFlake(170f, 34f, 0.7f, C("#a8c8e0"))
                        sceneFlake(96f, 116f, 0.62f, C("#7fb3d5"), 0.75f)
                        sceneFlake(248f, 112f, 0.62f, C("#a8c8e0"), 0.75f)
                        // 盘子：椭圆 cx170 cy192 rx102 ry19
                        oval(white, X(68f) to Y(173f), X(204f), Y(38f))
                        oval(C("#a8c8e0"), X(68f) to Y(173f), X(204f), Y(38f), strokeW = 3f * sx)
                        // 饺子 DumplingShape：本体半椭圆 + 5 道褶弧
                        fun dumpling(dx0: Float, dy0: Float, ds: Float, c2: Int) {
                            val ox = X(dx0); val oy = Y(dy0)
                            val body = Path().apply {
                                moveTo(ox - 34f * ds * sx, oy + 14f * ds * sy)
                                arcTo(RectF(ox - 36f * ds * sx, oy - 16f * ds * sy, ox + 36f * ds * sx, oy + 44f * ds * sy), 180f, 180f, false)
                                quadTo(ox, oy + 24f * ds * sy, ox - 34f * ds * sx, oy + 14f * ds * sy); close()
                            }
                            fillPath(body, white)
                            strokePath(body, c2, 2.5f * sx)
                            for (dx in listOf(-22f, -11f, 0f, 11f, 22f)) {
                                val y = -12f + kotlin.math.abs(dx) * 0.32f
                                val pleat = Path().apply {
                                    moveTo(ox + (dx - 5f) * ds * sx, oy + y * ds * sy)
                                    quadTo(ox + dx * ds * sx, oy + (y - 8f) * ds * sy, ox + (dx + 5f) * ds * sx, oy + y * ds * sy)
                                }
                                strokePath(pleat, c2, 2.6f * sx)
                            }
                        }
                        dumpling(116f, 176f, 1.02f, C("#7fb3d5"))
                        dumpling(172f, 164f, 1.18f, C("#5b93b8"))
                        dumpling(228f, 176f, 1.02f, C("#7fb3d5"))
                        // 热气：三条 S 形曲线
                        val steam = Path().apply {
                            moveTo(X(128f), Y(118f)); cubicTo(X(124f), Y(106f), X(132f), Y(102f), X(128f), Y(90f))
                            moveTo(X(172f), Y(110f)); cubicTo(X(168f), Y(98f), X(176f), Y(94f), X(172f), Y(82f))
                            moveTo(X(216f), Y(118f)); cubicTo(X(212f), Y(106f), X(220f), Y(102f), X(216f), Y(90f))
                        }
                        strokePath(steam, C("#7fb3d5"), 4f * sx, 0.8f)
                        // 圆点
                        for ((dx, dy, da) in listOf(Triple(36f, 150f, 0.55f), Triple(312f, 146f, 0.75f), Triple(140f, 64f, 0.95f), Triple(214f, 58f, 0.55f))) {
                            circle(C("#a8c8e0"), 3f * sx, X(dx) to Y(dy), da)
                        }
                    }

                    // 13 yuandan 元旦
                    "yuandan" -> {
                        firework(76f, 66f, 1.05f, C("#2563eb"), C("#e11d48"))
                        firework(196f, 44f, 0.8f, C("#f59e0b"), C("#2563eb"))
                        firework(292f, 84f, 0.9f, C("#e11d48"), C("#f2c14e"))
                        // 楼 4 栋
                        for (bb in listOf(
                            floatArrayOf(18f, 150f, 42f, 80f), floatArrayOf(70f, 128f, 36f, 102f),
                            floatArrayOf(238f, 136f, 38f, 94f), floatArrayOf(286f, 156f, 40f, 74f),
                        )) {
                            rect(C("#b9cdea"), X(bb[0]) to Y(bb[1]), bb[2] * sx, bb[3] * sy)
                        }
                        // 窗 8 点（每栋两窗）
                        dots(listOf(39f to 170f, 39f to 195f, 88f to 148f, 88f to 175f, 257f to 155f, 257f to 180f, 306f to 175f, 306f to 198f), C("#f7d774"), 3.4f)
                        circle(C("#f59e0b"), 44f * sx, X(170f) to Y(176f), 0.9f)
                        circle(C("#f59e0b"), 58f * sx, X(170f) to Y(176f), 0.22f)
                        txt("1", 170f, 194f, 46f, white)
                        line(a, X(0f) to Y(230f), X(340f) to Y(230f), 5f * sx)
                    }
                    // 14 valentine 情人节
                    "valentine" -> {
                        heartShape(170f, 74f, 1.5f, C("#e11d63"), 0.16f)
                        roseShape(104f, 96f, 1.12f, C("#e11d63"))
                        roseShape(170f, 78f, 1.3f, C("#f43f7f"))
                        roseShape(238f, 96f, 1.12f, C("#be185d"))
                        // 盒
                        fillPath(polyPath(listOf(104f to 208f, 170f to 168f, 238f to 208f, 222f to 228f, 120f to 228f), 0f, 0f, 1f), C("#f9a8c9"), 0.75f)
                        heartShape(52f, 62f, 0.72f, C("#f472b6"))
                        heartShape(294f, 56f, 0.62f, C("#f472b6"))
                        heartShape(268f, 140f, 0.5f, C("#f9a8c9"))
                        heartShape(66f, 146f, 0.5f, C("#f9a8c9"))
                        spark(130f, 40f, 0.8f, C("#f9a8c9"))
                        spark(222f, 34f, 0.7f, C("#f2c14e"))
                    }
                    // 15 women 妇女节
                    "women" -> {
                        circle(b, 80f * sx, X(170f) to Y(104f), 0.2f)
                        flower5(102f, 96f, 1.25f, C("#a86fd6"), C("#f2c14e"))
                        flower5(172f, 72f, 1.45f, C("#e08bb0"), C("#fff3c4"))
                        flower5(242f, 98f, 1.2f, C("#c49ae8"), C("#f2c14e"))
                        flower5(134f, 152f, 0.95f, C("#f2a7bb"), C("#f2c14e"))
                        flower5(214f, 154f, 0.95f, C("#b983e0"), C("#fff3c4"))
                        dots(listOf(52f to 60f, 70f to 44f, 288f to 56f, 304f to 76f, 44f to 140f, 300f to 146f), C("#f2c14e"), 5f)
                        // 瓶
                        val vase = Path().apply {
                            moveTo(X(96f), Y(196f))
                            quadTo(X(170f), Y(222f), X(246f), Y(196f))
                            lineTo(X(232f), Y(228f)); lineTo(X(110f), Y(228f))
                            close()
                        }
                        fillPath(vase, C("#a86fd6"), 0.55f)
                        spark(170f, 150f, 0.85f, white)
                    }
                    // 16 treeplanting 植树节
                    "treeplanting" -> {
                        circle(C("#f2c14e"), 28f * sx, X(288f) to Y(48f))
                        // 光线 8 条
                        for (i in 0 until 8) {
                            val ang = Math.PI * i / 4.0
                            val dx = cos(ang).toFloat(); val dy = sin(ang).toFloat()
                            line(C("#f2c14e"), X(288f + dx * 38f) to Y(48f + dy * 38f), X(288f + dx * 50f) to Y(48f + dy * 50f), 4.4f * sx)
                        }
                        cloudShape(70f, 52f, 0.9f, white, 0.9f)
                        hills(C("#65a30d"), C("#a3d977"))
                        // 主树 T(170,128)
                        val tx = 170f; val ty = 128f
                        val trunk = Path().apply {
                            var q = tp(0f, 84f, tx, ty, 1f); moveTo(q.first, q.second)
                            var c1 = tp(-2f, 44f, tx, ty, 1f); var c2p = tp(2f, 16f, tx, ty, 1f); q = tp(0f, -16f, tx, ty, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                        }
                        strokePath(trunk, C("#7a4a21"), 10f * sx)
                        // 叶 4 片
                        val leaf1 = Path().apply {
                            var q = tp(0f, 24f, tx, ty, 1f); moveTo(q.first, q.second)
                            var c1 = tp(-30f, 16f, tx, ty, 1f); var c2p = tp(-46f, -2f, tx, ty, 1f); q = tp(-50f, -28f, tx, ty, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(-26f, -26f, tx, ty, 1f); c2p = tp(-6f, -10f, tx, ty, 1f); q = tp(0f, 24f, tx, ty, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            close()
                        }
                        fillPath(leaf1, C("#4d9e3f"))
                        val leaf2 = Path().apply {
                            var q = tp(0f, 6f, tx, ty, 1f); moveTo(q.first, q.second)
                            var c1 = tp(30f, -2f, tx, ty, 1f); var c2p = tp(46f, -20f, tx, ty, 1f); q = tp(50f, -46f, tx, ty, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(26f, -44f, tx, ty, 1f); c2p = tp(6f, -28f, tx, ty, 1f); q = tp(0f, 6f, tx, ty, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            close()
                        }
                        fillPath(leaf2, C("#65b84d"))
                        val leaf3 = Path().apply {
                            var q = tp(0f, -16f, tx, ty, 1f); moveTo(q.first, q.second)
                            var c1 = tp(-4f, -44f, tx, ty, 1f); var c2p = tp(6f, -64f, tx, ty, 1f); q = tp(24f, -76f, tx, ty, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(30f, -52f, tx, ty, 1f); c2p = tp(20f, -28f, tx, ty, 1f); q = tp(0f, -16f, tx, ty, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            close()
                        }
                        fillPath(leaf3, C("#7cc95e"))
                        val leaf4 = Path().apply {
                            var q = tp(0f, -16f, tx, ty, 1f); moveTo(q.first, q.second)
                            var c1 = tp(-22f, -30f, tx, ty, 1f); var c2p = tp(-28f, -50f, tx, ty, 1f); q = tp(-24f, -70f, tx, ty, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(-6f, -58f, tx, ty, 1f); c2p = tp(2f, -38f, tx, ty, 1f); q = tp(0f, -16f, tx, ty, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            close()
                        }
                        fillPath(leaf4, C("#57ad45"))
                        // 土
                        fillPath(sEllipse(170f, 216f, 62f, 12f), C("#8a5a2b"), 0.75f)
                        // 小树两棵（叶为两片小椭圆）
                        for ((sx2, sy2, ss) in listOf(Triple(74f, 186f, 0.72f), Triple(272f, 192f, 0.6f))) {
                            line(C("#4d9e3f"), tp(0f, 30f, sx2, sy2, ss), tp(0f, -6f, sx2, sy2, ss), 6f * ss * sx)
                            fillPath(gEllipse(sx2, sy2, ss, -12f, -20f, 16f, 10f, -24f), C("#65b84d"))
                            fillPath(gEllipse(sx2, sy2, ss, 12f, -20f, 16f, 10f, 24f), C("#7cc95e"))
                        }
                        // 雨 3 条：(x,y)->(x-5,y+15)，#7fb3d5 sw3.4 op.85
                        for ((rx, ry) in listOf(116f to 66f, 140f to 84f, 104f to 96f)) {
                            line(C("#7fb3d5"), X(rx) to Y(ry), X(rx - 5f) to Y(ry + 15f), 3.4f * sx, 0.85f)
                        }
                    }
                    // 17 fools 愚人节
                    "fools" -> {
                        // 帽 T(170,116)
                        val hx = 170f; val hy = 116f
                        val hatMain = Path().apply {
                            var q = tp(-84f, 34f, hx, hy, 1f); moveTo(q.first, q.second)
                            var c1 = tp(-92f, -34f, hx, hy, 1f); var c2p = tp(-52f, -70f, hx, hy, 1f); q = tp(-18f, -76f, hx, hy, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(-28f, -38f, hx, hy, 1f); c2p = tp(-16f, -14f, hx, hy, 1f); q = tp(0f, -10f, hx, hy, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(16f, -14f, hx, hy, 1f); c2p = tp(28f, -38f, hx, hy, 1f); q = tp(18f, -76f, hx, hy, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(52f, -70f, hx, hy, 1f); c2p = tp(92f, -34f, hx, hy, 1f); q = tp(84f, 34f, hx, hy, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            close()
                        }
                        fillPath(hatMain, C("#e8590c"))
                        // 左右两耳（帽子左右两半）
                        val hatL = Path().apply {
                            var q = tp(-84f, 34f, hx, hy, 1f); moveTo(q.first, q.second)
                            var c1 = tp(-92f, -34f, hx, hy, 1f); var c2p = tp(-52f, -70f, hx, hy, 1f); q = tp(-18f, -76f, hx, hy, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(-28f, -38f, hx, hy, 1f); c2p = tp(-16f, -14f, hx, hy, 1f); q = tp(0f, -10f, hx, hy, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            q = tp(0f, 34f, hx, hy, 1f); lineTo(q.first, q.second)
                            close()
                        }
                        fillPath(hatL, C("#7c3aed"), 0.85f)
                        val hatR = Path().apply {
                            var q = tp(84f, 34f, hx, hy, 1f); moveTo(q.first, q.second)
                            var c1 = tp(92f, -34f, hx, hy, 1f); var c2p = tp(52f, -70f, hx, hy, 1f); q = tp(18f, -76f, hx, hy, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(28f, -38f, hx, hy, 1f); c2p = tp(16f, -14f, hx, hy, 1f); q = tp(0f, -10f, hx, hy, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            q = tp(0f, 34f, hx, hy, 1f); lineTo(q.first, q.second)
                            close()
                        }
                        fillPath(hatR, C("#06b6d4"), 0.85f)
                        circle(C("#f2c14e"), 17f * sx, tp(-20f, -80f, hx, hy, 1f))
                        circle(C("#ec4899"), 17f * sx, tp(20f, -80f, hx, hy, 1f))
                        roundRect(C("#f2c14e"), tp(-92f, 32f, hx, hy, 1f), 184f * sx, 26f * sy, 13f * sx, 13f * sx)
                        circle(C("#e8590c"), 6f * sx, tp(-52f, 45f, hx, hy, 1f))
                        circle(C("#7c3aed"), 6f * sx, tp(0f, 45f, hx, hy, 1f))
                        circle(C("#06b6d4"), 6f * sx, tp(52f, 45f, hx, hy, 1f))
                        circle(C("#e63946"), 17f * sx, X(170f) to Y(196f))
                        // 笑：M118 196 Q170 224 222 196 ink sw5 op.7
                        val smile = Path().apply {
                            moveTo(X(118f), Y(196f)); quadTo(X(170f), Y(224f), X(222f), Y(196f))
                        }
                        strokePath(smile, ink, 5f * sx, 0.7f)
                        // 彩纸 6 张
                        val confetti = listOf(
                            Triple(44f, 52f, "#ec4899"), Triple(78f, 30f, "#06b6d4"), Triple(268f, 34f, "#f59e0b"),
                            Triple(302f, 66f, "#7c3aed"), Triple(36f, 150f, "#f2c14e"), Triple(308f, 156f, "#ec4899"),
                        )
                        confetti.forEachIndexed { i, cc ->
                            fillPath(rectPath(-5f, -10f, 10f, 20f, cc.first, cc.second, 1f, (i * 37).toFloat()), C(cc.third))
                        }
                        spark(104f, 52f, 0.8f, C("#f59e0b"))
                        spark(240f, 48f, 0.8f, C("#06b6d4"))
                    }
                    // 18 labor 劳动节
                    "labor" -> {
                        circle(C("#f59e0b"), 84f * sx, X(170f) to Y(112f), 0.2f)
                        // 齿轮 T(150,112)
                        val gx = 150f; val gy = 112f
                        for (i in 0 until 8) {
                            fillPath(rectPath(-13f, -86f, 26f, 34f, gx, gy, 1f, (i * 45).toFloat()), C("#c2410c"))
                        }
                        circle(C("#e8590c"), 64f * sx, tp(0f, 0f, gx, gy, 1f))
                        circle(C("#fff3e6"), 38f * sx, tp(0f, 0f, gx, gy, 1f))
                        circleStroke(C("#c2410c"), 38f * sx, tp(0f, 0f, gx, gy, 1f), 5f * sx)
                        // 扳手 T(238,150,1,32)
                        val wx = 238f; val wy = 150f; val wdeg = 32f
                        fillPath(rectPath(-9f, -8f, 18f, 76f, wx, wy, 1f, wdeg), C("#78716c"))
                        val whead = Path().apply {
                            var q = tp(-22f, -34f, wx, wy, 1f, wdeg); moveTo(q.first, q.second)
                            appendArc(this, wx, wy, 1f, -22f, -34f, 26f, 26f, true, false, 22f, -34f, wdeg, moveToStart = false)
                            q = tp(10f, -18f, wx, wy, 1f, wdeg); lineTo(q.first, q.second)
                            appendArc(this, wx, wy, 1f, 10f, -18f, 13f, 13f, true, true, -10f, -18f, wdeg, moveToStart = false)
                            close()
                        }
                        fillPath(whead, C("#a8a29e"))
                        // 麦穗 x58,84 T(x,196)
                        for (mx in listOf(58f, 84f)) {
                            val stalk = Path().apply {
                                var q = tp(0f, 34f, mx, 196f, 1f); moveTo(q.first, q.second)
                                var c1 = tp(-2f, 6f, mx, 196f, 1f); var c2p = tp(0f, -22f, mx, 196f, 1f); q = tp(4f, -48f, mx, 196f, 1f)
                                cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            }
                            strokePath(stalk, C("#d9a441"), 4.4f * sx)
                            for (dy in listOf(-40f, -24f, -8f, 8f)) {
                                fillPath(gEllipse(mx, 196f, 1f, -11f, dy, 13f, 6.4f, -36f), C("#e9a13b"))
                                fillPath(gEllipse(mx, 196f, 1f, 13f, dy - 6f, 13f, 6.4f, 36f), C("#f2c14e"))
                            }
                        }
                        spark(282f, 52f, 1f, C("#f2c14e"))
                    }

                    // 19 youth 青年节
                    "youth" -> {
                        circle(C("#f59e0b"), 36f * sx, X(272f) to Y(62f), 0.85f)
                        circle(C("#f59e0b"), 52f * sx, X(272f) to Y(62f), 0.2f)
                        // 地：M0 210 Q90 168 180 196 T340 190 V230 H0Z
                        val ground = Path().apply {
                            moveTo(X(0f), Y(210f))
                            quadTo(X(90f), Y(168f), X(180f), Y(196f))
                            quadTo(X(270f), Y(224f), X(340f), Y(190f))
                            lineTo(X(340f), Y(230f)); lineTo(X(0f), Y(230f))
                            close()
                        }
                        fillPath(ground, C("#e8590c"), 0.3f)
                        // 火炬 T(140,118)
                        val fx = 140f; val fy = 118f
                        val outer = Path().apply {
                            var q = tp(0f, -92f, fx, fy, 1f); moveTo(q.first, q.second)
                            var c1 = tp(22f, -58f, fx, fy, 1f); var c2p = tp(52f, -38f, fx, fy, 1f); q = tp(52f, -2f, fx, fy, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            appendArc(this, fx, fy, 1f, 52f, -2f, 52f, 52f, false, true, -52f, -2f, moveToStart = false)
                            c1 = tp(-52f, -26f, fx, fy, 1f); c2p = tp(-40f, -42f, fx, fy, 1f); q = tp(-28f, -58f, fx, fy, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(-22f, -40f, fx, fy, 1f); c2p = tp(-12f, -30f, fx, fy, 1f); q = tp(2f, -26f, fx, fy, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(-6f, -52f, fx, fy, 1f); c2p = tp(-6f, -74f, fx, fy, 1f); q = tp(0f, -92f, fx, fy, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            close()
                        }
                        fillPath(outer, C("#e8590c"))
                        val middle = Path().apply {
                            var q = tp(2f, -58f, fx, fy, 1f); moveTo(q.first, q.second)
                            var c1 = tp(16f, -38f, fx, fy, 1f); var c2p = tp(32f, -26f, fx, fy, 1f); q = tp(32f, -4f, fx, fy, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            appendArc(this, fx, fy, 1f, 32f, -4f, 32f, 32f, false, true, -32f, -4f, moveToStart = false)
                            c1 = tp(-32f, -18f, fx, fy, 1f); c2p = tp(-24f, -28f, fx, fy, 1f); q = tp(-16f, -38f, fx, fy, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(-12f, -26f, fx, fy, 1f); c2p = tp(-6f, -20f, fx, fy, 1f); q = tp(2f, -17f, fx, fy, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(-2f, -32f, fx, fy, 1f); c2p = tp(-2f, -46f, fx, fy, 1f); q = tp(2f, -58f, fx, fy, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            close()
                        }
                        fillPath(middle, C("#f59e0b"))
                        val inner = Path().apply {
                            var q = tp(2f, -30f, fx, fy, 1f); moveTo(q.first, q.second)
                            var c1 = tp(11f, -18f, fx, fy, 1f); var c2p = tp(19f, -11f, fx, fy, 1f); q = tp(19f, 1f, fx, fy, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            appendArc(this, fx, fy, 1f, 19f, 1f, 19f, 19f, false, true, -19f, 1f, moveToStart = false)
                            c1 = tp(-19f, -8f, fx, fy, 1f); c2p = tp(-13f, -15f, fx, fy, 1f); q = tp(-8f, -21f, fx, fy, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(-5f, -14f, fx, fy, 1f); c2p = tp(-1f, -10f, fx, fy, 1f); q = tp(4f, -8f, fx, fy, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(1f, -16f, fx, fy, 1f); c2p = tp(0f, -24f, fx, fy, 1f); q = tp(2f, -30f, fx, fy, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            close()
                        }
                        fillPath(inner, C("#f7d774"))
                        fillPath(polyPath(listOf(-40f to 46f, 40f to 46f, 28f to 74f, -28f to 74f), fx, fy, 1f), C("#8a4b21"))
                        fillPath(polyPath(listOf(-14f to 74f, -8f to 112f, 8f to 112f, 14f to 74f), fx, fy, 1f), C("#6b3a17"))
                        // 旗：M196 150 C232 128 262 134 300 116 L300 156 C262 174 232 168 196 188Z
                        val flag = Path().apply {
                            moveTo(X(196f), Y(150f))
                            var c1 = X(232f) to Y(128f); var c2p = X(262f) to Y(134f); var q = X(300f) to Y(116f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            lineTo(X(300f), Y(156f))
                            c1 = X(262f) to Y(174f); c2p = X(232f) to Y(168f); q = X(196f) to Y(188f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            close()
                        }
                        fillPath(flag, C("#d92323"), 0.9f)
                        spark(66f, 58f, 1f, C("#f59e0b"))
                        spark(104f, 34f, 0.75f, C("#f2c14e"))
                    }
                    // 20 children 儿童节
                    "children" -> {
                        // 彩虹：4 条半圆弧，圆心 (170,196)
                        for ((rx, col, op) in listOf(Triple(150f, "#e63946", 0.75f), Triple(130f, "#f59e0b", 0.75f), Triple(110f, "#2e9e5b", 0.7f), Triple(90f, "#38b6d9", 0.7f))) {
                            val arc = Path().apply {
                                var q = tp(170f - rx, 196f, 0f, 0f, 1f); moveTo(q.first, q.second)
                                appendArc(this, 0f, 0f, 1f, 170f - rx, 196f, rx, rx, false, true, 170f + rx, 196f, moveToStart = false)
                            }
                            strokePath(arc, C(col), 13f * sx, op)
                        }
                        // 风车 T(120,104)：叶 4 色（4 个三角叶）
                        val wx = 120f; val wy = 104f
                        val bladeCols = listOf("#e63946", "#f59e0b", "#38b6d9", "#7c3aed")
                        for (i in 0 until 4) {
                            val ang = Math.toRadians((i * 90 + 45).toDouble())
                            val a1 = ang - Math.toRadians(25.0); val a2 = ang + Math.toRadians(25.0)
                            val p1 = (cos(a1) * 42).toFloat() to (sin(a1) * 42).toFloat()
                            val p2 = (cos(a2) * 42).toFloat() to (sin(a2) * 42).toFloat()
                            fillPath(polyPath(listOf(0f to 0f, p1, p2), wx, wy, 1f), C(bladeCols[i]))
                        }
                        circle(white, 10f * sx, tp(0f, 0f, wx, wy, 1f))
                        circleStroke(C("#f2c14e"), 10f * sx, tp(0f, 0f, wx, wy, 1f), 4f * sx)
                        line(C("#8a6d3b"), tp(4f, 8f, wx, wy, 1f), tp(34f, 104f, wx, wy, 1f), 5f * sx)
                        // 风筝 T(246,78)
                        val kx = 246f; val ky = 78f
                        fillPath(polyPath(listOf(0f to -42f, 34f to 0f, 0f to 52f, -34f to 0f), kx, ky, 1f), C("#ec4899"))
                        fillPath(polyPath(listOf(0f to -42f, 34f to 0f, 0f to 0f), kx, ky, 1f), C("#f9a8c9"))
                        fillPath(polyPath(listOf(-34f to 0f, 0f to 52f, 0f to 0f), kx, ky, 1f), C("#f472b6"))
                        val ktail = Path().apply {
                            var q = tp(0f, 52f, kx, ky, 1f); moveTo(q.first, q.second)
                            var c1 = tp(-8f, 74f, kx, ky, 1f); var c2p = tp(10f, 84f, kx, ky, 1f); q = tp(0f, 104f, kx, ky, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                        }
                        strokePath(ktail, C("#8a6d3b"), 3.4f * sx)
                        circle(C("#f59e0b"), 4f * sx, tp(0f, 66f, kx, ky, 1f))
                        circle(C("#38b6d9"), 4f * sx, tp(-2f, 84f, kx, ky, 1f))
                        circle(C("#2e9e5b"), 4f * sx, tp(2f, 100f, kx, ky, 1f))
                        // 气球两只（结 r4）
                        for ((bx, by, bc) in listOf(Triple(52f, 66f, "#38b6d9"), Triple(300f, 168f, "#f59e0b"))) {
                            fillPath(gEllipse(bx, by, 1f, 0f, 0f, 24f, 30f), C(bc))
                            fillPath(gEllipse(bx, by, 1f, -8f, -12f, 8f, 13f), white, 0.45f)
                            fillPath(polyPath(listOf(-6f to 30f, 6f to 30f, 0f to 40f), bx, by, 1f), C(bc))
                            val bs = Path().apply {
                                var q = tp(0f, 40f, bx, by, 1f); moveTo(q.first, q.second)
                                var c1 = tp(-6f, 54f, bx, by, 1f); var c2p = tp(6f, 60f, bx, by, 1f); q = tp(0f, 74f, bx, by, 1f)
                                cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            }
                            strokePath(bs, C("#8a6d3b"), 2.8f * sx)
                        }
                        cloudShape(170f, 208f, 1.05f, white)
                    }
                    // 21 party 建党节
                    "party" -> {
                        circle(C("#f59e0b"), 34f * sx, X(286f) to Y(54f), 0.8f)
                        circle(C("#f59e0b"), 50f * sx, X(286f) to Y(54f), 0.18f)
                        flagShape(146f, 112f, 1.18f, a, b)
                        // 地：M0 216 Q90 188 180 206 T340 202
                        val ground = Path().apply {
                            moveTo(X(0f), Y(216f))
                            quadTo(X(90f), Y(188f), X(180f), Y(206f))
                            quadTo(X(270f), Y(224f), X(340f), Y(202f))
                            lineTo(X(340f), Y(230f)); lineTo(X(0f), Y(230f))
                            close()
                        }
                        fillPath(ground, C("#b91c1c"), 0.28f)
                        spark(252f, 140f, 1f, C("#f2c14e"))
                        spark(60f, 196f, 0.8f, C("#f2c14e"))
                        dots(listOf(238f to 96f, 300f to 150f, 44f to 44f), C("#f2c14e"), 3.2f)
                    }
                    // 22 army 建军节
                    "army" -> {
                        // 盾 T(158,112)
                        val sx2 = 158f; val sy2 = 112f
                        val outer = Path().apply {
                            var q = tp(0f, -86f, sx2, sy2, 1f); moveTo(q.first, q.second)
                            q = tp(66f, -58f, sx2, sy2, 1f); lineTo(q.first, q.second)
                            q = tp(66f, 8f, sx2, sy2, 1f); lineTo(q.first, q.second)
                            var c1 = tp(66f, 52f, sx2, sy2, 1f); var c2p = tp(38f, 82f, sx2, sy2, 1f); q = tp(0f, 98f, sx2, sy2, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(-38f, 82f, sx2, sy2, 1f); c2p = tp(-66f, 52f, sx2, sy2, 1f); q = tp(-66f, 8f, sx2, sy2, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            q = tp(-66f, -58f, sx2, sy2, 1f); lineTo(q.first, q.second)
                            close()
                        }
                        fillPath(outer, C("#4c6444"))
                        val inner = Path().apply {
                            var q = tp(0f, -72f, sx2, sy2, 1f); moveTo(q.first, q.second)
                            q = tp(52f, -50f, sx2, sy2, 1f); lineTo(q.first, q.second)
                            q = tp(52f, 6f, sx2, sy2, 1f); lineTo(q.first, q.second)
                            var c1 = tp(52f, 42f, sx2, sy2, 1f); var c2p = tp(30f, 66f, sx2, sy2, 1f); q = tp(0f, 80f, sx2, sy2, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(-30f, 66f, sx2, sy2, 1f); c2p = tp(-52f, 42f, sx2, sy2, 1f); q = tp(-52f, 6f, sx2, sy2, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            q = tp(-52f, -50f, sx2, sy2, 1f); lineTo(q.first, q.second)
                            close()
                        }
                        fillPath(inner, C("#5d7a52"))
                        // 星：M0-48 L13-16 L47-14 L20 7 L29 40 L0 20 L-29 40 L-20 7 L-47-14 L-13-16Z
                        val star = polyPath(listOf(0f to -48f, 13f to -16f, 47f to -14f, 20f to 7f, 29f to 40f, 0f to 20f, -29f to 40f, -20f to 7f, -47f to -14f, -13f to -16f), sx2, sy2, 1f)
                        fillPath(star, C("#d92323"))
                        strokePath(star, C("#f2c14e"), 3f * sx)
                        // 橄榄枝 x64/256 T(x,168)
                        for ((ox, sgn) in listOf(64f to -1f, 256f to 1f)) {
                            val stem = Path().apply {
                                var q = tp(0f, 52f, ox, 168f, 1f); moveTo(q.first, q.second)
                                var c1 = tp(sgn * 14f, 16f, ox, 168f, 1f); var c2p = tp(sgn * 10f, -28f, ox, 168f, 1f); q = tp(0f, -62f, ox, 168f, 1f)
                                cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            }
                            strokePath(stem, C("#4a7c59"), 4.4f * sx)
                            for (dy in listOf(-44f, -22f, 0f, 22f)) {
                                fillPath(gEllipse(ox, 168f, 1f, sgn * 13f, dy, 17f, 7.4f, sgn * 34f), C("#6aa87c"))
                            }
                        }
                        spark(272f, 48f, 1f, C("#c8b06a"))
                        spark(56f, 56f, 0.8f, C("#c8b06a"))
                    }
                    // 23 teacher 教师节
                    "teacher" -> {
                        // 书 T(158,138)
                        val bx = 158f; val by = 138f
                        val cover = Path().apply {
                            var q = tp(0f, -46f, bx, by, 1f); moveTo(q.first, q.second)
                            var c1 = tp(-34f, -66f, bx, by, 1f); var c2p = tp(-78f, -70f, bx, by, 1f); q = tp(-112f, -60f, bx, by, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            q = tp(-112f, 44f, bx, by, 1f); lineTo(q.first, q.second)
                            c1 = tp(-78f, 34f, bx, by, 1f); c2p = tp(-34f, 38f, bx, by, 1f); q = tp(0f, 58f, bx, by, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(34f, 38f, bx, by, 1f); c2p = tp(78f, 34f, bx, by, 1f); q = tp(112f, 44f, bx, by, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            q = tp(112f, -60f, bx, by, 1f); lineTo(q.first, q.second)
                            c1 = tp(78f, -70f, bx, by, 1f); c2p = tp(34f, -66f, bx, by, 1f); q = tp(0f, -46f, bx, by, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            close()
                        }
                        fillPath(cover, C("#fffaf0"))
                        strokePath(cover, C("#b98d4f"), 4f * sx)
                        line(C("#b98d4f"), tp(0f, -46f, bx, by, 1f), tp(0f, 58f, bx, by, 1f), 3.4f * sx)
                        // 行线 dy -34,-14,6,26
                        for (dy in listOf(-34f, -14f, 6f, 26f)) {
                            val left = Path().apply {
                                var q = tp(-94f, dy, bx, by, 1f); moveTo(q.first, q.second)
                                var c1 = tp(-64f, dy - 6f, bx, by, 1f); var c2p = tp(-34f, dy - 4f, bx, by, 1f); q = tp(-14f, dy + 4f, bx, by, 1f)
                                cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            }
                            strokePath(left, C("#c9b896"), 4.4f * sx)
                            val right = Path().apply {
                                var q = tp(14f, dy + 4f, bx, by, 1f); moveTo(q.first, q.second)
                                var c1 = tp(34f, dy - 4f, bx, by, 1f); var c2p = tp(64f, dy - 6f, bx, by, 1f); q = tp(94f, dy, bx, by, 1f)
                                cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            }
                            strokePath(right, C("#c9b896"), 4.4f * sx)
                        }
                        // 苹果 T(262,84)
                        val ax = 262f; val ay = 84f
                        val apple = Path().apply {
                            var q = tp(0f, -16f, ax, ay, 1f); moveTo(q.first, q.second)
                            var c1 = tp(14f, -30f, ax, ay, 1f); var c2p = tp(36f, -24f, ax, ay, 1f); q = tp(40f, -4f, ax, ay, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(44f, 20f, ax, ay, 1f); c2p = tp(26f, 48f, ax, ay, 1f); q = tp(8f, 52f, ax, ay, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(2f, 53f, ax, ay, 1f); c2p = tp(-4f, 53f, ax, ay, 1f); q = tp(-10f, 51f, ax, ay, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(-28f, 46f, ax, ay, 1f); c2p = tp(-44f, 18f, ax, ay, 1f); q = tp(-38f, -6f, ax, ay, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(-34f, -26f, ax, ay, 1f); c2p = tp(-13f, -31f, ax, ay, 1f); q = tp(0f, -16f, ax, ay, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            close()
                        }
                        fillPath(apple, C("#d92323"))
                        val astem = Path().apply {
                            var q = tp(0f, -16f, ax, ay, 1f); moveTo(q.first, q.second)
                            var c1 = tp(2f, -30f, ax, ay, 1f); var c2p = tp(10f, -40f, ax, ay, 1f); q = tp(22f, -44f, ax, ay, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                        }
                        strokePath(astem, C("#6b3a17"), 5f * sx)
                        val aleaf = Path().apply {
                            var q = tp(8f, -34f, ax, ay, 1f); moveTo(q.first, q.second)
                            var c1 = tp(22f, -44f, ax, ay, 1f); var c2p = tp(38f, -42f, ax, ay, 1f); q = tp(46f, -32f, ax, ay, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(36f, -20f, ax, ay, 1f); c2p = tp(18f, -20f, ax, ay, 1f); q = tp(8f, -34f, ax, ay, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            close()
                        }
                        fillPath(aleaf, C("#2e9e5b"))
                        fillPath(gEllipse(ax, ay, 1f, -18f, 2f, 9f, 17f, -14f), white, 0.35f)
                        // 粉笔 T(66,70,1,-28)
                        val px = 66f; val py = 70f; val pdeg = -28f
                        fillPath(rectPath(-9f, -52f, 18f, 76f, px, py, 1f, pdeg), C("#f2c14e"))
                        fillPath(polyPath(listOf(-9f to 24f, 9f to 24f, 0f to 48f), px, py, 1f, pdeg), C("#f2d5a0"))
                        fillPath(polyPath(listOf(-3.6f to 38f, 3.6f to 38f, 0f to 48f), px, py, 1f, pdeg), C("#3a2c1c"))
                        fillPath(rectPath(-9f, -64f, 18f, 12f, px, py, 1f, pdeg), C("#f2a7bb"))
                        carnationShape(296f, 168f, 0.72f, C("#e05a7a"))
                        spark(112f, 44f, 0.8f, C("#c49a5c"))
                    }
                    // 24 national 国庆节
                    "national" -> {
                        firework(52f, 48f, 0.72f, C("#f2c14e"), C("#e63946"))
                        firework(300f, 42f, 0.62f, C("#e63946"), C("#f2c14e"))
                        flagShape(170f, 102f, 1.28f, a, b)
                        // 天安门 T(170,204)
                        val tx = 170f; val ty = 204f
                        fillPath(polyPath(listOf(-118f to 26f, -118f to -2f, 118f to -2f, 118f to 26f), tx, ty, 1f), C("#a8321f"))
                        fillPath(polyPath(listOf(-96f to -2f, -78f to -22f, 78f to -22f, 96f to -2f), tx, ty, 1f), C("#a8321f"))
                        roundRect(C("#a8321f"), tp(-52f, -38f, tx, ty, 1f), 104f * sx, 17f * sy, 3f * sx, 3f * sx)
                        fillPath(polyPath(listOf(-62f to -38f, 0f to -56f, 62f to -38f), tx, ty, 1f), C("#a8321f"))
                        // 拱门 6 个
                        for (dx in listOf(-84f, -48f, -14f, 20f, 54f, 88f)) {
                            val arch = Path().apply {
                                var q = tp(dx, 26f, tx, ty, 1f); moveTo(q.first, q.second)
                                q = tp(dx, 4f, tx, ty, 1f); lineTo(q.first, q.second)
                                appendArc(this, tx, ty, 1f, dx, 4f, 9f, 10f, false, true, dx + 18f, 4f, moveToStart = false)
                                q = tp(dx + 18f, 26f, tx, ty, 1f); lineTo(q.first, q.second)
                                close()
                            }
                            fillPath(arch, C("#fde8e4"))
                        }
                        dots(listOf(36f to 150f, 312f to 146f, 86f to 186f, 262f to 182f), C("#f2c14e"), 3.2f)
                    }

                    // 25 halloween 万圣节
                    "halloween" -> {
                        circle(C("#f7e3b0"), 38f * sx, X(282f) to Y(56f))
                        circle(C("#e8cf96"), 8f * sx, X(268f) to Y(46f))
                        // 蝙蝠两只 ink sw3
                        val bat1 = Path().apply {
                            moveTo(X(52f), Y(66f))
                            quadTo(X(62f), Y(54f), X(74f), Y(62f))
                            quadTo(X(78f), Y(52f), X(88f), Y(54f))
                            quadTo(X(84f), Y(60f), X(86f), Y(66f))
                            quadTo(X(96f), Y(64f), X(100f), Y(72f))
                            quadTo(X(88f), Y(70f), X(80f), Y(78f))
                            quadTo(X(74f), Y(70f), X(64f), Y(70f))
                            quadTo(X(56f), Y(70f), X(52f), Y(66f))
                            close()
                        }
                        strokePath(bat1, ink, 3f * sx, 0.8f)
                        val bat2 = Path().apply {
                            moveTo(X(150f), Y(38f))
                            quadTo(X(158f), Y(28f), X(168f), Y(35f))
                            quadTo(X(171f), Y(27f), X(179f), Y(29f))
                            quadTo(X(176f), Y(34f), X(178f), Y(38f))
                            quadTo(X(186f), Y(37f), X(189f), Y(43f))
                            quadTo(X(179f), Y(42f), X(173f), Y(48f))
                            quadTo(X(168f), Y(42f), X(160f), Y(42f))
                            quadTo(X(154f), Y(42f), X(150f), Y(38f))
                            close()
                        }
                        strokePath(bat2, ink, 3f * sx, 0.8f)
                        // 地：M0 230 V196 Q90 176 180 192 T340 188 V230Z
                        val ground = Path().apply {
                            moveTo(X(0f), Y(230f)); lineTo(X(0f), Y(196f))
                            quadTo(X(90f), Y(176f), X(180f), Y(192f))
                            quadTo(X(270f), Y(208f), X(340f), Y(188f))
                            lineTo(X(340f), Y(230f)); close()
                        }
                        fillPath(ground, C("#4a2c5c"), 0.85f)
                        // 大南瓜 T(150,150)
                        val px = 150f; val py = 150f
                        fillPath(sEllipse(px, py, 76f, 62f), C("#e8590c"))
                        fillPath(sEllipse(px, py, 52f, 62f), C("#f0731f"))
                        fillPath(sEllipse(px, py, 26f, 62f), C("#f5852f"))
                        val stem = Path().apply {
                            var q = tp(-6f, -60f, px, py, 1f); moveTo(q.first, q.second)
                            var c1 = tp(-4f, -76f, px, py, 1f); var c2p = tp(6f, -86f, px, py, 1f); q = tp(20f, -88f, px, py, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            q = tp(24f, -72f, px, py, 1f); lineTo(q.first, q.second)
                            c1 = tp(14f, -70f, px, py, 1f); c2p = tp(8f, -66f, px, py, 1f); q = tp(6f, -56f, px, py, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            close()
                        }
                        fillPath(stem, C("#2e7d4f"))
                        // 眼两三角
                        fillPath(polyPath(listOf(-36f to -20f, -20f to -20f, -28f to -4f), px, py, 1f), C("#3a1c08"))
                        fillPath(polyPath(listOf(20f to -20f, 36f to -20f, 28f to -4f), px, py, 1f), C("#3a1c08"))
                        val mouth = Path().apply {
                            var q = tp(-48f, 22f, px, py, 1f); moveTo(q.first, q.second)
                            for ((lx, ly) in listOf(-30f to 34f, -18f to 20f, -4f to 36f, 10f to 20f, 24f to 34f, 48f to 20f, 36f to 48f, -34f to 48f)) {
                                q = tp(lx, ly, px, py, 1f); lineTo(q.first, q.second)
                            }
                            close()
                        }
                        fillPath(mouth, C("#3a1c08"))
                        circle(C("#f7d774"), 5f * sx, tp(-28f, -14f, px, py, 1f))
                        circle(C("#f7d774"), 5f * sx, tp(28f, -14f, px, py, 1f))
                        // 中南瓜 T(272,176,.62)
                        val mx2 = 272f; val my2 = 176f; val ms = 0.62f
                        fillPath(gEllipse(mx2, my2, ms, 0f, 0f, 58f, 48f), C("#d96c06"))
                        val stem2 = Path().apply {
                            var q = tp(-6f, -60f, mx2, my2, ms); moveTo(q.first, q.second)
                            var c1 = tp(-4f, -76f, mx2, my2, ms); var c2p = tp(6f, -86f, mx2, my2, ms); q = tp(20f, -88f, mx2, my2, ms)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            q = tp(24f, -72f, mx2, my2, ms); lineTo(q.first, q.second)
                            c1 = tp(14f, -70f, mx2, my2, ms); c2p = tp(8f, -66f, mx2, my2, ms); q = tp(6f, -56f, mx2, my2, ms)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            close()
                        }
                        fillPath(stem2, C("#2e7d4f"))
                        fillPath(polyPath(listOf(-36f to -20f, -20f to -20f, -28f to -4f), mx2, my2, ms), C("#3a1c08"))
                        fillPath(polyPath(listOf(20f to -20f, 36f to -20f, 28f to -4f), mx2, my2, ms), C("#3a1c08"))
                        val mouth2 = Path().apply {
                            var q = tp(-34f, 18f, mx2, my2, ms); moveTo(q.first, q.second)
                            for ((lx, ly) in listOf(-16f to 28f, 0f to 16f, 16f to 28f, 34f to 18f, 24f to 38f, -24f to 38f)) {
                                q = tp(lx, ly, mx2, my2, ms); lineTo(q.first, q.second)
                            }
                            close()
                        }
                        fillPath(mouth2, C("#3a1c08"))
                        // 小南瓜 T(52,188,.5)
                        val sx3 = 52f; val sy3 = 188f; val ss = 0.5f
                        fillPath(gEllipse(sx3, sy3, ss, 0f, 0f, 58f, 48f), C("#e8590c"))
                        circle(C("#3a1c08"), 8f * ss * sx, tp(-18f, -8f, sx3, sy3, ss))
                        circle(C("#3a1c08"), 8f * ss * sx, tp(18f, -8f, sx3, sy3, ss))
                        val mouth3 = Path().apply {
                            var q = tp(-26f, 20f, sx3, sy3, ss); moveTo(q.first, q.second)
                            val qc = tp(0f, 38f, sx3, sy3, ss); q = tp(26f, 20f, sx3, sy3, ss)
                            quadTo(qc.first, qc.second, q.first, q.second)
                        }
                        strokePath(mouth3, C("#3a1c08"), 7f * ss * sx)
                        spark(96f, 52f, 0.75f, C("#f2c14e"))
                    }
                    // 26 christmaseve 平安夜
                    "christmaseve" -> {
                        snowflake(52f, 52f, 0.85f, C("#a8c8e0"))
                        snowflake(298f, 48f, 0.75f, C("#a8c8e0"))
                        snowflake(250f, 118f, 0.55f, C("#c4d9e8"), 0.8f)
                        // 苹果 T(146,122)
                        val ax = 146f; val ay = 122f
                        circle(C("#d92323"), 76f * sx, tp(0f, 0f, ax, ay, 1f), 0.14f)
                        val abody = Path().apply {
                            var q = tp(0f, -38f, ax, ay, 1f); moveTo(q.first, q.second)
                            var c1 = tp(26f, -62f, ax, ay, 1f); var c2p = tp(66f, -52f, ax, ay, 1f); q = tp(74f, -14f, ax, ay, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(82f, 30f, ax, ay, 1f); c2p = tp(48f, 80f, ax, ay, 1f); q = tp(14f, 86f, ax, ay, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(4f, 88f, ax, ay, 1f); c2p = tp(-6f, 88f, ax, ay, 1f); q = tp(-16f, 85f, ax, ay, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(-50f, 78f, ax, ay, 1f); c2p = tp(-82f, 28f, ax, ay, 1f); q = tp(-72f, -16f, ax, ay, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(-64f, -54f, ax, ay, 1f); c2p = tp(-25f, -63f, ax, ay, 1f); q = tp(0f, -38f, ax, ay, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            close()
                        }
                        fillPath(abody, C("#d92323"))
                        fillPath(gEllipse(ax, ay, 1f, -34f, -8f, 16f, 30f, -16f), white, 0.32f)
                        val astem = Path().apply {
                            var q = tp(0f, -38f, ax, ay, 1f); moveTo(q.first, q.second)
                            var c1 = tp(2f, -56f, ax, ay, 1f); var c2p = tp(12f, -68f, ax, ay, 1f); q = tp(28f, -74f, ax, ay, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                        }
                        strokePath(astem, C("#6b3a17"), 7f * sx)
                        val aleaf = Path().apply {
                            var q = tp(12f, -62f, ax, ay, 1f); moveTo(q.first, q.second)
                            var c1 = tp(32f, -78f, ax, ay, 1f); var c2p = tp(56f, -76f, ax, ay, 1f); q = tp(68f, -60f, ax, ay, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(52f, -44f, ax, ay, 1f); c2p = tp(26f, -46f, ax, ay, 1f); q = tp(12f, -62f, ax, ay, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            close()
                        }
                        fillPath(aleaf, C("#1e7a46"))
                        // 金带（按描边画）
                        val band = Path().apply {
                            var q = tp(0f, -30f, ax, ay, 1f); moveTo(q.first, q.second)
                            var c1 = tp(-26f, -48f, ax, ay, 1f); var c2p = tp(-48f, -40f, ax, ay, 1f); q = tp(-52f, -24f, ax, ay, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(-40f, -8f, ax, ay, 1f); c2p = tp(-14f, -12f, ax, ay, 1f); q = tp(0f, -30f, ax, ay, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(14f, -12f, ax, ay, 1f); c2p = tp(40f, -8f, ax, ay, 1f); q = tp(52f, -24f, ax, ay, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(48f, -40f, ax, ay, 1f); c2p = tp(26f, -48f, ax, ay, 1f); q = tp(0f, -30f, ax, ay, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            close()
                        }
                        strokePath(band, C("#f2c14e"), 7f * sx)
                        circle(C("#f2c14e"), 9f * sx, tp(0f, -24f, ax, ay, 1f))
                        // 铃铛 T(268,168)
                        val bx = 268f; val by = 168f
                        val bell = Path().apply {
                            var q = tp(-26f, 34f, bx, by, 1f); moveTo(q.first, q.second)
                            q = tp(-26f, -6f, bx, by, 1f); lineTo(q.first, q.second)
                            appendArc(this, bx, by, 1f, -26f, -6f, 26f, 26f, false, true, 26f, -6f, moveToStart = false)
                            q = tp(26f, 34f, bx, by, 1f); lineTo(q.first, q.second)
                            q = tp(36f, 50f, bx, by, 1f); lineTo(q.first, q.second)
                            q = tp(-36f, 50f, bx, by, 1f); lineTo(q.first, q.second)
                            close()
                        }
                        fillPath(bell, C("#f2c14e"))
                        circle(C("#d9a441"), 10f * sx, tp(0f, 62f, bx, by, 1f))
                        val barc = Path().apply {
                            var q = tp(-14f, -24f, bx, by, 1f); moveTo(q.first, q.second)
                            appendArc(this, bx, by, 1f, -14f, -24f, 14f, 14f, false, true, 14f, -24f, moveToStart = false)
                        }
                        strokePath(barc, C("#d9a441"), 6f * sx)
                        line(C("#c98a1e"), tp(-36f, 50f, bx, by, 1f), tp(36f, 50f, bx, by, 1f), 5f * sx)
                        // 蜡烛 T(56,176)
                        val cx = 56f; val cy = 176f
                        roundRect(C("#fff7ea"), tp(-15f, -24f, cx, cy, 1f), 30f * sx, 58f * sy, 5f * sx, 5f * sx)
                        roundRect(C("#e8d9b8"), tp(-15f, -24f, cx, cy, 1f), 30f * sx, 58f * sy, 5f * sx, 5f * sx, strokeW = 2.5f * sx)
                        line(C("#6b3a17"), tp(0f, -24f, cx, cy, 1f), tp(0f, -34f, cx, cy, 1f), 3.4f * sx)
                        val flame = Path().apply {
                            var q = tp(0f, -62f, cx, cy, 1f); moveTo(q.first, q.second)
                            var c1 = tp(10f, -48f, cx, cy, 1f); var c2p = tp(12f, -40f, cx, cy, 1f); q = tp(0f, -32f, cx, cy, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            c1 = tp(-12f, -40f, cx, cy, 1f); c2p = tp(-10f, -48f, cx, cy, 1f); q = tp(0f, -62f, cx, cy, 1f)
                            cubicTo(c1.first, c1.second, c2p.first, c2p.second, q.first, q.second)
                            close()
                        }
                        fillPath(flame, C("#f59e0b"))
                        circle(C("#f2c14e"), 20f * sx, tp(0f, -46f, cx, cy, 1f), 0.3f)
                        // 雪地：M0 224 Q90 206 180 218 T340 214 V230 H0Z
                        val snow = Path().apply {
                            moveTo(X(0f), Y(224f))
                            quadTo(X(90f), Y(206f), X(180f), Y(218f))
                            quadTo(X(270f), Y(230f), X(340f), Y(214f))
                            lineTo(X(340f), Y(230f)); lineTo(X(0f), Y(230f))
                            close()
                        }
                        fillPath(snow, white, 0.85f)
                    }
                    // 27 christmas 圣诞节
                    "christmas" -> {
                        snowflake(48f, 48f, 0.9f, C("#a8c8e0"))
                        snowflake(298f, 44f, 0.8f, C("#a8c8e0"))
                        snowflake(84f, 122f, 0.58f, C("#c4d9e8"), 0.85f)
                        snowflake(268f, 116f, 0.58f, C("#c4d9e8"), 0.85f)
                        pineTree(170f, 122f, 1.28f, a)
                        giftShape(72f, 192f, 0.92f, C("#c62f1d"))
                        giftShape(272f, 196f, 0.82f, C("#1e7a46"), C("#e63946"))
                        giftShape(170f, 208f, 0.66f, C("#d9a441"), C("#c62f1d"))
                        // 雪地：M0 226 Q90 210 180 220 T340 218 V230 H0Z
                        val snow = Path().apply {
                            moveTo(X(0f), Y(226f))
                            quadTo(X(90f), Y(210f), X(180f), Y(220f))
                            quadTo(X(270f), Y(230f), X(340f), Y(218f))
                            lineTo(X(340f), Y(230f)); lineTo(X(0f), Y(230f))
                            close()
                        }
                        fillPath(snow, white, 0.9f)
                        dots(listOf(120f to 40f, 226f to 34f, 36f to 176f, 312f to 164f), C("#a8c8e0"), 3f)
                    }
                    // 28 newyearseve 跨年
                    "newyearseve" -> {
                        firework(60f, 56f, 0.85f, C("#a5b4fc"), C("#f2c14e"))
                        firework(290f, 62f, 0.8f, C("#ec4899"), C("#a5b4fc"))
                        // 钟 T(170,122)
                        val cx = 170f; val cy = 122f
                        circle(white, 80f * sx, tp(0f, 0f, cx, cy, 1f))
                        circleStroke(C("#e3b341"), 80f * sx, tp(0f, 0f, cx, cy, 1f), 8f * sx)
                        // 12 刻度（按圆点排布）
                        for (i in 0 until 12) {
                            val ang = Math.PI * i / 6.0
                            val dx = cos(ang).toFloat(); val dy = sin(ang).toFloat()
                            val r = if (i % 3 == 0) 5f else 3f
                            circle(C("#4f46e5"), r * sx, tp(dx * 64f, dy * 64f, cx, cy, 1f))
                        }
                        line(ink, tp(0f, 0f, cx, cy, 1f), tp(-6f, -54f, cx, cy, 1f), 8f * sx)
                        line(C("#e11d63"), tp(0f, 0f, cx, cy, 1f), tp(34f, -38f, cx, cy, 1f), 6f * sx)
                        circle(C("#e3b341"), 9f * sx, tp(0f, 0f, cx, cy, 1f))
                        txt("12", cx, cy - 88f, 21f, C("#e3b341"))
                        // 彩纸 6 张
                        val confetti = listOf(
                            Triple(44f, 150f, "#ec4899"), Triple(72f, 190f, "#38b6d9"), Triple(276f, 158f, "#f2c14e"),
                            Triple(304f, 196f, "#a5b4fc"), Triple(104f, 36f, "#f59e0b"), Triple(240f, 30f, "#ec4899"),
                        )
                        confetti.forEachIndexed { i, cc ->
                            fillPath(rectPath(-4.5f, -9f, 9f, 18f, cc.first, cc.second, 1f, (i * 41).toFloat()), C(cc.third))
                        }
                        spark(170f, 24f, 0.85f, C("#f2c14e"))
                    }
                    // 29 mother 母亲节
                    "mother" -> {
                        circle(C("#f2a7bb"), 82f * sx, X(170f) to Y(104f), 0.26f)
                        heartShape(170f, 66f, 0.85f, C("#e05a7a"), 0.85f)
                        carnationShape(102f, 112f, 1.18f, C("#f28bab"))
                        carnationShape(170f, 94f, 1.38f, C("#e05a7a"))
                        carnationShape(240f, 112f, 1.18f, C("#f7b8c9"))
                        // 纸
                        fillPath(polyPath(listOf(98f to 204f, 170f to 172f, 244f to 204f, 228f to 228f, 114f to 228f), 0f, 0f, 1f), C("#fbdde6"), 0.9f)
                        val knot = Path().apply {
                            moveTo(X(146f), Y(196f)); quadTo(X(170f), Y(182f), X(194f), Y(196f))
                        }
                        strokePath(knot, C("#e05a7a"), 5f * sx)
                        spark(58f, 62f, 0.85f, C("#f2c14e"))
                        spark(290f, 70f, 0.75f, C("#f2a7bb"))
                        dots(listOf(44f to 130f, 304f to 138f, 84f to 36f, 262f to 32f), C("#f2a7bb"), 3.4f)
                    }
                    // 30 father 父亲节
                    "father" -> {
                        circle(b, 82f * sx, X(170f) to Y(106f), 0.22f)
                        // 衬衫 T(170,118)
                        val sx2 = 170f; val sy2 = 118f
                        val shirt = Path().apply {
                            var q = tp(-84f, -58f, sx2, sy2, 1f); moveTo(q.first, q.second)
                            q = tp(-30f, -84f, sx2, sy2, 1f); lineTo(q.first, q.second)
                            q = tp(0f, -52f, sx2, sy2, 1f); lineTo(q.first, q.second)
                            q = tp(30f, -84f, sx2, sy2, 1f); lineTo(q.first, q.second)
                            q = tp(84f, -58f, sx2, sy2, 1f); lineTo(q.first, q.second)
                            q = tp(104f, 20f, sx2, sy2, 1f); lineTo(q.first, q.second)
                            q = tp(72f, 30f, sx2, sy2, 1f); lineTo(q.first, q.second)
                            q = tp(72f, 92f, sx2, sy2, 1f); lineTo(q.first, q.second)
                            q = tp(-72f, 92f, sx2, sy2, 1f); lineTo(q.first, q.second)
                            q = tp(-72f, 30f, sx2, sy2, 1f); lineTo(q.first, q.second)
                            q = tp(-104f, 20f, sx2, sy2, 1f); lineTo(q.first, q.second)
                            close()
                        }
                        fillPath(shirt, C("#dcebf7"))
                        strokePath(shirt, C("#2f5d8a"), 4f * sx)
                        fillPath(polyPath(listOf(-30f to -84f, 0f to -52f, 30f to -84f, 16f to -38f, -16f to -38f), sx2, sy2, 1f), white)
                        fillPath(polyPath(listOf(-13f to -44f, 13f to -44f, 8f to -18f, -8f to -18f), sx2, sy2, 1f), C("#b45309"))
                        fillPath(polyPath(listOf(-10f to -18f, 10f to -18f, 17f to 52f, 0f to 76f, -17f to 52f), sx2, sy2, 1f), C("#c2410c"))
                        line(C("#f2c14e"), tp(-12f, 6f, sx2, sy2, 1f), tp(13f, 6f, sx2, sy2, 1f), 5f * sx)
                        line(C("#f2c14e"), tp(-14f, 30f, sx2, sy2, 1f), tp(15f, 30f, sx2, sy2, 1f), 5f * sx)
                        circle(C("#2f5d8a"), 5f * sx, tp(-38f, 34f, sx2, sy2, 1f))
                        circle(C("#2f5d8a"), 5f * sx, tp(-38f, 58f, sx2, sy2, 1f))
                        roundRect(C("#2f5d8a"), tp(30f, 26f, sx2, sy2, 1f), 30f * sx, 24f * sy, 3f * sx, 3f * sx, strokeW = 3.4f * sx)
                        // 眼镜 T(66,66) ink sw4 op.75
                        val ex = 66f; val ey = 66f
                        circleStroke(ink, 15f * sx, tp(-17f, 0f, ex, ey, 1f), 4f * sx, 0.75f)
                        circleStroke(ink, 15f * sx, tp(19f, 0f, ex, ey, 1f), 4f * sx, 0.75f)
                        line(ink, tp(-2f, -2f, ex, ey, 1f), tp(4f, -2f, ex, ey, 1f), 4f * sx, 0.75f)
                        line(ink, tp(-32f, -4f, ex, ey, 1f), tp(-46f, -12f, ex, ey, 1f), 4f * sx, 0.75f)
                        line(ink, tp(34f, -4f, ex, ey, 1f), tp(48f, -12f, ex, ey, 1f), 4f * sx, 0.75f)
                        // 胡子：M244 66 q14-12 28 0 q-14 8-28 0Z #5b4632 op.85 translate(6 6)
                        val mus = Path().apply {
                            moveTo(X(250f), Y(72f))
                            quadTo(X(264f), Y(60f), X(278f), Y(72f))
                            quadTo(X(264f), Y(80f), X(250f), Y(72f))
                            close()
                        }
                        fillPath(mus, C("#5b4632"), 0.85f)
                        spark(292f, 130f, 0.8f, C("#e8a317"))
                        spark(50f, 150f, 0.7f, b)
                    }
                    // 31 custom 自定义 / default（上巳节在空间里也没有专属场景，同样走这里）
                    "custom" -> {
                        circle(b, 80f * sx, X(170f) to Y(106f), 0.2f)
                        // 日历 T(170,112)
                        val cx = 170f; val cy = 112f
                        roundRect(white, tp(-64f, -58f, cx, cy, 1f), 128f * sx, 128f * sy, 14f * sx, 14f * sx)
                        roundRect(a, tp(-64f, -58f, cx, cy, 1f), 128f * sx, 128f * sy, 14f * sx, 14f * sx, strokeW = 5f * sx)
                        line(a, tp(-64f, -22f, cx, cy, 1f), tp(64f, -22f, cx, cy, 1f), 5f * sx)
                        rect(a, tp(-38f, -76f, cx, cy, 1f), 12f * sx, 34f * sy)
                        rect(a, tp(26f, -76f, cx, cy, 1f), 12f * sx, 34f * sy)
                        heartShape(cx, cy + 26f, 1.15f, a)
                        spark(62f, 56f, 1f, b)
                        spark(286f, 64f, 0.85f, c3)
                        dots(listOf(44f to 150f, 302f to 156f, 96f to 34f, 248f to 30f), b, 3.4f)
                    }
                }
            }
        }


        /** 实心圆位图（列表行 28dp 圆徽章的底）。 */
        private fun drawCircleBitmap(color: Int, sizePx: Int): Bitmap {
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            c.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color; style = Paint.Style.FILL
            })
            return bmp
        }

        /**
         * 空间原版没有 bg2 字段传给 App：App 的 FestivalTheme 只有 bg/surface。
         * bg2 按空间冬至的实测关系推导（bg #e8f3fa → bg2 #c9e2f2 ≈ 70% bg + 30% accent2），
         * 冬至算出来是 #c8e0ef，与原版 #c9e2f2 只差一点，折中，非原版逐字值。
         */
        private fun blendBg2(bgHex: String, accent2Hex: String): Int {
            val bg = Color.parseColor(bgHex); val a2 = Color.parseColor(accent2Hex)
            fun mix(x: Int, y: Int) = (x * 0.7f + y * 0.3f).toInt()
            return Color.rgb(
                mix(Color.red(bg), Color.red(a2)),
                mix(Color.green(bg), Color.green(a2)),
                mix(Color.blue(bg), Color.blue(a2)),
            )
        }

        /**
         * 空间 Widget.tsx 原版底图：整张卡 160° 线性渐变（bg→bg2）+ 340×230 场景插画
         * 以 preserveAspectRatio meet 居中铺满、30% 透明度叠在上面。位图按小组件实际像素尺寸生成，
         * 最长边封顶 1000px，省内存。场景位图用已有的 drawSceneBitmap（android.graphics 写法）。
         */
        private fun drawWidgetBackground(theme: FestivalTheme, scene: String, widthPx: Int, heightPx: Int): Bitmap {
            val scaleCap = 1000f / maxOf(widthPx, heightPx).toFloat()
            val w = if (scaleCap < 1f) (widthPx * scaleCap).toInt() else widthPx
            val h = if (scaleCap < 1f) (heightPx * scaleCap).toInt() else heightPx
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            // 160°：CSS 角度，方向向量 (sin160°, -cos160°) = (0.342, 0.940)，基本朝下、略偏左
            val diag = kotlin.math.sqrt((w * w + h * h).toFloat())
            val dx = 0.342f * diag / 2f; val dy = 0.940f * diag / 2f
            val grad = LinearGradient(
                w / 2f - dx, h / 2f - dy, w / 2f + dx, h / 2f + dy,
                Color.parseColor(theme.bg), blendBg2(theme.bg, theme.accent2), Shader.TileMode.CLAMP,
            )
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { shader = grad })
            val sceneBmp = drawSceneBitmap(
                scene, Color.parseColor(theme.accent), Color.parseColor(theme.accent2),
                Color.parseColor(theme.accent3), 340, 230,
            )
            val fit = minOf(w / 340f, h / 230f)
            val dw = 340f * fit; val dh = 230f * fit
            c.drawBitmap(
                sceneBmp, null,
                RectF((w - dw) / 2f, (h - dh) / 2f, (w + dw) / 2f, (h + dh) / 2f),
                Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = 77 }, // 30% 透明度
            )
            return bmp
        }

        /** 小组件实际像素尺寸（AppWidget 选项里的 min/max，dp→px；拿不到时用 fallback）。 */
        private fun widgetSizePx(context: Context, manager: AppWidgetManager, appWidgetId: Int, fallbackWdp: Int, fallbackHdp: Int): Pair<Int, Int> {
            val density = context.resources.displayMetrics.density
            val opts = manager.getAppWidgetOptions(appWidgetId)
            val wDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0).takeIf { it > 0 }
                ?: opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0).takeIf { it > 0 }
                ?: fallbackWdp
            val hDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0).takeIf { it > 0 }
                ?: opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0).takeIf { it > 0 }
                ?: fallbackHdp
            return (wDp * density).toInt().coerceAtLeast(1) to (hDp * density).toInt().coerceAtLeast(1)
        }

        /** 天数块：>1 天显示 60sp 数字 +“天后”；0 天“就是今天”、1 天“明天”，30sp accent 色，不显示“天后”。 */
        private fun setDaysText(views: RemoteViews, daysId: Int, unitId: Int, days: Long, accentInt: Int) {
            if (days <= 1L) {
                views.setTextViewText(daysId, if (days == 0L) "就是今天" else "明天")
                views.setTextViewTextSize(daysId, TypedValue.COMPLEX_UNIT_SP, 32f)
                views.setTextColor(daysId, accentInt)
                views.setViewVisibility(unitId, View.GONE)
            } else {
                views.setTextViewText(daysId, days.toString())
                views.setTextViewTextSize(daysId, TypedValue.COMPLEX_UNIT_SP, 60f)
                views.setTextColor(daysId, TEXT_COLOR)
                views.setViewVisibility(unitId, View.VISIBLE)
            }
        }

        /**
         * 实时倒计时一行：天数 + 时分秒（“还有 10 天 15:07:xx”）。
         * 时分秒是桌面自带的 Chronometer，每秒自己走一格，不用唤醒 APP、不耗电；
         * 它走到今晚 0 点归零，午夜 0:00:30 的每天闹钟刷新时天数减一、时分秒重新对时。
         * 天数按日期差算（和 APP 列表/空间一致）；就是今天时显示“今天还剩 HH:MM:SS”。
         */
        private fun setLiveClock(views: RemoteViews, accentInt: Int, days: Long) {
            val now = LocalDateTime.now()
            val millisLeft = Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay()).toMillis()
            val base = SystemClock.elapsedRealtime() + millisLeft
            views.setViewVisibility(R.id.widget_live_clock_row, View.VISIBLE)
            views.setTextViewText(
                R.id.widget_live_clock_label,
                if (days <= 0L) "今天还剩" else "还有 $days 天",
            )
            views.setTextColor(R.id.widget_live_clock, accentInt)
            views.setChronometer(R.id.widget_live_clock, base, "%s", true)
            views.setChronometerCountDown(R.id.widget_live_clock, true)
        }

        /** 填一行：28dp 圆徽章（该节日浅色 accent2）+ 16dp 白色线条图标（线宽 2.1dp）+ 名 + M月D日 + 右对齐天数。 */
        private fun fillRow(views: RemoteViews, ids: IntArray, row: Row, today: LocalDate, density: Float) {
            views.setViewVisibility(ids[0], View.VISIBLE)
            views.setImageViewBitmap(ids[1], drawCircleBitmap(Color.parseColor(row.theme.accent2), (28 * density).toInt()))
            views.setImageViewBitmap(ids[2], drawMotifBitmap(motifFor(row.name), Color.WHITE, (16 * density).toInt(), 2.1f * density))
            views.setTextViewText(ids[3], row.name)
            views.setTextColor(ids[3], Color.parseColor(row.theme.accent))
            views.setTextViewText(ids[4], row.date.format(MD_FMT))
            val days = ChronoUnit.DAYS.between(today, row.date)
            views.setTextViewText(ids[5], when (days) {
                0L -> "今天"
                1L -> "明天"
                else -> "$days 天后"
            })
        }

        private data class Row(
            val key: String,
            val name: String,
            val date: LocalDate,
            val theme: FestivalTheme,
            val category: String,
            val sub: String,
        )

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, CountdownWidgetProvider::class.java))
            if (ids.isNotEmpty()) updateWidgets(context, manager, ids)
        }

        fun updateWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
            ids.forEach { updateWidget(context, manager, it) }
        }

        fun updateWidget(context: Context, appWidgetId: Int) {
            updateWidget(context, AppWidgetManager.getInstance(context), appWidgetId)
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val today = LocalDate.now()
            val config = WidgetConfigStore.loadOrLastUsed(context, appWidgetId)
            val store = Store(context)
            val pins = store.loadPins()
            val density = context.resources.displayMetrics.density

            val rows = mutableListOf<Row>()
            upcomingFestivals(today).forEach { upcoming ->
                rows += Row(
                    key = upcoming.festival.key,
                    name = upcoming.festival.name,
                    date = upcoming.date,
                    theme = upcoming.festival.theme,
                    category = upcoming.festival.category.label,
                    sub = upcoming.festival.sub,
                )
            }
            store.loadCustoms().forEach { custom ->
                val date = custom.nextDate(today)
                if (!custom.isPast(today)) {
                    rows += Row("custom-${custom.id}", custom.name, date, themeFor(custom.name), "自定义", "")
                }
            }
            rows.sortBy { it.date }

            val selected = rows.firstOrNull { it.key == config.targetKey }
            val hero = when (config.style) {
                STYLE_SPECIFIC -> selected ?: rows.firstOrNull()
                else -> rows.firstOrNull { it.key in pins } ?: rows.firstOrNull()
            }

            val openApp = PendingIntent.getActivity(
                context,
                appWidgetId,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            // 清单样式：主题卡底图 + 徽章行（置顶优先，去重，最多 4 行）
            if (config.style == STYLE_LIST) {
                val views = RemoteViews(context.packageName, R.layout.widget_countdown_list)
                val firstTheme = hero?.theme ?: themeFor("节日")
                val (bw, bh) = widgetSizePx(context, manager, appWidgetId, 360, 360)
                views.setImageViewBitmap(
                    R.id.widget_bg,
                    drawWidgetBackground(firstTheme, hero?.let { sceneFor(it.name) } ?: "custom", bw, bh),
                )
                val list = (rows.filter { it.key in pins } + rows.filter { it.key !in pins })
                    .distinctBy { it.key }.take(4)
                ROW_IDS.forEachIndexed { index, ids ->
                    val row = list.getOrNull(index)
                    if (row == null) views.setViewVisibility(ids[0], View.GONE)
                    else fillRow(views, ids, row, today, density)
                }
                views.setOnClickPendingIntent(R.id.widget_root, openApp)
                manager.updateAppWidget(appWidgetId, views)
                return
            }

            // 中尺寸：左右分栏，主题卡底图
            if (config.style == STYLE_COMPACT) {
                val views = RemoteViews(context.packageName, R.layout.widget_countdown_compact)
                if (hero == null) {
                    val (bw, bh) = widgetSizePx(context, manager, appWidgetId, 360, 168)
                    views.setImageViewBitmap(R.id.widget_bg, drawWidgetBackground(themeFor("节日"), "custom", bw, bh))
                    views.setTextViewText(R.id.widget_title, "节日倒计时")
                    views.setTextViewText(R.id.widget_name, "暂无倒计时")
                    views.setTextViewTextSize(R.id.widget_name, TypedValue.COMPLEX_UNIT_SP, 16f)
                    views.setTextColor(R.id.widget_name, DIM_COLOR)
                    views.setViewVisibility(R.id.widget_motif, View.GONE)
                    views.setViewVisibility(R.id.widget_days_block, View.GONE)
                    views.setViewVisibility(R.id.widget_live_clock_row, View.GONE)
                    views.setTextViewText(R.id.widget_date, "添加一个节日或纪念日")
                } else {
                    val days = ChronoUnit.DAYS.between(today, hero.date)
                    val accentInt = Color.parseColor(hero.theme.accent)
                    val (bw, bh) = widgetSizePx(context, manager, appWidgetId, 360, 168)
                    views.setImageViewBitmap(R.id.widget_bg, drawWidgetBackground(hero.theme, sceneFor(hero.name), bw, bh))
                    views.setTextViewText(R.id.widget_title, "下一个节日")
                    views.setTextColor(R.id.widget_title, accentInt)
                    views.setViewVisibility(R.id.widget_motif, View.VISIBLE)
                    views.setImageViewBitmap(R.id.widget_motif, drawMotifBitmap(motifFor(hero.name), accentInt, (28 * density).toInt()))
                    views.setTextViewText(R.id.widget_name, hero.name)
                    views.setTextColor(R.id.widget_name, TEXT_COLOR)
                    views.setViewVisibility(R.id.widget_days_block, View.VISIBLE)
                    setDaysText(views, R.id.widget_days, R.id.widget_days_unit, days, accentInt)
                    views.setTextViewText(R.id.widget_date, hero.date.format(DATE_WEEK_FMT))
                    setLiveClock(views, accentInt, days)
                }
                views.setOnClickPendingIntent(R.id.widget_root, openApp)
                manager.updateAppWidget(appWidgetId, views)
                return
            }

            // 大尺寸（主布局，含指定倒计时样式）：空间原版主题卡
            val views = RemoteViews(context.packageName, R.layout.widget_countdown)
            if (hero == null) {
                val (bw, bh) = widgetSizePx(context, manager, appWidgetId, 360, 360)
                views.setImageViewBitmap(R.id.widget_bg, drawWidgetBackground(themeFor("节日"), "custom", bw, bh))
                views.setTextViewText(R.id.widget_title, "节日倒计时")
                views.setTextColor(R.id.widget_title, DIM_COLOR)
                views.setTextViewText(R.id.widget_name, "暂无倒计时")
                views.setTextViewTextSize(R.id.widget_name, TypedValue.COMPLEX_UNIT_SP, 16f)
                views.setTextColor(R.id.widget_name, DIM_COLOR)
                views.setViewVisibility(R.id.widget_motif, View.GONE)
                views.setViewVisibility(R.id.widget_days_block, View.GONE)
                views.setViewVisibility(R.id.widget_live_clock_row, View.GONE)
                views.setViewVisibility(R.id.widget_date, View.GONE)
                views.setViewVisibility(R.id.widget_section_label, View.GONE)
                views.setViewVisibility(R.id.widget_rows, View.GONE)
            } else {
                val days = ChronoUnit.DAYS.between(today, hero.date)
                val accentInt = Color.parseColor(hero.theme.accent)
                val (bw, bh) = widgetSizePx(context, manager, appWidgetId, 360, 360)
                views.setImageViewBitmap(R.id.widget_bg, drawWidgetBackground(hero.theme, sceneFor(hero.name), bw, bh))
                views.setTextViewText(R.id.widget_title, "下一个节日")
                views.setTextColor(R.id.widget_title, accentInt)
                views.setViewVisibility(R.id.widget_motif, View.VISIBLE)
                views.setImageViewBitmap(R.id.widget_motif, drawMotifBitmap(motifFor(hero.name), accentInt, (34 * density).toInt()))
                views.setTextViewText(R.id.widget_name, hero.name)
                views.setTextViewTextSize(R.id.widget_name, TypedValue.COMPLEX_UNIT_SP, 38f)
                views.setTextColor(R.id.widget_name, TEXT_COLOR)
                views.setViewVisibility(R.id.widget_days_block, View.VISIBLE)
                setDaysText(views, R.id.widget_days, R.id.widget_days_unit, days, accentInt)
                views.setViewVisibility(R.id.widget_date, View.VISIBLE)
                views.setTextViewText(
                    R.id.widget_date,
                    hero.date.format(DATE_WEEK_FMT) + if (hero.sub.isNotBlank()) " · ${hero.sub}" else "",
                )
                setLiveClock(views, accentInt, days)
                val pinnedRows = rows.filter { it.key in pins }
                val sectionRows = if (pinnedRows.isNotEmpty()) pinnedRows.take(4) else rows.take(3)
                views.setViewVisibility(R.id.widget_section_label, View.VISIBLE)
                views.setTextViewText(R.id.widget_section_label, if (pinnedRows.isNotEmpty()) "置顶的节日" else "最近的节日")
                views.setViewVisibility(R.id.widget_rows, View.VISIBLE)
                ROW_IDS.forEachIndexed { index, ids ->
                    val row = sectionRows.getOrNull(index)
                    if (row == null) views.setViewVisibility(ids[0], View.GONE)
                    else fillRow(views, ids, row, today, density)
                }
            }
            views.setOnClickPendingIntent(R.id.widget_root, openApp)
            manager.updateAppWidget(appWidgetId, views)
        }

    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        updateWidgets(context, manager, ids)
        WidgetRefreshScheduler.scheduleDaily(context)
        WidgetRefreshScheduler.schedulePeriodic(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_TICK -> {
                refreshAll(context)
                WidgetRefreshScheduler.schedulePeriodic(context)
            }
            ACTION_WIDGET_REFRESH,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED -> {
                refreshAll(context)
                WidgetRefreshScheduler.scheduleDaily(context)
                WidgetRefreshScheduler.schedulePeriodic(context)
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        WidgetConfigStore.delete(context, appWidgetIds)
        super.onDeleted(context, appWidgetIds)
    }

    override fun onEnabled(context: Context) {
        WidgetRefreshScheduler.scheduleDaily(context)
        WidgetRefreshScheduler.schedulePeriodic(context)
    }
}
