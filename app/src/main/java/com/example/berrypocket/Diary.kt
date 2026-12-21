package com.example.berrypocket

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.os.Build
import android.provider.MediaStore
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

val MOOD_LIST = listOf(
    "😊" to "Happy", "😍" to "Loved", "😐" to "Meh", "😢" to "Sad",
    "😡" to "Angry", "😴" to "Tired", "🤩" to "Excited", "🤒" to "Sick"
)
val WEATHER_LIST = listOf(
    "☀️" to "Sunny", "⛅" to "Cloudy", "☁️" to "Overcast", "🌧️" to "Rainy",
    "⛈️" to "Stormy", "❄️" to "Snowy", "🌬️" to "Windy"
)
val PAPER_LIST = listOf(
    0xFFFFFFFFL to "Plain", 0xFFFFF8E1L to "Cream", 0xFFFCE4ECL to "Rose", 0xFFE8F5E9L to "Mint", 0xFFE3F2FDL to "Sky"
)
/** Nama jarak baris dan tinggi barisnya (sp). */
val SPACING_LIST = listOf("Normal" to 26, "Wide" to 36, "Tight" to 20)
const val PAGE_ASPECT = 0.8f
val MON3 = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
private val INK_DARK = Color(0xFF2B2230)
private val INK_SOFT = Color(0xFF6B6270)
private val PINK = Color(0xFFEC5B97)

fun moodLabel(e: String): String = MOOD_LIST.firstOrNull { it.first == e }?.second ?: ""
fun monthFull(d: LocalDate): String = d.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)

// ---------- elemen dekorasi kecil ----------

@Composable
fun PawIcon(color: Color, dp: Dp = 22.dp) {
    Canvas(Modifier.size(dp)) {
        val w = this.size.width
        drawCircle(color, w * 0.22f, Offset(w * 0.5f, w * 0.68f))
        drawCircle(color, w * 0.11f, Offset(w * 0.20f, w * 0.42f))
        drawCircle(color, w * 0.11f, Offset(w * 0.38f, w * 0.22f))
        drawCircle(color, w * 0.11f, Offset(w * 0.62f, w * 0.22f))
        drawCircle(color, w * 0.11f, Offset(w * 0.80f, w * 0.42f))
    }
}

/** Selotip washi bergaris miring. */
@Composable
fun Tape(a: Color, b: Color, modifier: Modifier = Modifier, w: Dp = 84.dp, h: Dp = 24.dp) {
    Canvas(modifier.size(w, h)) {
        val n = 8
        val sw = this.size.width / n
        val sk = this.size.height * 0.5f
        for (i in 0 until n) {
            val p = Path()
            val x0 = i * sw
            p.moveTo(x0 + sk, 0f); p.lineTo(x0 + sw + sk, 0f)
            p.lineTo(x0 + sw, this.size.height); p.lineTo(x0, this.size.height); p.close()
            drawPath(p, if (i % 2 == 0) a else b)
        }
    }
}

/** Kertas kotak-kotak. */
fun Modifier.gridPaper(line: Color = Color(0x22607D8B), step: Dp = 22.dp): Modifier = this.drawBehind {
    val s = step.toPx()
    var x = 0f
    while (x < size.width) { drawLine(line, Offset(x, 0f), Offset(x, size.height), 1f); x += s }
    var y = 0f
    while (y < size.height) { drawLine(line, Offset(0f, y), Offset(size.width, y), 1f); y += s }
}

fun pathOf(p: List<Double>, w: Float, h: Float): Path {
    val path = Path()
    for (i in 0 until p.size / 2) {
        val x = (p[i * 2] * w).toFloat()
        val y = (p[i * 2 + 1] * h).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    return path
}

private val PHOTO_SPOTS = listOf(
    Triple(0.16f, 0.30f, -6f), Triple(0.34f, 0.46f, 5f), Triple(0.10f, 0.58f, 4f), Triple(0.40f, 0.14f, -4f)
)

/** Halaman diary: kotak dengan tinggi minimal berbanding tetap, agar coretan sama di editor dan kartu. */
@Composable
fun PageBox(modifier: Modifier = Modifier, content: @Composable BoxScope.(Int, Int) -> Unit) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val minH = maxWidth / PAGE_ASPECT
        var sz by remember { mutableStateOf(IntSize.Zero) }
        Box(Modifier.fillMaxWidth().heightIn(min = minH).onSizeChanged { sz = it }) {
            content(sz.width, sz.height)
        }
    }
}

