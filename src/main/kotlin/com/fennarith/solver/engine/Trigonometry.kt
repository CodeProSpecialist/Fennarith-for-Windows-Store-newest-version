package com.fennarith.solver.engine

/** General real solutions for sin, cos or tan of an affine angle. */
internal fun solveTrigEquation(left: Node, right: Node, angle: Angle): Work? {
    val call = (left as? Node.Call) ?: return null
    if (call.n !in setOf("sin", "cos", "tan") || call.args.size != 1 || varsOf(right).isNotEmpty()) return null
    val arg = toPoly(call.args.single()) ?: return null
    if (arg.size != 2) return null
    val target = evalNode(right, angle = angle)
    if (!target.isFinite()) fail("The right-hand side must be finite.")
    if (call.n != "tan" && target !in -1.0..1.0) {
        return Work("Trigonometric equation", listOf("Sine and cosine take values only from −1 to 1."), "No real solution")
    }

    val unit = if (angle == Angle.DEG) "degrees" else "radians"
    val halfTurn = if (angle == Angle.DEG) 180.0 else Math.PI
    val period = if (call.n == "tan") halfTurn else 2 * halfTurn
    val inverse = when (call.n) {
        "sin" -> Math.asin(target)
        "cos" -> Math.acos(target)
        else -> Math.atan(target)
    }
    val principal = if (angle == Angle.DEG) Math.toDegrees(inverse) else inverse
    val bases = when {
        call.n == "tan" || kotlin.math.abs(target) == 1.0 -> listOf(principal)
        call.n == "sin" -> listOf(principal, halfTurn - principal)
        else -> listOf(principal, -principal)
    }
    fun show(value: Double) = prettyNum(value, snapTiny = false)
    val step = period / kotlin.math.abs(arg[1])
    val roots = bases.map { (it - arg[0]) / arg[1] }
    if (!step.isFinite() || roots.any { !it.isFinite() }) fail("The solution exceeds numeric range.")
    return Work(
        "Trigonometric equation",
        listOf(
            "Read the angle in $unit. Apply the inverse function to get the principal angle ${show(principal)}.",
            "Use symmetry to collect the angles in one cycle, then add any integer multiple of the period ${show(period)}.",
            "Solve the linear angle expression for x. The integer k ranges over all integers. The displayed constants may be rounded.",
        ),
        roots.joinToString("  or  ") { "x = ${show(it)} + ${show(step)}k" } + "  (k ∈ ℤ)",
    )
}
