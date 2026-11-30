package com.fennarith.solver.engine

import kotlin.math.*

internal val KINDS_D: Map<String, List<Kind>> = mapOf(
    "Advanced Calculus" to listOf(
        k("Epsilon–delta for lines", "|f(x) − L| < ε when δ = ε/|slope|") {
            q("For f(x) = ${m}x + $a, find δ that works for ε = 1/$b at any point.", "δ = ${fr(1, m * b)}", "|f(x) − f(c)| = $m|x − c|.", "Need $m·δ ≤ 1/$b.")
        },
        k("Uniform continuity bound", "|f(x) − f(y)| ≤ L|x − y| with L = sup|f′|") {
            q("Find a Lipschitz constant for f(x) = x² on [0, $m].", "${2 * m}", "f′(x) = 2x ≤ ${2 * m} on the interval.")
        },
        k("Sequence limits", "lim (an + b)/(cn + d) = a/c") {
            q("Find lim (${m}n + $a)/(${b}n + 1).", fr(m, b), "Divide top and bottom by n.")
        },
        k("Squeeze theorem", "−1/n ≤ sin(n)/n ≤ 1/n") {
            q("Find lim ${m}·sin(n)/n as n → ∞.", "0", "|${m} sin(n)/n| ≤ $m/n → 0.")
        },
        k("Cauchy product", "(Σaₙ)(Σbₙ) = Σcₙ, cₙ = Σ aₖbₙ₋ₖ") {
            q("Find the x² coefficient of (1 + ${m}x + x²)(1 + ${a}x).", "${1 + m * a}", "c₂ = a₂b₀ + a₁b₁ + a₀b₂.", "c₂ = 1·1 + $m·$a + 1·0 = ${1 + m * a}.")
        },
        k("Riemann sums", "Σ f(xᵢ)Δx with right endpoints") {
            q("Find the right Riemann sum of f(x) = x on [0, $m] with $m equal parts.", fr(m * (m + 1), 2), "Δx = 1, points 1, 2, …, $m.", "Sum = $m·${m + 1}/2.")
        },
        k("Improper integral of an exponential", "∫₀^∞ e^(−kx) dx = 1/k") {
            q("Evaluate ∫₀^∞ e^(−${m}x) dx.", fr(1, m), "Antiderivative −e^(−${m}x)/$m.", "Value at ∞ is 0.")
        },
        k("Gamma function", "Γ(n) = (n − 1)!") {
            q("Find $m·Γ(${a + 2}).", "${fact(a + 1) * m.toBigInteger()}", "Γ(${a + 2}) = ${a + 1}! = ${fact(a + 1)}.", "Times $m.")
        },
        k("Leibniz rule", "d/dt ∫ₐᵇ f(x,t) dx = ∫ₐᵇ ∂f/∂t dx") {
            q("Find d/dt ∫₀^$m t·x dx.", fr(m * m, 2), "∂/∂t (t x) = x.", "∫₀^$m x dx = $m²/2.")
        },
        k("Jacobian determinant", "J = ∂(x,y)/∂(u,v)") {
            q("Find the Jacobian of x = ${m}u, y = ${a}v.", "${m * a}", "det [[$m, 0], [0, $a]].")
        },
        k("Power series derivative", "d/dx Σ xⁿ/n = Σ xⁿ⁻¹") {
            q("Find the sum of Σ x^(n−1) from n = 1 at x = 1/$m.", fr(m, m - 1), "Geometric: 1/(1 − 1/$m).")
        },
        k("Sup and inf", "sup{1 − 1/n} = 1, inf = first term") {
            q("Find sup and inf of {$m − 1/n : n ≥ 1}.", "sup $m, inf ${m - 1}", "Terms increase toward $m.", "The first term is ${m - 1}.")
        },
        k("Contraction fixed point", "x = g(x) with |g′| < 1") {
            q("Find the fixed point of g(x) = x/$m + $a.", fr(a * m, m - 1), "x − x/$m = $a.", "x = ${a * m}/${m - 1}.")
        },
        k("Taylor remainder", "|R_n| ≤ M|x|ⁿ⁺¹/(n + 1)!") {
            q("Bound the error of the degree-$a Maclaurin polynomial of eˣ at x = 1/$m (use M = 3).", "3/" + (m.toBigInteger().pow(a + 1) * fact(a + 1)).toString(), "|R| ≤ 3·(1/$m)^${a + 1}/(${a + 1})!.")
        },
        k("Lim sup", "lim sup of (−1)ⁿ(1 + 1/n) is 1") {
            q("Find lim sup of $m·(−1)ⁿ(1 + 1/n).", "$m", "Even terms decrease to $m.")
        },
        k("Integral test", "Σ f(n) and ∫ f(x) dx converge together") {
            q("Use the integral test on Σ 1/n^${m}.", "converges", "∫₁^∞ x^(−$m) dx = 1/${m - 1}.")
        },
        k("Fubini", "∫∫ f(x)g(y) = (∫f)(∫g)") {
            q("Evaluate ∫₀¹∫₀¹ x^${a}·y^${m} dy dx.", fr(1, (a + 1) * (m + 1)), "1/${a + 1} times 1/${m + 1}.")
        },
        k("Uniform convergence (M-test)", "|fₙ| ≤ Mₙ with ΣMₙ finite") {
            q("Bound Σ sin(nx)/n^$m with the Weierstrass M-test.", "uniformly convergent, Mₙ = 1/n^$m", "|sin(nx)/n^$m| ≤ 1/n^$m.", "Σ 1/n^$m converges for $m > 1.")
        },
        k("Arc length of a helix", "L = ∫ |r′(t)| dt") {
            q("Find the length of r(t) = ⟨cos t, sin t, ${m}t⟩ for 0 ≤ t ≤ 2π.", "2π√${1 + m * m}", "|r′| = √(1 + ${m * m}).")
        },
    ),
    "Linear Algebra" to listOf(
        k("Matrix product entry", "(AB)ᵢⱼ = Σ aᵢₖbₖⱼ") {
            q("For A = [[$m, $a],[1, 0]] and B = [[1, 0],[$b, 1]], find (AB)₁₁.", "${m + a * b}", "Row 1 of A · column 1 of B = $m·1 + $a·$b.")
        },
        k("Inverse of a 2×2", "A⁻¹ = (1/det)[[d, −b],[−c, a]]") {
            q("Find the inverse of [[$m, 1],[${m - 1}, 1]].", "[[1, −1],[${1 - m}, $m]]", "det = $m − ${m - 1} = 1.", "Swap and negate.")
        },
        k("Eigenvalues of a triangular matrix", "Eigenvalues are the diagonal entries") {
            q("Find the eigenvalues of [[$m, $a],[0, $b]].", "$m and $b", "Triangular: read the diagonal.")
        },
        k("Characteristic polynomial", "λ² − (tr A)λ + det A") {
            q("Find the characteristic polynomial of [[$m, 1],[$a, 0]].", "λ² − ${m}λ − $a", "tr = $m, det = −$a.")
        },
        k("Rank", "Rank = number of pivots") {
            q("Find the rank of [[1, $m],[$a, ${a * m}]].", "1", "Row 2 is $a times row 1.")
        },
        k("Trace", "tr A = Σ aᵢᵢ") {
            q("Find the trace of diag($m, $a, $b).", "${m + a + b}", "$m + $a + $b.")
        },
        k("Projection onto a vector", "proj_u v = (u·v/u·u)u") {
            q("Project ⟨$m, $a⟩ onto ⟨1, 0⟩.", "⟨$m, 0⟩", "u·v = $m, u·u = 1.")
        },
        k("Cramer's rule", "x = det(Aₓ)/det A") {
            q("Solve 2x + y = ${2 * m + a}, x − y = ${m - a} by Cramer's rule.", "x = $m, y = $a", "det A = −3.", "det Aₓ = ${-(2 * m + a) - (m - a)}.")
        },
        k("Determinant of 3×3 diagonal", "det = product of the diagonal") {
            q("Find det diag($m, $a, $b).", "${m * a * b}", "$m·$a·$b.")
        },
        k("Null space dimension", "nullity = n − rank") {
            q("A 3×${m + 3} matrix has rank 3. Find its nullity.", "$m", "${m + 3} − 3.")
        },
        k("Orthogonality", "u ⊥ v exactly when u·v = 0") {
            q("Find k so ⟨$m, $a⟩ ⊥ ⟨$a, k⟩.", "k = −$m", "$m·$a + $a·k = 0.")
        },
        k("Gram–Schmidt", "u₂ = v₂ − proj_{u₁} v₂") {
            q("Orthogonalize v₂ = ⟨$m, $a⟩ against u₁ = ⟨1, 0⟩.", "⟨0, $a⟩", "proj = ⟨$m, 0⟩.", "Subtract it.")
        },
        k("Linear transformation of a point", "T(x) = Ax") {
            q("Apply A = [[0, −1],[1, 0]] to ($m, $a).", "(−$a, $m)", "x′ = −$a, y′ = $m (a 90° rotation).")
        },
        k("Area scaling", "Area scales by |det A|") {
            q("A unit square is mapped by [[$m, 1],[0, $a]]. Find the image area.", "${m * a}", "|det| = $m·$a.")
        },
        k("Least squares normal equations", "AᵀAx = Aᵀb") {
            q("Fit y = c (a constant) to the data $m, ${m + 2}, ${m + 4} by least squares.", "c = ${m + 2}", "AᵀA = 3, Aᵀb = ${3 * m + 6}.", "c = mean.")
        },
        k("Span test", "Two vectors span ℝ² when det ≠ 0") {
            q("Do ⟨1, $m⟩ and ⟨1, ${m + a}⟩ span ℝ²?", "yes (det = $a)", "det = ${m + a} − $m.")
        },
        k("Change of basis", "x = P[x]_B") {
            q("In basis {⟨1,0⟩, ⟨1,1⟩}, the coordinates are ($m, $a). Find x.", "⟨${m + a}, $a⟩", "$m⟨1,0⟩ + $a⟨1,1⟩.")
        },
        k("Matrix power of a diagonal", "Dⁿ = diag(d₁ⁿ, d₂ⁿ)") {
            q("Find diag(2, $a)^$m.", "diag(${1L shl m}, ${a.toBigInteger().pow(m)})", "Raise each diagonal entry to the power $m.")
        },
        k("Symmetric matrix check", "A is symmetric when A = Aᵀ") {
            q("Find k so [[1, $m],[k, $a]] is symmetric.", "k = $m", "Need a₂₁ = a₁₂.")
        },
    ),
    "Advanced Linear Algebra" to listOf(
        k("Inner product norm", "‖v‖ = √⟨v, v⟩") {
            q("Find ‖⟨$m, ${m}, ${m}, ${m}⟩‖.", "${2 * m}", "√(4·${m * m}).")
        },
        k("Cauchy–Schwarz", "|⟨u, v⟩| ≤ ‖u‖‖v‖") {
            q("Bound |⟨u, v⟩| when ‖u‖ = $m and ‖v‖ = $a.", "${m * a}", "Product of the norms.")
        },
        k("Spectral theorem", "A = QΛQᵀ for symmetric A") {
            q("Find the eigenvalues of [[$m, 1],[1, $m]].", "${m + 1} and ${m - 1}", "Eigenvectors ⟨1,1⟩ and ⟨1,−1⟩.")
        },
        k("Singular values", "σᵢ = √(eigenvalues of AᵀA)") {
            q("Find the singular values of diag($m, −$a).", "$m and $a", "AᵀA = diag(${m * m}, ${a * a}).")
        },
        k("Matrix exponential", "e^(diag) = diag(e^(dᵢ))") {
            q("Find the trace of e^(diag(0, ln $m)).", "${1 + m}", "e⁰ + e^(ln $m).")
        },
        k("Cayley–Hamilton", "A² − (tr A)A + (det A)I = 0") {
            q("For A = [[$m, 0],[0, $a]], find A² − ${m + a}A.", "−${m * a}I", "tr = ${m + a}, det = ${m * a}.")
        },
        k("Rank–nullity", "dim V = rank + nullity") {
            q("T: ℝ^${m + 4} → ℝ⁴ is onto. Find the nullity.", "$m", "${m + 4} − 4.")
        },
        k("Quadratic form", "Q(x) = xᵀAx") {
            q("Find Q(1, 1) for Q = ${m}x² + ${2 * a}xy + ${b}y².", "${m + 2 * a + b}", "$m + ${2 * a} + $b.")
        },
        k("Positive definiteness", "Leading minors all positive") {
            q("Is [[${m + 2}, 1],[1, ${m + 2}]] positive definite?", "yes", "Minors ${m + 2} > 0 and ${(m + 2) * (m + 2) - 1} > 0.")
        },
        k("Orthogonal matrix determinant", "det Q = ±1") {
            q("A rotation matrix by ${m * 10}° has what determinant?", "1", "cos² + sin² = 1.")
        },
        k("Dual basis", "fᵢ(eⱼ) = δᵢⱼ") {
            q("With dual basis f₁, f₂ of e₁, e₂, find f₁($m e₁ + $a e₂).", "$m", "f₁ picks the e₁ coordinate.")
        },
        k("Tensor dimension", "dim(V ⊗ W) = dim V · dim W") {
            q("Find dim(ℝ^$m ⊗ ℝ^$a).", "${m * a}", "$m·$a.")
        },
        k("Exterior power dimension", "dim Λᵏ(V) = C(n, k)") {
            q("Find dim Λ²(ℝ^$m).", "${binomial(m, 2)}", "C($m, 2).")
        },
        k("Minimal polynomial", "Smallest monic p with p(A) = 0") {
            q("Find the minimal polynomial of ${m}I₃.", "x − $m", "${m}I − ${m}I = 0.")
        },
        k("Nilpotent index", "Nᵏ = 0 for the first such k") {
            q("Find the nilpotency index of the ${a + 1}×${a + 1} shift matrix (scaled by $m).", "${a + 1}", "Each power pushes entries one place further.")
        },
        k("Trace of a projection", "tr P = rank P") {
            q("An orthogonal projection on ℝ^${m + 3} has rank $m. Find its trace.", "$m", "Eigenvalues 1 ($m times) and 0.")
        },
        k("Frobenius norm", "‖A‖_F = √Σ aᵢⱼ²") {
            q("Find ‖A‖_F for A = [[${3 * m}, 0],[0, ${4 * m}]].", "${5 * m}", "√(${9 * m * m} + ${16 * m * m}).")
        },
        k("Similarity invariants", "Similar matrices share trace and determinant") {
            q("B = P⁻¹AP, and A has trace $m and determinant $a. Find tr B + det B.", "${m + a}", "Both are similarity invariants.")
        },
        k("Kernel of a functional", "dim ker f = n − 1 for f ≠ 0") {
            q("Find dim ker of f(x) = x₁ + x₂ + … + x₍${m + 1}₎ on ℝ^${m + 1}.", "$m", "${m + 1} − 1.")
        },
    ),
)
