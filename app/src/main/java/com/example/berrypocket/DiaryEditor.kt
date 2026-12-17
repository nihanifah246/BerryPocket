package com.example.berrypocket

import android.app.DatePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatLineSpacing
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale

private val INK = Color(0xFF2B2230)
private val SOFT = Color(0xFF6B6270)
private val BLUE = Color(0xFF7BB8D4)
private val BLUE_DARK = Color(0xFF1E6A8A)
private val PEN_COLORS: List<Long> = listOf(
    0xFF2B2230, 0xFFE91E63, 0xFFFF7043, 0xFFFFC107, 0xFF4CAF50, 0xFF2196F3, 0xFF9C27B0, 0xFF795548
)
/** Nama pena, pengali lebar, dan transparansi. */
private val PEN_KINDS = listOf(
    Triple("Gel pen", 1f, 1f), Triple("Pencil", 0.6f, 0.7f), Triple("Marker", 2.2f, 0.9f), Triple("Highlighter", 4f, 0.35f)
)
private val PEN_SIZES = listOf(2f, 4f, 8f)

private fun withAlpha(c: Long, a: Float): Long = (c and 0x00FFFFFFL) or ((a * 255).toInt().toLong() shl 24)

@Composable
private fun PillChip(onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.shadow(2.dp, RoundedCornerShape(50)).background(Color.White, RoundedCornerShape(50))
            .clickable { onClick() }.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, content = content
    )
}

