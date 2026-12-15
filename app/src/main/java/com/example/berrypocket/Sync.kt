package com.example.berrypocket

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import org.json.JSONObject

/**
 * Sinkronisasi hp <-> tablet via Firebase (Auth email/password + Firestore).
 * Konfigurasi Firebase diisi dari dalam aplikasi (Pengaturan), tanpa google-services.json.
 */
object Sync {
    var status by mutableStateOf("Mode lokal (Firebase belum diisi)")
    var email by mutableStateOf("")
    var enabled by mutableStateOf(false)
        private set

    private var reg: ListenerRegistration? = null

    fun init(ctx: Context) {
        if (enabled) return
        if (Prefs.fbKey.isBlank() || Prefs.fbApp.isBlank() || Prefs.fbProject.isBlank()) {
            status = "Mode lokal (Firebase belum diisi)"
            return
        }
        try {
            if (FirebaseApp.getApps(ctx).isEmpty()) {
                val opt = FirebaseOptions.Builder()
                    .setApiKey(Prefs.fbKey).setApplicationId(Prefs.fbApp).setProjectId(Prefs.fbProject).build()
                FirebaseApp.initializeApp(ctx, opt)
            }
            enabled = true
            status = "Belum login"
            FirebaseAuth.getInstance().addAuthStateListener(FirebaseAuth.AuthStateListener { a ->
                email = a.currentUser?.email ?: ""
                start()
            })
        } catch (e: Exception) {
            status = "Konfigurasi Firebase salah: ${e.message}"
        }
    }

    private fun uid(): String? = if (enabled) FirebaseAuth.getInstance().currentUser?.uid else null

    private fun col(uid: String) =
        FirebaseFirestore.getInstance().collection("users").document(uid).collection("records")

    fun start() {
        reg?.remove(); reg = null
        val u = uid()
        if (u == null) { if (enabled) status = "Belum login"; return }
        status = "Menyambung..."
        var first = true
        reg = col(u).addSnapshotListener { s, e ->
            if (s == null) {
                status = "Error: ${e?.message}"
            } else {
                val remote = HashMap<String, Long>()
                for (d in s.documents) {
                    val j = d.getString("json")
                    if (j != null) {
                        try {
                            val r = Codec.fromJson(JSONObject(j))
                            remote[r.id] = r.updatedAt
                            Store.upsertRemote(r)
                        } catch (ex: Exception) { }
                    }
                }
                if (first) {
                    first = false
                    Store.all.value.filter { (remote[it.id] ?: -1L) < it.updatedAt }.forEach { push(it) }
                }
                status = if (s.metadata.isFromCache) "Offline (sinkron saat online)" else "Tersinkron"
            }
        }
    }

    fun push(r: Rec) {
        val u = uid() ?: return
        val data = hashMapOf<String, Any>("json" to Codec.toJson(r).toString(), "updatedAt" to r.updatedAt)
        col(u).document(r.id).set(data)
    }

    fun signIn(email: String, pw: String, create: Boolean) {
        if (!enabled) { status = "Isi konfigurasi Firebase dulu"; return }
        val a = FirebaseAuth.getInstance()
        val t = if (create) a.createUserWithEmailAndPassword(email, pw) else a.signInWithEmailAndPassword(email, pw)
        t.addOnFailureListener { status = "Gagal: ${it.message}" }
    }

    fun signOut() { if (enabled) FirebaseAuth.getInstance().signOut() }
}
