package com.fennarith.solver.engine

import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.abs

private fun nodeAdd(a: Node, b: Node) = simplify(Node.Bin(BinOp.ADD, a, b))
private fun nodeSub(a: Node, b: Node) = simplify(Node.Bin(BinOp.SUB, a, b))
private fun nodeMul(a: Node, b: Node) = simplify(Node.Bin(BinOp.MUL, a, b))
private fun nodeDiv(a: Node, b: Node) = simplify(Node.Bin(BinOp.DIV, a, b))
private fun nodeNeg(a: Node) = simplify(Node.Neg(a))

/** Numerator and denominator after putting [n] over a common denominator. */
private fun fracParts(n: Node): Pair<Node, Node> = when {
    n is Node.Neg -> fracParts(n.a).let { nodeNeg(it.first) to it.second }

    n is Node.Bin && n.op == BinOp.DIV -> {
        val (ln, ld) = fracParts(n.l)
        val (rn, rd) = fracParts(n.r)
        nodeMul(ln, rd) to nodeMul(ld, rn)
    }

    n is Node.Bin && (n.op == BinOp.ADD || n.op == BinOp.SUB) -> {
        val (ln, ld) = fracParts(n.l)
        val (rn, rd) = fracParts(n.r)
        val den = nodeMul(ld, rd)
        val cross = if (n.op == BinOp.ADD) nodeAdd(nodeMul(ln, rd), nodeMul(rn, ld))
        else nodeSub(nodeMul(ln, rd), nodeMul(rn, ld))
        cross to den
    }

    n is Node.Bin && n.op == BinOp.MUL -> {
        val (ln, ld) = fracParts(n.l)
        val (rn, rd) = fracParts(n.r)
        nodeMul(ln, rn) to nodeMul(ld, rd)
    }

    n is Node.Bin && n.op == BinOp.POW && n.r is Node.Num && (n.r as Node.Num).v >= 0 && (n.r as Node.Num).v <= 6 &&
        nearInt((n.r as Node.Num).v) -> {
        val e = Math.round((n.r as Node.Num).v).toInt()
        val (bn, bd) = fracParts(n.l)
        var num: Node = ONE
        var den: Node = ONE
        repeat(e) { num = nodeMul(num, bn); den = nodeMul(den, bd) }
        num to den
    }

    else -> n to ONE
}

/** True when the only variable present is x (constants aside). */
private fun onlyX(n: Node): Boolean = varsOf(n).all { it == "x" }

// ---------------------------------------------------------------------------

/** Solves one equation in x and explains each step. */
fun solveEquation(src: String, angle: Angle = Angle.RAD): Work {
    val sides = src.split("=")
    if (sides.size != 2 || sides[0].isBlank() || sides[1].isBlank()) {
        fail("Write one equation with a single = sign, like 2x + 3 = 11.")
    }
    val shown = src.trim().replace(Regex("\\s+"), " ")
    val left = parse(sides[0])
    val right = parse(sides[1])
    solveTrigEquation(left, right, angle)?.let { return it }
    solveTrigEquation(right, left, angle)?.let { return it }
    val original = Node.Bin(BinOp.SUB, left, right)
    val diff = simplify(original)
    val denominators = equationDenominators(original).distinct()
    if (onlyX(original) && denominators.any { varsOf(it).isEmpty() && !validDenominator(it, 0.0) }) {
        return Work("No solution", listOf("An original denominator is undefined or zero."), "No solution")
    }
    fun checked(work: Work): Work = checkEquationDomain(work, denominators, original)

    val poly = toPoly(diff, "x")
    if (poly != null) return withGraph(checked(solvePoly(poly, shown)), shown, diff)

    // Clear denominators and try again.
    val (clearedNum, clearedDen) = fracParts(diff)
    val cleared = simplify(clearedNum)
    val clearedPoly = toPoly(cleared, "x")
    if (clearedPoly != null) {
        val work = solvePoly(clearedPoly, shown)
        val lines = work.lines.toMutableList()
        lines.add(1, "Both sides go over a common denominator, ${fmt(clearedDen)}. A fraction is zero only when its top is zero, so solve the numerator and then check the answer doesn't make the bottom zero.")
        return withGraph(checked(work.copy(lines = lines)), shown, diff)
    }

    // Letters other than x: solve symbolically when it is linear or quadratic in x.
    val symbolic = toSPoly(cleared, "x")
    if (symbolic != null && !onlyX(diff)) {
        solveSymbolic(symbolic, shown)?.let { return it }
    }

    return withGraph(numericSolve(original, shown, angle), shown, diff)
}

