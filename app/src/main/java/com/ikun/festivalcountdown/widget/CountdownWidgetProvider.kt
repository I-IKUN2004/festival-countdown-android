package com.ikun.festivalcountdown.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import java.time.LocalDateTime
import kotlin.math.cos
import kotlin.math.sin
import android.widget.RemoteViews
import com.ikun.festivalcountdown.MainActivity
import com.ikun.festivalcountdown.R
import com.ikun.festivalcountdown.data.FestivalTheme
import com.ikun.festivalcountdown.data.Store
import com.ikun.festivalcountdown.data.motifFor
import com.ikun.festivalcountdown.data.themeFor
import com.ikun.festivalcountdown.data.upcomingFestivals
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** 每个桌面实例都可以独立选择样式和目标节日。所有天数仍由手机本机计算。 */
class CountdownWidgetProvider : AppWidgetProvider() {
    companion object {
        const val ACTION_WIDGET_REFRESH = "com.ikun.festivalcountdown.ACTION_WIDGET_REFRESH"
        private val DATE_FMT = DateTimeFormatter.ofPattern("yyyy年M月d日")

        private fun refreshPendingIntent(context: Context, appWidgetId: Int): PendingIntent {
            val intent = Intent(context, CountdownWidgetProvider::class.java).apply { action = ACTION_WIDGET_REFRESH }
            return PendingIntent.getBroadcast(context, 1000 + appWidgetId, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        /** 线条节日图标画成 Bitmap（对标空间 decor.tsx 的 MotifIcon，Canvas 画线，不用 emoji）。 */
        private fun drawMotifBitmap(motif: String, color: Int, sizePx: Int): Bitmap {
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                style = Paint.Style.STROKE
                strokeWidth = sizePx * 0.09f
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
                "snow" -> { // 冬至：原样照抄空间 decor.tsx 的 dongzhi 场景（340×230）
                    val sc = w / 340f
                    c.save()
                    c.scale(sc, sc)
                    val hillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
                    hillPaint.color = Color.parseColor("#A8C8E0"); hillPaint.alpha = 102
                    val hill1 = Path().apply {
                        moveTo(0f, 196f); quadTo(70f, 138f, 150f, 182f); quadTo(230f, 226f, 340f, 176f)
                        lineTo(340f, 230f); lineTo(0f, 230f); close()
                    }
                    c.drawPath(hill1, hillPaint)
                    hillPaint.color = Color.parseColor("#7FB3D5"); hillPaint.alpha = 115
                    val hill2 = Path().apply {
                        moveTo(0f, 214f); quadTo(90f, 168f, 190f, 202f); quadTo(290f, 236f, 340f, 200f)
                        lineTo(340f, 230f); lineTo(0f, 230f); close()
                    }
                    c.drawPath(hill2, hillPaint)
                    fun sceneFlake(fx: Float, fy: Float, fs: Float, col: Int, alpha: Int = 230) {
                        val fp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = col; this.alpha = alpha; style = Paint.Style.STROKE
                            strokeWidth = 3f; strokeCap = Paint.Cap.ROUND
                        }
                        for (deg in listOf(0f, 60f, 120f)) {
                            val a = Math.toRadians(deg.toDouble())
                            val dx = cos(a).toFloat(); val dy = sin(a).toFloat()
                            c.drawLine(fx - dx * 16f * fs, fy - dy * 16f * fs, fx + dx * 16f * fs, fy + dy * 16f * fs, fp)
                            for (e in listOf(-1f, 1f)) {
                                val pts = listOf(-6f to e * 11f, 0f to e * 6f, 6f to e * 11f).map { (x, y) ->
                                    val rx = x * dx - y * dy; val ry = x * dy + y * dx
                                    fx + rx * fs to fy + ry * fs
                                }
                                val chev = Path().apply {
                                    moveTo(pts[0].first, pts[0].second)
                                    lineTo(pts[1].first, pts[1].second); lineTo(pts[2].first, pts[2].second)
                                }
                                c.drawPath(chev, fp)
                            }
                        }
                    }
                    sceneFlake(54f, 52f, 1.05f, Color.parseColor("#7FB3D5"))
                    sceneFlake(292f, 46f, 0.9f, Color.parseColor("#7FB3D5"))
                    sceneFlake(170f, 34f, 0.7f, Color.parseColor("#A8C8E0"))
                    sceneFlake(96f, 116f, 0.62f, Color.parseColor("#7FB3D5"), 191)
                    sceneFlake(248f, 112f, 0.62f, Color.parseColor("#A8C8E0"), 191)
                    // 盘子：椭圆 cx170 cy192 rx102 ry19
                    val plateFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.FILL }
                    c.drawOval(RectF(68f, 173f, 272f, 211f), plateFill)
                    val plateStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#A8C8E0"); style = Paint.Style.STROKE; strokeWidth = 3f
                    }
                    c.drawOval(RectF(68f, 173f, 272f, 211f), plateStroke)
                    // 饺子 DumplingShape：本体 + 5 道褶弧
                    fun dumpling(dx0: Float, dy0: Float, ds: Float, c2: Int) {
                        c.save(); c.translate(dx0, dy0); c.scale(ds, ds)
                        val body = Path().apply {
                            moveTo(-34f, 14f)
                            arcTo(RectF(-36f, -16f, 36f, 44f), 180f, 180f, false)
                            quadTo(0f, 24f, -34f, 14f); close()
                        }
                        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.FILL }
                        c.drawPath(body, fill)
                        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = c2; style = Paint.Style.STROKE; strokeWidth = 2.5f
                        }
                        c.drawPath(body, outline)
                        val pleat = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = c2; style = Paint.Style.STROKE; strokeWidth = 2.6f; strokeCap = Paint.Cap.ROUND
                        }
                        for (dx in listOf(-22f, -11f, 0f, 11f, 22f)) {
                            val y = -12f + kotlin.math.abs(dx) * 0.32f
                            val pp = Path().apply { moveTo(dx - 5f, y); quadTo(dx, y - 8f, dx + 5f, y) }
                            c.drawPath(pp, pleat)
                        }
                        c.restore()
                    }
                    dumpling(116f, 176f, 1.02f, Color.parseColor("#7FB3D5"))
                    dumpling(172f, 164f, 1.18f, Color.parseColor("#5B93B8"))
                    dumpling(228f, 176f, 1.02f, Color.parseColor("#7FB3D5"))
                    // 热气
                    val steamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#7FB3D5"); alpha = 204
                        style = Paint.Style.STROKE; strokeWidth = 4f; strokeCap = Paint.Cap.ROUND
                    }
                    val steam = Path().apply {
                        moveTo(128f, 118f); cubicTo(124f, 106f, 132f, 102f, 128f, 90f)
                        moveTo(172f, 110f); cubicTo(168f, 98f, 176f, 94f, 172f, 82f)
                        moveTo(216f, 118f); cubicTo(212f, 106f, 220f, 102f, 216f, 90f)
                    }
                    c.drawPath(steam, steamPaint)
                    // 圆点
                    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#A8C8E0"); style = Paint.Style.FILL
                    }
                    for ((dx, dy, da) in listOf(Triple(36f, 150f, 140), Triple(312f, 146f, 191), Triple(140f, 64f, 242), Triple(214f, 58f, 140))) {
                        dotPaint.alpha = da
                        c.drawCircle(dx, dy, 3f, dotPaint)
                    }
                    c.restore()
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

        /** 节日场景插画画成 Bitmap（对标空间的场景插画）：冬至是盘中饺子 + 雪花 + 热气。 */
        private fun drawSceneBitmap(motif: String, accent: Int, accent2: Int, w: Int, h: Int): Bitmap {
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent; style = Paint.Style.STROKE; strokeWidth = 6f * (w / 900f); strokeCap = Paint.Cap.ROUND
            }
            val thin = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent2; style = Paint.Style.STROKE; strokeWidth = 4f * (w / 900f); strokeCap = Paint.Cap.ROUND
            }
            fun flake(cx: Float, cy: Float, r: Float) {
                for (i in 0 until 6) {
                    val a = Math.PI * i / 3.0
                    c.drawLine(cx, cy, cx + cos(a).toFloat() * r, cy + sin(a).toFloat() * r, thin)
                }
            }
            when (motif) {
                "snow" -> {
                    flake(w * 0.10f, h * 0.25f, h * 0.22f)
                    flake(w * 0.90f, h * 0.20f, h * 0.18f)
                    flake(w * 0.70f, h * 0.12f, h * 0.12f)
                    for (i in 0..2) {
                        val x = w * (0.38f + 0.14f * i)
                        c.drawLine(x, h * 0.22f, x, h * 0.42f, thin)
                    }
                    val plate = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; alpha = 64; style = Paint.Style.FILL }
                    c.drawOval(RectF(w * 0.18f, h * 0.68f, w * 0.82f, h * 0.88f), plate)
                    for (i in 0..2) {
                        val dx = w * (0.30f + 0.17f * i)
                        c.drawArc(RectF(dx, h * 0.40f, dx + w * 0.15f, h * 0.70f), 180f, 180f, false, stroke)
                    }
                }
                "moon", "mooncake" -> {
                    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent2; alpha = 200; style = Paint.Style.FILL }
                    c.drawCircle(w * 0.78f, h * 0.45f, h * 0.34f, fill)
                }
                "tree" -> {
                    c.drawCircle(w * 0.76f, h * 0.42f, h * 0.32f, stroke)
                    c.drawLine(w * 0.76f, h * 0.70f, w * 0.76f, h * 0.92f, stroke)
                }
                "lantern" -> {
                    c.drawCircle(w * 0.50f, h * 0.45f, h * 0.30f, stroke)
                    c.drawLine(w * 0.50f, h * 0.15f, w * 0.50f, h * 0.08f, stroke)
                    c.drawLine(w * 0.50f, h * 0.75f, w * 0.50f, h * 0.92f, stroke)
                }
                "boat" -> {
                    val hull = Path().apply {
                        moveTo(w * 0.12f, h * 0.55f); lineTo(w * 0.88f, h * 0.55f)
                        lineTo(w * 0.78f, h * 0.78f); lineTo(w * 0.22f, h * 0.78f); close()
                    }
                    c.drawPath(hull, stroke)
                    c.drawLine(w * 0.50f, h * 0.55f, w * 0.50f, h * 0.18f, stroke)
                }
                "willow" -> {
                    for (i in 0 until 4) {
                        val x0 = w * (0.20f + 0.18f * i)
                        val path = Path().apply {
                            moveTo(x0, h * 0.05f)
                            quadTo(x0 + w * 0.06f, h * 0.45f, x0 - w * 0.02f, h * 0.85f)
                        }
                        c.drawPath(path, thin)
                    }
                }
                "stars" -> {
                    for (i in 0 until 10) {
                        val x = w * (0.06f + 0.09f * i); val y = h * (0.12f + 0.14f * ((i * 7) % 5))
                        c.drawCircle(x, y, if (i % 3 == 0) 5f else 3f, thin)
                    }
                    val bridge = Path().apply {
                        moveTo(w * 0.10f, h * 0.85f)
                        quadTo(w * 0.50f, h * 0.30f, w * 0.90f, h * 0.85f)
                    }
                    c.drawPath(bridge, stroke)
                }
                "flag" -> {
                    c.drawLine(w * 0.30f, h * 0.08f, w * 0.30f, h * 0.92f, stroke)
                    val flagPath = Path().apply {
                        moveTo(w * 0.30f, h * 0.10f); lineTo(w * 0.78f, h * 0.22f); lineTo(w * 0.30f, h * 0.38f); close()
                    }
                    c.drawPath(flagPath, stroke)
                }
                "rose", "flower", "carnation" -> {
                    for (i in 0 until 5) {
                        val a = -Math.PI / 2 + Math.PI * 2 * i / 5.0
                        c.drawCircle(w * 0.32f + cos(a).toFloat() * h * 0.13f, h * 0.40f + sin(a).toFloat() * h * 0.13f, h * 0.10f, thin)
                    }
                    c.drawCircle(w * 0.32f, h * 0.40f, h * 0.07f, thin)
                    c.drawLine(w * 0.32f, h * 0.62f, w * 0.45f, h * 0.90f, stroke)
                }
                "fu" -> {
                    c.drawCircle(w * 0.28f, h * 0.42f, h * 0.22f, stroke)
                    c.drawCircle(w * 0.62f, h * 0.42f, h * 0.22f, stroke)
                    c.drawLine(w * 0.28f, h * 0.64f, w * 0.28f, h * 0.80f, stroke)
                    c.drawLine(w * 0.62f, h * 0.64f, w * 0.62f, h * 0.80f, stroke)
                }
                "dumpling", "bowl", "tangyuan" -> {
                    val plate = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; alpha = 64; style = Paint.Style.FILL }
                    c.drawOval(RectF(w * 0.18f, h * 0.68f, w * 0.82f, h * 0.88f), plate)
                    for (i in 0..2) {
                        val dx = w * (0.30f + 0.17f * i)
                        c.drawArc(RectF(dx, h * 0.40f, dx + w * 0.15f, h * 0.70f), 180f, 180f, false, stroke)
                    }
                }
                "firework" -> {
                    for (i in 0 until 8) {
                        val a = Math.PI * i / 4.0
                        c.drawLine(w * 0.76f, h * 0.42f, w * 0.76f + cos(a).toFloat() * h * 0.36f, h * 0.42f + sin(a).toFloat() * h * 0.36f, thin)
                    }
                }
                else -> {
                    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent2; alpha = 115; style = Paint.Style.FILL }
                    c.drawCircle(w * 0.8f, h * 0.45f, h * 0.34f, fill)
                    c.drawArc(RectF(w * 0.55f, h * 0.3f, w * 0.55f + h * 0.5f, h * 0.8f), 0f, 180f, false, stroke)
                }
            }
            return bmp
        }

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
            val config = WidgetConfigStore.load(context, appWidgetId)
            val store = Store(context)
            val pins = store.loadPins()

            data class Row(
                val key: String,
                val name: String,
                val date: LocalDate,
                val theme: FestivalTheme,
                val category: String,
            )

            val rows = mutableListOf<Row>()
            upcomingFestivals(today).forEach { upcoming ->
                rows += Row(
                    key = upcoming.festival.key,
                    name = upcoming.festival.name,
                    date = upcoming.date,
                    theme = upcoming.festival.theme,
                    category = upcoming.festival.category.label,
                )
            }
            store.loadCustoms().forEach { custom ->
                val date = custom.nextDate(today)
                if (!custom.isPast(today)) {
                    rows += Row("custom-${custom.id}", custom.name, date, themeFor(custom.name), "自定义")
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

            if (config.style == STYLE_LIST) {
                val views = RemoteViews(context.packageName, R.layout.widget_countdown_list)
                val firstTheme = hero?.theme ?: themeFor("节日")
                views.setInt(R.id.widget_root, "setBackgroundColor", Color.parseColor(firstTheme.bg))
                views.setTextColor(R.id.widget_title, Color.parseColor(firstTheme.accent))
                val list = (rows.filter { it.key in pins } + rows.filter { it.key !in pins })
                    .distinctBy { it.key }.take(4)
                val rowIds = listOf(R.id.widget_row1, R.id.widget_row2, R.id.widget_row3, R.id.widget_row4)
                rowIds.forEachIndexed { index, viewId ->
                    val row = list.getOrNull(index)
                    val text = row?.let {
                        val days = ChronoUnit.DAYS.between(today, it.date)
                        "${it.name} · ${if (days == 0L) "今天" else "${days}天后"}"
                    } ?: ""
                    views.setTextViewText(viewId, text)
                }
                views.setOnClickPendingIntent(R.id.widget_root, openApp)
                manager.updateAppWidget(appWidgetId, views)
                return
            }

            if (config.style == STYLE_COMPACT) {
                val views = RemoteViews(context.packageName, R.layout.widget_countdown_compact)
                if (hero == null) {
                    views.setTextViewText(R.id.widget_title, "节日倒计时")
                    views.setTextViewText(R.id.widget_name, "暂无倒计时")
                    views.setTextViewText(R.id.widget_days, "—")
                    views.setTextViewText(R.id.widget_date, "添加一个节日或纪念日")
                } else {
                    val days = ChronoUnit.DAYS.between(today, hero.date)
                    views.setInt(R.id.widget_root, "setBackgroundColor", Color.parseColor(hero.theme.bg))
                    views.setTextColor(R.id.widget_name, Color.parseColor(hero.theme.accent))
                    views.setTextColor(R.id.widget_days, Color.parseColor(hero.theme.accent))
                    views.setTextViewText(
                        R.id.widget_title,
                        "下一个节日",
                    )
                    views.setTextViewText(R.id.widget_name, hero.name)
                    views.setTextViewText(R.id.widget_days, days.toString())
                    views.setTextViewText(
                        R.id.widget_date,
                        hero.date.format(DATE_FMT) + when (days) {
                            0L -> " · 就是今天"
                            1L -> " · 明天"
                            else -> ""
                        },
                    )
                }
                views.setOnClickPendingIntent(R.id.widget_root, openApp)
                manager.updateAppWidget(appWidgetId, views)
                return
            }

            val views = RemoteViews(context.packageName, R.layout.widget_countdown)
            if (hero == null) {
                views.setTextViewText(R.id.widget_title, "节日倒计时")
                views.setTextViewText(R.id.widget_name, "暂无倒计时")
                views.setTextViewText(R.id.widget_days, "—")
                views.setTextViewText(R.id.widget_date, "添加一个节日或纪念日")
                views.setTextViewText(R.id.widget_elements, "")
            } else {
                val days = ChronoUnit.DAYS.between(today, hero.date)
                views.setInt(R.id.widget_root, "setBackgroundColor", Color.parseColor(hero.theme.bg))
                views.setTextViewText(R.id.widget_title, "节日倒计时")
                views.setTextViewText(R.id.widget_time, LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm")) + "更新")
                val density = context.resources.displayMetrics.density
                val accentInt = Color.parseColor(hero.theme.accent)
                val accent2Int = Color.parseColor(hero.theme.accent2)
                views.setImageViewBitmap(R.id.widget_motif, drawMotifBitmap(motifFor(hero.name), accentInt, (52 * density).toInt()))
                views.setImageViewBitmap(R.id.widget_scene, drawSceneBitmap(motifFor(hero.name), accentInt, accent2Int, (680 * density).toInt(), (460 * density).toInt()))
                views.setOnClickPendingIntent(R.id.widget_refresh, refreshPendingIntent(context, appWidgetId))
                views.setTextViewText(R.id.widget_name, hero.name)
                views.setTextColor(R.id.widget_name, Color.parseColor(hero.theme.accent))
                views.setTextViewText(R.id.widget_days, days.toString())
                views.setTextColor(R.id.widget_days, Color.parseColor(hero.theme.accent))
                views.setTextViewText(
                    R.id.widget_date,
                    hero.date.format(DATE_FMT) + when (days) {
                        0L -> " · 就是今天"
                        1L -> " · 明天"
                        else -> ""
                    },
                )
                views.setTextViewText(R.id.widget_elements, hero.theme.elements)
                // 置顶节日一行（对标空间小组件）：优先显示与主角不同的置顶项；
                // App 里还没置顶过时，改显示下一个节日，不留空白
                val pinnedRow = rows.firstOrNull { it.key in pins && it.key != hero.key }
                    ?: rows.firstOrNull { it.key in pins }
                val fallbackRow = rows.firstOrNull { it.key != hero.key }
                val showRow = pinnedRow ?: fallbackRow
                if (showRow == null) {
                    views.setViewVisibility(R.id.widget_pinned_label, android.view.View.GONE)
                    views.setViewVisibility(R.id.widget_pinned_row, android.view.View.GONE)
                } else {
                    views.setViewVisibility(R.id.widget_pinned_label, android.view.View.VISIBLE)
                    views.setViewVisibility(R.id.widget_pinned_row, android.view.View.VISIBLE)
                    views.setTextViewText(R.id.widget_pinned_label, if (pinnedRow != null) "置顶的节日" else "接下来的节日")
                    if (pinnedRow != null) {
                        views.setImageViewResource(R.id.widget_pinned_icon, R.drawable.ic_pinned)
                    } else {
                        views.setImageViewBitmap(
                            R.id.widget_pinned_icon,
                            drawMotifBitmap(motifFor(showRow.name), Color.parseColor(showRow.theme.accent), (36 * density).toInt()),
                        )
                    }
                    views.setTextViewText(R.id.widget_pinned_name, showRow.name)
                    views.setTextColor(R.id.widget_pinned_name, Color.parseColor(showRow.theme.accent))
                    views.setTextViewText(R.id.widget_pinned_date, showRow.date.format(DateTimeFormatter.ofPattern("M月d日")))
                    val remaining = ChronoUnit.DAYS.between(today, showRow.date)
                    views.setTextViewText(R.id.widget_pinned_days, "${remaining} 天后")
                }
            }
            views.setOnClickPendingIntent(R.id.widget_root, openApp)
            manager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        updateWidgets(context, manager, ids)
        WidgetRefreshScheduler.scheduleDaily(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_REFRESH,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                refreshAll(context)
                WidgetRefreshScheduler.scheduleDaily(context)
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        WidgetConfigStore.delete(context, appWidgetIds)
        super.onDeleted(context, appWidgetIds)
    }

    override fun onEnabled(context: Context) {
        WidgetRefreshScheduler.scheduleDaily(context)
    }
}
