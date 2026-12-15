package com.example.berrypocket

data class Stroke(val color: Long = 0xFF333333, val width: Float = 4f, val pts: List<Double> = emptyList())
data class Sticker(val emoji: String = "🍓", val x: Double = 0.5, val y: Double = 0.5)

enum class RType(val label: String, val emoji: String) {
    DIARY("Diary", "📔"), MEMO("Memo", "📝"), SCHEDULE("Jadwal", "📅"), TODO("To-do", "✅"),
    HABIT("Habit", "🌱"), ANNIVERSARY("Anniversary", "🎂"), PERIOD("Period", "🩷"), TIMETABLE("Timetable", "🏫")
}

/** Satu model untuk semua tipe catatan; disimpan di users/{uid}/records */
data class Record(
    val id: String = "",
    val type: String = RType.DIARY.name,
    val date: String = "",          // ISO yyyy-MM-dd
    val title: String = "",
    val body: String = "",
    val done: Boolean = false,
    val mood: String = "",
    val extra: String = "",         // jam jadwal / level period / hari+jam timetable
    val photos: List<String> = emptyList(),
    val strokes: List<Stroke> = emptyList(),   // tulisan tangan (koordinat ternormalisasi 0..1)
    val stickers: List<Sticker> = emptyList(),
    val updatedAt: Long = 0
)
