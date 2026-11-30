package com.fennarith.solver.engine

import kotlin.math.abs

/** Symbolic derivative with respect to [v], then simplified. */
fun derivative(n: Node, v: String = "x"): Node = simplify(diffRaw(n, v))

private fun diffRaw(n: Node, v: String): Node = when (n) {
    is Node.Num -> ZERO
    is Node.Var -> if (n.n == v) ONE else ZERO
    is Node.Neg -> Node.Neg(diffRaw(n.a, v))
    is Node.Bin -> diffBin(n, v)
    is Node.Call -> diffCall(n, v)
}

private fun diffBin(n: Node.Bin, v: String): Node {
    val dl = diffRaw(n.l, v)
    val dr = diffRaw(n.r, v)
    return when (n.op) {
        BinOp.ADD, BinOp.SUB -> Node.Bin(n.op, dl, dr)
        // (fg)' = f'g + fg'
        BinOp.MUL -> Node.Bin(
            BinOp.ADD,
            Node.Bin(BinOp.MUL, dl, n.r),
            Node.Bin(BinOp.MUL, n.l, dr),
        )
        // (f/g)' = (f'g − fg') / g²
        BinOp.DIV -> Node.Bin(
            BinOp.DIV,
            Node.Bin(BinOp.SUB, Node.Bin(BinOp.MUL, dl, n.r), Node.Bin(BinOp.MUL, n.l, dr)),
            Node.Bin(BinOp.POW, n.r, num(2)),
        )
        BinOp.POW -> diffPow(n, v, dl)
    }
}

private fun diffPow(n: Node.Bin, v: String, dl: Node): Node {
    val constExp = constOf(n.r)
    if (constExp != null) {
        // Power rule with the chain rule: (u^k)' = k·u^(k−1)·u'
        return Node.Bin(
            BinOp.MUL,
            Node.Bin(BinOp.MUL, Node.Num(constExp), Node.Bin(BinOp.POW, n.l, Node.Num(constExp - 1))),
            dl,
        )
    }
    val constBase = constOf(n.l)
    if (constBase != null) {
        // (a^u)' = a^u · ln(a) · u'
        if (constBase <= 0) fail("A negative or zero base to a variable power has no real derivative.")
        return Node.Bin(
            BinOp.MUL,
            Node.Bin(BinOp.MUL, n, Node.Call("ln", listOf(Node.Num(constBase)))),
            diffRaw(n.r, v),
        )
    }
    // General case by logarithmic differentiation: (u^w)' = u^w · (w·ln u)'
    val expo = Node.Bin(BinOp.MUL, n.r, Node.Call("ln", listOf(n.l)))
    return Node.Bin(BinOp.MUL, n, diffRaw(expo, v))
}

