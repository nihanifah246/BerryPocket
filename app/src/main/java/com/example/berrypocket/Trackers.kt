package com.example.berrypocket

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.YearMonth
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@Composable
fun HabitList(habits: List<Rec>, date: LocalDate, onEdit: (Rec) -> Unit, modifier: Modifier) {
    val ctx = LocalContext.current
    val ws = date.minusDays((date.dayOfWeek.value - 1).toLong())
    val names = listOf("S", "S", "R", "K", "J", "S", "M")
    LazyColumn(modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(habits, key = { it.id }) { h ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onEdit(h) },
                colors = CardDefaults.cardColors(containerColor = Color(h.color).copy(alpha = 0.3f))
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(h.title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                        Text("🔥 " + Logic.streak(h, LocalDate.now()) + " · " + Logic.rate(h, LocalDate.now()) + "%")
                        IconButton(onClick = { Actions.delete(ctx, h) }) { Icon(Icons.Default.Delete, contentDescription = "Hapus") }
                    }
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
                        for (i in 0..6) {
                            val d = ws.plusDays(i.toLong())
                            val ds = d.toString()
                            val on = d.dayOfWeek.value in h.repeatDays
                            val done = ds in h.doneDates
                            val fill = if (done) MaterialTheme.colorScheme.primary else if (on) Color.White else Color.Transparent
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(names[i])
                                Box(
                                    Modifier.size(34.dp).clip(CircleShape).background(fill)
                                        .clickable(enabled = on) {
                                            Actions.save(ctx, h.copy(doneDates = if (done) h.doneDates - ds else h.doneDates + ds))
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("" + d.dayOfMonth, color = if (done) Color.White else Color.Unspecified)
                                }
                            }
                        }
                    }
                    // Kalender cap bulanan: tiap hari yang selesai diberi stempel 🍓
                    val ym = YearMonth.from(date)
                    Text(
                        ym.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale("id")) + " " + ym.year,
                        style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp)
                    )
                    val cells: List<Int> = (0 until (ym.atDay(1).dayOfWeek.value - 1)).map { 0 } + (1..ym.lengthOfMonth()).toList()
                    cells.chunked(7).forEach { wk ->
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
                            for (i in 0..6) {
                                val dn = wk.getOrNull(i) ?: 0
                                Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                                    if (dn > 0) {
                                        if (ym.atDay(dn).toString() in h.doneDates) Text("🍓", fontSize = 16.sp)
                                        else Text("" + dn, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PeriodPanel(rs: List<Rec>) {
    val ctx = LocalContext.current
    val info = Logic.period(rs)
    val today = LocalDate.now()
    val fmt = DateTimeFormatter.ofPattern("d MMM")
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (info == null) {
                Text("Catat hari pertama haid untuk mulai prediksi.")
            } else {
                val days = ChronoUnit.DAYS.between(today, info.next)
                val rel = if (days >= 0) "$days hari lagi" else "terlambat ${-days} hari"
                Text("Haid berikutnya: " + info.next.format(fmt) + " (" + rel + ")", style = MaterialTheme.typography.titleSmall)
                Text("Masa subur (perkiraan): " + info.fertileFrom.format(fmt) + " – " + info.fertileTo.format(fmt))
                Text("Siklus rata-rata: " + info.cycle + " hari")
                Text("Perkiraan saja, bukan alat medis.", style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { Actions.save(ctx, Rec(type = "PERIOD", date = today.toString(), flow = 2)) }) { Text("Mulai hari ini") }
                OutlinedButton(onClick = {
                    val open = rs.filter { it.endDate.isEmpty() }.maxByOrNull { it.date }
                    if (open != null) Actions.save(ctx, open.copy(endDate = today.toString()))
                }) { Text("Selesai hari ini") }
            }
        }
    }
}

@Composable
fun TimetableGrid(lessons: List<Rec>, onEdit: (Rec) -> Unit, modifier: Modifier) {
    val names = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")
    Column(modifier.verticalScroll(rememberScrollState())) {
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (day in 1..7) {
                Column(Modifier.width(120.dp)) {
                    Text(names[day - 1], style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(bottom = 4.dp))
                    lessons.filter { it.day == day }.sortedBy { it.time }.forEach { l ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp).clickable { onEdit(l) },
                            colors = CardDefaults.cardColors(containerColor = Color(l.color).copy(alpha = 0.5f))
                        ) {
                            Column(Modifier.padding(8.dp)) {
                                Text(l.title, style = MaterialTheme.typography.titleSmall)
                                Text(l.time + "–" + l.endTime, style = MaterialTheme.typography.bodySmall)
                                if (l.place.isNotEmpty()) Text(l.place, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
