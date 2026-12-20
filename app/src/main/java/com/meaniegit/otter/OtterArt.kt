package com.meaniegit.otter

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.*

/** Pixel-art renderer ported from meaniegit's Omarchy/OWL "otter" widget. */
object OtterArt {
    private const val TEXT_H = 16f

    private val FUR = 0xFF8A5A2E.toInt()
    private val FUR_DARK = 0xFF4A2F18.toInt()
    private val CREAM = 0xFFF3E7D3.toInt()
    private val WHISKER = 0xFFFFFAF0.toInt()
    private val INK = 0xFF201009.toInt()
    private val STONE = 0xFF8E9AA6.toInt()
    private val HEART = 0xFFE8506A.toInt()
    private val BLUSH = 0xFFFF7A88.toInt()
    private val YELLOW = 0xFFFFD45A.toInt()

    private val OTTER = listOf(
        "..............................",
        "...................bb...bb....",
        ".................bbbbbbbbbb...",
        "................bbbbbbbbbbbb..",
        "..............bbbccccccccbbb..",
        "...bbbbbbbbbbbbbbbccccccccbb..",
        "...bbcccccssssccbbccccccccbb..",
        "...bbcccccssssccbbccccccccbb..",
        "...bbcccccssssccbbccwwwwccbb..",
        "...bbcccccccccccbbccwkkwccbb..",
        "...dddddddddddddbbbccccccbbb.."
    )
    private val TAIL = listOf(
        ".bbbbbbb.",
        "dbbbbbbbd",
        "ddbbbbdd.",
        ".dddddd..",
        "..dddd...",
        "...dd...."
    )
    private val FISH = listOf(
        "...oooo...",
        "..ooooo.oo",
        ".oowkooooo",
        "..ooooo.oo",
        "...oooo..."
    )
    private val HEART_ART = listOf(".h.h.", "hhhhh", "hhhhh", ".hhh.", "..h..")

