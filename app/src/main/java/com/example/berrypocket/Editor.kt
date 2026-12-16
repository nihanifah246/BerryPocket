package com.example.berrypocket

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke as DrawStroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.LocalTime

val PALETTE: List<Long> = listOf(0xFFF9A8B4, 0xFFFFD59E, 0xFFFFF3A3, 0xFFB5EAD7, 0xFFA8D8F0, 0xFFD5B8F0)
private val PAPER: List<Long> = listOf(0xFFFFFFFF, 0xFFFFF8E1, 0xFFFCE4EC, 0xFFE8F5E9, 0xFFE3F2FD)
private val PENS: List<Long> = listOf(0xFF333333, 0xFFE91E63, 0xFF2196F3, 0xFF4CAF50)
private val STICKERS = listOf("🍓", "🌸", "⭐", "💖", "🐱", "🌈", "☁️", "🎀", "🍰", "🧸")
private val MOODS = listOf("😊", "😍", "😐", "😢", "😡", "😴")
private val DAY_LABELS = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

/** Foto dikecilkan (maks 800px, JPEG) lalu disimpan sebagai teks base64 agar ikut tersinkron tanpa Firebase Storage. */
fun encodePhoto(ctx: Context, uri: Uri): String? {
    try {
        val stream = ctx.contentResolver.openInputStream(uri) ?: return null
        val src = stream.use { BitmapFactory.decodeStream(it) } ?: return null
        val sc = 800f / maxOf(src.width, src.height).toFloat()
        val bmp = if (sc < 1f) Bitmap.createScaledBitmap(src, (src.width * sc).toInt(), (src.height * sc).toInt(), true) else src
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 55, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    } catch (e: Exception) {
        return null
    }
}

fun decodePhoto(s: String): Bitmap? {
    return try {
        val b = Base64.decode(s, Base64.NO_WRAP)
        BitmapFactory.decodeByteArray(b, 0, b.size)
    } catch (e: Exception) { null }
}

@Composable
fun DateBtn(label: String, value: String, onPick: (String) -> Unit) {
    val ctx = LocalContext.current
    OutlinedButton(onClick = {
        val d = Logic.parseDate(value) ?: LocalDate.now()
        DatePickerDialog(ctx, { _, y, m, day -> onPick(LocalDate.of(y, m + 1, day).toString()) }, d.year, d.monthValue - 1, d.dayOfMonth).show()
    }) { Text(label + ": " + (if (value.isEmpty()) "-" else value)) }
}

@Composable
fun TimeRow(label: String, value: String, onPick: (String) -> Unit) {
    val ctx = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = {
            val t: LocalTime = try { LocalTime.parse(value) } catch (e: Exception) { LocalTime.of(9, 0) }
            TimePickerDialog(ctx, { _, h, m -> onPick("%02d:%02d".format(h, m)) }, t.hour, t.minute, true).show()
        }) { Text(label + ": " + (if (value.isEmpty()) "-" else value)) }
        if (value.isNotEmpty()) TextButton(onClick = { onPick("") }) { Text("✕") }
    }
}

@Composable
fun ColorRow(selected: Long, colors: List<Long>, onPick: (Long) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        colors.forEach { c ->
            Box(
                Modifier.size(30.dp).clip(CircleShape).background(Color(c)).clickable { onPick(c) },
                contentAlignment = Alignment.Center
            ) { if (c == selected) Text("✓") }
        }
    }
}

