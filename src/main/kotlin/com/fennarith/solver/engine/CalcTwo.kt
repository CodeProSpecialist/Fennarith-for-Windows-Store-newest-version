package com.fennarith.solver.engine

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

/*
 * Calculus II tools: improper integrals, infinite series, power series,
 * Taylor polynomials and applications of the integral.
 */

private val VX = Node.Var("x")

private fun swapVar(n: Node, from: String, to: String): Node = when (n) {
    is Node.Var -> if (n.n == from) Node.Var(to) else n
    is Node.Num -> n
    is Node.Neg -> Node.Neg(swapVar(n.a, from, to))
    is Node.Bin -> Node.Bin(n.op, swapVar(n.l, from, to), swapVar(n.r, from, to))
    is Node.Call -> Node.Call(n.n, n.args.map { swapVar(it, from, to) })
}

/** Names an exact value when it is a simple multiple of a familiar constant. */
fun recognizeConstant(v: Double): String? {
    if (!v.isFinite()) return null
    asRational(v, 400, 1e-11)?.let { (p, q) -> return if (q == 1L) "$p" else "$p/$q" }
    val consts = listOf(
        Math.PI to "π", Math.PI * Math.PI to "π²", Math.PI.pow(3) to "π³", Math.PI.pow(4) to "π⁴",
        sqrt(Math.PI) to "√π", ln(2.0) to "ln 2", ln(3.0) to "ln 3", Math.E to "e", 1 / Math.E to "1/e",
        sqrt(2.0) to "√2", sqrt(3.0) to "√3", Math.PI * sqrt(2.0) to "π√2", Math.PI * sqrt(3.0) to "π√3",
        Math.E * Math.E to "e²", Math.E - 1 to "(e − 1)", Math.PI * ln(2.0) to "π ln 2",
    )
    for ((c, label) in consts) {
        val (p, q) = asRational(v / c, 120, 1e-11) ?: continue
        if (abs(p) > 2000) continue
        val num = when (p) { 1L -> label; -1L -> "-$label"; else -> "$p$label" }
        return if (q == 1L) num else "$num/$q"
    }
    return null
}

private fun showValue(v: Double): String {
    val exact = recognizeConstant(v)
    val approx = prettyNum(v, snapTiny = false)
    return if (exact != null && exact != approx) "$exact ≈ $approx" else approx
}

internal fun numericIntegral(f: (Double) -> Double, a: Double, b: Double): Double {
    var calls = 0
    fun sample(x: Double): Double {
        if (++calls > 400_000) fail("The integral did not converge within the sampling budget.")
        val y = f(x)
        if (!y.isFinite()) fail("The function blows up inside that interval.")
        return y
    }
    val panels = 32
    return (0 until panels).sumOf { i ->
        val lo = a + (b - a) * i / panels
        val hi = if (i == panels - 1) b else a + (b - a) * (i + 1) / panels
        adaptiveSimpson(::sample, lo, hi, 1e-12 / panels)
    }
}

// ------------------------------------------------------------ improper integrals

private fun endpoint(raw: String): Double {
    val t = raw.trim().lowercase().replace("−", "-")
    return when (t) {
        "inf", "+inf", "∞", "+∞", "infinity", "oo" -> Double.POSITIVE_INFINITY
        "-inf", "-∞", "-infinity", "-oo" -> Double.NEGATIVE_INFINITY
        else -> t.toDoubleOrNull() ?: (tryEval(raw) as? EvalResult.Ok)?.value ?: fail("“$raw” is not a number or inf.")
    }
}

