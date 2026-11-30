package com.fennarith.solver.engine

import kotlin.math.*

const val COLLEGE_PROBLEMS_PER_COURSE = 800

data class CollegeProblem(val prompt: String, val topic: String = "", val solve: () -> Work)

class CollegeCourse(val name: String, val family: String, private val make: (Int, Int) -> CollegeProblem) {
    /** Problem types: the original challenge first, then the course's other formulas. */
    val kinds: Int get() = 1 + COLLEGE_KINDS[name].orEmpty().size

    fun problem(number: Int): CollegeProblem {
        require(number in 1..COLLEGE_PROBLEMS_PER_COURSE)
        val offset = number - 1
        val extra = COLLEGE_KINDS[name].orEmpty()
        val kind = offset % kinds
        val round = offset / kinds
        if (kind == 0) {
            val p = make(round / 20 + 2, round % 20 + 2)
            return CollegeProblem(p.prompt, family, p.solve)
        }
        return extra[kind - 1].gen(round)
    }
}

private fun course(name: String, family: String, make: (Int, Int) -> CollegeProblem) =
    CollegeCourse(name, family, make)

private fun task(prompt: String, method: String, calculate: () -> String) =
    CollegeProblem(prompt) { Work("Solution", listOf(method), calculate()) }

private fun real(value: Double) = prettyNum(value, snapTiny = false)

private fun poly(a: Int, b: Int) = "${a}x^5-${b}x^3+${a + b}x^2-7x+3"

