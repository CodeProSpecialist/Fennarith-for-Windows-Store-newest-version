package com.fennarith.solver.engine

import kotlin.math.*

internal val KINDS_T: Map<String, List<Kind>> = mapOf(
    "Numerical Analysis" to listOf(
        k("Bisection steps", "n ≥ log₂((b − a)/ε)") {
            q("How many bisection steps shrink [0, 1] to length 2^(−$m)?", "$m", "Each step halves the interval.")
        },
        k("Newton's method step", "xₙ₊₁ = xₙ − f(xₙ)/f′(xₙ)") {
            q("One Newton step for x² − ${m * m} from x₀ = ${m + 1}.", fr((m + 1) * (m + 1) + m * m, 2 * (m + 1)), "x₁ = ${m + 1} − (${(m + 1) * (m + 1) - m * m})/(${2 * (m + 1)}).")
        },
        k("Secant method step", "x₂ = x₁ − f(x₁)(x₁ − x₀)/(f(x₁) − f(x₀))") {
            q("For f(x) = x − $m, take x₀ = 0, x₁ = ${m + a}. Find x₂.", "$m", "Linear f: the secant hits the root.")
        },
        k("Trapezoid rule", "(h/2)(f₀ + 2f₁ + f₂)") {
            q("Trapezoid with h = 1 for ∫₀² ${m}x dx.", "${2 * m}", "(1/2)(0 + ${2 * m} + ${2 * m}).")
        },
        k("Simpson's rule", "(h/3)(f₀ + 4f₁ + f₂)") {
            q("Simpson with h = 1 for ∫₀² x² dx, times $m.", fr(8 * m, 3), "(1/3)(0 + 4 + 4) = 8/3.", "Times $m.")
        },
        k("Forward difference", "f′ ≈ (f(x + h) − f(x))/h") {
            q("Use a forward difference: f(x) = x², x = $m, h = 1. Approximate f′.", "${2 * m + 1}", "(${(m + 1) * (m + 1)} − ${m * m})/1.")
        },
        k("Central difference", "f′ ≈ (f(x + h) − f(x − h))/2h") {
            q("Use a central difference: f(x) = x², x = $m, h = 1. Approximate f′.", "${2 * m}", "(${(m + 1) * (m + 1)} − ${(m - 1) * (m - 1)})/2.")
        },
        k("Lagrange interpolation", "Unique polynomial through the points") {
            q("Find the line through (0, $a) and (1, ${a + m}), evaluated at 2.", "${a + 2 * m}", "Slope $m.")
        },
        k("Relative error", "|x − x̃|/|x|") {
            q("True ${100 * m}, approx ${100 * m + a}. Relative error?", fr(a, 100 * m), "$a/${100 * m}.")
        },
        k("Machine epsilon", "2^(−52) for doubles") {
            q("How many significand bits does a double use, plus $m?", "${53 + m}", "53 bits.")
        },
        k("Euler's method", "yₙ₊₁ = yₙ + h·f") {
            q("y′ = $m, y(0) = 0, h = 0.5. Find y after 2 steps.", "$m", "Two steps of ${m}·0.5.")
        },
        k("Jacobi iteration", "x⁽ᵏ⁺¹⁾ = D⁻¹(b − Rx⁽ᵏ⁾)") {
            q("Solve ${m}x = ${m * a} with Jacobi from 0. First iterate?", "$a", "x = ${m * a}/$m.")
        },
        k("Condition number", "κ = ‖A‖‖A⁻¹‖") {
            q("Find κ of diag($m, 1).", "$m", "$m·1.")
        },
        k("Fixed-point iteration", "xₙ₊₁ = g(xₙ)") {
            q("g(x) = x/2 + $m, x₀ = 0. Find x₂.", fr(3 * m, 2), "x₁ = $m, x₂ = ${fr(m, 2)} + $m.")
        },
        k("Order of convergence", "eₙ₊₁ ≈ C eₙᵖ") {
            q("Errors fall 10^(−$a) → 10^(−${2 * a}) (case $m). Order?", "2 (quadratic)", "The exponent doubles.")
        },
        k("Horner's method", "Nested multiplication") {
            q("Evaluate x³ + ${m}x + 1 at x = 2 using Horner.", "${9 + 2 * m}", "((1·2 + 0)·2 + $m)·2 + 1.")
        },
        k("LU of a 2×2", "A = LU with l₂₁ = a₂₁/a₁₁") {
            q("Find l₂₁ for A = [[$m, 1],[${m * a}, 1]].", "$a", "${m * a}/$m.")
        },
        k("Romberg step", "(4T(h/2) − T(h))/3") {
            q("T(h) = $m, T(h/2) = ${m + 3}. Extrapolate.", "${m + 4}", "(4·${m + 3} − $m)/3.")
        },
        k("Floating-point rounding", "Round to n significant digits") {
            q("Round ${m}.${a}49 to 2 decimal places.", "$m.${a}5", "The third decimal is 9, so the second decimal 4 rounds up to 5.")
        },
    ),
    "Scientific Computing" to listOf(
        k("Floating-point spacing", "ulp(1) = 2^(−52)") {
            q("Spacing of doubles near 2^$m?", "2^${m - 52}", "ulp scales with the exponent.")
        },
        k("Flop count of a dot product", "2n − 1") {
            q("Flops in a dot product of length ${m * 10}?", "${20 * m - 1}", "n multiplies, n − 1 adds.")
        },
        k("Matrix–vector flops", "≈ 2n²") {
            q("Flops for an n×n matrix–vector product, n = ${m * 10}?", "${200 * m * m}", "2n².")
        },
        k("Gaussian elimination cost", "≈ (2/3)n³") {
            q("Approximate flops to factor a ${30 * m}×${30 * m} matrix.", "${18000 * m * m * m}", "(2/3)(${30 * m})³.")
        },
        k("Log-sum-exp", "log Σeˣ = M + log Σe^(x − M)") {
            q("Compute log(e^${100 * m} + e^${100 * m}).", "${100 * m} + ln 2 ≈ ${d4(100.0 * m + ln(2.0))}", "Factor out e^${100 * m}.")
        },
        k("Catastrophic cancellation", "√(x + 1) − √x = 1/(√(x + 1) + √x)") {
            q("Evaluate √${m * m + 2 * m + 1} − √${m * m} stably.", "1", "${m + 1} − $m.")
        },
        k("Big-O of nested loops", "n² for two loops") {
            q("Two nested loops of length ${m * 100}: iterations?", "${10000 * m * m}", "(${m * 100})².")
        },
        k("Binary search steps", "⌈log₂(n + 1)⌉") {
            q("Worst-case comparisons for binary search in ${(1L shl m) - 1} items?", "$m", "log₂ ${1 shl m}.")
        },
        k("Speedup (Amdahl's law)", "S = 1/((1 − p) + p/N)") {
            q("p = 1/2 parallel, N = $m processors. Speedup?", fr(2 * m, m + 1), "1/(1/2 + 1/${2 * m}).")
        },
        k("Memory of a matrix", "8n² bytes for doubles") {
            q("Bytes for a ${m * 100}×${m * 100} double matrix?", "${80000 * m * m}", "8·(${m * 100})².")
        },
        k("Sparse storage", "Store nonzeros only") {
            q("A ${m * 1000}×${m * 1000} tridiagonal matrix stores about how many nonzeros?", "${3 * m * 1000 - 2}", "3n − 2.")
        },
        k("Convergence rate of power iteration", "|λ₂/λ₁|ᵏ") {
            q("λ₁ = $m, λ₂ = 1. Error factor per step?", fr(1, m), "|λ₂/λ₁|.")
        },
        k("Monte Carlo error", "∝ 1/√N") {
            q("Going from N to ${m * m}N samples shrinks the error by?", "a factor of $m", "√(${m * m}).")
        },
        k("Step size and truncation", "Error O(h²) for central differences") {
            q("Halving h $a times (case $m) shrinks a second-order error by?", "${1L shl (2 * a)}×", "4^$a.")
        },
        k("CFL condition", "cΔt/Δx ≤ 1") {
            q("c = $m, Δx = 1/$a. Largest stable Δt?", fr(1, m * a), "Δx/c.")
        },
        k("Stiffness ratio", "|λ_max|/|λ_min|") {
            q("Eigenvalues −1 and −${m * 100}. Stiffness ratio?", "${m * 100}", "${m * 100}/1.")
        },
        k("Fast Fourier transform cost", "≈ n log₂ n") {
            q("FFT size 2^$m: about how many operations?", "${m.toLong() * (1L shl m)}", "n log₂ n = 2^$m·$m.")
        },
        k("Relative residual", "‖b − Ax‖/‖b‖") {
            q("‖b‖ = ${m * 1000}, ‖r‖ = $a. Relative residual?", fr(a, m * 1000), "$a/${m * 1000}.")
        },
        k("Number of grid points", "(n + 1)ᵈ") {
            q("A grid with $m intervals per side in 3-D has how many points?", "${(m + 1) * (m + 1) * (m + 1)}", "(${m + 1})³.")
        },
    ),
    "Optimization" to listOf(
        k("Vertex of a quadratic", "x* = −b/(2a)") {
            q("Minimize x² − ${2 * m}x + $a.", "x = $m, value ${a - m * m}", "x* = $m.")
        },
        k("Critical points in 2-D", "∇f = 0") {
            q("Minimize (x − $m)² + (y + $a)².", "($m, −$a), value 0", "Each square is zero there.")
        },
        k("Lagrange multipliers", "∇f = λ∇g") {
            q("Maximize xy with x + y = ${2 * m}.", "${m * m}", "x = y = $m.")
        },
        k("Convexity test", "f″ ≥ 0") {
            q("Is f(x) = ${m}x² + ${a}x convex?", "yes", "f″ = ${2 * m} > 0.")
        },
        k("Gradient descent step", "x₁ = x₀ − α f′(x₀)") {
            q("f = x², x₀ = $m, α = 1/4. Find x₁.", fr(m, 2), "$m − (1/4)(${2 * m}).")
        },
        k("Newton's method for optimization", "x₁ = x₀ − f′/f″") {
            q("f = (x − $m)², x₀ = 0. One Newton step.", "$m", "0 − (−${2 * m})/2.")
        },
        k("KKT: active constraint", "x ≥ c binding") {
            q("Minimize x² subject to x ≥ $m.", "x = $m, value ${m * m}", "The unconstrained minimum 0 is infeasible.")
        },
        k("Box constraints", "Clip to the interval") {
            q("Minimize (x − ${m + a})² on [0, $m].", "x = $m", "Clip ${m + a} to $m.")
        },
        k("Least squares", "x = (AᵀA)⁻¹Aᵀb") {
            q("Best constant c for data $m, ${m + 2}, ${m + 4} (least squares).", "${m + 2}", "The mean.")
        },
        k("Hessian test", "Positive definite → minimum") {
            q("f = ${m}x² + ${a}y². Classify (0,0).", "minimum", "H = diag(${2 * m}, ${2 * a}).")
        },
        k("Fencing problem", "Square maximizes area") {
            q("Perimeter ${4 * m}: max rectangle area?", "${m * m}", "A square of side $m.")
        },
        k("Box with open top", "Minimize surface for volume V") {
            q("Square-based open box of volume ${4 * m * m * m}. Optimal base side?", "${2 * m}", "Side = (2V)^(1/3) = ${2 * m}.")
        },
        k("Duality gap", "Primal − dual at optimum = 0") {
            q("Primal optimum $m (case $a). Dual optimum for a convex LP?", "$m", "Strong duality.")
        },
        k("Penalty method", "Minimize f + μ(g)²") {
            q("Minimize x² + ${m}(x − 1)². Find x.", fr(m, m + 1), "2x + ${2 * m}(x − 1) = 0.")
        },
        k("Golden section ratio", "φ − 1 ≈ 0.618") {
            q("Golden section shrinks [0, ${m * 1000}] after one step to length?", d4(m * 1000 * 0.6180339887), "${m * 1000}·0.618.")
        },
        k("Steepest descent direction", "−∇f") {
            q("f = ${m}x + ${a}y. Steepest descent direction?", "⟨−$m, −$a⟩", "Negative gradient.")
        },
        k("Lipschitz step size", "α = 1/L") {
            q("f″ ≤ ${2 * m}. Safe gradient step size?", "1/${2 * m}", "1/L.")
        },
        k("Quadratic program in 1-D", "Minimize ½ax² − bx") {
            q("Minimize ½·${m}x² − ${m * a}x.", "x = $a", "${m}x = ${m * a}.")
        },
        k("Rate of convergence of gradient descent", "(1 − 1/κ)ᵏ") {
            q("κ = $m. Error factor per step?", fr(m - 1, m), "1 − 1/$m.")
        },
    ),
)