/** Limit of g at p from side dir (+1 from the right), with p possibly infinite. */
private fun approach(g: (Double) -> Double, p: Double, dir: Int, definedAtP: Boolean): Double? {
    if (p.isInfinite()) {
        val s = if (p > 0) 1.0 else -1.0
        val ys = (2..13).mapNotNull { e ->
            try { g(s * 10.0.pow(e)).takeIf { it.isFinite() } } catch (e: MathError) { null }
        }
        if (ys.size < 4) return null
        val tail = ys.takeLast(3)
        if (abs(tail[2] - tail[1]) <= 1e-10 * maxOf(1.0, abs(tail[2]))) return tail[2]
        return null
    }
    if (definedAtP) {
        try { g(p).takeIf { it.isFinite() }?.let { return it } } catch (e: MathError) { }
    }
    // A finite value of F at p, approached continuously, is the one-sided limit.
    try {
        val v = g(p)
        val near = g(p + dir * 1e-9 * maxOf(1.0, abs(p)))
        if (v.isFinite() && abs(near - v) < 1e-3 * maxOf(1.0, abs(v))) return v
    } catch (e: MathError) { }
    val ys = (4..15).mapNotNull { e ->
        val h = 10.0.pow(-e) * maxOf(1.0, abs(p))
        try { g(p + dir * h).takeIf { it.isFinite() } } catch (e: MathError) { null }
    }
    if (ys.size < 4) return null
    val tail = ys.takeLast(3)
    if (abs(tail[2] - tail[1]) <= 1e-8 * maxOf(1.0, abs(tail[2])) &&
        abs(tail[2] - tail[1]) <= abs(tail[1] - tail[0]) + 1e-15) return tail[2]
    return null
}

/** Points inside (a, b) where a denominator, log argument or tan/sec/cot/csc pole vanishes. */
private fun singularPoints(n: Node, a: Double, b: Double): List<Double> {
    val risky = mutableListOf<Node>()
    fun walk(t: Node) {
        when (t) {
            is Node.Bin -> {
                if (t.op == BinOp.DIV) risky += t.r
                if (t.op == BinOp.POW) {
                    val e = try { evalNode(t.r) } catch (e: MathError) { null }
                    if (e != null && e < 0) risky += t.l
                }
                walk(t.l); walk(t.r)
            }
            is Node.Call -> {
                val arg = t.args[0]
                when (t.n) {
                    "ln", "log", "log2" -> risky += arg
                    "tan", "sec" -> risky += Node.Call("cos", listOf(arg))
                    "cot", "csc" -> risky += Node.Call("sin", listOf(arg))
                }
                t.args.forEach(::walk)
            }
            is Node.Neg -> walk(t.a)
            else -> {}
        }
    }
    walk(n)
    val lo = if (a.isInfinite()) -60.0 else a
    val hi = if (b.isInfinite()) 60.0 else b
    if (lo >= hi) return emptyList()
    val out = mutableListOf<Double>()
    for (r in risky) {
        if (!varsOf(r).contains("x")) continue
        val g = { x: Double -> evalNode(r, mapOf("x" to x)) }
        val roots = try { scanRoots(g, lo, hi, 6000) } catch (e: MathError) { emptyList() }
        // Exact zeros that a sign scan misses, such as a double root.
        val grid = (0..6000).map { lo + (hi - lo) * it / 6000 }
        val touches = grid.filter { x -> try { abs(g(x)) < 1e-13 } catch (e: MathError) { false } }
        for (z in roots + touches) {
            val s = asRational(z, 1000, 1e-9)?.let { it.first.toDouble() / it.second } ?: z
            if (s > a + 1e-12 && s < b - 1e-12 && out.none { abs(it - s) < 1e-7 }) out += s
        }
    }
    return out.sorted()
}

