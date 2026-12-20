package edu.education.eduapp.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try {
        EduuFirebaseInitializer.getAppOrNull()?.let { FirebaseAuth.getInstance(it).currentUser }
    } catch (_: Exception) {
        null
    }

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun friendlyFirestoreMessage(error: Throwable, fallback: String): String {
    val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    val raw = firestoreError?.message ?: error.localizedMessage ?: ""
    return when {
        firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Access denied. Please verify your account status, enrollment, or admin permissions."
        firestoreError?.code == FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Network unavailable. Please check your internet connection and retry."
        firestoreError?.code == FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ||
            raw.contains("Quota exceeded", ignoreCase = true) ->
            "Daily free Firestore quota exceeded. Please try again tomorrow or review the Firebase Spark plan limits."
        firestoreError?.code == FirebaseFirestoreException.Code.NOT_FOUND ->
            "The requested content was removed or is no longer available."
        raw.isNotBlank() -> raw
        else -> fallback
    }
}
