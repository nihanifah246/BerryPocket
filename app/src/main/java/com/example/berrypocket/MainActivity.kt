package com.example.berrypocket

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Firebase.firestore.firestoreSettings = firestoreSettings { setLocalCacheSettings(persistentCacheSettings { }) }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFFE5566D), secondary = Color(0xFFF9A8B4),
                background = Color(0xFFFFF4F0), surface = Color(0xFFFFFAF8))) { Root() }
        }
    }
}
