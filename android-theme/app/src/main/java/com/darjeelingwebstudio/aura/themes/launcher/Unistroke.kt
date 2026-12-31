package com.darjeelingwebstudio.aura.themes.launcher

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class Pt(val x: Float, val y: Float)

enum class StrokeKind { NONE, UP, DOWN, LEFT, RIGHT, SHAPE }

/**
 * Drawn gestures. Straight strokes are swipes; anything else is a shape matched with the
 * "$1 unistroke recognizer" (Wobbrock, Wilson & Li, 2007) against the user's own gestures.
 */
object Unistroke {
    private const val N = 64
    private const val SIZE = 250f
    private val HALF_DIAGONAL = 0.5f * sqrt(2 * SIZE * SIZE)
    private const val PHI = 0.618034f
    private val ANGLE_RANGE = Math.toRadians(45.0).toFloat()
    private val ANGLE_PRECISION = Math.toRadians(2.0).toFloat()

    /** Matches at or above this score open the app. */
    const val MATCH = 0.80f

    fun pathLength(p: List<Pt>): Float = (1 until p.size).sumOf { dist(p[it - 1], p[it]).toDouble() }.toFloat()

    /** [minSwipe] and [minShape] are in the same units as the points (pixels). */
    fun classify(p: List<Pt>, minSwipe: Float, minShape: Float): StrokeKind {
        if (p.size < 2) return StrokeKind.NONE
        val len = pathLength(p)
        val dx = p.last().x - p.first().x
        val dy = p.last().y - p.first().y
        val disp = hypot(dx, dy)
        if (disp >= minSwipe && len / disp < 1.3f) {
            return if (kotlin.math.abs(dx) > kotlin.math.abs(dy)) {
                if (dx < 0) StrokeKind.LEFT else StrokeKind.RIGHT
            } else {
                if (dy < 0) StrokeKind.UP else StrokeKind.DOWN
            }
        }
        return if (len >= minShape) StrokeKind.SHAPE else StrokeKind.NONE
    }

    /** Resampled, rotated, scaled and centred: ready to compare. */
    fun normalize(points: List<Pt>): List<Pt> {
        var p = resample(points, N)
        p = rotateBy(p, -indicativeAngle(p))
        p = scaleToSquare(p)
        return translateToOrigin(p)
    }

    /** Best match among [templates] (already normalized), with its score 0..1. */
    fun <T> recognize(points: List<Pt>, templates: List<Pair<T, List<Pt>>>): Pair<T, Float>? {
        if (points.size < 2 || templates.isEmpty()) return null
        val c = normalize(points)
        var best: T? = null
        var bestD = Float.MAX_VALUE
        for ((id, t) in templates) {
            val d = distanceAtBestAngle(c, t, -ANGLE_RANGE, ANGLE_RANGE, ANGLE_PRECISION)
            if (d < bestD) { bestD = d; best = id }
        }
        return best?.let { it to (1f - bestD / HALF_DIAGONAL) }
    }

    private fun dist(a: Pt, b: Pt) = hypot(b.x - a.x, b.y - a.y)

    fun resample(points: List<Pt>, n: Int): List<Pt> {
        val interval = pathLength(points) / (n - 1)
        if (interval == 0f) return List(n) { points.first() }
        val src = points.toMutableList()
        val out = mutableListOf(src[0])
        var acc = 0f
        var i = 1
        while (i < src.size) {
            val d = dist(src[i - 1], src[i])
            if (acc + d >= interval && d > 0f) {
                val t = (interval - acc) / d
                val q = Pt(src[i - 1].x + t * (src[i].x - src[i - 1].x), src[i - 1].y + t * (src[i].y - src[i - 1].y))
                out.add(q)
                src.add(i, q)
                acc = 0f
            } else {
                acc += d
            }
            i++
        }
        while (out.size < n) out.add(src.last())
        return out.take(n)
    }

    private fun centroid(p: List<Pt>) = Pt(p.map { it.x }.average().toFloat(), p.map { it.y }.average().toFloat())

    private fun indicativeAngle(p: List<Pt>): Float {
        val c = centroid(p)
        return atan2(c.y - p[0].y, c.x - p[0].x)
    }

    private fun rotateBy(p: List<Pt>, angle: Float): List<Pt> {
        val c = centroid(p)
        val cos = cos(angle)
        val sin = sin(angle)
        return p.map { Pt((it.x - c.x) * cos - (it.y - c.y) * sin + c.x, (it.x - c.x) * sin + (it.y - c.y) * cos + c.y) }
    }

    private fun scaleToSquare(p: List<Pt>): List<Pt> {
        val minX = p.minOf { it.x }; val maxX = p.maxOf { it.x }
        val minY = p.minOf { it.y }; val maxY = p.maxOf { it.y }
        // Keep thin shapes (like "1" or "-") from being stretched into noise.
        val w = max(maxX - minX, 1e-3f)
        val h = max(maxY - minY, 1e-3f)
        val uniform = min(w, h) / max(w, h) < 0.3f
        val sx = if (uniform) SIZE / max(w, h) else SIZE / w
        val sy = if (uniform) SIZE / max(w, h) else SIZE / h
        return p.map { Pt(it.x * sx, it.y * sy) }
    }

    private fun translateToOrigin(p: List<Pt>): List<Pt> {
        val c = centroid(p)
        return p.map { Pt(it.x - c.x, it.y - c.y) }
    }

    private fun pathDistance(a: List<Pt>, b: List<Pt>): Float =
        (a.indices).sumOf { dist(a[it], b[it]).toDouble() }.toFloat() / a.size

    private fun distanceAtAngle(p: List<Pt>, t: List<Pt>, angle: Float) = pathDistance(rotateBy(p, angle), t)

    private fun distanceAtBestAngle(p: List<Pt>, t: List<Pt>, from: Float, to: Float, precision: Float): Float {
        var a = from; var b = to
        var x1 = PHI * a + (1 - PHI) * b
        var f1 = distanceAtAngle(p, t, x1)
        var x2 = (1 - PHI) * a + PHI * b
        var f2 = distanceAtAngle(p, t, x2)
        while (kotlin.math.abs(b - a) > precision) {
            if (f1 < f2) {
                b = x2; x2 = x1; f2 = f1
                x1 = PHI * a + (1 - PHI) * b
                f1 = distanceAtAngle(p, t, x1)
            } else {
                a = x1; x1 = x2; f1 = f2
                x2 = (1 - PHI) * a + PHI * b
                f2 = distanceAtAngle(p, t, x2)
            }
        }
        return min(f1, f2)
    }
}

/** A drawn gesture that opens an app. Points are stored resampled (64), in drawing pixels. */
data class SavedGesture(val appKey: String, val points: List<Pt>)

object GestureCodec {
    fun encode(list: List<SavedGesture>): String = list.joinToString("\n") { g ->
        g.appKey + "\t" + g.points.joinToString(" ") { "%.1f,%.1f".format(java.util.Locale.US, it.x, it.y) }
    }

    fun decode(raw: String?): List<SavedGesture> = raw.orEmpty().lines().mapNotNull { line ->
        val tab = line.indexOf('\t')
        if (tab <= 0) return@mapNotNull null
        val pts = line.substring(tab + 1).split(' ').mapNotNull { pair ->
            val xy = pair.split(',')
            if (xy.size != 2) null else {
                val x = xy[0].toFloatOrNull(); val y = xy[1].toFloatOrNull()
                if (x == null || y == null) null else Pt(x, y)
            }
        }
        if (pts.size < 2) null else SavedGesture(line.substring(0, tab), pts)
    }
}
