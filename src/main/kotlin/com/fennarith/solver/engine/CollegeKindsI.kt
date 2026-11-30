package com.fennarith.solver.engine

import kotlin.math.*

internal val KINDS_I: Map<String, List<Kind>> = mapOf(
    "Fourier Analysis" to listOf(
        k("Fourier coefficient a₀", "a₀ = (1/π)∫_{−π}^{π} f dx") {
            q("Find a₀ for f(x) = $m on [−π, π].", "${2 * m}", "(1/π)·$m·2π.")
        },
        k("Orthogonality of sines", "∫_{−π}^{π} sin(mx)sin(nx) dx = π if m = n, else 0") {
            q("Find ∫_{−π}^{π} sin(${a}x)sin(${a + m}x) dx.", "0", "Different frequencies are orthogonal.")
        },
        k("Energy of a sine", "∫_{−π}^{π} sin²(nx) dx = π") {
            q("Find ∫_{−π}^{π} (${m}sin(${a}x))² dx.", "${m * m}π", "$m²·π.")
        },
        k("Parseval's identity", "(1/π)∫f² = a₀²/2 + Σ(aₙ² + bₙ²)") {
            q("f = ${m}cos x + ${a}sin(2x). Find (1/π)∫_{−π}^{π} f² dx.", "${m * m + a * a}", "$m² + $a².")
        },
        k("Fourier series of x", "x = 2Σ (−1)ⁿ⁺¹ sin(nx)/n") {
            q("Find b₍$m₎ for f(x) = x on (−π, π).", fr(if (m % 2 == 1) 2 else -2, m), "bₙ = 2(−1)ⁿ⁺¹/n.")
        },
        k("Period and frequency", "f = 1/T") {
            q("A signal repeats every 1/${10 * m} s. Find its frequency.", "${10 * m} Hz", "f = 1/T.")
        },
        k("Angular frequency", "ω = 2πf") {
            q("Find ω for f = $m Hz.", "${2 * m}π rad/s", "2π·$m.")
        },
        k("Fourier transform of a Gaussian", "F{e^(−ax²)} = √(π/a)e^(−ω²/4a)") {
            q("Find the transform of e^(−${m}x²) at ω = 0.", "√(π/$m) ≈ ${d4(sqrt(PI / m))}", "√(π/$m)·e⁰.")
        },
        k("Shift property", "F{f(x − a)} = e^(−iωa)F(ω)") {
            q("Shift f by $m. What factor multiplies the transform?", "e^(−${m}iω)", "Shift theorem.")
        },
        k("Scaling property", "F{f(ax)} = (1/|a|)F(ω/a)") {
            q("Scale x by $m. What is the amplitude factor?", "1/$m", "1/|a|.")
        },
        k("Convolution theorem", "F{f * g} = F·G") {
            q("If F(0) = $m and G(0) = $a, find (f * g)'s transform at 0.", "${m * a}", "Product of the transforms.")
        },
        k("Nyquist rate", "Sample at more than 2·f_max") {
            q("A signal has max frequency ${100 * m} Hz. Find the Nyquist rate.", "${200 * m} Hz", "2·${100 * m}.")
        },
        k("DFT of a constant", "X₀ = N·c, others 0") {
            q("Find X₀ of the ${a + 2}-point DFT of the constant $m.", "${m * (a + 2)}", "Sum of the samples.")
        },
        k("Gibbs phenomenon", "Overshoot ≈ 9% of the jump") {
            q("A jump of ${2 * m} overshoots by about how much?", d4(0.0895 * 2 * m), "≈ 0.0895 × ${2 * m}.")
        },
        k("Even and odd extensions", "Odd functions have only sine terms") {
            q("Is ${m}x³ even or odd, and which terms does it have?", "odd: sine terms only", "f(−x) = −f(x).")
        },
        k("Dirichlet kernel", "D_N(0) = 2N + 1") {
            q("Find D₍$m₎(0).", "${2 * m + 1}", "2·$m + 1.")
        },
        k("Complex Fourier coefficient", "cₙ = (aₙ − ibₙ)/2") {
            q("aₙ = ${2 * m}, bₙ = ${2 * a}. Find cₙ.", "$m − ${a}i", "Halve each.")
        },
        k("Bandwidth of a pulse", "Width × bandwidth ≈ 1") {
            q("A pulse lasts 1/$m s. Estimate its bandwidth.", "$m Hz", "1/(1/$m).")
        },
        k("Square wave coefficients", "bₙ = 4/(nπ) for odd n") {
            q("Find b₍${2 * a - 1}₎ of a unit square wave (case $m).", "4/(${2 * a - 1}π)", "Odd n only.")
        },
    ),
    "Measure Theory" to listOf(
        k("Lebesgue measure of an interval", "λ([a, b]) = b − a") {
            q("Find λ([$a, ${a + m}]).", "$m", "${a + m} − $a.")
        },
        k("Measure of a union of disjoint intervals", "Additivity") {
            q("Find λ([0, $m] ∪ [${m + 1}, ${m + 1 + a}]).", "${m + a}", "$m + $a.")
        },
        k("Countable sets have measure 0", "λ({points}) = 0") {
            q("Find λ(ℚ ∩ [0, $m]).", "0", "Countable.")
        },
        k("Cantor set measure", "1 − Σ 2ⁿ/3ⁿ⁺¹ = 0") {
            q("After $m steps of the Cantor construction, what length remains?", "(2/3)^$m ≈ ${d4((2.0 / 3).pow(m))}", "Each step keeps 2/3.")
        },
        k("Simple function integral", "∫ Σcᵢ1_{Aᵢ} = Σcᵢλ(Aᵢ)") {
            q("Integrate $m·1_[0,$a] + 1_[$a, ${a + 1}].", "${m * a + 1}", "$m·$a + 1.")
        },
        k("Measure of a rectangle", "λ²(A × B) = λ(A)λ(B)") {
            q("Find λ²([0, $m] × [0, $a]).", "${m * a}", "$m·$a.")
        },
        k("Monotone convergence theorem", "∫ lim fₙ = lim ∫ fₙ for increasing fₙ") {
            q("fₙ = min(n, $m) on [0, 1]. Find lim ∫ fₙ.", "$m", "Eventually fₙ = $m.")
        },
        k("Counting measure", "μ(A) = number of points") {
            q("Find the counting measure of {1, 2, …, $m}.", "$m", "Count the points.")
        },
        k("Dirac measure", "δₐ(A) = 1 if a ∈ A") {
            q("Find δ₍$m₎([0, ${m + a}]).", "1", "$m lies in the set.")
        },
        k("Chebyshev's inequality (measure)", "μ(|f| ≥ t) ≤ ∫|f|/t") {
            q("∫|f| = $m. Bound μ(|f| ≥ ${m * a}).", fr(1, a), "$m/${m * a}.")
        },
        k("Lp norm", "‖f‖ₚ = (∫|f|ᵖ)^(1/p)") {
            q("Find ‖$m‖₂ on [0, 4].", "${2 * m}", "√(${m * m}·4).")
        },
        k("Product measure on a cube", "λ³([0,a]³) = a³") {
            q("Find the measure of [0, $m]³.", "${m * m * m}", "$m³.")
        },
        k("Almost everywhere", "Functions equal off a null set have equal integrals") {
            q("f = $m except on ℚ. Find ∫₀¹ f.", "$m", "ℚ has measure 0.")
        },
        k("Measure of a scaled set", "λ(cA) = |c|λ(A)") {
            q("λ(A) = $a. Find λ(${m}A).", "${m * a}", "$m·$a.")
        },
        k("Borel–Cantelli", "Σμ(Aₙ) < ∞ implies μ(limsup) = 0") {
            q("μ(Aₙ) = 1/n^$m. Find μ(lim sup Aₙ).", "0", "Σ 1/n^$m converges.")
        },
        k("Lebesgue integral of a power", "∫₀¹ x^p dx = 1/(p + 1)") {
            q("Find ∫₀¹ x^$m dλ.", fr(1, m + 1), "1/($m + 1).")
        },
        k("Indicator of a complement", "λ([0,1] − A) = 1 − λ(A)") {
            q("A ⊂ [0, 1], λ(A) = 1/$m. Find λ([0,1] − A).", fr(m - 1, m), "1 − 1/$m.")
        },
        k("Fatou's lemma", "∫ lim inf fₙ ≤ lim inf ∫ fₙ") {
            q("fₙ = $m·1_[n, n+1]. Find ∫ lim inf fₙ.", "0", "lim inf fₙ = 0 everywhere.")
        },
        k("Radon–Nikodym derivative", "dν/dμ for ν = f·μ") {
            q("ν(A) = ∫_A ${m}x dλ. Find dν/dλ.", "${m}x", "The density.")
        },
    ),
    "Functional Analysis" to listOf(
        k("Operator norm of a diagonal", "‖D‖ = max|dᵢ|") {
            q("Find ‖diag($m, −$a, 1)‖ on ℓ².", "${max(m, a)}", "Largest |entry|.")
        },
        k("ℓ¹ norm", "‖x‖₁ = Σ|xᵢ|") {
            q("Find ‖($m, −$a, 1)‖₁.", "${m + a + 1}", "$m + $a + 1.")
        },
        k("ℓ² norm", "‖x‖₂ = √Σxᵢ²") {
            q("Find ‖(${3 * m}, ${4 * m})‖₂.", "${5 * m}", "√(${9 * m * m} + ${16 * m * m}).")
        },
        k("ℓ^∞ norm", "‖x‖∞ = max|xᵢ|") {
            q("Find ‖($m, −${m + a}, 1)‖∞.", "${m + a}", "Largest absolute value.")
        },
        k("Geometric series of an operator", "(I − T)⁻¹ = ΣTⁿ for ‖T‖ < 1") {
            q("Find ‖(I − T)⁻¹‖ bound when ‖T‖ = 1/$m.", fr(m, m - 1), "1/(1 − 1/$m).")
        },
        k("Riesz representation", "f(x) = ⟨x, y⟩") {
            q("f(x) = ${m}x₁ + ${a}x₂ on ℝ². Find ‖f‖.", "√${m * m + a * a}", "‖y‖ for y = ($m, $a).")
        },
        k("Inner product", "⟨x, y⟩ = Σxᵢyᵢ") {
            q("Find ⟨($m, $a), ($a, $m)⟩.", "${2 * m * a}", "$m·$a + $a·$m.")
        },
        k("Projection in Hilbert space", "Px = ⟨x, e⟩e") {
            q("Project ($m, $a) onto e = (1, 0).", "($m, 0)", "⟨x, e⟩ = $m.")
        },
        k("Spectrum of a diagonal operator", "σ = closure of the diagonal") {
            q("Find the spectrum of diag($m, $a, $m).", "{${listOf(m, a).distinct().sorted().joinToString(", ")}}", "The distinct diagonal values.")
        },
        k("Spectral radius", "r(T) = lim ‖Tⁿ‖^(1/n)") {
            q("Find r(T) for T = [[$m, 1],[0, $a]].", "${max(m, a)}", "Largest |eigenvalue|.")
        },
        k("Bounded linear functional", "|f(x)| ≤ ‖f‖‖x‖") {
            q("f(x) = ${m}x(0) on C[0,1]. Find ‖f‖.", "$m", "|${m}x(0)| ≤ $m‖x‖∞.")
        },
        k("Integral operator norm", "‖T‖ ≤ sup|k|·(b − a)") {
            q("(Tf)(x) = ∫₀^$a $m f(t) dt on C[0, $a]. Bound ‖T‖.", "${m * a}", "$m·$a.")
        },
        k("Hölder inequality", "Σ|xᵢyᵢ| ≤ ‖x‖ₚ‖y‖_q") {
            q("Bound Σ|xᵢyᵢ| with ‖x‖₂ = $m, ‖y‖₂ = $a.", "${m * a}", "p = q = 2.")
        },
        k("Parallelogram law", "‖x + y‖² + ‖x − y‖² = 2‖x‖² + 2‖y‖²") {
            q("‖x‖ = $m, ‖y‖ = $a, ‖x + y‖² = ${m * m + a * a}. Find ‖x − y‖².", "${m * m + a * a}", "${2 * m * m + 2 * a * a} − ${m * m + a * a}.")
        },
        k("Dimension of a dual", "dim V* = dim V") {
            q("Find dim (ℝ^$m)*.", "$m", "Finite-dimensional duals match.")
        },
        k("Compact operator eigenvalues", "Eigenvalues accumulate only at 0") {
            q("T = diag(1, 1/2, …, 1/n, …). Find the ${m}th eigenvalue.", fr(1, m), "λₙ = 1/n.")
        },
        k("Fixed point of a contraction", "Banach: x* = Tx*") {
            q("T(x) = x/$m + $a on ℝ. Find x*.", fr(a * m, m - 1), "x(1 − 1/$m) = $a.")
        },
        k("Orthonormal coefficients", "x = Σ⟨x, eₙ⟩eₙ") {
            q("x = ${m}e₁ + ${a}e₂. Find ‖x‖².", "${m * m + a * a}", "Parseval: $m² + $a².")
        },
        k("Adjoint of a matrix", "T* = conjugate transpose") {
            q("Find the adjoint of [[$m, $a],[0, 1]].", "[[$m, 0],[$a, 1]]", "Transpose (real entries).")
        },
    ),
)
