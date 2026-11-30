package com.fennarith.solver

import com.fennarith.solver.engine.*
import kotlin.math.*

/**
 * 100 of the hardest standard Calculus II problems.
 *
 * Antiderivatives are checked by parsing the answer exactly as the user sees
 * it and differentiating it numerically. Improper integrals, series sums,
 * Taylor coefficients and applications are compared with known closed forms
 * worked out by hand, and convergence verdicts with the textbook answer.
 */
object T8CalcTwo {
    private fun nd(f: (Double) -> Double, x: Double): Double {
        val h = 1e-5 * maxOf(1.0, abs(x))
        return (-f(x + 2 * h) + 8 * f(x + h) - 8 * f(x - h) + f(x - 2 * h)) / (12 * h)
    }

    /** Pulls the number after the last ≈, or the whole value. */
    private fun valueOf(result: String): Double {
        val tail = when {
            "≈" in result -> result.substringAfterLast("≈")
            "=" in result -> result.substringAfterLast("=")
            else -> result.substringAfterLast("·")
        }.trim()
        return evaluate(tail.replace("π", "pi").replace("−", "-"))
    }

    private fun antiderivativeOk(f: String, pts: List<Double>): Pair<Boolean, String> {
        val res = explainIntegral(f).result
        if (!res.startsWith("∫ =")) return false to res
        val shown = res.removePrefix("∫ =").trim().removeSuffix("+ C").trim()
        val F = compileFn(shown)
        val g = compileFn(f)
        var checked = 0
        for (x in pts) {
            val gx = try { g(x) } catch (e: MathError) { continue }
            val d = try { nd(F, x) } catch (e: MathError) { continue }
            if (!gx.isFinite() || !d.isFinite()) continue
            checked++
            if (abs(d - gx) > 1e-5 * maxOf(1.0, abs(gx))) return false to "$res — F'($x) = $d but f = $gx"
        }
        return (checked >= 3) to "$res (checked at $checked points)"
    }

