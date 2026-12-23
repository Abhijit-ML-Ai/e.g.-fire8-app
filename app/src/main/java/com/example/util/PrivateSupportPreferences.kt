package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Lightweight local helper for direct private player support links
 * (WhatsApp and Facebook Messenger). No AI bot functionality.
 */
object PrivateSupportPreferences {
    private const val PREFS_NAME = "fire8_private_support_prefs"
    private const val KEY_SUPPORT_WA = "public_support_whatsapp"
    private const val KEY_SUPPORT_MESSENGER = "public_support_messenger"
    private const val NEPAL_COUNTRY_CODE = "977"

    fun sanitizePhoneDigits(raw: String): String =
        raw.filter { it.isDigit() }

    fun toWhatsAppInternationalDigits(raw: String): String {
        val digits = sanitizePhoneDigits(raw)
        return if (digits.length == 10 && digits.startsWith("9")) {
            "$NEPAL_COUNTRY_CODE$digits"
        } else {
            digits
        }
    }

    fun getSupportWhatsApp(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SUPPORT_WA, "") ?: ""

    fun setSupportWhatsApp(context: Context, raw: String): String {
        val digits = sanitizePhoneDigits(raw).take(15)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SUPPORT_WA, digits)
            .apply()
        return digits
    }

    fun getSupportMessenger(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SUPPORT_MESSENGER, "") ?: ""

    fun setSupportMessenger(context: Context, raw: String): String {
        val clean = raw.trim().take(200)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SUPPORT_MESSENGER, clean)
            .apply()
        return clean
    }

    fun openWhatsAppWithMessage(context: Context, rawPhone: String, message: String): Boolean {
        val digits = toWhatsAppInternationalDigits(rawPhone)
        if (digits.length !in 8..15) return false
        val encoded = Uri.encode(message.trim())
        val uri = Uri.parse("https://wa.me/$digits?text=$encoded")
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openMessengerChat(context: Context, rawUrlOrHandle: String): Boolean {
        val clean = rawUrlOrHandle.trim()
        if (clean.isEmpty()) return false
        val url = when {
            clean.startsWith("https://", ignoreCase = true) || clean.startsWith("http://", ignoreCase = true) -> clean
            clean.startsWith("m.me/", ignoreCase = true) -> "https://$clean"
            else -> "https://m.me/${clean.removePrefix("@")}"
        }
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
