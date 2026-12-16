package com.nasiriya.balyvibrator

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.content.SharedPreferences
import android.preference.PreferenceManager
import android.app.Notification
import android.os.SystemClock

/** Watches notifications posted by the official Baly Biker package only. */
class BalyNotificationListener : NotificationListenerService() {
    private var lastKey: String? = null
    private var lastElapsedMs: Long = 0L

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != BALY_PACKAGE) return

        val notification = sbn.notification ?: return
        if (sbn.isOngoing) return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val prefs: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(this)
        if (!prefs.getBoolean(KEY_ENABLED, true)) return

        // Avoid duplicate vibration caused by immediate updates to the same notification.
        val now = SystemClock.elapsedRealtime()
        if (lastKey == sbn.key && now - lastElapsedMs < DUPLICATE_WINDOW_MS) return
        lastKey = sbn.key
        lastElapsedMs = now

        VibrationHelper.vibrate(applicationContext)
        prefs.edit()
            .putLong(KEY_LAST_EVENT_WALL_MS, System.currentTimeMillis())
            .putInt(KEY_EVENT_COUNT, prefs.getInt(KEY_EVENT_COUNT, 0) + 1)
            .apply()
    }

    companion object {
        const val BALY_PACKAGE = "com.baly.bikerapp"
        const val KEY_ENABLED = "vibration_enabled"
        const val KEY_LAST_EVENT_WALL_MS = "last_event_wall_ms"
        const val KEY_EVENT_COUNT = "event_count"
        private const val DUPLICATE_WINDOW_MS = 2500L
    }
}
