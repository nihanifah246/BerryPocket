package com.example.berrypocket

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Pengaturan per-device. */
object Prefs {
    private var sp: SharedPreferences? = null

    var themeIdx by mutableIntStateOf(0)
        private set
    var weekMon by mutableStateOf(false)
        private set

    /** Skala ukuran tampilan seluruh aplikasi (0.75 kecil, 0.85 sedang, 1.0 normal). */
    var uiScale by mutableStateOf(0.85f)
        private set

    fun changeUiScale(v: Float) { uiScale = v; sp?.edit()?.putFloat("ui", v)?.apply() }

    /** Nama RType yang disembunyikan dari tab (Pengaturan > Tab yang ditampilkan). */
    var hidden by mutableStateOf<Set<String>>(emptySet())
        private set

    fun setTabHidden(name: String, h: Boolean) {
        hidden = if (h) hidden + name else hidden - name
        sp?.edit()?.putStringSet("hid", hidden)?.apply()
    }

    fun init(c: Context) {
        val s = c.getSharedPreferences("berry", Context.MODE_PRIVATE)
        sp = s
        themeIdx = s.getInt("theme", 0)
        weekMon = s.getBoolean("wm", false)
        uiScale = s.getFloat("ui", 0.85f)
        hidden = s.getStringSet("hid", null)?.toSet() ?: setOf("MIND")
    }

    private fun str(k: String, d: String = ""): String = sp?.getString(k, d) ?: d
    private fun putStr(k: String, v: String) { sp?.edit()?.putString(k, v)?.apply() }

    fun changeTheme(i: Int) { themeIdx = i; sp?.edit()?.putInt("theme", i)?.apply() }
    fun changeWeekMon(b: Boolean) { weekMon = b; sp?.edit()?.putBoolean("wm", b)?.apply() }

    var calIds: Set<Long>
        get() = (sp?.getStringSet("cals", emptySet()) ?: emptySet()).mapNotNull { it.toLongOrNull() }.toSet()
        set(v) { sp?.edit()?.putStringSet("cals", v.map { it.toString() }.toSet())?.apply() }
    var exportCal: Long
        get() = sp?.getLong("exp", -1L) ?: -1L
        set(v) { sp?.edit()?.putLong("exp", v)?.apply() }
    var remind: Boolean
        get() = sp?.getBoolean("remind", true) ?: true
        set(v) { sp?.edit()?.putBoolean("remind", v)?.apply() }
    var lead: Int
        get() = sp?.getInt("lead", 0) ?: 0
        set(v) { sp?.edit()?.putInt("lead", v)?.apply() }
    var pin: String
        get() = str("pin")
        set(v) { putStr("pin", v) }
    var fbKey: String
        get() = str("fbKey")
        set(v) { putStr("fbKey", v.trim()) }
    var fbApp: String
        get() = str("fbApp")
        set(v) { putStr("fbApp", v.trim()) }
    var fbProject: String
        get() = str("fbProject")
        set(v) { putStr("fbProject", v.trim()) }

    fun evId(recId: String): Long = sp?.getLong("ev_$recId", -1L) ?: -1L
    fun setEvId(recId: String, v: Long) { sp?.edit()?.putLong("ev_$recId", v)?.apply() }
}
