package com.example.core

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

object FcmManager {
    private const val TAG = "FcmManager"
    const val CHANNEL_ID = "rxauto_updates"

    fun tokenDocId(token: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(token.toByteArray(Charsets.UTF_8))
        return digest.take(16).joinToString("") { "%02x".format(it) }
    }

    suspend fun syncCurrentToken(context: Context, userId: String) {
        if (userId.isBlank()) return
        try {
            val token = FirebaseMessaging.getInstance().token.await()
            if (token.isNullOrBlank() || token.length < 20) return
            saveToken(context, userId, token)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Gracefully skip if FCM / Google Play Services is not yet configured.
            Log.w(TAG, "FCM token sync skipped: ${e.message}")
        }
    }

    suspend fun saveToken(context: Context, userId: String, token: String) {
        if (userId.isBlank() || token.length < 20) return
        try {
            val dbId = context.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            val deviceInfo = "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})".take(160)
            val payload = mapOf(
                "token" to token.take(512),
                "platform" to "ANDROID",
                "deviceInfo" to deviceInfo,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users")
                .document(userId)
                .collection("fcmTokens")
                .document(tokenDocId(token))
                .set(payload)
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed saving FCM token: ${e.message}")
        }
    }

    suspend fun removeCurrentTokenOnSignOut(context: Context) {
        val uid = Firebase.auth.currentUser?.uid ?: return
        try {
            val token = FirebaseMessaging.getInstance().token.await()
            if (token.isNullOrBlank()) return
            val dbId = context.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            db.collection("users")
                .document(uid)
                .collection("fcmTokens")
                .document(tokenDocId(token))
                .delete()
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "FCM token cleanup skipped: ${e.message}")
        }
    }
}
