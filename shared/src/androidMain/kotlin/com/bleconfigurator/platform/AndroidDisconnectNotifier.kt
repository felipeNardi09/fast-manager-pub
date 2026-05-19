package com.bleconfigurator.platform

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

class AndroidDisconnectNotifier(private val context: Context) : DisconnectNotifier {

    private val manager: NotificationManager? =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

    private var channelEnsured = false

    override fun notifyDisconnected(deviceId: String, deviceName: String?) {
        val nm = manager ?: return
        ensureChannel(nm)
        val label = deviceName?.takeIf { it.isNotBlank() } ?: deviceId
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle("$label desconectado")
            .setContentText("A conexão Bluetooth com \"$label\" foi perdida.")
            .setStyle(
                Notification.BigTextStyle()
                    .bigText("A conexão Bluetooth com \"$label\" foi perdida.")
            )
            .setTicker("$label desconectado")
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setCategory(Notification.CATEGORY_ERROR)
            .build()
        try {
            nm.notify(notificationIdFor(deviceId), notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted on Android 13+; silently skip.
        }
    }

    private fun ensureChannel(nm: NotificationManager) {
        if (channelEnsured) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val existing = nm.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Conexão Bluetooth",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Avisa quando um dispositivo Bluetooth conectado é perdido."
                }
                nm.createNotificationChannel(channel)
            }
        }
        channelEnsured = true
    }

    private fun notificationIdFor(deviceId: String): Int =
        NOTIFICATION_ID_BASE + (deviceId.hashCode() and 0x7FFFFFFF) % 10_000

    private companion object {
        const val CHANNEL_ID = "ble_disconnect"
        const val NOTIFICATION_ID_BASE = 4200
    }
}