private fun withGraph(work: Work, shown: String, diff: Node): Work {
    if (work.plots != null || !onlyX(diff)) return work
    if (work.result.startsWith("All real x") || work.result.startsWith("No solution")) return work
    val sides = shown.split("=")
    if (sides.size != 2) return work
    return work.copy(
        plots = Plots(listOf("(${sides[0]})-(${sides[1]})"), "x", "Y", Plots.Frame.ROOTS)
    )
}

private fun equationDenominators(n: Node): List<Node> = when (n) {
    is Node.Bin -> equationDenominators(n.l) + equationDenominators(n.r) + when {
        n.op == BinOp.DIV -> listOf(n.r)
        n.op == BinOp.POW && (simplify(n.r) as? Node.Num)?.v?.let { it < 0 } == true -> listOf(n.l)
        else -> emptyList()
    }
    is Node.Call -> n.args.flatMap(::equationDenominators)
    is Node.Neg -> equationDenominators(n.a)
    else -> emptyList()
}

private fun validDenominator(n: Node, x: Double): Boolean = try {
    val value = evalNode(n, mapOf("x" to x))
    value.isFinite() && value != 0.0
} catch (e: MathError) { false }

private fun checkEquationDomain(work: Work, denominators: List<Node>, original: Node): Work {
    if (denominators.isEmpty() || !onlyX(original)) return work
    if (work.result == "All real x") {
        val conditions = denominators.filter { varsOf(it).isNotEmpty() }
            .joinToString(" and ") { "${fmt(it)} ≠ 0" }
        if (conditions.isEmpty()) return work
        return work.copy(
            lines = work.lines.dropLast(1) + "The remaining equality holds wherever the original denominators are defined and nonzero.",
            result = "All real x where $conditions",
        )
    }
    if (work.result.contains("i")) return work
    val roots = statedRoots(work.result)
    if (roots.isEmpty()) return work
    val good = roots.filter { r ->
        try {
            val y = evalNode(original, mapOf("x" to r), Angle.RAD)
            y.isFinite() && denominators.all { validDenominator(it, r) }
        } catch (e: MathError) { false }
    }
    if (good.size == roots.size) return work
    if (good.isEmpty()) {
        return work.copy(
            title = "No solution",
            lines = work.lines + "Every candidate made a denominator zero, so none of them is a real solution.",
            result = "No solution. A candidate made a denominator zero.",
        )
    }
    return work.copy(
        lines = work.lines + "One candidate made a denominator zero, so it is extraneous and gets dropped.",
        result = good.joinToString("   or   ") { "x = ${exactFraction(it)}" },
    )
}

private val ROOT_RE = Regex("x = (-?\\d+/\\d+|-?\\d+(?:\\.\\d+)?(?:e-?\\d+)?)")

private fun statedRoots(result: String): List<Double> =
    ROOT_RE.findAll(result).mapNotNull { m ->
        val s = m.groupValues[1]
        if (s.contains('/')) {
            val parts = s.split("/")
            parts[0].toDoubleOrNull()?.let { a -> parts[1].toDoubleOrNull()?.let { b -> a / b } }
        } else s.toDoubleOrNull()
    }.toList()

// ---------------------------------------------------------------------------

