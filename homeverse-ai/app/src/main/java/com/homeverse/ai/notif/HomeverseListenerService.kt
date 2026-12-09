package com.homeverse.ai.notif

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.homeverse.ai.HomeverseApp
import com.homeverse.core.RawNotification
import kotlinx.coroutines.launch

/**
 * Reads notifications ONLY from apps the user ticked in Settings, and only while detection is not
 * paused. Raw notification text is parsed in memory and never stored or sent anywhere.
 */
class HomeverseListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val app = application as HomeverseApp
        val pkg = sbn.packageName
        if (pkg == packageName) return
        // Filter by package BEFORE touching the content of any notification.
        if (app.prefs.paused.value || pkg !in app.prefs.monitored.value) return

        val n = sbn.notification ?: return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val e = n.extras ?: return
        val title = e.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = listOfNotNull(
            e.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString(),
            e.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
        ).maxByOrNull { it.length }.orEmpty()
        if (text.isBlank()) return

        val label = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (_: Exception) { pkg }

        val raw = RawNotification(pkg, label, title, text, sbn.postTime)
        app.appScope.launch { app.processor.process(raw) }
    }
}