fun improperIntegral(src: String, fromRaw: String, toRaw: String): Work {
    var a = endpoint(fromRaw)
    var b = endpoint(toRaw)
    if (a == b) return Work("Improper integral", listOf("The interval has no width."), "0")
    var sign = 1.0
    if (a > b) { val t = a; a = b; b = t; sign = -1.0 }
    val n = parse(src)
    val f = compileFn(n)
    val anti = integrateNode(n)
    val sing = singularPoints(n, a, b)
    val cuts = listOf(a) + sing + listOf(b)
    val lines = mutableListOf(
        "Integrate ${fmt(n)} from ${prettyNum(a, false)} to ${prettyNum(b, false)}.".replace("Infinity", "∞"),
    )
    if (sing.isNotEmpty()) lines += "The integrand is undefined at x = ${sing.joinToString(", ") { prettyNum(it) }}, so split the integral there; every piece must converge."
    var total = 0.0
    val defined = { x: Double -> try { f(x).isFinite() } catch (e: MathError) { false } }
    if (anti != null) {
        val F = { x: Double -> evalNode(anti.node, mapOf("x" to x)) }
        lines += "An antiderivative is F(x) = ${tidyAnswer(fmt(anti.node))}."
        for (i in 0 until cuts.size - 1) {
            val p = cuts[i]; val q = cuts[i + 1]
            val stretched = logStretched(anti.node)
            val Fs = { x: Double -> evalNode(stretched, mapOf("x" to x)) }
            fun lim(t: Double, dir: Int, def: Boolean): Double? = approach(F, t, dir, def)
                ?: if (t.isInfinite() && t > 0) approach(Fs, t, dir, false) else null
            val fq = lim(q, -1, q.isFinite() && defined(q) && i + 1 == cuts.size - 1)
            val fp = lim(p, 1, p.isFinite() && defined(p) && i == 0)
            val label = "[${prettyNum(p)}, ${prettyNum(q)}]".replace("Infinity", "∞")
            if (fq == null || fp == null) {
                lines += "On $label, F has no finite limit at ${if (fq == null) prettyNum(q) else prettyNum(p)}, so that piece diverges.".replace("Infinity", "∞")
                return Work("Improper integral", lines, "Diverges")
            }
            lines += "On $label: lim F = ${prettyNum(fq)} at the right end and ${prettyNum(fp)} at the left end.".replace("Infinity", "∞")
            total += fq - fp
        }
    } else {
        lines += "No elementary antiderivative, so estimate each piece numerically and watch whether it settles."
        for (i in 0 until cuts.size - 1) {
            val p = cuts[i]; val q = cuts[i + 1]
            total += numericImproper(f, p, q, defined) ?: run {
                lines += "The piece from ${prettyNum(p)} to ${prettyNum(q)} does not settle to a finite value.".replace("Infinity", "∞")
                return Work("Improper integral", lines, "Diverges")
            }
        }
    }
    val v = sign * total
    lines += "Every piece has a finite limit, so the integral converges."
    return Work("Improper integral", lines, "Converges · ${showValue(v)}")
}

private fun numericImproper(f: (Double) -> Double, p: Double, q: Double, defined: (Double) -> Boolean): Double? {
    if (p.isInfinite() && q.isInfinite()) {
        val l = numericImproper(f, p, 0.0, defined) ?: return null
        val r = numericImproper(f, 0.0, q, defined) ?: return null
        return l + r
    }
    if (q.isInfinite() || p.isInfinite()) {
        val anchor = if (q.isInfinite()) p else q
        val s = if (q.isInfinite()) 1.0 else -1.0
        var acc = 0.0
        var lo = anchor
        var width = 1.0
        repeat(60) {
            val hi = lo + s * width
            val piece = try { numericIntegral(f, minOf(lo, hi), maxOf(lo, hi)) } catch (e: MathError) { return null }
            acc += piece
            if (abs(piece) < 1e-14 * maxOf(1.0, abs(acc)) && width > 64) return acc
            lo = hi; width *= 2
        }
        return null
    }
    if (defined(p) && defined(q)) return try { numericIntegral(f, p, q) } catch (e: MathError) { null }
    return null
}

// --------------------------------------------------------------------- series

data class SeriesResult(val verdict: String, val sum: Double?, val lines: List<String>)

private fun stripSign(n: Node): Node = when {
    n is Node.Bin && n.op == BinOp.POW && (n.l == Node.Num(-1.0) || n.l == Node.Neg(ONE)) -> ONE
    n is Node.Neg -> stripSign(n.a)
    n is Node.Bin -> Node.Bin(n.op, stripSign(n.l), stripSign(n.r))
    else -> n
}

