package com.nardos.watchnoti

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Opening this once starts the checks. After that it runs on its own. */
class MainActivity : Activity() {

    private val scope: CoroutineScope = MainScope()
    private lateinit var level: TextView
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        level = TextView(this).apply {
            setTextColor(Color.parseColor("#C8F03C"))
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            setTextColor(Color.parseColor("#A3A398"))
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(24, 6, 24, 0)
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#0C0D0A"))
            addView(TextView(context).apply {
                text = "Watch Noti"
                setTextColor(Color.parseColor("#F1F1EA"))
                textSize = 14f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                gravity = Gravity.CENTER
            })
            addView(level)
            addView(status)
        }
        setContentView(root)
        BatteryWorker.schedule(this)
        if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
    }

    override fun onResume() {
        super.onResume()
        val now = BatterySync.read(this)
        level.text = "${now.level}%"
        status.text = "Sending to your phone…"
        scope.launch {
            val ok = withContext(Dispatchers.IO) { runCatching { BatterySync.send(this@MainActivity) }.isSuccess }
            status.text = if (ok) "Your phone is watching.\nChecks every 15 min." else "Couldn't reach your phone"
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
