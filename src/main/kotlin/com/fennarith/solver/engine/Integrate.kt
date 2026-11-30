package com.fennarith.solver.engine

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

/*
 * Recursive symbolic integrator for Calculus II.
 *
 * Techniques, tried in order: linearity, a table of basic forms with a
 * linear inside, partial fractions, powers of trig functions, quadratic
 * radicals (trig-substitution forms), e^(ax)·sin/cos, u-substitution,
 * integration by parts and distribution of products over sums.
 *
 * Every antiderivative is checked by differentiating it numerically at
 * several points before it is returned, so a rule that misfires produces
 * "no antiderivative" rather than a wrong answer.
 */

private val X = Node.Var("x")
private val U = Node.Var("u#")

private fun add(a: Node, b: Node): Node = Node.Bin(BinOp.ADD, a, b)
private fun sub(a: Node, b: Node): Node = Node.Bin(BinOp.SUB, a, b)
private fun mul(a: Node, b: Node): Node = Node.Bin(BinOp.MUL, a, b)
private fun div(a: Node, b: Node): Node = Node.Bin(BinOp.DIV, a, b)
private fun pw(a: Node, e: Double): Node = when (e) {
    1.0 -> a
    0.5 -> Node.Call("sqrt", listOf(a))
    else -> Node.Bin(BinOp.POW, a, Node.Num(e))
}
private fun call(f: String, a: Node): Node = Node.Call(f, listOf(a))
private fun k(v: Double): Node = Node.Num(v)
private fun lnAbs(a: Node): Node = call("ln", call("abs", a))
private fun sumOf(nodes: List<Node>): Node = if (nodes.isEmpty()) ZERO else nodes.reduce(::add)

private fun hasX(n: Node): Boolean = when (n) {
    is Node.Var -> n.n == "x"
    is Node.Num -> false
    is Node.Neg -> hasX(n.a)
    is Node.Bin -> hasX(n.l) || hasX(n.r)
    is Node.Call -> n.args.any(::hasX)
}

private fun replace(n: Node, target: Node, with: Node): Node = if (n == target) with else when (n) {
    is Node.Num, is Node.Var -> n
    is Node.Neg -> Node.Neg(replace(n.a, target, with))
    is Node.Bin -> Node.Bin(n.op, replace(n.l, target, with), replace(n.r, target, with))
    is Node.Call -> Node.Call(n.n, n.args.map { replace(it, target, with) })
}

private fun size(n: Node): Int = when (n) {
    is Node.Num, is Node.Var -> 1
    is Node.Neg -> 1 + size(n.a)
    is Node.Bin -> 1 + size(n.l) + size(n.r)
    is Node.Call -> 1 + n.args.sumOf(::size)
}

private fun constValue(n: Node): Double? =
    if (hasX(n)) null else try { evalNode(n).takeIf { it.isFinite() } } catch (e: MathError) { null }

/** Slope and intercept when [n] is a x + b with a ≠ 0. */
private fun linear(n: Node): Pair<Double, Double>? {
    val p = toPoly(n, "x") ?: return null
    if (p.size != 2 || abs(p[1]) < 1e-14) return null
    return p[1] to p[0]
}

private fun polyNode(p: List<Double>): Node {
    val terms = p.indices.filter { p[it] != 0.0 }.map { i ->
        when (i) { 0 -> k(p[i]); 1 -> mul(k(p[i]), X); else -> mul(k(p[i]), pw(X, i.toDouble())) }
    }
    return sumOf(terms)
}

private fun polyAnti(p: List<Double>): Node =
    polyNode(listOf(0.0) + p.indices.map { p[it] / (it + 1) })

private fun binom(n: Int, r: Int): Double {
    var acc = 1.0
    for (i in 1..r) acc = acc * (n - r + i) / i
    return acc
}

/** p(x - h) as a dense coefficient list. */
private fun shiftPoly(p: List<Double>, h: Double): List<Double> {
    var out = listOf(0.0)
    for (i in p.indices.reversed()) out = polyAdd(polyMul(out, listOf(-h, 1.0)), listOf(p[i]))
    return out
}

private fun isInt(v: Double) = v == Math.rint(v)

// --------------------------------------------------------------- factor lists

private data class Fac(val base: Node, val e: Double)

private class FacList(var coef: Double = 1.0, val fs: MutableList<Fac> = mutableListOf()) {
    fun put(base: Node, e: Double) {
        val b = simplify(base).let { sb -> toPoly(sb, "x")?.trimmed()?.takeIf { it.size >= 3 }?.let(::polyNode) ?: sb }
        val i = fs.indexOfFirst { it.base == b }
        if (i >= 0) {
            val sum = fs[i].e + e
            if (sum == 0.0) fs.removeAt(i) else fs[i] = Fac(b, sum)
        } else if (e != 0.0) fs += Fac(b, e)
    }
}

private fun collect(n: Node, e: Double, out: FacList) {
    if (!hasX(n)) {
        val v = constValue(n)
        if (v != null && (v > 0 || isInt(e))) { out.coef *= v.pow(e); return }
    }
    when {
        n is Node.Neg && isInt(e) -> { out.coef *= (-1.0).pow(e); collect(n.a, e, out) }
        n is Node.Bin && n.op == BinOp.MUL -> { collect(n.l, e, out); collect(n.r, e, out) }
        n is Node.Bin && n.op == BinOp.DIV -> { collect(n.l, e, out); collect(n.r, -e, out) }
        n is Node.Bin && n.op == BinOp.POW && constValue(n.r) != null && hasX(n.l) ->
            collect(n.l, e * constValue(n.r)!!, out)
        n is Node.Call && n.n == "sqrt" -> collect(n.args[0], e * 0.5, out)
        n is Node.Call && n.n == "cbrt" -> collect(n.args[0], e / 3.0, out)
        else -> out.put(n, e)
    }
}

