package com.example.berrypocket

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.UUID
import kotlin.math.cos
import kotlin.math.sin

/**
 * Peta Pikiran: pin hati yang bisa digeser, dihubungkan benang dari pin induk ke pin anak.
 * Ketuk pin = pilih, ketuk dua kali = ubah teks, seret = pindah.
 */
@Composable
fun MindMapEditor(nodes: List<MNode>, onChange: (List<MNode>) -> Unit) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    var sel by remember { mutableStateOf("") }
    var editId by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf("") }
    val cur by rememberUpdatedState(nodes)
    val cb by rememberUpdatedState(onChange)
    val thread = MaterialTheme.colorScheme.primary

    fun addNode() {
        if (cur.isEmpty()) {
            val n = MNode(UUID.randomUUID().toString(), "Ide utama", 0.4, 0.4, PALETTE[0], "")
            cb(listOf(n)); sel = n.id
            return
        }
        val parent = cur.find { it.id == sel } ?: cur.first()
        val k = cur.count { it.parent == parent.id }
        val ang = k * 1.1 + 0.3
        val n = MNode(
            UUID.randomUUID().toString(), "Pin baru",
            (parent.x + 0.25 * cos(ang)).coerceIn(0.02, 0.78),
            (parent.y + 0.22 * sin(ang)).coerceIn(0.02, 0.85),
            PALETTE[(k + 1) % PALETTE.size], parent.id
        )
        cb(cur + n); sel = n.id
    }

    fun removeSel() {
        if (sel.isEmpty()) return
        val gone = mutableSetOf(sel)
        var grew = true
        while (grew) {
            grew = false
            cur.forEach { if (it.parent in gone && it.id !in gone) { gone.add(it.id); grew = true } }
        }
        cb(cur.filter { it.id !in gone }); sel = ""
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { addNode() }) { Text("💗 Tambah pin") }
            OutlinedButton(onClick = {
                val n = cur.find { it.id == sel }
                if (n != null) { editId = n.id; draft = n.text }
            }, enabled = sel.isNotEmpty()) { Text("Ubah teks") }
            OutlinedButton(onClick = { removeSel() }, enabled = sel.isNotEmpty()) { Text("Hapus") }
        }
        Text(
            "Ketuk pin untuk memilih, ketuk 2x untuk mengubah teks, seret untuk memindah. Pin baru tersambung ke pin yang dipilih.",
            style = MaterialTheme.typography.bodySmall
        )
        Box(
            Modifier.fillMaxWidth().height(440.dp)
                .background(Color.White, RoundedCornerShape(16.dp))
                .onSizeChanged { size = it }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                cur.forEach { n ->
                    val p = cur.find { it.id == n.parent }
                    if (p != null) {
                        drawLine(
                            thread,
                            Offset((p.x * size.width + 40).toFloat(), (p.y * size.height + 20).toFloat()),
                            Offset((n.x * size.width + 40).toFloat(), (n.y * size.height + 20).toFloat()),
                            strokeWidth = 4f
                        )
                    }
                }
            }
            cur.forEach { n ->
                Column(
                    Modifier
                        .offset { IntOffset((n.x * size.width).toInt(), (n.y * size.height).toInt()) }
                        .pointerInput(n.id) {
                            detectTapGestures(
                                onTap = { sel = n.id },
                                onDoubleTap = { sel = n.id; editId = n.id; draft = n.text }
                            )
                        }
                        .pointerInput(n.id + "drag") {
                            detectDragGestures(onDragStart = { sel = n.id }) { change, d ->
                                change.consume()
                                if (size.width > 0 && size.height > 0) {
                                    cb(cur.map {
                                        if (it.id == n.id) it.copy(
                                            x = (it.x + d.x / size.width).coerceIn(0.0, 0.8),
                                            y = (it.y + d.y / size.height).coerceIn(0.0, 0.88)
                                        ) else it
                                    })
                                }
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("💗", fontSize = 26.sp)
                    val bd = if (n.id == sel) Modifier.border(2.dp, thread, RoundedCornerShape(10.dp)) else Modifier
                    Box(
                        bd.background(Color(n.color).copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) { Text(n.text, fontSize = 13.sp) }
                }
            }
        }
    }

    val ed = editId
    if (ed != null) {
        AlertDialog(
            onDismissRequest = { editId = null },
            title = { Text("Teks pin") },
            text = { OutlinedTextField(value = draft, onValueChange = { draft = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    cb(cur.map { if (it.id == ed) it.copy(text = draft) else it }); editId = null
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { editId = null }) { Text("Batal") } }
        )
    }
}
