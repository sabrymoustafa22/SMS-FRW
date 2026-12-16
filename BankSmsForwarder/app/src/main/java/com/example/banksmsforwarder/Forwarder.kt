package com.example.banksmsforwarder

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telephony.SmsManager

/** Sends a message on to the target number, logs it, and shows a notification. */
object Forwarder {
    const val ACTION_SENT = "com.example.banksmsforwarder.SMS_SENT"
    const val EXTRA_ID = "log_id"
    private const val CHANNEL = "forwarded"

    fun forward(ctx: Context, target: String, sender: String, body: String, isTest: Boolean = false) {
        val id = System.currentTimeMillis() + (Math.random() * 1000).toLong()
        val text = if (isTest) body else "تحويل من $sender:\n$body"
        LogStore.add(ctx, id, sender, body, LogStore.STATUS_SENDING)

        try {
            val sms = smsManager(ctx)
            val parts = sms.divideMessage(text)
            val sentIntent = Intent(ctx, SentReceiver::class.java)
                .setAction(ACTION_SENT)
                .putExtra(EXTRA_ID, id)
            val pi = PendingIntent.getBroadcast(
                ctx,
                (id % Int.MAX_VALUE).toInt(),
                sentIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val sentList = ArrayList<PendingIntent>()
            repeat(parts.size) { sentList.add(pi) }
            sms.sendMultipartTextMessage(target, null, parts, sentList, null)
            notify(ctx, "تم تحويل رسالة من $sender", "إلى $target")
        } catch (e: Exception) {
            LogStore.updateStatus(ctx, id, "${LogStore.STATUS_FAILED_PREFIX} ${e.message ?: ""}")
            notify(ctx, "فشل تحويل رسالة من $sender", e.message ?: "")
        }
    }

    @Suppress("DEPRECATION")
    private fun smsManager(ctx: Context): SmsManager =
        if (Build.VERSION.SDK_INT >= 31) ctx.getSystemService(SmsManager::class.java)
        else SmsManager.getDefault()

    private fun notify(ctx: Context, title: String, text: String) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "الرسائل المحوّلة", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        @Suppress("DEPRECATION")
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(ctx, CHANNEL) else Notification.Builder(ctx)
        val n = b.setSmallIcon(android.R.drawable.ic_dialog_email)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            nm.notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), n)
        } catch (_: SecurityException) {
            // Notifications not allowed: forwarding still works, just no notification.
        }
    }
}
