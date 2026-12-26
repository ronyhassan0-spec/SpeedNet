package com.example.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.NetPulseApp
import com.example.R
import com.example.data.monitor.LiveSpeedSnapshot
import com.example.data.prefs.DataLimitDisconnectAction
import com.example.data.prefs.UserPreferences
import com.example.domain.DataLimitEvaluator
import com.example.domain.DataLimitStage
import com.example.domain.FormattedSpeed
import com.example.domain.SpeedFormatter
import com.example.util.NetworkControlHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class SpeedMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var collectorJob: Job? = null
    private var notificationManager: NotificationManager? = null
    private var lastAlertStage: DataLimitStage = DataLimitStage.SAFE
    private var lastAlertLimitBytes: Long = 0L

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(NotificationManager::class.java)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as NetPulseApp
        when (intent?.action) {
            ACTION_STOP -> {
                serviceScope.launch {
                    app.container.preferencesRepository.setQuickPanelEnabled(false)
                }
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                val initialNotification = buildNotification(
                    snapshot = app.container.speedMonitorEngine.snapshot.value,
                    prefs = UserPreferences(quickPanelEnabled = true)
                )
                startAsForeground(initialNotification)
                app.container.speedMonitorEngine.startMonitoring()
                startObserving()
            }
        }
        return START_STICKY
    }

    private fun startAsForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startObserving() {
        if (collectorJob?.isActive == true) return
        val app = application as NetPulseApp
        collectorJob = serviceScope.launch {
            combine(
                app.container.speedMonitorEngine.snapshot,
                app.container.preferencesRepository.preferences
            ) { snapshot, prefs -> snapshot to prefs }
                .collect { (snapshot, prefs) ->
                    if (!prefs.quickPanelEnabled) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                        return@collect
                    }
                    val notification = buildNotification(snapshot, prefs)
                    notificationManager?.notify(NOTIFICATION_ID, notification)

                    evaluateBackgroundLimitAlert(snapshot, prefs)
                }
        }
    }

    private fun evaluateBackgroundLimitAlert(
        snapshot: LiveSpeedSnapshot,
        prefs: UserPreferences
    ) {
        if (!prefs.dataLimitEnabled) {
            lastAlertStage = DataLimitStage.SAFE
            lastAlertLimitBytes = prefs.dataLimitBytes
            return
        }
        if (prefs.dataLimitBytes != lastAlertLimitBytes) {
            lastAlertStage = DataLimitStage.SAFE
            lastAlertLimitBytes = prefs.dataLimitBytes
        }

        val status = DataLimitEvaluator.evaluate(
            enabled = true,
            usedBytes = snapshot.sessionTotalBytes,
            limitBytes = prefs.dataLimitBytes,
            downloadBps = snapshot.downloadBps,
            speedAware = prefs.dataLimitSpeedAware,
            warningPercent = prefs.dataLimitWarningPercent,
            leadSeconds = prefs.dataLimitLeadSeconds
        )

        if (status.stage == DataLimitStage.SAFE) {
            lastAlertStage = DataLimitStage.SAFE
            return
        }

        val escalated = (status.stage == DataLimitStage.APPROACHING && lastAlertStage == DataLimitStage.SAFE) ||
            (status.stage == DataLimitStage.REACHED && lastAlertStage != DataLimitStage.REACHED)

        if (escalated) {
            lastAlertStage = status.stage
            if (prefs.dataLimitPopupEnabled) {
                DataLimitNotifier.showLimitNotification(
                    context = this,
                    status = status,
                    disconnectAction = prefs.dataLimitDisconnectAction
                )
            }
            if (status.stage == DataLimitStage.REACHED &&
                prefs.dataLimitAutoOpenPanel &&
                prefs.dataLimitDisconnectAction != DataLimitDisconnectAction.ALERT_ONLY
            ) {
                NetworkControlHelper.executeDisconnectAction(this, prefs.dataLimitDisconnectAction)
            }
        }
    }

    private fun buildNotification(
        snapshot: LiveSpeedSnapshot,
        prefs: UserPreferences
    ): Notification {
        val combinedFmt = SpeedFormatter.formatSpeed(snapshot.combinedBps)
        val downFmt = SpeedFormatter.formatSpeed(snapshot.downloadBps)
        val upFmt = SpeedFormatter.formatSpeed(snapshot.uploadBps)
        val totalFmt = SpeedFormatter.formatBytes(snapshot.sessionTotalBytes)

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, SpeedMonitorService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = getString(
            R.string.notification_title_format,
            combinedFmt.display,
            snapshot.activeNetwork.primary.displayName
        )
        val text = getString(
            R.string.notification_text_format,
            downFmt.display,
            upFmt.display,
            totalFmt.display
        )

        val accentColor = if (prefs.darkInstrumentTheme) {
            prefs.indicatorColor.darkHex.toInt()
        } else {
            prefs.indicatorColor.lightHex.toInt()
        }

        val visibility = if (prefs.showOnLockScreen) {
            NotificationCompat.VISIBILITY_PUBLIC
        } else {
            NotificationCompat.VISIBILITY_SECRET
        }

        val speedIcon = createSpeedStatusBitmap(combinedFmt)

        return NotificationCompat.Builder(this, NetPulseApp.SPEED_CHANNEL_ID)
            .setSmallIcon(IconCompat.createWithBitmap(speedIcon))
            .setContentTitle(title)
            .setContentText(text)
            .setColor(accentColor)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(visibility)
            .setContentIntent(openPendingIntent)
            .addAction(
                R.drawable.ic_stat_speed,
                getString(R.string.notification_action_stop),
                stopPendingIntent
            )
            .build()
    }

    private fun createSpeedStatusBitmap(speed: FormattedSpeed): Bitmap {
        val size = 96
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = when (speed.numberText.length) {
                1, 2 -> 50f
                3 -> 43f
                else -> 36f // e.g. "99.9"
            }
        }

        val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 26f
        }

        canvas.drawText(speed.numberText, size / 2f, 47f, valuePaint)
        canvas.drawText(speed.unit.uppercase(), size / 2f, 82f, unitPaint)
        return bitmap
    }

    override fun onDestroy() {
        collectorJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val NOTIFICATION_ID = 4109
        const val ACTION_START = "com.example.action.START_SPEED_MONITOR"
        const val ACTION_STOP = "com.example.action.STOP_SPEED_MONITOR"

        fun start(context: Context) {
            val intent = Intent(context, SpeedMonitorService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, SpeedMonitorService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