/** Analyses Σ term(n) for n from [start]. */
fun analyzeSeries(term: Node, start: Int): SeriesResult {
    val a = { k: Double -> evalNode(term, mapOf("n" to k)) }
    fun at(k: Double): Double? = try { a(k).takeIf { it.isFinite() } } catch (e: MathError) { null }
    val lines = mutableListOf<String>()
    val s0 = start.toDouble()

    // Geometric: a constant ratio from the very first terms.
    val firsts = (0..7).map { at(s0 + it) }
    if (firsts.all { it != null && it != 0.0 }) {
        val r = firsts[1]!! / firsts[0]!!
        if ((1 until 7).all { abs(firsts[it + 1]!! / firsts[it]!! - r) <= 1e-12 * maxOf(1.0, abs(r)) }) {
            lines += "Successive terms have the constant ratio r = ${prettyNum(r)}, so this is a geometric series."
            return if (abs(r) < 1) {
                lines += "|r| < 1, so it converges to a/(1 − r) with first term a = ${prettyNum(firsts[0]!!)}."
                SeriesResult("Converges absolutely", firsts[0]!! / (1 - r), lines)
            } else {
                lines += "|r| ≥ 1, so the terms do not shrink to 0 and the series diverges."
                SeriesResult("Diverges", null, lines)
            }
        }
    }

    // Ratio test.
    val ratios = mutableListOf<Double>()
    for (k in listOf(10, 20, 40, 80, 160, 320, 640, 1280)) {
        val kk = s0 + k
        val x = at(kk); val y = at(kk + 1)
        if (x == null || y == null || x == 0.0) break
        ratios += abs(y / x)
    }
    if (ratios.size >= 3) {
        val L = ratios.last()
        val trend = ratios[ratios.size - 1] - ratios[ratios.size - 2]
        if (L < 0.995 && trend < 0.01) {
            lines += "Ratio test: |aₙ₊₁/aₙ| → ${prettyNum(L, false)} < 1, so the series converges absolutely."
            return SeriesResult("Converges absolutely", directSum(::at, start), lines)
        }
        if (L > 1.005 && trend > -0.01) {
            lines += "Ratio test: |aₙ₊₁/aₙ| → ${prettyNum(L, false)} > 1, so the terms grow and the series diverges."
            return SeriesResult("Diverges", null, lines)
        }
    } else if (ratios.isNotEmpty() && ratios.last() > 1.005) {
        lines += "The terms grow until they overflow, so the series diverges."
        return SeriesResult("Diverges", null, lines)
    }
    lines += "The ratio test gives 1 or fails, so compare with a p-series."

    val big = listOf(1e4, 1e5, 1e6, 1e7).map { s0 + it }
    val mags = big.map { at(it)?.let(::abs) }
    if (mags.any { it == null }) return SeriesResult("Inconclusive", null, lines + "The terms could not be evaluated far out.")
    val m = mags.map { it!! }
    if (m.last() > 1e-9 && m.last() / m[m.size - 2] > 0.97) {
        lines += "nth-term test: |aₙ| tends to about ${prettyNum(m.last())}, not 0, so the series diverges."
        return SeriesResult("Diverges", null, lines)
    }
    val p = Math.log10(m[1] / m[2])
    val p2 = Math.log10(m[2] / m[3])
    val alternating = (0 until 12).all { i ->
        val u = at(1000.0 + s0 + i); val v = at(1001.0 + s0 + i)
        u != null && v != null && u * v < 0
    }
    val decreasing = m.zipWithNext().all { (x, y) -> y < x }
    lines += "|aₙ| behaves like n^(−${prettyNum((p + p2) / 2, false)}) for large n."

    fun alternatingVerdict(why: String): SeriesResult {
        lines += why
        return if (alternating && decreasing) {
            lines += "The signs alternate and |aₙ| decreases to 0, so the alternating series test gives convergence."
            SeriesResult("Converges conditionally", alternatingSum(::at, start), lines)
        } else {
            SeriesResult("Diverges", null, lines)
        }
    }

    val borderline = p2 in 0.9..1.4
    if (!borderline && p2 > 1.03 && p > 1.03) {
        lines += "That is a convergent p-series rate (p > 1), so by limit comparison the series converges absolutely."
        val sum = if (alternating) alternatingSum(::at, start) else pSum(::at, start, p2)
        return SeriesResult("Converges absolutely", sum, lines)
    }
    if (!borderline && p2 < 0.97 && p < 0.97) {
        return alternatingVerdict("Σ|aₙ| diverges by limit comparison with a p-series with p ≤ 1.")
    }

    // p ≈ 1: logarithmic factors decide. Integral test on |aₙ|.
    val g = swapVar(stripSign(term), "n", "x")
    val anti = integrateNode(g)
    if (anti != null) {
        val F = { x: Double -> evalNode(anti.node, mapOf("x" to x)) }
        val stretched = logStretched(anti.node)
        val far = approach(F, Double.POSITIVE_INFINITY, -1, false)
            ?: approach({ x -> evalNode(stretched, mapOf("x" to x)) }, Double.POSITIVE_INFINITY, -1, false)
        lines += "Integral test with f(x) = ${fmt(g)}: an antiderivative is ${tidyAnswer(fmt(anti.node))}."
        if (far == null) return alternatingVerdict("It grows without bound, so Σ|aₙ| diverges.")
        lines += "It approaches a finite value, so Σ|aₙ| converges and the series converges absolutely."
        val n0 = 2000.0 + s0
        var partial = 0.0
        var k = s0
        while (k < n0) { partial += at(k) ?: 0.0; k += 1 }
        val gf = { x: Double -> evalNode(g, mapOf("x" to x)) }
        val tail = far - F(n0) + gf(n0) / 2 - (gf(n0 + 1e-3) - gf(n0 - 1e-3)) / 2e-3 / 12
        return SeriesResult("Converges absolutely", if (alternating) alternatingSum(::at, start) else partial + tail, lines)
    }
    if (borderline && p2 > 1.03 && p > 1.03) {
        lines += "No antiderivative for the integral test, but the rate p > 1 gives convergence by limit comparison."
        return SeriesResult("Converges absolutely", if (alternating) alternatingSum(::at, start) else pSum(::at, start, p2), lines)
    }
    if (borderline && p2 < 0.97 && p < 0.97) return alternatingVerdict("Σ|aₙ| diverges by limit comparison with a p-series with p ≤ 1.")
    if (alternating && decreasing) return alternatingVerdict("Σ|aₙ| has the borderline rate p = 1.")
    lines += "The comparison is borderline and no antiderivative is available for the integral test."
    return SeriesResult("Inconclusive", null, lines)
}