/** Foto polaroid, coretan, dan stiker (hanya tampil, tanpa interaksi). */
@Composable
fun PageDecor(r: Rec, w: Int, h: Int, modifier: Modifier = Modifier, showInks: Boolean = true, showStickers: Boolean = true) {
    val dens = LocalDensity.current
    Box(modifier) {
        val pw = with(dens) { (w * 0.52f).toDp() }
        r.photos.take(4).forEachIndexed { i, p ->
            val spot = PHOTO_SPOTS[i]
            val bmp = remember(p) { decodePhoto(p) }
            if (bmp != null) {
                Box(
                    Modifier.offset { IntOffset((w * spot.first).toInt(), (h * spot.second).toInt()) }
                        .width(pw).rotate(spot.third).shadow(4.dp, RoundedCornerShape(4.dp))
                        .background(Color.White).padding(6.dp)
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(), contentDescription = null,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1.35f), contentScale = ContentScale.Crop
                    )
                }
            }
        }
        if (showInks) {
            Canvas(Modifier.fillMaxSize()) {
                r.inks.forEach { ink ->
                    drawPath(
                        pathOf(ink.pts, w.toFloat(), h.toFloat()), Color(ink.color),
                        style = Stroke(ink.width * (w / 360f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }
        if (showStickers) r.stickers.forEach { s ->
            Text(s.emoji, fontSize = 32.sp, modifier = Modifier.offset { IntOffset((s.x * w).toInt(), (s.y * h).toInt()) })
        }
    }
}

// ---------- layar utama Diary ----------

@Composable
fun DiaryScreen(
    entries: List<Rec>, onWrite: (LocalDate, Boolean) -> Unit, onEdit: (Rec) -> Unit,
    onSettings: () -> Unit, modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    var calOpen by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf(1) }
    var anchor by remember { mutableStateOf(today) }
    var newestFirst by remember { mutableStateOf(true) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val byDate: Map<String, Rec> = remember(entries) {
        entries.groupBy { it.date }.mapValues { e -> e.value.maxByOrNull { it.updatedAt }!! }
    }
    val sorted = remember(entries, newestFirst) {
        val l = entries.sortedBy { it.date }
        if (newestFirst) l.reversed() else l
    }
    val sub: String = if (sorted.isEmpty()) "No pages yet" else {
        val idx = listState.firstVisibleItemIndex.coerceIn(0, sorted.lastIndex)
        val dd = Logic.parseDate(sorted[idx].date) ?: today
        val n = entries.count { e ->
            val x = Logic.parseDate(e.date)
            x != null && x.year == dd.year && x.month == dd.month
        }
        monthFull(dd) + " " + dd.year + " · " + n + (if (n == 1) " page" else " pages")
    }

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(16.dp, 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(52.dp).background(Color(0xFFFFE3EC), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) { Text("🍓", fontSize = 28.sp) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Diary", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                        Text(" 🐾", fontSize = 14.sp)
                    }
                    Text(sub, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
                Box(
                    Modifier.size(52.dp).shadow(4.dp, RoundedCornerShape(20.dp)).background(Color.White, RoundedCornerShape(20.dp))
                        .clickable { newestFirst = !newestFirst },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Urutan", tint = MaterialTheme.colorScheme.primary) }
                Spacer(Modifier.width(10.dp))
                val calBg = if (calOpen) MaterialTheme.colorScheme.primary else Color.White
                val calFg = if (calOpen) Color.White else MaterialTheme.colorScheme.primary
                Row(
                    Modifier.height(52.dp).shadow(4.dp, RoundedCornerShape(20.dp)).background(calBg, RoundedCornerShape(20.dp))
                        .clickable { calOpen = !calOpen }.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = "Kalender", tint = calFg)
                    Icon(if (calOpen) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = calFg)
                }
            }
            if (calOpen) {
                DiaryCalendar(
                    byDate, today, mode, { mode = it }, anchor, { anchor = it },
                    onRead = { e ->
                        val idx = sorted.indexOfFirst { it.id == e.id }
                        if (idx >= 0) scope.launch { listState.scrollToItem(idx) }
                        calOpen = false
                    },
                    onWrite = { d -> calOpen = false; onWrite(d, false) },
                    onCollapse = { calOpen = false }
                )
            }
            if (sorted.isEmpty()) {
                DiaryEmpty(onFinish = { onWrite(today, true) }, onPickDay = { calOpen = true })
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(16.dp, 10.dp, 16.dp, 110.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    items(sorted, key = { it.id }) { DiaryPageCard(it, onEdit) }
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            PawIcon(Color(0xFFF5B8C8), 16.dp)
                            Text("  That's every page so far  ", fontWeight = FontWeight.Bold, color = INK_SOFT)
                            PawIcon(Color(0xFFF5B8C8), 16.dp)
                        }
                    }
                }
            }
        }
        Box(
            Modifier.align(Alignment.BottomStart).padding(16.dp).size(48.dp)
                .shadow(4.dp, CircleShape).background(Color.White, CircleShape).clickable { onSettings() },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Filled.Settings, contentDescription = "Pengaturan", tint = MaterialTheme.colorScheme.primary) }
    }
}

