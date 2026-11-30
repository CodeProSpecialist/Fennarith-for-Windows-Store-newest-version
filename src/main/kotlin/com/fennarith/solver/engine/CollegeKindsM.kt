package com.fennarith.solver.engine

import kotlin.math.*

internal val KINDS_M: Map<String, List<Kind>> = mapOf(
    "Euclidean Geometry" to listOf(
        k("Interior angle sum", "(n − 2)·180°") {
            q("Find the interior angle sum of a ${m + 1}-gon.", "${(m - 1) * 180}°", "(${m + 1} − 2)·180.")
        },
        k("Regular polygon angle", "(n − 2)·180°/n") {
            q("Find each interior angle of a regular ${m + 1}-gon.", d4((m - 1) * 180.0 / (m + 1)) + "°", "${(m - 1) * 180}/${m + 1}.")
        },
        k("Exterior angle", "360°/n") {
            q("Find each exterior angle of a regular ${m + 1}-gon.", d4(360.0 / (m + 1)) + "°", "360/${m + 1}.")
        },
        k("Circle area", "A = πr²") {
            q("Find the area of a circle of radius $m.", "${m * m}π", "π·$m².")
        },
        k("Circumference", "C = 2πr") {
            q("Find the circumference of a circle of diameter ${2 * m}.", "${2 * m}π", "πd.")
        },
        k("Inscribed angle", "Inscribed angle = half the arc") {
            q("An arc measures ${2 * (m + 20)}°. Find the inscribed angle.", "${m + 20}°", "Half of ${2 * (m + 20)}.")
        },
        k("Similar triangles", "Corresponding sides are proportional") {
            q("Triangles are similar with ratio $a : 1. A side of the small one is $m. Find the big side.", "${a * m}", "$a·$m.")
        },
        k("Area ratio of similar figures", "Area ratio = k²") {
            q("Scale factor $a. The small area is $m. Find the large area.", "${a * a * m}", "$a²·$m.")
        },
        k("Trapezoid area", "A = ½(b₁ + b₂)h") {
            q("Bases $m and ${m + 2 * a}, height $b. Find the area.", "${(2 * m + 2 * a) * b / 2}", "½(${2 * m + 2 * a})·$b.")
        },
        k("Parallelogram area", "A = bh") {
            q("Base $m, height $a. Find the area.", "${m * a}", "$m·$a.")
        },
        k("Cylinder volume", "V = πr²h") {
            q("Radius $a, height $m. Find the volume.", "${a * a * m}π", "π·$a²·$m.")
        },
        k("Cone volume", "V = ⅓πr²h") {
            q("Radius 3, height $m. Find the volume of the cone.", "${3 * m}π", "⅓π·9·$m.")
        },
        k("Sphere volume", "V = (4/3)πr³") {
            q("Find the volume of a sphere of radius $m.", pf(4 * m * m * m, 3), "(4/3)π·$m³.")
        },
        k("Chord length", "c = 2√(r² − d²)") {
            q("A chord is ${3 * m} from the center of a circle of radius ${5 * m}. Find its length.", "${8 * m}", "2√(${25 * m * m} − ${9 * m * m}).")
        },
        k("Tangent–secant theorem", "t² = external × whole") {
            q("A secant's external part is $a, whole ${a * m * m}. Find the tangent.", "${a * m}", "t² = $a·${a * m * m}.")
        },
        k("Intersecting chords", "ab = cd") {
            q("Chords cross: pieces $m and ${2 * a}, and $a and x. Find x.", "${2 * m}", "$m·${2 * a} = $a·x.")
        },
        k("Angle bisector theorem", "BD/DC = AB/AC") {
            q("In triangle ABC, AB = ${m * a} and AC = $m. The bisector from A meets BC at D. Find BD/DC.", "$a", "BD/DC = AB/AC = ${m * a}/$m.")
        },
        k("Equilateral triangle area", "A = (√3/4)s²") {
            q("Find the area of an equilateral triangle with side ${2 * m}.", "${m * m}√3", "(√3/4)·${4 * m * m}.")
        },
        k("Diagonal of a square", "d = s√2") {
            q("Find the diagonal of a square of side $m.", "${m}√2", "√2·$m.")
        },
    ),
    "Non-Euclidean Geometry" to listOf(
        k("Spherical triangle area", "A = R²(α + β + γ − π)") {
            q("On a unit sphere a triangle has angle sum π + π/$m. Find its area.", "π/$m", "Excess π/$m times R² = 1.")
        },
        k("Hyperbolic triangle area", "A = π − (α + β + γ)") {
            q("A hyperbolic triangle (curvature −1) has angles π/${m + 2}, π/${m + 2}, π/${m + 2}. Find its area.", pf(m - 1, m + 2), "π − 3π/${m + 2}.")
        },
        k("Angle sum on a sphere", "α + β + γ > π") {
            q("Can a spherical triangle have angles summing to ${180 + m}°?", "yes", "Spherical angle sums exceed 180°.")
        },
        k("Great-circle distance", "d = Rθ") {
            q("Two points on a sphere of radius $m are separated by central angle π/$a. Find the distance.", pf(m, a), "d = $m·π/$a.")
        },
        k("Sphere surface area", "4πR²") {
            q("Find the area of a sphere of radius $m.", "${4 * m * m}π", "4π·$m².")
        },
        k("Lune area", "A = 2θR²") {
            q("Find the area of a lune with angle π/$a on a sphere of radius $m.", pf(2 * m * m, a), "2·(π/$a)·$m².")
        },
        k("Hyperbolic circumference", "C = 2π sinh r") {
            q("Find the circumference of a hyperbolic circle of radius ln $m.", "π(${m} − 1/$m) ≈ ${d4(2 * PI * sinh(ln(m.toDouble())))}", "sinh(ln $m) = ($m − 1/$m)/2.")
        },
        k("Hyperbolic area of a disk", "A = 4π sinh²(r/2)") {
            q("Find the area of a hyperbolic disk of radius 2 ln $m.", d4(4 * PI * sinh(ln(m.toDouble())).pow(2)), "r/2 = ln $m.")
        },
        k("Spherical law of cosines", "cos c = cos a cos b + sin a sin b cos C") {
            q("Unit sphere, a = b = π/2, C = π/$m. Find c.", "π/$m", "cos c = cos(π/$m).")
        },
        k("Euclid's fifth postulate", "Hyperbolic plane: infinitely many parallels") {
            q("Through a point off a line in the hyperbolic plane, how many parallels (case $m)?", "infinitely many", "The parallel postulate fails.")
        },
        k("Poincaré disk distance from center", "d = 2 artanh(|z|)") {
            q("Find the hyperbolic distance from 0 to 1/$m in the Poincaré disk.", d4(2 * atanh(1.0 / m)), "2·artanh(1/$m) = ln(${m + 1}/${m - 1}).")
        },
        k("Upper half-plane vertical distance", "d = ln(y₂/y₁)") {
            q("Find the distance from i to ${m}i in the upper half-plane.", "ln $m ≈ ${d4(ln(m.toDouble()))}", "ln($m/1).")
        },
        k("Tiling by regular polygons", "1/p + 1/q < 1/2 is hyperbolic") {
            q("Is the tiling {${m + 5}, 3} spherical, Euclidean or hyperbolic?", if (m + 5 > 6) "hyperbolic" else "Euclidean", "1/${m + 5} + 1/3 vs 1/2.")
        },
        k("Defect", "δ = 180° − angle sum") {
            q("A hyperbolic triangle has angles $m°, ${2 * m}°, ${3 * m}°. Find the defect.", "${180 - 6 * m}°", "180 − ${6 * m}.")
        },
        k("Spherical excess", "E = angle sum − 180°") {
            q("A spherical triangle has angles 90°, 90°, ${m * 2}°. Find the excess.", "${m * 2}°", "${180 + 2 * m} − 180.")
        },
        k("Gauss–Bonnet for a sphere", "∫K dA = 4π") {
            q("Find ∫K dA over a sphere of radius $m.", "4π", "K = 1/$m², area ${4 * m * m}π.")
        },
        k("Antipodal points", "Antipode of (x, y, z) is (−x, −y, −z)") {
            q("Find the antipode of ($m, −$a, $b) on a sphere.", "(−$m, $a, −$b)", "Negate each coordinate.")
        },
        k("Area of a spherical cap", "A = 2πRh") {
            q("A cap of height $a on a sphere of radius ${m + a}.", "${2 * (m + a) * a}π", "2π·${m + a}·$a.")
        },
        k("Elliptic geometry lines", "Any two lines meet") {
            q("In elliptic geometry, how many points do two distinct lines share (case $m)?", "1 (2 on the sphere model)", "Great circles meet at antipodes.")
        },
    ),
    "Projective Geometry" to listOf(
        k("Homogeneous coordinates", "(x, y) ↦ [x : y : 1]") {
            q("Write ($m, $a) in homogeneous coordinates.", "[$m : $a : 1]", "Append 1.")
        },
        k("Dehomogenize", "[x : y : z] ↦ (x/z, y/z)") {
            q("Find the affine point of [${2 * m} : ${2 * a} : 2].", "($m, $a)", "Divide by 2.")
        },
        k("Line through two points", "ℓ = p × q") {
            q("Find the line through [1 : 0 : 1] and [0 : $m : 1].", "[$m : 1 : −$m]", "Cross product.")
        },
        k("Intersection of lines", "p = ℓ₁ × ℓ₂") {
            q("Intersect x = $m and y = $a.", "[$m : $a : 1]", "Point ($m, $a).")
        },
        k("Points at infinity", "z = 0") {
            q("Where do lines of slope $m meet?", "[1 : $m : 0]", "Direction (1, $m).")
        },
        k("Cross-ratio", "(A, B; C, D) = (AC·BD)/(BC·AD)") {
            q("Find (0, $m; ${2 * m}, ${3 * m}).", fr(4, 3), "(${2 * m}·${3 * m - m})/((${2 * m} − $m)·${3 * m}).")
        },
        k("Number of points of P²(F_q)", "q² + q + 1") {
            val p = nthPrime(r % 8 + 1)
            q("How many points does P²(F₍$p₎) have (case $m)?", "${p * p + p + 1}", "$p² + $p + 1.")
        },
        k("Lines through a point in P²(F_q)", "q + 1") {
            val p = nthPrime(r % 8 + 1)
            q("How many lines pass through a point of P²(F₍$p₎) (case $m)?", "${p + 1}", "$p + 1.")
        },
        k("Conics through 5 points", "5 general points fix one conic") {
            q("How many conics pass through 5 general points (case $m)?", "1", "A conic has 5 degrees of freedom.")
        },
        k("Bézout's theorem", "deg C · deg D intersections") {
            q("How many intersections do curves of degree $m and $a have (counted properly)?", "${m * a}", "$m·$a.")
        },
        k("Projective transformation count", "4 points determine a transformation of P²") {
            q("How many general points fix a projective map of P^$a (case $m)?", "${a + 2}", "n + 2 for Pⁿ.")
        },
        k("Duality", "Points ↔ lines") {
            q("The dual of the point [$m : $a : 1] is which line?", "${m}x + ${a}y + z = 0", "Swap roles.")
        },
        k("Collinearity determinant", "det[p q r] = 0") {
            q("Are [1:0:1], [0:1:1], [$m : ${1 - m} : 1] collinear?", "yes", "x + y = z for all three.")
        },
        k("Dimension of conics", "Conics form P⁵") {
            q("Plane curves of degree $a form a projective space Pᴺ. Find N + $m.", "${(a + 1) * (a + 2) / 2 - 1 + m}", "Count monomials: C(${a + 2}, 2) = ${(a + 1) * (a + 2) / 2}.", "Subtract 1 for N, then add $m.")
        },
        k("Harmonic conjugate", "(A, B; C, D) = −1") {
            q("A = 0, B = ${2 * m}, C = $m. Find D with cross-ratio −1.", "∞ (the point at infinity)", "The midpoint's harmonic conjugate is at infinity.")
        },
        k("Fixed points of a Möbius map", "z = (az + b)/(cz + d)") {
            q("Find the fixed points of z ↦ ${m * m}/z.", "±$m", "z² = ${m * m}.")
        },
        k("Pappus configuration", "9 points and 9 lines") {
            q("How many points and lines are in $m copies of the Pappus configuration?", "${9 * m} points, ${9 * m} lines", "9 each per copy.")
        },
        k("Fano plane", "7 points, 7 lines, 3 per line") {
            q("In $m disjoint Fano planes, how many lines?", "${7 * m}", "7 each.")
        },
        k("Projective line over F_q", "q + 1 points") {
            val p = nthPrime(r % 8 + 1)
            q("How many points are on P¹(F₍$p₎) (case $m)?", "${p + 1}", "$p + 1.")
        },
    ),
    "Differential Geometry" to listOf(
        k("Curvature of a circle", "κ = 1/R") {
            q("Find the curvature of a circle of radius $m.", "1/$m", "κ = 1/R.")
        },
        k("Curvature of a parabola at its vertex", "κ = |y″|/(1 + y′²)^(3/2)") {
            q("Find κ of y = ${m}x² at x = 0.", "${2 * m}", "y″ = ${2 * m}, y′ = 0.")
        },
        k("Arc length of a helix", "L = 2π√(a² + b²) per turn") {
            q("Find the length of one turn (0 ≤ t ≤ 2π) of ⟨${3 * m}cos t, ${3 * m}sin t, ${4 * m}t⟩.", "${10 * m}π", "|r′| = ${5 * m}.")
        },
        k("Torsion of a helix", "τ = b/(a² + b²)") {
            q("Find the torsion of ⟨${3 * m}cos t, ${3 * m}sin t, ${4 * m}t⟩.", fr(4, 25 * m), "${4 * m}/${25 * m * m}.")
        },
        k("Gaussian curvature of a sphere", "K = 1/R²") {
            q("Find K for a sphere of radius $m.", "1/${m * m}", "1/R².")
        },
        k("Gaussian curvature of a cylinder", "K = κ₁κ₂ = 0") {
            q("Find K for a cylinder of radius $m.", "0", "One principal curvature is 0.")
        },
        k("Mean curvature of a sphere", "H = 1/R") {
            q("Find H for a sphere of radius $m.", "1/$m", "Both principal curvatures are 1/$m.")
        },
        k("First fundamental form of a plane", "E = G = 1, F = 0") {
            q("For r(u, v) = (${m}u, ${m}v, 0), find E.", "${m * m}", "r_u·r_u = $m².")
        },
        k("Surface area element", "dA = √(EG − F²) du dv") {
            q("r(u, v) = (${m}u, ${a}v, 0). Find √(EG − F²).", "${m * a}", "E = ${m * m}, G = ${a * a}, F = 0.")
        },
        k("Gauss–Bonnet", "∫K dA + ∫k_g ds = 2πχ") {
            q("Find ∫K dA over a closed surface of genus $m.", "${2 * (2 - 2 * m)}π", "χ = 2 − 2·$m = ${2 - 2 * m}.", "∫K dA = 2πχ.")
        },
        k("Torus curvature extremes", "K = cos v/(r(R + r cos v))") {
            q("Torus with R = ${m + 1}, r = 1. Find K on the outer equator.", "1/${m + 2}", "cos 0/(1·${m + 2}).")
        },
        k("Speed of a curve", "|r′(t)|") {
            q("Find the speed of r(t) = ⟨${5 * m}t, ${12 * m}t⟩.", "${13 * m}", "√(${25 * m * m} + ${144 * m * m}).")
        },
        k("Unit normal of a circle", "N points to the center") {
            q("Find N at (${m}, 0) for the circle of radius $m about the origin.", "⟨−1, 0⟩", "Toward the center.")
        },
        k("Frenet: binormal", "B = T × N") {
            q("T = ⟨1, 0, 0⟩, N = ⟨0, 1, 0⟩ (case $m). Find B.", "⟨0, 0, 1⟩", "i × j = k.")
        },
        k("Geodesics of a plane", "Straight lines") {
            q("Find the geodesic distance from (0, 0) to (${3 * m}, ${4 * m}) in the plane.", "${5 * m}", "Straight line.")
        },
        k("Geodesic on a sphere", "Great circles") {
            q("Find the shortest distance between the poles of a sphere of radius $m.", "${m}π", "Half a great circle.")
        },
        k("Christoffel symbols in polar coordinates", "Γʳ_θθ = −r") {
            q("Find Γʳ_θθ at r = $m.", "−$m", "Γʳ_θθ = −r.")
        },
        k("Shape operator eigenvalues", "Principal curvatures") {
            q("A cylinder of radius $m has which principal curvatures?", "1/$m and 0", "Around and along.")
        },
        k("Euler characteristic of a sphere with handles", "χ = 2 − 2g") {
            q("Find χ for a surface of genus $m.", "${2 - 2 * m}", "2 − 2·$m.")
        },
    ),
)
