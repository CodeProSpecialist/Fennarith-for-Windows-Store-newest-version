package com.fennarith.solver

import com.fennarith.solver.engine.*
import kotlin.math.abs

/** Derivatives, integrals and limits. */
object T3Calculus {

    /**
     * Checks a symbolic derivative against a central difference of the
     * original function at several points — an independent verification
     * that does not reuse the differentiation rules.
     */
    private fun derivMatches(expr: String, points: List<Double>): Pair<Boolean, String> {
        val n = parse(expr)
        val d = derivative(n, "x")
        val f = { x: Double -> evalNode(n, mapOf("x" to x)) }
        val df = { x: Double -> evalNode(d, mapOf("x" to x)) }
        val bad = mutableListOf<String>()
        var checked = 0
        for (x in points) {
            val symbolic = try { df(x) } catch (e: MathError) { continue }
            val numeric = try { numericDeriv(f, x) } catch (e: MathError) { continue }
            if (!symbolic.isFinite() || !numeric.isFinite()) continue
            checked++
            val tol = 1e-4 * maxOf(1.0, abs(numeric))
            if (abs(symbolic - numeric) > tol) {
                bad += "at x=${prettyNum(x)} symbolic ${prettyNum(symbolic)} vs numeric ${prettyNum(numeric)}"
            }
        }
        if (checked == 0) return false to "could not evaluate anywhere"
        return if (bad.isEmpty()) true to "${fmt(d)} matches at $checked points"
        else false to "${fmt(d)} — ${bad.first()}"
    }

