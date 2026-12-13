package com.frostfall.snow.ui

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
import com.frostfall.snow.R

/** 发现新版本时的系统通知。渠道是低优先级，不响铃、不弹横幅。 */
object UpdateNotifier {
    const val CHANNEL_ID = "update"
    private const val DOWNLOAD_CHANNEL_ID = "download"
    private const val NOTIFICATION_ID = 4102
    private const val DOWNLOAD_ID = 4103

    fun canNotify(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "版本更新",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "发现新版本时提醒，点开可进入更新页"
            setShowBadge(true)
        }
        context.getSystemService(NotificationManager::class.java)
            ?.createNotificationChannel(channel)
    }

    fun show(context: Context, info: UpdateInfo) {
        if (!canNotify(context)) return
        ensureChannel(context)
        val open = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(MainActivity.EXTRA_OPEN_UPDATE, true)
        }
        val pending = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val detail = if (info.sizeBytes > 0) {
            String.format(java.util.Locale.US, "点开查看更新内容 · %.1f MB", info.sizeBytes / 1024.0 / 1024.0)
        } else {
            "点开查看更新内容"
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("霜落 ${info.versionName} 可以更新")
            .setContentText(detail)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pending)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    // ---- 下载进度 ----

    private fun ensureDownloadChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            DOWNLOAD_CHANNEL_ID,
            "更新下载",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "下载安装包时显示进度"
            setShowBadge(false)
        }
        context.getSystemService(NotificationManager::class.java)
            ?.createNotificationChannel(channel)
    }

    private fun openAppPending(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(MainActivity.EXTRA_OPEN_UPDATE, true)
        }
        return PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** 下载中：常驻通知 + 进度条，不含声音。percent 为 0 时显示不确定进度。 */
    fun showProgress(context: Context, version: String, percent: Int) {
        if (!canNotify(context)) return
        ensureDownloadChannel(context)
        val pct = percent.coerceIn(0, 100)
        val notification = NotificationCompat.Builder(context, DOWNLOAD_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("正在下载霜落 $version")
            .setContentText(if (pct > 0) "$pct%" else "准备中…")
            .setProgress(100, pct, pct <= 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppPending(context))
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(DOWNLOAD_ID, notification)
        }
    }

    /** 下载完成：点通知直接拉起安装器。 */
    fun showDownloaded(context: Context, version: String, file: java.io.File) {
        if (!canNotify(context)) return
        ensureDownloadChannel(context)
        val install = PendingIntent.getActivity(
            context,
            DOWNLOAD_ID,
            UpdateManager.installIntent(context, file),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, DOWNLOAD_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("霜落 $version 下载完成")
            .setContentText("点这里安装")
            .setAutoCancel(true)
            .setOngoing(false)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(install)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(DOWNLOAD_ID, notification)
        }
    }

    fun cancelDownload(context: Context) {
        runCatching { NotificationManagerCompat.from(context).cancel(DOWNLOAD_ID) }
    }
}