private fun diffCall(n: Node.Call, v: String): Node {
    if (n.args.isEmpty()) fail("${n.n} needs an inside expression.")
    val u = n.args[0]
    val du = diffRaw(u, v)
    fun chain(outer: Node): Node = Node.Bin(BinOp.MUL, outer, du)

    return when (n.n) {
        "sin" -> chain(Node.Call("cos", listOf(u)))
        "cos" -> chain(Node.Neg(Node.Call("sin", listOf(u))))
        "tan" -> chain(Node.Bin(BinOp.DIV, ONE, Node.Bin(BinOp.POW, Node.Call("cos", listOf(u)), num(2))))
        "sec" -> chain(Node.Bin(BinOp.MUL, n, Node.Call("tan", listOf(u))))
        "csc" -> chain(Node.Neg(Node.Bin(BinOp.MUL, n, Node.Call("cot", listOf(u)))))
        "cot" -> chain(Node.Neg(Node.Bin(BinOp.POW, Node.Call("csc", listOf(u)), num(2))))
        "sinh" -> chain(Node.Call("cosh", listOf(u)))
        "cosh" -> chain(Node.Call("sinh", listOf(u)))
        "tanh" -> chain(Node.Bin(BinOp.DIV, ONE, Node.Bin(BinOp.POW, Node.Call("cosh", listOf(u)), num(2))))
        "exp" -> chain(Node.Call("exp", listOf(u)))
        "ln" -> chain(Node.Bin(BinOp.DIV, ONE, u))
        "log2" -> chain(Node.Bin(BinOp.DIV, ONE, Node.Bin(BinOp.MUL, u, Node.Call("ln", listOf(num(2))))))
        "log" -> {
            val base = n.args.getOrNull(1) ?: num(10)
            chain(Node.Bin(BinOp.DIV, ONE, Node.Bin(BinOp.MUL, u, Node.Call("ln", listOf(base)))))
        }
        "sqrt" -> diffRaw(Node.Bin(BinOp.POW, u, Node.Num(0.5)), v)
        "cbrt" -> diffRaw(Node.Bin(BinOp.POW, u, Node.Num(1.0 / 3.0)), v)
        "abs" -> chain(Node.Bin(BinOp.DIV, u, Node.Call("abs", listOf(u))))
        "asin" -> chain(
            Node.Bin(BinOp.DIV, ONE, Node.Call("sqrt", listOf(Node.Bin(BinOp.SUB, ONE, Node.Bin(BinOp.POW, u, num(2))))))
        )
        "acos" -> Node.Neg(diffCall(Node.Call("asin", n.args), v))
        "atan" -> chain(Node.Bin(BinOp.DIV, ONE, Node.Bin(BinOp.ADD, ONE, Node.Bin(BinOp.POW, u, num(2)))))
        "asinh" -> chain(Node.Bin(BinOp.DIV, ONE, Node.Call("sqrt", listOf(Node.Bin(BinOp.ADD, Node.Bin(BinOp.POW, u, num(2)), ONE)))))
        "acosh" -> chain(Node.Bin(BinOp.DIV, ONE, Node.Call("sqrt", listOf(Node.Bin(BinOp.SUB, Node.Bin(BinOp.POW, u, num(2)), ONE)))))
        "atanh" -> chain(Node.Bin(BinOp.DIV, ONE, Node.Bin(BinOp.SUB, ONE, Node.Bin(BinOp.POW, u, num(2)))))
        "root" -> diffRaw(Node.Bin(BinOp.POW, u, Node.Bin(BinOp.DIV, ONE, n.args.getOrElse(1) { num(2) })), v)
        "ncr", "npr", "mod" -> fail("${n.n} works on whole numbers and has no derivative.")
        "fact" -> fail("Factorial isn't differentiable with the rules on this desk.")
        else -> fail("No derivative rule stored for ${n.n}.")
    }
}

private fun constOf(n: Node): Double? = simplify(n).let { if (it is Node.Num) it.v else null }

fun explainDerivative(src: String, v: String = "x"): Work {
    val n = parse(src)
    val d = derivative(n, v)
    return Work(
        title = "Derivative",
        lines = listOf(
            "Differentiate ${fmt(n)} with respect to $v.",
            ruleSentence(n),
            "Constants drop out. Sums differentiate term by term. A product uses (fg)′ = f′g + fg′, a quotient uses (f/g)′ = (f′g − fg′)/g², and a power uⁿ becomes n·uⁿ⁻¹·u′.",
            "Simplified: ${fmt(d)}.",
        ),
        result = "d/d$v = ${fmt(d)}",
        plots = if (varsOf(n).all { it == v }) Plots(listOf(src, fmt(d)), v, "y", Plots.Frame.CURVES) else null,
    )
}

/** Second derivative, useful for concavity questions. */
fun explainSecondDerivative(src: String, v: String = "x"): Work {
    val n = parse(src)
    val d1 = derivative(n, v)
    val d2 = derivative(d1, v)
    return Work(
        title = "Second derivative",
        lines = listOf(
            "Differentiate ${fmt(n)} once to get ${fmt(d1)}.",
            "Differentiate that again.",
            "Where the second derivative is positive the curve is concave up; where it is negative, concave down. A sign change is an inflection point.",
        ),
        result = "d²/d$v² = ${fmt(d2)}",
    )
}