private fun directSum(at: (Double) -> Double?, start: Int): Double? {
    var s = 0.0
    var k = start.toDouble()
    var small = 0
    while (k < start + 200_000) {
        val t = at(k) ?: return if (small > 0) s else null
        s += t
        if (abs(t) < 1e-18 * maxOf(1.0, abs(s))) { if (++small > 5) return s } else small = 0
        k += 1
    }
    return s
}

/** Richardson extrapolation of partial sums whose tail shrinks like N^(1 − p). */
private fun pSum(at: (Double) -> Double?, start: Int, pEst: Double): Double? {
    val p = if (abs(pEst * 2 - Math.rint(pEst * 2)) < 0.03) Math.rint(pEst * 2) / 2 else pEst
    val ns = (10..17).map { 1 shl it }
    val sums = mutableListOf<Double>()
    var s = 0.0
    var k = start
    for (target in ns) {
        while (k < start + target) { s += at(k.toDouble()) ?: return null; k++ }
        sums += s
    }
    var cur: List<Double> = sums
    for (e in listOf(p - 1, p, p + 1, p + 2)) {
        val f = 2.0.pow(e)
        cur = cur.zipWithNext { x, y -> (f * y - x) / (f - 1) }
    }
    return cur.last()
}

/** Repeated averaging of consecutive partial sums for an alternating series. */
private fun alternatingSum(at: (Double) -> Double?, start: Int): Double? {
    var s = 0.0
    var k = start
    while (k < start + 2000) { s += at(k.toDouble()) ?: return null; k++ }
    val partials = mutableListOf(s)
    repeat(40) { s += at(k.toDouble()) ?: return null; k++; partials += s }
    var cur: List<Double> = partials
    while (cur.size > 1) cur = cur.zipWithNext { x, y -> (x + y) / 2 }
    return cur.single()
}