@Composable
fun Editor(rec: Rec, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var r by remember { mutableStateOf(rec) }
    var pen by remember { mutableLongStateOf(PENS[0]) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val enc = withContext(Dispatchers.IO) { encodePhoto(ctx, uri) }
                if (enc != null) r = r.copy(photos = r.photos + enc)
            }
        }
    }
    val t = RType.valueOf(r.type)

    Column(
        Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali") }
            Button(onClick = { Actions.save(ctx, r); onClose() }) { Text("Simpan") }
        }
        Text(t.emoji + " " + t.label, style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(value = r.title, onValueChange = { r = r.copy(title = it) }, modifier = Modifier.fillMaxWidth(), label = { Text("Judul") })

        when (t) {
            RType.DIARY -> {
                DateBtn("Tanggal", r.date) { r = r.copy(date = it) }
                OutlinedTextField(value = r.body, onValueChange = { r = r.copy(body = it) }, modifier = Modifier.fillMaxWidth(), minLines = 4, label = { Text("Isi") })
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    MOODS.forEach { m -> TextButton(onClick = { r = r.copy(mood = m) }) { Text(m, fontSize = 22.sp) } }
                }
                Text("Kertas")
                ColorRow(r.bg, PAPER) { r = r.copy(bg = it) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pena")
                    PENS.forEach { c -> Box(Modifier.size(28.dp).clip(CircleShape).background(Color(c)).clickable { pen = c }) }
                    TextButton(onClick = { r = r.copy(inks = r.inks.dropLast(1)) }) { Text("Undo") }
                    TextButton(onClick = { r = r.copy(inks = emptyList()) }) { Text("Hapus") }
                }
                DrawPad(r.inks, r.stickers, pen, r.bg, { r = r.copy(inks = it) }, { r = r.copy(stickers = it) })
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    STICKERS.forEach { s ->
                        TextButton(onClick = { r = r.copy(stickers = r.stickers + Sticker(s)) }, contentPadding = PaddingValues(4.dp)) { Text(s, fontSize = 24.sp) }
                    }
                    TextButton(onClick = { r = r.copy(stickers = r.stickers.dropLast(1)) }) { Text("Undo") }
                }
                if (r.photos.size < 4) {
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text("Tambah foto (maks 4)") }
                }
                r.photos.forEachIndexed { idx, p ->
                    val bmp = remember(p) { decodePhoto(p) }
                    if (bmp != null) {
                        Image(bitmap = bmp.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp))
                        TextButton(onClick = { r = r.copy(photos = r.photos.filterIndexed { i, _ -> i != idx }) }) { Text("Hapus foto") }
                    }
                }
            }
            RType.MEMO -> {
                OutlinedTextField(value = r.body, onValueChange = { r = r.copy(body = it) }, modifier = Modifier.fillMaxWidth(), minLines = 6, label = { Text("Isi memo") })
                ColorRow(r.color, PALETTE) { r = r.copy(color = it) }
            }
            RType.SCHEDULE -> {
                DateBtn("Tanggal", r.date) { r = r.copy(date = it) }
                TimeRow("Mulai", r.time) { r = r.copy(time = it) }
                TimeRow("Selesai", r.endTime) { r = r.copy(endTime = it) }
                OutlinedTextField(value = r.place, onValueChange = { r = r.copy(place = it) }, modifier = Modifier.fillMaxWidth(), label = { Text("Lokasi") })
                OutlinedTextField(value = r.body, onValueChange = { r = r.copy(body = it) }, modifier = Modifier.fillMaxWidth(), minLines = 2, label = { Text("Catatan") })
                ColorRow(r.color, PALETTE) { r = r.copy(color = it) }
                Row(verticalAlignment = Alignment.CenterVertically) { Switch(checked = r.remind, onCheckedChange = { r = r.copy(remind = it) }); Text("  Ingatkan") }
                Text(
                    if (Prefs.exportCal > 0) "📆 Otomatis masuk ke Google Calendar pilihanmu" else "Aktifkan ekspor Google Calendar di Pengaturan",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            RType.TODO -> {
                DateBtn("Tanggal", r.date) { r = r.copy(date = it) }
                TimeRow("Jam", r.time) { r = r.copy(time = it) }
                Text("Taruh di mana")
                QUADS.forEachIndexed { i, q ->
                    FilterChip(selected = r.quad == i, onClick = { r = r.copy(quad = i) }, label = { Text(q + " (" + QUAD_HINT[i] + ")") })
                }
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = r.done, onCheckedChange = { r = r.copy(done = it) }); Text("Selesai") }
                Row(verticalAlignment = Alignment.CenterVertically) { Switch(checked = r.remind, onCheckedChange = { r = r.copy(remind = it) }); Text("  Ingatkan") }
            }
            RType.HABIT -> {
                Text("Ulangi pada")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    DAY_LABELS.forEachIndexed { i, n ->
                        val dv = i + 1
                        FilterChip(
                            selected = dv in r.repeatDays,
                            onClick = { r = r.copy(repeatDays = if (dv in r.repeatDays) r.repeatDays - dv else (r.repeatDays + dv).sorted()) },
                            label = { Text(n) }
                        )
                    }
                }
                DateBtn("Mulai", r.date) { r = r.copy(date = it) }
                TimeRow("Jam pengingat", r.time) { r = r.copy(time = it) }
                Row(verticalAlignment = Alignment.CenterVertically) { Switch(checked = r.remind, onCheckedChange = { r = r.copy(remind = it) }); Text("  Ingatkan") }
                ColorRow(r.color, PALETTE) { r = r.copy(color = it) }
            }
            RType.ANNIVERSARY -> {
                DateBtn("Tanggal", r.date) { r = r.copy(date = it) }
                Text("Pengingat")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    LEADS.forEach { (d, label) ->
                        FilterChip(selected = r.leadDays == d, onClick = { r = r.copy(leadDays = d, remind = true) }, label = { Text(label) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) { Switch(checked = r.remind, onCheckedChange = { r = r.copy(remind = it) }); Text("  Ingatkan") }
                ColorRow(r.color, PALETTE) { r = r.copy(color = it) }
            }
            RType.PERIOD -> {
                DateBtn("Mulai", r.date) { r = r.copy(date = it) }
                DateBtn("Selesai", r.endDate) { r = r.copy(endDate = it) }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (n in 1..3) FilterChip(selected = r.flow == n, onClick = { r = r.copy(flow = n) }, label = { Text("💧".repeat(n)) })
                }
                OutlinedTextField(value = r.body, onValueChange = { r = r.copy(body = it) }, modifier = Modifier.fillMaxWidth(), minLines = 3, label = { Text("Gejala / catatan") })
            }
            RType.MIND -> {
                MindMapEditor(r.nodes) { r = r.copy(nodes = it) }
            }
            RType.TIMETABLE -> {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    DAY_LABELS.forEachIndexed { i, n -> FilterChip(selected = r.day == i + 1, onClick = { r = r.copy(day = i + 1) }, label = { Text(n) }) }
                }
                TimeRow("Mulai", r.time) { r = r.copy(time = it) }
                TimeRow("Selesai", r.endTime) { r = r.copy(endTime = it) }
                OutlinedTextField(value = r.place, onValueChange = { r = r.copy(place = it) }, modifier = Modifier.fillMaxWidth(), label = { Text("Ruang kelas") })
                OutlinedTextField(value = r.body, onValueChange = { r = r.copy(body = it) }, modifier = Modifier.fillMaxWidth(), label = { Text("Guru") })
                Row(verticalAlignment = Alignment.CenterVertically) { Switch(checked = r.remind, onCheckedChange = { r = r.copy(remind = it) }); Text("  Ingatkan") }
                ColorRow(r.color, PALETTE) { r = r.copy(color = it) }
            }
        }
    }
}

