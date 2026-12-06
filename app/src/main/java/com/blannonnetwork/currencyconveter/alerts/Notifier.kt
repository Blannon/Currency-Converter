package com.blannonnetwork.currencyconveter.alerts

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
import com.blannonnetwork.currencyconveter.R
import com.blannonnetwork.currencyconveter.presentation.MainActivity

object Notifier {
    private const val CHANNEL_ALERTS = "rate_alerts"
    private const val CHANNEL_DAILY = "daily_rate"
    private const val DAILY_ID = 1

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ALERTS, context.getString(R.string.channel_alerts), NotificationManager.IMPORTANCE_HIGH),
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_DAILY, context.getString(R.string.channel_daily), NotificationManager.IMPORTANCE_LOW),
        )
    }

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun showAlert(
        context: Context,
        id: Int,
        title: String,
        text: String,
    ) = show(context, CHANNEL_ALERTS, id, title, text)

    fun showDaily(
        context: Context,
        title: String,
        text: String,
    ) = show(context, CHANNEL_DAILY, DAILY_ID, title, text)

    private fun show(
        context: Context,
        channel: String,
        id: Int,
        title: String,
        text: String,
    ) {
        val priority = if (channel == CHANNEL_ALERTS) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_LOW
        if (!canNotify(context)) return
        val intent =
            PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE,
            )
        val notification =
            NotificationCompat.Builder(context, channel)
                .setSmallIcon(R.drawable.ic_stat_rate)
                .setContentTitle(title)
                .setContentText(text)
                .setPriority(priority)
                .setContentIntent(intent)
                .setAutoCancel(true)
                .build()
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (ignored: SecurityException) {
            // Permission revoked between the check and the call; nothing to do.
        }
    }
}
