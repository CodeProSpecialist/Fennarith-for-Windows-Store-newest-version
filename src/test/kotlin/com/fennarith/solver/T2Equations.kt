package com.fennarith.solver

import com.fennarith.solver.engine.*
import kotlin.math.abs

/** Equation solving: linear, quadratic, higher degree, rational, radical. */
object T2Equations {

    private val ROOT = Regex("x = (-?[0-9.]+(?:e-?\\d+)?(?:/-?[0-9.]+)?)")

    private fun rootsOf(result: String): List<Double> =
        ROOT.findAll(result).mapNotNull { m ->
            val s = m.groupValues[1]
            if (s.contains('/')) {
                val p = s.split("/")
                p[0].toDoubleOrNull()?.let { a -> p[1].toDoubleOrNull()?.let { b -> a / b } }
            } else s.toDoubleOrNull()
        }.toList()

    /** Substitutes each reported root back into the original equation. */
    private fun satisfies(eq: String, result: String): Pair<Boolean, String> {
        val roots = rootsOf(result)
        if (roots.isEmpty()) return false to "no roots parsed from “$result”"
        val sides = eq.split("=")
        val left = parse(sides[0])
        val right = parse(sides[1])
        val bad = roots.filter { x ->
            try {
                val l = evalNode(left, mapOf("x" to x))
                val r = evalNode(right, mapOf("x" to x))
                !(l.isFinite() && r.isFinite() && abs(l - r) < 1e-6 * maxOf(1.0, abs(l), abs(r)))
            } catch (e: MathError) { true }
        }
        return if (bad.isEmpty()) true to "roots ${roots.joinToString(", ") { prettyNum(it) }} all check out"
        else false to "these do not satisfy it: ${bad.joinToString(", ") { prettyNum(it) }} (from “$result”)"
    }