private fun rebuild(fs: List<Fac>): Node =
    if (fs.isEmpty()) ONE else fs.map { pw(it.base, it.e) }.reduce(::mul)

private fun polyOf(f: Fac): List<Double>? =
    if (isInt(f.e) && f.e > 0) toPoly(f.base, "x")?.let { polyPow(it, f.e.toInt()) } else null

// ----------------------------------------------------------------- integrator

private class Integrator {
    val notes = mutableListOf<String>()
    private var budget = 4000

    private fun note(s: String) { if (s !in notes && notes.size < 12) notes += s }

    fun integ(n0: Node, d: Int): Node? {
        if (d > 12 || --budget < 0) return null
        val n = simplify(n0)
        if (!hasX(n)) return mul(n, X)
        when {
            n is Node.Bin && n.op == BinOp.ADD -> {
                val a = integ(n.l, d + 1) ?: return null
                val b = integ(n.r, d + 1) ?: return null
                return add(a, b)
            }
            n is Node.Bin && n.op == BinOp.SUB -> {
                val a = integ(n.l, d + 1) ?: return null
                val b = integ(n.r, d + 1) ?: return null
                return sub(a, b)
            }
            n is Node.Neg -> return integ(n.a, d + 1)?.let { Node.Neg(it) }
        }
        toPoly(n, "x")?.let { return polyAnti(it) }

        val fl = FacList()
        collect(n, 1.0, fl)
        if (fl.coef == 0.0) return ZERO
        if (fl.fs.isEmpty()) return mul(k(fl.coef), X)
        if (fl.coef != 1.0) return integ(rebuild(fl.fs), d + 1)?.let { mul(k(fl.coef), it) }
        val fs = fl.fs

        table(fs)?.let { return it }
        rational(fs)?.let { return it }
        trigPowers(fs, d)?.let { return it }
        quadRadical(fs, d)?.let { return it }
        expTrig(fs)?.let { return it }
        if (d < 7) usub(n, d)?.let { return it }
        byParts(fs, d)?.let { return it }
        if (d < 5) inverseSub(n, d)?.let { return it }
        expand(n)?.let { e -> if (e != n) integ(e, d + 1)?.let { return it } }
        return null
    }

    // -------------------------------------------------------- basic table
    private fun table(fs: List<Fac>): Node? {
        if (fs.size != 1) return null
        val (b, e) = fs[0]
        linear(b)?.let { (a, _) ->
            return if (e == -1.0) div(lnAbs(b), k(a)) else div(pw(b, e + 1), k(a * (e + 1)))
        }
        if (b is Node.Call && b.args.size == 1) {
            val g = b.args[0]
            val (a, _) = linear(g) ?: return null
            if (b.n == "exp") return div(call("exp", mul(k(e), g)), k(a * e))
            if (e != 1.0) return null
            val r: Node = when (b.n) {
                "sin" -> Node.Neg(call("cos", g))
                "cos" -> call("sin", g)
                "tan" -> Node.Neg(lnAbs(call("cos", g)))
                "sec" -> lnAbs(add(call("sec", g), call("tan", g)))
                "csc" -> Node.Neg(lnAbs(add(call("csc", g), call("cot", g))))
                "cot" -> lnAbs(call("sin", g))
                "sinh" -> call("cosh", g)
                "cosh" -> call("sinh", g)
                "tanh" -> call("ln", call("cosh", g))
                "ln" -> sub(mul(g, lnAbs(g)), g)
                "log" -> div(sub(mul(g, lnAbs(g)), g), call("ln", k(10.0)))
                "log2" -> div(sub(mul(g, lnAbs(g)), g), call("ln", k(2.0)))
                "atan" -> sub(mul(g, call("atan", g)), mul(k(0.5), call("ln", add(ONE, pw(g, 2.0)))))
                "asin" -> add(mul(g, call("asin", g)), call("sqrt", sub(ONE, pw(g, 2.0))))
                "acos" -> sub(mul(g, call("acos", g)), call("sqrt", sub(ONE, pw(g, 2.0))))
                else -> return null
            }
            note("Use the standard antiderivative of ${b.n}${if (a != 1.0) ", dividing by the inside slope ${prettyNum(a)}" else ""}.")
            return div(r, k(a))
        }
        // c^(ax+b)
        if (b is Node.Bin && b.op == BinOp.POW && !hasX(b.l)) {
            val c = constValue(b.l) ?: return null
            val (a, _) = linear(b.r) ?: return null
            if (c <= 0 || c == 1.0) return null
            return div(pw(b, e), k(a * e * Math.log(c)))
        }
        return null
    }