val COLLEGE_COURSES: List<CollegeCourse> = listOf(
    course("College Algebra", "Rational equations") { a, b ->
        val equation = "(x^2-${a * a})/(x-$a)=$b"
        CollegeProblem("Solve $equation and check the original domain.") { solveEquation(equation) }
    },
    course("Trigonometry", "Periodic solution sets") { a, b ->
        val equation = "sin(${a}x+$b)=1/2"
        CollegeProblem("Find all real solutions of $equation in radians.") { solveEquation(equation) }
    },
    course("Precalculus", "Exponential equations") { a, b ->
        val equation = "2^(${a}x+$b)=${java.math.BigInteger.ONE.shiftLeft(a + 2 * b)}"
        CollegeProblem("Solve the exponential equation $equation.") { solveExpLog(equation) }
    },
    course("Analytic Geometry", "Line–circle intersections") { a, b ->
        val radius = a + b
        task("Intersect x² + y² = $radius² with y = ${a - b}.",
            "Substitute the fixed y into the circle equation and take both square roots.") {
            val x = sqrt((radius * radius - (a - b) * (a - b)).toDouble())
            "(${real(-x)}, ${a - b}), (${real(x)}, ${a - b})"
        }
    },
    course("Calculus I", "Product and chain rules") { a, b ->
        if (b % 2 == 0) {
            val expression = "x^${a}*sin(${b}x^2)"
            CollegeProblem("Differentiate $expression with respect to x.") { explainDerivative(expression) }
        } else {
            val expression = "${a}/(1+${b}x^2)"
            CollegeProblem("Find the signed area under $expression on [0,1].") {
                definiteIntegral(expression, 0.0, 1.0)
            }
        }
    },
    course("Calculus II", "Improper integrals") { a, b ->
        CollegeProblem("Evaluate the integral of exp(-${a}x) from $b/20 to infinity.") {
            improperIntegral("exp(-${a}x)", "${b / 20.0}", "inf")
        }
    },
    course("Calculus III", "Directional derivatives") { a, b ->
        task("For f(x,y,z) = x²y + yz², find the directional derivative at ($a,$b,2) toward (2,-1,2).",
            "Take the dot product of the gradient (2xy, x²+z², 2yz) with the direction vector divided by its length 3.") {
            exactFraction((4.0 * a * b - a * a - 4 + 8 * b) / 3)
        }
    },
    course("Advanced Calculus", "Taylor polynomials") { a, b ->
        val expression = "exp(${a}x)*cos(${b}x)"
        CollegeProblem("Find the degree-six Taylor polynomial of $expression at x = 0.") {
            taylorWork(expression, "0", "6")
        }
    },
    course("Linear Algebra", "Exact determinants") { a, b ->
        val rows = listOf(listOf(0, a, b, 1), listOf(2, 1, a, b), listOf(b, 3, 1, a), listOf(1, b, 2, 3))
        task("Find the determinant of the integer matrix with rows $rows.",
            "Use fraction-free elimination. Swap in a nonzero pivot as needed and track the swap sign.") {
            determinant(rows.map { row -> row.map { it.toBigInteger() } }).toString()
        }
    },
    course("Advanced Linear Algebra", "Repeated eigenvalues and Jordan blocks") { a, b ->
        task("Find the Jordan block sizes for the matrix with rows [$a,$b,0,0], [0,$a,$b,0], [0,0,$a,0], [0,0,0,$a].",
            "Subtract the eigenvalue times the identity. The nilpotent part has ranks 2, 1 and 0 in its first three powers.") {
            "Eigenvalue $a, Jordan block sizes 3 and 1."
        }
    },
    course("Discrete Mathematics", "Restricted lattice paths") { a, b ->
        task("Count monotone paths from (0,0) to (${2 * a},${2 * b}) that avoid ($a,$b).",
            "Subtract paths through the forbidden point from all paths. Multiply the two independent path counts through the point.") {
            (binomial(2 * (a + b), 2 * a) - binomial(a + b, a).pow(2)).toString()
        }
    },
    course("Introduction to Mathematical Proofs", "Counterexample searches") { a, b ->
        task("Find the least positive integer n disproving the claim (n−$a)(n−${a+b}) ≥ 0 for every positive integer n.",
            "A product of the two linear factors is negative strictly between the roots. Find the first integer in that interval.") {
            (a + 1).toString()
        }
    },
    course("Set Theory", "Inclusion–exclusion") { a, b ->
        val bound = 100 * a + b
        val p = a + 1
        val q = b + 1
        task("Among integers 1 through $bound, count those divisible by $p or $q.",
            "Add the two multiples counts and subtract their overlap, the multiples of the least common multiple.") {
            val lcm = p * q / gcd(p.toLong(), q.toLong()).toInt()
            (bound / p + bound / q - bound / lcm).toString()
        }
    },
    course("Mathematical Logic", "Cardinality constraints and model counting") { a, b ->
        val n = a + b
        task("Count truth assignments of $n variables with exactly $a true and with p₁ implying p₂.",
            "Subtract assignments with p₁ true and p₂ false. Choose the remaining true positions among the remaining variables.") {
            (binomial(n, a) - binomial(n - 2, a - 1)).toString()
        }
    },
    course("Ordinary Differential Equations", "Resonant initial-value problems") { a, b ->
        task("Solve y'' + ${2 * a}y' + ${a * a}y = ${2 * b}e^(-${a}t), with y(0)=0 and y'(0)=1.",
            "Set y=e^(-at)v. The transformed equation is v''=2b with v(0)=0 and v'(0)=1.") {
            "y(t) = (t + ${b}t²)e^(-${a}t)"
        }
    },
    course("Partial Differential Equations", "Heat equation eigenmodes") { a, b ->
        task("Solve uₜ = ${b}uₓₓ on (0,π) with zero boundary values and u(x,0)=sin(${a}x)+sin(${a + 1}x).",
            "Each sine mode is a Dirichlet eigenfunction and decays with rate equal to diffusivity times the squared mode number.") {
            "u(x,t) = e^(-${b * a * a}t)sin(${a}x) + e^(-${b * (a + 1) * (a + 1)}t)sin(${a + 1}x)"
        }
    },
    course("Dynamical Systems", "Logistic bifurcations") { a, b ->
        val r = (22 * a + b) / 250.0 + 0.15
        task("Find the fixed points and their stability for x ↦ r x(1−x), with r = ($a×22+$b)/250 + 0.15.",
            "Solve f(x)=x. At a fixed point, the magnitude of f′ below one gives attraction and above one gives repulsion.") {
            fun stability(slope: Double) = when {
                abs(abs(slope) - 1) < 1e-12 -> "linear test inconclusive"
                abs(slope) < 1 -> "attracting"
                else -> "repelling"
            }
            "0 (${stability(r)}), ${real(1 - 1 / r)} (${stability(2 - r)})"
        }
    },
    course("Mathematical Modeling", "Compartment models") { a, b ->
        task("A well-mixed 100 L tank starts with $a kg of salt. Fresh water enters and mixture exits at $b L/min. When does 1 kg remain?",
            "The salt satisfies M′ = −(flow/volume)M. Solve its exponential decay equation for the threshold time.") {
            "${real(100.0 / b * ln(a.toDouble()))} min"
        }
    },
    course("Real Analysis I", "Suprema on closed intervals") { a, b ->
        task("Find the supremum of x^${a}(1−x)^${b} on [0,1].",
            "The endpoints give zero. Differentiate the log on the interior, then evaluate at x = a/(a+b).") {
            val x = a.toDouble() / (a + b)
            "${real(x.pow(a) * (1 - x).pow(b))}, attained at x = ${exactFraction(x)}"
        }
    },
    course("Real Analysis II", "Limit under an integral") { a, b ->
        task("Find lim as n→∞ of the integral from 0 to 1 of n xⁿ ($a + ${b}x) dx.",
            "Integrate each monomial to obtain an exact expression in n and take its limit.") {
            "n[$a/(n+1) + $b/(n+2)] → ${a + b}"
        }
    },
    course("Complex Analysis", "Residues at higher-order poles") { a, b ->
        task("Find the residue at z=$a of (z+$b)^7/(z-$a)^4.",
            "Translate z=a+w. The residue is the coefficient of w³ in the numerator after translation.") {
            (binomial(7, 3) * (a + b).toBigInteger().pow(4)).toString()
        }
    },
    course("Fourier Analysis", "Fourier coefficients of convolved signals") { a, b ->
        task("Let f(x)=$a cos(2x)+$b sin(3x) and g(x)=$b cos(2x)+$a cos(3x). Find the 2π-periodic convolution normalized by 1/(2π).",
            "Each Fourier mode is orthogonal to the others. Matching cosine modes produce cosines and sine–cosine pairs produce sines.") {
            "${exactFraction(a * b / 2.0)} cos(2x) + ${exactFraction(a * a / 2.0)} sin(3x)"
        }
    },
    course("Measure Theory", "Measures of overlapping intervals") { a, b ->
        task("Find the Lebesgue measure of the symmetric difference of [0,$a] and [1,${b + 1}].",
            "Add both lengths, then subtract twice the overlap. Endpoints have measure zero.") {
            (a + b - 2 * max(0, min(a, b + 1) - 1)).toString()
        }
    },
    course("Functional Analysis", "Induced operator norms") { a, b ->
        task("Find the induced ℓ∞ norm of the matrix with rows [$a,−$b,1], [2,$b,−2], [−$a,0,1].",
            "The induced infinity norm is the maximum absolute row sum. Signs can be chosen to attain it in a maximizing row.") {
            maxOf(a + b + 1, b + 4, a + 1).toString()
        }
    },
    course("Abstract Algebra I", "Orders of elements of product groups") { a, b ->
        task("Find the order of ($b,$a) in the additive group ℤ/(${a + 10}) × ℤ/(${b + 21}).",
            "The order of k mod m is m/gcd(k,m). Take the least common multiple of the component orders.") {
            val p = (a + 10L) / gcd(b.toLong(), a + 10L)
            val q = (b + 21L) / gcd(a.toLong(), b + 21L)
            (p / gcd(p, q) * q).toString()
        }
    },
    course("Abstract Algebra II", "Polynomial quotient rings") { a, b ->
        task("Reduce (x+$a)^5 modulo x²-$b in ℤ[x].",
            "Expand by the binomial theorem; replace every x² by the constant b and collect the two remaining powers.") {
            val coefficients = (0..1).map { parity ->
                (parity..5 step 2).fold(java.math.BigInteger.ZERO) { sum, k ->
                    sum + binomial(5, k) * a.toBigInteger().pow(5 - k) * b.toBigInteger().pow(k / 2)
                }
            }
            "${coefficients[1]}x + ${coefficients[0]}"
        }
    },
    course("Number Theory", "Modular powers") { a, b ->
        val exponent = 10_000 * a + b
        val modulus = 997 + 2 * b
        task("Compute $a^$exponent mod $modulus.",
            "Use modular exponentiation. Reduce each square and product modulo the modulus.") {
            modularPower(a.toBigInteger(), exponent.toBigInteger(), modulus.toBigInteger()).toString()
        }
    },
    course("Galois Theory", "Frobenius cycle types over finite fields") { a, b ->
        task("A separable polynomial over a finite field has irreducible factors of degrees $a and ${b + 1}. Find the Frobenius order in its splitting field.",
            "The cycle lengths are the factor degrees. The Frobenius order is their least common multiple.") {
            val q = b + 1L
            (a / gcd(a.toLong(), q) * q).toString()
        }
    },
    course("Representation Theory", "Characters of exterior powers") { a, b ->
        task("An involution has $a eigenvalues +1 and $b eigenvalues −1. Compute its character on the third exterior power.",
            "The character is the coefficient of t³ in (1+t)^a(1−t)^b. Sum the signed choices of negative eigenvalues.") {
            (0..3).filter { it <= b && 3 - it <= a }.fold(java.math.BigInteger.ZERO) { sum, k ->
                val term = binomial(b, k) * binomial(a, 3 - k)
                if (k % 2 == 0) sum + term else sum - term
            }.toString()
        }
    },
    course("Commutative Algebra", "Hilbert functions") { a, b ->
        val degree = a + b - 2 - (a + 2*b) % min(a,b)
        task("Compute dimₖ(k[x,y]/(x^${a},y^${b}))ₙ for n = $degree.",
            "Count degree-n monomials xⁱyⁿ⁻ⁱ with 0 ≤ i < a and 0 ≤ n−i < b.") {
            (0..degree).count { it < a && degree - it < b }.toString()
        }
    },
    course("Euclidean Geometry", "Heron's formula and angle recovery") { a, b ->
        CollegeProblem("Find area, perimeter, and all angles for a triangle with sides $a, ${a + b}, ${b + 1}.") {
            triangleSSS(a.toDouble(), (a + b).toDouble(), (b + 1).toDouble())
        }
    },
    course("Non-Euclidean Geometry", "Hyperbolic law of cosines") { a, b ->
        task("On the curvature −1 hyperbolic plane, find the hypotenuse of a right triangle with legs $a/4 and $b/5.",
            "For a hyperbolic right triangle, cosh(c)=cosh(a)cosh(b). Apply inverse hyperbolic cosine.") {
            real(acosh(cosh(a / 4.0) * cosh(b / 5.0)))
        }
    },
    course("Projective Geometry", "Intersection of homogeneous lines") { a, b ->
        task("Intersect the projective lines ${a}x+${b}y+z=0 and x−y+${a + b}z=0.",
            "Take the cross product of the two coefficient triples to get homogeneous coordinates.") {
            "[${b * (a + b) + 1} : ${1 - a * (a + b)} : ${-a - b}]"
        }
    },
    course("Differential Geometry", "Curvature and torsion") { a, b ->
        task("Find curvature and torsion of r(t)=($a cos t,$a sin t,$b t).",
            "Use |r′×r″|/|r′|³ for curvature and (r′×r″)·r‴/|r′×r″|² for torsion.") {
            "Curvature = ${exactFraction(a.toDouble() / (a*a+b*b))}, torsion = ${exactFraction(b.toDouble() / (a*a+b*b))}"
        }
    },
    course("Topology", "Euler characteristic of connected sums") { a, b ->
        task("Find the Euler characteristic of the connected sum of an orientable surface of genus $a and a nonorientable surface of genus $b.",
            "The characteristics are 2−2g and 2−k. Gluing along boundary circles after removing two disks subtracts 2.") {
            (2 - 2*a - b).toString()
        }
    },
    course("Algebraic Topology", "Homology of a cellular CW complex") { a, b ->
        task("Attach one 2-cell to a wedge of two circles with boundary winding numbers $a and $b. Compute integral H₁ and H₂.",
            "The cellular boundary sends 1 to (a,b). Its Smith form has one nonzero invariant factor gcd(a,b).") {
            val divisor = gcd(a.toLong(), b.toLong())
            val h1 = if (divisor == 1L) "ℤ" else "ℤ ⊕ ℤ/$divisor"
            "H₁ = $h1, H₂ = 0"
        }
    },
    course("Combinatorics", "Surjections by inclusion–exclusion") { a, b ->
        val n = a + b + 8
        task("Count surjections from an $n-element set to an $a-element set.",
            "Sum (−1)^j C(a,j)(a−j)^n with a the codomain size, using inclusion–exclusion over missing values.") {
            (0..a).fold(java.math.BigInteger.ZERO) { sum, j ->
                val term = binomial(a,j) * (a-j).toBigInteger().pow(n)
                if (j % 2 == 0) sum + term else sum - term
            }.toString()
        }
    },
    course("Graph Theory", "Spanning trees of complete bipartite graphs") { a, b ->
        task("Count spanning trees of K_{$a,$b}.",
            "The matrix-tree theorem gives m^(n−1)n^(m−1) for K_{m,n}. Evaluate it using exact integers.") {
            (a.toBigInteger().pow(b-1) * b.toBigInteger().pow(a-1)).toString()
        }
    },
    course("Coding Theory", "Hamming balls") { a, b ->
        val n = a+b+10
        task("How many binary words lie within Hamming distance $a of a fixed word of length $n?",
            "For distance j choose the j positions that differ, then sum from j=0 through the radius.") {
            (0..a).fold(java.math.BigInteger.ZERO) { sum, j -> sum + binomial(n,j) }.toString()
        }
    },
    course("Cryptography", "Toy Diffie–Hellman arithmetic") { a, b ->
        val x = 7*a+b
        val y = 9*b+a
        task("In a toy Diffie–Hellman exchange mod 1019 with base 2 and secret exponents $x and $y, compute both public values and the shared residue.",
            "Compute each public power modulo 1019, then raise the second public value to the first secret exponent.") {
            val m = 1019.toBigInteger()
            val pub1 = modularPower(2.toBigInteger(), x.toBigInteger(), m)
            val pub2 = modularPower(2.toBigInteger(), y.toBigInteger(), m)
            "Public values $pub1 and $pub2. Shared residue ${modularPower(pub2, x.toBigInteger(), m)}."
        }
    },
    course("Design Theory", "Necessary block-design parameters") { a, b ->
        val v = a + b + 8
        task("A 2-design has v=$v points, block size $a and λ=$b. Compute the required replication and block counts and check integrality.",
            "Use r=λ(v−1)/(k−1) and B=vr/k. Nonintegral counts rule out the design.") {
            val numerator = b * (v - 1)
            val integral = numerator % (a - 1) == 0 && v * numerator % (a * (a - 1)) == 0
            "r = ${exactFraction(numerator.toDouble() / (a - 1))}, B = ${exactFraction(v.toDouble()*numerator/(a*(a-1)))}. " +
                if (integral) "Passes these necessary tests." else "No such design."
        }
    },
    course("Probability Theory", "Hypergeometric tails") { a, b ->
        val total = 2*a + 2*b
        task("Draw $a items without replacement from $total items with ${2*b} marked. Find P(at least two marked).",
            "Complement the zero-marked and one-marked outcomes using hypergeometric counts.") {
            val all = binomial(total,a)
            val favorable = all - binomial(2*a,a) - (2*b).toBigInteger()*binomial(2*a,a-1)
            val g = all.gcd(favorable)
            "${favorable / g}/${all / g}"
        }
    },
    course("Mathematical Statistics I", "Poisson estimation") { a, b ->
        task("Independent Poisson observations are $a,$b,${a+b},${a*a},${b*b}. Find the MLE and estimated standard error.",
            "The likelihood score gives the sample mean. The estimated variance of the mean is λ̂/n.") {
            val mean = (2*a+2*b+a*a+b*b)/5.0
            "λ̂ = ${real(mean)}, standard error ≈ ${real(sqrt(mean/5))}"
        }
    },
    course("Mathematical Statistics II", "Weighted chi-square statistics") { a, b ->
        task("Compute Pearson's chi-square statistic for observed counts $a,$b,${a+b+2} under expected proportions 1/4,1/4,1/2.",
            "Multiply the sample size by each null proportion to obtain E, then sum (O−E)²/E.") {
            val sampleSize = 2*a + 2*b + 2
            val expected = sampleSize / 4.0
            real((a-expected).pow(2)/expected + (b-expected).pow(2)/expected +
                (a+b+2-2*expected).pow(2)/(2*expected))
        }
    },
    course("Regression Analysis", "Least-squares slope with a residual pattern") { a, b ->
        val rows = (-2..2).map { x -> x to (b + a*x + x*x) }
        task("Fit a least-squares line to the (x,y) points $rows.",
            "The predictor is centered. Compute the slope Σxy/Σx² and use the mean of y for the intercept.") {
            val slope = rows.sumOf { (x,y) -> x*y }.toDouble() / rows.sumOf { (x,_) -> x*x }
            val intercept = rows.map { it.second }.average()
            "ŷ = ${real(intercept)} + ${real(slope)}x"
        }
    },
    course("Bayesian Statistics", "Beta–binomial posterior prediction") { a, b ->
        task("With a Beta($a,$b) prior, observe 6 successes and 4 failures. Find the probability of two successes in the next two trials.",
            "Update the prior to Beta(a+6,b+4) and take the second moment of p.") {
            exactFraction((a+6.0)*(a+7) / ((a+b+10.0)*(a+b+11)))
        }
    },
    course("Stochastic Processes", "Stationary two-state Markov chains") { a, b ->
        task("A two-state chain has transitions P(0→1)=$a/50 and P(1→0)=$b/50. Find its stationary distribution and nonunit eigenvalue.",
            "Use balance π₀P₀₁=π₁P₁₀ and normalization. Subtract the unit eigenvalue from the trace.") {
            "π = (${exactFraction(b.toDouble()/(a+b))}, ${exactFraction(a.toDouble()/(a+b))}), λ₂ = ${exactFraction(1-(a+b)/50.0)}"
        }
    },
    course("Time Series", "AR(1) forecast moments") { a, b ->
        task("For a zero-mean Gaussian AR(1) with φ=$a/45, innovation standard deviation $b/3 and Xₜ=4, find the three-step forecast mean and variance.",
            "Multiply the current value by φ³. Independent innovations contribute σ²(1+φ²+φ⁴).") {
            val phi = a/45.0
            "Mean = ${real(4*phi.pow(3))}, variance = ${real((b/3.0).pow(2)*(1+phi.pow(2)+phi.pow(4)))}"
        }
    },
    course("Numerical Analysis", "Richardson extrapolation") { a, b ->
        task("Approximate the derivative of exp(x) at x=$a/4 using centered differences at step h=$b/20 and h/2, then extrapolate.",
            "Combine D(h) and D(h/2) as (4D(h/2)−D(h))/3 to cancel the leading second-order error.") {
            val x = a/4.0
            val h = b/20.0
            fun difference(step: Double) = (exp(x+step)-exp(x-step))/(2*step)
            real((4*difference(h/2)-difference(h))/3)
        }
    },
    course("Scientific Computing", "Stable log-sum-exp") { a, b ->
        task("Compute log(exp(${700+2*a}) + exp(${700+b}) + exp(${700-a-b})) without overflow.",
            "Subtract the largest log input before exponentiating, then add it back after taking the logarithm.") {
            val values = listOf(700+2*a, 700+b, 700-a-b)
            val largest = values.max()
            real(largest + ln(values.sumOf { exp((it-largest).toDouble()) }))
        }
    },
    course("Optimization", "Constrained quadratic minimization") { a, b ->
        task("Minimize ${a}x²+${b}y² subject to x+y=1.",
            "Substitute y=1−x and set the derivative to zero. Positive curvature makes the critical point the global minimum.") {
            "x = ${exactFraction(b.toDouble()/(a+b))}, y = ${exactFraction(a.toDouble()/(a+b))}, min = ${exactFraction(a*b.toDouble()/(a+b))}"
        }
    },
    course("Operations Research", "Queueing performance") { a, b ->
        task("An M/M/1 queue has arrival rate $a per hour and service rate ${a+b} per hour. Find utilization and mean queue wait.",
            "Use ρ=λ/μ and Wq=λ/[μ(μ−λ)]. Convert the wait from hours to minutes.") {
            "Utilization = ${exactFraction(a.toDouble()/(a+b))}, wait = ${real(60.0*a/((a+b)*b))} min"
        }
    },
    course("Linear Programming", "Vertex optimization") { a, b ->
        task("Maximize ${a}x+${b}y given x,y≥0, x+2y≤7 and 2x+y≤8.",
            "Check the intersections of the constraint lines and the axes. A linear objective reaches its maximum at a vertex.") {
            val vertices = listOf(0.0 to 0.0, 4.0 to 0.0, 3.0 to 2.0, 0.0 to 3.5)
            val scores = vertices.map { (x,y) -> a*x+b*y }
            val optimum = scores.max()
            val locations = vertices.zip(scores).filter { it.second == optimum }
                .joinToString { (point, _) -> "(${real(point.first)}, ${real(point.second)})" }
            "Maximum ${real(optimum)} at ${if (locations.count { it == '(' } > 1) "the segment between " else ""}$locations"
        }
    },
    course("Game Theory", "Mixed-strategy equilibria") { a, b ->
        task("Find both players' optimal mixes and the value of a zero-sum game with row payoff matrix [$a,−1; −2,$b].",
            "Equalize the opponent's pure-strategy payoffs to obtain each mixture, then evaluate the common payoff.") {
            val sum = (a+b+3).toDouble()
            "Row first strategy = ${exactFraction((b+2)/sum)}, column first strategy = ${exactFraction((b+1)/sum)}, value = ${exactFraction((a*b-2)/sum)}"
        }
    },
    course("Mathematical Biology", "Predator–prey equilibria") { a, b ->
        task("Find the positive equilibrium and linearized oscillation period for x′=$a x−xy, y′=−$b y+xy.",
            "Set both per-capita derivatives to zero. At coexistence, the Jacobian has eigenvalues ±i√(ab).") {
            "Equilibrium ($b,$a), linearized period ≈ ${real(2*PI/sqrt((a*b).toDouble()))}"
        }
    },
    course("Mathematical Finance", "Bond pricing") { a, b ->
        task("Price a 1,000-face-value bond with an annual coupon rate of $a%, $b years to maturity, and an annual yield of 6%.",
            "Discount each annual coupon and the final principal payment at the stated yield.") {
            real((1..b).sumOf { 10*a/1.06.pow(it) } + 1000/1.06.pow(b))
        }
    },
    course("Senior Seminar", "Gaussian quadrature") { a, b ->
        val expression = poly(a,b)
        task("Use three-point Gauss–Legendre quadrature to integrate $expression on [−1,1].",
            "Evaluate at 0 and ±√(3/5) with weights 8/9 and 5/9. The rule is exact through degree five.") {
            val f = compileFn(expression)
            val q = sqrt(3.0/5)
            exactFraction((5*f(-q)+8*f(0.0)+5*f(q))/9)
        }
    },
    course("Undergraduate Research", "Reproducible finite differences") { a, b ->
        val expression = poly(a,b)
        task("For P(x)=$expression, compute its fifth forward difference at 0 with unit step.",
            "Form the alternating binomial sum of P(0) through P(5) using exact integer arithmetic.") {
            (0..5).sumOf { x ->
                val value = a*x*x*x*x*x-b*x*x*x+(a+b)*x*x-7*x+3
                binomial(5,x).longValueExact()*value*(if ((5-x)%2==0) 1 else -1)
            }.toString()
        }
    },
    course("Senior Thesis", "Exact verification of a structured determinant") { a, b ->
        val rows = List(5) { i -> List(5) { j -> (if (i == j) a else 0) + (i+1)*(j+b) } }
        task("Test the matrix determinant lemma on the rank-one update of ${a}I with rows $rows. Compute both sides.",
            "Compute the determinant by fraction-free elimination and independently evaluate a⁴(a+vᵀu).") {
            val direct = determinant(rows.map { row -> row.map { it.toBigInteger() } })
            val predicted = a.toBigInteger().pow(4)*(a+(1..5).sumOf { it*(it-1+b) }).toBigInteger()
            "Direct: $direct. Determinant lemma: $predicted."
        }
    },
    course("History of Mathematics", "Archimedean polygon approximation") { a, b ->
        val n = 22 * a + b
        task("Use inscribed and circumscribed regular $n-gons to bound π for a unit circle.",
            "Halve the two perimeters to obtain n sin(π/n) and n tan(π/n). The displayed endpoints are numerical approximations.") {
            "Lower ≈ ${real(n*sin(PI/n))}, upper ≈ ${real(n*tan(PI/n))}"
        }
    },
    course("Mathematics for Secondary Teachers", "Comparing equivalent forms") { a, b ->
        val lhs = "(${a}x-$b)^2"
        val rhs = "${a*a}x^2-${2*a*b}x+${b*b}"
        CollegeProblem("Decide whether $lhs = $rhs is true for every real x.") { solveEquation("$lhs=$rhs") }
    },
)
