package com.fennarith.solver.engine

import kotlin.math.abs
import kotlin.math.roundToLong

private const val INT_EPS = 1e-9
private const val MAX_DEN = 1000L

/** Greatest common divisor of two non-negative longs. */
fun gcd(a: Long, b: Long): Long {
    var x = abs(a)
    var y = abs(b)
    while (y != 0L) {
        val t = x % y
        x = y
        y = t
    }
    return if (x == 0L) 1L else x
}

/** True when [n] sits within [INT_EPS] of a whole number. */
fun nearInt(n: Double): Boolean =
    n.isFinite() && abs(n - Math.round(n).toDouble()) < INT_EPS * maxOf(1.0, abs(n))

/**
 * Best rational approximation of [v] with denominator at most [maxDen],
 * found by continued fractions. Returns null when none is close enough.
 */
fun asRational(v: Double, maxDen: Long = MAX_DEN, eps: Double = 1e-10): Pair<Long, Long>? {
    if (!v.isFinite()) return null
    if (abs(v) > 1e12) return null
    val sign = if (v < 0) -1L else 1L
    var x = abs(v)
    var p0 = 0L; var q0 = 1L
    var p1 = 1L; var q1 = 0L
    repeat(40) {
        val a = Math.floor(x).toLong()
        val p2 = a * p1 + p0
        val q2 = a * q1 + q0
        if (q2 > maxDen) return@repeat
        p0 = p1; q0 = q1; p1 = p2; q1 = q2
        val approx = p1.toDouble() / q1.toDouble()
        if (abs(approx - abs(v)) <= eps * abs(v)) {
            val g = gcd(p1, q1)
            return Pair(sign * p1 / g, q1 / g)
        }
        val frac = x - a
        if (frac < 1e-12) return@repeat
        x = 1.0 / frac
    }
    if (q1 in 1..maxDen) {
        val approx = p1.toDouble() / q1.toDouble()
        if (abs(approx - abs(v)) <= eps * abs(v)) {
            val g = gcd(p1, q1)
            return Pair(sign * p1 / g, q1 / g)
        }
    }
    return null
}

/**
 * Human-readable number. Whole numbers print bare, tidy rationals print as
 * fractions, everything else prints as a trimmed decimal or exponential.
 */
fun prettyNum(value: Double, snapTiny: Boolean = true): String {
    if (value.isNaN()) return "undefined"
    if (value.isInfinite()) return if (value > 0) "∞" else "−∞"
    var n = value
    // Clear the floating-point fuzz that accumulates through a long evaluation.
    if (abs(n) >= 1e-6 && abs(n) < 1e12) {
        val snapped = snapPrecision(n, 12)
        if (snapped.isFinite()) n = snapped
    }
    // Arithmetic noise such as 0.1 + 0.2 - 0.3 should read as 0. Pass
    // snapTiny = false when a genuinely tiny value matters, as in exp(-50).
    if (n == 0.0 || (snapTiny && abs(n) < 1e-12)) return "0"
    val rounded = Math.round(n)
    // Guard against rounding a tiny non-zero value down to the integer 0.
    val roundsToZero = rounded == 0L && n != 0.0
    if (!roundsToZero && abs(n) < 1e15 && abs(n - rounded.toDouble()) <= 4 * Math.ulp(n)) {
        return rounded.toString()
    }
    val abs = abs(n)
    val decimal = if (abs >= 1e10 || abs < 1e-5) trimExp(n) else trimDec(n)
    // A long decimal that is really a simple fraction reads better as one.
    if (decimal.length > 8) {
        val r = asRational(n, 64L, 1e-10)
        if (r != null && r.second != 1L) return "${r.first}/${r.second}"
    }
    return decimal
}

private fun snapPrecision(n: Double, digits: Int): Double =
    java.math.BigDecimal(n).round(java.math.MathContext(digits)).toDouble()

private fun trimDec(n: Double): String {
    var s = java.math.BigDecimal(n)
        .round(java.math.MathContext(12))
        .stripTrailingZeros()
        .toPlainString()
    if (s.contains('.')) s = s.trimEnd('0').trimEnd('.')
    return s
}