    // ---------------------------------------------------- partial fractions
    private fun rational(fs: List<Fac>): Node? {
        var num = listOf(1.0)
        var den = listOf(1.0)
        for (f in fs) {
            if (!isInt(f.e)) return null
            val p = toPoly(f.base, "x") ?: return null
            if (f.e > 0) num = polyMul(num, polyPow(p, f.e.toInt()))
            else den = polyMul(den, polyPow(p, -f.e.toInt()))
        }
        den = den.trimmed(); num = num.trimmed()
        if (den.size <= 1 || den.size > 13) return null
        val (q, r) = polyDivide(num, den)
        val parts = mutableListOf<Node>()
        if (q.any { it != 0.0 }) parts += polyAnti(q)
        if (r.all { abs(it) < 1e-13 }) return sumOf(parts)

        val lead = den.last()
        val roots = groupRoots(complexRoots(den.map { it / lead }))
        // Basis of partial-fraction terms.
        data class Basis(val node: Node, val eval: (Double) -> Double, val anti: () -> Node?)
        val basis = mutableListOf<Basis>()
        for (g in roots) {
            if (g.real) {
                val rr = g.re
                val lin = sub(X, k(rr))
                for (j in 1..g.mult) {
                    basis += Basis(
                        pw(lin, -j.toDouble()), { x -> (x - rr).pow(-j) },
                        { if (j == 1) lnAbs(lin) else div(pw(lin, 1.0 - j), k(1.0 - j)) },
                    )
                }
            } else {
                val p = -2 * g.re
                val qq = g.re * g.re + g.im * g.im
                val qNode = polyNode(listOf(qq, p, 1.0))
                val bb = qq - p * p / 4
                for (j in 1..g.mult) {
                    // x/Q^j = ½·Q'/Q^j − (p/2)/Q^j
                    basis += Basis(
                        mul(X, pw(qNode, -j.toDouble())), { x -> x / (x * x + p * x + qq).pow(j) },
                        {
                            val first = if (j == 1) mul(k(0.5), call("ln", qNode)) else div(pw(qNode, 1.0 - j), k(2.0 * (1 - j)))
                            val rest = qpow(1, bb, -j.toDouble())?.let { replace(it, X, add(X, k(p / 2))) }
                            rest?.let { sub(first, mul(k(p / 2), it)) }
                        },
                    )
                    basis += Basis(
                        pw(qNode, -j.toDouble()), { x -> 1 / (x * x + p * x + qq).pow(j) },
                        { qpow(1, bb, -j.toDouble())?.let { replace(it, X, add(X, k(p / 2))) } },
                    )
                }
            }
        }
        val m = basis.size
        if (m != den.size - 1) return null
        val target = { x: Double -> polyEval(r, x) / polyEval(den, x) }
        val xs = (0 until m + 2).map { 0.2137 + 0.7313 * it - 0.031 * it * it }
        val rows = xs.take(m).map { x -> basis.map { it.eval(x) } + target(x) }
        val c = gauss(rows) ?: return null
        val coef = c.map { v -> asRational(v, 5000, 1e-9)?.let { it.first.toDouble() / it.second } ?: v }
        for (x in xs.drop(m)) {
            val lhs = basis.indices.sumOf { coef[it] * basis[it].eval(x) }
            if (abs(lhs - target(x)) > 1e-7 * maxOf(1.0, abs(target(x)))) return null
        }
        val shown = basis.indices.filter { abs(coef[it]) > 1e-12 }
            .joinToString(" + ") { "${prettyNum(coef[it])}·${fmt(basis[it].node)}" }
        note("Split into partial fractions: $shown.")
        for (i in basis.indices) {
            if (abs(coef[i]) < 1e-12) continue
            parts += mul(k(coef[i]), basis[i].anti() ?: return null)
        }
        return sumOf(parts)
    }

    // ---------------------------------------------------------- trig powers
    private fun trigPowers(fs: List<Fac>, d: Int): Node? {
        var g: Node? = null
        var m = 0; var n = 0
        for (f in fs) {
            val b = f.base as? Node.Call ?: return null
            if (b.n !in setOf("sin", "cos", "tan", "sec", "csc", "cot") || b.args.size != 1 || !isInt(f.e)) return null
            if (g == null) g = b.args[0] else if (g != b.args[0]) return null
            val e = f.e.toInt()
            when (b.n) {
                "sin" -> m += e; "cos" -> n += e
                "tan" -> { m += e; n -= e }; "cot" -> { n += e; m -= e }
                "sec" -> n -= e; "csc" -> m -= e
            }
        }
        val inner = g ?: return null
        val (a, _) = linear(inner) ?: return null
        val r = sc(m, n, 0) ?: return null
        note("Rewrite the integrand as sin^$m · cos^$n and reduce the powers.")
        return div(replace(r, X, inner), k(a))
    }

    /** ∫ sin(x)^m cos(x)^n dx. */
    private fun sc(m: Int, n: Int, depth: Int): Node? {
        if (depth > 30) return null
        val s = call("sin", X); val c = call("cos", X); val t = call("tan", X)
        fun powAnti(base: Node, e: Int, sign: Double = 1.0): Node =
            if (e == -1) mul(k(sign), lnAbs(base)) else mul(k(sign / (e + 1)), pw(base, (e + 1).toDouble()))
        return when {
            m == 0 && n == 0 -> X
            m > 0 && m % 2 != 0 -> { // u = cos x
                val kk = (m - 1) / 2
                sumOf((0..kk).map { j -> powAnti(c, 2 * j + n, -binom(kk, j) * (if (j % 2 == 0) 1.0 else -1.0)) })
            }
            n > 0 && n % 2 != 0 -> { // u = sin x
                val kk = (n - 1) / 2
                sumOf((0..kk).map { j -> powAnti(s, 2 * j + m, binom(kk, j) * (if (j % 2 == 0) 1.0 else -1.0)) })
            }
            m >= 0 && n >= 0 -> { // both even: half-angle identities in cos 2x
                var poly = listOf(1.0)
                repeat(m / 2) { poly = polyMul(poly, listOf(0.5, -0.5)) }
                repeat(n / 2) { poly = polyMul(poly, listOf(0.5, 0.5)) }
                val two = mul(k(2.0), X)
                sumOf(poly.indices.filter { poly[it] != 0.0 }.map { j ->
                    val inner = sc(0, j, depth + 1) ?: return null
                    mul(k(poly[j] / 2), replace(inner, X, two))
                })
            }
            (m + n) % 2 == 0 && m + n <= -2 -> { // u = tan x
                val kk = (-(m + n) - 2) / 2
                sumOf((0..kk).map { j -> powAnti(t, m + 2 * j, binom(kk, j)) })
            }
            m == 0 && n < 0 -> secReduce(-n)
            n == 0 && m < 0 -> cscReduce(-m)
            m + n == 0 && m > 0 -> tanReduce(m)
            m + n == 0 && m < 0 -> cotReduce(-m)
            m > 0 && m % 2 == 0 -> { // sin^m = (1 − cos²)^(m/2)
                val kk = m / 2
                sumOf((0..kk).map { j ->
                    mul(k(binom(kk, j) * (if (j % 2 == 0) 1.0 else -1.0)), sc(0, n + 2 * j, depth + 1) ?: return null)
                })
            }
            n > 0 && n % 2 == 0 -> {
                val kk = n / 2
                sumOf((0..kk).map { j ->
                    mul(k(binom(kk, j) * (if (j % 2 == 0) 1.0 else -1.0)), sc(m + 2 * j, 0, depth + 1) ?: return null)
                })
            }
            else -> null
        }
    }

