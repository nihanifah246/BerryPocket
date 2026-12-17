package com.example.berrypocket

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Warna empat kotak prioritas: latar, aksen, dan teks gelap. */
val QUAD_BG: List<Long> = listOf(0xFFFFCFE3, 0xFFDCCBF2, 0xFFFFD6AB, 0xFFC8EBCB)
val QUAD_ACCENT: List<Long> = listOf(0xFFEC5B97, 0xFF9B72D0, 0xFFFFA64D, 0xFF5DBB6A)
val QUAD_DARK: List<Long> = listOf(0xFF8E1650, 0xFF4A2A82, 0xFF8A4B00, 0xFF1B5E20)
val QUAD_SHORT = listOf("NOW", "PLAN", "PASS", "LATER")

private val REMINDERS = listOf(
    Triple("None", false, 0), Triple("On the day", true, 0),
    Triple("One day before", true, 1), Triple("One week before", true, 7)
)

/** Kartu bertepi bergelombang (scallop) dengan garis putus-putus di dalamnya. */
fun Modifier.scalloped(color: Color, scallop: Dp = 6.dp): Modifier = this.drawBehind {
    val r = scallop.toPx()
    drawRoundRect(
        color, topLeft = Offset(0f, r), size = Size(size.width, size.height - 2 * r),
        cornerRadius = CornerRadius(r * 2f)
    )
    var x = r
    while (x <= size.width - r + 0.5f) {
        drawCircle(color, r, Offset(x, r))
        drawCircle(color, r, Offset(x, size.height - r))
        x += 2 * r
    }
    val inset = r * 1.8f
    drawRoundRect(
        Color.White.copy(alpha = 0.85f), topLeft = Offset(inset, inset),
        size = Size(size.width - 2 * inset, size.height - 2 * inset),
        cornerRadius = CornerRadius(r * 1.6f),
        style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f)))
    )
}

