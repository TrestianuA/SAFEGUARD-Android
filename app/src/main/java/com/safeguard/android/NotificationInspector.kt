package com.safeguard.android

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

object NotificationAccess {
    internal const val LISTENER_SETTING = "enabled_notification_listeners"

    /** null means that access could not be established; do not collect or display in that case. */
    fun granted(context: Context): Boolean? = try {
        val expected = ComponentName(context, NotificationCaptureService::class.java)
        if (Build.VERSION.SDK_INT >= 27) {
            context.getSystemService(NotificationManager::class.java)?.isNotificationListenerAccessGranted(expected)
        } else {
            Settings.Secure.getString(context.contentResolver, LISTENER_SETTING).orEmpty().split(':')
                .mapNotNull { ComponentName.unflattenFromString(it) }
                .any { it == expected }
        }
    } catch (_: Exception) {
        null
    }

    fun isEnabled(context: Context): Boolean = granted(context) == true
}

/** At most 100 local records, no older than 24h when the store is accessed.
 * Only package name and post time; no notification content. */
class NotificationLogStore(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun persistIfChanged(previous: String?, encoded: String) {
        if (encoded.isEmpty()) {
            if (previous != null) preferences.edit().remove(KEY_EVENTS).apply()
        } else if (encoded != previous) {
            preferences.edit().putString(KEY_EVENTS, encoded).apply()
        }
    }

    fun append(event: NotificationEvent) = synchronized(STORE_LOCK) {
        val access = NotificationAccess.granted(appContext)
        if (access == false) {
            clear()
            return@synchronized
        }
        val now = System.currentTimeMillis()
        val previous = preferences.getString(KEY_EVENTS, null)
        val retained = NotificationEventCodec.decode(previous, now)
        val updated = if (access == true) retained + event else retained
        persistIfChanged(previous, NotificationEventCodec.encode(updated, now))
    }

    fun readRecent(): List<NotificationEvent> = synchronized(STORE_LOCK) {
        val access = NotificationAccess.granted(appContext)
        if (access == false) {
            clear()
            return@synchronized emptyList()
        }
        val now = System.currentTimeMillis()
        val previous = preferences.getString(KEY_EVENTS, null)
        val retained = NotificationEventCodec.decode(previous, now)
        persistIfChanged(previous, NotificationEventCodec.encode(retained, now))
        if (access == true) retained else emptyList()
    }

    fun clear() = synchronized(STORE_LOCK) {
        preferences.edit().remove(KEY_EVENTS).apply()
    }

    private companion object {
        const val PREFS_NAME = "notification_inspector_v1"
        const val KEY_EVENTS = "events"
        val STORE_LOCK = Any()
    }
}

/** User-enabled notification listener. It intentionally reads only source package and post time. */
class NotificationCaptureService : NotificationListenerService() {
    private var connected = false
    private val accessObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            NotificationLogStore(applicationContext).readRecent()
        }
    }

    override fun onCreate() {
        super.onCreate()
        // Best-effort notification of permission changes while this service exists.
        runCatching {
            contentResolver.registerContentObserver(
                Settings.Secure.getUriFor(NotificationAccess.LISTENER_SETTING), false, accessObserver
            )
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        connected = true
        NotificationLogStore(applicationContext).readRecent()
    }

    override fun onListenerDisconnected() {
        connected = false
        // A temporary disconnect is not a revocation. Check actual grant status.
        NotificationLogStore(applicationContext).readRecent()
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        connected = false
        runCatching { contentResolver.unregisterContentObserver(accessObserver) }
        NotificationLogStore(applicationContext).readRecent()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!connected || sbn.packageName == packageName) return
        NotificationLogStore(applicationContext).append(
            NotificationEvent(
                packageName = sbn.packageName,
                postedAtMillis = sbn.postTime
            )
        )
    }
}