    fun draw(
        canvas: Canvas,
        w: Float,
        h: Float,
        s: OtterState,
        nowSec: Long,
        frameSec: Float,
        wxRain: Boolean
    ) {
        fun clamp(x: Float, lo: Float, hi: Float) = max(lo, min(x, hi))
        fun sin(x: Double) = kotlin.math.sin(x).toFloat()
        fun sin(x: Float) = kotlin.math.sin(x)
        fun cos(x: Double) = kotlin.math.cos(x).toFloat()
        fun cos(x: Float) = kotlin.math.cos(x)
        fun abs(x: Double) = kotlin.math.abs(x).toFloat()
        fun abs(x: Float) = kotlin.math.abs(x)
        fun round(x: Double) = kotlin.math.round(x).toFloat()
        fun round(x: Float) = kotlin.math.round(x)
        fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
        val p = clamp(floor(min(w / 34f, h / 30f)), 2f, 8f)
        val step = p + 0.5f
        val hour = s.hour(nowSec)
        val night = s.night(nowSec)
        val idle = nowSec - s.lastTap > 300
        val asleep = (night || idle) && nowSec >= s.wakeUntil
        val hungry = s.fed > 0 && nowSec - s.fed > 6 * 3600
        val day = if (s.born > 0) floor((nowSec - s.born) / 86400f).toInt() + 1 else 1
        val raining = s.rainMode == "on" || (s.rainMode == "auto" && wxRain)

        val waterY = floor((h - TEXT_H) * 0.52f / p) * p
        val bodyX = floor((w / 2f - 15 * p) / p) * p
        val bodyY = waterY - 9 * p
        val padX = floor((w - 8 * p) / p) * p
        val padY = floor((h - TEXT_H - 6 * p) / p) * p

        val background = 0xFF12161E.toInt()
        val foreground = 0xFFE6EDF3.toInt()
        val muted = 0xFF9AA5B1.toInt()
        val green = 0xFF4CAF50.toInt()
        val blue = 0xFF2196F3.toInt()
        val orange = 0xFFFFA726.toInt()
        val yellowC = 0xFFFFD45A.toInt()

        fun mix(a: Int, b: Int, t: Float): Int {
            val ta = t.coerceIn(0f, 1f)
            val ar = Color.red(a); val ag = Color.green(a); val ab = Color.blue(a)
            val br = Color.red(b); val bg = Color.green(b); val bb = Color.blue(b)
            return Color.rgb(
                (ar + (br - ar) * ta).toInt(),
                (ag + (bg - ag) * ta).toInt(),
                (ab + (bb - ab) * ta).toInt()
            )
        }
        fun alpha(c: Int, a: Float) = Color.argb((a.coerceIn(0f, 1f) * 255).toInt(), Color.red(c), Color.green(c), Color.blue(c))

        val leaf = mix(green, background, 0.2f)
        val leafLight = mix(green, foreground, 0.25f)
        val leafDark = mix(green, background, 0.45f)
        val water = mix(blue, background, 0.55f)
        val waterDark = mix(blue, background, 0.72f)
        val waterLight = mix(blue, foreground, 0.3f)
        val pal = mapOf('b' to FUR, 'd' to FUR_DARK, 'c' to CREAM, 'w' to WHISKER, 'k' to INK, 's' to STONE, 'o' to orange, 'h' to HEART)
        val bodyPal = mapOf('b' to FUR, 'd' to FUR_DARK, 'c' to CREAM, 'w' to WHISKER, 'k' to INK, 's' to STONE)
        val fishPal = mapOf('o' to orange, 'w' to CREAM, 'k' to INK)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        fun rect(x: Float, y: Float, rw: Float, rh: Float, color: Int, radius: Float = 0f) {
            paint.color = color
            paint.style = Paint.Style.FILL
            if (radius <= 0f) canvas.drawRect(x, y, x + rw, y + rh, paint)
            else canvas.drawRoundRect(RectF(x, y, x + rw, y + rh), radius, radius, paint)
        }
        fun circle(cx: Float, cy: Float, r: Float, color: Int? = null, stroke: Int? = null, width: Float = step) {
            paint.style = if (color != null) Paint.Style.FILL else Paint.Style.STROKE
            paint.color = color ?: stroke ?: 0
            if (stroke != null) paint.strokeWidth = width
            canvas.drawCircle(cx, cy, r, paint)
        }
        fun sprite(rows: List<String>, x: Float, y: Float, px: Float, palette: Map<Char, Int>, opacity: Float = 1f) {
            for (ry in rows.indices) {
                val row = rows[ry]
                for (rx in row.indices) {
                    val c = palette[row[rx]] ?: continue
                    val a = (opacity.coerceIn(0f, 1f) * 255).toInt()
                    rect(x + rx * px, y + ry * px, px + 0.5f, px + 0.5f, Color.argb(a, Color.red(c), Color.green(c), Color.blue(c)))
                }
            }
        }
        fun arc(cx: Float, cy: Float, r: Float, start: Float, sweep: Float, color: Int) {
            paint.color = color
            paint.style = Paint.Style.FILL
            canvas.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), start, sweep, true, paint)
        }
        fun text(str: String, x: Float, y: Float, size: Float, color: Int, align: Paint.Align = Paint.Align.LEFT, bold: Boolean = false) {
            paint.color = color
            paint.textSize = size
            paint.typeface = if (bold) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
            paint.textAlign = align
            canvas.drawText(str, x, y, paint)
        }
        fun sign(v: Float) = if (v > 0) 1 else if (v < 0) -1 else 0

        // Sky at night.
        if (night) {
            for (c in 0 until 25) {
                val i = c % 5 - 2
                val j = c / 5 - 2
                if (i * i + j * j <= 5 && (i + 1) * (i + 1) + (j + 1) * (j + 1) > 4) {
                    rect(w - 8 * p + i * p, 3 * p + j * p, step, step, yellowC)
                }
            }
            for (k in 0 until 5) {
                val sx = floor(w * (0.22f + 0.15f * k) / p) * p
                val sy = (2 + (k * 7) % 6) * p
                rect(sx, sy, p, p, alpha(foreground, 0.3f + 0.5f * abs(sin(nowSec * 0.8 + k * 1.9))))
            }
        }

        // Pond.
        rect(0f, waterY, w, h - TEXT_H - waterY, water)
        rect(0f, waterY + 7 * p, w, max(h - TEXT_H - waterY - 7 * p, 0f), alpha(waterDark, 0.4f))
        rect(0f, waterY, w, p, waterLight)
        for (k in 0 until 5) {
            val wy = waterY + (2 + k * 3) * p
            val off = round(sin(nowSec * 0.7 + k * 0.9) * 2) * p
            for (j in 0 until 3) {
                val wx = floor(w * (((j * 37 + k * 11) % 17).toFloat() / 17f) / p) * p + off
                rect(wx, wy, (2 + (k + j) % 2) * p, p, alpha(waterLight, 0.22f))
            }
        }

        // Reeds.
        for (k in 0 until 3) {
            val rx = (1 + k * 2) * p
            val sway = round(sin(nowSec * 0.6 + k * 1.3) * 1.5) * p
            val top = waterY - (11 + k * 2) * p
            rect(rx, top, p, waterY - top + 2 * p, leafDark)
            rect(rx + sway, top + 2 * p, 2 * p, p, leaf, p)
            rect(rx - p + sway, top + 4 * p, 2 * p, p, leafLight, p)
            rect(rx + sway, top - 2 * p, 2 * p, 3 * p, mix(orange, background, 0.35f), p)
            rect(rx + sway, top - 3 * p, p, p, leafDark)
        }

        // Ripples.
        for (k in 0 until 3) {
            val t = (nowSec.toFloat() * 0.35f + k / 3f) % 1f
            val a = 0.35f * (1 - t)
            val rw = (16 + t * 10) * p
            val cx = bodyX + 15 * p
            rect(cx - rw, waterY + p, 2 * p, step, alpha(waterLight, a))
            rect(cx + rw, waterY + p, 2 * p, step, alpha(waterLight, a))
            rect(cx - rw * 0.8f, waterY + 3 * p, 3 * p, step, alpha(waterLight, a * 0.7f))
            rect(cx + rw * 0.8f, waterY + 3 * p, 3 * p, step, alpha(waterLight, a * 0.7f))
        }

        val since = if (nowSec - s.tapNow < 6 && frameSec >= s.tapAt) frameSec - s.tapAt else 1000f
        val scritch = if (!asleep && nowSec - s.dragNow < 3 && frameSec >= s.dragAt && frameSec - s.dragAt < 0.7f)
            1f - max(frameSec - s.dragAt - 0.3f, 0f) / 0.4f else 0f

        if (asleep) {
            val breath = (floor(nowSec / 2f) % 2).toInt() * p
            val swing = (floor(nowSec / 3f) % 2).toInt() * p
            val bx = bodyX
            val by = bodyY + breath
            val peek = s.tapKind == "peek" && since < 2.5f
            sprite(TAIL, bx + swing, by + 6 * p, p, pal)
            sprite(OTTER, bx, by, p, bodyPal)
            if (peek) {
                val open = if (since < 1.8f) 2 else 1
                rect(bx + 19 * p, by + 6 * p, 2 * p, open * p, INK)
                rect(bx + 23 * p, by + 6 * p, 2 * p, open * p, INK)
            } else {
                rect(bx + 19 * p, by + 7 * p, 2 * p, step, INK)
                rect(bx + 23 * p, by + 7 * p, 2 * p, step, INK)
                for (k in 0 until 3) {
                    val t = ((nowSec + k * 2) % 6).toFloat() / 6f
                    text("z", bx + 24 * p + t * 3 * p, by - p - t * 8 * p, (2 + t * 2) * p, alpha(foreground, 1 - t), bold = true)
                }
            }
        } else {
            val petting = since < 2.5f && s.tapKind == "pet"
            val tickling = since < 2.2f && s.tapKind == "tickle"
            val eating = since < 2.6f && s.tapKind == "feed"
            val splashed = since < 1.6f && s.tapKind == "splash"
            val looking = since < 2.5f && s.tapKind == "look"
            val waking = since < 2.2f && s.tapKind == "wake"
            val chomping = eating && since > 0.7f
            val happy = petting || scritch > 0 || chomping
            val bob = round(sin(nowSec * 0.9)) * p
            val rock = if (petting) round(abs(sin(since * 7)) * 2 * max(1.4f - since, 0f)) * p else 0f
            val shimmy = if (tickling) intArrayOf(0, 1, 0, -1)[floor(since * 12).toInt() % 4] * p
                else if (scritch > 0) sign(s.dragX) * p else 0f
            val bx = bodyX + shimmy
            val by = bodyY + bob - rock

            val flickSeq = intArrayOf(0, 1, 1, 0, -1, -1)
            val flick = (if (petting || scritch > 0) flickSeq[floor(since * 10).toInt() % 6]
                else flickSeq[(nowSec % 6).toInt()]) * p
            sprite(TAIL, bx + flick, by + 6 * p, p, pal)
            sprite(OTTER, bx, by, p, bodyPal)

            rect(bx + 11 * p, by + 5 * p, 2 * p, p, mix(STONE, WHISKER, 0.5f))
            rect(bx + 10 * p, by + 8 * p, 4 * p, p, mix(STONE, background, 0.35f))

            rect(bx + 8 * p, by + 4 * p, 2 * p, 3 * p, FUR, p)
            rect(bx + 14 * p, by + 4 * p, 2 * p, 3 * p, FUR, p)
            rect(bx + 8 * p, by + 4 * p, 2 * p, p, mix(FUR, CREAM, 0.5f))
            rect(bx + 14 * p, by + 4 * p, 2 * p, p, mix(FUR, CREAM, 0.5f))
            rect(bx + p, by + 4 * p, 3 * p, 2 * p, FUR_DARK, p)
            rect(bx + 4 * p, by + 4 * p, 3 * p, 2 * p, FUR_DARK, p)

            val ey = by + 6 * p
            val blink = nowSec % 7 == 3L
            if (waking) {
                for (e in intArrayOf(19, 23)) rect(bx + e * p, ey + p, 2 * p, step, INK)
                rect(bx + 21 * p, ey + 3 * p, 2 * p, 2 * p, INK, p)
            } else if (tickling) {
                for (e in intArrayOf(19, 23)) {
                    rect(bx + e * p, ey, step, step, INK)
                    rect(bx + (e + 1) * p, ey + p, step, step, INK)
                    rect(bx + e * p, ey + 2 * p, step, step, INK)
                    rect(bx + (e + 1) * p, ey - p, step, step, INK)
                }
                if (floor(since * 8).toInt() % 2 == 0) rect(bx + 21 * p, ey + 3 * p, 2 * p, step, INK)
            } else if (happy) {
                for (e in intArrayOf(19, 23)) {
                    rect(bx + e * p, ey + p, step, step, INK)
                    rect(bx + (e + 1) * p, ey, step, step, INK)
                    rect(bx + (e + 2) * p, ey + p, step, step, INK)
                }
                rect(bx + 17 * p, ey + 2 * p, 2 * p, p, alpha(BLUSH, 0.5f))
                rect(bx + 24 * p, ey + 2 * p, 2 * p, p, alpha(BLUSH, 0.5f))
            } else if (splashed) {
                for (e in intArrayOf(19, 23)) {
                    rect(bx + e * p, ey - p, 2 * p, 3 * p, INK)
                    rect(bx + e * p, ey, step, step, CREAM)
                }
                text("!", bx + 23 * p, by - 3 * p, 4 * p, YELLOW, Paint.Align.CENTER, true)
            } else if (blink) {
                for (e in intArrayOf(19, 23)) rect(bx + e * p, ey + p, 2 * p, step, INK)
            } else {
                val lx = if (looking) sign(s.tapX - (bx + 21 * p)) else if (hungry) 1 else intArrayOf(0, 1, 0, -1)[floor(nowSec / 3f).toInt() % 4]
                val ly = if (looking) (if (s.tapY < ey) -1 else if (s.tapY > ey + 4 * p) 1 else 0) else if (hungry) -1 else 0
                for (e in intArrayOf(19, 23)) {
                    val ex = bx + (e + (lx + 1) / 2) * p
                    val yy = ey + (1 + (ly + 1) / 2) * p
                    rect(ex, yy, 2 * p, 2 * p, INK)
                    rect(ex + p, yy, step, step, alpha(CREAM, 0.7f))
                }
            }
            if (chomping) {
                if (floor(since * 6).toInt() % 2 == 0) rect(bx + 21 * p, ey + 3 * p, 2 * p, step, INK)
                for (k in 0 until 3) {
                    val f = since - 0.7f
                    rect(bx + (20 + k * 2) * p + (k - 1) * f * 5 * p, ey + 4 * p + f * f * 16 * p, p, p, mix(orange, background, 0.3f))
                }
            }
            if (eating && since <= 0.7f) {
                val t = since / 0.7f
                val fx = lerp(padX - 5 * p, bx + 19 * p, t)
                val fy = lerp(padY - 2 * p, by + 9 * p, t) - sin(Math.toRadians(t * 180.0)).toFloat() * 6 * p
                sprite(FISH, floor(fx / p) * p, floor(fy / p) * p, p, fishPal)
            }
            if (petting) {
                for (k in 0 until 3) {
                    val t = since - k * 0.35f
                    if (t > 0 && t < 1.8f) {
                        sprite(HEART_ART, floor((bx + intArrayOf(8, 14, 20)[k] * p + sin(t * 5 + k) * p) / p) * p, floor((by - t * 6 * p) / p) * p, p, pal, 1 - t / 1.8f)
                    }
                }
            }
            if (tickling) {
                for (k in 0 until 2) {
                    val t = (since * 0.7f + k / 2f) % 1f
                    text("hihi", bx + (if (k == 0) 14 else 23) * p, by + 2 * p - t * 6 * p, 2 * p, alpha(foreground, 1 - t), bold = true)
                }
            }
            if (scritch > 0) {
                for (k in 0 until 4) {
                    val t = (frameSec * 1.5f + k / 4f) % 1f
                    val ang = k * 90 + frameSec * 60
                    rect(floor((bx + 21 * p + cos(Math.toRadians(ang.toDouble())).toFloat() * 9 * p) / p) * p,
                        floor((by + 4 * p + sin(Math.toRadians(ang.toDouble())).toFloat() * 7 * p) / p) * p,
                        p, p, alpha(YELLOW, (1 - t) * scritch))
                }
            }
            if (looking) text("?", bx + 21 * p, by - 3 * p, 3 * p, alpha(foreground, 1 - since / 2.5f), Paint.Align.CENTER, true)
            if (hungry && !eating) {
                val cloud = mix(background, foreground, 0.22f)
                val tx = bx + 20 * p
                val ty = max(by - 8 * p, p)
                rect(tx - p, ty + 6 * p, p, p, cloud)
                rect(tx, ty + 5 * p, p, p, cloud)
                rect(tx + p, ty - p, 6 * p, 8 * p, cloud, p)
                rect(tx + 2 * p, ty + 2 * p, 3 * p, 2 * p, orange, p)
                rect(tx + 5 * p, ty + p, p, p, orange)
                rect(tx + 5 * p, ty + 4 * p, p, p, orange)
                rect(tx + 2 * p, ty + 2 * p, p, p, INK)
            }
        }

        // Splash.
        if (s.tapKind == "splash" && since < 2.5f) {
            for (k in 0 until 2) {
                val t = since - k * 0.25f
                if (t > 0 && t < 2) circle(s.tapX, s.tapY, 2 * p + t * 8 * p, stroke = alpha(waterLight, 0.6f * (1 - t / 2)), width = step)
            }
            for (k in 0 until 4) {
                val f = since
                if (f < 0.6f) rect(s.tapX + (k - 1.5f) * p, s.tapY - (1 + f * 6) * p, p, p, alpha(waterLight, 1 - f / 0.6f))
            }
        }

        // Rain.
        if (raining) {
            val wet = alpha(mix(blue, foreground, 0.3f), 0.55f)
            for (k in 0 until 22) {
                val t = (frameSec * (1.1f + (k % 3) * 0.25f) + k * 0.37f) % 1f
                val rx = floor(w * (((k * 53) % 29).toFloat() / 29f) / p) * p
                rect(rx, floor(t * waterY / p) * p, step, 3 * p, wet)
            }
            for (k in 0 until 8) {
                val rx = floor(w * (((k * 31) % 17).toFloat() / 17f) / p) * p
                val ry = waterY + (2 + (k * 5) % 10) * p
                val ph = (frameSec * 2 + k * 0.6f) % 1f
                if (ph < 0.5f) circle(rx, ry, (1 + ph * 4) * p, stroke = alpha(waterLight, 0.45f * (1 - ph / 0.5f)), width = step)
            }
        }

        // Lily pad and fish.
        arc(padX, padY, 5 * p, 30f, 300f, leafDark)
        arc(padX, padY, 4 * p, 30f, 300f, leaf)
        rect(padX - 2 * p, padY - 2 * p, 2 * p, p, leafLight)
        if (!(since < 2.6f && s.tapKind == "feed")) {
            sprite(FISH, padX - 5 * p, padY - 2 * p + (nowSec % 2).toFloat() * p, p, fishPal)
        }

        rect(0f, waterY + p, w, step, alpha(waterLight, 0.45f))
        rect(0f, waterY + 3 * p, w, step, alpha(waterLight, 0.25f))

        rect(0f, h - TEXT_H, w, TEXT_H, alpha(background, 0.5f))
        val status = when {
            since < 2.5f && s.tapKind == "rain" -> "rain ${if (s.rainMode == "auto") "with the weather" else s.rainMode}"
            asleep -> if (night) "zzz · asleep in the pond" else "napping · tap twice to wake"
            since < 2.5f && s.tapKind == "pet" -> "happy · ♥${s.pets}"
            since < 2.5f && s.tapKind == "tickle" -> "hihihi"
            since < 2.5f && s.tapKind == "feed" -> "nom nom fish"
            since < 2.5f && s.tapKind == "splash" -> "splash!"
            since < 2.5f && s.tapKind == "wake" -> "yawn… good morning"
            scritch > 0 -> "scritches · bliss"
            hungry -> "hungry · tap the fish"
            raining -> "day $day · ♥${s.pets} · rain"
            else -> "day $day · ♥${s.pets}"
        }
        text(status, w / 2f, h - TEXT_H / 2f + 4f, 11f, muted, Paint.Align.CENTER)
    }
}