@Composable
fun TodoScreen(
    todos: List<Rec>, onAdd: (Int) -> Unit, onEdit: (Rec) -> Unit, onSettings: () -> Unit, modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    var confirm by remember { mutableStateOf(false) }
    val open = todos.count { !it.done }
    val done = todos.count { it.done }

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
                        Text("To-Do", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                        Text(" 🐾", fontSize = 14.sp)
                    }
                    Text("$open open · $done done", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
                Box(
                    Modifier.size(48.dp).shadow(4.dp, CircleShape).background(Color.White, CircleShape)
                        .clickable { if (done > 0) confirm = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Delete, contentDescription = "Clear done",
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = if (done > 0) 1f else 0.35f)
                    )
                }
            }
            if (todos.isEmpty()) {
                TodoEmpty { onAdd(0) }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 100.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items((0..3).filter { q -> todos.any { it.quad.coerceIn(0, 3) == q } }) { q ->
                        QuadSection(q, todos.filter { it.quad.coerceIn(0, 3) == q }.sortedBy { it.done }, onAdd, onEdit)
                    }
                }
            }
        }
        Box(
            Modifier.align(Alignment.BottomStart).padding(16.dp).size(48.dp)
                .shadow(4.dp, CircleShape).background(Color.White, CircleShape).clickable { onSettings() },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Default.Settings, contentDescription = "Pengaturan", tint = MaterialTheme.colorScheme.primary) }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Clear finished tasks?") },
            text = { Text("$done done task(s) will be removed.") },
            confirmButton = {
                TextButton(onClick = {
                    todos.filter { it.done }.forEach { Actions.delete(ctx, it) }; confirm = false
                }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun TodoEmpty(onAddFirst: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(bottom = 80.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Box {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                (0..2 step 2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        (row..row + 1).forEach { i ->
                            Box(Modifier.size(width = 132.dp, height = 84.dp).scalloped(Color(QUAD_BG[i]), 5.dp).padding(14.dp)) {
                                Text(
                                    QUAD_SHORT[i], Modifier.align(Alignment.TopStart), fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp, color = Color(QUAD_DARK[i])
                                )
                                Box(
                                    Modifier.align(Alignment.BottomCenter).size(30.dp, 5.dp)
                                        .background(Color(QUAD_ACCENT[i]), CircleShape)
                                )
                            }
                        }
                    }
                }
            }
            Text("🍓", fontSize = 44.sp, modifier = Modifier.align(Alignment.BottomEnd).offset(x = 22.dp, y = 14.dp))
        }
        Spacer(Modifier.height(36.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🐾 ", fontSize = 16.sp)
            Text("Four places for everything", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.height(14.dp))
        Text(
            "Drop a task into Do Now, Plan, Delegate or Later —\nand let the order tell you what to pick up.",
            Modifier.padding(horizontal = 32.dp), textAlign = TextAlign.Center, lineHeight = 28.sp,
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onAddFirst, shape = RoundedCornerShape(50),
            modifier = Modifier.height(58.dp), contentPadding = PaddingValues(horizontal = 32.dp)
        ) { Text("🐾  Add your first task", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun QuadSection(q: Int, list: List<Rec>, onAdd: (Int) -> Unit, onEdit: (Rec) -> Unit) {
    Column(Modifier.fillMaxWidth().scalloped(Color(QUAD_BG[q])).padding(horizontal = 20.dp, vertical = 24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(QUADS[q], fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    QUAD_HINT[q].uppercase(), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp, color = Color(QUAD_DARK[q])
                )
            }
            Box(Modifier.size(32.dp).background(Color(QUAD_DARK[q]), CircleShape), contentAlignment = Alignment.Center) {
                Text(list.size.toString(), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier.size(38.dp).background(Color.White, CircleShape).clickable { onAdd(q) },
                contentAlignment = Alignment.Center
            ) { Text("+", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
        }
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            list.forEach { TaskRow(it, q, onEdit) }
        }
    }
}

@Composable
private fun TaskRow(r: Rec, q: Int, onEdit: (Rec) -> Unit) {
    val ctx = LocalContext.current
    val accent = Color(QUAD_ACCENT[q])
    Row(
        Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.92f), RoundedCornerShape(26.dp))
            .clickable { onEdit(r) }.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(30.dp).border(2.dp, accent, CircleShape)
                .background(if (r.done) accent else Color.Transparent, CircleShape)
                .clickable { Actions.save(ctx, r.copy(done = !r.done)) },
            contentAlignment = Alignment.Center
        ) { if (r.done) Text("✓", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.width(12.dp))
        Text(
            if (r.title.isEmpty()) "(untitled)" else r.title, Modifier.weight(1f), fontWeight = FontWeight.SemiBold,
            textDecoration = if (r.done) TextDecoration.LineThrough else TextDecoration.None,
            color = if (r.done) Color.Gray else Color(0xFF2B2230)
        )
        if (r.remind && !r.done) Text("🔔", fontSize = 13.sp)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("🐾 ", fontSize = 10.sp)
        Text(text, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp, color = Color(0xFF6B6270))
    }
}

@Composable
private fun QuadOption(i: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    val bg = if (selected) Modifier.background(Brush.verticalGradient(listOf(Color(QUAD_BG[i]), Color(QUAD_ACCENT[i]))), shape)
    else Modifier.background(Color.White, shape).border(1.5.dp, Color(0xFFDDE8EE), shape)
    Row(
        modifier.then(bg).clickable { onClick() }.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(34.dp).background(if (selected) Color.White else Color(QUAD_BG[i]), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) Text("🐾", fontSize = 14.sp)
            else Box(Modifier.size(14.dp).background(Color(QUAD_ACCENT[i]), CircleShape))
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(QUADS[i], fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = if (selected) Color(QUAD_DARK[i]) else Color(0xFF2B2230))
            Text(QUAD_HINT[i], fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp, color = Color(QUAD_DARK[i]).copy(alpha = 0.8f), maxLines = 1)
        }
    }
}

/** Jendela "New task" dari bawah layar: kartu tugas, pilihan 4 kotak, pengingat, dan tanggal. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoSheet(rec: Rec, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var r by remember { mutableStateOf(rec) }
    val isNew = rec.id.isEmpty()
    val q = r.quad.coerceIn(0, 3)
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (isNew) { try { fr.requestFocus() } catch (e: Exception) { } } }

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.background(Color(0xFFF6EEF2), RoundedCornerShape(50)).clickable { onClose() }
                        .padding(horizontal = 22.dp, vertical = 14.dp)
                ) { Text("Cancel", fontWeight = FontWeight.Bold) }
                Text(
                    "🐾 " + (if (isNew) "New task" else "Edit task"), Modifier.weight(1f),
                    textAlign = TextAlign.Center, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold
                )
                val ok = r.title.isNotBlank()
                Box(
                    Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = if (ok) 1f else 0.45f), RoundedCornerShape(50))
                        .clickable(enabled = ok) {
                            Actions.save(ctx, r.copy(title = r.title.trim(), color = QUAD_ACCENT[q]))
                            onClose()
                        }
                        .padding(horizontal = 26.dp, vertical = 14.dp)
                ) { Text("Save", color = Color.White, fontWeight = FontWeight.Bold) }
            }

            SectionLabel("TASK")
            Box(Modifier.fillMaxWidth().heightIn(min = 120.dp).scalloped(Color(QUAD_BG[q])).padding(horizontal = 26.dp, vertical = 30.dp)) {
                Row(Modifier.align(Alignment.TopStart), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(30.dp).border(2.5.dp, Color(QUAD_ACCENT[q]), CircleShape))
                    Spacer(Modifier.width(14.dp))
                    BasicTextField(
                        value = r.title, onValueChange = { r = r.copy(title = it) },
                        textStyle = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF2B2230)),
                        cursorBrush = SolidColor(Color(QUAD_DARK[q])),
                        modifier = Modifier.fillMaxWidth().focusRequester(fr),
                        decorationBox = { inner ->
                            if (r.title.isEmpty()) Text("What needs doing?", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(QUAD_DARK[q]).copy(alpha = 0.4f))
                            inner()
                        }
                    )
                }
                Text(
                    QUAD_HINT[q].uppercase().replace(" · ", " · "), Modifier.align(Alignment.BottomEnd),
                    fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp, color = Color(QUAD_DARK[q])
                )
            }

            SectionLabel("WHERE IT GOES")
            (0..3).chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { i -> QuadOption(i, q == i, Modifier.weight(1f)) { r = r.copy(quad = i) } }
                }
            }

            SectionLabel("REMINDER")
            REMINDERS.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { (label, on, lead) ->
                        val sel = r.remind == on && (!on || r.leadDays == lead)
                        val shape = RoundedCornerShape(30.dp)
                        Box(
                            Modifier.weight(1f).height(54.dp)
                                .background(if (sel) Color(0xFFEAF4F8) else Color.White, shape)
                                .border(2.dp, if (sel) Color(0xFF7BB8D4) else Color(0xFFDDE8EE), shape)
                                .clickable { r = r.copy(remind = on, leadDays = lead) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, fontWeight = FontWeight.Bold, color = if (sel) Color(0xFF1E6A8A) else Color(0xFF2B2230))
                        }
                    }
                }
            }

            SectionLabel("DUE")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                DateBtn("Date", r.date) { r = r.copy(date = it) }
                TimeRow("Time", r.time) { r = r.copy(time = it) }
            }

            if (!isNew) {
                TextButton(onClick = { Actions.delete(ctx, rec); onClose() }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Delete task", color = Color(0xFFD32F2F), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
