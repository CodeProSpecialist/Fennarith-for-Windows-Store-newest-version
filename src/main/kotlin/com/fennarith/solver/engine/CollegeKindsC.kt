package com.fennarith.solver.engine

import kotlin.math.*

internal val KINDS_C: Map<String, List<Kind>> = mapOf(
    "Calculus II" to listOf(
        ke("Integration by parts", { "Integrate x*exp(${m}x)." }) { explainIntegral("x*exp(${m}x)") },
        ke("Trig integrals", { "Integrate sin(${m}x)*cos(${m}x)." }) { explainIntegral("sin(${m}x)*cos(${m}x)") },
        ke("Partial fractions", { "Integrate 1/((x + 1)(x + $m))." }) { explainIntegral("1/((x + 1)*(x + $m))") },
        ke("Geometric series", { "Sum the series of ($a/${a + m})^n from n = 0." }) { seriesWork("($a/${a + m})^n", "0") },
        ke("p-series test", { "Does the series of 1/n^${m} from n = 1 converge?" }) { seriesWork("1/n^$m", "1") },
        ke("Radius of convergence", { "Find the radius of convergence of the series with coefficients 1/${m}^n." }) { radiusWork("1/$m^n", "0") },
        ke("Maclaurin series", { "Find the degree-4 Maclaurin polynomial of exp(${m}x)." }) { taylorWork("exp(${m}x)", "0", "4") },
        ke("Improper integrals of powers", { "Evaluate the integral of 1/x^${m} from 1 to infinity." }) { improperIntegral("1/x^$m", "1", "inf") },
        k("Arc length", "L = ∫ √(1 + (y′)²) dx") {
            q("Find the arc length of y = ${m}x + 1 from x = 0 to x = $a.", d4(a * sqrt(1.0 + m * m)), "y′ = $m.", "L = ∫₀^$a √(1 + ${m * m}) dx = $a√${1 + m * m}.")
        },
        k("Volume of revolution (disk)", "V = π∫ f(x)² dx") {
            q("Rotate y = √x, 0 ≤ x ≤ $m, about the x-axis. Find the volume.", pf(m * m, 2), "f² = x.", "V = π∫₀^$m x dx = π·$m²/2.")
        },
        k("Shell method", "V = 2π∫ x·f(x) dx") {
            q("Rotate y = x, 0 ≤ x ≤ $m, about the y-axis. Find the volume (shells).", pf(2 * m * m * m, 3), "V = 2π∫₀^$m x² dx.", "= 2π·$m³/3.")
        },
        k("Area between curves", "A = ∫ (top − bottom) dx") {
            q("Find the area between y = ${m}x and y = x².", fr(m * m * m, 6), "They meet at x = 0 and x = $m.", "∫₀^$m (${m}x − x²) dx = $m³/6.")
        },
        k("Work by a spring", "W = ½kx²") {
            q("A spring with k = $m N/m is stretched $a m. Find the work.", fr(m * a * a, 2) + " J", "W = ½·$m·$a².")
        },
        k("Ratio test", "L = lim |aₙ₊₁/aₙ|; L < 1 converges") {
            q("Apply the ratio test to Σ $m^n/n!.", "L = 0, converges", "|aₙ₊₁/aₙ| = $m/(n + 1).", "The limit is 0.")
        },
        k("Alternating series bound", "|error| ≤ first omitted term") {
            q("Bound the error using $m terms of Σ (−1)ⁿ/n² (from n = 1).", fr(1, (m + 1) * (m + 1)), "The next term is 1/${m + 1}².")
        },
        k("Telescoping series", "Σ (1/n − 1/(n + 1)) = 1 − 1/(N + 1)") {
            q("Find Σ from n = 1 to $m of 1/(n(n + 1)).", fr(m, m + 1), "1/(n(n+1)) = 1/n − 1/(n+1).", "The sum is 1 − 1/${m + 1}.")
        },
        k("Polar area", "A = ½∫ r² dθ") {
            q("Find the area inside r = $m.", "${m * m}π", "A = ½∫₀^2π $m² dθ = ${m * m}π.")
        },
        k("Parametric slope", "dy/dx = (dy/dt)/(dx/dt)") {
            q("Find dy/dx for x = t², y = ${m}t³ at t = $a.", fr(3 * m * a, 2), "dy/dt = ${3 * m}t², dx/dt = 2t.", "dy/dx = ${3 * m}t/2 at t = $a.")
        },
        k("Trapezoid rule", "T = (h/2)(f₀ + 2f₁ + … + fₙ)") {
            q("Use the trapezoid rule with 2 intervals for ∫₀^${2 * m} x² dx.", "${6 * m * m * m}", "h = $m, values 0, ${m * m}, ${4 * m * m}.", "T = ($m/2)(0 + ${2 * m * m} + ${4 * m * m}).")
        },
    ),
    "Calculus III" to listOf(
        ke("Partial derivatives", { "Find ∂/∂x of x^${a}*y^${m}." }) { explainDerivative("x^$a*y^$m", "x") },
        k("Gradient", "∇f = ⟨f_x, f_y⟩") {
            q("Find ∇f at ($m, $a) for f = x² + ${b}y².", "⟨${2 * m}, ${2 * b * a}⟩", "f_x = 2x = ${2 * m}.", "f_y = ${2 * b}y = ${2 * b * a}.")
        },
        k("Dot product", "u·v = u₁v₁ + u₂v₂ + u₃v₃") {
            q("Find ⟨$m, $a, 1⟩·⟨1, $b, $c⟩.", "${m + a * b + c}", "$m·1 + $a·$b + 1·$c.")
        },
        k("Cross product", "u × v = ⟨u₂v₃ − u₃v₂, u₃v₁ − u₁v₃, u₁v₂ − u₂v₁⟩") {
            q("Find ⟨$m, 0, 0⟩ × ⟨0, $a, 0⟩.", "⟨0, 0, ${m * a}⟩", "Only the k-component survives: $m·$a.")
        },
        k("Double integral over a rectangle", "∬ xy dA = (∫x dx)(∫y dy)") {
            q("Evaluate ∬ xy dA over [0, $m] × [0, $a].", fr(m * m * a * a, 4), "∫₀^$m x dx = ${fr(m * m, 2)}.", "∫₀^$a y dy = ${fr(a * a, 2)}.")
        },
        k("Polar double integral", "dA = r dr dθ") {
            q("Find the area of the disk of radius $m with a polar integral.", "${m * m}π", "∫₀^2π ∫₀^$m r dr dθ = 2π·$m²/2.")
        },
        k("Triple integral volume", "V = ∭ dV") {
            q("Find the volume of the box [0, $m] × [0, $a] × [0, $b].", "${m * a * b}", "$m·$a·$b.")
        },
        k("Unit tangent vector", "T = r′(t)/|r′(t)|") {
            q("Find the unit tangent of r(t) = ⟨${3 * m}t, ${4 * m}t⟩.", "⟨3/5, 4/5⟩", "r′ = ⟨${3 * m}, ${4 * m}⟩, |r′| = ${5 * m}.", "Divide each part by ${5 * m}.")
        },
        k("Tangent plane", "z = f(a,b) + f_x(x − a) + f_y(y − b)") {
            q("Find the tangent plane to z = x² + y² at ($m, $a).", "z = ${2 * m}x + ${2 * a}y − ${m * m + a * a}", "f = ${m * m + a * a}, f_x = ${2 * m}, f_y = ${2 * a}.")
        },
        k("Lagrange multipliers", "∇f = λ∇g") {
            q("Maximize xy subject to x + y = ${2 * m}.", "${m * m} at x = y = $m", "y = λ, x = λ.", "So x = y = $m.")
        },
        k("Line integral", "∫_C F·dr") {
            q("Find the work by F = ⟨$m, $a⟩ along the segment from (0,0) to (1,1).", "${m + a}", "dr = ⟨1, 1⟩dt.", "∫₀¹ ($m + $a) dt.")
        },
        k("Green's theorem", "∮ P dx + Q dy = ∬ (Q_x − P_y) dA") {
            q("Use Green's theorem for F = ⟨−y, x⟩ around the circle of radius $m.", "${2 * m * m}π", "Q_x − P_y = 2.", "2·area = 2·${m * m}π.")
        },
        k("Divergence", "div F = ∂P/∂x + ∂Q/∂y + ∂R/∂z") {
            q("Find div F for F = ⟨${m}x, ${a}y, ${b}z⟩.", "${m + a + b}", "$m + $a + $b.")
        },
        k("Curl", "curl F = ∇ × F") {
            q("Find curl F for F = ⟨−${m}y, ${m}x, 0⟩.", "⟨0, 0, ${2 * m}⟩", "k-component: $m − (−$m).")
        },
        k("Vector magnitude in 3-D", "|v| = √(x² + y² + z²)") {
            q("Find |⟨${2 * m}, ${m}, ${2 * m}⟩|.", "${3 * m}", "√(${4 * m * m} + ${m * m} + ${4 * m * m}).")
        },
        k("Chain rule (multivariable)", "dz/dt = f_x x′ + f_y y′") {
            q("z = xy with x = t, y = ${m}t. Find dz/dt at t = $a.", "${2 * m * a}", "z = ${m}t².", "dz/dt = ${2 * m}t.")
        },
        k("Second partials test", "D = f_xx f_yy − f_xy²") {
            q("Classify (0, 0) for f = ${m}x² + ${a}y².", "local minimum", "D = ${2 * m}·${2 * a} − 0 > 0 and f_xx > 0.")
        },
        k("Surface area of a sphere", "S = 4πr²") {
            q("Find the surface area of a sphere of radius $m.", "${4 * m * m}π", "4π·$m².")
        },
        k("Spherical volume", "V = ∭ ρ² sin φ dρ dφ dθ") {
            q("Find the volume of a ball of radius $m with spherical coordinates.", pf(4 * m * m * m, 3), "∫ρ² dρ = $m³/3, ∫sin φ = 2, ∫dθ = 2π.")
        },
    ),
)