fun seriesWork(termRaw: String, startRaw: String): Work {
    val start = startRaw.trim().ifEmpty { "1" }.toIntOrNull() ?: fail("Start the sum at a whole number, like 1.")
    val term = parse(termRaw)
    if (varsOf(term).any { it != "n" }) fail("Write the term with n as the index, like 1/n^2.")
    val r = analyzeSeries(term, start)
    val result = r.verdict + (r.sum?.let { " · sum = ${showValue(it)}" } ?: "")
    return Work("Infinite series", listOf("Study Σ ${fmt(term)} for n = $start, ${start + 1}, …") + r.lines, result)
}

// ---------------------------------------------------------------- power series

/**
 * Combines powers of equal bases, so 3ⁿ/(n·3ⁿ) becomes 1/n and (−3)ⁿ/3ⁿ
 * becomes (−1)ⁿ. Endpoint series stay finite to evaluate far out.
 */
private fun cancelPowers(n: Node): Node {
    val bases = mutableListOf<Node>()
    val exps = mutableListOf<Node>()
    var coef = 1.0
    fun put(b: Node, e: Node) {
        val bb = simplify(b)
        if (bb is Node.Num && bb.v < 0 && bb.v != -1.0 && varsOf(e).isNotEmpty()) { put(Node.Num(-1.0), e); put(Node.Num(-bb.v), e); return }
        val i = bases.indexOf(bb)
        if (i >= 0) exps[i] = simplify(Node.Bin(BinOp.ADD, exps[i], e)) else { bases += bb; exps += e }
    }
    fun walk(t: Node, sgn: Double) {
        when {
            t is Node.Bin && t.op == BinOp.MUL -> { walk(t.l, sgn); walk(t.r, sgn) }
            t is Node.Bin && t.op == BinOp.DIV -> { walk(t.l, sgn); walk(t.r, -sgn) }
            t is Node.Neg -> { coef = -coef; walk(t.a, sgn) }
            t is Node.Num -> coef *= t.v.pow(sgn)
            t is Node.Bin && t.op == BinOp.POW -> put(t.l, simplify(Node.Bin(BinOp.MUL, Node.Num(sgn), t.r)))
            else -> put(t, Node.Num(sgn))
        }
    }
    walk(n, 1.0)
    var out: Node = Node.Num(coef)
    for (i in bases.indices) {
        val e = exps[i]
        if (e is Node.Num && e.v == 0.0) continue
        if (bases[i] is Node.Num && (bases[i] as Node.Num).v == 1.0) continue
        out = Node.Bin(BinOp.MUL, out, if (e is Node.Num && e.v == 1.0) bases[i] else Node.Bin(BinOp.POW, bases[i], e))
    }
    return out
}

