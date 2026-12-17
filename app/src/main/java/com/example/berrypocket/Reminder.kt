package com.example.berrypocket

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object Reminder {
    private const val CH = "reminders"

    fun nextTrigger(r: Rec, now: LocalDateTime): LocalDateTime? {
        if (!r.remind) return null
        val t: LocalTime = try { LocalTime.parse(r.time) } catch (e: Exception) { LocalTime.of(9, 0) }
        val lead = Prefs.lead.toLong()
        val today = now.toLocalDate()
        when (r.type) {
            "SCHEDULE", "TODO" -> {
                if (r.type == "TODO" && r.done) return null
                val d = Logic.parseDate(r.date)?.minusDays(r.leadDays.toLong()) ?: return null
                val at = d.atTime(t).minusMinutes(lead)
                return if (at.isAfter(now)) at else null
            }
            "HABIT" -> {
                for (i in 0..7) {
                    val d = today.plusDays(i.toLong())
                    if (d.dayOfWeek.value in r.repeatDays) {
                        val at = d.atTime(t)
                        if (at.isAfter(now)) return at
                    }
                }
                return null
            }
            "TIMETABLE" -> {
                for (i in 0..7) {
                    val d = today.plusDays(i.toLong())
                    if (d.dayOfWeek.value == r.day) {
                        val at = d.atTime(t).minusMinutes(lead)
                        if (at.isAfter(now)) return at
                    }
                }
                return null
            }
            "ANNIVERSARY" -> {
                val ld = r.leadDays.toLong()
                val a = Logic.nextAnniv(r, today)?.first?.minusDays(ld)?.atTime(t) ?: return null
                if (a.isAfter(now)) return a
                return Logic.nextAnniv(r, today.plusYears(1))?.first?.minusDays(ld)?.atTime(t)
            }
            else -> return null
        }
    }

    fun schedule(ctx: Context, r: Rec) {
        cancel(ctx, r.id)
        if (r.id.isEmpty() || r.deleted || !Prefs.remind) return
        val at = nextTrigger(r, LocalDateTime.now()) ?: return
        val i = Intent(ctx, AlarmReceiver::class.java)
        i.putExtra("id", r.id); i.putExtra("type", r.type); i.putExtra("title", r.title)
        i.putExtra("date", r.date); i.putExtra("time", r.time); i.putExtra("day", r.day)
        i.putExtra("days", r.repeatDays.joinToString(","))
        val pi = PendingIntent.getBroadcast(ctx, r.id.hashCode(), i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), pi)
    }

    fun cancel(ctx: Context, id: String) {
        val pi = PendingIntent.getBroadcast(ctx, id.hashCode(), Intent(ctx, AlarmReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
        if (pi != null) {
            (ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pi)
            pi.cancel()
        }
    }

    fun show(ctx: Context, id: Int, title: String, text: String) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel(CH, "Pengingat", NotificationManager.IMPORTANCE_HIGH))
        val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(ctx, CH).setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title).setContentText(text).setContentIntent(open).setAutoCancel(true).build()
        try { nm.notify(id, n) } catch (e: Exception) { }
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val type = i.getStringExtra("type") ?: return
        val title = i.getStringExtra("title") ?: ""
        val id = i.getStringExtra("id") ?: ""
        val emoji = try { RType.valueOf(type).emoji } catch (e: Exception) { "🍓" }
        Reminder.show(c, id.hashCode(), "$emoji $title", i.getStringExtra("time") ?: "")
        val days = (i.getStringExtra("days") ?: "").split(",").mapNotNull { it.toIntOrNull() }
        val r = Rec(id = id, type = type, title = title, date = i.getStringExtra("date") ?: "",
            time = i.getStringExtra("time") ?: "", day = i.getIntExtra("day", 1), remind = true, repeatDays = days)
        Reminder.schedule(c.applicationContext, r)   // jadwalkan kemunculan berikutnya
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        Store.live().forEach { Reminder.schedule(c.applicationContext, it) }
    }
}
