package com.example.berrypocket

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke as DrawStroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

@Composable
fun Root() {
    var user by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val l = FirebaseAuth.AuthStateListener { user = it.currentUser }
        Firebase.auth.addAuthStateListener(l)
        onDispose { Firebase.auth.removeAuthStateListener(l) }
    }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (user == null) AuthScreen() else Home()
    }
}

@Composable
fun AuthScreen() {
    var email by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(32.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        Text("🍓 BerryPocket", fontSize = 28.sp)
        Text("Masuk agar data tersinkron di hp & tablet", Modifier.padding(8.dp))
        OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true)
        OutlinedTextField(pw, { pw = it }, label = { Text("Password") }, singleLine = true)
        Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(8.dp)) {
            Button({ Firebase.auth.signInWithEmailAndPassword(email, pw).addOnFailureListener { msg = it.message ?: "" } }) { Text("Masuk") }
            OutlinedButton({ Firebase.auth.createUserWithEmailAndPassword(email, pw).addOnFailureListener { msg = it.message ?: "" } }) { Text("Daftar") }
        }
        Text(msg, color = Color.Red)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Home() {
    val records by remember { Repo.records() }.collectAsState(emptyList())
    var type by remember { mutableStateOf(RType.DIARY) }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var editing by remember { mutableStateOf<Record?>(null) }

    val ed = editing
    if (ed != null) { Editor(ed) { editing = null }; return }

    val ofType = records.filter { it.type == type.name }
    val shown = if (type == RType.ANNIVERSARY || type == RType.TIMETABLE) ofType
                else ofType.filter { it.date == date.toString() }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton({ editing = Record(type = type.name, date = date.toString()) }) { Icon(Icons.Default.Add, null) }
        }
    ) { pad ->
        BoxWithConstraints(Modifier.padding(pad).fillMaxSize()) {
            val wide = maxWidth >= 600.dp   // tablet: kalender & daftar berdampingan
            Column {
                ScrollableTabRow(type.ordinal, containerColor = Color.Transparent) {
                    RType.values().forEach { t -> Tab(type == t, { type = t }, text = { Text(t.emoji + " " + t.label) }) }
                }
                val marked = ofType.map { it.date }.toSet()
                if (wide) Row(Modifier.fillMaxSize()) {
                    MonthCalendar(date, marked, Modifier.weight(1f)) { date = it }
                    RecordList(shown, type, { editing = it }, Modifier.weight(1f))
                } else Column(Modifier.fillMaxSize()) {
                    MonthCalendar(date, marked, Modifier) { date = it }
                    RecordList(shown, type, { editing = it }, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun MonthCalendar(selected: LocalDate, marked: Set<String>, modifier: Modifier, onPick: (LocalDate) -> Unit) {
    var month by remember { mutableStateOf(YearMonth.from(selected)) }
    Column(modifier.padding(12.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            TextButton({ month = month.minusMonths(1) }) { Text("‹") }
            Text("${month.month} ${month.year}", style = MaterialTheme.typography.titleMedium)
            TextButton({ month = month.plusMonths(1) }) { Text("›") }
        }
        Row { listOf("M", "S", "S", "R", "K", "J", "S").forEach { Text(it, Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center) } }
        val first = month.atDay(1).dayOfWeek.value % 7
        val weeks = (first + month.lengthOfMonth() + 6) / 7
        for (w in 0 until weeks) Row {
            for (d in 0..6) {
                val day = w * 7 + d - first + 1
                Box(Modifier.weight(1f).height(44.dp), Alignment.Center) {
                    if (day in 1..month.lengthOfMonth()) {
                        val ld = month.atDay(day)
                        val isSel = ld == selected
                        Column(Modifier.clip(CircleShape).background(if (isSel) MaterialTheme.colorScheme.secondary else Color.Transparent)
                            .clickable { onPick(ld) }.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$day")
                            if (marked.contains(ld.toString())) Box(Modifier.size(5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecordList(items: List<Record>, type: RType, onEdit: (Record) -> Unit, modifier: Modifier) {
    LazyColumn(modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(items, key = { it.id }) { r ->
            Card(Modifier.fillMaxWidth().clickable { onEdit(r) }) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (type == RType.TODO || type == RType.HABIT)
                        Checkbox(r.done, { Repo.save(r.copy(done = it)) })
                    Column(Modifier.weight(1f)) {
                        Text((r.mood + " " + r.title.ifEmpty { r.body.take(30) }).trim(), style = MaterialTheme.typography.titleSmall)
                        if (r.extra.isNotEmpty()) Text(r.extra, style = MaterialTheme.typography.bodySmall)
                        if (type == RType.ANNIVERSARY) {
                            val d = LocalDate.parse(r.date); val now = LocalDate.now()
                            var next = d.withYear(now.year); if (next.isBefore(now)) next = next.plusYears(1)
                            Text("D-${ChronoUnit.DAYS.between(now, next)}")
                        }
                    }
                    IconButton({ Repo.delete(r) }) { Icon(Icons.Default.Delete, null) }
                }
            }
        }
    }
}

private val STICKERS = listOf("🍓", "🌸", "⭐", "💖", "🐱", "🌈", "☁️", "🎀")
private val PENS = listOf(0xFF333333, 0xFFE91E63, 0xFF2196F3, 0xFF4CAF50)
private val MOODS = listOf("😊", "😍", "😐", "😢", "😡", "😴")

@Composable
fun Editor(rec: Record, onClose: () -> Unit) {
    var r by remember { mutableStateOf(rec) }
    var pen by remember { mutableStateOf(PENS[0]) }
    val scope = rememberCoroutineScope()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) scope.launch { val url = Repo.uploadPhoto(uri); r = r.copy(photos = r.photos + url) }
    }
    val type = RType.valueOf(r.type)
    Column(Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            IconButton(onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
            Button({ Repo.save(r); onClose() }) { Text("Simpan") }
        }
        Text("${type.emoji} ${type.label} • ${r.date}")
        OutlinedTextField(r.title, { r = r.copy(title = it) }, Modifier.fillMaxWidth(), label = { Text("Judul") })
        when (type) {
            RType.SCHEDULE -> OutlinedTextField(r.extra, { r = r.copy(extra = it) }, Modifier.fillMaxWidth(), label = { Text("Jam (mis. 14:00)") })
            RType.PERIOD -> OutlinedTextField(r.extra, { r = r.copy(extra = it) }, Modifier.fillMaxWidth(), label = { Text("Level / gejala") })
            RType.TIMETABLE -> OutlinedTextField(r.extra, { r = r.copy(extra = it) }, Modifier.fillMaxWidth(), label = { Text("Hari & jam (mis. Senin 08:00-09:30)") })
            else -> {}
        }
        if (type == RType.DIARY || type == RType.MEMO)
            OutlinedTextField(r.body, { r = r.copy(body = it) }, Modifier.fillMaxWidth(), minLines = 5, label = { Text("Isi") })
        if (type == RType.DIARY) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                MOODS.forEach { m -> TextButton({ r = r.copy(mood = m) }) { Text(m, fontSize = 22.sp) } }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PENS.forEach { c -> Box(Modifier.size(28.dp).clip(CircleShape).background(Color(c)).clickable { pen = c }) }
                TextButton({ r = r.copy(strokes = r.strokes.dropLast(1)) }) { Text("Undo") }
            }
            DrawPad(r.strokes, r.stickers, pen, { r = r.copy(strokes = it) }, { r = r.copy(stickers = it) })
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                STICKERS.forEach { s -> TextButton({ r = r.copy(stickers = r.stickers + Sticker(s)) }, contentPadding = PaddingValues(4.dp)) { Text(s, fontSize = 24.sp) } }
            }
            OutlinedButton({ pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text("Tambah foto") }
            r.photos.forEach { AsyncImage(it, null, Modifier.fillMaxWidth().heightIn(max = 240.dp)) }
        }
    }
}

/** Kanvas tulisan tangan + stiker yang bisa digeser. Koordinat 0..1 agar sama di hp & tablet. */
@Composable
fun DrawPad(strokes: List<Stroke>, stickers: List<Sticker>, pen: Long, onStrokes: (List<Stroke>) -> Unit, onStickers: (List<Sticker>) -> Unit) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    var cur by remember { mutableStateOf<List<Double>>(emptyList()) }
    val st by rememberUpdatedState(strokes)
    val sk by rememberUpdatedState(stickers)
    val onS by rememberUpdatedState(onStrokes)
    val onK by rememberUpdatedState(onStickers)
    fun path(p: List<Double>) = Path().apply {
        for (i in 0 until p.size / 2) {
            val o = Offset((p[i * 2] * size.width).toFloat(), (p[i * 2 + 1] * size.height).toFloat())
            if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y)
        }
    }
    Box(Modifier.fillMaxWidth().height(320.dp).onSizeChanged { size = it }.background(Color.White)) {
        Canvas(Modifier.fillMaxSize().pointerInput(pen) {
            detectDragGestures(
                onDragStart = { o -> cur = listOf(o.x.toDouble() / size.width, o.y.toDouble() / size.height) },
                onDrag = { c, _ -> cur = cur + listOf(c.position.x.toDouble() / size.width, c.position.y.toDouble() / size.height) },
                onDragEnd = { onS(st + Stroke(pen, 4f, cur)); cur = emptyList() })
        }) {
            st.forEach { drawPath(path(it.pts), Color(it.color), style = DrawStroke(it.width * 2)) }
            if (cur.size >= 4) drawPath(path(cur), Color(pen), style = DrawStroke(8f))
        }
        sk.forEachIndexed { i, s ->
            Text(s.emoji, fontSize = 32.sp, modifier = Modifier
                .offset { IntOffset((s.x * size.width).toInt(), (s.y * size.height).toInt()) }
                .pointerInput(i) {
                    detectDragGestures { change, d ->
                        change.consume()
                        if (size.width > 0) onK(sk.toMutableList().also {
                            it[i] = it[i].copy(x = (it[i].x + d.x / size.width).coerceIn(0.0, 0.92),
                                               y = (it[i].y + d.y / size.height).coerceIn(0.0, 0.92))
                        })
                    }
                })
        }
    }
}
