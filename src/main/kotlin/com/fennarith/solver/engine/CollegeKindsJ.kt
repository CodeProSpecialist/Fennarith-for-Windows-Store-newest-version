package com.fennarith.solver.engine

import kotlin.math.*

private fun g(x: Int, y: Int) = gcd(x.toLong(), y.toLong()).toInt()
private fun lcm(x: Int, y: Int) = x / g(x, y) * y

internal val KINDS_J: Map<String, List<Kind>> = mapOf(
    "Abstract Algebra I" to listOf(
        k("Order of an element in ℤₙ", "ord(k) = n/gcd(k, n)") {
            q("Find the order of $a in ℤ₍${m + a}₎.", "${(m + a) / g(a, m + a)}", "gcd($a, ${m + a}) = ${g(a, m + a)}.", "${m + a}/${g(a, m + a)}.")
        },
        k("Lagrange's theorem", "|H| divides |G|") {
            q("G has order ${m * a}. Can a subgroup have order $a?", "yes, $a divides ${m * a}", "Possible orders divide ${m * a}.")
        },
        k("Index of a subgroup", "[G : H] = |G|/|H|") {
            q("Find [G : H] for |G| = ${m * a}, |H| = $a.", "$m", "${m * a}/$a.")
        },
        k("Cyclic group generators", "φ(n) generators") {
            q("How many generators does ℤ₍$m₎ have?", "${phi(m.toLong())}", "φ($m).")
        },
        k("Symmetric group order", "|Sₙ| = n!") {
            q("Find |S₍${r % 6 + 2}₎| + $m.", "${fact(r % 6 + 2) + m.toBigInteger()}", "|S₍${r % 6 + 2}₎| = ${r % 6 + 2}! = ${fact(r % 6 + 2)}.", "Add $m.")
        },
        k("Order of a permutation", "lcm of the cycle lengths") {
            q("Find the order of a permutation with cycles of lengths $a and ${m}.", "${lcm(a, m)}", "lcm($a, $m).")
        },
        k("Sign of a cycle", "A k-cycle has sign (−1)^(k−1)") {
            q("Find the sign of a ${m}-cycle.", if ((m - 1) % 2 == 0) "+1 (even)" else "−1 (odd)", "(−1)^${m - 1}.")
        },
        k("Dihedral group order", "|Dₙ| = 2n") {
            q("Find the order of the symmetry group of a regular ${m + 1}-gon.", "${2 * (m + 1)}", "${m + 1} rotations and ${m + 1} reflections.")
        },
        k("Direct product order", "|G × H| = |G||H|") {
            q("Find |ℤ₍$m₎ × ℤ₍$a₎|.", "${m * a}", "$m·$a.")
        },
        k("Element order in a product", "ord(g, h) = lcm(ord g, ord h)") {
            q("Find the order of (1, 1) in ℤ₍$m₎ × ℤ₍$a₎.", "${lcm(m, a)}", "lcm($m, $a).")
        },
        k("Cyclic product test", "ℤₘ × ℤₙ is cyclic iff gcd(m, n) = 1") {
            q("Is ℤ₍$m₎ × ℤ₍$a₎ cyclic?", if (g(m, a) == 1) "yes" else "no (gcd ${g(m, a)})", "gcd($m, $a) = ${g(m, a)}.")
        },
        k("Number of subgroups of ℤₙ", "One subgroup per divisor") {
            q("How many subgroups does ℤ₍${m * 2}₎ have?", "${(1..m * 2).count { (m * 2) % it == 0 }}", "Count the divisors of ${m * 2}.")
        },
        k("Homomorphism kernel size", "|G|/|ker| = |image|") {
            q("φ: G → H is onto, |G| = ${m * a}, |H| = $m. Find |ker φ|.", "$a", "${m * a}/$m.")
        },
        k("Conjugacy class size", "|cl(g)| = |G|/|C(g)|") {
            q("|G| = ${m * a}, |C(g)| = $a. Find |cl(g)|.", "$m", "${m * a}/$a.")
        },
        k("Cosets", "Number of left cosets = [G : H]") {
            q("How many cosets of ${m}ℤ in ℤ?", "$m", "ℤ/${m}ℤ has $m elements.")
        },
        k("Groups of prime order", "Prime order implies cyclic") {
            val p = nthPrime(r + 1)
            q("How many groups of order $p are there (up to isomorphism)?", "1", "$p is prime, so ℤ₍$p₎.")
        },
        k("Inverse in ℤₙ*", "a·a⁻¹ ≡ 1") {
            val n = nthPrime(r % 10 + 4).toInt(); val x = r / 10 + 2
            q("Find the inverse of $x mod $n.", "${modInv(x.toLong(), n.toLong())}", "Solve $x·y ≡ 1 (mod $n).")
        },
        k("Class equation", "|G| = |Z| + Σ[G : C(gᵢ)]") {
            q("|G| = ${m * 2 + 2} and |Z(G)| = 2. How many elements lie in the noncentral classes?", "${m * 2}", "${m * 2 + 2} − 2.")
        },
        k("Abelian groups of order p²", "ℤ_{p²} or ℤ_p × ℤ_p") {
            val p = nthPrime(r + 1)
            q("How many abelian groups of order ${p * p} are there?", "2", "Partitions of 2: (2) and (1, 1).")
        },
    ),
)