    private fun secReduce(p: Int): Node = when (p) {
        0 -> X
        1 -> lnAbs(add(call("sec", X), call("tan", X)))
        else -> add(
            div(mul(pw(call("sec", X), (p - 2).toDouble()), call("tan", X)), k(p - 1.0)),
            mul(k((p - 2.0) / (p - 1)), secReduce(p - 2)),
        )
    }

    private fun cscReduce(p: Int): Node = when (p) {
        0 -> X
        1 -> Node.Neg(lnAbs(add(call("csc", X), call("cot", X))))
        else -> add(
            Node.Neg(div(mul(pw(call("csc", X), (p - 2).toDouble()), call("cot", X)), k(p - 1.0))),
            mul(k((p - 2.0) / (p - 1)), cscReduce(p - 2)),
        )
    }

    private fun tanReduce(p: Int): Node = when (p) {
        0 -> X
        1 -> Node.Neg(lnAbs(call("cos", X)))
        else -> sub(div(pw(call("tan", X), p - 1.0), k(p - 1.0)), tanReduce(p - 2))
    }

    private fun cotReduce(p: Int): Node = when (p) {
        0 -> X
        1 -> lnAbs(call("sin", X))
        else -> sub(Node.Neg(div(pw(call("cot", X), p - 1.0), k(p - 1.0))), cotReduce(p - 2))
    }

    // -------------------------------------------------- quadratic radicals
    /**
     * ∫ (εx² + b)^r dx in x, for half-integer r, or integer r with ε = 1 and
     * b > 0. These are the forms trigonometric substitution produces.
     */
    fun qpow(eps: Int, b: Double, r: Double): Node? {
        val q = add(mul(k(eps.toDouble()), pw(X, 2.0)), k(b))
        fun go(rr: Double, depth: Int): Node? {
            if (depth > 40) return null
            val half = !isInt(rr)
            if (half && rr == -0.5) {
                return if (eps < 0) { if (b <= 0) null else call("asin", div(X, k(sqrt(b)))) }
                else lnAbs(add(X, call("sqrt", q)))
            }
            if (!half) {
                if (eps < 0 || b <= 0) return null
                if (rr == 0.0) return X
                if (rr == -1.0) return div(call("atan", div(X, k(sqrt(b)))), k(sqrt(b)))
            }
            return if (rr > (if (half) -0.5 else 0.0)) {
                val lower = go(rr - 1, depth + 1) ?: return null
                div(add(mul(X, pw(q, rr)), mul(k(2 * rr * b), lower)), k(2 * rr + 1))
            } else {
                val upper = go(rr + 1, depth + 1) ?: return null
                div(sub(mul(k(2 * rr + 3), upper), mul(X, pw(q, rr + 1))), k(2 * (rr + 1) * b))
            }
        }
        return go(r, 0)
    }

