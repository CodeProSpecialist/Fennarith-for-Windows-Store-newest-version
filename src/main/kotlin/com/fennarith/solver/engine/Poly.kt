package com.fennarith.solver.engine

import kotlin.math.abs

/** Dense polynomial coefficients, lowest power first. */
typealias Poly = List<Double>

fun Poly.trimmed(): Poly {
    var end = size
    while (end > 1 && this[end - 1] == 0.0) end--
    return if (end == 0) listOf(0.0) else subList(0, end)
}

fun polyAdd(a: Poly, b: Poly): Poly =
    List(maxOf(a.size, b.size)) { (a.getOrElse(it) { 0.0 }) + (b.getOrElse(it) { 0.0 }) }.trimmed()

fun polyMul(a: Poly, b: Poly): Poly {
    val out = DoubleArray(a.size + b.size - 1)
    for (i in a.indices) for (j in b.indices) out[i + j] += a[i] * b[j]
    return out.toList().trimmed()
}

fun polyPow(a: Poly, e: Int): Poly {
    var o: Poly = listOf(1.0)
    repeat(e) { o = polyMul(o, a) }
    return o
}

/** Horner evaluation. */
fun polyEval(p: Poly, x: Double): Double {
    var y = 0.0
    for (i in p.indices.reversed()) y = y * x + p[i]
    return y
}

fun polyDeriv(p: Poly): Poly =
    if (p.size <= 1) listOf(0.0) else List(p.size - 1) { p[it + 1] * (it + 1) }

/** Converts a tree to coefficients in [v], or null when it isn't polynomial. */
fun toPoly(n: Node, v: String = "x"): Poly? {
    val s = simplify(n)
    return when (s) {
        is Node.Num -> listOf(s.v).trimmed()
        is Node.Var -> when {
            s.n == v -> listOf(0.0, 1.0)
            CONSTANTS.containsKey(s.n) -> listOf(CONSTANTS.getValue(s.n))
            else -> null
        }
        is Node.Neg -> toPoly(s.a, v)?.map { -it }?.trimmed()
        is Node.Call -> null
        is Node.Bin -> {
            val l = toPoly(s.l, v)
            val r = toPoly(s.r, v)
            if (l == null || r == null) null
            else when (s.op) {
                BinOp.ADD -> polyAdd(l, r)
                BinOp.SUB -> polyAdd(l, r.map { -it })
                BinOp.MUL -> polyMul(l, r)
                BinOp.DIV -> if (r.size != 1 || r[0] == 0.0) null else l.map { it / r[0] }.trimmed()
                BinOp.POW -> {
                    if (r.size != 1) null
                    else {
                        val e = r[0]
                        if (e != Math.rint(e) || e < 0 || e > 12) null else polyPow(l, Math.round(e).toInt())
                    }
                }
            }
        }
    }
}

/** Synthetic division by (x − r). */
fun synthetic(p: Poly, r: Double): Poly {
    val a = p.reversed()
    val b = DoubleArray(a.size)
    b[0] = a[0]
    for (i in 1 until a.size) b[i] = a[i] + r * b[i - 1]
    return b.dropLast(1).reversed().trimmed()
}

private fun divisors(n: Long): List<Long> {
    val out = mutableListOf<Long>()
    var i = 1L
    while (i * i <= n) {
        if (n % i == 0L) { out += i; if (i != n / i) out += n / i }
        i++
    }
    return out.sorted()
}

/** Rational-root candidates p/q, by the rational root theorem. */
fun rationalCandidates(p: Poly): List<Double> {
    if (p.any { !nearInt(it) }) return emptyList()
    val c0 = Math.round(p[0])
    val cn = Math.round(p[p.size - 1])
    if (c0 == 0L || cn == 0L) return emptyList()
    if (abs(c0) > 100_000 || abs(cn) > 100_000) return emptyList()
    val out = mutableListOf<Double>()
    for (f in divisors(abs(c0))) for (g in divisors(abs(cn))) {
        out += f.toDouble() / g.toDouble()
        out += -f.toDouble() / g.toDouble()
    }
    return uniq(out)
}

/** Sorted, de-duplicated within [tol]. */
fun uniq(xs: List<Double>, tol: Double = 1e-7): List<Double> {
    val out = mutableListOf<Double>()
    for (x in xs.sorted()) if (out.none { abs(it - x) <= tol * maxOf(1.0, abs(x)) }) out += x
    return out
}

/**
 * Refines a bracketed root to full double precision.
 * Bisection to bracket, then Newton polish — this is what keeps a clean
 * root printing as 2 rather than 1.99995.
 */
