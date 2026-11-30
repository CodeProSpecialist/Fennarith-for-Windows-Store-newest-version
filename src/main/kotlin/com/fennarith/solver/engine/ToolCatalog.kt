package com.fennarith.solver.engine

/** A structured calculator: labelled inputs plus the function that runs them. */
data class Tool(
    val id: String,
    val name: String,
    val group: String,
    val blurb: String,
    val fields: List<Field>,
    val choices: List<String> = emptyList(),
    val compute: (List<String>, String) -> Work,
) {
    data class Field(val label: String, val initial: String = "", val multiline: Boolean = false)
}

private fun n(list: List<String>, i: Int) = list.getOrElse(i) { "" }
private fun d(list: List<String>, i: Int): Double {
    val input = n(list, i)
    return input.trim().toDoubleOrNull()?.takeIf { it.isFinite() }
        ?: (tryEval(input) as? EvalResult.Ok)?.value ?: fail("“$input” is not a finite number.")
}

val TOOLS: List<Tool> = listOf(
    Tool(
        "binomial", "Exact binomial coefficient", "Discrete mathematics",
        "Count k-element subsets of an n-element set.",
        listOf(Tool.Field("n", "100"), Tool.Field("k", "50")),
    ) { f, _ -> binomialWork(n(f, 0), n(f, 1)) },

    Tool(
        "modular-power", "Modular power", "Number theory",
        "Compute a power modulo a positive integer.",
        listOf(Tool.Field("Base", "17"), Tool.Field("Exponent", "10001"), Tool.Field("Modulus", "1009")),
    ) { f, _ -> modularPowerWork(n(f, 0), n(f, 1), n(f, 2)) },

    Tool(
        "exact-det", "Exact integer determinant", "Linear algebra",
        "Compute the determinant of a square integer matrix.",
        listOf(Tool.Field("Matrix rows", "0 2 1\n3 1 0\n1 0 4", multiline = true)),
    ) { f, _ -> integerDeterminantWork(n(f, 0)) },

    Tool(
        "dec2frac", "Decimal to fraction", "Numbers",
        "Turns a decimal into a reduced fraction, repeating decimals included.",
        listOf(Tool.Field("Decimal", "0.1(6)")),
    ) { f, _ -> decimalToFraction(n(f, 0)) },

    Tool(
        "frac2dec", "Fraction to decimal", "Numbers",
        "Long division, with the repeating block marked.",
        listOf(Tool.Field("Fraction or mixed number", "5/6")),
    ) { f, _ -> fractionToDecimal(n(f, 0)) },

    Tool(
        "primes", "Prime factorisation", "Numbers",
        "Breaks a whole number into its prime factors.",
        listOf(Tool.Field("Whole number", "360")),
    ) { f, _ -> factorInteger(n(f, 0)) },

    Tool(
        "gcd", "GCD and LCM", "Numbers",
        "Euclid's algorithm, step by step.",
        listOf(Tool.Field("a", "48"), Tool.Field("b", "180")),
    ) { f, _ -> gcdLcm(n(f, 0), n(f, 1)) },

    Tool(
        "base", "Base conversion", "Numbers",
        "Any base from 2 through 36.",
        listOf(Tool.Field("Value", "255"), Tool.Field("From base", "10"), Tool.Field("To base", "16")),
    ) { f, _ -> baseConvert(n(f, 0), n(f, 1), n(f, 2)) },

    Tool(
        "triangle-sss", "Triangle from three sides", "Geometry",
        "Find area, perimeter and all three interior angles.",
        listOf(Tool.Field("a", "3"), Tool.Field("b", "4"), Tool.Field("c", "5")),
    ) { f, _ -> triangleSSS(d(f, 0), d(f, 1), d(f, 2)) },

    Tool(
        "system2", "Two-equation system", "Algebra",
        "a₁x + b₁y = c₁ and a₂x + b₂y = c₂, by scaled elimination.",
        listOf(
            Tool.Field("a₁", "1"), Tool.Field("b₁", "1"), Tool.Field("c₁", "5"),
            Tool.Field("a₂", "1"), Tool.Field("b₂", "-1"), Tool.Field("c₂", "1"),
        ),
    ) { f, _ -> solveSystem(n(f, 0), n(f, 1), n(f, 2), n(f, 3), n(f, 4), n(f, 5)) },

    Tool(
        "system3", "Three-equation system", "Algebra",
        "Gauss–Jordan elimination on a 3×3 augmented matrix.",
        listOf(
            Tool.Field("Row 1 (a b c | d)", "1 1 1 6"),
            Tool.Field("Row 2 (a b c | d)", "2 -1 1 3"),
            Tool.Field("Row 3 (a b c | d)", "1 2 -1 2"),
        ),
    ) { f, _ ->
        val rows = (0..2).map { i ->
            n(f, i).trim().split(Regex("[\\s,|]+")).filter { it.isNotEmpty() }.map { s ->
                s.toDoubleOrNull() ?: fail("“$s” is not a number.")
            }
        }
        solveLinearSystem(rows)
    },

    Tool(
        "explog", "Exponential and log equations", "Algebra",
        "Forms like 2^(x+1) = 32 and log(2x+1) = 1.",
        listOf(Tool.Field("Equation", "2^(x+1)=32")),
    ) { f, _ -> solveExpLog(n(f, 0)) },

    Tool(
        "factorq", "Factor a quadratic", "Algebra",
        "From ax² + bx + c to a product of linear factors.",
        listOf(Tool.Field("a", "1"), Tool.Field("b", "-5"), Tool.Field("c", "6")),
    ) { f, _ -> factorQuadratic(n(f, 0), n(f, 1), n(f, 2)) },

    Tool(
        "inequality", "Inequality", "Algebra",
        "Linear and polynomial inequalities, with a sign chart.",
        listOf(Tool.Field("Inequality", "x^2-4>0")),
    ) { f, _ -> inequalityWork(n(f, 0)) },

    Tool(
        "sequence", "Sequences and series", "Algebra",
        "The nth term and the sum of the first n terms.",
        listOf(Tool.Field("First term", "2"), Tool.Field("Difference or ratio", "3"), Tool.Field("n", "10")),
        choices = listOf("Arithmetic", "Geometric"),
    ) { f, c -> sequenceWork(if (c == "Geometric") "geo" else "arith", n(f, 0), n(f, 1), n(f, 2)) },

    Tool(
        "growth", "Compound growth", "Algebra",
        "A = P(1 + r/m)^(mt), or continuous A = Pe^(rt).",
        listOf(
            Tool.Field("Principal", "1000"), Tool.Field("Rate %", "5"),
            Tool.Field("Years", "10"), Tool.Field("Compounds per year", "12"),
        ),
        choices = listOf("Periodic", "Continuous"),
    ) { f, c -> growthWork(n(f, 0), n(f, 1), n(f, 2), n(f, 3), if (c == "Continuous") "cont" else "n") },

    Tool(
        "system-n", "Linear system", "Linear algebra",
        "Enter one augmented row per line. Put the constant last.",
        listOf(Tool.Field("Augmented matrix", "1 0 0 0 | 1\n0 1 0 0 | 2\n0 0 1 0 | 3\n0 0 0 1 | 4", multiline = true)),
    ) { f, _ ->
        val rows = n(f, 0).lineSequence().filter(String::isNotBlank).take(33).map { line ->
            line.trim().split(Regex("[\\s,|]+")).map { value ->
                value.toDoubleOrNull() ?: fail("“$value” is not a number.")
            }
        }.toList()
        if (rows.size > 32) fail("Enter up to 32 equations.")
        solveLinearSystem(rows)
    },

    Tool(
        "matrix", "2×2 matrix", "Linear algebra",
        "Add, multiply, determinant, inverse, transpose, trace and eigenvalues.",
        listOf(
            Tool.Field("A (a b c d)", "1 2 3 4"),
            Tool.Field("B (a b c d)", "1 0 0 1"),
        ),
        choices = listOf("Determinant", "Inverse", "Multiply", "Add", "Subtract", "Transpose", "Trace", "Eigenvalues"),
    ) { f, c ->
        fun mat(s: String): List<Double> {
            val parts = s.trim().split(Regex("[\\s,;]+")).filter { it.isNotEmpty() }
            if (parts.size != 4) fail("A 2×2 matrix needs four numbers, like 1 2 3 4.")
            return parts.map { it.toDoubleOrNull() ?: fail("“$it” is not a number.") }
        }
        val op = when (c) {
            "Inverse" -> "inv"; "Multiply" -> "mul"; "Add" -> "add"; "Subtract" -> "sub"
            "Transpose" -> "transpose"; "Trace" -> "trace"; "Eigenvalues" -> "eigen"
            else -> "det"
        }
        matrixWork(op, mat(n(f, 0)), mat(n(f, 1)))
    },

    Tool(
        "vector", "Vectors", "Linear algebra",
        "Add, subtract, dot, cross and magnitude in three dimensions.",
        listOf(Tool.Field("u (x y z)", "1 2 3"), Tool.Field("v (x y z)", "4 5 6")),
        choices = listOf("Dot", "Cross", "Add", "Subtract", "Magnitude of u"),
    ) { f, c ->
        fun vec(s: String): List<Double> {
            val parts = s.trim().split(Regex("[\\s,]+")).filter { it.isNotEmpty() }
            if (parts.size != 3) fail("A vector here needs three numbers, like 1 2 3.")
            return parts.map { it.toDoubleOrNull() ?: fail("“$it” is not a number.") }
        }
        val op = when (c) {
            "Cross" -> "cross"; "Add" -> "add"; "Subtract" -> "sub"; "Magnitude of u" -> "mag"
            else -> "dot"
        }
        vectorWork(op, vec(n(f, 0)), vec(n(f, 1)))
    },

    Tool(
        "complex", "Complex numbers", "Linear algebra",
        "Arithmetic on a + bi, plus the polar form.",
        listOf(
            Tool.Field("a (real of z₁)", "1"), Tool.Field("b (imaginary of z₁)", "2"),
            Tool.Field("c (real of z₂)", "3"), Tool.Field("d (imaginary of z₂)", "4"),
        ),
        choices = listOf("Multiply", "Divide", "Add", "Subtract", "Conjugate z₁", "Polar form of z₁"),
    ) { f, c ->
        val op = when (c) {
            "Divide" -> "div"; "Add" -> "add"; "Subtract" -> "sub"
            "Conjugate z₁" -> "conj"; "Polar form of z₁" -> "polar"; else -> "mul"
        }
        complexWork(op, d(f, 0), d(f, 1), d(f, 2), d(f, 3))
    },

    Tool(
        "stats", "Statistics", "Data",
        "One-variable summary, or a least-squares line from x y pairs.",
        listOf(Tool.Field("Data, one value or x y pair per line", "2\n4\n4\n4\n5\n5\n7\n9", multiline = true)),
    ) { f, _ -> statsWork(n(f, 0)) },

    Tool(
        "integral", "Definite integral", "Calculus",
        "Signed area by adaptive Simpson's rule.",
        listOf(Tool.Field("f(x)", "x^2"), Tool.Field("From", "0"), Tool.Field("To", "3")),
    ) { f, _ -> definiteIntegral(n(f, 0), d(f, 1), d(f, 2)) },

    Tool(
        "limit", "Limit", "Calculus",
        "Two-sided limits, including as x runs to infinity.",
        listOf(Tool.Field("f(x)", "sin(x)/x"), Tool.Field("x approaches", "0")),
    ) { f, _ -> explainLimit(n(f, 0), n(f, 1)) },

    Tool(
        "deriv2", "Second derivative", "Calculus",
        "Differentiate twice, for concavity and inflection points.",
        listOf(Tool.Field("f(x)", "x^3-3x")),
    ) { f, _ -> explainSecondDerivative(n(f, 0)) },

    Tool(
        "improper", "Improper integral", "Calculus",
        "Infinite limits or a blow-up inside: converges or diverges, and the value.",
        listOf(Tool.Field("f(x)", "1/x^2"), Tool.Field("From (number or -inf)", "1"), Tool.Field("To (number or inf)", "inf")),
    ) { f, _ -> improperIntegral(n(f, 0), n(f, 1), n(f, 2)) },

    Tool(
        "series", "Infinite series", "Calculus",
        "Convergence tests (geometric, ratio, p-series, alternating, integral) and the sum.",
        listOf(Tool.Field("Term aₙ in n", "1/n^2"), Tool.Field("Start n at", "1")),
    ) { f, _ -> seriesWork(n(f, 0), n(f, 1)) },

    Tool(
        "radius", "Power series interval", "Calculus",
        "Radius and interval of convergence of Σ cₙ(x − a)ⁿ, endpoints tested.",
        listOf(Tool.Field("Coefficient cₙ in n", "1/(n*3^n)"), Tool.Field("Center a", "0")),
    ) { f, _ -> radiusWork(n(f, 0), n(f, 1)) },

    Tool(
        "taylor", "Taylor polynomial", "Calculus",
        "Coefficients f⁽ᵏ⁾(a)/k! up to the chosen order.",
        listOf(Tool.Field("f(x)", "exp(x)"), Tool.Field("Center a", "0"), Tool.Field("Order", "6")),
    ) { f, _ -> taylorWork(n(f, 0), n(f, 1), n(f, 2)) },

    Tool(
        "calc2app", "Integral applications", "Calculus",
        "Arc length, volumes of revolution, surface area, polar area and parametric length.",
        listOf(Tool.Field("f(x), r(θ), or x(t); y(t)", "sqrt(x)"), Tool.Field("From", "0"), Tool.Field("To", "4")),
        choices = listOf("Arc length", "Volume about x-axis", "Volume about y-axis", "Surface area", "Polar area", "Polar arc length", "Parametric length"),
    ) { f, c ->
        val kind = when (c) {
            "Volume about x-axis" -> "volx"; "Volume about y-axis" -> "voly"; "Surface area" -> "surf"
            "Polar area" -> "polar"; "Polar arc length" -> "polararc"; "Parametric length" -> "param"; else -> "arc"
        }
        calcTwoApplication(kind, n(f, 0), n(f, 1), n(f, 2))
    },
)