    private fun quadRadical(fs: List<Fac>, d: Int): Node? {
        val qi = fs.indexOfFirst { f ->
            !isInt(f.e) && isInt(2 * f.e) && toPoly(f.base, "x")?.trimmed()?.size == 3
        }
        if (qi < 0) return null
        val rad = fs[qi]
        val qp = toPoly(rad.base, "x")!!.trimmed()
        val (c0, c1, c2) = Triple(qp[0], qp[1], qp[2])
        var poly = listOf(1.0)
        var xPow = 0
        for ((i, f) in fs.withIndex()) {
            if (i == qi) continue
            if (f.base == X && f.e < 0 && isInt(f.e)) { xPow += f.e.toInt(); continue }
            poly = polyMul(poly, polyOf(f) ?: return null)
        }
        val h = c1 / (2 * c2)
        val eps = if (c2 > 0) 1 else -1
        val s = abs(c2)
        val bq = (c0 - c1 * c1 / (4 * c2)) / s
        val p = rad.e
        val scale = s.pow(p)
        val q = add(mul(k(eps.toDouble()), pw(X, 2.0)), k(bq))
        note("Complete the square: the radical is ${prettyNum(scale)}·(${fmt(q)})^${prettyNum(p)} in t = x ${if (h >= 0) "+" else "−"} ${prettyNum(abs(h))}.")

        if (xPow < 0) {
            if (abs(h) > 1e-14 || poly.trimmed().size != 1 || (bq <= 0 && eps < 0)) return null
            val c = poly[0]
            // ∫ dx/(x√q): a log form when b > 0, an arcsecant form for √(x² − a²).
            val inv1 = if (bq > 0) mul(k(-1 / sqrt(bq)), lnAbs(div(add(k(sqrt(bq)), call("sqrt", q)), X)))
                else div(call("acos", div(k(sqrt(-bq)), call("abs", X))), k(sqrt(-bq)))
            val r: Node = when {
                xPow == -1 && p == -0.5 -> inv1
                xPow == -2 && p == -0.5 -> Node.Neg(div(call("sqrt", q), mul(k(bq), X)))
                xPow == -1 && p == 0.5 -> add(call("sqrt", q), mul(k(bq), inv1))
                xPow == -2 && p == 0.5 ->
                    add(Node.Neg(div(call("sqrt", q), X)), mul(k(eps.toDouble()), qpow(eps, bq, -0.5) ?: return null))
                else -> return null
            }
            note("Use the trigonometric-substitution form for x^$xPow times the radical.")
            return mul(k(c * scale), r)
        }

        val pt = shiftPoly(poly, h)
        val parts = mutableListOf<Node>()
        for (i in pt.indices) {
            val di = pt[i]
            if (abs(di) < 1e-14) continue
            val mm = i / 2
            for (j in 0..mm) {
                // (t²)^mm = (ε(q − b))^mm
                val cj = di * eps.toDouble().pow(mm) * binom(mm, j) * (-bq).pow(mm - j)
                if (cj == 0.0) continue
                val ex = j + p
                parts += if (i % 2 == 1) {
                    mul(k(cj / (2 * eps * (ex + 1))), pw(q, ex + 1))
                } else {
                    mul(k(cj), qpow(eps, bq, ex) ?: return null)
                }
            }
        }
        return mul(k(scale), replace(sumOf(parts), X, add(X, k(h))))
    }

    // ---------------------------------------------------- e^(ax)·sin(bx)
    private fun expTrig(fs: List<Fac>): Node? {
        if (fs.size != 2 || fs.any { it.e != 1.0 }) return null
        fun expArg(n: Node): Node? = when {
            n is Node.Call && n.n == "exp" -> n.args[0]
            n is Node.Bin && n.op == BinOp.POW && n.l == Node.Var("e") -> n.r
            else -> null
        }
        val (ef, tf) = if (expArg(fs[0].base) != null) fs[0] to fs[1] else fs[1] to fs[0]
        val l1 = expArg(ef.base) ?: return null
        val trig = tf.base as? Node.Call ?: return null
        if (trig.n !in setOf("sin", "cos")) return null
        val (a, _) = linear(l1) ?: return null
        val (b, _) = linear(trig.args[0]) ?: return null
        val sn = call("sin", trig.args[0]); val cs = call("cos", trig.args[0])
        val inner = if (trig.n == "sin") sub(mul(k(a), sn), mul(k(b), cs)) else add(mul(k(a), cs), mul(k(b), sn))
        note("Integrate by parts twice; the original integral reappears, so solve for it.")
        return div(mul(ef.base, inner), k(a * a + b * b))
    }

    // ------------------------------------------------------- substitution
    private fun candidates(n: Node, out: MutableList<Node>) {
        fun addC(c: Node) { val s = simplify(c); if (hasX(s) && s != X && linear(s) == null && s !in out) out += s }
        when (n) {
            is Node.Call -> { addC(n); n.args.forEach { addC(it); candidates(it, out) } }
            is Node.Bin -> {
                if (n.op == BinOp.POW) { addC(n.l); if (hasX(n.r)) { addC(n.r); addC(n) } }
                if (n.op == BinOp.DIV) addC(n.r)
                candidates(n.l, out); candidates(n.r, out)
            }
            is Node.Neg -> candidates(n.a, out)
            else -> {}
        }
    }

    private fun usub(n: Node, d: Int): Node? {
        val cands = mutableListOf<Node>()
        candidates(n, cands)
        for (g in cands.sortedByDescending(::size).take(10)) {
            val t = replace(n, g, U)
            if (t == n) continue
            val gp = derivative(g)
            val xs = listOf(0.31, 0.77, 1.43, 2.11, 0.53, 1.87, 2.9, 3.7, -0.6, -1.3).filter { x ->
                try {
                    val gv = evalNode(g, mapOf("x" to x)); val dv = evalNode(gp, mapOf("x" to x))
                    gv.isFinite() && dv.isFinite() && abs(dv) > 1e-9
                } catch (e: MathError) { false }
            }
            if (xs.size < 4) continue
            val ratio = div(t, gp)
            fun r(u: Double, x: Double): Double? = try {
                evalNode(ratio, mapOf("x" to x, "u#" to u)).takeIf { it.isFinite() }
            } catch (e: MathError) { null }
            var ok = true
            var tested = 0
            for (x0 in xs.take(3)) {
                val u = evalNode(g, mapOf("x" to x0))
                val vals = xs.mapNotNull { r(u, it) }
                if (vals.size < 3) { ok = false; break }
                val ref = vals.first()
                if (vals.any { abs(it - ref) > 1e-9 * maxOf(1.0, abs(ref)) }) { ok = false; break }
                tested++
            }
            if (!ok || tested < 3) continue
            val h = simplify(replace(replace(ratio, X, k(xs.first())), U, X))
            if (hasX(h) && size(h) > 3 * size(n) + 10) continue
            val hInt = integ(h, d + 1) ?: continue
            note("Substitute u = ${fmt(g)}, so du = ${fmt(gp)} dx.")
            return replace(hInt, X, g)
        }
        return null
    }

