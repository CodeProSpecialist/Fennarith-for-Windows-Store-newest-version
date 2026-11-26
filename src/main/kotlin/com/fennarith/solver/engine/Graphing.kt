package com.fennarith.solver.engine

import kotlin.math.abs

data class Window(val xMin: Double, val xMax: Double, val yMin: Double, val yMax: Double) {
    val width get() = xMax - xMin
    val height get() = yMax - yMin

    fun zoom(factor: Double, cx: Double = (xMin + xMax) / 2, cy: Double = (yMin + yMax) / 2): Window {
        val w = width * factor / 2
        val h = height * factor / 2
        return Window(cx - w, cx + w, cy - h, cy + h)
    }

    fun pan(dx: Double, dy: Double) = Window(xMin + dx, xMax + dx, yMin + dy, yMax + dy)

    companion object {
        val STANDARD = Window(-10.0, 10.0, -10.0, 10.0)
        val TRIG = Window(-2 * Math.PI, 2 * Math.PI, -2.0, 2.0)
    }
}

/** One continuous stretch of a curve; a break starts a new run. */
data class Run(val points: List<Pair<Double, Double>>)

data class Curve(
    val expr: String,
    val runs: List<Run>,
    val error: String? = null,
)

data class Feature(val kind: Kind, val x: Double, val y: Double) {
    enum class Kind { ROOT, MIN, MAX, Y_INTERCEPT, HOLE }
}

/**
 * Samples [expr] across the window, splitting the curve wherever it leaves
 * the view or stops being defined, so a vertical asymptote is not drawn as
 * a near-vertical line joining +∞ to −∞.
 */
fun sampleCurve(
    expr: String,
    window: Window,
    angle: Angle = Angle.RAD,
    variable: String = "x",
    samples: Int = 900,
): Curve {
    val f = try {
        compileFn(expr, angle, variable)
    } catch (e: MathError) {
        return Curve(expr, emptyList(), e.message)
    }

    val runs = mutableListOf<Run>()
    var current = mutableListOf<Pair<Double, Double>>()
    // Allow the curve a little way past the top and bottom so the clipped
    // segment still enters the view at the right angle.
    val slack = window.height * 4
    val lo = window.yMin - slack
    val hi = window.yMax + slack
    var prevY: Double? = null

    fun flush() {
        if (current.size > 1) runs += Run(current)
        current = mutableListOf()
    }

    for (i in 0..samples) {
        val x = window.xMin + window.width * i / samples
        val y = try { f(x) } catch (e: MathError) { Double.NaN }
        if (!y.isFinite() || y < lo || y > hi) {
            flush()
            prevY = null
            continue
        }
        // A jump far larger than the window, with a sign flip, is an asymptote.
        val last = prevY
        if (last != null && abs(y - last) > window.height * 2 && (y > 0) != (last > 0)) flush()
        current += x to y
        prevY = y
    }
    flush()
    return Curve(expr, runs)
}