fun radiusWork(coefRaw: String, centerRaw: String): Work {
    val c = parse(coefRaw)
    val center = centerRaw.trim().ifEmpty { "0" }.let { endpoint(it) }
    val cn = { k: Double -> evalNode(c, mapOf("n" to k)) }
    val lines = mutableListOf("Power series Σ ${fmt(c)}·(x − ${prettyNum(center)})ⁿ.")
    val ratios = listOf(20.0, 40.0, 80.0, 160.0).map { k ->
        try { abs(cn(k + 1) / cn(k)).takeIf { it.isFinite() } } catch (e: MathError) { null }
    }.takeWhile { it != null }.map { it!! }
    val L = if (ratios.size >= 3) {
        val (r1, r2) = ratios.takeLast(2)
        when {
            r2 > 5 && r2 / r1 > 1.5 -> Double.POSITIVE_INFINITY
            r2 < 0.2 && r2 / r1 < 0.7 -> 0.0
            else -> {
                // Ratios approach L like L + c/n; Richardson-extrapolate twice.
                val once = ratios.zipWithNext { a, b -> 2 * b - a }
                val twice = once.zipWithNext { a, b -> (4 * b - a) / 3 }
                twice.last()
            }
        }
    } else {
        val roots = listOf(50.0, 100.0, 150.0).mapNotNull { k -> try { abs(cn(k)).pow(1 / k).takeIf { it.isFinite() } } catch (e: MathError) { null } }
        roots.lastOrNull() ?: fail("The coefficients could not be evaluated.")
    }
    val Ls = asRational(L, 100, 1e-4)?.let { it.first.toDouble() / it.second } ?: L
    lines += "Ratio test on the coefficients: |cₙ₊₁/cₙ| → ${prettyNum(Ls)}."
    if (Ls < 1e-3) {
        lines += "The limit is 0, so the series converges for every x."
        return Work("Radius of convergence", lines, "R = ∞ · interval (-∞, ∞)")
    }
    if (Ls > 1e6) {
        lines += "The limit is infinite, so the series converges only at the center."
        return Work("Radius of convergence", lines, "R = 0 · converges only at x = ${prettyNum(center)}")
    }
    val R = 1 / Ls
    lines += "So R = 1/${prettyNum(Ls)} = ${prettyNum(R)}. Test each endpoint separately."
    fun endTest(sign: Double): Boolean {
        val term = cancelPowers(Node.Bin(BinOp.MUL, c, Node.Bin(BinOp.POW, Node.Num(sign * R), Node.Var("n"))))
        val r = analyzeSeries(term, 0.takeIf { (try { cn(0.0).isFinite() } catch (e: MathError) { false }) } ?: 1)
        lines += "At x = ${prettyNum(center + sign * R)}: ${r.verdict.lowercase()}."
        return r.verdict.startsWith("Converges")
    }
    val leftIn = endTest(-1.0)
    val rightIn = endTest(1.0)
    val interval = "${if (leftIn) "[" else "("}${prettyNum(center - R)}, ${prettyNum(center + R)}${if (rightIn) "]" else ")"}"
    return Work("Radius of convergence", lines, "R = ${prettyNum(R)} · interval $interval")
}

/** Taylor coefficients f⁽ᵏ⁾(a)/k! for k = 0..order. */
fun taylorCoefficients(src: String, center: Double, order: Int): List<Double> {
    if (order !in 0..14) fail("Choose an order from 0 to 14.")
    var d = parse(src)
    val out = mutableListOf<Double>()
    var fact = 1.0
    for (k in 0..order) {
        if (k > 0) { d = derivative(d); fact *= k }
        val v = try { evalNode(d, mapOf("x" to center)) } catch (e: MathError) {
            fail("The function or a derivative is undefined at x = ${prettyNum(center)}.")
        }
        out += (v / fact).let { c -> asRational(c, 200_000, 1e-10)?.let { it.first.toDouble() / it.second } ?: c }
    }
    return out
}

