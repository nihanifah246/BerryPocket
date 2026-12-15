package com.example.berrypocket

import android.net.Uri
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.toObject
import com.google.firebase.firestore.toObjects
import com.google.firebase.storage.storage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.util.UUID

object Repo {
    private fun col() = Firebase.firestore.collection("users")
        .document(Firebase.auth.currentUser!!.uid).collection("records")

    /** Realtime: perubahan dari device lain langsung masuk; offline cache otomatis. */
    fun records(): Flow<List<Record>> = callbackFlow {
        val reg = col().addSnapshotListener { s, _ ->
            s?.let { trySend(it.documents.mapNotNull { d -> d.toObject<Record>()?.copy(id = d.id) }) }
        }
        awaitClose { reg.remove() }
    }

    fun save(r: Record) {
        val id = r.id.ifEmpty { col().document().id }
        col().document(id).set(r.copy(id = id, updatedAt = System.currentTimeMillis()))
    }

    fun delete(r: Record) { col().document(r.id).delete() }

    suspend fun uploadPhoto(uri: Uri): String {
        val ref = Firebase.storage.reference.child("users/${Firebase.auth.currentUser!!.uid}/${UUID.randomUUID()}.jpg")
        ref.putFile(uri).await()
        return ref.downloadUrl.await().toString()
    }

    suspend fun today(): List<Record> {
        if (Firebase.auth.currentUser == null) return emptyList()
        return col().whereEqualTo("date", LocalDate.now().toString()).get().await().toObjects<Record>()
    }
}