@Composable
private fun DiaryEmpty(onFinish: () -> Unit, onPickDay: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(bottom = 80.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.padding(bottom = 36.dp)) {
            val shape = RoundedCornerShape(30.dp)
            Box(
                Modifier.size(290.dp, 210.dp).rotate(-2f).shadow(8.dp, shape).clip(shape)
                    .background(Color(0xFFFFF0F5))
                    .drawBehind {
                        listOf(0.30f, 0.50f, 0.68f, 0.84f).forEach { f ->
                            drawLine(Color(0xFFF5C6D6), Offset(0f, size.height * f), Offset(size.width, size.height * f), 3f)
                        }
                    }
                    .padding(24.dp)
            ) {
                Text("Dear diary,", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF2B6A8A))
                Text("today I…", Modifier.padding(top = 56.dp), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = INK_SOFT)
            }
            Tape(Color(0xFFF48FB1), Color(0xFFFFE0EA), Modifier.align(Alignment.TopCenter).offset(y = (-10).dp).rotate(-3f))
            Text("🐱", fontSize = 56.sp, modifier = Modifier.align(Alignment.BottomEnd).offset(x = 10.dp, y = 24.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            PawIcon(Color(0xFF7BB8D4), 18.dp)
            Text("  Dear diary, today I…", fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.height(14.dp))
        Text(
            "The first line is the hardest. Your kitty already wrote it for you — finish the sentence.",
            Modifier.padding(horizontal = 36.dp), textAlign = TextAlign.Center, lineHeight = 28.sp
        )
        Spacer(Modifier.height(26.dp))
        Button(
            onClick = onFinish, shape = RoundedCornerShape(50), modifier = Modifier.height(58.dp),
            contentPadding = PaddingValues(horizontal = 30.dp)
        ) {
            PawIcon(Color.White, 18.dp)
            Text("  Finish the sentence", fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
        TextButton(onClick = onPickDay) {
            Text("or pick another day", fontWeight = FontWeight.Bold, color = Color(0xFF3A8FB7))
        }
    }
}

// ---------- kartu halaman diary ----------

@Composable
private fun ActionPill(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier.shadow(2.dp, RoundedCornerShape(50)).background(Color.White, RoundedCornerShape(50))
            .clickable { onClick() }.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Text("  $label", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = INK_DARK)
    }
}

@Composable
private fun DiaryPageCard(r: Rec, onEdit: (Rec) -> Unit) {
    val ctx = LocalContext.current
    val d = Logic.parseDate(r.date) ?: LocalDate.now()
    val isToday = d == LocalDate.now()
    val shape = RoundedCornerShape(36.dp)
    Box(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Column(
            Modifier.fillMaxWidth().shadow(10.dp, shape).clip(shape).background(Color(r.bg)).gridPaper().padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(d.dayOfMonth.toString(), fontSize = 46.sp, fontWeight = FontWeight.ExtraBold, color = INK_DARK)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        (MON3[d.monthValue - 1] + " " + d.year).uppercase(), fontSize = 12.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 2.sp, color = INK_SOFT
                    )
                    Text(
                        if (isToday) "TODAY" else d.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH).uppercase(),
                        fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp,
                        color = if (isToday) Color(0xFF1E6A8A) else INK_SOFT
                    )
                }
                Spacer(Modifier.weight(1f))
                if (r.mood.isNotEmpty()) {
                    Row(
                        Modifier.shadow(2.dp, RoundedCornerShape(50)).background(Color(0xFFFFF8E1), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(r.mood, fontSize = 20.sp)
                        Text("  " + moodLabel(r.mood), fontWeight = FontWeight.Bold, color = Color(0xFF6B5300))
                    }
                    Spacer(Modifier.width(8.dp))
                }
                if (r.weather.isNotEmpty()) {
                    Box(
                        Modifier.size(40.dp).shadow(2.dp, CircleShape).background(Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Text(r.weather, fontSize = 20.sp) }
                }
            }
            Spacer(Modifier.height(14.dp))
            Canvas(Modifier.fillMaxWidth().height(3.dp)) {
                drawLine(
                    Color(0xFFF5B8C8), Offset(0f, 1.5f), Offset(this.size.width, 1.5f), 3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f))
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                PawIcon(PINK, 22.dp)
                Spacer(Modifier.width(10.dp))
                Text(r.title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = INK_DARK)
            }
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth().height(2.dp).background(Color(0xFFF5C6D6)))
            PageBox(Modifier.padding(top = 6.dp)) { w, h ->
                Text(
                    r.body, Modifier.fillMaxWidth().padding(vertical = 6.dp), fontSize = 17.sp,
                    lineHeight = SPACING_LIST[r.spacing.coerceIn(0, 2)].second.sp, color = INK_DARK
                )
                PageDecor(r, w, h, Modifier.fillMaxSize())
            }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.shadow(3.dp, RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
                        .clickable { onEdit(r) }.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PawIcon(Color.White, 14.dp)
                    Text("  Edit", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.weight(1f))
                ActionPill(Icons.Filled.Share, "Share") { shareDiary(ctx, r) }
                Spacer(Modifier.width(8.dp))
                ActionPill(Icons.Filled.Download, "Export") { exportDiaryPage(ctx, r) }
            }
        }
        Tape(Color(0xFFFFE066), Color(0xFFFFF3B0), Modifier.align(Alignment.TopStart).offset(x = 36.dp, y = (-12).dp).rotate(-3f))
    }
}

