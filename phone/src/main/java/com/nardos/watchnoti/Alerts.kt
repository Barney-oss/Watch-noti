package com.nardos.watchnoti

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

object Alerts {
    private const val CHANNEL = "watch_low"
    private const val LIME = 0xFFC8F03C.toInt()

    fun ensureChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL, "Low watch battery", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Tells you when your watch needs charging"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** Decide whether this reading deserves an alert. */
    fun check(context: Context) {
        val s = Store(context)
        if (s.level < 0) return
        if (s.charging || s.level >= s.threshold) {
            s.alerted = false // back to normal: ready to warn next time
            return
        }
        if (s.enabled && !s.alerted) {
            show(context, "Your watch is at ${s.level}%", "Time to put it on the charger.")
            s.alerted = true
        }
    }

    fun show(context: Context, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_watch)
            .setColor(LIME)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            // Keep it off the watch itself; this alert is for the phone.
            .setLocalOnly(true)
            .build()
        NotificationManagerCompat.from(context).notify(1, n)
    }
}
