package com.example.game.online

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import org.json.JSONObject

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    GET,
    LIST,
    WRITE
}

fun Throwable.unwrapFirestoreException(): FirebaseFirestoreException? =
    generateSequence(this) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()

fun handleFirestoreError(
    error: Exception,
    operationType: OperationType,
    path: String?
) {
    val auth = Firebase.auth
    val user = auth.currentUser
    val fsErr = error.unwrapFirestoreException()
    val payload = JSONObject().apply {
        put("error", fsErr?.message ?: error.message ?: "Unknown Firestore error")
        put("code", fsErr?.code?.name ?: "UNKNOWN")
        put("operationType", operationType.name)
        put("path", path ?: "")
        put("isAuthenticated", user != null)
        put("userId", user?.uid ?: "")
    }
    Log.e("FirestoreError", payload.toString(), error)
}