fun shareDiary(ctx: Context, r: Rec) {
    val text = (if (r.title.isNotEmpty()) r.title + "\n" else "") + r.date + "\n\n" + r.body
    val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }
    ctx.startActivity(Intent.createChooser(i, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** Simpan halaman sebagai gambar PNG di Pictures/BerryPocket (Android 10+). */
fun exportDiaryPage(ctx: Context, r: Rec) {
    if (Build.VERSION.SDK_INT < 29) {
        Toast.makeText(ctx, "Export gambar butuh Android 10 ke atas", Toast.LENGTH_SHORT).show(); return
    }
    try {
        val w = 1080; val h = 1440
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)
        c.drawColor(r.bg.toInt())
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = 0xFF2B2230.toInt(); p.textSize = 60f; p.isFakeBoldText = true
        c.drawText(r.title, 60f, 110f, p)
        p.textSize = 34f; p.isFakeBoldText = false; p.color = 0xFF6B6270.toInt()
        c.drawText(r.date + "  " + r.mood + " " + moodLabel(r.mood) + "  " + r.weather, 60f, 170f, p)
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG); tp.textSize = 44f; tp.color = 0xFF2B2230.toInt()
        val layout = StaticLayout.Builder.obtain(r.body, 0, r.body.length, tp, w - 120)
            .setLineSpacing(10f, 1f).build()
        c.save(); c.translate(60f, 220f); layout.draw(c); c.restore()
        val sp = Paint(Paint.ANTI_ALIAS_FLAG)
        sp.style = Paint.Style.STROKE; sp.strokeCap = Paint.Cap.ROUND; sp.strokeJoin = Paint.Join.ROUND
        r.inks.forEach { ink ->
            sp.color = ink.color.toInt(); sp.strokeWidth = ink.width * (w / 360f)
            val path = android.graphics.Path()
            for (i in 0 until ink.pts.size / 2) {
                val x = (ink.pts[i * 2] * w).toFloat(); val y = (ink.pts[i * 2 + 1] * h).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            c.drawPath(path, sp)
        }
        val ep = Paint(Paint.ANTI_ALIAS_FLAG); ep.textSize = 90f
        r.stickers.forEach { s -> c.drawText(s.emoji, (s.x * w).toFloat(), (s.y * h).toFloat() + 80f, ep) }
        val cv = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "BerryPocket-diary-" + r.date + ".png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/BerryPocket")
        }
        val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv)
        if (uri != null) {
            ctx.contentResolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            Toast.makeText(ctx, "Tersimpan di Pictures/BerryPocket", Toast.LENGTH_SHORT).show()
        }
    } catch (e: Exception) {
        Toast.makeText(ctx, "Gagal export", Toast.LENGTH_SHORT).show()
    }
}