/** Lapisan coretan di atas halaman. Hanya menerima sentuhan saat pena aktif. */
@Composable
private fun InkLayer(
    w: Int, h: Int, inks: List<Ink>, enabled: Boolean, eraser: Boolean, color: Long, width: Float,
    onBegin: () -> Unit, onInks: (List<Ink>) -> Unit
) {
    var cur by remember { mutableStateOf<List<Double>>(emptyList()) }
    val inksNow by rememberUpdatedState(inks)
    val beginNow by rememberUpdatedState(onBegin)
    val changeNow by rememberUpdatedState(onInks)
    val wNow by rememberUpdatedState(w)
    val hNow by rememberUpdatedState(h)

    fun eraseAt(o: Offset) {
        val reach = wNow * 0.05f
        val keep = inksNow.filter { s ->
            var hit = false
            for (i in 0 until s.pts.size / 2) {
                val dx = (s.pts[i * 2] * wNow).toFloat() - o.x
                val dy = (s.pts[i * 2 + 1] * hNow).toFloat() - o.y
                if (dx * dx + dy * dy < reach * reach) { hit = true; break }
            }
            !hit
        }
        if (keep.size != inksNow.size) changeNow(keep)
    }

    val touch = if (enabled) Modifier.pointerInput(eraser, color, width) {
        detectDragGestures(
            onDragStart = { o ->
                beginNow()
                if (eraser) eraseAt(o) else cur = listOf(o.x.toDouble() / wNow, o.y.toDouble() / hNow)
            },
            onDrag = { change, _ ->
                change.consume()
                if (eraser) eraseAt(change.position)
                else cur = cur + listOf(change.position.x.toDouble() / wNow, change.position.y.toDouble() / hNow)
            },
            onDragEnd = {
                if (!eraser && cur.size >= 4) changeNow(inksNow + Ink(color, width, cur))
                cur = emptyList()
            },
            onDragCancel = { cur = emptyList() }
        )
    } else Modifier

    Canvas(Modifier.fillMaxSize().then(touch)) {
        val sc = w / 360f
        inks.forEach {
            drawPath(pathOf(it.pts, w.toFloat(), h.toFloat()), Color(it.color), style = Stroke(it.width * sc, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        if (cur.size >= 4) {
            drawPath(pathOf(cur, w.toFloat(), h.toFloat()), Color(color), style = Stroke(width * sc, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun PenToolbar(
    kind: Int, onKind: (Int) -> Unit, eraser: Boolean, onEraser: (Boolean) -> Unit,
    sizeIdx: Int, onSize: () -> Unit, color: Long, showColors: Boolean, onColors: () -> Unit,
    onPickColor: (Long) -> Unit, onClose: () -> Unit
) {
    var kindMenu by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(30.dp)
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)) {
        Row(
            Modifier.fillMaxWidth().shadow(6.dp, shape).background(Color.White, shape).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                Row(
                    Modifier.background(if (eraser) Color.Transparent else Color(0xFFE3F1F7), RoundedCornerShape(20.dp))
                        .clickable { onEraser(false); kindMenu = true }.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, tint = BLUE_DARK, modifier = Modifier.size(20.dp))
                    Text("  " + PEN_KINDS[kind].first + " ⌄", fontWeight = FontWeight.Bold, color = BLUE_DARK)
                }
                DropdownMenu(expanded = kindMenu, onDismissRequest = { kindMenu = false }) {
                    PEN_KINDS.forEachIndexed { i, k ->
                        DropdownMenuItem(text = { Text(k.first) }, onClick = { onKind(i); kindMenu = false })
                    }
                }
            }
            Box(
                Modifier.padding(start = 6.dp).size(48.dp)
                    .background(if (eraser) Color(0xFFE3F1F7) else Color.Transparent, RoundedCornerShape(16.dp))
                    .clickable { onEraser(!eraser) },
                contentAlignment = Alignment.Center
            ) { Text("🧽", fontSize = 22.sp) }
            Box(Modifier.padding(horizontal = 8.dp).width(1.5.dp).height(30.dp).background(Color(0xFFDDE3E8)))
            Box(Modifier.weight(1f).height(48.dp).clickable { onSize() }, contentAlignment = Alignment.Center) {
                Box(Modifier.size((5 + sizeIdx * 4).dp).background(INK, CircleShape))
            }
            Box(Modifier.size(48.dp).clickable { onColors() }, contentAlignment = Alignment.Center) {
                Box(Modifier.size(34.dp).background(Color(color), CircleShape))
            }
            Box(
                Modifier.padding(start = 6.dp).size(46.dp).background(BLUE, CircleShape).clickable { onClose() },
                contentAlignment = Alignment.Center
            ) { Text("✕", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
        }
        if (showColors) {
            Row(
                Modifier.padding(top = 8.dp).shadow(4.dp, shape).background(Color.White, shape).padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PEN_COLORS.forEach { c ->
                    Box(
                        Modifier.size(30.dp).background(Color(c), CircleShape)
                            .then(if (c == color) Modifier.border(3.dp, BLUE, CircleShape) else Modifier)
                            .clickable { onPickColor(c) }
                    )
                }
            }
        }
    }
}

/** Layar menulis diary: mood, cuaca, kertas, jarak baris, pena, penghapus, undo/redo, foto, stiker. */
@Composable
fun DiaryEditor(rec: Rec, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    var r by remember {
        mutableStateOf(if (rec.id.isEmpty()) rec.copy(mood = rec.mood.ifEmpty { "😊" }, weather = rec.weather.ifEmpty { "☀️" }) else rec)
    }
    var penOpen by remember { mutableStateOf(false) }
    var eraser by remember { mutableStateOf(false) }
    var kind by remember { mutableStateOf(0) }
    var sizeIdx by remember { mutableStateOf(1) }
    var penColor by remember { mutableStateOf(PEN_COLORS[0]) }
    var showColors by remember { mutableStateOf(false) }
    var showStickers by remember { mutableStateOf(false) }
    var moodMenu by remember { mutableStateOf(false) }
    var weatherMenu by remember { mutableStateOf(false) }
    var paperMenu by remember { mutableStateOf(false) }
    var undo by remember { mutableStateOf<List<Pair<List<Ink>, List<Sticker>>>>(emptyList()) }
    var redo by remember { mutableStateOf<List<Pair<List<Ink>, List<Sticker>>>>(emptyList()) }

    fun snapshot() { undo = (undo + (r.inks to r.stickers)).takeLast(40); redo = emptyList() }
    fun doUndo() {
        val last = undo.lastOrNull() ?: return
        redo = redo + (r.inks to r.stickers); undo = undo.dropLast(1)
        r = r.copy(inks = last.first, stickers = last.second)
    }
    fun doRedo() {
        val last = redo.lastOrNull() ?: return
        undo = undo + (r.inks to r.stickers); redo = redo.dropLast(1)
        r = r.copy(inks = last.first, stickers = last.second)
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val enc = withContext(Dispatchers.IO) { encodePhoto(ctx, uri) }
                if (enc != null) r = r.copy(photos = r.photos + enc)
            }
        }
    }

    /** Ketik "- " atau "1. " lalu Enter: baris daftar berikutnya dibuat otomatis. */
    fun onBody(new: String) {
        val old = r.body
        var t = new
        if (new.length == old.length + 1 && new.endsWith("\n") && new.startsWith(old)) {
            val last = old.substringAfterLast("\n")
            val num = Regex("^(\\d+)\\. (.*)$").find(last)
            if (last == "- " || (num != null && num.groupValues[2].isEmpty())) {
                t = old.dropLast(last.length)
            } else if (last.startsWith("- ")) {
                t = new + "- "
            } else if (num != null) {
                t = new + (num.groupValues[1].toInt() + 1) + ". "
            }
        }
        r = r.copy(body = t)
    }

    val d = Logic.parseDate(r.date) ?: LocalDate.now()
    val isToday = d == LocalDate.now()
    val spacing = SPACING_LIST[r.spacing.coerceIn(0, 2)]
    val empty = r.title.isBlank() && r.body.isBlank() && r.inks.isEmpty() && r.photos.isEmpty() && r.stickers.isEmpty()

    Box(Modifier.fillMaxSize().background(Color(r.bg)).gridPaper()) {
        Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
            // --- bilah atas
            Row(Modifier.fillMaxWidth().padding(16.dp, 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.shadow(3.dp, RoundedCornerShape(50)).background(Color.White, RoundedCornerShape(50))
                        .clickable { onClose() }.padding(horizontal = 22.dp, vertical = 14.dp)
                ) { Text("Cancel", fontWeight = FontWeight.Bold) }
                Column(
                    Modifier.weight(1f).clickable {
                        DatePickerDialog(ctx, { _, y, m, day -> r = r.copy(date = LocalDate.of(y, m + 1, day).toString()) }, d.year, d.monthValue - 1, d.dayOfMonth).show()
                    },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PawIcon(BLUE, 14.dp)
                        Text("  " + d.dayOfMonth + " " + MON3[d.monthValue - 1], fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Text(
                        if (isToday) "TODAY" else d.dayOfWeek.getDisplayName(DateTextStyle.FULL, Locale.ENGLISH).uppercase(),
                        fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp, color = BLUE_DARK
                    )
                }
                Box(
                    Modifier.shadow(4.dp, RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
                        .clickable {
                            if (!empty) Actions.save(ctx, r.copy(title = r.title.trim()))
                            onClose()
                        }.padding(horizontal = 28.dp, vertical = 14.dp)
                ) { Text("Save", color = Color.White, fontWeight = FontWeight.Bold) }
            }
            // --- mood, cuaca, kertas, jarak baris
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    PillChip({ moodMenu = true }) {
                        Text(r.mood.ifEmpty { "😊" }, fontSize = 20.sp)
                        Text("  " + moodLabel(r.mood).ifEmpty { "Mood" }, fontWeight = FontWeight.Bold, color = Color(0xFF6B5300))
                    }
                    DropdownMenu(expanded = moodMenu, onDismissRequest = { moodMenu = false }) {
                        MOOD_LIST.forEach { (e, n) ->
                            DropdownMenuItem(text = { Text("$e  $n") }, onClick = { r = r.copy(mood = e); moodMenu = false })
                        }
                    }
                }
                Box {
                    PillChip({ weatherMenu = true }) {
                        Text(r.weather.ifEmpty { "☀️" }, fontSize = 20.sp)
                        Text("  " + (WEATHER_LIST.firstOrNull { it.first == r.weather }?.second ?: "Weather"), fontWeight = FontWeight.Bold, color = INK)
                    }
                    DropdownMenu(expanded = weatherMenu, onDismissRequest = { weatherMenu = false }) {
                        WEATHER_LIST.forEach { (e, n) ->
                            DropdownMenuItem(text = { Text("$e  $n") }, onClick = { r = r.copy(weather = e); weatherMenu = false })
                        }
                    }
                }
                Box {
                    PillChip({ paperMenu = true }) {
                        Box(Modifier.size(24.dp).background(Color(r.bg), CircleShape).border(2.dp, Color(0xFFEC5B97), CircleShape))
                        Text("  Paper", fontWeight = FontWeight.Bold, color = INK)
                    }
                    DropdownMenu(expanded = paperMenu, onDismissRequest = { paperMenu = false }) {
                        PAPER_LIST.forEach { (c, n) ->
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.size(20.dp).background(Color(c), CircleShape).border(1.dp, Color.Gray, CircleShape))
                                        Text("  $n")
                                    }
                                },
                                onClick = { r = r.copy(bg = c); paperMenu = false }
                            )
                        }
                    }
                }
                PillChip({ r = r.copy(spacing = (r.spacing + 1) % 3) }) {
                    Icon(Icons.Filled.FormatLineSpacing, contentDescription = null, tint = INK, modifier = Modifier.size(22.dp))
                    Text("  " + spacing.first, fontWeight = FontWeight.Bold, color = INK)
                }
            }
            if (penOpen) {
                PenToolbar(
                    kind, { kind = it }, eraser, { eraser = it }, sizeIdx, { sizeIdx = (sizeIdx + 1) % 3 },
                    penColor, showColors, { showColors = !showColors }, { penColor = it; showColors = false },
                    { penOpen = false; showColors = false }
                )
            }
            // --- halaman
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    PawIcon(Color(0xFFEC5B97), 26.dp)
                    Spacer(Modifier.width(12.dp))
                    BasicTextField(
                        value = r.title, onValueChange = { r = r.copy(title = it) },
                        textStyle = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = INK),
                        cursorBrush = SolidColor(INK), singleLine = true, modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            if (r.title.isEmpty()) {
                                Text("Give today a title", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = SOFT.copy(alpha = 0.7f))
                            }
                            inner()
                        }
                    )
                }
                Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(2.dp).background(Color(0xFFF5C6D6)))
                PageBox(Modifier.padding(top = 10.dp)) { w, h ->
                    BasicTextField(
                        value = r.body, onValueChange = { onBody(it) },
                        textStyle = TextStyle(fontSize = 17.sp, lineHeight = spacing.second.sp, color = INK),
                        cursorBrush = SolidColor(INK), modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        decorationBox = { inner ->
                            if (r.body.isEmpty()) {
                                Text("How was your day? (type \"- \" or \"1. \" for a list)", fontSize = 17.sp, color = SOFT.copy(alpha = 0.6f))
                            }
                            inner()
                        }
                    )
                    PageDecor(r, w, h, Modifier.fillMaxSize(), showInks = false, showStickers = false)
                    r.stickers.forEachIndexed { i, s ->
                        val mv = if (!penOpen) Modifier
                            .pointerInput(i, w, h) {
                                detectDragGestures(onDragStart = { snapshot() }) { change, dd ->
                                    change.consume()
                                    if (w > 0 && h > 0 && i < r.stickers.size) {
                                        val list = r.stickers.toMutableList()
                                        val old = list[i]
                                        list[i] = old.copy(
                                            x = (old.x + dd.x / w).coerceIn(0.0, 0.92),
                                            y = (old.y + dd.y / h).coerceIn(0.0, 0.92)
                                        )
                                        r = r.copy(stickers = list)
                                    }
                                }
                            }
                            .pointerInput(i + 1000) {
                                detectTapGestures(onLongPress = {
                                    snapshot(); r = r.copy(stickers = r.stickers.filterIndexed { j, _ -> j != i })
                                })
                            } else Modifier
                        Text(
                            s.emoji, fontSize = 32.sp,
                            modifier = Modifier.offset { IntOffset((s.x * w).toInt(), (s.y * h).toInt()) }.then(mv)
                        )
                    }
                    val pk = PEN_KINDS[kind]
                    InkLayer(
                        w, h, r.inks, penOpen, eraser, withAlpha(penColor, pk.third), PEN_SIZES[sizeIdx] * pk.second,
                        onBegin = { snapshot() }, onInks = { r = r.copy(inks = it) }
                    )
                }
                if (r.photos.isNotEmpty()) {
                    Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        r.photos.forEachIndexed { idx, p ->
                            val bmp = remember(p) { decodePhoto(p) }
                            if (bmp != null) {
                                Box(Modifier.size(64.dp)) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(), contentDescription = null,
                                        modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop
                                    )
                                    Box(
                                        Modifier.align(Alignment.TopEnd).size(22.dp).background(Color(0xCC000000), CircleShape)
                                            .clickable { r = r.copy(photos = r.photos.filterIndexed { i, _ -> i != idx }) },
                                        contentAlignment = Alignment.Center
                                    ) { Text("✕", color = Color.White, fontSize = 11.sp) }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(140.dp))
            }
        }
        // --- tray stiker + pil undo/redo
        Column(Modifier.align(Alignment.BottomStart).imePadding().systemBarsPadding().padding(16.dp)) {
            if (showStickers) {
                Row(
                    Modifier.padding(bottom = 10.dp).shadow(6.dp, RoundedCornerShape(24.dp))
                        .background(Color.White, RoundedCornerShape(24.dp)).horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    STICKER_CHOICES.forEach { e ->
                        Box(
                            Modifier.size(46.dp).clickable { snapshot(); r = r.copy(stickers = r.stickers + Sticker(e, 0.4, 0.3)) },
                            contentAlignment = Alignment.Center
                        ) { Text(e, fontSize = 26.sp) }
                    }
                }
            }
            Row(
                Modifier.shadow(8.dp, RoundedCornerShape(30.dp)).background(Color.White, RoundedCornerShape(30.dp)).padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(46.dp).clickable { doUndo() }, contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", tint = if (undo.isEmpty()) Color(0xFFB8C0C6) else INK)
                }
                Box(Modifier.size(46.dp).clickable { doRedo() }, contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo", tint = if (redo.isEmpty()) Color(0xFFB8C0C6) else INK)
                }
                Box(Modifier.padding(horizontal = 4.dp).width(1.5.dp).height(26.dp).background(Color(0xFFDDE3E8)))
                Box(
                    Modifier.size(46.dp).background(if (penOpen) Color(0xFFE3F1F7) else Color.Transparent, CircleShape)
                        .clickable { penOpen = !penOpen; showColors = false; if (penOpen) focus.clearFocus() },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.Edit, contentDescription = "Pena", tint = BLUE_DARK) }
                Box(
                    Modifier.size(46.dp).clickable {
                        if (r.photos.size < 4) picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    contentAlignment = Alignment.Center
                ) { Text("📷", fontSize = 20.sp) }
                Box(
                    Modifier.size(46.dp).background(if (showStickers) Color(0xFFE3F1F7) else Color.Transparent, CircleShape)
                        .clickable { showStickers = !showStickers },
                    contentAlignment = Alignment.Center
                ) { Text("🍓", fontSize = 20.sp) }
            }
        }
    }
}
