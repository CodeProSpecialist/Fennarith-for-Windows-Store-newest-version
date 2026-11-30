package com.fennarith.solver.engine

import kotlin.math.*

private val BASE: Map<String, List<Kind>> by lazy {
    KINDS_A + KINDS_B + KINDS_C + KINDS_D + KINDS_E + KINDS_F + KINDS_G + KINDS_H + KINDS_I + KINDS_J + KINDS_K +
        KINDS_L + KINDS_M + KINDS_N + KINDS_O + KINDS_P + KINDS_Q + KINDS_R + KINDS_S + KINDS_T + KINDS_U + KINDS_V
}

/** Capstone courses review formulas from across the major, each a different one. */
private fun review(vararg picks: Pair<String, String>): List<Kind> = picks.map { (course, topic) ->
    BASE.getValue(course).first { it.topic == topic }
}

internal val KINDS_W: Map<String, List<Kind>> by lazy { mapOf(
    "Senior Seminar" to review(
        "Real Analysis I" to "Geometric series sum", "Complex Analysis" to "Residue theorem", "Abstract Algebra I" to "Order of a permutation",
        "Topology" to "Genus from χ", "Number Theory" to "Euler's totient", "Linear Algebra" to "Cramer's rule",
        "Ordinary Differential Equations" to "Integrating factor", "Probability Theory" to "Bayes' theorem", "Combinatorics" to "Catalan numbers",
        "Graph Theory" to "Cayley's formula", "Fourier Analysis" to "Parseval's identity", "Measure Theory" to "Cantor set measure",
        "Galois Theory" to "Cyclotomic Galois group", "Differential Geometry" to "Gauss–Bonnet", "Functional Analysis" to "Geometric series of an operator",
        "Calculus III" to "Green's theorem", "Algebraic Topology" to "Betti numbers of higher tori", "Advanced Calculus" to "Jacobian determinant",
        "Set Theory" to "Three-set inclusion–exclusion",
    ),
    "Undergraduate Research" to review(
        "Numerical Analysis" to "Newton's method step", "Numerical Analysis" to "Simpson's rule", "Scientific Computing" to "Speedup (Amdahl's law)",
        "Regression Analysis" to "Least-squares slope", "Regression Analysis" to "R²", "Mathematical Statistics I" to "Sample variance",
        "Mathematical Statistics II" to "t statistic", "Bayesian Statistics" to "Beta–binomial update", "Time Series" to "AR(1) forecast",
        "Stochastic Processes" to "Gambler's ruin probability", "Mathematical Modeling" to "Exponential model from two points", "Optimization" to "Gradient descent step",
        "Mathematical Biology" to "Herd immunity", "Dynamical Systems" to "Trace–determinant test", "Scientific Computing" to "Monte Carlo error",
        "Numerical Analysis" to "Romberg step", "Operations Research" to "Economic order quantity", "Linear Programming" to "Corner point evaluation",
        "Game Theory" to "Value of a zero-sum 2×2 game",
    ),
    "Senior Thesis" to review(
        "Introduction to Mathematical Proofs" to "Induction: sum of squares", "Introduction to Mathematical Proofs" to "Induction: sum of cubes", "Number Theory" to "Chinese remainder theorem",
        "Number Theory" to "Legendre symbol", "Abstract Algebra II" to "Tower law", "Abstract Algebra II" to "Multiplicative order mod p",
        "Representation Theory" to "Symmetric square", "Commutative Algebra" to "Tensor of cyclic groups", "Combinatorics" to "Burnside's lemma",
        "Combinatorics" to "Vandermonde's identity", "Coding Theory" to "Singleton bound", "Cryptography" to "RSA decryption exponent",
        "Design Theory" to "Projective plane of order n", "Projective Geometry" to "Cross-ratio", "Non-Euclidean Geometry" to "Hyperbolic triangle area",
        "Real Analysis II" to "Term-by-term integration", "Partial Differential Equations" to "Energy of a string", "Advanced Linear Algebra" to "Spectral theorem",
        "Mathematical Logic" to "Boolean functions",
    ),
    "History of Mathematics" to listOf(
        k("Babylonian square roots", "xₙ₊₁ = (xₙ + N/xₙ)/2") {
            q("One Babylonian step for √${m * m + 1} from x₀ = $m.", fr(2 * m * m + 1, 2 * m), "($m + ${m * m + 1}/$m)/2.")
        },
        k("Egyptian fractions", "1/n = 1/(n + 1) + 1/(n(n + 1))") {
            q("Split 1/$m into two unit fractions.", "1/${m + 1} + 1/${m * (m + 1)}", "Use the identity.")
        },
        k("Pythagorean triples (Euclid)", "(m² − n², 2mn, m² + n²)") {
            q("Euclid's triple from m = ${m + 1}, n = 1.", "(${(m + 1) * (m + 1) - 1}, ${2 * (m + 1)}, ${(m + 1) * (m + 1) + 1})", "Plug in.")
        },
        k("Archimedes' π bounds", "3 10/71 < π < 3 1/7") {
            q("How far is 22/7 above π, times $m?", d4(m * (22.0 / 7 - PI)), "22/7 − π ≈ 0.00126.")
        },
        k("Eratosthenes' Earth", "C = 360°/θ × distance") {
            q("Shadow angle 7.2°, distance ${m * 100} km. Earth's circumference?", "${50 * m * 100} km", "360/7.2 = 50.")
        },
        k("Fibonacci's rabbits", "Fₙ = Fₙ₋₁ + Fₙ₋₂") {
            var x = 0L; var y = 1L; repeat(m + 1) { val t = x + y; x = y; y = t }
            q("Rabbit pairs in month ${m + 1} (F₁ = F₂ = 1).", "$x", "Add the previous two months.")
        },
        k("Heron's method for area", "√(s(s−a)(s−b)(s−c))") {
            q("Triangle ${5 * m}, ${5 * m}, ${6 * m}. Area?", "${12 * m * m}", "s = ${8 * m}; √(${8 * m}·${3 * m}·${3 * m}·${2 * m}).")
        },
        k("Brahmagupta's formula", "√((s−a)(s−b)(s−c)(s−d))") {
            q("Cyclic quadrilateral with sides $m, $m, $m, $m. Area?", "${m * m}", "A square: s = ${2 * m}, √(${m}⁴).")
        },
        k("Al-Khwarizmi completing the square", "x² + bx = c → (x + b/2)² = c + b²/4") {
            q("Solve x² + ${2 * m}x = ${a * a + 2 * m * a}.", "x = $a (positive root)", "(x + $m)² = ${(a + m) * (a + m)}.")
        },
        k("Cardano's cubic", "x³ + px = q") {
            q("Solve x³ + ${m}x = ${a * a * a + m * a} (one real root).", "x = $a", "Check: $a³ + $m·$a.")
        },
        k("Napier's logarithms", "log(ab) = log a + log b") {
            q("log₁₀ 2 ≈ 0.30103. Find log₁₀ (2^$m).", d4(0.30103 * m), "$m·0.30103.")
        },
        k("Fermat's little theorem", "aᵖ ≡ a (mod p)") {
            val p = nthPrime(r % 8 + 2)
            q("Find ${m}^$p mod $p.", "${m % p}", "Fermat 1640.")
        },
        k("Euler's identity", "e^(iπ) + 1 = 0") {
            q("Find ${m}·(e^(iπ) + 1) + $a.", "$a", "e^(iπ) = −1.")
        },
        k("Gauss's schoolboy sum", "1 + 2 + … + n = n(n + 1)/2") {
            q("Find 1 + 2 + … + ${m * 10}.", "${m * 10 * (m * 10 + 1) / 2}", "Pair the ends.")
        },
        k("Pascal's triangle", "Row n holds C(n, k)") {
            q("Find entry $a of row ${m + a} in Pascal's triangle (from 0).", "${binomial(m + a, a)}", "C(${m + a}, $a).")
        },
        k("Newton's binomial series", "(1 + x)^(1/2) ≈ 1 + x/2") {
            q("Approximate √(1 + 1/${m * 10}).", d4(1 + 1.0 / (20 * m)), "1 + 1/${20 * m}.")
        },
        k("Euclid's algorithm", "gcd by remainders") {
            q("Find gcd(${m * 21}, ${m * 15}).", "${m * 3}", "${m * 21} = ${m * 15} + ${m * 6}, …")
        },
        k("Zeno's paradox", "1/2 + 1/4 + … = 1") {
            q("Sum $m·(1/2 + 1/4 + 1/8 + …).", "$m", "The series sums to 1.")
        },
        k("Liu Hui's π", "Polygon perimeter approximation") {
            val n = 6 * (1 shl (r % 6))
            q("Half the perimeter of a regular $n-gon inscribed in a unit circle (case $m).", d4(n * sin(PI / n)), "n·sin(π/n).")
        },
    ),
    "Mathematics for Secondary Teachers" to listOf(
        k("Order of operations", "PEMDAS") {
            q("Evaluate $m + $a × ${b}².", "${m + a * b * b}", "Power, then multiply, then add.")
        },
        k("Fraction addition", "a/b + c/d = (ad + bc)/bd") {
            q("Add 1/$m + 1/$a.", fr(m + a, m * a), "(${a} + $m)/${m * a}.")
        },
        k("Fraction division", "Multiply by the reciprocal") {
            q("Divide $a/$m by 1/$b.", fr(a * b, m), "$a/$m × $b.")
        },
        k("Percent change", "(new − old)/old") {
            q("From ${100 * m} to ${100 * m + m * a}. Percent change?", "$a%", "${m * a}/${100 * m}.")
        },
        k("Proportions", "a/b = c/d → ad = bc") {
            q("Solve $a/$m = x/${m * b}.", "${a * b}", "Cross-multiply.")
        },
        k("Slope-intercept form", "y = mx + b") {
            q("Line through (0, $a) with slope $m.", "y = ${m}x + $a", "Read off.")
        },
        k("Area of a rectangle", "A = lw") {
            q("Find the area of a $m by $a rectangle.", "${m * a}", "$m·$a.")
        },
        k("Perimeter", "P = 2(l + w)") {
            q("Find the perimeter of a $m by $a rectangle.", "${2 * (m + a)}", "2($m + $a).")
        },
        k("Volume of a rectangular prism", "V = lwh") {
            q("Find the volume of a $m×$a×$b box.", "${m * a * b}", "$m·$a·$b.")
        },
        k("Mean of a data set", "Sum/count") {
            q("Find the mean of $m, ${m + 2}, ${m + 4}, ${m + 6}.", "${m + 3}", "${4 * m + 12}/4.")
        },
        k("Probability with a die", "favorable/6") {
            val face = r % 6 + 1
            q("Roll die #$m. What is P(rolling at least $face)?", fr(7 - face, 6), "Faces $face through 6: ${7 - face} of 6.")
        },
        k("Exponent rules", "aᵐ·aⁿ = aᵐ⁺ⁿ") {
            q("Simplify x^$m·x^$a.", "x^${m + a}", "Add exponents.")
        },
        k("Scientific notation", "a × 10ⁿ") {
            q("Write ${a}${"0".repeat(m)} in scientific notation.", "$a × 10^$m", "Move the decimal $m places.")
        },
        k("Distributive property", "a(b + c) = ab + ac") {
            q("Expand $m(x + $a).", "${m}x + ${m * a}", "Multiply each term.")
        },
        k("Solving two-step equations", "Undo addition, then multiplication") {
            q("Solve ${m}x + $a = ${m * b + a}.", "x = $b", "Subtract $a, divide by $m.")
        },
        k("Pythagorean theorem", "a² + b² = c²") {
            q("Legs ${6 * m} and ${8 * m}. Hypotenuse?", "${10 * m}", "√(${36 * m * m} + ${64 * m * m}).")
        },
        k("Unit rate", "Divide total by quantity") {
            q("${m * a} miles in $a hours. Speed?", "$m mph", "${m * a}/$a.")
        },
        k("Simple interest", "I = Prt") {
            q("P = ${100 * m}, r = ${a}%, t = 2. Interest?", "${2 * m * a}", "${100 * m}·$a/100·2.")
        },
        k("Equivalent forms", "Fraction ↔ decimal ↔ percent") {
            q("Write $m/${4 * m} as a percent.", "25%", "$m/${4 * m} = 1/4 = 0.25.")
        },
    ),
) }
