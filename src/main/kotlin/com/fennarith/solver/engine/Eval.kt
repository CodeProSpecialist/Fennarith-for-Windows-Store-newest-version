package com.fennarith.solver.engine

import kotlin.math.abs

/** Evaluates [n] numerically. Unknown variables raise a [MathError]. */
fun evalNode(n: Node, scope: Map<String, Double> = emptyMap(), angle: Angle = Angle.RAD): Double =
    when (n) {
        is Node.Num -> n.v
        is Node.Var -> {
            val fromScope = scope[n.n]
            when {
                fromScope != null && fromScope.isFinite() -> fromScope
                CONSTANTS.containsKey(n.n) -> CONSTANTS.getValue(n.n)
                n.n == "x" || n.n == "theta" ->
                    fail("“${n.n}” has no value here. Use Graph or Solve, or store a value for it.")
                else -> fail("“${n.n}” has no value. Store it, or use x.")
            }
        }
        is Node.Neg -> -evalNode(n.a, scope, angle)
        is Node.Bin -> {
            val l = evalNode(n.l, scope, angle)
            val r = evalNode(n.r, scope, angle)
            when (n.op) {
                BinOp.ADD -> l + r
                BinOp.SUB -> l - r
                BinOp.MUL -> l * r
                BinOp.DIV -> if (r == 0.0) fail("Division by zero.") else l / r
                BinOp.POW -> power(l, r)
            }
        }
        is Node.Call -> evalCall(n, scope, angle)
    }

/** Real power, with the odd-root case that Math.pow refuses. */
fun power(base: Double, exp: Double): Double {
    if (base < 0 && exp != Math.rint(exp)) {
        // (-8)^(1/3) is -2 for an odd denominator; otherwise it is not real.
        val r = asRational(exp, 64L, 1e-12)
        if (r != null && r.second % 2L == 1L) {
            val mag = Math.pow(-base, exp)
            return if (r.first % 2L == 0L) mag else -mag
        }
        fail("A negative base to that power isn't a real number.")
    }
    val v = Math.pow(base, exp)
    if (v.isNaN()) fail("That power isn't defined for those numbers.")
    return v
}

