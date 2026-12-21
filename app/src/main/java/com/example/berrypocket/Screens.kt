package com.example.berrypocket

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.fillMaxHeight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun Root() {
    var unlocked by remember { mutableStateOf(Prefs.pin.isEmpty()) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (!unlocked) PinScreen { unlocked = true } else Home()
    }
}

@Composable
fun PinScreen(onOk: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var err by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(32.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        Text("🔒 Masukkan PIN", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = pin, onValueChange = { pin = it; err = false }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(), isError = err
        )
        Button(onClick = { if (pin == Prefs.pin) onOk() else err = true }, modifier = Modifier.padding(top = 12.dp)) { Text("Buka") }
    }
}

fun newRec(t: RType, d: LocalDate): Rec =
    Rec(type = t.name, date = d.toString(), day = d.dayOfWeek.value, color = PALETTE[t.ordinal % PALETTE.size])

@Composable
fun Home() {
    val ctx = LocalContext.current
    val all by Store.all.collectAsState()
    val records = remember(all) { all.filter { !it.deleted } }
    var tab by remember { mutableIntStateOf(0) }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var editing by remember { mutableStateOf<Rec?>(null) }
    var settings by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var events by remember { mutableStateOf<List<DevEvent>>(emptyList()) }
    var known by remember { mutableStateOf(setOf<String>()) }
    var decoDate by remember { mutableStateOf<LocalDate?>(null) }
    val deco = remember(records) { records.filter { it.type == "DECO" }.associateBy { it.date } }
    val decoEmoji = remember(deco) { deco.mapValues { it.value.mood } }
    val visible: List<RType?> = DOCK_ORDER.filter { it == null || it.name !in Prefs.hidden }
    val safeTab = tab.coerceIn(0, visible.size - 1)

    LaunchedEffect(month, settings) {
        events = if (CalendarSync.has(ctx)) {
            withContext(Dispatchers.IO) {
                try { CalendarSync.events(ctx, month.atDay(1), month.atEndOfMonth(), Prefs.calIds) }
                catch (e: Exception) { emptyList<DevEvent>() }
            }
        } else emptyList()
    }
    LaunchedEffect(all) {
        all.forEach { if (it.deleted) Reminder.cancel(ctx, it.id) else Reminder.schedule(ctx, it) }
        known = all.map { it.id }.toSet()
        Widgets.refresh(ctx)
    }
    BackHandler(enabled = settings || editing != null) { settings = false; editing = null }

    val ed = editing
    if (settings) {
        SettingsScreen { settings = false }
    } else if (ed != null && ed.type == "DIARY") {
        DiaryEditor(ed) { editing = null }
    } else if (ed != null && ed.type == "MEMO") {
        MemoEditor(ed) { editing = null }
    } else if (ed != null && ed.type != "TODO") {
        Editor(ed) { editing = null }
    } else {
        val type: RType? = visible[safeTab]
        val showCal = type == null || type == RType.DIARY || type == RType.MEMO ||
            type == RType.SCHEDULE || type == RType.TODO || type == RType.PERIOD
        val typeName: String? = type?.name
        val marked = remember(records, events, month, safeTab) {
            (1..month.lengthOfMonth()).map { month.atDay(it) }.filter { d ->
                Logic.itemsFor(d, records, typeName).isNotEmpty() ||
                    (typeName == null && events.any { e -> d.toString() in e.dates })
            }.map { it.toString() }.toSet()
        }
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = { Dock(visible, safeTab) { tab = it } },
            floatingActionButton = {
                FloatingActionButton(onClick = {
                    if (type == null) picking = true else editing = when (type) {
                        RType.TODO -> newRec(type, LocalDate.now())
                        RType.MEMO -> newMemo()
                        RType.DIARY -> records.firstOrNull { it.type == "DIARY" && it.date == LocalDate.now().toString() }
                            ?: newRec(type, LocalDate.now())
                        else -> newRec(type, date)
                    }
                }) { Icon(Icons.Default.Add, contentDescription = "Tambah") }
            }
        ) { pad ->
            BoxWithConstraints(Modifier.padding(pad).fillMaxSize()) {
                val wide = maxWidth >= 600.dp
                Column {
                    if (type == RType.TODO) {
                        TodoScreen(
                            records.filter { it.type == "TODO" },
                            onAdd = { q -> editing = newRec(RType.TODO, LocalDate.now()).copy(quad = q) },
                            onEdit = { editing = it }, onSettings = { settings = true },
                            modifier = Modifier.weight(1f)
                        )
                    } else if (type == RType.DIARY) {
                        DiaryScreen(
                            records.filter { it.type == "DIARY" },
                            onWrite = { d, starter ->
                                val ex = records.firstOrNull { it.type == "DIARY" && it.date == d.toString() }
                                editing = ex ?: newRec(RType.DIARY, d).let { n -> if (starter) n.copy(body = "Dear diary, today I ") else n }
                            },
                            onEdit = { editing = it }, onSettings = { settings = true },
                            modifier = Modifier.weight(1f)
                        )
                    } else if (type == RType.MEMO) {
                        MemoScreen(
                            records.filter { it.type == "MEMO" },
                            onNew = { c -> editing = newMemo(c) },
                            onEdit = { editing = it }, onSettings = { settings = true },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("🍓 BerryPocket", style = MaterialTheme.typography.titleLarge)
                        TextButton(onClick = { settings = true }) { Text("⚙ Pengaturan") }
                    }
                    if (type == RType.DIARY || type == RType.MEMO) {
                        OutlinedTextField(
                            value = query, onValueChange = { query = it },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                            singleLine = true, label = { Text("Cari") }
                        )
                    }
                    if (showCal && wide) {
                        Row(Modifier.fillMaxSize()) {
                            MonthCalendar(month, { month = it }, date, marked, decoEmoji, { decoDate = it }, Modifier.weight(1f)) { date = it }
                            TabBody(type, records, events, date, query, { editing = it }, Modifier.weight(1f))
                        }
                    } else {
                        Column(Modifier.fillMaxSize()) {
                            if (showCal) MonthCalendar(month, { month = it }, date, marked, decoEmoji, { decoDate = it }, Modifier) { date = it }
                            TabBody(type, records, events, date, query, { editing = it }, Modifier.weight(1f))
                        }
                    }
                    }
                }
            }
        }
        if (ed != null && ed.type == "TODO") TodoSheet(ed) { editing = null }
        val dd = decoDate
        if (dd != null) {
            AlertDialog(
                onDismissRequest = { decoDate = null },
                confirmButton = {
                    val ex = deco[dd.toString()]
                    if (ex != null) TextButton(onClick = { Actions.delete(ctx, ex); decoDate = null }) { Text("Hapus stiker") }
                },
                title = { Text("Stiker untuk " + dd.dayOfMonth + " " + dd.month.getDisplayName(java.time.format.TextStyle.FULL, Locale("id"))) },
                text = {
                    Column {
                        STICKER_CHOICES.chunked(5).forEach { row ->
                            Row {
                                row.forEach { e ->
                                    TextButton(onClick = {
                                        val ex = deco[dd.toString()]
                                        Actions.save(ctx, (ex ?: Rec(type = "DECO", date = dd.toString())).copy(mood = e))
                                        decoDate = null
                                    }) { Text(e, fontSize = 24.sp) }
                                }
                            }
                        }
                    }
                }
            )
        }
        if (picking) {
            AlertDialog(
                onDismissRequest = { picking = false },
                confirmButton = {},
                title = { Text("Tambah apa?") },
                text = {
                    Column {
                        RType.values().forEach { t ->
                            TextButton(onClick = { picking = false; editing = newRec(t, date) }) { Text(t.emoji + " " + t.label) }
                        }
                    }
                }
            )
        }
    }
}

