package com.homeverse.ai.notif

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.homeverse.ai.ConfirmActivity
import com.homeverse.ai.R
import com.homeverse.ai.data.PendingItem
import com.homeverse.ai.ui.fmtDate
import com.homeverse.core.Money
import com.homeverse.core.TxKind

object NotificationHelper {
    const val CHANNEL = "detections"
    const val EXTRA_ID = "pending_id"

    fun createChannel(ctx: Context) {
        val ch = NotificationChannel(CHANNEL, "Transaction detected", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Asks you to confirm detected ATM withdrawals and online payments"
            lockscreenVisibility = android.app.Notification.VISIBILITY_PRIVATE
        }
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    fun confirmIntent(ctx: Context, id: String?): Intent =
        Intent(ctx, ConfirmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (id != null) putExtra(EXTRA_ID, id)
        }

    /** Heads-up notification + full-screen intent so the confirmation opens even when the app is closed. */
    fun showDetected(ctx: Context, item: PendingItem) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return  // the Home screen still shows the pending banner

        val atm = item.kind == TxKind.ATM_WITHDRAWAL
        val title = if (atm) "ATM CASH WITHDRAWAL DETECTED" else "ONLINE PAYMENT DETECTED"
        val question = if (atm) "What did you withdraw this money for?" else "What did you spend this money on?"
        val body = buildString {
            append("Amount: ").append(Money.format(item.amountMinor))
            append("\nSource: ").append(item.source)
            item.merchant?.let { append("\nMerchant: ").append(it) }
            append("\nDate: ").append(fmtDate(item.date))
            append("\n").append(question)
        }
        val pi = PendingIntent.getActivity(
            ctx, item.id.hashCode(), confirmIntent(ctx, item.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_fg)
            .setContentTitle("HOMEVERSE AI · $title")
            .setContentText("${Money.format(item.amountMinor)} · $question")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setContentIntent(pi)
            .setFullScreenIntent(pi, true)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(ctx).notify(item.id.hashCode(), n)
    }

    fun cancel(ctx: Context, id: String) = NotificationManagerCompat.from(ctx).cancel(id.hashCode())
}
