package com.fennarith.solver.engine

import kotlin.math.*

internal val KINDS_N: Map<String, List<Kind>> = mapOf(
    "Topology" to listOf(
        k("Euler characteristic of a polyhedron", "χ = V − E + F") {
            q("A polyhedron has ${2 * m} vertices, ${3 * m} edges and ${m + 2} faces. Find χ.", "2", "${2 * m} − ${3 * m} + ${m + 2}.")
        },
        k("Genus from χ", "g = (2 − χ)/2") {
            q("A closed orientable surface has χ = ${2 - 2 * m}. Find its genus.", "$m", "(2 − (${2 - 2 * m}))/2.")
        },
        k("Connected sum", "χ(M # N) = χ(M) + χ(N) − 2") {
            q("Find χ of the connected sum of $m tori.", "${2 - 2 * m}", "The connected sum of $m tori is the genus-$m surface.", "χ = 2 − 2·$m.")
        },
        k("Non-orientable genus", "χ = 2 − k for k cross-caps") {
            q("Find χ of the connected sum of $m projective planes.", "${2 - m}", "2 − $m.")
        },
        k("Open sets of a finite topology", "Discrete topology has 2ⁿ open sets") {
            q("How many open sets does the discrete topology on $m points have?", "${1L shl m}", "Every subset is open.")
        },
        k("Indiscrete topology", "Only ∅ and X are open") {
            q("How many open sets does the indiscrete topology on $m points have?", "2", "∅ and X.")
        },
        k("Compactness of intervals", "Closed bounded intervals are compact") {
            q("Is [−$m, $a] compact in ℝ?", "yes", "Closed and bounded.")
        },
        k("Connectedness", "Intervals are connected") {
            q("Is [0, $m] ∪ [${m + 1}, ${m + a}] connected?", "no", "There is a gap at ($m, ${m + 1}).")
        },
        k("Components", "Count the separated pieces") {
            q("How many components does [0,1] ∪ [2,3] ∪ … with $m intervals have?", "$m", "The intervals are disjoint and separated.")
        },
        k("Homeomorphism invariants", "χ distinguishes surfaces") {
            q("Is a genus-$m surface homeomorphic to a genus-${m + a} surface?", "no", "χ ${2 - 2 * m} ≠ ${2 - 2 * (m + a)}.")
        },
        k("Fundamental group of a circle", "π₁(S¹) = ℤ") {
            q("What is the winding number of the loop t ↦ e^(${m}it), 0 ≤ t ≤ 2π?", "$m", "It wraps $m times.")
        },
        k("Product of spaces", "Products of compact spaces are compact") {
            q("Is [0, $m]^$a compact?", "yes", "Tychonoff / Heine–Borel.")
        },
        k("Closure", "cl((a, b)) = [a, b]") {
            q("Find the closure of (−$m, $a) in ℝ.", "[−$m, $a]", "Add the endpoints.")
        },
        k("Interior", "int([a, b]) = (a, b)") {
            q("Find the interior of [−$m, $a].", "(−$m, $a)", "Remove the endpoints.")
        },
        k("Boundary", "∂A = cl A − int A") {
            q("Find the boundary of [$a, ${a + m}].", "{$a, ${a + m}}", "Closure minus interior.")
        },
        k("Metric balls", "B(x, r) = {y : d(x, y) < r}") {
            q("Find the open ball B($m, $a) in ℝ.", "(${m - a}, ${m + a})", "$m ± $a.")
        },
        k("Quotient: circle from an interval", "[0, 1]/(0 ~ 1) ≅ S¹") {
            q("Glue the ends of [0, $m]. What space results?", "a circle", "Identifying the endpoints closes the loop.")
        },
        k("Cell counts of a torus", "1 vertex, 2 edges, 1 face") {
            q("Find V − E + F for $m tori built with 1 vertex, 2 edges and 1 face each.", "0", "Each gives 1 − 2 + 1 = 0.")
        },
        k("Hausdorff check", "Metric spaces are Hausdorff") {
            q("Can the points $m and ${m + a} be separated by disjoint open sets in ℝ?", "yes", "Use balls of radius ${fr(a, 2)}.")
        },
    ),
    "Algebraic Topology" to listOf(
        k("Homology of spheres", "Hₖ(Sⁿ) = ℤ for k = 0, n") {
            q("Find H₍$m₎(S^$m).", "ℤ", "Top homology of a sphere.")
        },
        k("Betti numbers of a torus", "b₀ = 1, b₁ = 2, b₂ = 1") {
            q("Find b₁ of the ${m}-dimensional torus.", "$m", "C($m, 1).")
        },
        k("Betti numbers of higher tori", "bₖ(Tⁿ) = C(n, k)") {
            q("Find b₂ of the ${m}-torus.", "${binomial(m, 2)}", "C($m, 2).")
        },
        k("Euler characteristic from Betti numbers", "χ = Σ(−1)ᵏbₖ") {
            q("b₀ = 1, b₁ = ${2 * m}, b₂ = 1. Find χ.", "${2 - 2 * m}", "1 − ${2 * m} + 1.")
        },
        k("First homology of a surface", "H₁(Σ_g) = ℤ^(2g)") {
            q("Find the rank of H₁ for a genus-$m surface.", "${2 * m}", "2g.")
        },
        k("Fundamental group of a wedge of circles", "Free group on n generators") {
            q("Find the rank of π₁ of a wedge of $m circles.", "$m", "Free on $m generators.")
        },
        k("Fundamental group of a torus", "π₁(T²) = ℤ²") {
            q("Find π₁ of the product of $m circles.", "ℤ^$m", "Product of $m copies of ℤ.")
        },
        k("Covering degree", "S¹ → S¹, z ↦ zⁿ") {
            q("Find the degree of the cover z ↦ z^$m.", "$m", "Each point has $m preimages.")
        },
        k("Degree of the antipodal map", "deg = (−1)^(n+1) on Sⁿ") {
            q("Find the degree of the antipodal map on S^$m.", if ((m + 1) % 2 == 0) "1" else "−1", "(−1)^${m + 1}.")
        },
        k("Lefschetz number of the identity", "L(id) = χ") {
            q("Find L(id) on a genus-$m surface.", "${2 - 2 * m}", "χ = 2 − 2·$m.")
        },
        k("Euler characteristic of a CW complex", "χ = Σ(−1)ᵏcₖ") {
            q("A CW complex has $m 0-cells, ${m + a} 1-cells and $a 2-cells. Find χ.", "0", "$m − ${m + a} + $a.")
        },
        k("Homology of ℝPⁿ", "H₁(ℝPⁿ) = ℤ/2 for n ≥ 2") {
            q("Find H₁(ℝP^${m}).", "ℤ/2", "The generator has order 2.")
        },
        k("Homology of a point", "H₀ = ℤ, others 0") {
            q("Find H₍$m₎ of a point.", "0", "Only H₀ is nonzero.")
        },
        k("Mayer–Vietoris for S¹", "Two arcs overlapping in two pieces") {
            q("Cover a circle with 2 arcs meeting in 2 pieces (case $m). Find rank H₁.", "1", "Mayer–Vietoris: rank H₁ = (overlap pieces) − (arcs) + 1 = 2 − 2 + 1 = 1.")
        },
        k("Reduced homology of a wedge of spheres", "H̃ₙ(∨Sⁿ) = ℤᵏ") {
            q("Find the rank of H₍$a₎ of a wedge of $m copies of S^$a.", "$m", "One generator per sphere.")
        },
        k("Contractible spaces", "All reduced homology is 0") {
            q("Find H₍$m₎ of a disk.", "0", "The disk is contractible.")
        },
        k("Brouwer fixed point", "Continuous self-maps of a disk have a fixed point") {
            q("Does every continuous map from the $m-disk to itself have a fixed point?", "yes", "Brouwer.")
        },
        k("Klein bottle homology", "H₁ = ℤ ⊕ ℤ/2") {
            q("Find the rank (free part) of H₁ of the connected sum of $m Klein bottles.", "${2 * m - 1}", "The connected sum of $m Klein bottles = ${2 * m} projective planes, rank ${2 * m} − 1.")
        },
        k("Cup length of a torus", "Products of 1-classes") {
            q("Find the cup length of the ${m}-torus.", "$m", "x₁⌣…⌣x₍$m₎ ≠ 0.")
        },
    ),
    "Combinatorics" to listOf(
        k("Multinomial coefficients", "n!/(a!b!c!)") {
            q("Arrange $a A's, 2 B's and $m C's in a row.", "${fact(a + 2 + m) / (fact(a) * fact(2) * fact(m))}", "(${a + 2 + m})!/($a!·2!·$m!).")
        },
        k("Catalan numbers", "Cₙ = C(2n, n)/(n + 1)") {
            val n = r % 10 + 1
            q("Count balanced strings of $n pairs of parentheses, times $m.", "${binomial(2 * n, n) / (n + 1).toBigInteger() * m.toBigInteger()}", "C₍$n₎ = ${binomial(2 * n, n) / (n + 1).toBigInteger()}.", "Times $m.")
        },
        k("Stirling numbers of the second kind", "S(n, 2) = 2ⁿ⁻¹ − 1") {
            q("Partition $m objects into 2 nonempty groups.", "${(1L shl (m - 1)) - 1}", "2^${m - 1} − 1.")
        },
        k("Circular arrangements", "(n − 1)!") {
            q("Seat $m people at a round table.", "${fact(m - 1)}", "(${m - 1})!.")
        },
        k("Necklaces with reflection", "(n − 1)!/2") {
            q("How many bracelets use ${m + 1} distinct beads?", "${fact(m) / 2.toBigInteger()}", "$m!/2.")
        },
        k("Binomial identity", "Σ C(n, k) = 2ⁿ") {
            q("Find Σₖ C($m, k).", "${1L shl m}", "2^$m.")
        },
        k("Vandermonde's identity", "Σ C(m, k)C(n, r − k) = C(m + n, r)") {
            q("Find Σₖ C($m, k)C($a, 2 − k).", "${binomial(m + a, 2)}", "C(${m + a}, 2).")
        },
        k("Hockey-stick identity", "Σᵢ C(i, k) = C(n + 1, k + 1)") {
            q("Find C(2, 2) + C(3, 2) + … + C(${m + 2}, 2).", "${binomial(m + 3, 3)}", "C(${m + 3}, 3).")
        },
        k("Lattice paths", "C(a + b, a)") {
            q("Count monotone paths from (0, 0) to ($m, $a).", "${binomial(m + a, a)}", "C(${m + a}, $a).")
        },
        k("Ballot problem", "(a − b)/(a + b)·C(a + b, a)") {
            q("A gets ${m + 1} votes, B gets 1. In how many orders is A always ahead?", "${m}", "(${m + 1} − 1)/(${m + 2})·${m + 2}.")
        },
        k("Integer compositions", "2ⁿ⁻¹") {
            q("How many compositions does $m have?", "${1L shl (m - 1)}", "2^${m - 1}.")
        },
        k("Compositions into k parts", "C(n − 1, k − 1)") {
            q("Write ${m + a} as an ordered sum of $a positive parts.", "${binomial(m + a - 1, a - 1)}", "C(${m + a - 1}, ${a - 1}).")
        },
        k("Generating functions", "1/(1 − x)^k has coefficients C(n + k − 1, k − 1)") {
            q("Find the x^$m coefficient of 1/(1 − x)^$a.", "${binomial(m + a - 1, a - 1)}", "C(${m + a - 1}, ${a - 1}).")
        },
        k("Inclusion–exclusion: onto maps", "Σ(−1)ʲC(k, j)(k − j)ⁿ") {
            q("Count onto functions from a ${m + 1}-set to a 2-set.", "${(1L shl (m + 1)) - 2}", "2^${m + 1} − 2.")
        },
        k("Ramsey numbers", "R(3, 3) = 6") {
            q("What is R(3, 3) + $m?", "${6 + m}", "R(3, 3) = 6.")
        },
        k("Double counting edges", "Σ deg = 2E") {
            q("A ${a}-regular graph has ${2 * m} vertices. How many edges?", "${a * m}", "${2 * m}·$a/2.")
        },
        k("Fibonacci tilings", "Tilings of 1×n by 1s and 2s = Fₙ₊₁") {
            var x = 0L; var y = 1L; repeat(m + 1) { val t = x + y; x = y; y = t }
            q("Tile a 1×$m strip with 1×1 and 1×2 tiles.", "$x", "F₍${m + 1}₎.")
        },
        k("Burnside's lemma", "Orbits = average fixed points") {
            q("Color the 4 corners of a square with $m colors up to rotation.", "${(m.toLong() * m * m * m + 2L * m + m.toLong() * m) / 4}", "(m⁴ + 2m + m²)/4 with m = $m.")
        },
        k("Partitions of n", "p(n)") {
            val parts = listOf(1, 1, 2, 3, 5, 7, 11, 15, 22, 30, 42, 56, 77, 101, 135, 176, 231, 297, 385, 490, 627)
            val n = r % 21
            q("Find p($n) + $m.", "${parts[n] + m}", "p($n) = ${parts[n]}.")
        },
    ),
)