    fun run() {
        val r = Recorder("equations")

        // --- linear, with the exact expected answer ------------------------
        val linear = listOf(
            "2x+3=11" to "x = 4",
            "x+1=2" to "x = 1",
            "3x=12" to "x = 4",
            "5x-2=13" to "x = 3",
            "x/2=8" to "x = 16",
            "2x+5=x+9" to "x = 4",
            "4(x-1)=8" to "x = 3",
            "3(x+2)=2(x+5)" to "x = 4",
            "7-2x=1" to "x = 3",
            "-3x=9" to "x = -3",
            "x/3+2=5" to "x = 9",
            "2(3x-4)=4(x+1)" to "x = 6",
            "0.5x=4" to "x = 8",
            "x-7=-7" to "x = 0",
            "6x+2=2x+2" to "x = 0",
            "2x+1=8" to "x = 7/2",
            "3x=1" to "x = 1/3",
            "4x+1=0" to "x = -1/4",
            "10x=-5" to "x = -1/2",
            "2(x+3)=3(x-1)" to "x = 9",
            "5(2x-3)=4x+9" to "x = 4",
            "x/4-1=1" to "x = 8",
            "8-x=3" to "x = 5",
            "12=4x" to "x = 3",
            "-x+6=1" to "x = 5",
        )
        linear.forEach { (eq, want) ->
            r.text("solve $eq", want) { solveEquation(eq).result }
        }

        // --- linear special cases ------------------------------------------
        r.text("identity 2x+2=2(x+1)", "All real x") { solveEquation("2x+2=2(x+1)").result }
        r.text("contradiction x=x+1", "No solution") { solveEquation("x=x+1").result }
        r.text("identity 0=0", "All real x") { solveEquation("0=0").result }
        r.text("contradiction 3=4", "No solution") { solveEquation("3=4").result }

        // --- quadratics with clean integer roots ---------------------------
        val quad = listOf(
            "x^2-4=0" to "x = -2 or x = 2",
            "x^2=9" to "x = -3 or x = 3",
            "x^2-5x+6=0" to "x = 2 or x = 3",
            "x^2+5x+6=0" to "x = -3 or x = -2",
            "x^2-x-12=0" to "x = -3 or x = 4",
            "2x^2-8=0" to "x = -2 or x = 2",
            "x^2-7x+10=0" to "x = 2 or x = 5",
            "x^2+2x-15=0" to "x = -5 or x = 3",
            "3x^2-12=0" to "x = -2 or x = 2",
            "x^2-9x+20=0" to "x = 4 or x = 5",
            "2x^2+5x-3=0" to "x = -3 or x = 1/2",
            "6x^2-5x+1=0" to "x = 1/3 or x = 1/2",
            "x^2-16=0" to "x = -4 or x = 4",
            "4x^2-9=0" to "x = -3/2 or x = 3/2",
            "x^2+x-6=0" to "x = -3 or x = 2",
            "x^2-100=0" to "x = -10 or x = 10",
            "x^2-3x=0" to "x = 0 or x = 3",
            "2x^2=50" to "x = -5 or x = 5",
            "x^2-11x+30=0" to "x = 5 or x = 6",
            "x^2+8x+15=0" to "x = -5 or x = -3",
        )
        quad.forEach { (eq, want) ->
            r.text("solve $eq", want) { solveEquation(eq).result }
        }

        // --- repeated and complex roots -------------------------------------
        r.text("double root x^2-4x+4=0", "x = 2") { solveEquation("x^2-4x+4=0").result }
        r.text("double root x^2+6x+9=0", "x = -3") { solveEquation("x^2+6x+9=0").result }
        r.text("double root x^2=0", "x = 0") { solveEquation("x^2=0").result }
        r.check("complex roots x^2+1=0", "a conjugate pair ±i") {
            val s = solveEquation("x^2+1=0").result
            (s.contains("1i") && s.contains("0 +") && s.contains("0 −")) to s
        }
        r.check("complex roots x^2+4=0", "±2i") {
            val s = solveEquation("x^2+4=0").result
            (s.contains("2i")) to s
        }
        r.check("complex roots x^2-2x+5=0", "1 ± 2i") {
            val s = solveEquation("x^2-2x+5=0").result
            (s.contains("1 + 2i") && s.contains("1 − 2i")) to s
        }

        // --- quadratics with irrational roots, checked by substitution -------
        val irrational = listOf(
            "x^2-2=0", "x^2-3=0", "x^2-5=0", "x^2-2x-1=0", "x^2-6x+7=0",
            "2x^2-4x-3=0", "x^2+3x+1=0", "3x^2-5x-1=0", "x^2-x-1=0", "5x^2-3x-7=0",
        )
        irrational.forEach { eq ->
            r.check("solve $eq then substitute back", "every root satisfies it") {
                satisfies(eq, solveEquation(eq).result)
            }
        }

        // --- higher degree ---------------------------------------------------
        r.text("cubic x^3-6x^2+11x-6=0", "x = 1   or   x = 2   or   x = 3") {
            solveEquation("x^3-6x^2+11x-6=0").result
        }
        r.text("cubic x^3-x=0", "x = -1   or   x = 0   or   x = 1") { solveEquation("x^3-x=0").result }
        r.text("cubic x^3=8", "x = 2") { solveEquation("x^3=8").result }
        r.text("cubic x^3+8=0", "x = -2") { solveEquation("x^3+8=0").result }
        r.text("quartic x^4-5x^2+4=0", "x = -2   or   x = -1   or   x = 1   or   x = 2") {
            solveEquation("x^4-5x^2+4=0").result
        }
        r.text("quartic x^4-16=0", "x = -2   or   x = 2") { solveEquation("x^4-16=0").result }
        r.text("x^4=1", "x = -1   or   x = 1") { solveEquation("x^4=1").result }
        val higher = listOf(
            "x^3-2x^2-5x+6=0", "x^3+3x^2-4=0", "x^4-10x^2+9=0", "x^5-x=0",
            "x^3-7x+6=0", "2x^3-3x^2-11x+6=0", "x^4-2x^3-13x^2+14x+24=0",
            "x^3-3x^2+2x=0", "x^3+x^2-10x+8=0", "6x^3-11x^2-3x+2=0",
        )
        higher.forEach { eq ->
            r.check("solve $eq then substitute back", "every root satisfies it") {
                satisfies(eq, solveEquation(eq).result)
            }
        }

        // --- rational equations, including extraneous roots --------------------
        r.text("1/x=2", "x = 1/2") { solveEquation("1/x=2").result }
        r.text("2/x=8", "x = 1/4") { solveEquation("2/x=8").result }
        r.text("(x+1)/2=3", "x = 5") { solveEquation("(x+1)/2=3").result }
        r.text("x/(x+1)=1/2", "x = 1") { solveEquation("x/(x+1)=1/2").result }
        r.check("3/(x-2)=1 rational", "x = 5") {
            val s = solveEquation("3/(x-2)=1").result
            (s == "x = 5") to s
        }
        r.check("extraneous: 1/(x-1)=1/(x-1) style", "no root that zeroes a denominator") {
            val s = solveEquation("x/(x-2)=2/(x-2)").result
            // x = 2 would make both denominators zero, so it must be rejected.
            (!rootsOf(s).contains(2.0)) to s
        }
        listOf("1/x+1/(2x)=3", "2/(x+1)=3/(x+2)", "x/(x-3)=4", "(x-1)/(x+1)=1/3", "5/x-1=4")
            .forEach { eq ->
                r.check("solve $eq then substitute back", "every root satisfies it") {
                    satisfies(eq, solveEquation(eq).result)
                }
            }

        // --- radical and transcendental, solved numerically --------------------
        listOf(
            "sqrt(x)=3", "sqrt(x+1)=2", "sqrt(2x)=4",
            "exp(x)=1", "2^x=8", "ln(x)=0",
            "sin(x)=0.5", "cos(x)=0", "x*exp(x)=1",
            "x^2=exp(x)",
        ).forEach { eq ->
            r.check("solve $eq then substitute back", "every root satisfies it") {
                satisfies(eq, solveEquation(eq).result)
            }
        }

        // --- equations with other letters, solved symbolically ------------------
        r.check("ax=b solved for x", "x = b/a") {
            val s = solveEquation("a*x=b").result
            s.replace(" ", "").contains("x=b/a") to s
        }
        r.check("2x+c=0 solved for x", "x in terms of c") {
            val s = solveEquation("2x+c=0").result
            s.contains("c") to s
        }

        r.text("a tiny coefficient still gives a linear equation", "x = 2") {
            solveEquation("1e-15*x=2e-15").result
        }
        r.text("quadratic avoids cancellation for the small root", "x = -1000000000000 or x = -1e-12") {
            solveEquation("x^2+1e12*x+1=0").result
        }
        r.text("cancelled denominator still limits the domain", "All real x where x ≠ 0") {
            solveEquation("x/x=1").result
        }
        r.text("cancelled denominator excludes a candidate", "No solution. A candidate made a denominator zero.") {
            solveEquation("x/x+x=1").result
        }
        r.text("degree-mode periodic solutions", "x = 15 + 180k  or  x = 75 + 180k  (k ∈ ℤ)") {
            runAction(Action.SOLVE, "sin(2x)=1/2", Angle.DEG).result
        }

        // --- malformed equations must be refused -------------------------------
        r.rejects("no equals sign") { solveEquation("2x+3") }
        r.rejects("two equals signs") { solveEquation("1=2=3") }
        r.rejects("empty left side") { solveEquation("=5") }
        r.rejects("empty right side") { solveEquation("x=") }
    }
}
