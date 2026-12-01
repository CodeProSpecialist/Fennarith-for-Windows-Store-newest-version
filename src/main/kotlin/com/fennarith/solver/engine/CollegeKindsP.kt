package com.fennarith.solver.engine

import kotlin.math.*

private fun ncr(n: Int, k: Int) = binomial(n, k).toDouble()

internal val KINDS_P: Map<String, List<Kind>> = mapOf(
    "Design Theory" to listOf(
        k("BIBD block count", "b = λv(v − 1)/(k(k − 1))") {
            q("A Steiner triple system (k = 3, λ = 1) has v = ${6 * m + 3} points. Find the number of blocks b.", "${(6 * m + 3) * (6 * m + 2) / 6}", "b = v(v − 1)/6.")
        },
        k("Replication number", "r = λ(v − 1)/(k − 1)") {
            q("Find r for a Steiner triple system on ${6 * m + 3} points.", "${(6 * m + 2) / 2}", "(v − 1)/2.")
        },
        k("Fisher's inequality", "b ≥ v") {
            q("A 2-design has v = ${m + 5}. What is the least possible b?", "${m + 5}", "Fisher: b ≥ v.")
        },
        k("Symmetric design", "b = v, r = k") {
            q("A symmetric design has v = ${m + 6} and k = $a. Find b and r.", "b = ${m + 6}, r = $a", "Symmetric means b = v, r = k.")
        },
        k("Projective plane of order n", "n² + n + 1 points") {
            val n = nthPrime(r % 8 + 1)
            q("How many points does a projective plane of order $n have (case $m)?", "${n * n + n + 1}", "$n² + $n + 1.")
        },
        k("Affine plane of order n", "n² points, n² + n lines") {
            val n = nthPrime(r % 8 + 1)
            q("How many lines does an affine plane of order $n have (case $m)?", "${n * n + n}", "$n² + $n.")
        },
        k("Latin squares", "Cyclic square L(i, j) = i + j mod n") {
            q("In the cyclic Latin square of order ${m + 2}, with entries L(i, j) = (i + j) mod ${m + 2}, find the entry in row $a, column ${a + 1}.", "${(2 * a + 1) % (m + 2)}", "($a + ${a + 1}) mod ${m + 2}.")
        },
        k("Orthogonal Latin squares", "At most n − 1 MOLS of order n") {
            q("What is the maximum number of mutually orthogonal Latin squares of order ${m + 2}?", "at most ${m + 1}", "n − 1.")
        },
        k("Steiner triple existence", "v ≡ 1 or 3 (mod 6)") {
            q("Does a Steiner triple system on ${6 * m + 1} points exist?", "yes", "${6 * m + 1} ≡ 1 (mod 6).")
        },
        k("Pairs covered", "Each pair appears λ times") {
            q("A 2-(${m + 4}, 3, $a) design: count pair occurrences.", "${a * (m + 4) * (m + 3) / 2}", "λ·C(${m + 4}, 2).")
        },
        k("Blocks through a point", "r = bk/v") {
            q("b = ${m * 6}, k = 3, v = ${m * 2}. Find r.", "9", "${m * 18}/${m * 2}.")
        },
        k("Hadamard matrix order", "n = 1, 2 or a multiple of 4") {
            q("Can a Hadamard matrix of order ${4 * m} exist?", "possibly (multiple of 4)", "The order must be 1, 2 or 4k.")
        },
        k("Difference sets", "k(k − 1) = λ(v − 1)") {
            q("A (v, k, λ) difference set has k = ${m + 1}, λ = 1. Find v.", "${m * (m + 1) + 1}", "v = k(k − 1)/λ + 1.")
        },
        k("Resolvable designs", "Parallel classes partition the points") {
            q("A resolvable design on ${3 * m} points with blocks of 3 has how many blocks per parallel class?", "$m", "${3 * m}/3.")
        },
        k("Kirkman schoolgirls", "v = 15: 7 days of 5 triples") {
            q("Kirkman with ${6 * m + 3} girls in triples: how many triples per day?", "${2 * m + 1}", "${6 * m + 3}/3.")
        },
        k("Experimental design: factorial runs", "2ᵏ runs") {
            q("A full 2-level factorial with $m factors needs how many runs?", "${1L shl m}", "2^$m.")
        },
        k("Fractional factorial", "2^(k − p) runs") {
            q("A 2^(${m + 2} − 2) fractional factorial has how many runs?", "${1L shl m}", "2^$m.")
        },
        k("Block size in a balanced incomplete design", "k = rv/b") {
            q("r = $a, v = ${3 * m}, b = ${a * m}. Find k.", "3", "${3 * a * m}/${a * m}.")
        },
        k("Covering numbers", "C(v, k, t) ≥ ⌈v/k⌉ for t = 1") {
            q("Cover ${m * a + 1} points with blocks of size $a. Least number of blocks?", "${m + 1}", "⌈${m * a + 1}/$a⌉.")
        },
    ),
    "Probability Theory" to listOf(
        k("Classical probability", "P = favorable/total") {
            q("Draw one card from ${m + a} cards, $a of them red. P(red)?", fr(a, m + a), "$a/${m + a}.")
        },
        k("Complement rule", "P(Aᶜ) = 1 − P(A)") {
            q("P(A) = 1/$m. Find P(not A).", fr(m - 1, m), "1 − 1/$m.")
        },
        k("Independent events", "P(A ∩ B) = P(A)P(B)") {
            q("P(A) = 1/$m, P(B) = 1/$a, independent. Find P(A and B).", fr(1, m * a), "1/$m · 1/$a.")
        },
        k("Addition rule", "P(A ∪ B) = P(A) + P(B) − P(A ∩ B)") {
            q("P(A) = 1/2, P(B) = 1/$m, P(A ∩ B) = 1/${2 * m}. Find P(A ∪ B).", fr(m + 1, 2 * m), "1/2 + 1/$m − 1/${2 * m}.")
        },
        k("Conditional probability", "P(A | B) = P(A ∩ B)/P(B)") {
            q("P(A ∩ B) = 1/${m * a}, P(B) = 1/$a. Find P(A | B).", fr(1, m), "(1/${m * a})/(1/$a).")
        },
        k("Bayes' theorem", "P(A | B) = P(B | A)P(A)/P(B)") {
            q("P(B | A) = 1/2, P(A) = 1/${m + a}, P(B) = 1/$a. Find P(A | B).", fr(a, 2 * (m + a)), "P(A | B) = (1/2)(1/${m + a})/(1/$a).", "= $a/${2 * (m + a)}.")
        },
        k("Binomial probability", "C(n, k)pᵏ(1 − p)ⁿ⁻ᵏ") {
            q("Flip a fair coin $m times. P(exactly 1 head)?", fr(m.toLong(), 1L shl m), "C($m, 1)/2^$m.")
        },
        k("Expected value of a die", "E = Σ x P(x)") {
            q("Find E for a fair ${2 * m}-sided die (1 to ${2 * m}).", fr(2 * m + 1, 2), "(${2 * m} + 1)/2.")
        },
        k("Variance of a Bernoulli", "Var = p(1 − p)") {
            q("Find Var of a Bernoulli with p = 1/$m.", fr(m - 1, m * m), "(1/$m)(${m - 1}/$m).")
        },
        k("Geometric distribution", "E = 1/p") {
            q("Expected trials until the first success with p = 1/$m?", "$m", "1/p.")
        },
        k("Poisson probability", "P(0) = e^(−λ)") {
            q("Find P(X = 0) for Poisson with λ = $m.", d4(exp(-m.toDouble())), "e^(−$m).")
        },
        k("Exponential distribution", "P(X > t) = e^(−λt)") {
            q("λ = 1/$m. Find P(X > ${2 * m}).", d4(exp(-2.0)), "e^(−2).")
        },
        k("Uniform distribution", "P = length/total") {
            q("X ~ U(0, ${m + a}). Find P(X < $a).", fr(a, m + a), "$a/${m + a}.")
        },
        k("Linearity of expectation", "E[X + Y] = E[X] + E[Y]") {
            q("E[X] = $m, E[Y] = $a. Find E[${2}X + 3Y].", "${2 * m + 3 * a}", "2·$m + 3·$a.")
        },
        k("Variance of a sum", "Var(X + Y) = Var X + Var Y (independent)") {
            q("Var X = $m, Var Y = $a, independent. Find Var(X − Y).", "${m + a}", "Variances add.")
        },
        k("Normal standardization", "z = (x − μ)/σ") {
            q("μ = ${10 * m}, σ = $a, x = ${10 * m + 2 * a}. Find z.", "2", "(${2 * a})/$a.")
        },
        k("Chebyshev's inequality", "P(|X − μ| ≥ kσ) ≤ 1/k²") {
            q("Bound P(|X − μ| ≥ ${m}σ).", fr(1, m * m), "1/$m².")
        },
        k("Hypergeometric", "C(K, k)C(N − K, n − k)/C(N, n)") {
            q("From $m red and 2 blue, draw 2. P(both blue)?", fr(1, (m + 2) * (m + 1) / 2), "1/C(${m + 2}, 2).")
        },
        k("Birthday problem", "1 − Π(1 − i/365)") {
            val n = m + 10
            var pr = 1.0; for (i in 0 until n) pr *= (365.0 - i) / 365.0
            q("P(some shared birthday) among $n people.", d4(1 - pr), "1 − Π(365 − i)/365 for i < $n.")
        },
    ),
)