    /**
     * Substitution through an inverse: u = √(ax+b), e^(ax+b), ln(ax+b) or
     * (ax+b)^(1/n), writing x and dx in terms of u.
     */
    private fun inverseSub(n: Node, d: Int): Node? {
        val cands = mutableListOf<Node>()
        candidates(n, cands)
        for (g in cands) {
            val (xOfU, dxdu) = when {
                g is Node.Call && g.n == "sqrt" -> linear(g.args[0])?.let { (a, b) ->
                    div(sub(pw(U, 2.0), k(b)), k(a)) to div(mul(k(2.0), U), k(a)) }
                g is Node.Call && g.n == "exp" -> linear(g.args[0])?.let { (a, b) ->
                    div(sub(call("ln", U), k(b)), k(a)) to div(ONE, mul(k(a), U)) }
                g is Node.Bin && g.op == BinOp.POW && g.l == Node.Var("e") -> linear(g.r)?.let { (a, b) ->
                    div(sub(call("ln", U), k(b)), k(a)) to div(ONE, mul(k(a), U)) }
                g is Node.Call && g.n == "ln" -> linear(g.args[0])?.let { (a, b) ->
                    div(sub(call("exp", U), k(b)), k(a)) to div(call("exp", U), k(a)) }
                g is Node.Bin && g.op == BinOp.POW && constValue(g.r)?.let { r -> r > 0 && r < 1 && isInt(1 / r) } == true ->
                    linear(g.l)?.let { (a, b) ->
                        val m = Math.rint(1 / constValue(g.r)!!)
                        div(sub(pw(U, m), k(b)), k(a)) to div(mul(k(m), pw(U, m - 1)), k(a)) }
                else -> null
            } ?: continue
            val replaced = replace(n, g, U)
            val inU = mul(replace(replaced, X, xOfU), dxdu)
            val h = tidyInverse(simplify(replace(inU, U, X)))
            if (size(h) > 4 * size(n) + 20) continue
            val hInt = integ(h, d + 2) ?: continue
            note("Substitute u = ${fmt(g)}, so x = ${fmt(replace(xOfU, U, Node.Var("u")))} and dx = ${fmt(replace(dxdu, U, Node.Var("u")))} du.")
            return replace(hInt, X, g)
        }
        return null
    }

    /** Undo inverse pairs created by [inverseSub]; valid where u lies in the substitution's range. */
    private fun tidyInverse(n: Node): Node {
        val t = when (n) {
            is Node.Num, is Node.Var -> n
            is Node.Neg -> Node.Neg(tidyInverse(n.a))
            is Node.Bin -> Node.Bin(n.op, tidyInverse(n.l), tidyInverse(n.r))
            is Node.Call -> Node.Call(n.n, n.args.map(::tidyInverse))
        }
        return simplify(when {
            t is Node.Call && t.n == "sqrt" && t.args[0].let { it is Node.Bin && it.op == BinOp.POW && it.r == Node.Num(2.0) } ->
                (t.args[0] as Node.Bin).l
            t is Node.Call && t.n == "ln" && t.args[0].let { it is Node.Call && it.n == "exp" } -> (t.args[0] as Node.Call).args[0]
            t is Node.Call && t.n == "exp" && t.args[0].let { it is Node.Call && it.n == "ln" } -> (t.args[0] as Node.Call).args[0]
            t is Node.Call && t.n == "exp" && t.args[0].let { it is Node.Bin && it.op == BinOp.MUL && (it.l is Node.Num && it.r.let { r -> r is Node.Call && r.n == "ln" }) } -> {
                val m = t.args[0] as Node.Bin
                pw((m.r as Node.Call).args[0], (m.l as Node.Num).v)
            }
            t is Node.Call && t.n == "exp" && t.args[0].let { it is Node.Bin && it.op == BinOp.DIV && it.r is Node.Num && it.l.let { l -> l is Node.Call && l.n == "ln" } } -> {
                val m = t.args[0] as Node.Bin
                pw((m.l as Node.Call).args[0], 1 / (m.r as Node.Num).v)
            }
            t is Node.Bin && t.op == BinOp.POW && t.l == Node.Var("e") && t.r.let { it is Node.Call && it.n == "ln" } ->
                (t.r as Node.Call).args[0]
            t is Node.Bin && t.op == BinOp.POW && t.l.let { it is Node.Bin && it.op == BinOp.POW } -> {
                val inner = t.l as Node.Bin
                val e1 = constValue(inner.r); val e2 = constValue(t.r)
                if (e1 != null && e2 != null && abs(e1 * e2 - 1) < 1e-12) inner.l else t
            }
            else -> t
        })
    }

