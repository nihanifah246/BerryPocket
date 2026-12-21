package com.example.berrypocket

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(onClose: () -> Unit) {
    val ctx = LocalContext.current
    var granted by remember { mutableStateOf(CalendarSync.has(ctx)) }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ ->
        granted = CalendarSync.has(ctx)
    }
    val cals: List<DevCal> = remember(granted) {
        if (granted) {
            try { CalendarSync.calendars(ctx) } catch (e: Exception) { emptyList<DevCal>() }
        } else emptyList()
    }
    var sel by remember { mutableStateOf(Prefs.calIds) }
    var exp by remember { mutableLongStateOf(Prefs.exportCal) }
    var remind by remember { mutableStateOf(Prefs.remind) }
    var lead by remember { mutableIntStateOf(Prefs.lead) }
    var pin by remember { mutableStateOf(Prefs.pin) }
    var newPin by remember { mutableStateOf("") }
    var fbKey by remember { mutableStateOf(Prefs.fbKey) }
    var fbApp by remember { mutableStateOf(Prefs.fbApp) }
    var fbProject by remember { mutableStateOf(Prefs.fbProject) }
    var mail by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali") }
        Text("Pengaturan", style = MaterialTheme.typography.headlineSmall)

        Text("Sinkronisasi hp ↔ tablet", style = MaterialTheme.typography.titleMedium)
        Text("Status: " + Sync.status, style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(value = fbKey, onValueChange = { fbKey = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Firebase API key") })
        OutlinedTextField(value = fbApp, onValueChange = { fbApp = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Firebase App ID") })
        OutlinedTextField(value = fbProject, onValueChange = { fbProject = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Firebase Project ID") })
        Button(onClick = {
            Prefs.fbKey = fbKey; Prefs.fbApp = fbApp; Prefs.fbProject = fbProject
            Sync.init(ctx)
            Toast.makeText(ctx, "Tersimpan. Jika status belum berubah, tutup & buka ulang aplikasi.", Toast.LENGTH_LONG).show()
        }) { Text("Simpan konfigurasi") }
        if (Sync.enabled) {
            if (Sync.email.isNotEmpty()) {
                Text("Login sebagai " + Sync.email)
                OutlinedButton(onClick = { Sync.signOut() }) { Text("Keluar akun") }
            } else {
                OutlinedTextField(value = mail, onValueChange = { mail = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Email") })
                OutlinedTextField(
                    value = pw, onValueChange = { pw = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), label = { Text("Password (min 6)") }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { Sync.signIn(mail.trim(), pw, false) }) { Text("Masuk") }
                    OutlinedButton(onClick = { Sync.signIn(mail.trim(), pw, true) }) { Text("Daftar") }
                }
            }
        }
        HorizontalDivider()

        Text("Tema", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Themes.names.forEachIndexed { i, n ->
                FilterChip(selected = Prefs.themeIdx == i, onClick = { Prefs.changeTheme(i) }, label = { Text(n) })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = Prefs.weekMon, onCheckedChange = { Prefs.changeWeekMon(it) })
            Text("  Minggu dimulai hari Senin")
        }

        Text("Ukuran tampilan", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Kecil" to 0.75f, "Sedang" to 0.85f, "Normal" to 1.0f).forEach { (n, v) ->
                FilterChip(selected = Prefs.uiScale == v, onClick = { Prefs.changeUiScale(v) }, label = { Text(n) })
            }
        }

        Text("Tab yang ditampilkan", style = MaterialTheme.typography.titleMedium)
        RType.values().filter { it != RType.SCHEDULE }.forEach { t ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = t.name !in Prefs.hidden, onCheckedChange = { Prefs.setTabHidden(t.name, !it) })
                Text("  " + t.emoji + " " + t.label)
            }
        }

        Text("Pengingat", style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = remind, onCheckedChange = { remind = it; Prefs.remind = it })
            Text("  Aktifkan notifikasi")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0, 10, 30, 60).forEach { m ->
                FilterChip(
                    selected = lead == m, onClick = { lead = m; Prefs.lead = m },
                    label = { Text(if (m == 0) "Tepat waktu" else "$m mnt") }
                )
            }
        }

        Text("Google Calendar", style = MaterialTheme.typography.titleMedium)
        Text(
            "Memakai akun Google yang sudah login di HP. Centang kalender untuk ditampilkan; pilih satu (Ekspor) untuk menyimpan jadwal baru.",
            style = MaterialTheme.typography.bodySmall
        )
        if (!granted) {
            Button(onClick = { perm.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)) }) { Text("Hubungkan kalender") }
        } else {
            cals.forEach { c ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = c.id in sel, onCheckedChange = {
                        sel = if (it) sel + c.id else sel - c.id
                        Prefs.calIds = sel
                    })
                    Text(c.name + "\n" + c.account, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    if (c.writable) {
                        RadioButton(selected = exp == c.id, onClick = { exp = c.id; Prefs.exportCal = c.id })
                        Text("Ekspor", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (exp > 0) TextButton(onClick = { exp = -1L; Prefs.exportCal = -1L }) { Text("Matikan ekspor jadwal") }
        }

        Text("Kunci PIN", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = newPin, onValueChange = { v -> newPin = v.filter { ch -> ch.isDigit() }.take(8) },
            singleLine = true, label = { Text(if (pin.isEmpty()) "PIN baru (min 4 angka)" else "Ganti PIN") }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { if (newPin.length >= 4) { Prefs.pin = newPin; pin = newPin; newPin = "" } }) { Text("Simpan PIN") }
            if (pin.isNotEmpty()) OutlinedButton(onClick = { Prefs.pin = ""; pin = "" }) { Text("Hapus PIN") }
        }
    }
}