private fun ruleSentence(n: Node): String = when {
    n is Node.Bin && n.op == BinOp.MUL -> "The outermost operation is a product, so the product rule leads."
    n is Node.Bin && n.op == BinOp.DIV -> "The outermost operation is a quotient, so the quotient rule leads."
    n is Node.Bin && n.op == BinOp.POW -> "The outermost operation is a power, so bring the exponent down and reduce it by one, then multiply by the inside derivative."
    n is Node.Bin -> "The outermost operation is a sum or difference, so differentiate each piece on its own."
    n is Node.Call -> "The outside function is ${n.n}. Differentiate it, then multiply by the derivative of the inside."
    n is Node.Var -> "The derivative of the variable is 1. Any other letter counts as a constant."
    else -> "Fold the constants first, then apply the matching rule."
}

// ---------------------------------------------------------------------------

fun explainIntegral(src: String): Work {
    val n = parse(src)
    val poly = toPoly(n, "x")
    if (poly != null) {
        val q = DoubleArray(poly.size + 1)
        val bits = mutableListOf<String>()
        for (i in poly.indices) {
            val c = poly[i]
            if (c == 0.0) continue
            q[i + 1] = c / (i + 1)
            bits += if (i == 0) "∫ ${prettyNum(c)} dx = ${prettyNum(c)}x"
            else "∫ ${prettyNum(c)}x^$i dx = ${prettyNum(c / (i + 1))}x^${i + 1}"
        }
        return Work(
            title = "Indefinite integral",
            lines = listOf(
                "${fmt(n)} is a polynomial, so integrate one power at a time.",
                "The rule is ∫ xⁿ dx = xⁿ⁺¹/(n+1), valid for every n except −1. A constant factor rides along.",
            ) + bits + "Add + C: an antiderivative is a whole family of curves, not one.",
            result = "∫ = ${fmtPoly(q.toList().trimmed())} + C",
        )
    }
    val (k, core) = peelConstant(n)
    easyAntiderivative(core, k)?.let { work ->
        if (k == 1.0) return work
        val note = "Pull the constant factor ${prettyNum(k)} outside the integral, integrate what is left, then multiply back."
        return work.copy(lines = listOf(note) + work.lines)
    }
    integrateNode(n)?.let { anti ->
        return Work(
            title = "Indefinite integral",
            lines = listOf("Integrate ${fmt(n)} with respect to x.") + anti.notes +
                "Check: differentiating the answer gives back the integrand at every sampled point. Add + C for the whole family.",
            result = "∫ = ${tidyAnswer(fmt(anti.node))} + C",
        )
    }
    return Work(
        title = "Indefinite integral",
        lines = listOf(
            "${fmt(n)} isn't a polynomial and isn't one of the standard patterns this desk reverses (sin, cos, exp, 1/x, and linear insides).",
            "Use the definite integral instead: it estimates the signed area numerically with Simpson's rule.",
        ),
        result = "No elementary antiderivative shown",
    )
}

private fun linearCoeff(n: Node): Pair<Double, Double>? {
    val p = toPoly(n, "x") ?: return null
    if (p.size > 2) return null
    return (p.getOrElse(1) { 0.0 }) to (p.getOrElse(0) { 0.0 })
}

/**
 * Splits a constant factor off a product, quotient or negation so that
 * k·sin(3x), cos(x)·2, -exp(x) and sin(x)/4 reach the standard patterns.
 */
private fun peelConstant(n: Node): Pair<Double, Node> {
    when (n) {
        is Node.Neg -> peelConstant(n.a).let { (k, c) -> return -k to c }
        is Node.Bin -> when (n.op) {
            BinOp.MUL -> {
                constOf(n.l)?.takeIf { it.isFinite() && it != 0.0 }?.let { k -> peelConstant(n.r).let { (j, c) -> return k * j to c } }
                constOf(n.r)?.takeIf { it.isFinite() && it != 0.0 }?.let { k -> peelConstant(n.l).let { (j, c) -> return k * j to c } }
            }
            BinOp.DIV -> constOf(n.r)?.takeIf { it.isFinite() && it != 0.0 }?.let { k ->
                peelConstant(n.l).let { (j, c) -> return j / k to c }
            }
            else -> {}
        }
        else -> {}
    }
    return 1.0 to n
}

