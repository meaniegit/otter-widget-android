package com.meaniegit.otter

import android.content.Context
import java.util.Calendar

/** Persisted pet state, mirroring the OWL widget's `state` declarations. */
data class OtterState(
    var born: Long = 0,
    var fed: Long = 0,
    var pets: Int = 0,
    var lastTap: Long = 0,
    var wakeUntil: Long = 0,
    var rainMode: String = "auto",
    var tapAt: Float = -100f,
    var tapNow: Long = 0,
    var tapX: Float = 0f,
    var tapY: Float = 0f,
    var tapKind: String = "",
    var dragAt: Float = -100f,
    var dragNow: Long = 0,
    var dragX: Float = 0f
) {
    fun hour(nowSec: Long): Int {
        val cal = Calendar.getInstance()
        cal.timeInMillis = nowSec * 1000
        return cal.get(Calendar.HOUR_OF_DAY)
    }
    fun night(nowSec: Long): Boolean {
        val h = hour(nowSec)
        return h >= 22 || h < 7
    }
}

class OtterStateStore(private val context: Context) {
    private val prefs = context.getSharedPreferences("otter", Context.MODE_PRIVATE)

    fun load(): OtterState = OtterState(
        born = prefs.getLong("born", 0),
        fed = prefs.getLong("fed", 0),
        pets = prefs.getInt("pets", 0),
        lastTap = prefs.getLong("lastTap", 0),
        wakeUntil = prefs.getLong("wakeUntil", 0),
        rainMode = prefs.getString("rainMode", "auto") ?: "auto"
    )

    fun save(s: OtterState) {
        prefs.edit()
            .putLong("born", s.born)
            .putLong("fed", s.fed)
            .putInt("pets", s.pets)
            .putLong("lastTap", s.lastTap)
            .putLong("wakeUntil", s.wakeUntil)
            .putString("rainMode", s.rainMode)
            .apply()
    }

    var wxRain: Boolean
        get() = prefs.getBoolean("wxRain", false)
        set(value) { prefs.edit().putBoolean("wxRain", value).apply() }

    var wxFetchedAt: Long
        get() = prefs.getLong("wxFetchedAt", 0)
        set(value) { prefs.edit().putLong("wxFetchedAt", value).apply() }
}