/** Kanvas tulisan tangan + stiker yang bisa digeser. Koordinat 0..1 agar sama di hp & tablet. */
@Composable
fun DrawPad(
    inks: List<Ink>, stickers: List<Sticker>, pen: Long, paper: Long,
    onInks: (List<Ink>) -> Unit, onStickers: (List<Sticker>) -> Unit
) {
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var cur by remember { mutableStateOf<List<Double>>(emptyList()) }
    val curInks by rememberUpdatedState(inks)
    val curStickers by rememberUpdatedState(stickers)
    val cbInks by rememberUpdatedState(onInks)
    val cbStickers by rememberUpdatedState(onStickers)

    fun buildPath(p: List<Double>): Path {
        val path = Path()
        for (i in 0 until p.size / 2) {
            val x = (p[i * 2] * boxSize.width).toFloat()
            val y = (p[i * 2 + 1] * boxSize.height).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        return path
    }

    Box(Modifier.fillMaxWidth().height(320.dp).onSizeChanged { boxSize = it }.background(Color(paper))) {
        Canvas(
            Modifier.fillMaxSize().pointerInput(pen) {
                detectDragGestures(
                    onDragStart = { o ->
                        cur = listOf(o.x.toDouble() / boxSize.width, o.y.toDouble() / boxSize.height)
                    },
                    onDrag = { change, _ ->
                        cur = cur + listOf(change.position.x.toDouble() / boxSize.width, change.position.y.toDouble() / boxSize.height)
                    },
                    onDragEnd = {
                        if (cur.size >= 4) cbInks(curInks + Ink(pen, 4f, cur))
                        cur = emptyList()
                    }
                )
            }
        ) {
            curInks.forEach { drawPath(buildPath(it.pts), Color(it.color), style = DrawStroke(it.width * 2f)) }
            if (cur.size >= 4) drawPath(buildPath(cur), Color(pen), style = DrawStroke(8f))
        }
        curStickers.forEachIndexed { i, s ->
            Text(
                s.emoji, fontSize = 32.sp,
                modifier = Modifier
                    .offset { IntOffset((s.x * boxSize.width).toInt(), (s.y * boxSize.height).toInt()) }
                    .pointerInput(i) {
                        detectDragGestures { change, d ->
                            change.consume()
                            if (boxSize.width > 0 && boxSize.height > 0 && i < curStickers.size) {
                                val list = curStickers.toMutableList()
                                val old = list[i]
                                list[i] = old.copy(
                                    x = (old.x + d.x / boxSize.width).coerceIn(0.0, 0.92),
                                    y = (old.y + d.y / boxSize.height).coerceIn(0.0, 0.92)
                                )
                                cbStickers(list)
                            }
                        }
                    }
            )
        }
    }
}