private fun easyAntiderivative(n: Node, k: Double = 1.0): Work? {
    if (n is Node.Call && n.args.size == 1 && n.n in setOf("sin", "cos", "exp")) {
        val (m, b) = linearCoeff(n.args[0]) ?: return null
        if (abs(m) < 1e-12) return null
        val inside = fmt(n.args[0])
        val factor = prettyNum(k / m)
        return when (n.n) {
            "sin" -> Work(
                "Indefinite integral",
                listOf(
                    "∫ sin($inside) dx.",
                    "The derivative of cos is −sin, so sin reverses to −cos.",
                    "The inside moves ${prettyNum(m)} times as fast as x, so divide by that factor. That is the substitution u = $inside.",
                ),
                "∫ = ${prettyNum(-k / m)}·cos($inside) + C",
            )
            "cos" -> Work(
                "Indefinite integral",
                listOf("∫ cos($inside) dx.", "Cosine reverses to sine.", "Divide by the slope of the inside, ${prettyNum(m)}."),
                "∫ = $factor·sin($inside) + C",
            )
            else -> Work(
                "Indefinite integral",
                listOf(
                    "∫ exp($inside) dx.",
                    "The exponential is its own derivative, so it reverses to itself.",
                    if (abs(b) > 1e-12) "The constant ${prettyNum(b)} inside doesn't change the factor." else "The inside is a straight line in x.",
                ),
                "∫ = $factor·exp($inside) + C",
            )
        }
    }
    // 1/(mx+b)
    if (n is Node.Bin && n.op == BinOp.DIV && constOf(n.l) != null) {
        val top = constOf(n.l)!! * k
        val lin = linearCoeff(n.r)
        if (lin != null && abs(lin.first) > 1e-12) {
            val (m, b) = lin
            val inner = if (abs(b) < 1e-12 && abs(m - 1.0) < 1e-12) "x" else fmt(n.r)
            val coef = prettyNum(top / m)
            return Work(
                "Indefinite integral",
                listOf(
                    "∫ ${fmt(n)} dx.",
                    "This is the one power the n+1 rule misses, because n + 1 would be 0.",
                    "It reverses to the natural log of the absolute value, divided by the slope of the inside.",
                ),
                if (coef == "1") "∫ = ln|$inner| + C" else "∫ = $coef·ln|$inner| + C",
            )
        }
    }
    // e^(mx+b)
    if (n is Node.Bin && n.op == BinOp.POW && n.l.let { it is Node.Var && it.n == "e" }) {
        val lin = linearCoeff(n.r)
        if (lin != null && abs(lin.first) > 1e-12) {
            return Work(
                "Indefinite integral",
                listOf("∫ e^(${fmt(n.r)}) dx.", "Base e is its own derivative. Divide by the slope of the exponent."),
                "∫ = ${prettyNum(k / lin.first)}·e^(${fmt(n.r)}) + C",
            )
        }
    }
    return null
}

/**
 * Adaptive Simpson's rule. Splitting where the curve bends keeps the error
 * down near an endpoint like sqrt(x) at 0, where a fixed step converges slowly.
 */
