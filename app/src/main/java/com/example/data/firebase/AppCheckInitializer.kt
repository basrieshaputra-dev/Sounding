package com.example.data.firebase

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

/**
 * Configures Firebase App Check before Firebase AI Logic calls are made.
 * Must be invoked as the first statement after super.onCreate(savedInstanceState) in MainActivity.
 */
object AppCheckInitializer {

    private const val TAG = "AppCheckInitializer"
    private const val EXTRA_DEBUG_TOKEN = "FIREBASE_APPCHECK_DEBUG_TOKEN"
    private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
    private const val DEBUG_PREFS_PREFIX = "com.google.firebase.appcheck.debug.store."

    @Volatile
    private var isInstalled: Boolean = false

    fun configureAppCheck(context: Context, intent: Intent?) {
        runCatching {
            val appContext = context.applicationContext
            FirebaseSafeProvider.ensureInitialized(appContext)
            val app = FirebaseApp.getApps(appContext).firstOrNull() ?: return

            if (BuildConfig.DEBUG) {
                val debugToken = intent?.getStringExtra(EXTRA_DEBUG_TOKEN)
                if (!debugToken.isNullOrBlank()) {
                    val prefsName = "$DEBUG_PREFS_PREFIX${app.persistenceKey}"
                    appContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
                        .edit()
                        .putString(DEBUG_SECRET_KEY, debugToken)
                        .commit()
                }
                if (!isInstalled) {
                    Firebase.appCheck.installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                    isInstalled = true
                }
            } else if (!isInstalled) {
                val siteKey = resolveRecaptchaSiteKey(appContext)
                if (!siteKey.isNullOrBlank()) {
                    Firebase.appCheck.installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    isInstalled = true
                } else {
                    Log.w(TAG, "recaptcha_site_key resource missing; App Check release provider skipped")
                }
            }
        }.onFailure { err ->
            Log.e(TAG, "Failed configuring Firebase App Check", err)
        }
    }

    private fun resolveRecaptchaSiteKey(appContext: Context): String? {
        val candidatePackages = listOf(appContext.packageName, "com.example").distinct()
        for (pkg in candidatePackages) {
            val resId = runCatching {
                appContext.resources.getIdentifier("recaptcha_site_key", "string", pkg)
            }.getOrDefault(0)
            if (resId != 0) {
                val value = runCatching { appContext.resources.getString(resId).trim() }.getOrNull()
                if (!value.isNullOrBlank()) return value
            }
        }
        return null
    }
}
