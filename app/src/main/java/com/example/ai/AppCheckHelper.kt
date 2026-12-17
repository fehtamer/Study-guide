package com.example.ai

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

object AppCheckDiagnostics {
    @Volatile
    var providerMode: String = "Not initialized"
        private set

    @Volatile
    var debugTokenPresentInIntent: Boolean = false
        private set

    @Volatile
    var initError: String? = null
        private set

    internal fun recordDebug(hasToken: Boolean) {
        providerMode = "DebugAppCheckProviderFactory"
        debugTokenPresentInIntent = hasToken
        initError = null
    }

    internal fun recordRelease(installed: Boolean, error: String? = null) {
        providerMode = if (installed) "RecaptchaAppCheckProviderFactory" else "ReleaseAppCheckMissingKey"
        debugTokenPresentInIntent = false
        initError = error
    }

    internal fun recordFailure(error: String) {
        initError = error
    }

    fun summary(): String {
        val tokenNote = if (BuildConfig.DEBUG) {
            if (debugTokenPresentInIntent) "debug_token=present" else "debug_token=missing_in_intent"
        } else {
            "release_mode"
        }
        val errNote = initError?.let { ", init_error=$it" }.orEmpty()
        return "AppCheck[$providerMode, $tokenNote$errNote]"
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
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No FIREBASE_APPCHECK_DEBUG_TOKEN found in launch Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            AppCheckDiagnostics.recordDebug(hasToken = !debugToken.isNullOrEmpty())
            Log.d(TAG, "DebugAppCheckProviderFactory installed (${AppCheckDiagnostics.summary()}).")
        } else {
            val resId = context.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                context.packageName
            )
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    AppCheckDiagnostics.recordRelease(installed = true)
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    AppCheckDiagnostics.recordRelease(installed = false, error = "blank recaptcha_site_key")
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                AppCheckDiagnostics.recordRelease(installed = false, error = "missing recaptcha_site_key")
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        AppCheckDiagnostics.recordFailure("${e::class.simpleName}: ${e.message}")
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