private fun solvePoly(poly: Poly, src: String): Work {
    if (poly.any { !it.isFinite() }) fail("A polynomial coefficient exceeds numeric range.")
    val deg = poly.size - 1
    val lines = mutableListOf(
        "Start with $src.",
        "Move every term to one side so the other side is 0.",
        "That leaves ${fmtPoly(poly)} = 0.",
    )
    return when {
        deg == 0 -> {
            val identity = poly[0] == 0.0
            Work(
                title = if (identity) "True for every x" else "No solution",
                lines = lines + if (identity)
                    "The x terms cancelled and both sides really are equal, so any x works."
                else
                    "The x terms cancelled and what is left is false, so no x can work.",
                result = if (identity) "All real x" else "No solution",
            )
        }
        deg == 1 -> solveLinear(poly, lines)
        deg == 2 -> solveQuadratic(poly, lines)
        else -> solveHigher(poly, lines)
    }
}

private fun solveLinear(poly: Poly, lines: MutableList<String>): Work {
    val b = poly[1]
    val c = poly[0]
    val x = -c / b
    val shown = exactFraction(x)
    val coeff = prettyNum(b, snapTiny = false)
    val rhs = prettyNum(-c, snapTiny = false)
    val coeffText = if (coeff.contains('/')) "($coeff)" else coeff
    lines += "Collect the x terms and the plain numbers: ${coeffText}x = $rhs."
    lines += "Divide both sides by $coeffText."
    val ratio = "$rhs/$coeff"
    lines += if (!coeff.contains('/') && !coeff.contains('.') && !rhs.contains('/') && !rhs.contains('.') &&
        ratio != shown && !ratio.endsWith("/1")
    ) "x = $ratio = $shown." else "x = $shown."
    return Work("Linear equation", lines, "x = $shown")
}

private fun solveQuadratic(poly: Poly, lines: MutableList<String>): Work {
    val c = poly.getOrElse(0) { 0.0 }
    val b = poly.getOrElse(1) { 0.0 }
    val a = poly.getOrElse(2) { 0.0 }
    val decimalA = BigDecimal.valueOf(a)
    val decimalB = BigDecimal.valueOf(b)
    val decimalC = BigDecimal.valueOf(c)
    val context = MathContext.DECIMAL128
    val two = BigDecimal.valueOf(2)
    val twoA = two * decimalA
    val discriminant = decimalB.pow(2) - BigDecimal.valueOf(4) * decimalA * decimalC
    val rootDisc = sqrtDecimal(discriminant.abs())
    fun quotient(n: BigDecimal, d: BigDecimal): Double = n.divide(d, context).toDouble().also {
        if (!it.isFinite()) fail("A root exceeds numeric range.")
    }
    lines += "This is degree 2, so use the quadratic formula."
    lines += "a = ${exactFraction(a)}, b = ${exactFraction(b)}, c = ${exactFraction(c)}."
    lines += "x = (−b ± √(b² − 4ac)) / (2a)"
    lines += "The sign of b² − 4ac tells you how many real roots there are."

    if (discriminant.signum() > 0) {
        lines += "Compute the larger-magnitude root first, then use the product of the roots, c/a, to avoid cancellation."
        val signedRoot = if (b < 0) -rootDisc else rootDisc
        val q = (decimalB + signedRoot).negate().divide(two)
        val x1 = quotient(q, decimalA)
        val x2 = quotient(decimalC, q)
        val lo = minOf(x1, x2)
        val hi = maxOf(x1, x2)
        return Work(
            "Quadratic equation", lines,
            "x = ${exactFraction(lo)} or x = ${exactFraction(hi)}",
        )
    }
    if (discriminant.signum() == 0) {
        val x = quotient(-decimalB, twoA)
        lines += "The discriminant is 0, so the parabola just touches the axis: one repeated root."
        return Work("Quadratic equation", lines, "x = ${exactFraction(x)}")
    }
    val re = quotient(-decimalB, twoA)
    val im = quotient(rootDisc, twoA.abs())
    lines += "The discriminant is negative, so the parabola never crosses the x-axis."
    lines += "The two roots are a conjugate pair: −b/(2a) ± √(−D)/(2a)·i."
    return Work(
        "Quadratic equation", lines,
        "x = ${exactFraction(re)} + ${exactFraction(im)}i    or    x = ${exactFraction(re)} − ${exactFraction(im)}i",
    )
}

