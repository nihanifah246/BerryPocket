package com.example.berrypocket

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.filled.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatLineSpacing
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

/** Enam warna kertas memo, warna teks/aksen, dan warna selotip. Urutannya sama dengan tombol "+" di layar kosong. */
val MEMO_PAPERS: List<Long> = listOf(0xFFFFEFA3, 0xFFFFD1E6, 0xFFC9EBD0, 0xFFD3E4FA, 0xFFE2D0F2, 0xFFFFDDB5)
val MEMO_ACCENT: List<Long> = listOf(0xFF6B5300, 0xFF9C2C5C, 0xFF1B5E3A, 0xFF1F4E8C, 0xFF5B2C8A, 0xFF8A4B00)
val MEMO_TAPE: List<Long> = listOf(0xFFFFD83D, 0xFFF06292, 0xFF66BB6A, 0xFF64B5F6, 0xFFAB7DE0, 0xFFFFB74D)
private val DARK = Color(0xFF2B2230)

fun paperIdx(c: Long): Int = MEMO_PAPERS.indexOf(c).let { if (it < 0) 0 else it }
fun newMemo(color: Long = MEMO_PAPERS[0]): Rec = newRec(RType.MEMO, LocalDate.now()).copy(color = color)

/** Latar bertitik-titik. */
fun Modifier.dotPaper(color: Color, step: Dp = 16.dp, radius: Dp = 1.2.dp): Modifier = this.drawBehind {
    val s = step.toPx()
    val rr = radius.toPx()
    var y = s / 2
    while (y < size.height) {
        var x = s / 2
        while (x < size.width) { drawCircle(color, rr, Offset(x, y)); x += s }
        y += s
    }
}

private fun dateLabel(d: String): String {
    val x = Logic.parseDate(d) ?: return ""
    val today = LocalDate.now()
    return when {
        x == today -> "Today"
        x == today.minusDays(1) -> "Yesterday"
        else -> MON3[x.monthValue - 1] + " " + x.dayOfMonth
    }
}

// ---------- layar daftar memo ----------

@Composable
fun MemoScreen(
    memos: List<Rec>, onNew: (Long) -> Unit, onEdit: (Rec) -> Unit, onSettings: () -> Unit, modifier: Modifier = Modifier
) {
    var grid by remember { mutableStateOf(true) }
    var cat by remember { mutableStateOf("") }
    val cats = remember(memos) { memos.map { it.place.trim() }.filter { it.isNotEmpty() }.distinct().sorted() }
    val active = if (cat in cats) cat else ""
    val shown = remember(memos, active) {
        memos.filter { active.isEmpty() || it.place.trim() == active }.sortedByDescending { it.updatedAt }
    }
    val sub = when (memos.size) { 0 -> "No notes yet"; 1 -> "1 little note"; else -> memos.size.toString() + " little notes" }
    val primary = MaterialTheme.colorScheme.primary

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
                        Text("Memo", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                        Text(" 🐾", fontSize = 14.sp)
                    }
                    Text(sub, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
                if (memos.isNotEmpty()) {
                    Row(
                        Modifier.shadow(3.dp, RoundedCornerShape(50)).background(Color.White, RoundedCornerShape(50)).padding(4.dp)
                    ) {
                        Box(
                            Modifier.size(width = 50.dp, height = 40.dp)
                                .background(if (grid) primary else Color.Transparent, RoundedCornerShape(50))
                                .clickable { grid = true },
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Filled.GridView, contentDescription = "Kotak", tint = if (grid) Color.White else primary.copy(alpha = 0.5f)) }
                        Box(
                            Modifier.size(width = 50.dp, height = 40.dp)
                                .background(if (!grid) primary else Color.Transparent, RoundedCornerShape(50))
                                .clickable { grid = false },
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Filled.ViewAgenda, contentDescription = "Daftar", tint = if (!grid) Color.White else primary.copy(alpha = 0.5f)) }
                    }
                }
            }
            if (memos.isEmpty()) {
                MemoEmpty(onNew)
            } else {
                if (cats.isNotEmpty()) {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        (listOf("") + cats).forEach { c ->
                            val sel = c == active
                            Box(
                                Modifier.background(if (sel) primary else Color.White, RoundedCornerShape(50))
                                    .clickable { cat = c }.padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    if (c.isEmpty()) "All" else "# $c", fontWeight = FontWeight.Bold, fontSize = 13.sp,
                                    color = if (sel) Color.White else DARK
                                )
                            }
                        }
                    }
                }
                if (grid) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 110.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        gridItems(shown, key = { it.id }) { MemoCard(it, true, shown.indexOf(it), onEdit) }
                        item(span = { GridItemSpan(maxLineSpan) }) { MemoFooter() }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 110.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(shown, key = { it.id }) { MemoCard(it, false, shown.indexOf(it), onEdit) }
                        item { MemoFooter() }
                    }
                }
            }
        }
        Box(
            Modifier.align(Alignment.BottomStart).padding(16.dp).size(48.dp)
                .shadow(4.dp, CircleShape).background(Color.White, CircleShape).clickable { onSettings() },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Filled.Settings, contentDescription = "Pengaturan", tint = primary) }
    }
}

