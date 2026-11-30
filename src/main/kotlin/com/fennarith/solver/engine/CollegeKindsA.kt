package com.fennarith.solver.engine

import kotlin.math.*

internal val KINDS_A: Map<String, List<Kind>> = mapOf(
    "College Algebra" to listOf(
        ke("Quadratic formula", { "Solve ${a}x^2 + ${m + 3}x - $b = 0 with the quadratic formula." }) { solveEquation("${a}x^2 + ${m + 3}x - $b = 0") },
        ke("Linear equations", { "Solve ${a}x + $m = ${b * m}." }) { solveEquation("${a}x + $m = ${b * m}") },
        k("Slope of a line", "m = (y₂ − y₁)/(x₂ − x₁)") {
            q("Find the slope through (1, $m) and (${a + 1}, ${m + b})." , fr(b, a), "Rise: ${m + b} − $m = $b.", "Run: ${a + 1} − 1 = $a.", "Slope = $b/$a.")
        },
        k("Distance formula", "d = √((x₂ − x₁)² + (y₂ − y₁)²)") {
            q("Find the distance from (0, 0) to (${3 * m}, ${4 * m}).", "${5 * m}", "Δx = ${3 * m}, Δy = ${4 * m}.", "d = √(${9 * m * m} + ${16 * m * m}) = √${25 * m * m}.")
        },
        k("Midpoint formula", "M = ((x₁ + x₂)/2, (y₁ + y₂)/2)") {
            q("Find the midpoint of ($a, $m) and (${a + 2 * b}, ${m + 4}).", "(${a + b}, ${m + 2})", "x: ($a + ${a + 2 * b})/2 = ${a + b}.", "y: ($m + ${m + 4})/2 = ${m + 2}.")
        },
        k("Compound interest", "A = P(1 + r/n)^(nt)") {
            val p = 1000.0 * a; val rate = b / 100.0
            q("Find the balance after $m years: P = $${p.toInt()}, ${b}% compounded monthly.", "$" + d(round(p * (1 + rate / 12).pow(12.0 * m) * 100) / 100),
                "P = ${p.toInt()}, r = ${d(rate)}, n = 12, t = $m.", "A = ${p.toInt()}(1 + ${d(rate)}/12)^(${12 * m}).")
        },
        k("Continuous growth", "A = Pe^(rt)") {
            q("A population of ${100 * a} grows continuously at ${b}% a year. Find it after $m years.", d4(100.0 * a * exp(b / 100.0 * m)),
                "P = ${100 * a}, r = ${d(b / 100.0)}, t = $m.", "A = ${100 * a}·e^(${d(b / 100.0 * m)}).")
        },
        ke("Exponential equations", { "Solve $b^(x - $m) = ${b * b}." }) { solveExpLog("$b^(x - $m) = ${b * b}") },
        k("Change of base", "log_b(x) = ln x / ln b") {
            q("Evaluate log base $b of ${m * 3}.", d4(ln(m * 3.0) / ln(b.toDouble())), "ln ${m * 3} = ${d4(ln(m * 3.0))}.", "ln $b = ${d4(ln(b.toDouble()))}.", "Divide the two logarithms.")
        },
        k("Difference of squares", "a² − b² = (a − b)(a + b)") {
            q("Factor x² − ${m * m}.", "(x − $m)(x + $m)", "x² − ${m * m} = x² − $m².", "Write it as the product of the difference and the sum.")
        },
        k("Vertex of a parabola", "x = −b/(2a)") {
            q("Find the vertex of y = ${a}x² − ${2 * a * m}x + $c.", "($m, ${c - a * m * m})", "x = ${2 * a * m}/(2·$a) = $m.", "y = $a·$m² − ${2 * a * m}·$m + $c = ${c - a * m * m}.")
        },
        k("Absolute value equations", "|x − h| = k means x = h − k or x = h + k") {
            q("Solve |x − $m| = $a.", "x = ${m - a} or x = ${m + a}", "x − $m = $a gives x = ${m + a}.", "x − $m = −$a gives x = ${m - a}.")
        },
        k("Linear inequalities", "Isolate x; dividing by a positive number keeps the direction") {
            q("Solve ${a}x − $m > $b.", "x > ${fr(b + m, a)}", "Add $m: ${a}x > ${b + m}.", "Divide by $a: x > ${fr(b + m, a)}.")
        },
        k("Arithmetic series", "Sₙ = n/2·(2a₁ + (n − 1)d)") {
            q("Sum the first $m terms of $a, ${a + b}, ${a + 2 * b}, …", "${m * (2 * a + (m - 1) * b) / 2}", "a₁ = $a, d = $b, n = $m.", "Sₙ = $m/2·(${2 * a} + ${(m - 1) * b}).")
        },
        k("Geometric series", "Sₙ = a₁(rⁿ − 1)/(r − 1)") {
            val n = a; val total = m.toBigInteger() * (b.toBigInteger().pow(n) - java.math.BigInteger.ONE) / (b - 1).toBigInteger()
            q("Sum the first $n terms of a geometric sequence with a₁ = $m and r = $b.", "$total", "a₁ = $m, r = $b, n = $n.", "Sₙ = $m($b^$n − 1)/($b − 1).")
        },
        k("Function composition", "(f ∘ g)(x) = f(g(x))") {
            q("With f(x) = ${a}x + $b and g(x) = x², find (f ∘ g)($m).", "${a * m * m + b}", "g($m) = ${m * m}.", "f(${m * m}) = $a·${m * m} + $b.")
        },
        k("Inverse functions", "Swap x and y, then solve for y") {
            q("Find the inverse of f(x) = ${a}x + $m.", "f⁻¹(x) = (x − $m)/$a", "x = ${a}y + $m.", "y = (x − $m)/$a.")
        },
        k("Systems by elimination", "Add the equations to eliminate y") {
            q("Solve x + y = ${m + b} and x − y = ${m - b}.", "x = $m, y = $b", "Adding: 2x = ${2 * m}, so x = $m.", "Then y = ${m + b} − $m = $b.")
        },
        k("Rational exponents", "(aⁿ)^(p/q) = a^(np/q)") {
            q("Simplify (${m * m})^(3/2).", "${m * m * m}", "${m * m} = $m².", "($m²)^(3/2) = $m³.")
        },
    ),
    "Trigonometry" to listOf(
        k("Law of cosines", "c² = a² + b² − 2ab·cos C") {
            q("Find c when a = $m, b = ${m + a}, C = 60°.", d4(sqrt(m * m + (m + a) * (m + a) - m * (m + a).toDouble())),
                "cos 60° = 1/2.", "c² = $m² + ${m + a}² − 2·$m·${m + a}·(1/2) = ${m * m + (m + a) * (m + a) - m * (m + a)}.")
        },
        k("Law of sines", "a/sin A = b/sin B") {
            val bb = m * sin(Math.toRadians(45.0)) / sin(Math.toRadians(30.0))
            q("In a triangle, a = $m, A = 30°, B = 45°. Find b.", d4(bb), "b = a·sin B / sin A.", "b = $m·sin 45° / sin 30° = $m·√2.")
        },
        k("Pythagorean identity", "sin²θ + cos²θ = 1") {
            q("If cos θ = 1/$m and θ is in quadrant I, find sin θ.", d4(sqrt(1 - 1.0 / (m * m))),
                "sin²θ = 1 − 1/${m * m}.", "sin θ = √(${m * m - 1})/$m.")
        },
        k("Degrees to radians", "radians = degrees·π/180") {
            q("Convert ${15 * m}° to radians.", pf(m, 12), "${15 * m}·π/180.", "Reduce ${15 * m}/180 = ${fr(m, 12)}.")
        },
        k("Arc length", "s = rθ") {
            q("Find the arc length for radius $m and central angle ${a}π/${b + 2}.", d4(m * a * PI / (b + 2)), "θ = ${a}π/${b + 2}.", "s = $m·${a}π/${b + 2}.")
        },
        k("Sector area", "A = ½r²θ") {
            q("Find the area of a sector with radius $m and angle π/$b.", d4(0.5 * m * m * PI / b), "A = ½·$m²·π/$b.", "= ${fr(m * m, 2 * b)}π.")
        },
        k("Double-angle sine", "sin 2θ = 2 sin θ cos θ") {
            q("If tan θ = $m with θ in quadrant I, find sin 2θ.", fr(2 * m, m * m + 1), "sin θ = $m/√${m * m + 1}, cos θ = 1/√${m * m + 1}.", "sin 2θ = 2·$m/${m * m + 1}.")
        },
        k("Double-angle cosine", "cos 2θ = 1 − 2sin²θ") {
            q("If sin θ = 1/$m, find cos 2θ.", fr(m * m - 2, m * m), "sin²θ = 1/${m * m}.", "cos 2θ = 1 − 2/${m * m}.")
        },
        k("Right-triangle sides", "a² + b² = c²") {
            q("A right triangle has legs ${3 * m} and ${4 * m}. Find the hypotenuse.", "${5 * m}", "c² = ${9 * m * m} + ${16 * m * m} = ${25 * m * m}.", "c = ${5 * m}.")
        },
        k("Angle of elevation", "tan θ = opposite/adjacent") {
            q("A tower ${m * a} m tall is seen from ${m * b} m away. Find the angle of elevation.", d4(Math.toDegrees(atan(a.toDouble() / b))) + "°",
                "tan θ = ${m * a}/${m * b} = $a/$b.", "θ = arctan($a/$b).")
        },
        k("Period of a sinusoid", "period = 2π/|B|") {
            q("Find the period of y = ${a} sin(${m}x).", pf(2, m), "B = $m.", "Period = 2π/$m.")
        },
        k("Amplitude and midline", "y = A sin(Bx) + D has amplitude |A| and midline y = D") {
            q("Find the amplitude and midline of y = ${m} sin(${b}x) + $a.", "amplitude $m, midline y = $a", "A = $m.", "D = $a.")
        },
        k("Sum formula for sine", "sin(A + B) = sin A cos B + cos A sin B") {
            q("Find $m·sin 75°, using sin(45° + 30°).", d4(m * sin(Math.toRadians(75.0))), "sin 45° cos 30° + cos 45° sin 30° = (√6 + √2)/4.", "Multiply by $m.")
        },
        k("Area with sine", "Area = ½ab·sin C") {
            q("Find the area of a triangle with sides $m and ${m + b} and included angle 30°.", d(m * (m + b) / 4.0), "sin 30° = 1/2.", "Area = ½·$m·${m + b}·½.")
        },
        k("Heron's formula", "Area = √(s(s − a)(s − b)(s − c))") {
            val x = 3.0 * m; val y = 4.0 * m; val z = 5.0 * m; val sp = (x + y + z) / 2
            q("Find the area of a triangle with sides ${3 * m}, ${4 * m}, ${5 * m}.", d(sqrt(sp * (sp - x) * (sp - y) * (sp - z))), "s = ${d(sp)}.", "Area = √(${d(sp)}·${d(sp - x)}·${d(sp - y)}·${d(sp - z)}).")
        },
        k("Inverse trig values", "arcsin(1/2) = π/6") {
            q("Find $m·arcsin(1/2) in radians.", pf(m, 6), "arcsin(1/2) = π/6.", "Multiply by $m.")
        },
        k("Reference angles", "Reference angle = distance to the x-axis") {
            val deg = (m * 37) % 360; val ref = when { deg <= 90 -> deg; deg <= 180 -> 180 - deg; deg <= 270 -> deg - 180; else -> 360 - deg }
            q("Find the reference angle of ${deg + 360 * b}°.", "$ref°", "Reduce ${deg + 360 * b}° by full turns to $deg°.", "Measure to the nearest x-axis: $ref°.")
        },
        k("Polar to rectangular", "x = r cos θ, y = r sin θ") {
            q("Convert (r, θ) = ($m, π/3) to rectangular form.", "(${d4(m / 2.0)}, ${d4(m * sqrt(3.0) / 2)})", "x = $m·cos(π/3) = ${d4(m / 2.0)}.", "y = $m·sin(π/3) = ${d4(m * sqrt(3.0) / 2)}.")
        },
        k("Linear speed", "v = rω") {
            q("A wheel of radius $m cm turns at $a revolutions per second. Find its rim speed.", d4(m * a * 2 * PI) + " cm/s", "ω = $a·2π rad/s.", "v = $m·${2 * a}π.")
        },
    ),
)
