package com.example.service

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.NetPulseApp
import com.example.R
import com.example.data.prefs.DataLimitDisconnectAction
import com.example.domain.DataLimitEvaluator
import com.example.domain.DataLimitStage
import com.example.domain.DataLimitStatus
import com.example.util.NetworkControlHelper
import java.util.Locale

object DataLimitNotifier {

    const val APPROACHING_NOTIFICATION_ID = 4120
    const val REACHED_NOTIFICATION_ID = 4121

    fun showLimitNotification(
        context: Context,
        status: DataLimitStatus,
        disconnectAction: DataLimitDisconnectAction,
        isTestPreview: Boolean = false
    ) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            20,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val disconnectIntent = NetworkControlHelper.buildDisconnectIntent(context, disconnectAction)
        val disconnectPendingIntent = PendingIntent.getActivity(
            context,
            21,
            disconnectIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val usedText = DataLimitEvaluator.formatPreciseBytes(status.usedBytes)
        val limitText = DataLimitEvaluator.formatPreciseBytes(status.limitBytes)
        val etaText = DataLimitEvaluator.formatEta(status.estimatedSecondsToLimit)
        val speedText = if (status.downloadMbps >= 0.5) {
            String.format(Locale.US, " at ~%.0f Mbps", status.downloadMbps)
        } else {
            ""
        }

        val isReached = status.stage == DataLimitStage.REACHED
        val prefix = if (isTestPreview) "[Preview] " else ""
        val title = if (isReached) {
            "${prefix}SpeedNet: Data Limit Reached ($limitText)"
        } else {
            "${prefix}SpeedNet: Approaching Limit ($usedText / $limitText)"
        }

        val body = if (isReached) {
            "Used $usedText of $limitText.$speedText Tap Disconnect to turn off Wi-Fi or internet."
        } else {
            "Used $usedText of $limitText$speedText. Est. $etaText remaining before cap."
        }

        val builder = NotificationCompat.Builder(context, NetPulseApp.DATA_LIMIT_ALERT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_speed)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openPendingIntent)

        if (disconnectAction != DataLimitDisconnectAction.ALERT_ONLY || isReached) {
            val actionLabel = when (disconnectAction) {
                DataLimitDisconnectAction.DISCONNECT_WIFI -> "Turn Off Wi-Fi"
                DataLimitDisconnectAction.DATA_SETTINGS -> "Data Settings"
                else -> context.getString(R.string.limit_action_disconnect)
            }
            builder.addAction(
                R.drawable.ic_stat_speed,
                actionLabel,
                disconnectPendingIntent
            )
        }

        val notifId = if (isReached) REACHED_NOTIFICATION_ID else APPROACHING_NOTIFICATION_ID
        runCatching { manager.notify(notifId, builder.build()) }
    }
}
