package com.example.util

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class InboxNotificationType(val label: String) {
    ROOM("ROOM LIVE"),
    NEW_MATCH("NEW MATCH"),
    REMINDER("REMINDER"),
    UPDATE("UPDATE"),
    ADMIN("ADMIN ALERT"),
    SYSTEM("ALERT")
}

data class InboxNotification(
    val id: String,
    val type: InboxNotificationType,
    val title: String,
    val message: String,
    val tournamentId: String? = null,
    val timestampMs: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)

/**
 * Persistent on-device notification inbox so every Room ID, New Match, Reminder,
 * Update, and Admin alert also appears inside the Fire8 Home Notification Center.
 */
object NotificationInboxStore {
    private const val PREFS_NAME = "fire8_notification_inbox_v1"
    private const val KEY_ITEMS_JSON = "inbox_items_json"
    private const val MAX_ITEMS = 50

    private val _items = MutableStateFlow<List<InboxNotification>>(emptyList())
    val items: StateFlow<List<InboxNotification>> = _items.asStateFlow()

    private val _unreadCount = MutableStateFlow(0)
    val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()

    @Volatile
    private var loaded = false

    @Synchronized
    fun ensureLoaded(context: Context) {
        if (loaded) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ITEMS_JSON, null)
        val parsed = if (raw.isNullOrBlank()) emptyList() else parseJson(raw)
        _items.value = parsed
        _unreadCount.value = parsed.count { !it.isRead }
        loaded = true
    }

    @Synchronized
    fun record(
        context: Context,
        id: String,
        type: InboxNotificationType,
        title: String,
        message: String,
        tournamentId: String? = null,
        timestampMs: Long = System.currentTimeMillis()
    ) {
        ensureLoaded(context)
        val cleanId = id.ifBlank { "${type.name}_$timestampMs" }
        val entry = InboxNotification(
            id = cleanId,
            type = type,
            title = title.trim(),
            message = message.trim(),
            tournamentId = tournamentId?.takeIf { it.isNotBlank() },
            timestampMs = timestampMs,
            isRead = false
        )
        val updated = (listOf(entry) + _items.value.filterNot { it.id == cleanId })
            .take(MAX_ITEMS)
        persist(context, updated)
    }

    @Synchronized
    fun markRead(context: Context, id: String) {
        ensureLoaded(context)
        val updated = _items.value.map { if (it.id == id) it.copy(isRead = true) else it }
        persist(context, updated)
    }

    @Synchronized
    fun markAllRead(context: Context) {
        ensureLoaded(context)
        val updated = _items.value.map { if (it.isRead) it else it.copy(isRead = true) }
        persist(context, updated)
    }

    @Synchronized
    fun clearAll(context: Context) {
        loaded = true
        persist(context, emptyList())
    }

    private fun persist(context: Context, list: List<InboxNotification>) {
        _items.value = list
        _unreadCount.value = list.count { !it.isRead }
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("type", item.type.name)
                    put("title", item.title)
                    put("message", item.message)
                    put("tournamentId", item.tournamentId ?: "")
                    put("timestampMs", item.timestampMs)
                    put("isRead", item.isRead)
                }
            )
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ITEMS_JSON, arr.toString())
            .apply()
    }

    private fun parseJson(raw: String): List<InboxNotification> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val typeRaw = obj.optString("type", InboxNotificationType.SYSTEM.name)
                val type = InboxNotificationType.entries.firstOrNull { it.name == typeRaw }
                    ?: InboxNotificationType.SYSTEM
                val tourId = obj.optString("tournamentId", "").ifBlank { null }
                add(
                    InboxNotification(
                        id = obj.optString("id", "notif_$i"),
                        type = type,
                        title = obj.optString("title", "Fire8 Alert"),
                        message = obj.optString("message", ""),
                        tournamentId = tourId,
                        timestampMs = obj.optLong("timestampMs", System.currentTimeMillis()),
                        isRead = obj.optBoolean("isRead", false)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}
