package com.example.berrypocket

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

data class DevCal(val id: Long, val name: String, val account: String, val writable: Boolean)
data class DevEvent(val id: Long, val title: String, val label: String, val dates: List<String>)

/** Google Calendar lewat Calendar Provider Android (akun Google di HP otomatis terbaca). */
object CalendarSync {
    fun has(c: Context): Boolean =
        ContextCompat.checkSelfPermission(c, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED &&
        ContextCompat.checkSelfPermission(c, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun calendars(c: Context): List<DevCal> {
        val out = mutableListOf<DevCal>()
        val cur = c.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            arrayOf("_id", "calendar_displayName", "account_name", "calendar_access_level"),
            null, null, null
        ) ?: return out
        cur.use {
            while (it.moveToNext()) {
                out.add(DevCal(it.getLong(0), it.getString(1) ?: "", it.getString(2) ?: "", it.getInt(3) >= 500))
            }
        }
        return out
    }

    fun events(c: Context, from: LocalDate, to: LocalDate, ids: Set<Long>): List<DevEvent> {
        if (ids.isEmpty()) return emptyList()
        val zone = ZoneId.systemDefault()
        val b = from.atStartOfDay(zone).toInstant().toEpochMilli()
        val e = to.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val out = mutableListOf<DevEvent>()
        val cur = CalendarContract.Instances.query(
            c.contentResolver,
            arrayOf("event_id", "title", "begin", "end", "allDay", "calendar_id"), b, e
        ) ?: return out
        cur.use {
            while (it.moveToNext()) {
                if (it.getLong(5) !in ids) continue
                val all = it.getInt(4) == 1
                val z: ZoneId = if (all) ZoneOffset.UTC else zone
                val s = Instant.ofEpochMilli(it.getLong(2)).atZone(z)
                val en = Instant.ofEpochMilli(it.getLong(3)).atZone(z)
                val first = s.toLocalDate()
                var last = if (all) en.toLocalDate().minusDays(1) else en.toLocalDate()
                if (last.isBefore(first)) last = first
                val dates = mutableListOf<String>()
                var d = first
                var n = 0
                while (!d.isAfter(last) && n < 60) { dates.add(d.toString()); d = d.plusDays(1); n++ }
                val label = if (all) "Seharian" else "%02d:%02d".format(s.hour, s.minute)
                out.add(DevEvent(it.getLong(0), it.getString(1) ?: "(tanpa judul)", label, dates))
            }
        }
        return out
    }

    private fun values(calId: Long, r: Rec): ContentValues {
        val d = LocalDate.parse(r.date)
        val v = ContentValues()
        v.put("calendar_id", calId)
        v.put("title", r.title)
        v.put("description", r.body)
        v.put("eventLocation", r.place)
        val t: LocalTime? = try { LocalTime.parse(r.time) } catch (e: Exception) { null }
        if (t == null) {
            v.put("allDay", 1)
            v.put("dtstart", d.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
            v.put("dtend", d.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
            v.put("eventTimezone", "UTC")
        } else {
            val z = ZoneId.systemDefault()
            val s = d.atTime(t).atZone(z)
            val endT: LocalTime? = try { LocalTime.parse(r.endTime) } catch (e: Exception) { null }
            var en = if (endT != null) d.atTime(endT).atZone(z) else s.plusHours(1)
            if (!en.isAfter(s)) en = s.plusHours(1)
            v.put("allDay", 0)
            v.put("dtstart", s.toInstant().toEpochMilli())
            v.put("dtend", en.toInstant().toEpochMilli())
            v.put("eventTimezone", z.id)
        }
        return v
    }

    fun insert(c: Context, calId: Long, r: Rec): Long {
        val uri = c.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values(calId, r))
        return uri?.lastPathSegment?.toLongOrNull() ?: -1L
    }

    fun update(c: Context, evId: Long, r: Rec) {
        val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, evId)
        c.contentResolver.update(uri, values(Prefs.exportCal, r), null, null)
    }

    fun delete(c: Context, evId: Long) {
        c.contentResolver.delete(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, evId), null, null)
    }
}
