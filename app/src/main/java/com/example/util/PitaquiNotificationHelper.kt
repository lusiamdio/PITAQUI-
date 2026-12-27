package com.example.util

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
import com.example.MainActivity
import com.example.R

/**
 * Posts real Android system notifications for live Firestore order and reservation transitions.
 * Respects Android 13+ POST_NOTIFICATIONS runtime permission without crashing or faking delivery.
 */
object PitaquiNotificationHelper {
    const val CHANNEL_ORDERS = "pitaqui_orders"
    const val CHANNEL_RESERVATIONS = "pitaqui_reservations"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val orderChannel = NotificationChannel(
            CHANNEL_ORDERS,
            "Order Updates",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Live status changes for your PITAQUI orders and deliveries."
        }
        val reservationChannel = NotificationChannel(
            CHANNEL_RESERVATIONS,
            "Table Reservations",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Confirmations and updates for your restaurant bookings."
        }
        mgr.createNotificationChannel(orderChannel)
        mgr.createNotificationChannel(reservationChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun notifyOrderUpdate(context: Context, orderId: String, title: String, message: String) {
        post(
            context = context,
            channelId = CHANNEL_ORDERS,
            notificationId = ("ord_$orderId").hashCode(),
            title = title,
            message = message
        )
    }

    fun notifyReservationUpdate(context: Context, reservationId: String, title: String, message: String) {
        post(
            context = context,
            channelId = CHANNEL_RESERVATIONS,
            notificationId = ("res_$reservationId").hashCode(),
            title = title,
            message = message
        )
    }

    private fun post(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        message: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_pitaqui)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked between check and notify
        }
    }
}