/** Nudges a root onto the exact value when the polynomial confirms it. */
private fun polish(x: Double, p: Poly): Double {
    val r = Math.rint(x)
    if (abs(x - r) < 1e-9 && abs(polyEval(p, r)) <= abs(polyEval(p, x)) + 1e-12) return r
    val q = asRational(x, 512L, 1e-10) ?: return x
    val exact = q.first.toDouble() / q.second.toDouble()
    return if (abs(polyEval(p, exact)) <= abs(polyEval(p, x)) + 1e-12) exact else x
}

private fun solveHigher(poly: Poly, lines: MutableList<String>): Work {
    lines += "Degree ${poly.size - 1} is past the quadratic formula, so look for rational roots first, then numeric ones."
    var rest = poly.trimmed()
    val roots = mutableListOf<Double>()

    while (rest.size > 1 && rest[0] == 0.0) {
        roots += 0.0
        rest = rest.drop(1).trimmed()
        lines += "There is no constant term, so x = 0 is a root. Divide that factor out."
    }

    var guard = 0
    while (rest.size > 3 && guard++ < 24) {
        val hit = rationalCandidates(rest).firstOrNull { abs(polyEval(rest, it)) < 1e-9 } ?: break
        roots += hit
        rest = synthetic(rest, hit)
        val factor = if (hit < 0) "(x + ${prettyNum(-hit)})" else "(x − ${prettyNum(hit)})"
        lines += "x = ${prettyNum(hit)} makes the polynomial 0, so $factor divides out. What's left is ${fmtPoly(rest)}."
    }

    when {
        rest.size == 2 -> {
            val x = -rest[0] / rest[1]
            roots += x
            lines += "The last factor is linear, giving x = ${prettyNum(x)}."
        }
        rest.size == 3 -> {
            val a = rest[2]; val b = rest[1]; val c = rest[0]
            val d = b * b - 4 * a * c
            if (d >= -1e-10) {
                val s = Math.sqrt(maxOf(0.0, d))
                roots += (-b + s) / (2 * a)
                roots += (-b - s) / (2 * a)
                lines += "The leftover quadratic ${fmtPoly(rest)} has discriminant ${prettyNum(d)}, so the quadratic formula finishes it."
            } else {
                lines += "The leftover quadratic ${fmtPoly(rest)} has a negative discriminant, so its two roots are complex, not real."
            }
        }
        rest.size > 3 -> {
            val more = scanRoots({ polyEval(rest, it) })
            if (more.isNotEmpty()) {
                lines += "No more rational roots fit, so the rest were found numerically: sample for a sign change, then narrow it down."
                roots += more
            } else {
                lines += "No further real roots turned up in the search window."
            }
        }
    }

    val unique = uniq(roots.map { polish(it, poly) }).filter { abs(polyEval(poly, it)) < 1e-6 * maxOf(1.0, abs(it)) }
    if (unique.isEmpty()) {
        return Work("Polynomial equation", lines + "No real root showed up.", "No real root found")
    }
    return Work(
        "Polynomial equation", lines,
        unique.joinToString("   or   ") { "x = ${exactFraction(it)}" },
    )
}

