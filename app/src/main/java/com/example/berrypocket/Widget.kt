package com.example.berrypocket

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle

class TodayWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val items = try { Repo.today() } catch (e: Exception) { emptyList() }
        provideContent {
            Column(GlanceModifier.fillMaxSize().background(Color(0xFFFFF4F0)).padding(12.dp)) {
                Text("🍓 Hari ini", style = TextStyle(fontWeight = FontWeight.Bold))
                if (items.isEmpty()) Text("Belum ada catatan")
                items.filter { it.type != RType.DIARY.name }.take(6).forEach {
                    Text((if (it.done) "✔ " else "• ") + it.title.ifEmpty { it.body.take(25) })
                }
            }
        }
    }
}

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = TodayWidget()
}
