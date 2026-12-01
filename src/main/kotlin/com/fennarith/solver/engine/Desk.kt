package com.fennarith.solver.engine

/** What the student wants done with what they typed. */
enum class Action(val label: String, val hint: String) {
    EVALUATE("=", "Work out the value"),
    SOLVE("Solve", "Find x"),
    SIMPLIFY("Simplify", "Collect like terms"),
    EXPAND("Expand", "Multiply it out"),
    FACTOR("Factor", "Write it as a product"),
    DIFFERENTIATE("d/dx", "Differentiate"),
    INTEGRATE("∫", "Antiderivative"),
    INEQUALITY("Solve", "Solve the inequality"),
}

/** The actions that make sense for [src], best first. */
fun actionsFor(src: String): List<Action> {
    val s = src.trim()
    if (s.isEmpty()) return listOf(Action.EVALUATE)
    if (Regex("(<=|>=|≤|≥|<|>)").containsMatchIn(s)) return listOf(Action.INEQUALITY)
    if (s.contains("=")) return listOf(Action.SOLVE, Action.SIMPLIFY)

    val hasVar = try { varsOf(parse(s)).isNotEmpty() } catch (e: MathError) { false }
    if (!hasVar) return listOf(Action.EVALUATE, Action.SIMPLIFY)

    val out = mutableListOf(Action.SIMPLIFY)
    val poly = try { toPoly(parse(s), "x") } catch (e: MathError) { null }
    if (poly != null && poly.size == 3) out += Action.FACTOR
    if (s.contains("(")) out.add(1, Action.EXPAND)
    out += Action.DIFFERENTIATE
    out += Action.INTEGRATE
    return out
}

/** Runs [action] on [src] and returns the worked answer. */
fun runAction(action: Action, src: String, angle: Angle): Work {
    val s = src.trim()
    if (s.isEmpty()) fail("Write something first.")
    return when (action) {
        Action.EVALUATE -> evaluateWork(s, angle)
        Action.SOLVE -> solveEquation(s, angle)
        Action.INEQUALITY -> inequalityWork(s)
        Action.SIMPLIFY -> simplifyWork(s, action)
        Action.EXPAND -> SymjaBackend.polynomial(action, s)
        Action.FACTOR -> SymjaBackend.polynomial(action, s)
        Action.DIFFERENTIATE -> explainDerivative(s)
        Action.INTEGRATE -> explainIntegral(s)
    }
}

private fun evaluateWork(src: String, angle: Angle): Work {
    val n = parse(src)
    val v = evalNode(n, emptyMap(), angle)
    if (!v.isFinite()) fail("That result isn’t a finite number.")
    val lines = mutableListOf<String>()
    val exact = exactFraction(v)
    val decimal = prettyNum(v, snapTiny = false)
    if (exact != decimal) lines += "As a decimal that is $decimal."
    if (angle == Angle.DEG && hasTrig(n)) lines += "Angles are being read as degrees."
    if (nearInt(v) && v != 0.0 && Math.abs(v) < 1e9) {
        val k = Math.round(v)
        if (k > 1 && k < 1_000_000) {
            val f = factorIntegerQuiet(k)
            if (f != null) lines += "That factors as $f."
        }
    }
    return Work("Value", lines, exact)
}

private fun hasTrig(n: Node): Boolean = when (n) {
    is Node.Call -> n.n in setOf("sin", "cos", "tan", "sec", "csc", "cot", "asin", "acos", "atan") || n.args.any(::hasTrig)
    is Node.Bin -> hasTrig(n.l) || hasTrig(n.r)
    is Node.Neg -> hasTrig(n.a)
    else -> false
}

private fun factorIntegerQuiet(k: Long): String? = try {
    val w = factorInteger(k.toString())
    if (w.result.contains("prime")) null else w.result
} catch (e: MathError) { null }

private fun simplifyWork(src: String, action: Action): Work {
    val n = parse(src)
    val out = fmt(n)
    val same = out.replace(" ", "") == src.replace(" ", "")
    return Work(
        title = if (action == Action.EXPAND) "Expanded" else "Simplified",
        lines = if (same) listOf("That is already in its simplest collected form.")
        else listOf(
            "Multiply out any brackets, then gather terms with the same power of x.",
            "Terms only combine when the variable part matches exactly: 5x and 2x do, 5x and 2x² do not.",
        ),
        result = out,
        plots = if (varsOf(n).size == 1) Plots(listOf(src), varsOf(n).first(), "y", Plots.Frame.CURVES) else null,
    )
}

private fun factorWork(src: String): Work {
    val poly = toPoly(parse(src), "x") ?: fail("Factoring here works on a quadratic in x, like x^2-5x+6.")
    if (poly.size != 3) fail("Factoring here works on a quadratic in x, like x^2-5x+6.")
    return factorQuadratic(
        poly[2].toString(), poly[1].toString(), poly[0].toString(),
    )
}