    fun run() {
        val r = Recorder("calculus")
        val pts = listOf(-2.3, -1.1, -0.4, 0.3, 0.7, 1.2, 2.6, 3.9)
        val positive = listOf(0.3, 0.7, 1.2, 2.6, 3.9, 5.5)

        // --- derivatives with a known closed form ---------------------------
        r.text("d/dx of x^2", "d/dx = 2x") { explainDerivative("x^2").result }
        r.text("d/dx of x^3", "d/dx = 3x^2") { explainDerivative("x^3").result }
        r.text("d/dx of x", "d/dx = 1") { explainDerivative("x").result }
        r.text("d/dx of 5", "d/dx = 0") { explainDerivative("5").result }
        r.text("d/dx of 7x", "d/dx = 7") { explainDerivative("7x").result }
        r.text("d/dx of x^2+3x+1", "d/dx = 2x + 3") { explainDerivative("x^2+3x+1").result }
        r.text("d/dx of 4x^3-2x", "d/dx = 12x^2 - 2") { explainDerivative("4x^3-2x").result }
        r.text("d/dx of sin(x)", "d/dx = cos(x)") { explainDerivative("sin(x)").result }
        r.text("d/dx of cos(x)", "d/dx = -sin(x)") { explainDerivative("cos(x)").result }
        r.text("d/dx of exp(x)", "d/dx = exp(x)") { explainDerivative("exp(x)").result }
        r.text("d/dx of ln(x)", "d/dx = 1/x") { explainDerivative("ln(x)").result }

        // --- derivatives verified against numeric differentiation ------------
        val polys = listOf(
            "x^2", "x^3", "x^4", "x^5", "2x^3-4x^2+7x-1", "x^2+3x+1",
            "5x^4-2x^3+x", "(x+1)^3", "(2x-3)^2", "x^6-x^2",
            "3x^2-5", "x^3+x^2+x+1", "7-2x", "(x-1)(x+2)", "x^2*(x+1)",
        )
        polys.forEach { e ->
            r.check("d/dx of $e vs numeric difference", "they agree") { derivMatches(e, pts) }
        }

        val trig = listOf(
            "sin(x)", "cos(x)", "tan(x)", "sin(2x)", "cos(3x+1)",
            "sin(x)*cos(x)", "sin(x^2)", "x*sin(x)", "sin(x)/x", "cos(x)^2",
            "sin(x)+cos(x)", "tan(2x)", "sin(x)^3", "atan(x)", "asin(x/4)",
            "sinh(x)", "cosh(x)", "tanh(x)",
        )
        trig.forEach { e ->
            r.check("d/dx of $e vs numeric difference", "they agree") { derivMatches(e, listOf(-1.1, -0.4, 0.3, 0.7, 1.2)) }
        }

        val expLog = listOf(
            "exp(x)", "exp(2x)", "exp(-x)", "ln(x)", "ln(2x)", "ln(x^2)",
            "x*exp(x)", "exp(x)/x", "log(x)", "log2(x)", "2^x", "3^(2x)",
            "x*ln(x)", "ln(x)/x", "exp(x)*sin(x)", "sqrt(x)", "sqrt(x^2+1)",
            "1/x", "1/x^2", "x^(1/2)", "(x+1)/(x-2)", "x/(x^2+1)",
            "abs(x)", "x^x",
        )
        expLog.forEach { e ->
            r.check("d/dx of $e vs numeric difference", "they agree") { derivMatches(e, positive) }
        }

        // --- second derivatives ----------------------------------------------
        r.text("d2/dx2 of x^3", "d²/dx² = 6x") { explainSecondDerivative("x^3").result }
        r.text("d2/dx2 of x^2", "d²/dx² = 2") { explainSecondDerivative("x^2").result }
        r.check("d2/dx2 of sin(x) is -sin(x)", "−sin(x)") {
            val s = explainSecondDerivative("sin(x)").result
            s.replace(" ", "").contains("-sin(x)") to s
        }

        // --- derivative failures --------------------------------------------
        r.rejects("derivative of x!") { explainDerivative("x!") }

        // --- indefinite integrals --------------------------------------------
        r.check("integral of x", "x²/2") {
            val s = explainIntegral("x").result
            s.replace(" ", "").contains("0.5x^2") to s
        }
        r.check("integral of x^2", "x³/3") {
            val s = explainIntegral("x^2").result
            (s.contains("1/3") || s.contains("0.333")) to s
        }
        r.check("integral of 6x", "3x²") {
            val s = explainIntegral("6x").result
            s.replace(" ", "").contains("3x^2") to s
        }
        r.check("integral of 1 is x", "x + C") {
            val s = explainIntegral("1").result
            s.replace(" ", "").contains("x+C") to s
        }
        r.check("integral of sin(x)", "−cos(x)") {
            val s = explainIntegral("sin(x)").result
            (s.contains("cos(x)") && s.contains("-1")) to s
        }
        r.check("integral of cos(x)", "sin(x)") {
            val s = explainIntegral("cos(x)").result
            s.contains("sin(x)") to s
        }
        r.check("integral of 1/x", "ln|x|") {
            val s = explainIntegral("1/x").result
            s.contains("ln|x|") to s
        }
        r.check("integral of exp(2x)", "half of exp(2x)") {
            val s = explainIntegral("exp(2x)").result
            ((s.contains("0.5") || s.contains("1/2")) && s.contains("exp")) to s
        }

        /** The fundamental theorem: F(b) − F(a) should equal the definite integral. */
        fun definiteMatches(expr: String, a: Double, b: Double, expected: Double) {
            r.num("definite integral of $expr from ${prettyNum(a)} to ${prettyNum(b)}", expected, 1e-6) {
                definiteIntegral(expr, a, b).result.let {
                    it.toDoubleOrNull() ?: parse(it).let { n -> evalNode(n) }
                }
            }
        }
        definiteMatches("x", 0.0, 1.0, 0.5)
        definiteMatches("x", 0.0, 2.0, 2.0)
        definiteMatches("x^2", 0.0, 3.0, 9.0)
        definiteMatches("x^3", 0.0, 2.0, 4.0)
        definiteMatches("1", 2.0, 7.0, 5.0)
        definiteMatches("sin(x)", 0.0, Math.PI, 2.0)
        definiteMatches("cos(x)", 0.0, Math.PI / 2, 1.0)
        definiteMatches("exp(x)", 0.0, 1.0, Math.E - 1)
        definiteMatches("1/x", 1.0, Math.E, 1.0)
        definiteMatches("2x+1", 0.0, 3.0, 12.0)
        definiteMatches("x^2+x", 0.0, 1.0, 1.0 / 3.0 + 0.5)
        definiteMatches("sqrt(x)", 0.0, 4.0, 16.0 / 3.0)
        definiteMatches("sin(x)", 0.0, 2 * Math.PI, 0.0)
        definiteMatches("x", -1.0, 1.0, 0.0)
        definiteMatches("x^2", -2.0, 2.0, 16.0 / 3.0)

        r.text("zero-width interval", "0") { definiteIntegral("x^2", 3.0, 3.0).result }
        r.rejects("integral through a pole") { definiteIntegral("1/x", -1.0, 1.0) }

        r.rejects("improper integral with an endpoint pole") { definiteIntegral("1/x", 0.0, 1.0) }
        definiteMatches("cos(4x)", 0.0, 2 * Math.PI, 0.0)

        // --- limits -------------------------------------------------------------
        r.text("limit of sin(x)/x at 0", "1") { explainLimit("sin(x)/x", "0").result }
        r.text("limit of (x^2-1)/(x-1) at 1", "2") { explainLimit("(x^2-1)/(x-1)", "1").result }
        r.text("limit of x^2 at 3", "9") { explainLimit("x^2", "3").result }
        r.text("limit of (1-cos(x))/x at 0", "0") { explainLimit("(1-cos(x))/x", "0").result }
        r.text("limit of 1/x at infinity", "0") { explainLimit("1/x", "inf").result }
        r.text("limit of x at infinity", "Diverges") { explainLimit("x", "inf").result }
        r.text("limit of exp(-x) at infinity", "0") { explainLimit("exp(-x)", "inf").result }
        r.check("limit of (2x+1)/(x-3) at infinity", "2") {
            val s = explainLimit("(2x+1)/(x-3)", "inf").result
            (s == "2" || s.startsWith("2")) to s
        }
        r.check("limit of (x^2+1)/(2x^2-5) at infinity", "1/2") {
            val s = explainLimit("(x^2+1)/(2x^2-5)", "inf").result
            (s == "0.5" || s == "1/2") to s
        }
        r.check("limit of 1/x at 0 does not exist two-sided", "no two-sided limit") {
            val s = explainLimit("1/x", "0").result
            (s.contains("Does not exist") || s.contains("left") || s.contains("no")) to s
        }
        r.check("limit of (1+1/x)^x at infinity approaches e", "about e") {
            val s = explainLimit("(1+1/x)^x", "inf").result
            val v = s.toDoubleOrNull()
            (v != null && abs(v - Math.E) < 1e-2) to s
        }
        r.text("limit of x^2 at -2", "4") { explainLimit("x^2", "-2").result }
        r.rejects("limit toward nonsense") { explainLimit("x", "banana") }
    }
}