private fun numericSolve(diff: Node, src: String, angle: Angle): Work {
    val f = { x: Double ->
        try { evalNode(diff, mapOf("x" to x), angle) } catch (e: MathError) { Double.NaN }
    }
    val roots = scanWide(f)
    val lines = mutableListOf(
        "Start with $src.",
        "This isn't a polynomial in x, so no formula applies directly.",
        "Instead, sample left-minus-right across a wide window and narrow in on every place it changes sign.",
    )
    if (roots.isEmpty()) {
        lines += "Nothing crossed zero between −5000 and 5000. Try rewriting it, or look at the graph."
        return Work("Numeric solve", lines, "No root found")
    }
    lines += "Refine each detected crossing numerically. Other roots may exist outside the search window or between sampled points."
    return Work("Numeric solve", lines, roots.joinToString("   or   ") { "x = ${prettyNum(it)}" })
}

// ---------------------------------------------------------------------------
// Symbolic: coefficients that still contain other letters.
// ---------------------------------------------------------------------------

private typealias SPoly = List<Node>

private fun isNodeZero(n: Node): Boolean = simplify(n).let { it is Node.Num && abs(it.v) < 1e-9 }

private fun trimS(p: SPoly): SPoly {
    var end = p.size
    while (end > 1 && isNodeZero(p[end - 1])) end--
    return if (end == 0) listOf(ZERO) else p.subList(0, end)
}

private fun addS(a: SPoly, b: SPoly): SPoly =
    List(maxOf(a.size, b.size)) { nodeAdd(a.getOrElse(it) { ZERO }, b.getOrElse(it) { ZERO }) }

private fun mulS(a: SPoly, b: SPoly): SPoly {
    val o = MutableList<Node>(a.size + b.size - 1) { ZERO }
    for (i in a.indices) for (j in b.indices) o[i + j] = nodeAdd(o[i + j], nodeMul(a[i], b[j]))
    return o
}

private fun toSPoly(n: Node, v: String): SPoly? {
    val s = simplify(n)
    if (freeOf(s, v)) return listOf(s)
    return when {
        s is Node.Var -> if (s.n == v) listOf(ZERO, ONE) else null
        s is Node.Neg -> toSPoly(s.a, v)?.let { trimS(it.map(::nodeNeg)) }
        s !is Node.Bin -> null
        s.op == BinOp.POW -> {
            val e = s.r
            if (e !is Node.Num || !nearInt(e.v) || e.v < 0 || e.v > 6) null
            else toSPoly(s.l, v)?.let { base ->
                var o: SPoly = listOf(ONE)
                repeat(Math.round(e.v).toInt()) { o = mulS(o, base) }
                trimS(o)
            }
        }
        else -> {
            val l = toSPoly(s.l, v)
            val r = toSPoly(s.r, v)
            if (l == null || r == null) null
            else when (s.op) {
                BinOp.ADD -> trimS(addS(l, r))
                BinOp.SUB -> trimS(addS(l, r.map(::nodeNeg)))
                BinOp.MUL -> trimS(mulS(l, r))
                BinOp.DIV -> if (r.size != 1) null else trimS(l.map { nodeDiv(it, r[0]) })
                else -> null
            }
        }
    }
}

private fun solveSymbolic(sp: SPoly, src: String): Work? {
    if (sp.size < 2) return null
    val lines = mutableListOf(
        "Start with $src.",
        "The other letters are treated as constants. This solves for x in terms of them.",
    )
    if (sp.size == 2) {
        val x = nodeDiv(nodeNeg(sp[0]), sp[1])
        lines += "It is linear in x, so move the constant across and divide by the coefficient of x."
        return Work("Solved for x", lines, "x = ${fmt(x)}")
    }
    if (sp.size == 3) {
        val c = sp[0]; val b = sp[1]; val a = sp[2]
        val disc = nodeSub(nodeMul(b, b), nodeMul(num(4), nodeMul(a, c)))
        val twoA = nodeMul(num(2), a)
        val negB = nodeNeg(b)
        lines += "It is quadratic in x, so the quadratic formula applies with the letters left in place."
        return Work(
            "Solved for x", lines,
            "x = (${fmt(negB)} ± sqrt(${fmt(disc)})) / (${fmt(twoA)})",
        )
    }
    return null
}
