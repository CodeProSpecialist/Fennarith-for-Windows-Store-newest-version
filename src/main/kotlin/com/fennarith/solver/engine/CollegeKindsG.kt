package com.fennarith.solver.engine

import kotlin.math.*

internal val KINDS_G: Map<String, List<Kind>> = mapOf(
    "Dynamical Systems" to listOf(
        k("Fixed points of a map", "x* = f(x*)") {
            q("Find the fixed point of f(x) = x/$m + $a.", fr(a * m, m - 1), "x − x/$m = $a.", "x = ${a * m}/${m - 1}.")
        },
        k("Stability of a fixed point", "|f′(x*)| < 1 attracts") {
            q("Is x* = 0 stable for f(x) = x/$m + x²?", "stable (|f′(0)| = 1/$m < 1)", "f′(0) = 1/$m.")
        },
        k("Linear system classification", "Eigenvalues decide the phase portrait") {
            q("Classify x′ = −${m}x, y′ = −${a}y.", "stable node", "Both eigenvalues −$m, −$a are negative.")
        },
        k("Center", "Pure imaginary eigenvalues give a center") {
            q("Classify x′ = ${m}y, y′ = −${m}x.", "center", "Eigenvalues ±${m}i.")
        },
        k("Trace–determinant test", "τ² − 4Δ decides node vs spiral") {
            q("Classify A = [[−$m, $a],[−$a, −$m]].", "stable spiral", "τ = −${2 * m}, Δ = ${m * m + a * a}, τ² − 4Δ = ${-4 * a * a} < 0.")
        },
        k("Period-2 orbit of x ↦ −x", "f(f(x)) = x") {
            q("Find the period-2 orbit of f(x) = −x through $m.", "{$m, −$m}", "f($m) = −$m, f(−$m) = $m.")
        },
        k("Lyapunov exponent of a linear map", "λ = ln|a|") {
            q("Find the Lyapunov exponent of x ↦ ${m}x.", "ln $m ≈ ${d4(ln(m.toDouble()))}", "|f′| = $m everywhere.")
        },
        k("Doubling map orbits", "x ↦ 2x mod 1") {
            q("Iterate the doubling map from 1/${2 * m + 1}. Find the second iterate.", fr(4 % (2 * m + 1), 2 * m + 1), "x₁ = 2/${2 * m + 1}.", "x₂ = 4/${2 * m + 1} mod 1.")
        },
        k("Logistic map fixed point", "x* = 1 − 1/r") {
            q("Find the nonzero fixed point of x ↦ ${m}x(1 − x).", fr(m - 1, m), "1 − 1/$m.")
        },
        k("Bifurcation of x′ = r − x²", "Equilibria x = ±√r") {
            q("Find the equilibria of x′ = ${m * m} − x².", "x = ±$m", "Set ${m * m} − x² = 0.")
        },
        k("Conserved quantity", "H = y²/2 + x²/2 for the oscillator") {
            q("Find H at (${3 * m}, ${4 * m}) for x′ = y, y′ = −x.", fr(25 * m * m, 2), "H = (${9 * m * m} + ${16 * m * m})/2.")
        },
        k("Nullclines", "Set each derivative to zero") {
            q("Find the x-nullcline of x′ = y − ${m}x.", "y = ${m}x", "x′ = 0.")
        },
        k("Time to blow-up", "x′ = x², x(0) = x₀ blows up at t = 1/x₀") {
            q("When does x′ = x², x(0) = $m blow up?", "t = ${fr(1, m)}", "x = 1/(1/$m − t).")
        },
        k("Discrete linear growth", "xₙ = λⁿx₀") {
            q("Find x₅ for xₙ₊₁ = ${a}xₙ, x₀ = $m.", "${m.toBigInteger() * a.toBigInteger().pow(5)}", "$m·$a⁵.")
        },
        k("Hopf frequency", "Eigenvalues ±iω at the bifurcation") {
            q("At a Hopf point the Jacobian is [[0, −$m],[$m, 0]]. Find ω.", "$m", "Eigenvalues ±${m}i.")
        },
        k("Basin boundary", "For x′ = x − x³, x = 0 separates the basins") {
            q("Starting at x = 0.$a (case $m), which equilibrium of x′ = x − x³ is reached?", "x = 1", "x > 0 flows to 1.")
        },
        k("Lotka–Volterra equilibrium", "(γ/δ, α/β)") {
            q("Find the coexistence equilibrium of x′ = x($m − y), y′ = y(x − $a).", "($a, $m)", "y = $m, x = $a.")
        },
        k("Gradient system", "x′ = −∇V") {
            q("For V = ${m}x², write x′.", "x′ = −${2 * m}x", "−dV/dx.")
        },
        k("Rotation number", "x ↦ x + ω mod 1 has rotation number ω") {
            q("Find the rotation number of x ↦ x + 1/$m mod 1.", "1/$m", "Each step moves 1/$m.")
        },
    ),
    "Mathematical Modeling" to listOf(
        k("Exponential model from two points", "k = ln(P₂/P₁)/t") {
            q("A culture goes from $m to ${m * 4} in $a hours. Find k.", d4(ln(4.0) / a) + " per hour", "k = ln 4 / $a.")
        },
        k("Doubling time", "T = ln 2 / k") {
            q("Find the doubling time when k = 0.0$m.", d4(ln(2.0) / (m / 100.0)), "0.6931/0.0$m.")
        },
        k("Linear model", "y = mx + b from two points") {
            q("Model cost through (0, ${10 * m}) and ($a, ${10 * m + a * b}).", "y = ${b}x + ${10 * m}", "Slope $b, intercept ${10 * m}.")
        },
        k("Break-even", "Revenue = Cost") {
            q("Price $${m + a}, unit cost $$a, fixed cost $${100 * m}. Find the break-even quantity.", "100", "(${m + a} − $a)q = ${100 * m}.")
        },
        k("Dimensional analysis", "Match the units on both sides") {
            q("Distance = ${m} m/s × time. What time gives ${m * a} m?", "$a s", "${m * a}/$m.")
        },
        k("Logistic carrying capacity", "dP/dt = rP(1 − P/K)") {
            q("Find K for dP/dt = 0.$a·P(1 − P/${1000 * m}).", "${1000 * m}", "Read K from the factor.")
        },
        k("SIR basic reproduction number", "R₀ = β/γ") {
            q("Find R₀ when β = $a/10 and γ = 1/${m + 10}.", d4(a / 10.0 * (m + 10)), "R₀ = ($a/10)·${m + 10}.")
        },
        k("Least squares mean", "Best constant = mean") {
            q("Fit a constant to $m, ${m + a}, ${m + 2 * a}.", "${m + a}", "Mean of the data.")
        },
        k("Compound growth per period", "(1 + r)ⁿ") {
            q("Growth of ${a}% per year for $m years multiplies by?", d4((1 + a / 100.0).pow(m)), "(1 + $a/100)^$m.")
        },
        k("Optimization: box", "V = x(L − 2x)²") {
            q("Cut squares from a ${6 * m}×${6 * m} sheet. Which cut size maximizes the box volume?", "$m", "V′ = 0 at x = L/6.")
        },
        k("Rate in, rate out", "dA/dt = in − out") {
            q("A tank gains $m L/min and loses $a L/min. Net change after 10 min?", "${10 * (m - a)} L", "10($m − $a).")
        },
        k("Equilibrium of a mixing tank", "A* = concentration × volume") {
            q("Inflow concentration $m g/L into a ${100 * a} L tank. Long-run salt?", "${100 * a * m} g", "The tank matches the inflow.")
        },
        k("Harvesting model", "Max sustainable yield rK/4") {
            q("Find the maximum sustainable yield for r = $a, K = ${100 * m}.", "${25 * a * m}", "$a·${100 * m}/4.")
        },
        k("Allometric scaling", "y = cx^k") {
            q("If y = 3x^(3/4), find y at x = ${m}⁴.", "${3 * m * m * m}", "(${m}⁴)^(3/4) = $m³.")
        },
        k("Markov steady state", "π = πP") {
            q("Two states, P(1→2) = 1/$m, P(2→1) = 1/$a. Find π₁.", fr(m, m + a), "π₁ = (1/$a)/(1/$m + 1/$a).")
        },
        k("Newton's law of cooling time", "t = ln((T₀ − Tₐ)/(T − Tₐ))/k") {
            q("How long to cool from ${20 + 4 * m}° to ${20 + m}° in a 20° room, k = 0.1?", d4(ln(4.0) / 0.1) + " min", "ln(${4 * m}/$m)/0.1.")
        },
        k("Projectile range", "R = v²sin 2θ/g") {
            q("Range at 45° for v = ${10 * m} m/s, g = 10.", "${10 * m * m} m", "${100 * m * m}/10.")
        },
        k("Weighted average", "Σwᵢxᵢ/Σwᵢ") {
            q("Average $m (weight 1) and ${m + 3 * a} (weight 2).", "${m + 2 * a}", "(${m} + ${2 * (m + 3 * a)})/3.")
        },
        k("Percent error", "|approx − exact|/exact × 100%") {
            q("Approx ${100 * m + a}, exact ${100 * m}. Percent error?", d4(a / m.toDouble()) + "%", "$a/${100 * m} × 100.")
        },
    ),
    "Real Analysis I" to listOf(
        k("Supremum of a set", "sup{1 − 1/n} = 1") {
            q("Find sup{$m − 1/n : n ∈ ℕ}.", "$m", "Terms approach $m from below.")
        },
        k("Limit of a sequence", "lim (an + b)/(cn + d) = a/c") {
            q("Find lim (${m}n + 1)/(${a}n + $b).", fr(m, a), "Leading coefficients.")
        },
        k("Geometric sequence limit", "rⁿ → 0 for |r| < 1") {
            q("Find lim (1/$m)ⁿ.", "0", "|1/$m| < 1.")
        },
        k("Geometric series sum", "Σ rⁿ = 1/(1 − r)") {
            q("Sum Σ_{n≥0} (1/$m)ⁿ.", fr(m, m - 1), "1/(1 − 1/$m).")
        },
        k("Epsilon–N", "N > 1/ε") {
            q("For aₙ = 1/n, find the least N with 1/N < 1/${m * 10}.", "${m * 10 + 1}", "N > ${m * 10}.")
        },
        k("Cauchy criterion", "|aₙ − aₘ| small") {
            q("For aₙ = 1/n, bound |a₍$m₎ − a₍${2 * m}₎|.", fr(1, 2 * m), "1/$m − 1/${2 * m}.")
        },
        k("Monotone convergence", "Bounded increasing sequences converge") {
            q("With a₁ = 1 and aₙ₊₁ = √(${m * m - m} + aₙ), find the limit.", "$m", "L = √(${m * m - m} + L) gives L² − L − ${m * m - m} = 0.")
        },
        k("Ratio test for sequences", "aₙ₊₁/aₙ → L < 1 gives aₙ → 0") {
            q("Find lim $m^n/n!.", "0", "Ratio $m/(n + 1) → 0.")
        },
        k("Intermediate value theorem", "f(a) < 0 < f(b) gives a root") {
            q("Does x³ − $m have a root in [1, $m]?", "yes", "f(1) = ${1 - m} < 0, f($m) = ${m * m * m - m} > 0.")
        },
        k("Extreme value theorem", "Continuous on [a, b] attains a max") {
            q("Find the max of x(${2 * m} − x) on [0, ${2 * m}].", "${m * m}", "Vertex at x = $m.")
        },
        k("Lim inf", "Smallest subsequential limit") {
            q("Find lim inf of (−1)ⁿ·$m + 1/n.", "−$m", "Odd terms tend to −$m.")
        },
        k("Squeeze theorem", "|aₙ| ≤ bₙ → 0") {
            q("Find lim cos(n)/n^$a (case $m).", "0", "|cos n| ≤ 1.")
        },
        k("Derivative from the definition", "f′(a) = lim (f(a+h) − f(a))/h") {
            q("Find f′($m) for f(x) = x² from the definition.", "${2 * m}", "((${m} + h)² − ${m * m})/h = ${2 * m} + h.")
        },
        k("Continuity of a piecewise function", "Match the one-sided limits") {
            q("Find c so f = ${m}x for x < 1, x + c for x ≥ 1 is continuous.", "c = ${m - 1}", "$m = 1 + c.")
        },
        k("Archimedean property", "Some n has n·ε > x") {
            q("Find the least n with n/${a} > $m.", "${m * a + 1}", "n > ${m * a}.")
        },
        k("Countability of ℚ", "ℚ is countable") {
            q("How many fractions p/q with p, q ∈ {1..$m} are listed (with repeats)?", "${m * m}", "$m·$m pairs.")
        },
        k("Nested intervals", "∩[aₙ, bₙ] is a point when lengths → 0") {
            q("Find ∩ [$m − 1/n, $m + 1/n].", "{$m}", "Only $m lies in all of them.")
        },
        k("Bounded sequences", "|aₙ| ≤ M") {
            q("Find the least M bounding ${m}·sin(n) + $a in absolute value.", "${m + a}", "|${m} sin n + $a| ≤ $m + $a.")
        },
        k("Subsequence limits", "Even and odd terms") {
            q("List the subsequential limits of (−1)ⁿ$m.", "{−$m, $m}", "Even terms $m, odd terms −$m.")
        },
    ),
)
