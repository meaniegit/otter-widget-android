package com.meaniegit.otter

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.os.SystemClock
import android.util.TypedValue
import android.widget.RemoteViews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class OtterWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val store = OtterStateStore(context)
        maybeFetchWeather(context, store)
        for (id in ids) render(context, manager, id, store)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle
    ) = render(context, manager, id, OtterStateStore(context))

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val manager = AppWidgetManager.getInstance(context)
        when (intent.action) {
            ACTION_TAP -> {
                val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
                val store = OtterStateStore(context)
                val s = store.load()
                val now = System.currentTimeMillis() / 1000
                val frame = SystemClock.elapsedRealtime() / 1000f
                val opts = manager.getAppWidgetOptions(id)
                val wDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 300).toFloat()
                val hDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 300).toFloat()
                val g = OtterLogic.geometry(wDp, hDp)
                OtterLogic.tap(s, g, intent.getFloatExtra(EXTRA_X, 0f), intent.getFloatExtra(EXTRA_Y, 0f), now, frame)
                store.save(s)
                render(context, manager, id, store)
                scheduleTicks(context, id, 3)
            }
            ACTION_TICK -> {
                val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
                render(context, manager, id, OtterStateStore(context))
                val remaining = intent.getIntExtra(EXTRA_REMAINING, 1)
                if (remaining > 1) scheduleTicks(context, id, remaining - 1)
            }
        }
    }

    private fun render(context: Context, manager: AppWidgetManager, id: Int, store: OtterStateStore) {
        val opts = manager.getAppWidgetOptions(id)
        val wDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 300)
        val hDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 300)
        val wPx = dpToPx(context, wDp.toFloat()).toInt().coerceAtLeast(48)
        val hPx = dpToPx(context, hDp.toFloat()).toInt().coerceAtLeast(48)

        val bitmap = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        val now = System.currentTimeMillis() / 1000
        OtterArt.draw(
            Canvas(bitmap), wPx.toFloat(), hPx.toFloat(), store.load(), now,
            SystemClock.elapsedRealtime() / 1000f, store.wxRain
        )

        val views = RemoteViews(context.packageName, R.layout.widget_otter)
        views.setImageViewBitmap(R.id.otter_image, bitmap)
        val cells = intArrayOf(
            R.id.tap_0_0, R.id.tap_1_0, R.id.tap_2_0, R.id.tap_3_0,
            R.id.tap_0_1, R.id.tap_1_1, R.id.tap_2_1, R.id.tap_3_1,
            R.id.tap_0_2, R.id.tap_1_2, R.id.tap_2_2, R.id.tap_3_2,
            R.id.tap_0_3, R.id.tap_1_3, R.id.tap_2_3, R.id.tap_3_3
        )
        for (row in 0..3) {
            for (col in 0..3) {
                val x = (col + 0.5f) * wDp / 4f
                val y = (row + 0.5f) * hDp / 4f
                views.setOnClickPendingIntent(cells[row * 4 + col], tapIntent(context, id, x, y))
            }
        }
        manager.updateAppWidget(id, views)
    }

    private fun tapIntent(context: Context, id: Int, x: Float, y: Float): PendingIntent {
        val i = Intent(context, OtterWidgetProvider::class.java).apply {
            action = ACTION_TAP
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            putExtra(EXTRA_X, x)
            putExtra(EXTRA_Y, y)
        }
        return PendingIntent.getBroadcast(
            context, id * 17 + 1, i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun scheduleTicks(context: Context, id: Int, remaining: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val i = Intent(context, OtterWidgetProvider::class.java).apply {
            action = ACTION_TICK
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            putExtra(EXTRA_REMAINING, remaining - 1)
        }
        val pi = PendingIntent.getBroadcast(
            context, id * 17 + 20 - remaining, i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        // Inexact alarm: no SCHEDULE_EXACT_ALARM permission needed on Pixel.
        am.setAndAllowWhileIdle(AlarmManager.RTC, System.currentTimeMillis() + 1000, pi)
    }

    private fun maybeFetchWeather(context: Context, store: OtterStateStore) {
        val now = System.currentTimeMillis() / 1000
        if (now - store.wxFetchedAt < 30 * 60) return
        store.wxFetchedAt = now
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val conn = URL("https://wttr.in/?format=j1").openConnection() as HttpURLConnection
                conn.connectTimeout = 10_000
                conn.readTimeout = 10_000
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val desc = JSONObject(body)
                    .getJSONArray("current_condition").getJSONObject(0)
                    .getJSONArray("weatherDesc").getJSONObject(0)
                    .getString("value").lowercase()
                val rain = listOf("rain", "drizzle", "shower", "sleet").any { desc.contains(it) }
                withContext(Dispatchers.Main) { store.wxRain = rain }
            } catch (_: Exception) {
                // Offline just means no real rain; the reeds still toggle it.
            }
        }
    }

    private fun dpToPx(context: Context, dp: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, context.resources.displayMetrics)

    companion object {
        const val ACTION_TAP = "com.meaniegit.otter.ACTION_TAP"
        const val ACTION_TICK = "com.meaniegit.otter.ACTION_TICK"
        const val EXTRA_X = "x"
        const val EXTRA_Y = "y"
        const val EXTRA_REMAINING = "remaining"
    }
}
