package com.homeverse.ai.notif

import android.app.Notification
import android.content.ComponentName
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

    override fun onListenerDisconnected() {
        // Android can drop the listener (battery savers, updates). Ask to be bound again.
        try { requestRebind(ComponentName(this, HomeverseListenerService::class.java)) } catch (_: Exception) {}
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val app = application as HomeverseApp
        val pkg = sbn.packageName
        if (pkg == packageName) return
        if (app.prefs.paused.value) return

        val label = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (_: Exception) { pkg }

        // Filter by package BEFORE touching the content of any notification.
        if (pkg !in app.prefs.monitored.value) {
            if (DetectionLog.learning.value) {
                DetectionLog.add(LogEntry(sbn.postTime, pkg, label, false, "", "", "Notification seen from an app that is NOT selected (content not read)"))
            }
            return
        }

        val n = sbn.notification ?: return
        val e = n.extras
        val title = e?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        // Different apps put the message in different fields; gather them all.
        val parts = listOfNotNull(
            e?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString(),
            e?.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
            e?.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.joinToString(" ") { it.toString() },
            e?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString(),
            e?.getCharSequence(Notification.EXTRA_INFO_TEXT)?.toString(),
        ).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val text = parts.joinToString(" ")

        if (title.isBlank() && text.isBlank()) {
            DetectionLog.add(LogEntry(sbn.postTime, pkg, label, true, "", "", "Empty notification (group summary or no readable text)"))
            return
        }

        val raw = RawNotification(pkg, label, title, text, sbn.postTime)
        app.appScope.launch {
            val out = try { app.processor.process(raw) } catch (t: Throwable) { null }
            DetectionLog.add(LogEntry(sbn.postTime, pkg, label, true, title, text, out?.describe() ?: "Error while processing"))
        }
    }
}