fun refineRoot(f: (Double) -> Double, a: Double, b: Double): Double {
    var lo = a
    var hi = b
    var flo = f(lo)
    var fhi = f(hi)
    if (!flo.isFinite() || !fhi.isFinite()) return (lo + hi) / 2
    repeat(200) {
        val m = (lo + hi) / 2
        val fm = f(m)
        if (!fm.isFinite()) return m
        if (fm == 0.0 || (hi - lo) <= 1e-16 * maxOf(1.0, abs(m))) return m
        if (flo * fm <= 0) { hi = m; fhi = fm } else { lo = m; flo = fm }
    }
    var x = (lo + hi) / 2
    // A couple of secant steps clean up the last digits.
    repeat(8) {
        val h = 1e-7 * maxOf(1.0, abs(x))
        val d = (f(x + h) - f(x - h)) / (2 * h)
        if (!d.isFinite() || abs(d) < 1e-14) return@repeat
        val next = x - f(x) / d
        if (!next.isFinite() || next < lo - 1e-9 || next > hi + 1e-9) return@repeat
        x = next
    }
    // Snap a root that is a whole number or a tidy fraction to the exact value.
    val r = Math.rint(x)
    if (abs(x - r) < 1e-9 && abs(f(r)) <= abs(f(x)) + 1e-12) return r
    val q = asRational(x, 64L, 1e-9)
    if (q != null) {
        val exact = q.first.toDouble() / q.second.toDouble()
        if (abs(f(exact)) <= abs(f(x)) + 1e-12) return exact
    }
    return x
}

/** Samples [f] across a window and refines every sign change. */
fun scanRoots(f: (Double) -> Double, x0: Double = -40.0, x1: Double = 40.0, steps: Int = 2000): List<Double> {
    val found = mutableListOf<Double>()
    fun safe(x: Double): Double = try { f(x) } catch (e: MathError) { Double.NaN }
    var prevX = x0
    var prevY = safe(prevX)
    if (prevY.isFinite() && abs(prevY) < 1e-12) found += prevX
    for (i in 1..steps) {
        val x = x0 + (x1 - x0) * i / steps
        val y = safe(x)
        if (y.isFinite() && abs(y) < 1e-12) found += x
        else if (prevY.isFinite() && y.isFinite() && prevY * y < 0) found += refineRoot(::safe, prevX, x)
        prevX = x
        prevY = y
    }
    return uniq(found.filter { val y = safe(it); y.isFinite() && abs(y) < 1e-6 })
}

/** A wider hunt for a root, used when the near window finds nothing. */
fun scanWide(f: (Double) -> Double): List<Double> {
    val near = scanRoots(f, -40.0, 40.0, 2000)
    if (near.isNotEmpty()) return near
    val found = mutableListOf<Double>()
    found += scanRoots(f, 40.0, 5000.0, 2000)
    found += scanRoots(f, -5000.0, -40.0, 2000)
    fun safe(x: Double): Double = try { f(x) } catch (e: MathError) { Double.NaN }
    // Decades, to catch roots far out or very close to zero.
    var prevX = 1e-6
    var prevY = safe(prevX)
    var t = -6.0
    while (t <= 9.0) {
        val x = Math.pow(10.0, t)
        val y = safe(x)
        if (y.isFinite() && abs(y) < 1e-12) found += x
        else if (prevY.isFinite() && y.isFinite() && prevY * y < 0) found += refineRoot(::safe, prevX, x)
        prevX = x; prevY = y
        t += 0.05
    }
    return uniq(found.filter { val y = safe(it); y.isFinite() && abs(y) < 1e-6 })
}

/** Every real root of [p], via rational roots, deflation and numeric search. */
fun polyRoots(p0: Poly): List<Double> {
    var p = p0.trimmed()
    val roots = mutableListOf<Double>()
    // Factor out x as many times as it divides.
    while (p.size > 1 && abs(p[0]) < 1e-12) {
        roots += 0.0
        p = p.drop(1).trimmed()
    }
    var guard = 0
    while (p.size > 3 && guard++ < 24) {
        val hit = rationalCandidates(p).firstOrNull { abs(polyEval(p, it)) < 1e-9 } ?: break
        roots += hit
        p = synthetic(p, hit)
    }
    when (p.size) {
        2 -> roots += -p[0] / p[1]
        3 -> {
            val (c, b, a) = Triple(p[0], p[1], p[2])
            val d = b * b - 4 * a * c
            if (d >= -1e-12) {
                val s = Math.sqrt(maxOf(0.0, d))
                roots += (-b + s) / (2 * a)
                roots += (-b - s) / (2 * a)
            }
        }
        else -> if (p.size > 3) roots += scanRoots({ polyEval(p, it) })
    }
    return uniq(roots.filter { abs(polyEval(p0, it)) < 1e-6 * maxOf(1.0, abs(it)) })
}
