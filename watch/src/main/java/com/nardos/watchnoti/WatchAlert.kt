package com.nardos.watchnoti

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/** The watch's own alert. Uses the same limit and on/off switch as the phone app. */
object WatchAlert {
    private const val CHANNEL = "watch_low"

    private fun prefs(c: Context) = c.getSharedPreferences("watch", Context.MODE_PRIVATE)

    fun saveSettings(c: Context, threshold: Int, enabled: Boolean) {
        prefs(c).edit().putInt("threshold", threshold).putBoolean("enabled", enabled).apply()
    }

    fun check(c: Context, reading: BatterySync.Reading) {
        val p = prefs(c)
        val threshold = p.getInt("threshold", 30)
        val enabled = p.getBoolean("enabled", true)
        if (reading.level < 0) return
        if (reading.charging || reading.level >= threshold) {
            p.edit().putBoolean("alerted", false).apply()
            NotificationManagerCompat.from(c).cancel(1)
            return
        }
        if (enabled && !p.getBoolean("alerted", false)) {
            show(c, reading.level)
            p.edit().putBoolean("alerted", true).apply()
        }
    }

    private fun show(c: Context, level: Int) {
        if (ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return
        val channel = NotificationChannel(CHANNEL, "Low watch battery", NotificationManager.IMPORTANCE_HIGH)
        c.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        val open = PendingIntent.getActivity(
            c, 0, Intent(c, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_watch)
            .setColor(0xFFC8F03C.toInt())
            .setContentTitle("Battery at $level%")
            .setContentText("Time to charge me.")
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        NotificationManagerCompat.from(c).notify(1, n)
    }
}
