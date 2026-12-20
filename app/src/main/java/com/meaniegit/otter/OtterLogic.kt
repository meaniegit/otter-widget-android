package com.meaniegit.otter

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/** Shared tap/drag rules, identical to the OWL widget's handlers. */
object OtterLogic {
    fun geometry(w: Float, h: Float): Geometry {
        val p = max(2f, min(floor(min(w / 34f, h / 30f)), 8f))
        val waterY = floor((h - 16f) * 0.52f / p) * p
        return Geometry(
            p = p,
            waterY = waterY,
            bodyX = floor((w / 2f - 15 * p) / p) * p,
            bodyY = waterY - 9 * p,
            padX = floor((w - 8 * p) / p) * p,
            padY = floor((h - 16f - 6 * p) / p) * p
        )
    }

    data class Geometry(val p: Float, val waterY: Float, val bodyX: Float, val bodyY: Float, val padX: Float, val padY: Float)

    fun tap(s: OtterState, g: Geometry, x: Float, y: Float, now: Long, frame: Float): String {
        val asleep = ((s.night(now) || now - s.lastTap > 300) && now >= s.wakeUntil)
        val kind = when {
            x < 6 * g.p -> "rain"
            asleep -> if (now - s.tapNow <= 3 && s.tapKind == "peek") "wake" else "peek"
            x >= g.bodyX + 3 * g.p && x < g.bodyX + 28 * g.p && y >= g.bodyY - g.p && y <= g.bodyY + 12 * g.p ->
                if (now - s.tapNow <= 2 && (s.tapKind == "pet" || s.tapKind == "tickle")) "tickle" else "pet"
            x >= g.padX - 6 * g.p && x <= g.padX + 6 * g.p && y >= g.padY - 5 * g.p -> "feed"
            y > g.waterY -> "splash"
            else -> "look"
        }
        if (kind == "pet" || kind == "tickle") s.pets++
        if (kind == "feed") s.fed = now
        if (kind == "wake") s.wakeUntil = now + 120
        if (kind == "rain") s.rainMode = when (s.rainMode) { "auto" -> "on"; "on" -> "off"; else -> "auto" }
        if (kind != "peek" && kind != "rain") s.lastTap = now
        if (s.born == 0L) s.born = now
        s.tapAt = frame
        s.tapNow = now
        s.tapX = x
        s.tapY = y
        s.tapKind = kind
        return kind
    }

    fun drag(s: OtterState, dx: Float, now: Long, frame: Float) {
        s.dragX = max(-60f, min(60f, (if (frame - s.dragAt < 0.5f) s.dragX else 0f) + dx))
        s.dragAt = frame
        s.dragNow = now
        val asleep = (s.night(now) || now - s.lastTap > 300) && now >= s.wakeUntil
        if (!asleep) s.lastTap = now
    }
}