// ---------- jendela kalender ----------

private class CalNav(val title: String, val prev: LocalDate, val next: LocalDate, val canNext: Boolean)

@Composable
private fun NavBtn(glyph: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).background(Color(0xFFFFE3EC).copy(alpha = if (enabled) 1f else 0.4f), RoundedCornerShape(16.dp))
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) { Text(glyph, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB0305F).copy(alpha = if (enabled) 1f else 0.4f)) }
}

@Composable
private fun DayCell(
    d: LocalDate?, byDate: Map<String, Rec>, today: LocalDate,
    onRead: (Rec) -> Unit, onWrite: (LocalDate) -> Unit, modifier: Modifier
) {
    Box(modifier.height(64.dp), contentAlignment = Alignment.Center) {
        if (d == null) return@Box
        val e = byDate[d.toString()]
        if (d.isAfter(today)) {
            Text(d.dayOfMonth.toString(), color = Color(0xFFCFC6D0), fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
        } else if (e != null) {
            val sel = d == today
            val sh = RoundedCornerShape(20.dp)
            Box(
                Modifier.size(58.dp).background(Color.White, sh)
                    .border(if (sel) 3.dp else 2.dp, if (sel) Color(0xFF7BB8D4) else Color(0xFFFFD6E3), sh)
                    .clickable { onRead(e) },
                contentAlignment = Alignment.Center
            ) {
                Text(if (e.mood.isEmpty()) "📔" else e.mood, fontSize = 28.sp)
                Box(
                    Modifier.align(Alignment.BottomEnd).offset(4.dp, 4.dp).size(22.dp)
                        .background(Color.White, CircleShape).border(2.dp, Color(0xFFF5D547), CircleShape),
                    contentAlignment = Alignment.Center
                ) { Text(d.dayOfMonth.toString(), fontSize = 10.sp, fontWeight = FontWeight.Bold) }
            }
        } else {
            Column(
                Modifier.size(48.dp).border(2.dp, if (d == today) Color(0xFF7BB8D4) else Color(0xFFF2C4D2), CircleShape)
                    .clickable { onWrite(d) },
                Arrangement.Center, Alignment.CenterHorizontally
            ) {
                Text(d.dayOfMonth.toString(), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("+", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF3A8FB7))
            }
        }
    }
}

@Composable
private fun YearMonthCard(ym: YearMonth, byDate: Map<String, Rec>, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.background(Color(0xFFFFF5F8), RoundedCornerShape(18.dp)).clickable { onClick() }.padding(10.dp)) {
        Text(MON3[ym.monthValue - 1], fontWeight = FontWeight.Bold, fontSize = 13.sp, color = INK_DARK)
        Canvas(Modifier.fillMaxWidth().height(52.dp).padding(top = 4.dp)) {
            val off = ym.atDay(1).dayOfWeek.value - 1
            val cw = this.size.width / 7f
            val ch = this.size.height / 6f
            val rr = minOf(cw, ch) * 0.32f
            for (i in 0 until ym.lengthOfMonth()) {
                val idx = off + i
                val has = byDate.containsKey(ym.atDay(i + 1).toString())
                drawCircle(
                    if (has) PINK else Color(0xFFE9DDE3), rr,
                    Offset((idx % 7 + 0.5f) * cw, (idx / 7 + 0.5f) * ch)
                )
            }
        }
    }
}