    // ---------------------------------------------------------- by parts
    private fun byParts(fs: List<Fac>, d: Int): Node? {
        if (d > 9) return null
        val logLike = fs.indexOfFirst { f ->
            val b = f.base
            b is Node.Call && b.n in setOf("ln", "log", "log2", "atan", "asin", "acos") && isInt(f.e) && f.e > 0
        }
        if (logLike >= 0) {
            val uNode = pw(fs[logLike].base, fs[logLike].e)
            val dv = rebuild(fs.filterIndexed { i, _ -> i != logLike })
            val v = integ(dv, d + 1) ?: return null
            val du = derivative(uNode)
            val rest = integ(mul(v, du), d + 1) ?: return null
            note("Integrate by parts with u = ${fmt(uNode)} and dv = ${fmt(dv)} dx.")
            return sub(mul(uNode, v), rest)
        }
        val polyIdx = fs.indices.filter { polyOf(fs[it]) != null }
        if (polyIdx.isEmpty() || polyIdx.size == fs.size) return null
        var p = listOf(1.0)
        polyIdx.forEach { p = polyMul(p, polyOf(fs[it])!!) }
        p = p.trimmed()
        val rest = rebuild(fs.filterIndexed { i, _ -> i !in polyIdx })
        integ(rest, d + 1)?.let { v ->
            val dp = polyNode(polyDeriv(p))
            val inner = integ(mul(dp, v), d + 1) ?: return null
            note("Integrate by parts with u = ${fmtPoly(p)} and dv = ${fmt(rest)} dx; the polynomial loses a degree each time.")
            return sub(mul(polyNode(p), v), inner)
        }
        // x^m·R where only x^j·R integrates directly, as in x³·exp(x²).
        if (p.dropLast(1).all { it == 0.0 } && p.size >= 3) {
            val mDeg = p.size - 1
            for (j in 1 until mDeg) {
                val dv = mul(pw(X, j.toDouble()), rest)
                val v = integ(dv, d + 1) ?: continue
                val uNode = mul(k(p.last()), pw(X, (mDeg - j).toDouble()))
                val inner = integ(mul(derivative(uNode), v), d + 1) ?: continue
                note("Integrate by parts with u = ${fmt(uNode)} and dv = ${fmt(dv)} dx.")
                return sub(mul(uNode, v), inner)
            }
        }
        return null
    }

    // ---------------------------------------------------------- expansion
    private fun expand(n: Node): Node? {
        fun terms(t: Node): List<Node>? { return when {
            t is Node.Bin && t.op == BinOp.ADD -> (terms(t.l) ?: return null) + (terms(t.r) ?: return null)
            t is Node.Bin && t.op == BinOp.SUB -> (terms(t.l) ?: return null) + (terms(t.r) ?: return null).map { Node.Neg(it) }
            t is Node.Neg -> terms(t.a)?.map { Node.Neg(it) }
            t is Node.Bin && t.op == BinOp.MUL -> {
                val a = terms(t.l) ?: return null; val b = terms(t.r) ?: return null
                if (a.size * b.size > 60) null else a.flatMap { x -> b.map { y -> mul(x, y) } }
            }
            t is Node.Bin && t.op == BinOp.DIV -> terms(t.l)?.map { div(it, t.r) }
            t is Node.Bin && t.op == BinOp.POW && constValue(t.r)?.let { it in 2.0..5.0 && isInt(it) } == true -> {
                val base = terms(t.l) ?: return null
                var acc = listOf<Node>(ONE)
                repeat(constValue(t.r)!!.toInt()) { acc = acc.flatMap { x -> base.map { y -> mul(x, y) } } }
                if (acc.size > 60) null else acc
            }
            else -> listOf(t)
        } }
        val ts = terms(n) ?: return null
        if (ts.size < 2) return null
        return sumOf(ts.map(::simplify))
    }
}

private fun polyDivide(num: List<Double>, den: List<Double>): Pair<List<Double>, List<Double>> {
    val r = num.toMutableList()
    val dDeg = den.size - 1
    if (r.size - 1 < dDeg) return listOf(0.0) to num
    val q = MutableList(r.size - dDeg) { 0.0 }
    for (i in r.size - 1 downTo dDeg) {
        val c = r[i] / den[dDeg]
        q[i - dDeg] = c
        for (j in 0..dDeg) r[i - dDeg + j] -= c * den[j]
    }
    return q to r.take(dDeg).ifEmpty { listOf(0.0) }
}

private fun gauss(rows: List<List<Double>>): List<Double>? {
    val m = rows.size
    val a = rows.map { it.toMutableList() }.toMutableList()
    for (col in 0 until m) {
        val piv = (col until m).maxByOrNull { abs(a[it][col]) } ?: return null
        if (abs(a[piv][col]) < 1e-14) return null
        val tmp = a[col]; a[col] = a[piv]; a[piv] = tmp
        for (r in 0 until m) {
            if (r == col) continue
            val f = a[r][col] / a[col][col]
            for (c in col..m) a[r][c] -= f * a[col][c]
        }
    }
    return (0 until m).map { a[it][m] / a[it][it] }
}

/** Every complex root of a monic polynomial (lowest power first), by Durand–Kerner. */
private fun complexRoots(p: List<Double>): List<Pair<Double, Double>> {
    val n = p.size - 1
    var zr = DoubleArray(n) { Math.cos(2 * Math.PI * it / n + 0.4) * (1.0 + 0.1 * it) }
    var zi = DoubleArray(n) { Math.sin(2 * Math.PI * it / n + 0.4) * (1.0 + 0.1 * it) }
    repeat(2000) {
        var moved = 0.0
        for (i in 0 until n) {
            // p(z)
            var vr = 1.0; var vi = 0.0
            for (c in n - 1 downTo 0) {
                val nr = vr * zr[i] - vi * zi[i] + p[c]
                vi = vr * zi[i] + vi * zr[i]; vr = nr
            }
            var dr = 1.0; var di = 0.0
            for (j in 0 until n) if (j != i) {
                val ar = zr[i] - zr[j]; val ai = zi[i] - zi[j]
                val nr = dr * ar - di * ai; di = dr * ai + di * ar; dr = nr
            }
            val den = dr * dr + di * di
            if (den == 0.0) { zr[i] += 1e-6; continue }
            val qr = (vr * dr + vi * di) / den
            val qi = (vi * dr - vr * di) / den
            zr[i] -= qr; zi[i] -= qi
            moved = maxOf(moved, abs(qr) + abs(qi))
        }
        if (moved < 1e-15) return (0 until n).map { zr[it] to zi[it] }
    }
    return (0 until n).map { zr[it] to zi[it] }
}