internal fun adaptiveSimpson(
    f: (Double) -> Double,
    a: Double,
    b: Double,
    eps: Double,
    depth: Int = 0,
): Double {
    val c = (a + b) / 2
    val h = b - a
    val fa = f(a); val fb = f(b); val fc = f(c)
    val whole = h / 6 * (fa + 4 * fc + fb)
    val d = (a + c) / 2
    val e = (c + b) / 2
    val left = (h / 12) * (fa + 4 * f(d) + fc)
    val right = (h / 12) * (fc + 4 * f(e) + fb)
    val refined = left + right
    if (abs(refined - whole) <= 15 * eps) return refined + (refined - whole) / 15
    if (depth >= 30 || c == a || c == b) fail("The integral did not converge to the requested precision.")
    return adaptiveSimpson(f, a, c, maxOf(eps / 2, 1e-15), depth + 1) + adaptiveSimpson(f, c, b, maxOf(eps / 2, 1e-15), depth + 1)
}

fun definiteIntegral(src: String, a: Double, b: Double): Work {
    if (!a.isFinite() || !b.isFinite()) fail("Both limits need to be numbers.")
    if (a == b) {
        return Work("Definite integral", listOf("The interval has no width, so the signed area is 0."), "0")
    }
    val f = compileFn(src, Angle.RAD, "x")
    var calls = 0
    fun sample(x: Double): Double {
        if (++calls > 200_000) fail("The integral did not converge within the sampling budget.")
        val y = try { f(x) } catch (e: MathError) { fail(e.message ?: "The function failed inside the interval.") }
        if (!y.isFinite()) fail("The function blows up inside that interval.")
        return y
    }
    val panels = 24
    val value = (0 until panels).sumOf { i ->
        val lo = if (i == 0) a else a + (b - a) * i / panels
        val hi = if (i == panels - 1) b else a + (b - a) * (i + 1) / panels
        adaptiveSimpson(::sample, lo, hi, 1e-11 / panels)
    }
    if (!value.isFinite()) fail("The integral estimate exceeds numeric range.")
    return Work(
        title = "Definite integral",
        lines = listOf(
            "Estimate ∫ from ${prettyNum(a)} to ${prettyNum(b)} of ${src.trim()} dx.",
            "Simpson's rule fits a parabola across each small span, using weights 1, 4, 1 times h/6.",
            "The interval is split adaptively: wherever the two halves disagree, that part gets divided again, so a sharp bend is handled without wasting work on the flat parts.",
            "It took $calls samples to settle. Trig here is in radians, the calculus convention.",
        ),
        result = prettyNum(value, snapTiny = false),
    )
}

// ---------------------------------------------------------------------------

fun explainLimit(src: String, point: String): Work {
    val n = parse(src)
    val target = point.trim().lowercase()
    if (target in setOf("inf", "∞", "+inf", "infinity", "+∞")) return limitInfinity(n, 1)
    if (target in setOf("-inf", "−inf", "-∞", "−∞", "-infinity")) return limitInfinity(n, -1)
    val a = target.toDoubleOrNull() ?: tryEval(target).let { if (it is EvalResult.Ok) it.value else null }
        ?: fail("Approach a number, or inf, or -inf.")

    val f = { x: Double -> evalNode(n, mapOf("x" to x), Angle.RAD) }
    val direct = try { f(a).takeIf { it.isFinite() } } catch (e: MathError) { null }
    val right = sideLimit(f, a, 1)
    val left = sideLimit(f, a, -1)

    val lines = mutableListOf(
        "Look at ${fmt(n)} as x approaches ${prettyNum(a)}.",
        if (direct != null)
            "Substituting works: the expression is defined there and equals ${prettyNum(direct)}."
        else
            "Substituting gives an undefined form, so close in on the point from each side.",
        "From the left the values head toward ${fmtSide(left)}.",
        "From the right they head toward ${fmtSide(right)}.",
    )
    if (left != null && right != null && abs(left - right) <= 1e-6 * maxOf(1.0, abs(left))) {
        lines += "The two sides agree, so the two-sided limit exists."
        val v = (left + right) / 2
        val snapped = if (abs(v - Math.rint(v)) < 1e-7) Math.rint(v) else v
        return Work("Limit", lines, prettyNum(snapped))
    }
    lines += "The sides disagree or one of them runs off, so there is no single two-sided limit."
    return Work(
        "Limit", lines,
        if (left != null || right != null) "left ${fmtSide(left)} · right ${fmtSide(right)}" else "Does not exist",
    )
}

