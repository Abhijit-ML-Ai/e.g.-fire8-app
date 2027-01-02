package com.example.util

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import com.example.BuildConfig
import java.security.MessageDigest
import java.util.Locale
import java.util.TimeZone

data class DeviceSnapshot(
    val deviceHash: String,
    val deviceBrand: String,
    val deviceModel: String,
    val androidVersion: String,
    val countryCode: String,
    val countryName: String,
    val timezone: String,
    val localeTag: String,
    val appVersion: String
)

object DeviceTelemetryHelper {
    @SuppressLint("HardwareIds")
    fun capture(context: Context): DeviceSnapshot {
        val rawAndroidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty().ifBlank {
            "${Build.BRAND}_${Build.MODEL}_${Build.DEVICE}"
        }
        val hash = sha256Hex("fire8_v1_$rawAndroidId").take(32)
        val locale = Locale.getDefault()
        val countryCode = locale.country.uppercase(Locale.US).ifBlank { "ZZ" }.take(8)
        val countryName = locale.getDisplayCountry(Locale.ENGLISH).ifBlank { "Unknown" }.take(60)
        val tz = TimeZone.getDefault().id.ifBlank { "UTC" }.take(60)
        val brand = Build.MANUFACTURER.orEmpty()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
            .ifBlank { "Android" }
            .take(40)
        val model = Build.MODEL.orEmpty().ifBlank { "Unknown Device" }.take(60)
        val androidVer = Build.VERSION.RELEASE.orEmpty().ifBlank { Build.VERSION.SDK_INT.toString() }.take(20)
        val localeTag = locale.toLanguageTag().ifBlank { "en" }.take(20)
        val appVer = BuildConfig.VERSION_NAME.ifBlank { "1.0" }.take(20)
        return DeviceSnapshot(
            deviceHash = hash,
            deviceBrand = brand,
            deviceModel = model,
            androidVersion = androidVer,
            countryCode = countryCode,
            countryName = countryName,
            timezone = tz,
            localeTag = localeTag,
            appVersion = appVer
        )
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return buildString(digest.size * 2) {
            for (b in digest) {
                val i = b.toInt() and 0xFF
                if (i < 16) append('0')
                append(i.toString(16))
            }
        }
    }
}
