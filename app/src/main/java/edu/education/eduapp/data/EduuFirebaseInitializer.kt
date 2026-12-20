package edu.education.eduapp.data

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

sealed interface FirebaseInitState {
    data object Uninitialized : FirebaseInitState
    data class Ready(val app: FirebaseApp) : FirebaseInitState
    data class MissingApiKey(val message: String) : FirebaseInitState
    data class Error(val message: String) : FirebaseInitState
}

object EduuFirebaseConfig {
    const val PROJECT_ID = "eduu-1f3b2"
    const val GCM_SENDER_ID = "689177103926"
    const val APPLICATION_ID = "1:689177103926:android:c8a2d9be14a605068a1297"
    const val PACKAGE_NAME = "edu.education.eduapp"

    fun apiKey(): String {
        val value = BuildConfig.FIREBASE_API_KEY.trim()
        return if (value.equals("MY_FIREBASE_API_KEY", ignoreCase = true)) "" else value
    }
}

object EduuFirebaseInitializer {
    private const val TAG = "EduuFirebaseInit"

    @Volatile
    private var currentState: FirebaseInitState = FirebaseInitState.Uninitialized

    val state: FirebaseInitState
        get() = currentState

    fun initialize(context: Context): FirebaseInitState {
        val existing = currentState
        if (existing is FirebaseInitState.Ready) return existing

        synchronized(this) {
            val cached = currentState
            if (cached is FirebaseInitState.Ready) return cached

            val appContext = context.applicationContext
            return try {
                // Reuse existing default FirebaseApp if already initialized (prevents duplicates).
                val alreadyInit = FirebaseApp.getApps(appContext)
                    .firstOrNull { it.name == FirebaseApp.DEFAULT_APP_NAME }
                if (alreadyInit != null) {
                    val ready = FirebaseInitState.Ready(alreadyInit)
                    currentState = ready
                    return ready
                }

                val apiKey = EduuFirebaseConfig.apiKey()
                if (apiKey.isEmpty()) {
                    val missing = FirebaseInitState.MissingApiKey(
                        "Firebase API key is not configured for this build. " +
                            "Set FIREBASE_API_KEY via AI Studio Secrets (.env) or your build environment to connect project ${EduuFirebaseConfig.PROJECT_ID}."
                    )
                    Log.w(TAG, missing.message)
                    currentState = missing
                    return missing
                }

                val options = FirebaseOptions.Builder()
                    .setProjectId(EduuFirebaseConfig.PROJECT_ID)
                    .setGcmSenderId(EduuFirebaseConfig.GCM_SENDER_ID)
                    .setApplicationId(EduuFirebaseConfig.APPLICATION_ID)
                    .setApiKey(apiKey)
                    .build()

                val app = FirebaseApp.initializeApp(appContext, options)
                    ?: FirebaseApp.getInstance()
                val ready = FirebaseInitState.Ready(app)
                currentState = ready
                Log.i(TAG, "Firebase initialized programmatically for project ${EduuFirebaseConfig.PROJECT_ID}")
                ready
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Failed to initialize Firebase SDK."
                Log.e(TAG, "Firebase initialization error: $msg", e)
                val err = FirebaseInitState.Error(msg)
                currentState = err
                err
            }
        }
    }

    fun getAppOrNull(): FirebaseApp? = (currentState as? FirebaseInitState.Ready)?.app

    fun getAuth(): FirebaseAuth {
        val app = requireNotNull(getAppOrNull()) {
            "Firebase is not initialized. Check FIREBASE_API_KEY configuration."
        }
        return FirebaseAuth.getInstance(app)
    }

    fun getFirestore(): FirebaseFirestore {
        val app = requireNotNull(getAppOrNull()) {
            "Firebase is not initialized. Check FIREBASE_API_KEY configuration."
        }
        return FirebaseFirestore.getInstance(app)
    }
}
