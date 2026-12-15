package com.example.berrypocket

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

object Widgets {
    fun refresh(ctx: Context) {
        val c = ctx.applicationContext
        val mgr = AppWidgetManager.getInstance(c)
        val classes = listOf<Class<*>>(TodayWidget::class.java, MonthWidget::class.java, HabitWidget::class.java, DdayWidget::class.java)
        for (cls in classes) {
            val ids = mgr.getAppWidgetIds(ComponentName(c, cls))
            if (ids.isNotEmpty()) {
                val i = Intent(c, cls)
                i.action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                c.sendBroadcast(i)
            }
        }
    }

    fun open(c: Context): PendingIntent =
        PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    fun id(c: Context, name: String): Int = c.resources.getIdentifier(name, "id", c.packageName)
}

/** Widget 1: agenda hari ini */
class TodayWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) {
        val d = LocalDate.now()
        val items = Logic.itemsFor(d, Store.live()).filter { it.type != "DIARY" }.take(7)
        val v = RemoteViews(c.packageName, R.layout.widget_today)
        v.setTextViewText(R.id.title, "🍓 ${d.dayOfMonth} ${d.month.name.take(3)} ${d.year}")
        for (i in 0 until 7) {
            val r = items.getOrNull(i)
            val txt = if (r == null) {
                if (i == 0 && items.isEmpty()) "Belum ada agenda" else ""
            } else {
                val mark = when (r.type) {
                    "TODO" -> if (r.done) "✔ " else "○ "
                    "HABIT" -> if (d.toString() in r.doneDates) "✔ " else "○ "
                    else -> "• "
                }
                mark + (if (r.time.isNotEmpty()) r.time + " " else "") + r.title
            }
            v.setTextViewText(Widgets.id(c, "l$i"), txt)
        }
        v.setOnClickPendingIntent(R.id.root, Widgets.open(c))
        for (id in ids) m.updateAppWidget(id, v)
    }
}

/** Widget 2: kalender bulanan */
class MonthWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) {
        val ym = YearMonth.now()
        val len = ym.lengthOfMonth()
        val today = LocalDate.now()
        val rs = Store.live()
        val dow = ym.atDay(1).dayOfWeek.value
        val first = if (Prefs.weekMon) dow - 1 else dow % 7
        val head = if (Prefs.weekMon) listOf("S", "S", "R", "K", "J", "S", "M") else listOf("M", "S", "S", "R", "K", "J", "S")
        val v = RemoteViews(c.packageName, R.layout.widget_month)
        v.setTextViewText(R.id.title, "🍓 ${ym.month.name} ${ym.year}")
        for (i in 0..6) v.setTextViewText(Widgets.id(c, "h$i"), head[i])
        for (i in 0 until 42) {
            val day = i - first + 1
            val ok = day in 1..len
            val has = ok && Logic.itemsFor(ym.atDay(day), rs).any { it.type != "TIMETABLE" }
            val cell = Widgets.id(c, "c$i")
            v.setTextViewText(cell, if (!ok) "" else if (has) "$day•" else "$day")
            val isToday = ok && ym.atDay(day) == today
            v.setInt(cell, "setBackgroundColor", if (isToday) 0xFFF9A8B4.toInt() else 0)
        }
        v.setOnClickPendingIntent(R.id.root, Widgets.open(c))
        for (id in ids) m.updateAppWidget(id, v)
    }
}

/** Widget 3: habit hari ini (tap untuk centang) */
class HabitWidget : AppWidgetProvider() {
    companion object { const val ACTION_TOGGLE = "com.example.berrypocket.TOGGLE" }

    override fun onReceive(c: Context, intent: Intent) {
        if (intent.action == ACTION_TOGGLE) {
            val id = intent.getStringExtra("id")
            val r = Store.all.value.find { it.id == id }
            if (r != null) {
                val ds = LocalDate.now().toString()
                Actions.save(c, r.copy(doneDates = if (ds in r.doneDates) r.doneDates - ds else r.doneDates + ds))
            }
        } else {
            super.onReceive(c, intent)
        }
    }

    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) {
        val d = LocalDate.now()
        val habits = Logic.itemsFor(d, Store.live(), "HABIT").take(6)
        val v = RemoteViews(c.packageName, R.layout.widget_habit)
        v.setTextViewText(R.id.title, "🌱 Habit hari ini")
        for (i in 0 until 6) {
            val h = habits.getOrNull(i)
            val tid = Widgets.id(c, "h$i")
            if (h == null) {
                v.setTextViewText(tid, if (i == 0) "Belum ada habit" else "")
            } else {
                val done = d.toString() in h.doneDates
                v.setTextViewText(tid, (if (done) "✔ " else "○ ") + h.title + "  🔥" + Logic.streak(h, d))
                val it = Intent(c, HabitWidget::class.java)
                it.action = ACTION_TOGGLE
                it.putExtra("id", h.id)
                v.setOnClickPendingIntent(tid, PendingIntent.getBroadcast(c, i, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            }
        }
        for (id in ids) m.updateAppWidget(id, v)
    }
}

/** Widget 4: hitung mundur anniversary terdekat */
class DdayWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) {
        val now = LocalDate.now()
        var bestRec: Rec? = null
        var bestPair: Pair<LocalDate, Int>? = null
        for (r in Store.live().filter { it.type == "ANNIVERSARY" }) {
            val p = Logic.nextAnniv(r, now) ?: continue
            val cur = bestPair
            if (cur == null || p.first.isBefore(cur.first)) { bestRec = r; bestPair = p }
        }
        val v = RemoteViews(c.packageName, R.layout.widget_dday)
        val br = bestRec
        val bp = bestPair
        if (br == null || bp == null) {
            v.setTextViewText(R.id.title, "🎂 Belum ada anniversary")
            v.setTextViewText(R.id.d_big, "")
            v.setTextViewText(R.id.d_sub, "")
        } else {
            v.setTextViewText(R.id.title, "🎂 " + br.title)
            v.setTextViewText(R.id.d_big, "D-" + ChronoUnit.DAYS.between(now, bp.first))
            v.setTextViewText(R.id.d_sub, "ke-" + bp.second)
        }
        v.setOnClickPendingIntent(R.id.root, Widgets.open(c))
        for (id in ids) m.updateAppWidget(id, v)
    }
}
