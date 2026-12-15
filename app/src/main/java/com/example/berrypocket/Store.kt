package com.example.berrypocket

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import java.io.File
import java.util.UUID

/** Data selalu disimpan lokal dulu (app jalan tanpa internet/Firebase), lalu disinkronkan oleh Sync. */
object Store {
    private var file: File? = null
    private val _all = MutableStateFlow<List<Rec>>(emptyList())
    val all: StateFlow<List<Rec>> = _all

    fun init(ctx: Context) {
        val f = File(ctx.filesDir, "records.json")
        file = f
        try {
            if (f.exists()) {
                val a = JSONArray(f.readText())
                _all.value = (0 until a.length()).map { Codec.fromJson(a.getJSONObject(it)) }
            }
        } catch (e: Exception) { /* file rusak: mulai kosong */ }
    }

    fun live(): List<Rec> = _all.value.filter { !it.deleted }

    @Synchronized
    private fun upsert(n: Rec) {
        _all.value = _all.value.filter { it.id != n.id } + n
        try {
            val a = JSONArray()
            _all.value.forEach { a.put(Codec.toJson(it)) }
            file?.writeText(a.toString())
        } catch (e: Exception) { }
    }

    fun save(r: Rec): Rec {
        val n = r.copy(id = r.id.ifEmpty { UUID.randomUUID().toString() }, updatedAt = System.currentTimeMillis())
        upsert(n); Sync.push(n)
        return n
    }

    fun delete(r: Rec) {
        val n = r.copy(deleted = true, updatedAt = System.currentTimeMillis())
        upsert(n); Sync.push(n)
    }

    fun upsertRemote(n: Rec) {
        val cur = _all.value.find { it.id == n.id }
        if (cur == null || n.updatedAt > cur.updatedAt) upsert(n)
    }
}