@Composable
private fun MemoFooter() {
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        PawIcon(Color(0xFF9CCBE0), 16.dp)
        Text("  That's every note  ", fontWeight = FontWeight.Bold, color = Color(0xFF6B6270))
        PawIcon(Color(0xFF9CCBE0), 16.dp)
    }
}

@Composable
private fun MemoCard(r: Rec, compact: Boolean, i: Int, onEdit: (Rec) -> Unit) {
    val idx = paperIdx(r.color)
    val acc = Color(MEMO_ACCENT[idx])
    val shape = RoundedCornerShape(26.dp)
    var sz by remember { mutableStateOf(IntSize.Zero) }
    Box(Modifier.fillMaxWidth().padding(top = 10.dp).rotate(if (i % 2 == 0) -1.2f else 0.9f)) {
        Box(
            Modifier.fillMaxWidth().heightIn(min = if (compact) 120.dp else 150.dp)
                .shadow(6.dp, shape).background(Color(r.color), shape).border(3.dp, Color.White, shape).clip(shape)
                .dotPaper(acc.copy(alpha = 0.15f), 14.dp).clickable { onEdit(r) }.onSizeChanged { sz = it }
        ) {
            Column(Modifier.padding(16.dp, 22.dp, 16.dp, 38.dp)) {
                if (r.title.isNotEmpty()) {
                    Text(r.title, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = acc, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (r.body.isNotEmpty()) {
                    Text(
                        r.body, fontSize = 14.sp, color = DARK.copy(alpha = 0.85f), maxLines = if (compact) 5 else 9,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = if (r.title.isNotEmpty()) 4.dp else 0.dp)
                    )
                }
            }
            PageDecor(r, sz.width, sz.height, Modifier.fillMaxSize(), showInks = false)
            Row(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(16.dp, 0.dp, 14.dp, 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(dateLabel(r.date), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = acc)
                if (r.place.isNotBlank()) Text("  # " + r.place.trim(), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = acc.copy(alpha = 0.7f), maxLines = 1)
                Spacer(Modifier.weight(1f))
                PawIcon(acc.copy(alpha = 0.45f), 18.dp)
            }
        }
        Tape(
            Color(MEMO_TAPE[idx]), Color.White,
            Modifier.align(Alignment.TopCenter).offset(x = if (i % 2 == 0) 14.dp else (-10).dp, y = (-6).dp).rotate(if (i % 2 == 0) 2f else -3f),
            64.dp, 18.dp
        )
    }
}

// ---------- layar kosong ----------

@Composable
private fun FanPaper(idx: Int, rot: Float, dx: Dp, lines: Boolean) {
    val shape = RoundedCornerShape(24.dp)
    val acc = Color(MEMO_ACCENT[idx])
    Box(
        Modifier.offset(x = dx).rotate(rot).size(110.dp, 150.dp).shadow(6.dp, shape)
            .background(Color(MEMO_PAPERS[idx]), shape).border(3.dp, Color.White, shape).clip(shape)
            .dotPaper(acc.copy(alpha = 0.18f), 14.dp)
    ) {
        if (lines) {
            Column(Modifier.padding(16.dp, 34.dp)) {
                Box(Modifier.size(64.dp, 7.dp).background(acc.copy(alpha = 0.45f), CircleShape))
                Spacer(Modifier.height(8.dp))
                Box(Modifier.size(46.dp, 5.dp).background(acc.copy(alpha = 0.3f), CircleShape))
                Spacer(Modifier.height(6.dp))
                Box(Modifier.size(52.dp, 5.dp).background(acc.copy(alpha = 0.3f), CircleShape))
            }
        }
    }
}

@Composable
private fun MemoEmpty(onNew: (Long) -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(bottom = 70.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.size(340.dp, 190.dp), contentAlignment = Alignment.Center) {
            FanPaper(3, -12f, (-100).dp, true)
            FanPaper(4, 12f, 100.dp, false)
            FanPaper(2, -6f, (-52).dp, true)
            FanPaper(1, 6f, 52.dp, false)
            FanPaper(0, 0f, 0.dp, true)
            listOf(3 to (-100), 4 to 100, 2 to (-52), 1 to 52, 0 to 0).forEach { (idx, dx) ->
                Tape(
                    Color(MEMO_TAPE[idx]), Color.White,
                    Modifier.align(Alignment.TopCenter).offset(x = dx.dp, y = 12.dp).rotate(if (dx < 0) -4f else if (dx > 0) 4f else 0f),
                    56.dp, 16.dp
                )
            }
            Text("🐱", fontSize = 52.sp, modifier = Modifier.align(Alignment.BottomEnd).offset(x = 6.dp, y = 18.dp))
        }
        Spacer(Modifier.height(30.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            PawIcon(Color(0xFF7BB8D4), 18.dp)
            Text("  Ready to jot something down?", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.height(12.dp))
        Text("Passwords, gift ideas, the café you keep forgetting.", Modifier.padding(horizontal = 28.dp), textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Text("Pick a paper and we'll tape it up.", Modifier.padding(horizontal = 28.dp), textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MEMO_PAPERS.forEachIndexed { i, c ->
                val sh = RoundedCornerShape(18.dp)
                Box(
                    Modifier.size(52.dp).shadow(4.dp, sh).background(Color(c), sh).border(3.dp, Color.White, sh)
                        .clickable { onNew(c) },
                    contentAlignment = Alignment.Center
                ) { Text("+", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color(MEMO_ACCENT[i])) }
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            PawIcon(Color(0xFF9CCBE0), 14.dp)
            Text("  or tap the + below  ", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF6B6270))
            PawIcon(Color(0xFF9CCBE0), 14.dp)
        }
    }
}

// ---------- pengolah teks daftar ----------

private val BUL = Regex("^(\\s*)- (.*)$")
private val NUM = Regex("^(\\s*)(\\d+)\\. (.*)$")

private fun transform(tf: TextFieldValue, f: (List<String>) -> List<String>): TextFieldValue {
    val t = tf.text
    val a = tf.selection.min.coerceIn(0, t.length)
    val b = tf.selection.max.coerceIn(0, t.length)
    val s = if (a <= 0) 0 else t.lastIndexOf('\n', a - 1) + 1
    val e = t.indexOf('\n', b).let { if (it < 0) t.length else it }
    val out = f(t.substring(s, e).split("\n")).joinToString("\n")
    return TextFieldValue(t.substring(0, s) + out + t.substring(e), TextRange(s + out.length))
}

private fun stripMarker(l: String): String {
    val n = NUM.find(l)
    if (n != null) return n.groupValues[1] + n.groupValues[3]
    val b = BUL.find(l)
    if (b != null) return b.groupValues[1] + b.groupValues[2]
    return l
}

private fun toggleBullet(lines: List<String>): List<String> {
    val all = lines.all { BUL.matches(it) }
    return lines.map { l ->
        if (all) stripMarker(l) else {
            val base = stripMarker(l)
            val lead = base.takeWhile { it == ' ' }
            lead + "- " + base.drop(lead.length)
        }
    }
}

private fun toggleNumber(lines: List<String>): List<String> {
    val all = lines.all { NUM.matches(it) }
    return lines.mapIndexed { i, l ->
        if (all) stripMarker(l) else {
            val base = stripMarker(l)
            val lead = base.takeWhile { it == ' ' }
            lead + (i + 1) + ". " + base.drop(lead.length)
        }
    }
}

private fun indent(lines: List<String>): List<String> = lines.map { "  $it" }
private fun outdent(lines: List<String>): List<String> =
    lines.map { if (it.startsWith("  ")) it.drop(2) else if (it.startsWith(" ")) it.drop(1) else it }

// ---------- layar menulis memo ----------

@Composable
private fun ToolBtn(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(Modifier.size(46.dp).clickable { onClick() }, contentAlignment = Alignment.Center) { content() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoEditor(rec: Rec, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val all by Store.all.collectAsState()
    var r by remember { mutableStateOf(rec) }
    var tf by remember { mutableStateOf(TextFieldValue(rec.body, TextRange(rec.body.length))) }
    var showStickers by remember { mutableStateOf(false) }
    var showColors by remember { mutableStateOf(false) }
    var catSheet by remember { mutableStateOf(false) }
    var catText by remember { mutableStateOf(rec.place) }
    val isNew = rec.id.isEmpty()
    val idx = paperIdx(r.color)
    val acc = Color(MEMO_ACCENT[idx])
    val bg = lerp(Color.White, Color(r.color), 0.4f)
    val spacing = SPACING_LIST[r.spacing.coerceIn(0, 2)]
    val allCats = remember(all) { all.filter { !it.deleted && it.type == "MEMO" }.map { it.place.trim() }.filter { it.isNotEmpty() }.distinct() }
    val empty = r.title.isBlank() && tf.text.isBlank() && r.stickers.isEmpty()

    fun setBody(n: TextFieldValue) { tf = n; r = r.copy(body = n.text) }

    /** Enter di baris daftar: lanjutkan "- " atau nomor berikutnya; Enter di item kosong mengakhiri daftar. */
    fun onBodyChange(n: TextFieldValue) {
        val old = tf.text
        val t = n.text
        val c = n.selection.start
        var res = n
        if (n.selection.collapsed && t.length == old.length + 1 && c > 0 && t[c - 1] == '\n') {
            val ls = if (c - 1 <= 0) 0 else t.lastIndexOf('\n', c - 2) + 1
            val prev = t.substring(ls, c - 1)
            val bm = BUL.find(prev)
            val nm = NUM.find(prev)
            if ((bm != null && bm.groupValues[2].isEmpty()) || (nm != null && nm.groupValues[3].isEmpty())) {
                res = TextFieldValue(t.substring(0, ls) + t.substring(c), TextRange(ls))
            } else if (bm != null) {
                val ins = bm.groupValues[1] + "- "
                res = TextFieldValue(t.substring(0, c) + ins + t.substring(c), TextRange(c + ins.length))
            } else if (nm != null) {
                val ins = nm.groupValues[1] + (nm.groupValues[2].toInt() + 1) + ". "
                res = TextFieldValue(t.substring(0, c) + ins + t.substring(c), TextRange(c + ins.length))
            }
        }
        setBody(res)
    }

    Box(Modifier.fillMaxSize().background(bg).dotPaper(acc.copy(alpha = 0.28f), 22.dp, 1.6.dp)) {
        Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
            Row(Modifier.fillMaxWidth().padding(16.dp, 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.shadow(3.dp, RoundedCornerShape(50)).background(Color.White, RoundedCornerShape(50))
                        .clickable { onClose() }.padding(horizontal = 22.dp, vertical = 14.dp)
                ) { Text("Cancel", fontWeight = FontWeight.Bold) }
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    PawIcon(Color(0xFF7BB8D4), 16.dp)
                    Text("  " + (if (isNew) "New memo" else "Edit memo"), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                }
                Box(
                    Modifier.shadow(4.dp, RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
                        .clickable {
                            if (!empty) Actions.save(ctx, r.copy(title = r.title.trim(), body = tf.text))
                            onClose()
                        }.padding(horizontal = 28.dp, vertical = 14.dp)
                ) { Text("Save", color = Color.White, fontWeight = FontWeight.Bold) }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.End) {
                Row(
                    Modifier.shadow(2.dp, RoundedCornerShape(50)).background(Color.White, RoundedCornerShape(50))
                        .clickable { r = r.copy(spacing = (r.spacing + 1) % 3) }.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.FormatLineSpacing, contentDescription = null, tint = DARK, modifier = Modifier.size(22.dp))
                    Text("  " + spacing.first, fontWeight = FontWeight.Bold, color = DARK)
                }
            }
            // --- bilah alat
            val bar = RoundedCornerShape(28.dp)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp).shadow(4.dp, bar)
                    .background(Color.White.copy(alpha = 0.92f), bar).padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
            ) {
                ToolBtn({ setBody(transform(tf, ::toggleNumber)) }) { Icon(Icons.AutoMirrored.Filled.FormatListNumbered, "Numbered", tint = DARK) }
                ToolBtn({ setBody(transform(tf, ::toggleBullet)) }) { Icon(Icons.AutoMirrored.Filled.FormatListBulleted, "Bullets", tint = DARK) }
                ToolBtn({ setBody(transform(tf, ::outdent)) }) { Icon(Icons.AutoMirrored.Filled.FormatIndentDecrease, "Outdent", tint = DARK) }
                ToolBtn({ setBody(transform(tf, ::indent)) }) { Icon(Icons.AutoMirrored.Filled.FormatIndentIncrease, "Indent", tint = DARK) }
                Box(Modifier.width(1.5.dp).height(26.dp).background(Color(0xFFDDE3E8)))
                Box(
                    Modifier.border(2.dp, DARK, RoundedCornerShape(14.dp))
                        .background(if (showStickers) Color(0xFFE3F1F7) else Color.Transparent, RoundedCornerShape(14.dp))
                        .clickable { showStickers = !showStickers; showColors = false }.padding(horizontal = 12.dp, vertical = 9.dp)
                ) { Text("Stickers", fontWeight = FontWeight.Bold, fontSize = 14.sp) }
                Box(Modifier.width(1.5.dp).height(26.dp).background(Color(0xFFDDE3E8)))
                ToolBtn({ showColors = !showColors; showStickers = false }) {
                    Box(Modifier.size(34.dp).background(Color(r.color), CircleShape).border(2.5.dp, acc, CircleShape))
                }
                ToolBtn({ catText = r.place; catSheet = true }) { Icon(Icons.Filled.Sell, "Category", tint = if (r.place.isNotBlank()) acc else DARK) }
            }
            if (showColors) {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 4.dp).shadow(4.dp, RoundedCornerShape(24.dp))
                        .background(Color.White, RoundedCornerShape(24.dp)).padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MEMO_PAPERS.forEachIndexed { i, c ->
                        Box(
                            Modifier.size(34.dp).background(Color(c), CircleShape)
                                .border(if (c == r.color) 3.dp else 1.dp, if (c == r.color) Color(MEMO_ACCENT[i]) else Color(0x22000000), CircleShape)
                                .clickable { r = r.copy(color = c); showColors = false }
                        )
                    }
                }
            }
            if (showStickers) {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 4.dp).fillMaxWidth().shadow(4.dp, RoundedCornerShape(24.dp))
                        .background(Color.White, RoundedCornerShape(24.dp)).horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    STICKER_CHOICES.forEach { e ->
                        Box(
                            Modifier.size(46.dp).clickable { r = r.copy(stickers = r.stickers + Sticker(e, 0.45, 0.25)) },
                            contentAlignment = Alignment.Center
                        ) { Text(e, fontSize = 26.sp) }
                    }
                }
            }
            // --- judul dan isi
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    PawIcon(acc, 26.dp)
                    Spacer(Modifier.width(12.dp))
                    BasicTextField(
                        value = r.title, onValueChange = { r = r.copy(title = it) },
                        textStyle = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = acc),
                        cursorBrush = SolidColor(acc), singleLine = true, modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            if (r.title.isEmpty()) Text("Title", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = acc.copy(alpha = 0.45f))
                            inner()
                        }
                    )
                }
                PageBox(Modifier.padding(top = 14.dp)) { w, h ->
                    BasicTextField(
                        value = tf, onValueChange = { onBodyChange(it) },
                        textStyle = TextStyle(fontSize = 17.sp, lineHeight = spacing.second.sp, color = DARK),
                        cursorBrush = SolidColor(DARK), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        decorationBox = { inner ->
                            if (tf.text.isEmpty()) Text("Write something…", fontSize = 17.sp, color = DARK.copy(alpha = 0.4f))
                            inner()
                        }
                    )
                    r.stickers.forEachIndexed { i, s ->
                        Text(
                            s.emoji, fontSize = 32.sp,
                            modifier = Modifier.offset { IntOffset((s.x * w).toInt(), (s.y * h).toInt()) }
                                .pointerInput(i, w, h) {
                                    detectDragGestures { change, dd ->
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
                                    detectTapGestures(onLongPress = { r = r.copy(stickers = r.stickers.filterIndexed { j, _ -> j != i }) })
                                }
                        )
                    }
                }
                if (!isNew) {
                    TextButton(onClick = { Actions.delete(ctx, rec); onClose() }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Text("Delete memo", color = Color(0xFFD32F2F), fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(60.dp))
            }
        }
    }

    if (catSheet) {
        ModalBottomSheet(
            onDismissRequest = { catSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.White, shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        ) {
            Column(
                Modifier.navigationBarsPadding().imePadding().padding(horizontal = 20.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.background(Color(0xFFF6EEF2), RoundedCornerShape(50)).clickable { catSheet = false }
                            .padding(horizontal = 22.dp, vertical = 14.dp)
                    ) { Text("Cancel", fontWeight = FontWeight.Bold) }
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        PawIcon(Color(0xFF7BB8D4), 16.dp)
                        Text("  Category", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Box(
                        Modifier.background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
                            .clickable { r = r.copy(place = catText.trim()); catSheet = false }
                            .padding(horizontal = 26.dp, vertical = 14.dp)
                    ) { Text("Done", color = Color.White, fontWeight = FontWeight.Bold) }
                }
                Box(Modifier.fillMaxWidth().background(Color(0xFFEFF5F8), RoundedCornerShape(30.dp)).padding(horizontal = 26.dp, vertical = 22.dp)) {
                    BasicTextField(
                        value = catText, onValueChange = { catText = it }, singleLine = true,
                        textStyle = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = DARK),
                        cursorBrush = SolidColor(DARK), modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            if (catText.isEmpty()) Text("e.g. Gifts", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF9AA5AD))
                            inner()
                        }
                    )
                }
                if (allCats.isNotEmpty()) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        allCats.forEach { c ->
                            Box(
                                Modifier.background(Color(0xFFE3F1F7), RoundedCornerShape(50)).clickable { catText = c }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) { Text("# $c", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF1E6A8A)) }
                        }
                    }
                }
            }
        }
    }
}