@Composable
private fun DiaryCalendar(
    byDate: Map<String, Rec>, today: LocalDate, mode: Int, onMode: (Int) -> Unit,
    anchor: LocalDate, onAnchor: (LocalDate) -> Unit,
    onRead: (Rec) -> Unit, onWrite: (LocalDate) -> Unit, onCollapse: () -> Unit
) {
    val shape = RoundedCornerShape(30.dp)
    val primary = MaterialTheme.colorScheme.primary
    val nav: CalNav = when (mode) {
        0 -> {
            val start = anchor.minusDays((anchor.dayOfWeek.value - 1).toLong())
            val end = start.plusDays(6)
            CalNav(
                start.dayOfMonth.toString() + " " + MON3[start.monthValue - 1] + " – " + end.dayOfMonth + " " + MON3[end.monthValue - 1],
                anchor.minusWeeks(1), anchor.plusWeeks(1), !start.plusWeeks(1).isAfter(today)
            )
        }
        1 -> CalNav(
            monthFull(anchor) + " " + anchor.year, anchor.minusMonths(1), anchor.plusMonths(1),
            !YearMonth.from(anchor).plusMonths(1).atDay(1).isAfter(today)
        )
        else -> CalNav(anchor.year.toString(), anchor.minusYears(1), anchor.plusYears(1), anchor.year < today.year)
    }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            .shadow(6.dp, shape).background(Color.White, shape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).background(Color(0xFFFFEEF3), RoundedCornerShape(50)).padding(4.dp)) {
                listOf("Week", "Month", "Year").forEachIndexed { i, n ->
                    Box(
                        Modifier.weight(1f).background(if (mode == i) primary else Color.Transparent, RoundedCornerShape(50))
                            .clickable { onMode(i) }.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) { Text(n, fontWeight = FontWeight.Bold, color = if (mode == i) Color.White else Color(0xFF5A4A55)) }
                }
            }
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier.size(48.dp).background(Color(0xFFF5EEF2), RoundedCornerShape(16.dp)).clickable { onCollapse() },
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Tutup") }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            NavBtn("‹", true) { onAnchor(nav.prev) }
            Text(nav.title, Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            NavBtn("›", nav.canNext) { onAnchor(nav.next) }
            Spacer(Modifier.width(8.dp))
            Row(
                Modifier.background(Color(0xFFF5EEF2), RoundedCornerShape(50)).clickable { onAnchor(today) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PawIcon(Color(0xFFF5B8C8), 14.dp)
                Text("  Today", fontWeight = FontWeight.Bold, color = Color(0xFF6B6270))
            }
        }
        if (mode != 2) {
            Row(Modifier.fillMaxWidth()) {
                listOf("M", "T", "W", "T", "F", "S", "S").forEach {
                    Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, color = Color(0xFF3B4A57))
                }
            }
        }
        when (mode) {
            0 -> {
                val start = anchor.minusDays((anchor.dayOfWeek.value - 1).toLong())
                Row(Modifier.fillMaxWidth()) {
                    for (i in 0..6) DayCell(start.plusDays(i.toLong()), byDate, today, onRead, onWrite, Modifier.weight(1f))
                }
            }
            1 -> {
                val ym = YearMonth.from(anchor)
                val cells: List<LocalDate?> = List<LocalDate?>(ym.atDay(1).dayOfWeek.value - 1) { null } +
                    (1..ym.lengthOfMonth()).map { ym.atDay(it) }
                cells.chunked(7).forEach { wk ->
                    Row(Modifier.fillMaxWidth()) {
                        for (i in 0..6) DayCell(wk.getOrNull(i), byDate, today, onRead, onWrite, Modifier.weight(1f))
                    }
                }
            }
            else -> {
                (0..3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (0..2).forEach { col ->
                            val m = row * 3 + col + 1
                            YearMonthCard(YearMonth.of(anchor.year, m), byDate, Modifier.weight(1f)) {
                                onAnchor(LocalDate.of(anchor.year, m, 1)); onMode(1)
                            }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text("😊", fontSize = 18.sp)
            Text("  Tap to read", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = INK_DARK)
            Spacer(Modifier.width(22.dp))
            Box(Modifier.size(24.dp).border(1.5.dp, Color(0xFFF2C4D2), CircleShape), contentAlignment = Alignment.Center) {
                Text("+", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF3A8FB7))
            }
            Text("  Tap to write", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = INK_DARK)
        }
    }
}
