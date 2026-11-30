package com.fennarith.solver.engine

import kotlin.math.*

internal val KINDS_F: Map<String, List<Kind>> = mapOf(
    "Ordinary Differential Equations" to listOf(
        k("Separable equations", "dy/dx = ky gives y = Ce^(kx)") {
            q("Solve dy/dx = ${m}y with y(0) = $a.", "y = ${a}e^(${m}x)", "Separate: dy/y = $m dx.", "ln y = ${m}x + C, and y(0) = $a.")
        },
        k("Integrating factor", "μ = e^(∫P dx)") {
            q("Solve y′ + ${m}y = ${m * a} with y(0) = 0.", "y = $a(1 − e^(−${m}x))", "μ = e^(${m}x).", "(μy)′ = ${m * a}e^(${m}x), so y = $a + Ce^(−${m}x).")
        },
        k("Characteristic equation: distinct roots", "r² + br + c = 0") {
            q("Solve y″ − ${2 * m + a}y′ + ${m * (m + a)}y = 0.", "y = C₁e^(${m}x) + C₂e^(${m + a}x)", "r² − ${2 * m + a}r + ${m * (m + a)} = 0.", "Roots $m and ${m + a}.")
        },
        k("Repeated roots", "y = (C₁ + C₂x)e^(rx)") {
            q("Solve y″ − ${2 * m}y′ + ${m * m}y = 0.", "y = (C₁ + C₂x)e^(${m}x)", "(r − $m)² = 0.")
        },
        k("Complex roots", "y = e^(αx)(C₁cos βx + C₂sin βx)") {
            q("Solve y″ + ${m * m}y = 0.", "y = C₁cos(${m}x) + C₂sin(${m}x)", "r = ±${m}i.")
        },
        k("Undetermined coefficients", "Try y_p = A for a constant forcing") {
            q("Find a particular solution of y″ + ${m}y = ${m * a}.", "y_p = $a", "Try y = A: ${m}A = ${m * a}.")
        },
        k("Newton's cooling", "T = Tₐ + (T₀ − Tₐ)e^(−kt)") {
            q("Coffee at ${80 + a}° cools in a 20° room with k = 0.1/min. Find T after $m min.", d4(20 + (60 + a) * exp(-0.1 * m)), "T₀ − Tₐ = ${60 + a}.", "T = 20 + ${60 + a}e^(−${d(0.1 * m)}).")
        },
        k("Logistic equation", "P = K/(1 + Ae^(−rt))") {
            q("Find the carrying capacity of P′ = ${m}P(1 − P/${100 * a}).", "${100 * a}", "The factor (1 − P/K) shows K.")
        },
        k("Laplace transform of e^(at)", "L{e^(at)} = 1/(s − a)") {
            q("Find L{e^(${m}t)}.", "1/(s − $m)", "∫₀^∞ e^(−st)e^(${m}t) dt.")
        },
        k("Laplace transform of tⁿ", "L{tⁿ} = n!/s^(n + 1)") {
            q("Find L{t^${a}} (case $m).", "${fact(a)}/s^${a + 1}", "n = $a.")
        },
        k("Wronskian", "W = y₁y₂′ − y₁′y₂") {
            q("Find W(e^(${m}x), e^(${a + m}x)).", "${a}e^(${2 * m + a}x)", "${a + m} − $m = $a times e^(${2 * m + a}x).")
        },
        k("Euler's method", "yₙ₊₁ = yₙ + h f(xₙ, yₙ)") {
            q("One Euler step for y′ = y, y(0) = $m, h = 0.$a.", d(m * (1 + a / 10.0)), "y₁ = $m + 0.$a·$m.")
        },
        k("Exact equations", "M_y = N_x") {
            q("Is (${m}y)dx + (${m}x)dy = 0 exact? Find the potential.", "yes, F = ${m}xy", "M_y = $m = N_x.")
        },
        k("Spring–mass frequency", "ω = √(k/m)") {
            q("A ${a} kg mass on a spring with k = ${a * m * m} N/m. Find ω.", "$m rad/s", "ω = √(${a * m * m}/$a).")
        },
        k("Exponential half-life", "t½ = ln 2 / k") {
            q("Find the half-life when k = 0.0$m per year.", d4(ln(2.0) / (m / 100.0)) + " years", "t = 0.6931/0.0$m.")
        },
        k("Equilibrium solutions", "Set y′ = 0") {
            q("Find the equilibria of y′ = y(y − $m)(y + $a).", "y = 0, $m, −$a", "Each factor is zero.")
        },
        k("Reduction of order", "y₂ = y₁∫e^(−∫P)/y₁² dx") {
            q("y₁ = e^(${m}x) solves y″ − ${2 * m}y′ + ${m * m}y = 0. Find y₂.", "y₂ = xe^(${m}x)", "∫ 1 dx = x.")
        },
        k("Systems: eigenvalues", "x′ = Ax with eigenvalues of A") {
            q("Find the eigenvalues of x′ = [[$m, 0],[0, −$a]]x and classify.", "$m, −$a: saddle", "Opposite signs give a saddle.")
        },
        k("Variation of parameters (Wronskian)", "u₁′ = −y₂g/W, u₂′ = y₁g/W") {
            q("For y″ + y = $m, the Wronskian of cos x and sin x is?", "1", "cos²x + sin²x.")
        },
    ),
    "Partial Differential Equations" to listOf(
        k("Wave speed", "u_tt = c²u_xx") {
            q("Find the wave speed for u_tt = ${m * m}u_xx.", "$m", "c² = ${m * m}.")
        },
        k("D'Alembert's solution", "u = ½[f(x − ct) + f(x + ct)]") {
            q("With f(x) = x², c = $m, u_t(x,0) = 0, find u(0, 1).", "${m * m}", "½[(−$m)² + $m²].")
        },
        k("Heat equation mode decay", "e^(−kn²t)") {
            q("Find the decay rate of mode n = $a in u_t = ${m}u_xx on (0, π).", "${m * a * a}", "k n² = $m·$a².")
        },
        k("Separation constant", "X″ + λX = 0 with X(0) = X(L) = 0") {
            q("Find λ₍$a₎ on (0, $m).", "(${pf(a, m)})²", "λₙ = (nπ/L)².")
        },
        k("Laplace's equation (harmonic check)", "u_xx + u_yy = 0") {
            q("Is u = x² − y² + ${m}x harmonic?", "yes", "2 − 2 = 0.")
        },
        k("Fourier sine coefficient", "bₙ = (2/L)∫ f sin(nπx/L) dx") {
            q("f = sin(${a}x) on (0, π). Find b₍$a₎ (case $m).", "1", "f is already mode $a.")
        },
        k("Characteristics for transport", "u_t + cu_x = 0 gives u = f(x − ct)") {
            q("Solve u_t + ${m}u_x = 0, u(x,0) = x². Find u($a, 1).", "${(a - m) * (a - m)}", "u = (x − ${m}t)².")
        },
        k("Steady-state heat", "u″ = 0 gives a line") {
            q("Steady state on [0, $m] with u(0) = 0, u($m) = ${m * a}.", "u = ${a}x", "Linear between the ends.")
        },
        k("Classification", "B² − 4AC") {
            q("Classify ${m}u_xx + ${2 * m}u_xy + ${m}u_yy = 0.", "parabolic", "B² − 4AC = ${4 * m * m} − ${4 * m * m} = 0.")
        },
        k("Standing waves", "uₙ = sin(nπx/L)cos(nπct/L)") {
            q("Find the frequency (rad/s) of mode $a for c = $m, L = π.", "${m * a}", "nc = $a·$m.")
        },
        k("Energy of a string", "E = ½∫(u_t² + c²u_x²) dx") {
            q("u = sin x at rest, c = $m on (0, π). Find E.", pf(m * m, 4), "½·$m²∫cos²x dx = ½·${m * m}·π/2.")
        },
        k("Maximum principle", "max on the boundary") {
            q("A harmonic u has boundary values between −$a and $m. Bound u inside.", "−$a ≤ u ≤ $m", "Extremes occur on the boundary.")
        },
        k("Duhamel source term", "u_t = u_xx + f gives the steady part f-driven") {
            q("Steady state of u_t = u_xx + ${2 * m} with u(0) = u(1) = 0, at x = 1/2.", fr(m, 4), "u″ = −${2 * m}: u = ${m}x(1 − x).")
        },
        k("Fourier series of a constant", "1 = (4/π)Σ sin((2k−1)x)/(2k−1)") {
            q("Find b₁ for f = $m on (0, π).", "${fr(4 * m, 1)}/π", "bₙ = 4·$m/(nπ) for odd n.")
        },
        k("Poisson equation in 1-D", "u″ = c") {
            q("Solve u″ = ${2 * m}, u(0) = 0, u(1) = 0. Find u(1/2).", fr(-m, 4), "u = ${m}x² − ${m}x.")
        },
        k("Neumann eigenvalues", "X″ + λX = 0, X′(0) = X′(L) = 0 gives cos modes") {
            q("Find λ₍$a₎ for Neumann conditions on (0, $m).", "(${pf(a, m)})²", "Same λ as Dirichlet, n ≥ 0.")
        },
        k("Circular drum", "Laplacian in polar: u_rr + u_r/r + u_θθ/r²") {
            q("For u = r^$a cos(${a}θ), is it harmonic (case $m)?", "yes", "${a * (a - 1)} + $a − ${a * a} = 0.")
        },
        k("Diffusion length", "L ≈ √(Dt)") {
            q("Estimate the diffusion length for D = $m, t = ${m * a * a}.", "${m * a}", "√(${m * m * a * a}).")
        },
        k("Superposition", "Sums of solutions solve linear equations") {
            q("u₁ and u₂ solve u_t = u_xx. Is ${m}u₁ − ${a}u₂ a solution?", "yes", "The equation is linear.")
        },
    ),
)