@Composable
fun MonthCalendar(
    month: YearMonth, onMonth: (YearMonth) -> Unit, selected: LocalDate,
    marked: Set<String>, deco: Map<String, String>, onLong: (LocalDate) -> Unit,
    modifier: Modifier, onPick: (LocalDate) -> Unit
) {
    val mon = Prefs.weekMon
    Column(modifier.padding(12.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            TextButton(onClick = { onMonth(month.minusMonths(1)) }) { Text("‹") }
            Text(
                month.month.getDisplayName(java.time.format.TextStyle.FULL, Locale("id")) + " " + month.year,
                style = MaterialTheme.typography.titleMedium
            )
            TextButton(onClick = { onMonth(month.plusMonths(1)) }) { Text("›") }
        }
        val head = if (mon) listOf("S", "S", "R", "K", "J", "S", "M") else listOf("M", "S", "S", "R", "K", "J", "S")
        Row { head.forEach { Text(it, Modifier.weight(1f), textAlign = TextAlign.Center) } }
        val dow = month.atDay(1).dayOfWeek.value
        val first = if (mon) dow - 1 else dow % 7
        val weeks = (first + month.lengthOfMonth() + 6) / 7
        for (w in 0 until weeks) {
            Row {
                for (c in 0..6) {
                    val day = w * 7 + c - first + 1
                    Box(Modifier.weight(1f).height(56.dp), contentAlignment = Alignment.Center) {
                        if (day in 1..month.lengthOfMonth()) {
                            val ld = month.atDay(day)
                            val bgc = if (ld == selected) MaterialTheme.colorScheme.secondary
                            else if (ld == LocalDate.now()) MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                            else Color.Transparent
                            Column(
                                Modifier.clip(CircleShape).background(bgc)
                                    .pointerInput(ld) { detectTapGestures(onTap = { onPick(ld) }, onLongPress = { onLong(ld) }) }
                                    .padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("$day")
                                val em = deco[ld.toString()]
                                if (em != null) Text(em, fontSize = 14.sp)
                                else if (ld.toString() in marked) {
                                    Box(Modifier.size(5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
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
fun TabBody(
    type: RType?, records: List<Rec>, events: List<DevEvent>, date: LocalDate, query: String,
    onEdit: (Rec) -> Unit, modifier: Modifier
) {
    val typeName: String? = type?.name
    val now = LocalDate.now()
    if (type == RType.TIMETABLE) {
        TimetableGrid(records.filter { it.type == "TIMETABLE" }, onEdit, modifier)
    } else if (type == RType.HABIT) {
        HabitList(records.filter { it.type == "HABIT" }, date, onEdit, modifier)
    } else {
        val base: List<Rec> = if (typeName == null) {
            Logic.itemsFor(date, records)
        } else if (type == RType.ANNIVERSARY) {
            records.filter { it.type == "ANNIVERSARY" }
                .sortedBy { Logic.nextAnniv(it, now)?.first?.toEpochDay() ?: Long.MAX_VALUE }
        } else if ((type == RType.DIARY || type == RType.MEMO) && query.isNotBlank()) {
            records.filter { it.type == typeName && (it.title + it.body).contains(query, ignoreCase = true) }
                .sortedByDescending { it.date }
        } else if (type == RType.MIND) {
            records.filter { it.type == "MIND" }.sortedByDescending { it.updatedAt }
        } else if (type == RType.PERIOD) {
            records.filter { it.type == "PERIOD" }.sortedByDescending { it.date }
        } else {
            Logic.itemsFor(date, records, typeName)
        }
        val list: List<Rec> = if (type == RType.TODO) base.sortedBy { it.quad } else base
        val dayEvents = if (typeName == null) events.filter { date.toString() in it.dates } else emptyList()
        LazyColumn(modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (type == RType.PERIOD) item { PeriodPanel(records.filter { it.type == "PERIOD" }) }
            items(list, key = { it.id }) { ItemCard(it, date, onEdit) }
            items(dayEvents) { e ->
                Card(Modifier.fillMaxWidth()) { Text("📆 " + e.label + "  " + e.title, Modifier.padding(12.dp)) }
            }
            if (list.isEmpty() && dayEvents.isEmpty()) item { Text("Belum ada catatan", Modifier.padding(16.dp)) }
        }
    }
}

val STICKER_CHOICES = listOf("🍓","🌸","⭐","💖","🐱","🌈","☁️","🎀","🍰","🧸","🎂","✈️","📚","🎵","💧")

private val DAY_NAMES = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")

@Composable
fun ItemCard(r: Rec, date: LocalDate, onEdit: (Rec) -> Unit) {
    val ctx = LocalContext.current
    val t = RType.valueOf(r.type)
    val now = LocalDate.now()
    val sub: String = when (t) {
        RType.TODO -> QUADS[r.quad.coerceIn(0, 3)] + (if (r.time.isNotEmpty()) " · " + r.time else "")
        RType.SCHEDULE ->
            listOf(r.time, r.endTime).filter { it.isNotEmpty() }.joinToString("–") +
                (if (r.place.isNotEmpty()) " · " + r.place else "")
        RType.HABIT -> "🔥 " + Logic.streak(r, now)
        RType.ANNIVERSARY -> {
            val p = Logic.nextAnniv(r, now)
            if (p == null) "" else "D-" + ChronoUnit.DAYS.between(now, p.first) + " · ke-" + p.second
        }
        RType.PERIOD -> r.date + (if (r.endDate.isNotEmpty()) " → " + r.endDate else "") + " " + "💧".repeat(r.flow)
        RType.TIMETABLE -> DAY_NAMES[(r.day - 1).coerceIn(0, 6)] + " " + r.time + "–" + r.endTime + " " + r.place
        RType.DIARY -> (r.mood + " " + r.body.take(40)).trim()
        RType.MEMO -> r.body.take(60)
        RType.MIND -> r.nodes.size.toString() + " pin"
    }
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onEdit(r) },
        colors = CardDefaults.cardColors(containerColor = Color(r.color).copy(alpha = 0.3f))
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (t == RType.TODO) {
                Checkbox(checked = r.done, onCheckedChange = { Actions.save(ctx, r.copy(done = it)) })
            } else if (t == RType.HABIT) {
                val ds = date.toString()
                val on = ds in r.doneDates
                Checkbox(checked = on, onCheckedChange = {
                    Actions.save(ctx, r.copy(doneDates = if (on) r.doneDates - ds else r.doneDates + ds))
                })
            } else {
                Text(t.emoji, Modifier.padding(end = 8.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(if (r.title.isEmpty()) "(tanpa judul)" else r.title, style = MaterialTheme.typography.titleSmall)
                if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = { Actions.delete(ctx, r) }) { Icon(Icons.Default.Delete, contentDescription = "Hapus") }
        }
    }
}
