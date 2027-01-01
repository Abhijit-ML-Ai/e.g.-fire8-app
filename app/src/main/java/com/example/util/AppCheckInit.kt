package com.example.util

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

data class AppCheckStatus(
    val isDebugBuild: Boolean,
    val intentTokenPresent: Boolean,
    val localDebugToken: String?,
    val recaptchaConfigured: Boolean,
    val summary: String
)

object AppCheckDiagnostics {
    @Volatile
    var lastIntentTokenPresent: Boolean = false
        private set

    @Volatile
    var lastInitError: String? = null
        private set

    internal fun record(intentTokenPresent: Boolean, initError: String? = null) {
        lastIntentTokenPresent = intentTokenPresent
        lastInitError = initError
    }

    fun inspect(context: Context): AppCheckStatus {
        val isDebug = BuildConfig.DEBUG
        if (isDebug) {
            val localToken = runCatching {
                if (FirebaseApp.getApps(context).isEmpty()) {
                    FirebaseApp.initializeApp(context)
                }
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                context.getSharedPreferences("$DEBUG_STORE_PREFIX$persistenceKey", Context.MODE_PRIVATE)
                    .getString(DEBUG_SECRET_KEY, null)
            }.getOrNull()
            val summary = when {
                !lastInitError.isNullOrBlank() -> "App Check init error: $lastInitError"
                lastIntentTokenPresent -> "Debug token received from launch intent."
                !localToken.isNullOrBlank() -> "Debug build running with local UUID. Register it in Firebase Console -> App Check if running outside AI Studio preview."
                else -> "No debug token received yet. Launch via AI Studio preview or register your debug UUID in Firebase Console -> App Check."
            }
            return AppCheckStatus(
                isDebugBuild = true,
                intentTokenPresent = lastIntentTokenPresent,
                localDebugToken = localToken,
                recaptchaConfigured = false,
                summary = summary
            )
        } else {
            val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
            val siteKey = if (resId != 0) context.getString(resId) else ""
            val configured = siteKey.isNotBlank() && siteKey != "recaptcha-site-key-pending-publish"
            val summary = when {
                !lastInitError.isNullOrBlank() -> "App Check init error: $lastInitError"
                configured -> "Release build using reCAPTCHA Enterprise attestation."
                else -> "Release reCAPTCHA site key is missing or still pending publish."
            }
            return AppCheckStatus(
                isDebugBuild = false,
                intentTokenPresent = false,
                localDebugToken = null,
                recaptchaConfigured = configured,
                summary = summary
            )
        }
    }
}

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit() is required before DebugAppCheckProviderFactory reads it.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                AppCheckDiagnostics.record(intentTokenPresent = true)
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                AppCheckDiagnostics.record(intentTokenPresent = false)
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    AppCheckDiagnostics.record(intentTokenPresent = false)
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    AppCheckDiagnostics.record(intentTokenPresent = false, initError = "recaptcha_site_key is blank")
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                AppCheckDiagnostics.record(intentTokenPresent = false, initError = "recaptcha_site_key not found")
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        AppCheckDiagnostics.record(intentTokenPresent = false, initError = e.localizedMessage)
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