fun taylorWork(src: String, centerRaw: String, orderRaw: String): Work {
    val a = endpoint(centerRaw.ifBlank { "0" })
    val order = orderRaw.trim().toIntOrNull() ?: fail("The order must be a whole number.")
    val c = taylorCoefficients(src, a, order)
    val shift = if (a == 0.0) "x" else "(x ${if (a > 0) "−" else "+"} ${prettyNum(abs(a))})"
    val terms = c.indices.filter { abs(c[it]) > 1e-15 }.map { k ->
        val coef = exactFraction(c[k])
        when (k) { 0 -> coef; 1 -> "$coef·$shift"; else -> "$coef·$shift^$k" }
    }
    val poly = terms.joinToString(" + ").replace("+ -", "− ").ifEmpty { "0" }
    return Work(
        "Taylor polynomial",
        listOf(
            "Differentiate ${src.trim()} repeatedly and evaluate each derivative at x = ${prettyNum(a)}.",
            "The coefficient of $shift^k is f⁽ᵏ⁾(${prettyNum(a)})/k!.",
        ) + c.indices.map { "k = $it: coefficient ${exactFraction(c[it])}" },
        "P$order(x) = $poly",
    )
}

// --------------------------------------------------------- applications

fun calcTwoApplication(kind: String, fRaw: String, aRaw: String, bRaw: String): Work {
    val a = endpoint(aRaw); val b = endpoint(bRaw)
    if (!a.isFinite() || !b.isFinite()) fail("Use finite limits here, or the improper integral tool.")
    fun asX(raw: String) = swapVar(swapVar(parse(raw), "theta", "x"), "t", "x")
    val (title, formula, value) = when (kind) {
        "arc" -> {
            val f = asX(fRaw); val d = derivative(f)
            Triple("Arc length", "L = ∫ √(1 + f′(x)²) dx with f′(x) = ${fmt(d)}",
                numericIntegral({ x -> sqrt(1 + evalNode(d, mapOf("x" to x)).pow(2)) }, a, b))
        }
        "volx" -> {
            val f = asX(fRaw)
            Triple("Volume about the x-axis (disks)", "V = π ∫ f(x)² dx",
                Math.PI * numericIntegral({ x -> evalNode(f, mapOf("x" to x)).pow(2) }, a, b))
        }
        "voly" -> {
            val f = asX(fRaw)
            Triple("Volume about the y-axis (shells)", "V = 2π ∫ x·f(x) dx",
                2 * Math.PI * numericIntegral({ x -> x * evalNode(f, mapOf("x" to x)) }, a, b))
        }
        "surf" -> {
            val f = asX(fRaw); val d = derivative(f)
            Triple("Surface area about the x-axis", "S = 2π ∫ f(x)·√(1 + f′(x)²) dx",
                2 * Math.PI * numericIntegral({ x ->
                    evalNode(f, mapOf("x" to x)) * sqrt(1 + evalNode(d, mapOf("x" to x)).pow(2))
                }, a, b))
        }
        "polar" -> {
            val r = asX(fRaw)
            Triple("Polar area", "A = ½ ∫ r(θ)² dθ",
                0.5 * numericIntegral({ x -> evalNode(r, mapOf("x" to x)).pow(2) }, a, b))
        }
        "polararc" -> {
            val r = asX(fRaw); val d = derivative(r)
            Triple("Polar arc length", "L = ∫ √(r² + (dr/dθ)²) dθ",
                numericIntegral({ x -> sqrt(evalNode(r, mapOf("x" to x)).pow(2) + evalNode(d, mapOf("x" to x)).pow(2)) }, a, b))
        }
        "param" -> {
            val parts = fRaw.split(";", ",").map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.size != 2) fail("Enter x(t); y(t), separated by a semicolon.")
            val dx = derivative(asX(parts[0])); val dy = derivative(asX(parts[1]))
            Triple("Parametric arc length", "L = ∫ √(x′(t)² + y′(t)²) dt",
                numericIntegral({ x -> sqrt(evalNode(dx, mapOf("x" to x)).pow(2) + evalNode(dy, mapOf("x" to x)).pow(2)) }, a, b))
        }
        else -> fail("Unknown application.")
    }
    return Work(title, listOf(formula + ".", "Evaluate from ${prettyNum(a)} to ${prettyNum(b)} with adaptive Simpson's rule."), showValue(value))
}
