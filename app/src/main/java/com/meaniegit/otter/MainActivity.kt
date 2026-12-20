package com.meaniegit.otter

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(OtterView(this))
        title = "Otter"
        // Refresh any placed widgets when the app is opened.
        val ids = AppWidgetManager.getInstance(this)
            .getAppWidgetIds(ComponentName(this, OtterWidgetProvider::class.java))
        val intent = android.content.Intent(this, OtterWidgetProvider::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        }
        sendBroadcast(intent)
    }
}
