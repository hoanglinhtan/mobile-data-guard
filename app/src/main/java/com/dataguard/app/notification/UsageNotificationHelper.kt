package com.dataguard.app.notification

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.dataguard.app.MainActivity
import com.dataguard.app.R
import com.dataguard.app.data.PermissionHelper
import com.dataguard.app.domain.ByteFormatter

object UsageNotificationHelper {
    const val CHANNEL_WARNING_ID = "daily_data_warning"
    const val CHANNEL_CRITICAL_ID = "daily_data_critical"

    private const val NOTIFICATION_ID_WARNING = 1001
    private const val NOTIFICATION_ID_CRITICAL = 1002
    private const val NOTIFICATION_ID_TEST = 1003

    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val warningChannel = NotificationChannel(
            CHANNEL_WARNING_ID,
            context.getString(R.string.channel_warning_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_warning_desc)
        }

        val criticalChannel = NotificationChannel(
            CHANNEL_CRITICAL_ID,
            context.getString(R.string.channel_critical_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_critical_desc)
            enableVibration(true)
        }

        manager.createNotificationChannel(warningChannel)
        manager.createNotificationChannel(criticalChannel)
    }

    @SuppressLint("MissingPermission")
    fun showWarningNotification(
        context: Context,
        usedBytes: Long,
        dailyLimitMb: Long,
        percentUsed: Int
    ): Boolean {
        if (!PermissionHelper.hasNotificationPermission(context)) return false
        createChannels(context)

        val usedText = ByteFormatter.formatBytes(usedBytes)
        val limitText = ByteFormatter.formatMegabytes(dailyLimitMb)
        val notification = NotificationCompat.Builder(context, CHANNEL_WARNING_ID)
            .setSmallIcon(R.drawable.ic_notification_data)
            .setContentTitle("Cảnh báo dung lượng 4G/5G ($percentUsed%)")
            .setContentText("Bạn đã dùng $usedText / $limitText hôm nay.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Lưu lượng di động hôm nay đã đạt $usedText ($percentUsed% giới hạn $limitText). " +
                        "Hãy chuyển sang Wi-Fi nếu cần tiết kiệm dung lượng."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent(context))
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_WARNING, notification)
        return true
    }

    @SuppressLint("MissingPermission")
    fun showLimitExceededNotification(
        context: Context,
        usedBytes: Long,
        dailyLimitMb: Long,
        percentUsed: Int
    ): Boolean {
        if (!PermissionHelper.hasNotificationPermission(context)) return false
        createChannels(context)

        val usedText = ByteFormatter.formatBytes(usedBytes)
        val limitText = ByteFormatter.formatMegabytes(dailyLimitMb)
        val notification = NotificationCompat.Builder(context, CHANNEL_CRITICAL_ID)
            .setSmallIcon(R.drawable.ic_notification_data)
            .setContentTitle("Đã vượt giới hạn 4G/5G hôm nay!")
            .setContentText("Đã dùng $usedText / $limitText ($percentUsed%).")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Bạn đã sử dụng $usedText dữ liệu di động hôm nay, vượt giới hạn $limitText ($percentUsed%). " +
                        "Cân nhắc tắt dữ liệu di động hoặc chuyển sang Wi-Fi."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent(context))
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_CRITICAL, notification)
        return true
    }

    @SuppressLint("MissingPermission")
    fun showTestNotification(
        context: Context,
        usedBytes: Long,
        dailyLimitMb: Long
    ): Boolean {
        if (!PermissionHelper.hasNotificationPermission(context)) return false
        createChannels(context)

        val usedText = ByteFormatter.formatBytes(usedBytes)
        val limitText = ByteFormatter.formatMegabytes(dailyLimitMb)
        val notification = NotificationCompat.Builder(context, CHANNEL_WARNING_ID)
            .setSmallIcon(R.drawable.ic_notification_data)
            .setContentTitle("Mobile Data Guard đang hoạt động")
            .setContentText("Hôm nay: $usedText / $limitText · Cảnh báo hoạt động bình thường.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent(context))
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_TEST, notification)
        return true
    }

    private fun openAppPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
