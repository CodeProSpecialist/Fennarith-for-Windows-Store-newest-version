package com.fennarith.solver.engine

import kotlin.math.*

internal val KINDS_H: Map<String, List<Kind>> = mapOf(
    "Real Analysis II" to listOf(
        k("Uniform limit", "sup|fₙ − f| → 0") {
            q("fₙ(x) = x/(n·$m) on [0, 1]. Find sup|fₙ| at n = $a.", fr(1, a * m), "The sup is at x = 1.")
        },
        k("Pointwise limit of xⁿ", "xⁿ → 0 on [0, 1), 1 at x = 1") {
            q("Find lim (1 − 1/$m)ⁿ as n → ∞.", "0", "0 ≤ 1 − 1/$m < 1.")
        },
        k("Power series radius", "R = 1/limsup |cₙ|^(1/n)") {
            q("Find the radius of Σ $m^n xⁿ.", "1/$m", "|cₙ|^(1/n) = $m.")
        },
        k("Term-by-term integration", "∫ Σ = Σ ∫ for uniform convergence") {
            q("Integrate Σ_{n≥0} xⁿ from 0 to 1/$m.", d4(ln(m / (m - 1.0))), "Σ xⁿ = 1/(1 − x).", "∫₀^(1/$m) dx/(1 − x) = ln($m/${m - 1}).")
        },
        k("Riemann integrability of a step function", "∫ = Σ height × width") {
            q("Integrate f = $m on [0, 1) and $a on [1, 3].", "${m + 2 * a}", "$m·1 + $a·2.")
        },
        k("Lebesgue dominated convergence", "|fₙ| ≤ g integrable") {
            q("Find lim ∫₀¹ x^n·$m dx.", "0", "∫ = $m/(n + 1) → 0.")
        },
        k("Fundamental theorem (FTC II)", "∫ₐᵇ f′ = f(b) − f(a)") {
            q("Find ∫₀^$m 2x dx.", "${m * m}", "x² from 0 to $m.")
        },
        k("Metric space distance", "d(x, y) = max|xᵢ − yᵢ|") {
            q("Find the sup-metric distance between ($m, 0) and (0, $a).", "${max(m, a)}", "max($m, $a).")
        },
        k("Taxicab metric", "d = Σ|xᵢ − yᵢ|") {
            q("Find the taxicab distance from (0, 0) to ($m, $a).", "${m + a}", "$m + $a.")
        },
        k("Contraction mapping", "x* = lim gⁿ(x₀)") {
            q("Find the fixed point of g(x) = x/2 + $m.", "${2 * m}", "x = x/2 + $m.")
        },
        k("Lipschitz constant", "sup|f′|") {
            q("Find the Lipschitz constant of sin(${m}x).", "$m", "|${m}cos(${m}x)| ≤ $m.")
        },
        k("Improper Riemann integral", "∫₁^∞ x^(−p) = 1/(p − 1)") {
            q("Evaluate ∫₁^∞ x^(−$m) dx.", fr(1, m - 1), "1/($m − 1).")
        },
        k("Weierstrass M-test", "Σ Mₙ converges") {
            q("Does Σ cos(nx)/n^$m converge uniformly?", "yes", "Mₙ = 1/n^$m, a convergent p-series.")
        },
        k("Equicontinuity", "Common Lipschitz bound") {
            q("Find a common Lipschitz bound for {sin(x + n)/$m}.", fr(1, m), "|derivative| ≤ 1/$m.")
        },
        k("Compactness (Heine–Borel)", "Closed and bounded in ℝⁿ") {
            q("Is [0, $m] × [0, $a] compact?", "yes", "Closed and bounded.")
        },
        k("Open cover of (0, 1)", "No finite subcover of (1/n, 1)") {
            q("How many of the sets (1/n, 1), n = 2..${m + 1}, contain 1/${m + 2}?", "0", "1/${m + 2} < 1/n for every n ≤ ${m + 1}.")
        },
        k("Mean value inequality", "|f(b) − f(a)| ≤ M|b − a|") {
            q("Bound |sin($m) − sin(0)| with the MVT.", "$m", "|cos| ≤ 1, times $m.")
        },
        k("Differentiating a series", "d/dx Σ xⁿ/n! = Σ xⁿ/n!") {
            q("Find the derivative of Σ xⁿ/n! at x = ln $m.", "$m", "The series is eˣ.")
        },
        k("Arzelà–Ascoli bound", "Uniformly bounded and equicontinuous") {
            q("Bound |fₙ| for fₙ(x) = $m·sin(nx)/n on [0, 1].", "$m", "|sin| ≤ 1 and n ≥ 1.")
        },
    ),
    "Complex Analysis" to listOf(
        k("Modulus", "|a + bi| = √(a² + b²)") {
            q("Find |${3 * m} − ${4 * m}i|.", "${5 * m}", "√(${9 * m * m} + ${16 * m * m}).")
        },
        k("Argument", "arg z = atan2(b, a)") {
            q("Find arg($m + ${m}i).", "π/4", "Equal parts give 45°.")
        },
        k("Euler's formula", "e^(iθ) = cos θ + i sin θ") {
            q("Find ${m}e^(iπ).", "−$m", "e^(iπ) = −1.")
        },
        k("De Moivre's theorem", "(cos θ + i sin θ)ⁿ = cos nθ + i sin nθ") {
            q("Find $m·(1 + i)^${2 * a}.", run { val p = m * (1L shl a); when (a % 4) { 0 -> "$p"; 1 -> "${p}i"; 2 -> "−$p"; else -> "−${p}i" } },
                "(1 + i)² = 2i.", "(2i)^$a = 2^$a·i^$a.", "Multiply by $m.")
        },
        k("Roots of unity", "z = e^(2πik/n)") {
            q("How many ${m}th roots of unity are there, and what is their sum?", "$m roots, sum 0", "They are evenly spaced.")
        },
        k("Cauchy–Riemann", "u_x = v_y, u_y = −v_x") {
            q("Is f(z) = ${m}z² analytic? Check u = ${m}(x² − y²), v = ${2 * m}xy.", "yes", "u_x = ${2 * m}x = v_y.", "u_y = −${2 * m}y = −v_x.")
        },
        k("Residue at a simple pole", "Res = lim (z − a)f(z)") {
            q("Find the residue of 1/((z − $m)(z + $a)) at z = $m.", fr(1, m + a), "1/($m + $a).")
        },
        k("Residue theorem", "∮ f = 2πi Σ Res") {
            q("Find ∮ $m/z dz around |z| = 1.", "${2 * m}πi", "Res = $m.")
        },
        k("Cauchy integral formula", "f(a) = (1/2πi)∮ f(z)/(z − a) dz") {
            q("Find ∮ e^z/(z) dz around |z| = $m.", "2πi", "f(0) = e⁰ = 1.")
        },
        k("Laurent coefficient", "Coefficient of 1/z") {
            q("Find the residue of e^(${m}z)/z² at 0.", "$m", "e^(${m}z) = 1 + ${m}z + …")
        },
        k("Complex conjugate product", "z·z̄ = |z|²") {
            q("Find ($m + ${a}i)($m − ${a}i).", "${m * m + a * a}", "$m² + $a².")
        },
        k("Division", "z/w = z w̄/|w|²") {
            q("Find ${m * 2}/(1 + i).", "$m − ${m}i", "${2 * m}(1 − i)/2.")
        },
        k("Principal logarithm", "Log z = ln|z| + i Arg z") {
            q("Find Log(${m}i).", "ln $m + iπ/2", "|${m}i| = $m, Arg = π/2.")
        },
        k("Liouville's theorem", "Bounded entire functions are constant") {
            q("An entire f has |f| ≤ $m. Find f′(${a}).", "0", "f is constant.")
        },
        k("Order of a pole", "1/(z − a)ⁿ has a pole of order n") {
            q("Find the pole order of 1/(z − $m)^$a at $m.", "$a", "Exponent $a.")
        },
        k("Real integral by residues", "∫ dx/(x² + a²) = π/a") {
            q("Evaluate ∫_{−∞}^{∞} dx/(x² + ${m * m}).", "π/$m", "Residue at ${m}i is 1/(${2 * m}i).")
        },
        k("Möbius map", "w = (az + b)/(cz + d)") {
            q("Find w(1) for w = (${m}z + $a)/(z + 1).", fr(m + a, 2), "(${m} + $a)/2.")
        },
        k("Exponential of a complex number", "e^(a + bi) = eᵃ(cos b + i sin b)") {
            q("Find |e^($m + ${a}i)|.", "e^$m ≈ ${d4(exp(m.toDouble()))}", "|e^(iθ)| = 1.")
        },
        k("Harmonic conjugate", "v from Cauchy–Riemann") {
            q("Find a harmonic conjugate of u = ${m}x.", "v = ${m}y", "v_y = u_x = $m.")
        },
    ),
)