private fun fmtSide(n: Double?) = if (n == null) "no finite value" else prettyNum(n)

private fun sideLimit(f: (Double) -> Double, a: Double, dir: Int): Double? {
    val hs = doubleArrayOf(1e-3, 1e-5, 1e-7)
    val ys = mutableListOf<Double>()
    for (h in hs) {
        val y = try { f(a + dir * h) } catch (e: MathError) { return null }
        if (!y.isFinite()) return null
        ys += y
    }
    if (abs(ys[2] - ys[1]) > 1e-3 * maxOf(1.0, abs(ys[2]))) return null
    return ys[2]
}

/** Aitken's Δ² step: accelerates a slowly settling sequence. */
private fun aitken(ys: List<Double>): List<Double> {
    val out = mutableListOf<Double>()
    for (i in 0..ys.size - 3) {
        val d1 = ys[i + 1] - ys[i]
        val d2 = ys[i + 2] - ys[i + 1]
        val denom = d2 - d1
        if (abs(denom) < 1e-18) { out += ys[i + 2]; continue }
        val v = ys[i + 2] - d2 * d2 / denom
        if (v.isFinite()) out += v
    }
    return out
}

internal fun limitInfinity(n: Node, dir: Int): Work {
    val f = { x: Double -> evalNode(n, mapOf("x" to x), Angle.RAD) }
    val xs = listOf(1e2, 1e3, 1e4, 1e5, 1e6, 1e7).map { it * dir }
    val ys = mutableListOf<Double>()
    for (x in xs) {
        val y = try { f(x) } catch (e: MathError) {
            return Work("Limit at infinity", listOf("The expression stops being defined far out on that side."), "Diverges")
        }
        if (!y.isFinite()) {
            return Work(
                "Limit at infinity",
                listOf("${fmt(n)} doesn't stay finite as x runs ${if (dir > 0) "up" else "down"}."),
                "Diverges",
            )
        }
        ys += y
    }

    // Growing without bound is divergence, however slowly it grows.
    val growing = (1 until ys.size).all { abs(ys[it]) > abs(ys[it - 1]) * 1.05 }
    if (growing && abs(ys.last()) > 1e3) {
        return Work(
            "Limit at infinity",
            listOf(
                "Sample ${fmt(n)} at ${xs.joinToString(", ") { prettyNum(it) }}.",
                "The samples keep growing, so there is no finite height to approach.",
            ),
            "Diverges",
        )
    }

    // The raw samples often creep toward the limit like 2 + 5/x, so extrapolate.
    val once = aitken(ys)
    val twice = if (once.size >= 3) aitken(once) else emptyList()
    val best = when {
        twice.size >= 2 -> twice
        once.size >= 2 -> once
        else -> ys
    }
    val tail = best.takeLast(2)
    val settled = tail.size == 2 && abs(tail[1] - tail[0]) <= 1e-7 * maxOf(1.0, abs(tail[1]))
    val rawSettled = abs(ys.last() - ys[ys.size - 2]) <= 1e-9 * maxOf(1.0, abs(ys.last()))
    val v = if (settled) tail[1] else ys.last()
    val snapped = when {
        abs(v - Math.rint(v)) < 1e-6 -> Math.rint(v)
        else -> asRational(v, 64L, 1e-6)?.let { it.first.toDouble() / it.second.toDouble() } ?: v
    }
    return Work(
        title = "Limit at infinity",
        lines = listOf(
            "Sample ${fmt(n)} at ${xs.joinToString(", ") { prettyNum(it) }}.",
            if (settled || rawSettled)
                "The samples settle toward one height. Accelerating the sequence pins it down even when it creeps in slowly, as 2 + 5/x does."
            else "The samples never settle on a height, so the limit does not exist as a finite number.",
        ),
        result = if (settled || rawSettled) prettyNum(snapped) else "Diverges",
    )
}
