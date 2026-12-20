package com.meaniegit.otter

import android.content.Context
import android.graphics.Canvas
import android.os.SystemClock
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Full-tile interactive view used by MainActivity. */
class OtterView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private val store = OtterStateStore(context)
    private var wxRain = store.wxRain
    private var lastX = 0f
    private var running = true

    init {
        setBackgroundColor(0xFF12161E.toInt())
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val conn = URL("https://wttr.in/?format=j1").openConnection() as HttpURLConnection
                conn.connectTimeout = 10_000
                conn.readTimeout = 10_000
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val desc = JSONObject(body).getJSONArray("current_condition").getJSONObject(0)
                    .getJSONArray("weatherDesc").getJSONObject(0).getString("value").lowercase()
                wxRain = listOf("rain", "drizzle", "shower", "sleet").any { desc.contains(it) }
                store.wxRain = wxRain
            } catch (_: Exception) {}
        }
    }

    override fun onDraw(canvas: Canvas) {
        val now = System.currentTimeMillis() / 1000
        OtterArt.draw(canvas, width.toFloat(), height.toFloat(), store.load(), now,
            SystemClock.elapsedRealtime() / 1000f, wxRain)
        if (running) postInvalidateOnAnimation()
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val now = System.currentTimeMillis() / 1000
        val frame = SystemClock.elapsedRealtime() / 1000f
        val s = store.load()
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> lastX = e.x
            MotionEvent.ACTION_UP -> {
                OtterLogic.tap(s, OtterLogic.geometry(width.toFloat(), height.toFloat()), e.x, e.y, now, frame)
                store.save(s)
                invalidate()
            }
            MotionEvent.ACTION_MOVE -> {
                OtterLogic.drag(s, e.x - lastX, now, frame)
                lastX = e.x
                store.save(s)
                invalidate()
            }
        }
        return true
    }

    override fun onDetachedFromWindow() {
        running = false
        super.onDetachedFromWindow()
    }
}
