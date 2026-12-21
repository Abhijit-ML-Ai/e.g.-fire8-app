package com.example.util

import android.content.Context

data class PendingAgreementAcceptance(
    val version: String,
    val signatureType: String,
    val signatureName: String,
    val signatureData: String,
    val acceptedAtMillis: Long
)

object LoginAgreementStore {
    private const val PREFS_NAME = "fire8_agreement_prefs"
    private const val KEY_ACCEPTED = "accepted"
    private const val KEY_VERSION = "version"
    private const val KEY_SIG_TYPE = "sig_type"
    private const val KEY_SIG_NAME = "sig_name"
    private const val KEY_SIG_DATA = "sig_data"
    private const val KEY_ACCEPTED_AT = "accepted_at"
    private const val KEY_PENDING_SYNC = "pending_sync"

    fun saveAcceptance(
        context: Context,
        version: String,
        signatureType: String,
        signatureName: String,
        signatureData: String
    ) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ACCEPTED, true)
            .putString(KEY_VERSION, version)
            .putString(KEY_SIG_TYPE, signatureType)
            .putString(KEY_SIG_NAME, signatureName.take(80))
            .putString(KEY_SIG_DATA, signatureData.take(12000))
            .putLong(KEY_ACCEPTED_AT, System.currentTimeMillis())
            .putBoolean(KEY_PENDING_SYNC, true)
            .apply()
    }

    fun getPendingSync(context: Context): PendingAgreementAcceptance? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_PENDING_SYNC, false) || !prefs.getBoolean(KEY_ACCEPTED, false)) {
            return null
        }
        val sigType = prefs.getString(KEY_SIG_TYPE, "").orEmpty()
        val sigName = prefs.getString(KEY_SIG_NAME, "").orEmpty()
        val sigData = prefs.getString(KEY_SIG_DATA, "").orEmpty()
        val version = prefs.getString(KEY_VERSION, "1.1").orEmpty().ifBlank { "1.1" }
        val acceptedAt = prefs.getLong(KEY_ACCEPTED_AT, System.currentTimeMillis())
        return PendingAgreementAcceptance(
            version = version,
            signatureType = sigType,
            signatureName = sigName,
            signatureData = sigData,
            acceptedAtMillis = acceptedAt
        )
    }

    fun markSynced(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PENDING_SYNC, false)
            .apply()
    }

    fun getSavedAcceptance(context: Context): PendingAgreementAcceptance? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_ACCEPTED, false)) return null
        return PendingAgreementAcceptance(
            version = prefs.getString(KEY_VERSION, "1.1").orEmpty().ifBlank { "1.1" },
            signatureType = prefs.getString(KEY_SIG_TYPE, "").orEmpty(),
            signatureName = prefs.getString(KEY_SIG_NAME, "").orEmpty(),
            signatureData = prefs.getString(KEY_SIG_DATA, "").orEmpty(),
            acceptedAtMillis = prefs.getLong(KEY_ACCEPTED_AT, 0L)
        )
    }
}