private fun trimExp(n: Double): String {
    val s = String.format(java.util.Locale.ROOT, "%.11e", n)
    val (mantissa, exp) = s.split("e", "E").let { it[0] to it[1] }
    val m = mantissa.trimEnd('0').trimEnd('.')
    val e = exp.toInt()
    return "${m}e$e"
}

/** Like [prettyNum] but prefers an exact fraction for any clean rational. */
fun exactFraction(n: Double): String {
    if (!n.isFinite()) return prettyNum(n)
    val whole = prettyNum(n, snapTiny = false)
    if (!whole.contains('.') && !whole.contains('e')) return whole
    val r = asRational(n, MAX_DEN, 1e-10) ?: return whole
    return if (r.second == 1L) r.first.toString() else "${r.first}/${r.second}"
}

/** Renders a canonicalised tree as infix text. */
fun fmt(n: Node): String = fmtAt(canonical(simplify(n)), 0.0)

private fun fmtAt(n: Node, parent: Double): String = when (n) {
    is Node.Num -> {
        val s = prettyNum(n.v, snapTiny = false)
        if (n.v < 0 && parent > 0) "($s)" else s
    }

    is Node.Var -> when (n.n) {
        "pi" -> "π"
        "theta" -> "θ"
        else -> n.n
    }

    is Node.Neg -> {
        val s = "-" + fmtAt(n.a, 2.5)
        if (parent > 2) "($s)" else s
    }

    is Node.Call -> "${n.n}(${n.args.joinToString(", ") { fmtAt(it, 0.0) }})"

    is Node.Bin -> fmtBin(n, parent)
}

private fun fmtBin(n: Node.Bin, parent: Double): String {
    val p = n.op.precedence.toDouble()
    // Right operand of a non-associative op needs a tighter bound so that
    // a - (b - c) and a / (b / c) keep their parentheses.
    val rightPrec = when (n.op) {
        BinOp.POW -> p - 0.1
        BinOp.SUB, BinOp.DIV -> p + 0.1
        else -> p
    }
    val left = fmtAt(n.l, p)
    val right = fmtAt(n.r, rightPrec)

    if (n.op == BinOp.MUL) {
        val numberFirst = n.r is Node.Num && n.l !is Node.Num
        val coef = if (numberFirst) n.r else n.l
        val rest = if (numberFirst) n.l else n.r
        if (coef is Node.Num) {
            val body = fmtAt(rest, 2.0)
            val tight = body.isNotEmpty() && (body[0].isLetter() || body[0] == '(' || body[0] == 'π')
            val shown = prettyNum(abs(coef.v))
            val joined = if (tight) "$shown$body" else "$shown·$body"
            val signed = if (coef.v < 0) "-$joined" else joined
            return if (p < parent) "($signed)" else signed
        }
    }
    val sym = if (n.op == BinOp.MUL) "·" else n.op.symbol
    val s = when (n.op) {
        BinOp.POW, BinOp.DIV -> "$left${n.op.symbol}$right"
        else -> "$left $sym $right"
    }
    return if (p < parent) "($s)" else s
}

/** Renders a dense coefficient list, lowest power first, as a polynomial. */
fun fmtPoly(p: List<Double>, v: String = "x"): String {
    val sb = StringBuilder()
    var first = true
    for (i in p.indices.reversed()) {
        val c = p.getOrElse(i) { 0.0 }
        if (!c.isFinite() || c == 0.0) continue
        val mag = abs(c)
        val magText = if (mag == 1.0 && i > 0) "" else prettyNum(mag, snapTiny = false)
        val shown = if (magText.contains('/')) "($magText)" else magText
        val body = when (i) {
            0 -> magText
            1 -> "$shown$v"
            else -> "$shown$v^$i"
        }
        if (first) {
            if (c < 0) sb.append("−")
            sb.append(body)
            first = false
        } else {
            sb.append(if (c < 0) " − " else " + ").append(body)
        }
    }
    return if (first) "0" else sb.toString()
}