    fun run() {
        val r = Recorder("calc II")
        val pos = listOf(0.15, 0.4, 0.7, 0.95, 1.3, 1.9, 2.6, 3.4)
        val unit = listOf(-0.85, -0.5, -0.2, 0.1, 0.35, 0.6, 0.9)
        val big = listOf(2.2, 2.7, 3.3, 4.1, 5.0, 6.5)

        // ---- 45 indefinite integrals -------------------------------------------
        val integrals = listOf(
            // integration by parts
            "x^2*exp(3x)" to pos, "x^3*sin(2x)" to pos, "exp(2x)*cos(3x)" to pos, "exp(-x)*sin(x)" to pos,
            "x^2*ln(x)^2" to pos, "x*atan(x)" to pos, "asin(x)^2" to unit, "ln(x^2+4)" to pos,
            "x*sec(x)^2" to unit, "x^5*exp(x^3)" to pos, "ln(x)/x^2" to pos, "x*cos(x)^2" to pos,
            // trigonometric integrals
            "sec(x)^3" to unit, "sec(x)^5" to unit, "tan(x)^5" to unit, "sin(x)^4*cos(x)^2" to pos,
            "sin(3x)^5" to pos, "tan(x)^3*sec(x)^4" to unit, "csc(x)^3" to listOf(0.3, 0.8, 1.2, 2.0, 2.7),
            "1/(sin(x)*cos(x))" to listOf(0.2, 0.5, 0.9, 1.3), "cos(x)^6" to pos,
            // trigonometric substitution / quadratic radicals
            "sqrt(9-x^2)" to unit, "x^2*sqrt(4-x^2)" to unit, "1/(x^2*sqrt(x^2+9))" to pos,
            "sqrt(x^2-4)/x" to big, "x^3/sqrt(x^2+1)" to pos, "1/(x^2+4)^(3/2)" to pos,
            "1/sqrt(x^2+6x+13)" to pos, "sqrt(5+4x-x^2)" to listOf(-0.5, 0.3, 1.1, 2.4, 3.6, 4.5),
            // partial fractions
            "(x^3+x+1)/(x^4-1)" to big, "(2x^2+3)/((x-1)^2*(x^2+1))" to big, "1/(x^3+1)" to pos,
            "x^4/(x^2+1)" to pos, "(x^2+1)/(x^2-5x+6)" to listOf(0.3, 1.1, 1.7, 3.5, 4.4), "1/(x^2+2x+2)^2" to pos,
            "(5x-3)/(x^2-2x-3)" to big + listOf(0.5), "1/(x*(x^2+1)^2)" to pos,
            // substitution, including through an inverse
            "exp(sqrt(x))" to pos, "sin(ln(x))" to pos, "1/(1+exp(x))" to pos, "sqrt(x)/(1+x)" to pos,
            "cos(sqrt(x))" to pos, "atan(sqrt(x))" to pos, "exp(x)/(exp(2x)+1)" to pos,
            "1/(x*ln(x)*ln(ln(x)))" to big,
        )
        integrals.forEach { (f, pts) ->
            r.check("∫ $f dx", "an antiderivative whose derivative is the integrand") { antiderivativeOk(f, pts) }
        }

        // ---- 10 improper integrals ----------------------------------------------
        fun improper(f: String, a: String, b: String, expected: Double?) {
            val want = expected?.let { "Converges to ${prettyNum(it)}" } ?: "Diverges"
            r.check("∫ from $a to $b of $f dx", want) {
                val res = improperIntegral(f, a, b).result
                if (expected == null) (res == "Diverges") to res
                else (res.startsWith("Converges") && abs(valueOf(res) - expected) < 1e-7 * maxOf(1.0, abs(expected))) to res
            }
        }
        improper("ln(x)/x^2", "1", "inf", 1.0)
        improper("x*exp(-x)", "0", "inf", 1.0)
        improper("ln(x)", "0", "1", -1.0)
        improper("1/sqrt(1-x^2)", "0", "1", PI / 2)
        improper("1/(1+x^2)", "-inf", "inf", PI)
        improper("exp(-x)*sin(x)", "0", "inf", 0.5)
        improper("1/x", "1", "inf", null)
        improper("1/x^2", "-1", "1", null)
        improper("exp(-x^2)", "-inf", "inf", sqrt(PI))
        improper("1/(x*ln(x)^2)", "2", "inf", 1 / ln(2.0))

        // ---- 20 infinite series -------------------------------------------------
        fun series(term: String, start: String, verdict: String, sum: Double? = null) {
            r.check("Σ $term, n ≥ $start", verdict + (sum?.let { " to ${prettyNum(it)}" } ?: "")) {
                val res = seriesWork(term, start).result
                val okVerdict = res.startsWith(verdict)
                val okSum = sum == null || (res.contains("sum") && abs(valueOf(res) - sum) < 1e-7 * maxOf(1.0, abs(sum)))
                (okVerdict && okSum) to res
            }
        }
        series("1/n^2", "1", "Converges absolutely", PI * PI / 6)
        series("1/n^4", "1", "Converges absolutely", PI.pow(4) / 90)
        series("(-1)^(n+1)/n", "1", "Converges conditionally", ln(2.0))
        series("(-1)^(n+1)/n^2", "1", "Converges absolutely", PI * PI / 12)
        series("(-1)^n/(2n+1)", "0", "Converges conditionally", PI / 4)
        series("1/n!", "0", "Converges absolutely", E)
        series("3^n/n!", "0", "Converges absolutely", E.pow(3))
        series("n/2^n", "1", "Converges absolutely", 2.0)
        series("n^2/2^n", "1", "Converges absolutely", 6.0)
        series("1/(n(n+1))", "1", "Converges absolutely", 1.0)
        series("1/(4n^2-1)", "1", "Converges absolutely", 0.5)
        series("2^n/3^n", "0", "Converges absolutely", 3.0)
        series("n!/n^n", "1", "Converges absolutely", 1.8798538621)
        series("1/(n*ln(n)^2)", "2", "Converges absolutely")
        series("(-1)^n/sqrt(n)", "1", "Converges conditionally", -0.6048986434216)
        series("1/n", "1", "Diverges")
        series("1/sqrt(n)", "1", "Diverges")
        series("n^n/n!", "1", "Diverges")
        series("(1+1/n)^n", "1", "Diverges")
        series("1/(n*ln(n))", "2", "Diverges")

        // ---- 8 power series: radius and interval of convergence -----------------
        fun radius(c: String, center: String, expected: String) {
            r.text("Σ ($c)(x − $center)ⁿ", expected) { radiusWork(c, center).result }
        }
        radius("1/n", "0", "R = 1 · interval [-1, 1)")
        radius("1/(n*3^n)", "0", "R = 3 · interval [-3, 3)")
        radius("1/n!", "0", "R = ∞ · interval (-∞, ∞)")
        radius("n!", "0", "R = 0 · converges only at x = 0")
        radius("(-1)^n/n^2", "2", "R = 1 · interval [1, 3]")
        radius("n/2^n", "-1", "R = 2 · interval (-3, 1)")
        radius("1/sqrt(n)", "0", "R = 1 · interval [-1, 1)")
        radius("(-1)^(n+1)/n", "0", "R = 1 · interval (-1, 1]")

        // ---- 8 Taylor polynomials -----------------------------------------------
        fun taylor(f: String, a: Double, coeffs: List<Double>) {
            r.check("Taylor of $f about ${prettyNum(a)} to order ${coeffs.size - 1}", coeffs.joinToString(", ") { exactFraction(it) }) {
                val got = taylorCoefficients(f, a, coeffs.size - 1)
                val ok = got.size == coeffs.size && got.zip(coeffs).all { (g, e) -> abs(g - e) < 1e-9 }
                ok to got.joinToString(", ") { exactFraction(it) }
            }
        }
        fun fact(k: Int) = (1..k).fold(1.0) { acc, i -> acc * i }
        taylor("exp(x)", 0.0, (0..8).map { 1 / fact(it) })
        taylor("sin(x)", 0.0, (0..9).map { if (it % 2 == 0) 0.0 else (if (it % 4 == 1) 1.0 else -1.0) / fact(it) })
        taylor("ln(1+x)", 0.0, listOf(0.0) + (1..8).map { (if (it % 2 == 1) 1.0 else -1.0) / it })
        taylor("1/(1-x)", 0.0, List(9) { 1.0 })
        taylor("atan(x)", 0.0, (0..9).map { if (it % 2 == 0) 0.0 else (if (it % 4 == 1) 1.0 else -1.0) / it })
        taylor("tan(x)", 0.0, listOf(0.0, 1.0, 0.0, 1.0 / 3, 0.0, 2.0 / 15, 0.0, 17.0 / 315))
        taylor("sqrt(x)", 4.0, listOf(2.0, 1.0 / 4, -1.0 / 64, 1.0 / 512, -5.0 / 16384))
        taylor("cos(x)", PI, listOf(-1.0, 0.0, 0.5, 0.0, -1.0 / 24, 0.0, 1.0 / 720))

        // ---- 9 applications of the integral -------------------------------------
        fun app(kind: String, f: String, a: String, b: String, expected: Double, label: String) {
            r.num("$label: $f on [$a, $b]", expected, 1e-8) { valueOf(calcTwoApplication(kind, f, a, b).result) }
        }
        app("arc", "x^(3/2)", "0", "4", (80 * sqrt(10.0) - 8) / 27, "arc length")
        app("arc", "ln(cos(x))", "0", "pi/4", ln(sqrt(2.0) + 1), "arc length")
        app("arc", "cosh(x)", "0", "1", sinh(1.0), "arc length")
        app("volx", "sqrt(x)", "0", "4", 8 * PI, "volume about x-axis")
        app("volx", "sin(x)", "0", "pi", PI * PI / 2, "volume about x-axis")
        app("voly", "x-x^2", "0", "1", PI / 6, "volume about y-axis")
        app("surf", "x^3", "0", "1", PI / 27 * (10 * sqrt(10.0) - 1), "surface area")
        app("polar", "1+cos(theta)", "0", "2pi", 1.5 * PI, "polar area")
        app("param", "t-sin(t); 1-cos(t)", "0", "2pi", 8.0, "cycloid arch length")
    }
}