private data class RootGroup(val re: Double, val im: Double, val mult: Int, val real: Boolean)

private fun snap(v: Double): Double =
    if (abs(v) < 1e-7) 0.0 else asRational(v, 1000, 1e-7)?.let { it.first.toDouble() / it.second } ?: v

/** Clusters repeated roots and pairs conjugates; keeps one of each complex pair. */
private fun groupRoots(rs: List<Pair<Double, Double>>): List<RootGroup> {
    val left = rs.toMutableList()
    val out = mutableListOf<RootGroup>()
    while (left.isNotEmpty()) {
        val (r0, i0) = left.removeAt(0)
        val tol = 1e-4 * maxOf(1.0, abs(r0) + abs(i0))
        val same = left.filter { abs(it.first - r0) < tol && abs(it.second - i0) < tol }
        left.removeAll(same)
        val all = same + (r0 to i0)
        val re = all.sumOf { it.first } / all.size
        val im = all.sumOf { it.second } / all.size
        if (abs(im) < 1e-6 * maxOf(1.0, abs(re))) {
            out += RootGroup(snap(re), 0.0, all.size, true)
        } else {
            val conj = left.filter { abs(it.first - re) < tol && abs(it.second + im) < tol }
            left.removeAll(conj)
            out += RootGroup(snap(re), snap(abs(im) * abs(im)).let { sqrt(it) }, all.size, false)
        }
    }
    return out
}

/** F(e^x) with ln(e^x) folded to x, for limits of slowly varying logs at infinity. */
internal fun logStretched(n: Node): Node {
    fun go(t: Node): Node = when (t) {
        is Node.Var -> if (t.n == "x") call("exp", X) else t
        is Node.Num -> t
        is Node.Neg -> Node.Neg(go(t.a))
        is Node.Bin -> Node.Bin(t.op, go(t.l), go(t.r))
        is Node.Call -> if (t.n == "ln" && t.args[0] == X) X
            else if (t.n == "ln" && t.args[0].let { it is Node.Call && it.n == "abs" && it.args[0] == X }) X
            else Node.Call(t.n, t.args.map(::go))
    }
    return simplify(go(n))
}

/** Makes a formatted antiderivative read naturally while staying parseable. */
fun tidyAnswer(s0: String): String {
    var s = s0
    repeat(3) {
        s = s.replace("+ -", "- ").replace("- -", "+ ").replace("(-(", "(−(")
    }
    s = s.replace("(−(", "(-(")
    // Fractional coefficients glued to a variable read as 1/(3x); bracket them.
    s = Regex("(?<![\\w.)^/])(\\d+/\\d+)(?=[a-zA-Zπ(√|])").replace(s) { "(${it.value})" }
    // abs(...) as bars
    while (true) {
        val i = s.indexOf("abs(")
        if (i < 0) break
        var depth = 0; var j = i + 3
        while (j < s.length) {
            if (s[j] == '(') depth++
            if (s[j] == ')') { depth--; if (depth == 0) break }
            j++
        }
        if (j >= s.length) break
        s = s.substring(0, i) + "|" + s.substring(i + 4, j) + "|" + s.substring(j + 1)
    }
    return s
}

/** ln(e^a) and ln|e^a| become a. */
private fun foldLogs(t: Node): Node {
    val n = when (t) {
        is Node.Num, is Node.Var -> t
        is Node.Neg -> Node.Neg(foldLogs(t.a))
        is Node.Bin -> Node.Bin(t.op, foldLogs(t.l), foldLogs(t.r))
        is Node.Call -> Node.Call(t.n, t.args.map(::foldLogs))
    }
    if (n is Node.Call && n.n == "ln") {
        val a = n.args[0].let { if (it is Node.Call && it.n == "abs") it.args[0] else it }
        if (a is Node.Call && a.n == "exp") return a.args[0]
    }
    return n
}

/** Result of a successful symbolic integration. */
data class Antiderivative(val node: Node, val notes: List<String>)

/** Antiderivative of [n] in x, verified numerically, or null. */
fun integrateNode(n: Node): Antiderivative? {
    val ig = Integrator()
    val f = try { ig.integ(n, 0) } catch (e: MathError) { null } catch (e: StackOverflowError) { null } ?: return null
    val result = try { simplify(foldLogs(f)) } catch (e: MathError) { return null }
    // Check F' = f at sample points, independent of the rules used.
    val shown = try { parse(fmt(result)) } catch (e: MathError) { result }
    var checked = 0
    for (x in listOf(0.37, 0.81, 1.29, 1.77, 2.43, -0.43, -1.21, 3.3, 0.13, -2.6)) {
        val fx = try { evalNode(n, mapOf("x" to x)) } catch (e: MathError) { continue }
        if (!fx.isFinite()) continue
        val g = { y: Double -> evalNode(shown, mapOf("x" to y)) }
        val h = 1e-5 * maxOf(1.0, abs(x))
        val num = try { (-g(x + 2 * h) + 8 * g(x + h) - 8 * g(x - h) + g(x - 2 * h)) / (12 * h) } catch (e: MathError) { continue }
        if (!num.isFinite()) continue
        if (abs(num - fx) > 1e-5 * maxOf(1.0, abs(fx))) return null
        checked++
    }
    if (checked < 3) return null
    return Antiderivative(shown, ig.notes)
}
