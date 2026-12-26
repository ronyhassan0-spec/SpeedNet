package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import com.example.di.AppContainer

class NetPulseApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return

            val speedChannel = NotificationChannel(
                SPEED_CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_description)
                setShowBadge(false)
                enableLights(false)
                enableVibration(false)
                setSound(null, null)
            }

            val alertSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttrs = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                .build()

            val dataLimitChannel = NotificationChannel(
                DATA_LIMIT_ALERT_CHANNEL_ID,
                getString(R.string.limit_alert_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.limit_alert_channel_desc)
                enableLights(true)
                enableVibration(true)
                setSound(alertSound, audioAttrs)
                setShowBadge(true)
            }

            manager.createNotificationChannel(speedChannel)
            manager.createNotificationChannel(dataLimitChannel)
        }
    }

    companion object {
        const val SPEED_CHANNEL_ID = "netpulse_live_speed_channel"
        const val DATA_LIMIT_ALERT_CHANNEL_ID = "speednet_data_limit_alert_channel"
    }
}
