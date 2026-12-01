package com.fennarith.solver.engine

import kotlin.math.*

internal val KINDS_B: Map<String, List<Kind>> = mapOf(
    "Precalculus" to listOf(
        k("Polynomial end behavior", "The leading term decides the ends") {
            q("Describe the end behavior of f(x) = −${a}x^${m} + ${b}x.", if (m % 2 == 0) "down on both ends" else "up on the left, down on the right",
                "Leading term −${a}x^$m: degree $m is ${if (m % 2 == 0) "even" else "odd"}, coefficient negative.")
        },
        ke("Rational roots", { "Solve x^3 - ${m + 1}x^2 + ${m}x = 0." }) { solveEquation("x^3 - ${m + 1}x^2 + ${m}x = 0") },
        k("Remainder theorem", "f(x) ÷ (x − c) leaves remainder f(c)") {
            q("Find the remainder when x³ + ${a}x − $b is divided by x − $m.", "${m * m * m + a * m - b}", "f($m) = $m³ + $a·$m − $b.")
        },
        k("Logarithm laws", "log(xy) = log x + log y") {
            q("Expand and evaluate log₂(${1 shl (r % 10 + 1)}·$m) − log₂($m).", "${r % 10 + 1}", "log₂(${1 shl (r % 10 + 1)}) + log₂ $m − log₂ $m.", "log₂(${1 shl (r % 10 + 1)}) = ${r % 10 + 1}.")
        },
        k("Logarithmic equations", "log x + log y = log(xy)") {
            q("Solve log(x) + log($m) = log(${m * a}).", "x = $a", "Combine: log(${m}x) = log(${m * a}).", "So ${m}x = ${m * a}.")
        },
        k("Half-life", "N = N₀(1/2)^(t/h)") {
            q("A ${100 * a} g sample has half-life $m years. How much is left after ${2 * m} years?", d(100.0 * a / 4), "t/h = ${2 * m}/$m = 2.", "N = ${100 * a}·(1/2)² .")
        },
        k("Domain of a rational function", "Exclude zeros of the denominator") {
            q("Find the domain of f(x) = $a/(x² − ${m * m}).", "all real x except ±$m", "x² − ${m * m} = 0 at x = ±$m.")
        },
        k("Horizontal asymptotes", "Equal degrees: y = ratio of leading coefficients") {
            q("Find the horizontal asymptote of (${a}x² + 1)/(${m}x² − $b).", "y = ${fr(a, m)}", "Both degrees are 2.", "y = $a/$m.")
        },
        k("Vertical asymptotes", "Zeros of the reduced denominator") {
            q("Find the vertical asymptote of (x + $a)/(x − $m).", "x = $m", "The denominator is zero at x = $m and the numerator is ${m + a} there.")
        },
        k("Matrix determinant 2×2", "det = ad − bc") {
            q("Find det [[$m, $a], [$b, ${c}]].", "${m * c - a * b}", "ad = $m·$c = ${m * c}.", "bc = $a·$b = ${a * b}.")
        },
        k("Binomial theorem", "Coefficient of xᵏ in (x + y)ⁿ is C(n, k)·yⁿ⁻ᵏ") {
            val n = a + 3
            q("Find the coefficient of x² in (x + $m)^$n.", "${binomial(n, 2) * m.toBigInteger().pow(n - 2)}", "C($n, 2) = ${binomial(n, 2)}.", "Multiply by $m^${n - 2}.")
        },
        k("Complex numbers: modulus", "|a + bi| = √(a² + b²)") {
            q("Find |${3 * m} + ${4 * m}i|.", "${5 * m}", "√(${9 * m * m} + ${16 * m * m}).")
        },
        k("Complex multiplication", "(a + bi)(c + di) = (ac − bd) + (ad + bc)i") {
            q("Multiply ($m + ${a}i)($b − i).", "${m * b + a} + ${a * b - m}i".replace("+ -", "− "), "Real: $m·$b − ($a)(−1) = ${m * b + a}.", "Imaginary: $m·(−1) + $a·$b = ${a * b - m}.")
        },
        k("Conic: circle center and radius", "(x − h)² + (y − k)² = r²") {
            q("Find the center and radius of x² + y² − ${2 * a}x − ${2 * m}y + ${a * a + m * m - b * b} = 0.", "center ($a, $m), radius $b", "Complete the square in x and y.", "(x − $a)² + (y − $m)² = $b².")
        },
        k("Ellipse foci", "c² = a² − b²") {
            val big = m + 3; val small = 3
            q("Find c for the ellipse x²/${big * big} + y²/9 = 1.", d4(sqrt((big * big - 9).toDouble())), "c² = ${big * big} − 9 = ${big * big - 9}.")
        },
        k("Sequences: nth term", "aₙ = a₁ + (n − 1)d") {
            q("Find the ${m}th term of $a, ${a + b}, ${a + 2 * b}, …", "${a + (m - 1) * b}", "a₁ = $a, d = $b.", "a₍$m₎ = $a + ${m - 1}·$b.")
        },
        k("Piecewise evaluation", "Use the piece whose condition holds") {
            q("f(x) = x² for x < $m and ${a}x + 1 for x ≥ $m. Find f($m).", "${a * m + 1}", "x = $m satisfies x ≥ $m.", "f($m) = $a·$m + 1.")
        },
        k("Average rate of change", "(f(b) − f(a))/(b − a)") {
            q("Find the average rate of change of f(x) = x² on [$a, ${a + m}].", "${2 * a + m}", "f(${a + m}) − f($a) = ${(a + m) * (a + m) - a * a}.", "Divide by $m.")
        },
        k("Vectors: magnitude", "|v| = √(x² + y²)") {
            q("Find the magnitude of ⟨${5 * m}, ${12 * m}⟩.", "${13 * m}", "√(${25 * m * m} + ${144 * m * m}).")
        },
    ),
    "Analytic Geometry" to listOf(
        k("Point-to-line distance", "d = |Ax₀ + By₀ + C|/√(A² + B²)") {
            q("Find the distance from ($m, $a) to 3x + 4y − $b = 0.", fr(abs(3 * m + 4 * a - b), 5), "|3·$m + 4·$a − $b| = ${abs(3 * m + 4 * a - b)}.", "√(9 + 16) = 5.")
        },
        k("Parallel lines", "Parallel lines share a slope") {
            q("Find the line through (0, $m) parallel to y = ${a}x − $b.", "y = ${a}x + $m", "Slope $a.", "Intercept $m.")
        },
        k("Perpendicular slopes", "m₁·m₂ = −1") {
            q("Find the slope perpendicular to a line of slope $m/$a.", fr(-a, m), "Negative reciprocal of $m/$a.")
        },
        k("Parabola focus", "x² = 4py has focus (0, p)") {
            q("Find the focus of x² = ${4 * m}y.", "(0, $m)", "4p = ${4 * m}, so p = $m.")
        },
        k("Parabola directrix", "y² = 4px has directrix x = −p") {
            q("Find the directrix of y² = ${4 * m}x.", "x = −$m", "4p = ${4 * m}, so p = $m.")
        },
        k("Hyperbola asymptotes", "x²/a² − y²/b² = 1 has asymptotes y = ±(b/a)x") {
            q("Find the asymptotes of x²/${a * a} − y²/${m * m} = 1.", "y = ±" + (if (fr(m, a) == "1") "x" else "(${fr(m, a)})x"), "a = $a, b = $m.")
        },
        k("Eccentricity of an ellipse", "e = c/a, c² = a² − b²") {
            val big = (m + 3).toDouble()
            q("Find the eccentricity of x²/${(m + 3) * (m + 3)} + y²/9 = 1.", d4(sqrt(big * big - 9) / big), "c = √(${(m + 3) * (m + 3)} − 9).", "e = c/${m + 3}.")
        },
        k("Triangle area from vertices", "Area = ½|x₁(y₂ − y₃) + x₂(y₃ − y₁) + x₃(y₁ − y₂)|") {
            q("Find the area of the triangle (0, 0), ($m, 0), ($a, $b).", fr(m * b, 2), "½|0 + $m·$b + 0|.")
        },
        k("Section formula", "P = ((mx₂ + nx₁)/(m + n), (my₂ + ny₁)/(m + n))") {
            q("Find the point dividing (0, 0) to (${3 * m}, ${3 * a}) in the ratio 1 : 2.", "($m, $a)", "x = (1·${3 * m} + 2·0)/3.", "y = (1·${3 * a} + 0)/3.")
        },
        k("Angle between lines", "tan θ = |(m₂ − m₁)/(1 + m₁m₂)|") {
            q("Find the acute angle between slopes $m and 0.", d4(Math.toDegrees(atan(m.toDouble()))) + "°", "tan θ = |$m − 0|/(1 + 0).")
        },
        k("Circle tangent length", "L = √(d² − r²)") {
            q("Find the tangent length from (${m + a}, 0) to x² + y² = ${a * a}.", d4(sqrt(((m + a) * (m + a) - a * a).toDouble())), "d = ${m + a}, r = $a.", "L = √(${(m + a) * (m + a)} − ${a * a}).")
        },
        k("3-D distance", "d = √(Δx² + Δy² + Δz²)") {
            q("Find the distance from (0,0,0) to (${2 * m}, ${3 * m}, ${6 * m}).", "${7 * m}", "√(${4 * m * m} + ${9 * m * m} + ${36 * m * m}).")
        },
        k("Plane through a point", "A(x − x₀) + B(y − y₀) + C(z − z₀) = 0") {
            q("Find the plane with normal ⟨1, 2, 3⟩ through ($m, 0, $a).", "x + 2y + 3z = ${m + 3 * a}", "1(x − $m) + 2y + 3(z − $a) = 0.")
        },
        k("Rotation of axes", "cot 2θ = (A − C)/B") {
            q("Find the rotation angle that removes the xy-term from ${m}x² + ${2 * m}xy + ${m}y² = 1.", "45°", "A = C, so cot 2θ = 0.", "2θ = 90°.")
        },
        k("Polar circle", "r = 2a cos θ is a circle of radius a") {
            q("Find the radius and center of r = ${2 * m} cos θ.", "radius $m, center ($m, 0)", "r² = ${2 * m}r cos θ gives x² + y² = ${2 * m}x.")
        },
        k("Parametric line", "x = x₀ + at, y = y₀ + bt") {
            q("Eliminate t: x = $m + ${a}t, y = ${b}t.", if (b == a) "y = x − $m" else "y = ${fr(b, a)}(x − $m)", "t = (x − $m)/$a.", "Substitute into y.")
        },
        k("Collinearity", "Three points are collinear when the area is 0") {
            q("Find k so (0, 0), (1, $m), (${a}, k) are collinear.", "${a * m}", "Slope from the first two is $m.", "k = $m·$a.")
        },
        k("Centroid", "G = ((x₁ + x₂ + x₃)/3, (y₁ + y₂ + y₃)/3)") {
            q("Find the centroid of (0, 0), (${3 * m}, 0), (0, ${3 * a}).", "($m, $a)", "x: ${3 * m}/3.", "y: ${3 * a}/3.")
        },
        k("Ellipse area", "A = πab") {
            q("Find the area of x²/${m * m} + y²/${a * a} = 1.", "${m * a}π", "Semi-axes $m and $a.")
        },
    ),
    "Calculus I" to listOf(
        ke("Power rule", { "Differentiate x^$m + ${a}x^2." }) { explainDerivative("x^$m + ${a}x^2") },
        ke("Chain rule", { "Differentiate sin(${m}x^2)." }) { explainDerivative("sin(${m}x^2)") },
        ke("Quotient rule", { "Differentiate x/(x + $m)." }) { explainDerivative("x/(x + $m)") },
        ke("Exponential derivatives", { "Differentiate exp(${m}x)·x." }) { explainDerivative("exp(${m}x)*x") },
        ke("Logarithmic derivatives", { "Differentiate ln(x^2 + $m)." }) { explainDerivative("ln(x^2 + $m)") },
        k("Limits by factoring", "Factor, cancel, then substitute") {
            q("Find the limit of (x^2 - ${m * m})/(x - $m) as x → $m.", "${2 * m}", "Substituting gives 0/0, so factor: x² − ${m * m} = (x − $m)(x + $m).", "Cancel x − $m to get x + $m.", "Substitute x = $m: $m + $m = ${2 * m}.")
        },
        ke("Trig limits", { "Find the limit of sin(${m}x)/x as x → 0." }) { explainLimit("sin(${m}x)/x", "0") },
        k("Tangent line", "y − f(a) = f′(a)(x − a)") {
            q("Find the tangent line to y = x² at x = $m.", "y = ${2 * m}x − ${m * m}", "f($m) = ${m * m}, f′($m) = ${2 * m}.", "y − ${m * m} = ${2 * m}(x − $m).")
        },
        k("Critical points", "Set f′(x) = 0") {
            q("Find the critical points of f(x) = x³ − ${3 * m * m}x.", "x = ±$m", "f′(x) = 3x² − ${3 * m * m}.", "x² = ${m * m}.")
        },
        k("Related rates: circle", "dA/dt = 2πr·dr/dt") {
            q("A circle's radius grows at $a cm/s. How fast is the area growing when r = $m cm?", "${2 * m * a}π cm²/s", "dA/dt = 2π·$m·$a.")
        },
        k("Optimization: fence", "Maximize A = x(P/2 − x)") {
            q("Find the largest rectangle area with perimeter ${4 * m}.", "${m * m}", "A = x(${2 * m} − x), maximum at x = $m.", "A = $m².")
        },
        ke("Definite integrals", { "Evaluate the integral of x^2 + $m from 0 to $a." }) { definiteIntegral("x^2 + $m", 0.0, a.toDouble()) },
        ke("Antiderivatives", { "Integrate ${m}x^3 - cos(x)." }) { explainIntegral("${m}x^3 - cos(x)") },
        ke("u-substitution", { "Integrate x*exp(${m}x^2)." }) { explainIntegral("x*exp(${m}x^2)") },
        k("Mean value theorem", "f′(c) = (f(b) − f(a))/(b − a)") {
            q("Find c for f(x) = x² on [0, ${2 * m}].", "c = $m", "Average slope = ${4 * m * m}/${2 * m} = ${2 * m}.", "2c = ${2 * m}.")
        },
        k("Second derivative test", "f″ > 0 means a minimum") {
            q("Classify x = 0 for f(x) = ${m}x² + $a.", "minimum", "f″(x) = ${2 * m} > 0.")
        },
        k("Average value", "f_avg = (1/(b − a))∫ f dx") {
            q("Find the average value of f(x) = x on [0, ${2 * m}].", "$m", "∫₀^${2 * m} x dx = ${2 * m * m}.", "Divide by ${2 * m}.")
        },
        k("Linear approximation", "f(x) ≈ f(a) + f′(a)(x − a)") {
            q("Approximate √${m * m + 1} using √x at a = ${m * m}.", d4(m + 1.0 / (2 * m)), "f(${m * m}) = $m, f′ = 1/(2·$m).", "$m + 1/${2 * m}.")
        },
        k("Fundamental theorem", "d/dx ∫ₐˣ f(t) dt = f(x)") {
            q("Find d/dx of ∫₀ˣ (t² + $m) dt.", "x² + $m", "The derivative undoes the integral.")
        },
    ),
)
