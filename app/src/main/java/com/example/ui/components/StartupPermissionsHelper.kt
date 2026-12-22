package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

object StartupPermissionsStore {
    private const val PREFS_NAME = "fire8_permissions_prefs"
    private const val KEY_COMPLETED = "startup_prompt_completed"

    fun requiredPermissions(): List<String> = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
        add(Manifest.permission.CAMERA)
        add(Manifest.permission.READ_CONTACTS)
        add(Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    fun missingPermissions(context: Context): List<String> =
        requiredPermissions().filter { perm ->
            ContextCompat.checkSelfPermission(context, perm) != PackageManager.PERMISSION_GRANTED
        }

    fun isCompleted(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_COMPLETED, false)

    fun markCompleted(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_COMPLETED, true)
            .apply()
    }

    fun allPermissionsGranted(context: Context): Boolean =
        missingPermissions(context).isEmpty()

    fun shouldShow(context: Context): Boolean =
        !isCompleted(context) && !allPermissionsGranted(context)
}

/**
 * Triggers native Android OS runtime permission popups directly over the app
 * one time on first launch (like eSewa, YouTube, Facebook, and WhatsApp).
 */
@Composable
fun OneTimeSystemPermissionRequester(enabled: Boolean = true) {
    val context = LocalContext.current
    var hasLaunched by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        StartupPermissionsStore.markCompleted(context)
    }

    LaunchedEffect(enabled) {
        if (!enabled || hasLaunched) return@LaunchedEffect
        val missing = StartupPermissionsStore.missingPermissions(context)
        if (missing.isEmpty()) {
            StartupPermissionsStore.markCompleted(context)
            return@LaunchedEffect
        }
        if (!StartupPermissionsStore.isCompleted(context)) {
            hasLaunched = true
            launcher.launch(missing.toTypedArray())
        }
    }
}
