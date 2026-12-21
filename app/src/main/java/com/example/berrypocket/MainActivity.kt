package com.example.berrypocket

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.Color

object Themes {
    val names = listOf("Strawberry", "Peach", "Lavender", "Mint")
    private val primary = listOf(0xFFE5566D, 0xFFF08A4B, 0xFF8E6BD1, 0xFF3FA98B)
    private val second = listOf(0xFFF9A8B4, 0xFFFFCBA4, 0xFFD5C2F5, 0xFFB5EAD7)
    private val bg = listOf(0xFFFFF4F0, 0xFFFFF6EC, 0xFFF7F2FF, 0xFFF0FBF6)
    fun scheme(i: Int) = lightColorScheme(
        primary = Color(primary[i]), secondary = Color(second[i]),
        background = Color(bg[i]), surface = Color(bg[i])
    )
}

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        Store.init(this)
        Sync.init(this)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(d.density * Prefs.uiScale, d.fontScale)) {
                MaterialTheme(colorScheme = Themes.scheme(Prefs.themeIdx)) { Root() }
            }
        }
    }
}
