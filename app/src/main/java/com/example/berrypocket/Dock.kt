package com.example.berrypocket

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Urutan dock seperti Girls Pocket. null = Schedule (kalender gabungan). Peta Pikiran hanya muncul bila dinyalakan di Pengaturan. */
val DOCK_ORDER: List<RType?> = listOf(
    null, RType.TODO, RType.DIARY, RType.MEMO, RType.HABIT, RType.PERIOD, RType.ANNIVERSARY, RType.TIMETABLE, RType.MIND
)

fun dockLabel(t: RType?): String = when (t) {
    null -> "Schedule"
    RType.TODO -> "To-Do"
    RType.DIARY -> "Diary"
    RType.MEMO -> "Memo"
    RType.HABIT -> "Habits"
    RType.PERIOD -> "Period"
    RType.ANNIVERSARY -> "Anniv."
    RType.TIMETABLE -> "Timetable"
    RType.MIND -> "Mind Map"
    RType.SCHEDULE -> "Schedule"
}

fun dockIcon(t: RType?, on: Boolean): ImageVector = when (t) {
    null, RType.SCHEDULE -> if (on) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
    RType.TODO -> if (on) Icons.Filled.Checklist else Icons.Outlined.Checklist
    RType.DIARY -> if (on) Icons.Filled.MenuBook else Icons.Outlined.MenuBook
    RType.MEMO -> if (on) Icons.Filled.StickyNote2 else Icons.Outlined.StickyNote2
    RType.HABIT -> if (on) Icons.Filled.TaskAlt else Icons.Outlined.TaskAlt
    RType.PERIOD -> if (on) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
    RType.ANNIVERSARY -> if (on) Icons.Filled.Cake else Icons.Outlined.Cake
    RType.TIMETABLE -> if (on) Icons.Filled.GridView else Icons.Outlined.GridView
    RType.MIND -> if (on) Icons.Filled.Psychology else Icons.Outlined.Psychology
}

/** Dock bawah: ikon garis, tab aktif ditandai lingkaran putih dan jejak kaki 🐾 sebagai pengganti label. */
@Composable
fun Dock(items: List<RType?>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f),
                RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
            )
            .navigationBarsPadding()
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { i, t ->
            val on = i == selected
            Column(
                Modifier.weight(1f).clickable(
                    interactionSource = remember { MutableInteractionSource() }, indication = null
                ) { onSelect(i) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                    if (on) Box(Modifier.size(44.dp).background(Color.White, CircleShape))
                    Icon(
                        dockIcon(t, on), contentDescription = dockLabel(t),
                        tint = if (on) MaterialTheme.colorScheme.primary else Color(0xFF3B4A57),
                        modifier = Modifier.size(24.dp)
                    )
                }
                Text(
                    if (on) "🐾" else dockLabel(t), fontSize = if (on) 11.sp else 9.sp, maxLines = 1,
                    color = Color(0xFF3B4A57)
                )
            }
        }
    }
}
