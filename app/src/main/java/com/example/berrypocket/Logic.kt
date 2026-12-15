package com.example.berrypocket

import android.content.Context
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

data class PeriodInfo(val next: LocalDate, val cycle: Int, val fertileFrom: LocalDate, val fertileTo: LocalDate)

object Logic {
    fun parseDate(s: String): LocalDate? = try { LocalDate.parse(s) } catch (e: Exception) { null }

    fun scheduledOn(r: Rec, d: LocalDate): Boolean {
        val rd = parseDate(r.date)
        return when (r.type) {
            "DIARY", "MEMO", "SCHEDULE", "TODO" -> rd == d
            "PERIOD" -> {
                val end = parseDate(r.endDate)
                rd != null && (rd == d || (end != null && !d.isBefore(rd) && !d.isAfter(end)))
            }
            "HABIT" -> d.dayOfWeek.value in r.repeatDays && (rd == null || !d.isBefore(rd))
            "ANNIVERSARY" -> rd != null && rd.monthValue == d.monthValue && rd.dayOfMonth == d.dayOfMonth
            "TIMETABLE" -> r.day == d.dayOfWeek.value
            else -> false
        }
    }

    fun itemsFor(d: LocalDate, rs: List<Rec>, type: String? = null): List<Rec> =
        rs.filter { (type == null || it.type == type) && scheduledOn(it, d) }
            .sortedBy { if (it.time.isEmpty()) "99:99" else it.time }

    fun streak(r: Rec, today: LocalDate): Int {
        val done = r.doneDates.toSet()
        var d = today
        if (d.toString() !in done) d = d.minusDays(1)
        var n = 0
        var guard = 0
        while (guard < 3650) {
            guard++
            if (d.dayOfWeek.value in r.repeatDays) {
                if (d.toString() in done) n++ else break
            }
            d = d.minusDays(1)
        }
        return n
    }

    fun rate(r: Rec, today: LocalDate): Int {
        var s = 0
        var c = 0
        val start = parseDate(r.date)
        for (i in 0 until 30) {
            val d = today.minusDays(i.toLong())
            if (start != null && d.isBefore(start)) continue
            if (d.dayOfWeek.value in r.repeatDays) { s++; if (d.toString() in r.doneDates) c++ }
        }
        return if (s == 0) 0 else c * 100 / s
    }

    fun period(rs: List<Rec>): PeriodInfo? {
        val starts = rs.filter { it.type == "PERIOD" }.mapNotNull { parseDate(it.date) }.sortedBy { it.toEpochDay() }
        if (starts.isEmpty()) return null
        val gaps = starts.zipWithNext { a, b -> ChronoUnit.DAYS.between(a, b).toInt() }.filter { it in 15..60 }.takeLast(6)
        val cycle = if (gaps.isEmpty()) 28 else gaps.average().roundToInt()
        val next = starts.last().plusDays(cycle.toLong())
        val ov = next.minusDays(14)
        return PeriodInfo(next, cycle, ov.minusDays(5), ov.plusDays(1))
    }

    /** (tanggal berikutnya, ulang tahun ke-berapa) */
    fun nextAnniv(r: Rec, now: LocalDate): Pair<LocalDate, Int>? {
        val d = parseDate(r.date) ?: return null
        var n = d.withYear(now.year)
        if (n.isBefore(now)) n = n.withYear(now.year + 1)
        return Pair(n, n.year - d.year)
    }
}

/** Semua simpan/hapus lewat sini: data + Google Calendar + alarm + widget. */
object Actions {
    fun save(ctx: Context, r: Rec) {
        val rec = Store.save(r)
        val cal = Prefs.exportCal
        if (rec.type == "SCHEDULE" && cal > 0 && CalendarSync.has(ctx)) {
            try {
                val ev = Prefs.evId(rec.id)
                if (ev > 0) CalendarSync.update(ctx, ev, rec) else Prefs.setEvId(rec.id, CalendarSync.insert(ctx, cal, rec))
            } catch (e: Exception) { }
        }
        Reminder.schedule(ctx.applicationContext, rec)
        Widgets.refresh(ctx)
    }

    fun delete(ctx: Context, r: Rec) {
        val ev = Prefs.evId(r.id)
        if (ev > 0 && CalendarSync.has(ctx)) {
            try { CalendarSync.delete(ctx, ev) } catch (e: Exception) { }
        }
        Reminder.cancel(ctx, r.id)
        Store.delete(r)
        Widgets.refresh(ctx)
    }
}