private fun evalCall(n: Node.Call, scope: Map<String, Double>, angle: Angle): Double {
    val args = n.args.map { evalNode(it, scope, angle) }
    fun need(k: Int) {
        if (args.size != k) fail("${n.n} needs $k input${if (k == 1) "" else "s"}.")
    }
    val a0 = args.firstOrNull() ?: fail("${n.n} needs an input.")
    val radians = { if (angle == Angle.DEG) Math.toRadians(Math.IEEEremainder(a0, 360.0)) else a0 }
    val quarterTurn = { if (angle == Angle.DEG) Math.IEEEremainder(a0, 360.0) / 90.0 else a0 / (Math.PI / 2) }
    val axis = {
        val q = quarterTurn()
        if (q.isFinite() && abs(q) <= 1e12 && q == Math.rint(q)) Math.floorMod((q % 4).toInt(), 4) else -1
    }
    val fromR = { x: Double -> if (angle == Angle.DEG) x * 180.0 / Math.PI else x }

    return when (n.n) {
        "sin" -> { need(1); when (axis()) { 0, 2 -> 0.0; 1 -> 1.0; 3 -> -1.0; else -> Math.sin(radians()) } }
        "cos" -> { need(1); when (axis()) { 1, 3 -> 0.0; 0 -> 1.0; 2 -> -1.0; else -> Math.cos(radians()) } }
        "tan" -> {
            need(1)
            when (axis()) {
                1, 3 -> fail("Tangent is undefined at that angle.")
                0, 2 -> 0.0
                else -> Math.tan(radians())
            }
        }
        "sec" -> {
            need(1)
            when (axis()) { 1, 3 -> fail("Secant is undefined at that angle."); 0 -> 1.0; 2 -> -1.0; else -> 1 / Math.cos(radians()) }
        }
        "csc" -> {
            need(1)
            when (axis()) { 0, 2 -> fail("Cosecant is undefined at that angle."); 1 -> 1.0; 3 -> -1.0; else -> 1 / Math.sin(radians()) }
        }
        "cot" -> {
            need(1)
            when (axis()) { 0, 2 -> fail("Cotangent is undefined at that angle."); 1, 3 -> 0.0; else -> 1 / Math.tan(radians()) }
        }
        "asin" -> { need(1); if (a0 < -1 || a0 > 1) fail("asin is only defined from −1 to 1."); fromR(Math.asin(a0)) }
        "acos" -> { need(1); if (a0 < -1 || a0 > 1) fail("acos is only defined from −1 to 1."); fromR(Math.acos(a0)) }
        "atan" -> { need(1); fromR(Math.atan(a0)) }
        "sinh" -> { need(1); Math.sinh(a0) }
        "cosh" -> { need(1); Math.cosh(a0) }
        "tanh" -> { need(1); Math.tanh(a0) }
        "asinh" -> { need(1); kotlin.math.asinh(a0) }
        "acosh" -> { need(1); if (a0 < 1) fail("acosh needs a number of at least 1."); kotlin.math.acosh(a0) }
        "atanh" -> { need(1); if (a0 <= -1 || a0 >= 1) fail("atanh needs a number strictly between −1 and 1."); kotlin.math.atanh(a0) }
        "ncr", "npr" -> {
            need(2)
            val nn = a0; val r = args[1]
            if (!nearInt(nn) || !nearInt(r) || nn < 0 || r < 0) fail("${n.n}(n, r) needs whole numbers n ≥ 0 and r ≥ 0.")
            if (nn >= Long.MAX_VALUE.toDouble() || r >= Long.MAX_VALUE.toDouble()) fail("Use the exact integer tools for counts this large.")
            val ni = Math.round(nn); val ri = Math.round(r)
            if (ri > ni) 0.0 else {
                val k = if (n.n == "ncr") minOf(ri, ni - ri) else ri
                var acc = 1.0
                for (i in 0 until k) {
                    acc = if (n.n == "ncr") acc * ((ni - i).toDouble() / (i + 1)) else acc * (ni - i)
                    if (!acc.isFinite()) fail("That count is too large to show.")
                }
                if (!acc.isFinite()) fail("That count is too large to show.")
                Math.rint(acc)
            }
        }
        "mod" -> {
            need(2)
            val m = args[1]
            if (m == 0.0) fail("mod by 0 is undefined.")
            val remainder = a0 % m
            if (remainder == 0.0) 0.0 else if ((remainder < 0) != (m < 0)) remainder + m else remainder
        }
        "root" -> {
            need(2)
            val k = args[1]
            if (k == 0.0) fail("The 0th root is undefined.")
            if (a0 < 0) {
                if (nearInt(k) && Math.round(k) % 2L != 0L) -Math.pow(-a0, 1 / k)
                else fail("An even root of a negative number isn't real.")
            } else Math.pow(a0, 1 / k)
        }
        "ln" -> { need(1); if (a0 <= 0) fail("ln needs a positive number."); Math.log(a0) }
        "log2" -> { need(1); if (a0 <= 0) fail("log2 needs a positive number."); Math.log(a0) / Math.log(2.0) }
        "log" -> when (args.size) {
            1 -> { if (a0 <= 0) fail("log needs a positive number."); Math.log10(a0) }
            2 -> {
                val b = args[1]
                if (a0 <= 0 || b <= 0 || b == 1.0) fail("log(x, base) needs x > 0 and a base above 0 that isn't 1.")
                Math.log(a0) / Math.log(b)
            }
            else -> fail("log takes the value, or the value and a base.")
        }
        "sqrt" -> {
            need(1)
            if (a0 < 0) fail("The square root of a negative number isn't real. Solve a quadratic to see complex roots.")
            Math.sqrt(a0)
        }
        "cbrt" -> { need(1); Math.cbrt(a0) }
        "abs" -> { need(1); abs(a0) }
        "exp" -> { need(1); Math.exp(a0) }
        "floor" -> { need(1); Math.floor(a0) }
        "ceil" -> { need(1); Math.ceil(a0) }
        // Round half away from zero, which is what a calculator user expects;
        // Math.rint would send 2.5 to 2.
        "round" -> { need(1); if (abs(a0) >= 4503599627370496.0) a0 else Math.signum(a0) * Math.floor(abs(a0) + 0.5) }
        "sign" -> { need(1); Math.signum(a0) }
        "fact" -> {
            need(1)
            if (a0 < 0 || !nearInt(a0)) fail("Factorial needs a whole number that isn't negative.")
            val m = Math.round(a0)
            if (m > 170) fail("That factorial is too large to show.")
            var acc = 1.0
            for (k in 2..m) acc *= k
            acc
        }
        else -> fail("I don't know the function ${n.n}.")
    }
}

/** Parses and evaluates in one step. */
fun evaluate(src: String, scope: Map<String, Double> = emptyMap(), angle: Angle = Angle.RAD): Double =
    evalNode(parse(src), scope, angle)

sealed interface EvalResult {
    data class Ok(val value: Double) : EvalResult
    data class Err(val message: String) : EvalResult
}

/** Non-throwing evaluation, for live display as the user types. */
fun tryEval(src: String, scope: Map<String, Double> = emptyMap(), angle: Angle = Angle.RAD): EvalResult =
    try {
        val v = evaluate(src, scope, angle)
        if (!v.isFinite()) EvalResult.Err("That result isn't a finite number.")
        else EvalResult.Ok(v)
    } catch (e: MathError) {
        EvalResult.Err(e.message ?: "Couldn't compute that.")
    } catch (e: Exception) {
        EvalResult.Err("Couldn't compute that.")
    }

/** Builds a fast single-variable function for graphing and numeric work. */
fun compileFn(src: String, angle: Angle = Angle.RAD, variable: String = "x"): (Double) -> Double {
    val n = parse(src)
    return { x -> evalNode(n, mapOf(variable to x, "x" to x), angle) }
}

fun compileFn(n: Node, angle: Angle = Angle.RAD, variable: String = "x"): (Double) -> Double =
    { x -> evalNode(n, mapOf(variable to x, "x" to x), angle) }
