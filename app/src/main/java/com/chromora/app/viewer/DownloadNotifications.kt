package com.chromora.app.viewer

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.chromora.app.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Notifications never contain wallpaper previews or credentials. */
@Singleton
class DownloadNotifications @Inject constructor(@ApplicationContext private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val channelId = "wallpaper_downloads"
    private fun tag(id: String) = "wallpaper-download-$id"
    private fun available(): Boolean = manager.areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)

    private fun builder(title: String, text: String): Notification.Builder {
        manager.createNotificationChannel(NotificationChannel(channelId, "Wallpaper downloads", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Download progress and completed wallpapers"
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        })
        return Notification.Builder(context, channelId).setSmallIcon(R.drawable.ic_download)
            .setContentTitle(title).setContentText(text).setOnlyAlertOnce(true).setVisibility(Notification.VISIBILITY_PRIVATE)
    }

    @SuppressLint("MissingPermission")
    private fun send(id: String, build: () -> Notification) {
        // Revocation or a notification subsystem failure must never interrupt a download.
        try { if (available()) manager.notify(tag(id), 1, build()) } catch (_: RuntimeException) { }
    }

    fun progress(id: String, percent: Int?) = send(id) {
        val finalizing = percent != null && percent >= 100
        builder("Downloading wallpaper", if (finalizing) "Finishing download…" else percent?.let { "$it%" } ?: "Downloading…")
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setProgress(100, percent?.coerceIn(0, 100) ?: 0, percent == null || finalizing).build()
    }

    fun complete(id: String, uri: Uri, mime: String) = send(id) {
        val open = Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            .apply { clipData = ClipData.newRawUri("Wallpaper", uri) }
        val pending = PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        builder("Wallpaper downloaded", "Saved to your download folder · Tap to open")
            .setContentIntent(pending).setAutoCancel(true).build()
    }

    fun failed(id: String, message: String) = send(id) {
        builder("Wallpaper download failed", message).setAutoCancel(true).build()
    }

    fun cancel(id: String) { try { manager.cancel(tag(id), 1) } catch (_: RuntimeException) { } }
}
