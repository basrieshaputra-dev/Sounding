package com.example.data.firebase

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/**
 * Crash-safe Firebase App Check configurator aligned with [FirebaseSafeProvider] and [SoundingApplication].
 * - Uses [DebugAppCheckProviderFactory] in debug builds (persisting FIREBASE_APPCHECK_DEBUG_TOKEN synchronously).
 * - Uses [PlayIntegrityAppCheckProviderFactory] in release builds without crashing if App Check is not yet enabled.
 * Must be invoked as the first statement after super.onCreate(savedInstanceState) in MainActivity.
 */
object AppCheckInitializer {

    private const val TAG = "AppCheckInitializer"
    private const val EXTRA_DEBUG_TOKEN = "FIREBASE_APPCHECK_DEBUG_TOKEN"
    internal const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
    internal const val DEBUG_PREFS_PREFIX = "com.google.firebase.appcheck.debug.store."

    @Volatile
    private var installedAppName: String? = null

    fun configureAppCheck(context: Context, intent: Intent?) {
        runCatching {
            val appContext = context.applicationContext
            val app: FirebaseApp = FirebaseSafeProvider.getApp(appContext) ?: run {
                Log.w(TAG, "FirebaseApp unavailable from FirebaseSafeProvider; skipping App Check setup safely.")
                return
            }

            synchronized(this) {
                if (BuildConfig.DEBUG) {
                    val debugToken = intent?.getStringExtra(EXTRA_DEBUG_TOKEN)
                    if (!debugToken.isNullOrBlank()) {
                        val prefsName = "$DEBUG_PREFS_PREFIX${app.persistenceKey}"
                        // Synchronous commit() ensures DebugAppCheckProviderFactory reads the token immediately.
                        appContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
                            .edit()
                            .putString(DEBUG_SECRET_KEY, debugToken)
                            .commit()
                        Log.d(TAG, "Persisted App Check debug token for app=${app.name}.")
                    }
                    if (installedAppName != app.name) {
                        FirebaseAppCheck.getInstance(app).installAppCheckProviderFactory(
                            DebugAppCheckProviderFactory.getInstance()
                        )
                        installedAppName = app.name
                        Log.d(TAG, "Installed DebugAppCheckProviderFactory on app=${app.name}.")
                    }
                } else if (installedAppName != app.name) {
                    runCatching {
                        FirebaseAppCheck.getInstance(app).installAppCheckProviderFactory(
                            PlayIntegrityAppCheckProviderFactory.getInstance()
                        )
                        installedAppName = app.name
                        Log.d(TAG, "Installed PlayIntegrityAppCheckProviderFactory on app=${app.name}.")
                    }.onFailure { releaseErr ->
                        Log.w(
                            TAG,
                            "PlayIntegrityAppCheckProviderFactory could not be installed; continuing safely.",
                            releaseErr
                        )
                    }
                }
            }
        }.onFailure { err ->
            Log.e(TAG, "Failed configuring Firebase App Check; continuing safely without crashing.", err)
        }
    }

    /**
     * Detects whether an exception (or any cause in its chain) indicates a Firebase App Check
     * attestation failure, rejected token, Play Integrity rejection, or HTTP 403 enforcement block.
     */
    fun isAppCheckError(throwable: Throwable?): Boolean {
        if (throwable == null) return false
        return generateSequence(throwable) { it.cause }.any { cause ->
            val className = cause::class.java.name
            val msg = cause.message.orEmpty()
            className.contains("AppCheck", ignoreCase = true) ||
                msg.contains("app check", ignoreCase = true) ||
                msg.contains("appcheck", ignoreCase = true) ||
                msg.contains("firebaseappcheck", ignoreCase = true) ||
                msg.contains("attestation", ignoreCase = true) ||
                msg.contains("play integrity", ignoreCase = true) ||
                msg.contains("integrity token", ignoreCase = true) ||
                msg.contains("debug token", ignoreCase = true) ||
                msg.contains("token was rejected", ignoreCase = true) ||
                msg.contains("placeholder token", ignoreCase = true) ||
                msg.contains("403", ignoreCase = true) ||
                msg.contains("PERMISSION_DENIED", ignoreCase = true)
        }
    }

    fun buildAppCheckRecoveryMessage(context: Context): String {
        return runCatching {
            context.getString(R.string.photo_report_error_app_check_guidance)
        }.getOrDefault(
            "Token App Check gagal/ditolak. Daftarkan debug token (mode debug) atau SHA-1/SHA-256 fingerprint APK (mode release) di Firebase App Check Console, lalu ketuk Proses Ulang."
        )
    }

    /**
     * Reads the persisted App Check debug secret for this device (debug builds only).
     * Never writes the token value to logs.
     */
    fun readDebugToken(context: Context): String? {
        if (!BuildConfig.DEBUG) return null
        return runCatching {
            val appContext = context.applicationContext
            val app = FirebaseSafeProvider.getApp(appContext) ?: return null
            val prefsName = "$DEBUG_PREFS_PREFIX${app.persistenceKey}"
            appContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
                .getString(DEBUG_SECRET_KEY, null)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
        }.getOrNull()
    }
}
