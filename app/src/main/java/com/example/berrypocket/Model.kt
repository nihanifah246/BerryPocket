package com.example.berrypocket

import org.json.JSONArray
import org.json.JSONObject

data class Ink(val color: Long = 0xFF333333, val width: Float = 4f, val pts: List<Double> = emptyList())
data class Sticker(val emoji: String = "🍓", val x: Double = 0.5, val y: Double = 0.5)

/** Simpul peta pikiran. parent = id simpul induk ("" = simpul pusat); benang digambar dari induk ke anak. Koordinat 0..1. */
data class MNode(val id: String = "", val text: String = "", val x: Double = 0.5, val y: Double = 0.5, val color: Long = 0xFFF9A8B4, val parent: String = "")

val QUADS = listOf("Do Now", "Plan", "Delegate", "Later")
val QUAD_HINT = listOf("Urgent · Important", "Important · Later", "Urgent · Less important", "Someday · Nice to have")
val LEADS = listOf(0 to "Pada harinya", 1 to "1 hari sebelum", 3 to "3 hari sebelum", 7 to "1 minggu sebelum", 30 to "1 bulan sebelum")

enum class RType(val label: String, val emoji: String) {
    DIARY("Diary", "📔"), MEMO("Memo", "📝"), SCHEDULE("Jadwal", "📅"), TODO("Daftar Tugas", "✅"),
    HABIT("Kebiasaan", "🌱"), ANNIVERSARY("Hari Spesial", "🎂"), PERIOD("Siklus", "🩷"), TIMETABLE("Jadwal Pelajaran", "🏫"),
    MIND("Peta Pikiran", "🧠")
}

/** Satu model untuk semua tipe catatan. */
data class Rec(
    val id: String = "",
    val type: String = "DIARY",
    val date: String = "",
    val endDate: String = "",
    val title: String = "",
    val body: String = "",
    val done: Boolean = false,
    val mood: String = "",
    val time: String = "",
    val endTime: String = "",
    val place: String = "",
    val day: Int = 1,
    val color: Long = 0xFFF9A8B4,
    val bg: Long = 0xFFFFFFFF,
    val repeatDays: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7),
    val doneDates: List<String> = emptyList(),
    val flow: Int = 1,
    val quad: Int = 0,
    val weather: String = "",
    val spacing: Int = 0,
    val leadDays: Int = 0,
    val remind: Boolean = false,
    val photos: List<String> = emptyList(),
    val inks: List<Ink> = emptyList(),
    val stickers: List<Sticker> = emptyList(),
    val nodes: List<MNode> = emptyList(),
    val deleted: Boolean = false,
    val updatedAt: Long = 0
)

/** JSON <-> Rec. Dipakai untuk file lokal dan untuk Firestore (satu field "json"). */
object Codec {
    private fun ints(a: JSONArray?): List<Int> = if (a == null) emptyList() else (0 until a.length()).map { a.getInt(it) }
    private fun strs(a: JSONArray?): List<String> = if (a == null) emptyList() else (0 until a.length()).map { a.getString(it) }
    private fun dbls(a: JSONArray?): List<Double> = if (a == null) emptyList() else (0 until a.length()).map { a.getDouble(it) }

    fun toJson(r: Rec): JSONObject {
        val o = JSONObject()
        o.put("id", r.id); o.put("type", r.type); o.put("date", r.date); o.put("endDate", r.endDate)
        o.put("title", r.title); o.put("body", r.body); o.put("done", r.done); o.put("mood", r.mood)
        o.put("time", r.time); o.put("endTime", r.endTime); o.put("place", r.place); o.put("day", r.day)
        o.put("color", r.color); o.put("bg", r.bg); o.put("flow", r.flow); o.put("quad", r.quad); o.put("weather", r.weather); o.put("spacing", r.spacing); o.put("leadDays", r.leadDays); o.put("remind", r.remind)
        o.put("deleted", r.deleted); o.put("updatedAt", r.updatedAt)
        val rd = JSONArray(); r.repeatDays.forEach { rd.put(it) }; o.put("repeatDays", rd)
        val dd = JSONArray(); r.doneDates.forEach { dd.put(it) }; o.put("doneDates", dd)
        val ph = JSONArray(); r.photos.forEach { ph.put(it) }; o.put("photos", ph)
        val ik = JSONArray()
        r.inks.forEach { s ->
            val so = JSONObject(); so.put("c", s.color); so.put("w", s.width.toDouble())
            val p = JSONArray(); s.pts.forEach { p.put(it) }; so.put("p", p); ik.put(so)
        }
        o.put("inks", ik)
        val sk = JSONArray()
        r.stickers.forEach { s ->
            val so = JSONObject(); so.put("e", s.emoji); so.put("x", s.x); so.put("y", s.y); sk.put(so)
        }
        o.put("stickers", sk)
        val nd = JSONArray()
        r.nodes.forEach { n ->
            val no = JSONObject(); no.put("i", n.id); no.put("t", n.text); no.put("x", n.x); no.put("y", n.y)
            no.put("c", n.color); no.put("p", n.parent); nd.put(no)
        }
        o.put("nodes", nd)
        return o
    }

    fun fromJson(o: JSONObject): Rec {
        val inkArr = o.optJSONArray("inks")
        val inks = if (inkArr == null) emptyList() else (0 until inkArr.length()).map { i ->
            val k = inkArr.getJSONObject(i)
            Ink(k.optLong("c", 0xFF333333), k.optDouble("w", 4.0).toFloat(), dbls(k.optJSONArray("p")))
        }
        val skArr = o.optJSONArray("stickers")
        val stickers = if (skArr == null) emptyList() else (0 until skArr.length()).map { i ->
            val k = skArr.getJSONObject(i)
            Sticker(k.optString("e", "🍓"), k.optDouble("x", 0.5), k.optDouble("y", 0.5))
        }
        val ndArr = o.optJSONArray("nodes")
        val nodes = if (ndArr == null) emptyList() else (0 until ndArr.length()).map { i ->
            val k = ndArr.getJSONObject(i)
            MNode(k.optString("i", ""), k.optString("t", ""), k.optDouble("x", 0.5), k.optDouble("y", 0.5),
                k.optLong("c", 0xFFF9A8B4), k.optString("p", ""))
        }
        return Rec(
            id = o.getString("id"), type = o.optString("type", "DIARY"), date = o.optString("date", ""),
            endDate = o.optString("endDate", ""), title = o.optString("title", ""), body = o.optString("body", ""),
            done = o.optBoolean("done", false), mood = o.optString("mood", ""), time = o.optString("time", ""),
            endTime = o.optString("endTime", ""), place = o.optString("place", ""), day = o.optInt("day", 1),
            color = o.optLong("color", 0xFFF9A8B4), bg = o.optLong("bg", 0xFFFFFFFF),
            repeatDays = if (o.has("repeatDays")) ints(o.optJSONArray("repeatDays")) else listOf(1, 2, 3, 4, 5, 6, 7),
            doneDates = strs(o.optJSONArray("doneDates")), flow = o.optInt("flow", 1), quad = o.optInt("quad", 0), weather = o.optString("weather", ""), spacing = o.optInt("spacing", 0), leadDays = o.optInt("leadDays", 0),
            remind = o.optBoolean("remind", false), photos = strs(o.optJSONArray("photos")),
            inks = inks, stickers = stickers, nodes = nodes, deleted = o.optBoolean("deleted", false),
            updatedAt = o.optLong("updatedAt", 0)
        )
    }
}