/** Roots, turning points and the y-intercept, for annotating a graph. */
fun featuresOf(
    expr: String,
    window: Window,
    angle: Angle = Angle.RAD,
    variable: String = "x",
    limit: Int = 12,
): List<Feature> {
    val f = try { compileFn(expr, angle, variable) } catch (e: MathError) { return emptyList() }
    fun safe(x: Double): Double = try { f(x) } catch (e: MathError) { Double.NaN }

    val out = mutableListOf<Feature>()

    // Roots, refined properly so a clean zero reads as 2 and not 1.99995.
    for (x in scanRoots(::safe, window.xMin, window.xMax, 1200).take(limit)) {
        val y = safe(x)
        if (y.isFinite() && abs(y) < 1e-6) out += Feature(Feature.Kind.ROOT, x, 0.0)
    }

    // Turning points: a sign change in the numeric slope.
    val steps = 600
    var prevX = window.xMin
    var prevSlope = Double.NaN
    val turns = mutableListOf<Feature>()
    for (i in 1..steps) {
        val x = window.xMin + window.width * i / steps
        val h = window.width / steps / 4
        val slope = (safe(x + h) - safe(x - h)) / (2 * h)
        // `< 0` alone misses a slope that lands exactly on zero, which is
        // precisely what happens at the vertex of x^2 on a symmetric window.
        val crosses = prevSlope.isFinite() && slope.isFinite() &&
            (prevSlope * slope < 0 || (slope == 0.0 && prevSlope != 0.0))
        if (crosses) {
            val xr = refineRoot({ xx ->
                val hh = window.width / steps / 4
                (safe(xx + hh) - safe(xx - hh)) / (2 * hh)
            }, prevX, x)
            val y = safe(xr)
            if (y.isFinite() && y >= window.yMin && y <= window.yMax) {
                turns += Feature(if (prevSlope > 0) Feature.Kind.MAX else Feature.Kind.MIN, xr, y)
            }
        }
        prevX = x
        prevSlope = slope
    }
    out += turns.take(limit)

    if (window.xMin <= 0 && window.xMax >= 0) {
        val y0 = safe(0.0)
        if (y0.isFinite() && y0 >= window.yMin && y0 <= window.yMax) {
            out += Feature(Feature.Kind.Y_INTERCEPT, 0.0, y0)
        }
    }
    return out
}

/** Where two curves meet, inside the window. */
fun intersections(exprA: String, exprB: String, window: Window, angle: Angle = Angle.RAD): List<Pair<Double, Double>> {
    val f = try { compileFn(exprA, angle, "x") } catch (e: MathError) { return emptyList() }
    val g = try { compileFn(exprB, angle, "x") } catch (e: MathError) { return emptyList() }
    fun d(x: Double): Double = try { f(x) - g(x) } catch (e: MathError) { Double.NaN }
    return scanRoots(::d, window.xMin, window.xMax, 1200).mapNotNull { x ->
        val y = try { f(x) } catch (e: MathError) { return@mapNotNull null }
        if (y.isFinite() && y >= window.yMin && y <= window.yMax) x to y else null
    }
}

/** Picks a y-range that frames the interesting part of the curve. */
fun autoWindow(expr: String, xMin: Double = -10.0, xMax: Double = 10.0, angle: Angle = Angle.RAD): Window {
    val f = try { compileFn(expr, angle, "x") } catch (e: MathError) { return Window.STANDARD }
    val ys = mutableListOf<Double>()
    val steps = 500
    for (i in 0..steps) {
        val x = xMin + (xMax - xMin) * i / steps
        val y = try { f(x) } catch (e: MathError) { continue }
        if (y.isFinite()) ys += y
    }
    if (ys.isEmpty()) return Window(xMin, xMax, -10.0, 10.0)
    val sorted = ys.sorted()
    // Trim the extremes so one asymptote does not flatten the whole curve.
    val lo = sorted[(sorted.size * 0.05).toInt().coerceAtMost(sorted.size - 1)]
    val hi = sorted[(sorted.size * 0.95).toInt().coerceAtMost(sorted.size - 1)]
    var yMin = lo
    var yMax = hi
    if (yMax - yMin < 1e-9) { yMin -= 1.0; yMax += 1.0 }
    val pad = (yMax - yMin) * 0.15
    yMin -= pad
    yMax += pad
    if (yMin > 0) yMin = 0.0
    if (yMax < 0) yMax = 0.0
    return Window(xMin, xMax, yMin, yMax)
}

/** A readable grid spacing: 1, 2 or 5 times a power of ten. */
fun niceStep(span: Double, targetLines: Int = 10): Double {
    if (span <= 0 || !span.isFinite()) return 1.0
    val raw = span / targetLines
    val mag = Math.pow(10.0, Math.floor(Math.log10(raw)))
    val norm = raw / mag
    val step = when {
        norm < 1.5 -> 1.0
        norm < 3.0 -> 2.0
        norm < 7.0 -> 5.0
        else -> 10.0
    }
    return step * mag
}
