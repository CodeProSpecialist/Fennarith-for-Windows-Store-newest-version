package com.fennarith.solver.engine

import kotlin.math.*

internal val KINDS_O: Map<String, List<Kind>> = mapOf(
    "Graph Theory" to listOf(
        k("Edges of a complete graph", "|E(Kₙ)| = n(n − 1)/2") {
            q("How many edges does K₍$m₎ have?", "${m * (m - 1) / 2}", "$m·${m - 1}/2.")
        },
        k("Edges of a complete bipartite graph", "|E(K_{m,n})| = mn") {
            q("How many edges does K₍$m,$a₎ have?", "${m * a}", "$m·$a.")
        },
        k("Cayley's formula", "Kₙ has nⁿ⁻² spanning trees") {
            val n = r % 8 + 2
            q("Count spanning trees of K₍$n₎, times $m.", "${n.toBigInteger().pow(n - 2) * m.toBigInteger()}", "$n^${n - 2} = ${n.toBigInteger().pow(n - 2)}.", "Times $m.")
        },
        k("Spanning trees of a cycle", "Cₙ has n spanning trees") {
            q("How many spanning trees does the cycle C₍${m + 1}₎ have?", "${m + 1}", "Remove any one edge.")
        },
        k("Chromatic number of a cycle", "2 if even, 3 if odd") {
            q("Find χ(C₍${m + 1}₎).", if ((m + 1) % 2 == 0) "2" else "3", "${m + 1} is ${if ((m + 1) % 2 == 0) "even" else "odd"}.")
        },
        k("Chromatic polynomial of a tree", "P(T, k) = k(k − 1)ⁿ⁻¹") {
            q("Color a tree with $a vertices using $m colors.", "${m.toBigInteger() * (m - 1).toBigInteger().pow(a - 1)}", "$m·${m - 1}^${a - 1}.")
        },
        k("Euler circuits", "All degrees even") {
            q("Does K₍${m + 1}₎ have an Euler circuit?", if (m % 2 == 0) "yes" else "no", "Each degree is $m.")
        },
        k("Hamiltonian cycles in Kₙ", "(n − 1)!/2") {
            q("Count Hamiltonian cycles in K₍${m + 1}₎.", "${fact(m) / 2.toBigInteger()}", "$m!/2.")
        },
        k("Planarity bound", "E ≤ 3V − 6") {
            q("What is the most edges a simple planar graph on ${m + 3} vertices can have?", "${3 * (m + 3) - 6}", "3·${m + 3} − 6.")
        },
        k("Bipartite planarity bound", "E ≤ 2V − 4") {
            q("Max edges of a planar bipartite graph on ${m + 3} vertices?", "${2 * (m + 3) - 4}", "2·${m + 3} − 4.")
        },
        k("Degree sum", "Σ deg = 2E") {
            q("A graph has $m edges. Find its degree sum.", "${2 * m}", "2·$m.")
        },
        k("Trees: leaves", "A tree with a vertex of degree d has ≥ d leaves") {
            q("A tree has a vertex of degree $m. At least how many leaves?", "$m", "Each branch ends in a leaf.")
        },
        k("Adjacency matrix walks", "(Aᵏ)ᵢⱼ counts walks") {
            q("In K₍$m₎, count closed walks of length 2 at a vertex.", "${m - 1}", "(A²)ᵢᵢ = degree.")
        },
        k("Complement edges", "|E(Ḡ)| = C(n, 2) − |E|") {
            q("G has ${m + 2} vertices and $m edges. Find |E(Ḡ)|.", "${(m + 2) * (m + 1) / 2 - m}", "C(${m + 2}, 2) − $m.")
        },
        k("Matching in K_{n,n}", "n! perfect matchings") {
            q("Count perfect matchings in K₍$a,$a₎, times $m.", "${fact(a) * m.toBigInteger()}", "$a! = ${fact(a)}.", "Times $m.")
        },
        k("Hypercube", "Qₙ has 2ⁿ vertices, n2ⁿ⁻¹ edges") {
            q("Count edges of the hypercube Q₍$m₎.", "${m.toLong() * (1L shl (m - 1))}", "$m·2^${m - 1}.")
        },
        k("Shortest path in a grid", "Manhattan distance") {
            q("Find the shortest path length from (0,0) to ($m,$a) in the grid graph.", "${m + a}", "$m + $a steps.")
        },
        k("Turán's theorem (triangle-free)", "max edges ⌊n²/4⌋") {
            q("Max edges in a triangle-free graph on $m vertices?", "${m * m / 4}", "⌊$m²/4⌋.")
        },
        k("Wheel graph", "Wₙ has 2(n − 1) edges") {
            q("Count edges of the wheel with ${m + 1} vertices.", "${2 * m}", "Rim $m + spokes $m.")
        },
    ),
    "Coding Theory" to listOf(
        k("Hamming distance", "Count differing positions") {
            val x = Integer.toBinaryString(m * 37 % 256).padStart(8, '0'); val y = Integer.toBinaryString(a * 91 % 256).padStart(8, '0')
            q("Find the Hamming distance between $x and $y.", "${x.indices.count { x[it] != y[it] }}", "Compare position by position.")
        },
        k("Error detection", "Detects d − 1 errors") {
            q("A code has minimum distance ${m + 1}. How many errors can it detect?", "$m", "d − 1.")
        },
        k("Error correction", "Corrects ⌊(d − 1)/2⌋ errors") {
            q("A code has minimum distance ${m + 1}. How many errors can it correct?", "${m / 2}", "⌊$m/2⌋.")
        },
        k("Code rate", "R = k/n") {
            q("An [${m + a}, $m] code has what rate?", fr(m, m + a), "$m/${m + a}.")
        },
        k("Hamming code length", "n = 2ʳ − 1") {
            val rr = r % 8 + 2
            q("Find n and k for the Hamming code with $rr parity bits (case $m).", "n = ${(1 shl rr) - 1}, k = ${(1 shl rr) - 1 - rr}", "n = 2^$rr − 1, k = n − $rr.")
        },
        k("Repetition code", "[n, 1, n]") {
            q("Repeat each bit $m times. How many errors can be corrected?", "${(m - 1) / 2}", "⌊(${m} − 1)/2⌋.")
        },
        k("Parity check bit", "Total number of 1s even") {
            val x = Integer.toBinaryString(m * 29 % 128).padStart(7, '0')
            q("Find the even-parity bit for $x.", "${x.count { it == '1' } % 2}", "${x.count { it == '1' }} ones.")
        },
        k("Number of codewords", "q^k") {
            q("How many codewords does a binary [${m + 2}, $a] linear code have?", "${1L shl a}", "2^$a.")
        },
        k("Sphere-packing bound", "|C|·Σ C(n, i) ≤ 2ⁿ") {
            q("Volume of a Hamming ball of radius 1 in {0,1}^$m.", "${m + 1}", "C($m, 0) + C($m, 1).")
        },
        k("Singleton bound", "d ≤ n − k + 1") {
            q("Max distance of an [${m + a}, $m] code?", "${a + 1}", "${m + a} − $m + 1.")
        },
        k("Weight of a vector", "Number of nonzero entries") {
            val x = Integer.toBinaryString(m * 53 % 512).padStart(9, '0')
            q("Find the weight of $x.", "${x.count { it == '1' }}", "Count the 1s.")
        },
        k("Dual code dimension", "dim C⊥ = n − k") {
            q("Find dim C⊥ for an [${m + a}, $m] code.", "$a", "${m + a} − $m.")
        },
        k("Syndrome size", "Syndromes have n − k bits") {
            q("How many syndromes does an [${m + a}, $m] binary code have?", "${1L shl a}", "2^$a.")
        },
        k("ISBN-10 check digit", "Σ i·dᵢ ≡ 0 (mod 11)") {
            val digits = (1..9).map { (m * it + a) % 10 }
            val s = digits.mapIndexed { i, dd -> (10 - i) * dd }.sum()
            val check = (11 - s % 11) % 11
            q("Find the ISBN-10 check digit for ${digits.joinToString("")}.", if (check == 10) "X" else "$check", "Weighted sum ${s}.", "Choose the digit making it ≡ 0 mod 11.")
        },
        k("Burst errors", "A burst of length b") {
            q("How many bursts of length $a fit in a block of ${m + a}?", "${m + 1}", "Start positions 1..${m + 1}.")
        },
        k("Reed–Solomon distance", "d = n − k + 1 (MDS)") {
            q("A Reed–Solomon code [${m + 2 * a}, $m]. Find d.", "${2 * a + 1}", "${m + 2 * a} − $m + 1.")
        },
        k("Shannon capacity of a BSC", "C = 1 − H(p)") {
            val p = 1.0 / (m + 2)
            q("Find the capacity of a binary symmetric channel with p = 1/${m + 2}.", d4(1 + p * log2(p) + (1 - p) * log2(1 - p)), "H(p) = −p log p − (1 − p) log(1 − p).")
        },
        k("Entropy of a uniform source", "H = log₂ n") {
            q("Find the entropy of a uniform source on ${1 shl (r % 10 + 1)} symbols, plus $m.", "${r % 10 + 1 + m} bits", "log₂ ${1 shl (r % 10 + 1)} = ${r % 10 + 1}.")
        },
        k("Generator matrix size", "k × n") {
            q("What size is the generator matrix of an [${m + a}, $m] code?", "$m × ${m + a}", "k × n.")
        },
    ),
    "Cryptography" to listOf(
        k("Caesar cipher", "E(x) = x + k mod 26") {
            val letter = 'A' + (m % 26); val enc = 'A' + ((m + a) % 26)
            q("Encrypt $letter with shift $a (case $m).", "$enc", "${m % 26} + $a mod 26 = ${(m + a) % 26}.")
        },
        k("Affine cipher", "E(x) = ax + b mod 26") {
            q("Encrypt x = $m with E(x) = 5x + $a mod 26.", "${(5 * m + a) % 26}", "5·$m + $a = ${5 * m + a}.")
        },
        k("RSA modulus and totient", "n = pq, φ = (p − 1)(q − 1)") {
            val p = nthPrime(r % 5 + 3); val qq = nthPrime(r / 5 + 9)
            q("Find n and φ(n) for p = $p, q = $qq.", "n = ${p * qq}, φ = ${(p - 1) * (qq - 1)}", "$p·$qq.", "${p - 1}·${qq - 1}.")
        },
        k("RSA decryption exponent", "d = e⁻¹ mod φ") {
            val p = 11L; val qq = 13L; val ph = 120L; val e = listOf(7L, 11L, 13L, 17L, 19L, 23L, 29L, 31L)[r % 8]
            q("With p = 11, q = 13 and e = $e (case $m), find d.", "${modInv(e, ph)}", "φ = 120.", "Solve ${e}d ≡ 1 (mod 120).")
        },
        k("RSA encryption", "c = mᵉ mod n") {
            q("Encrypt $m with e = 3, n = 55.", "${modPow(m.toLong(), 3, 55)}", "$m³ mod 55.")
        },
        k("Diffie–Hellman shared key", "K = g^(ab) mod p") {
            q("p = 23, g = 5, secrets a = $a and b = ${b + 1}. Find K (case $m).", "${modPow(5, (a * (b + 1)).toLong(), 23)}", "K = 5^(${a}·${b + 1}) mod 23.")
        },
        k("Modular inverse", "a·a⁻¹ ≡ 1 (mod n)") {
            val x = listOf(3, 5, 7, 9, 11, 15, 17, 19)[r % 8]
            q("Find the inverse of $x mod 26 (case $m).", "${modInv(x.toLong(), 26)}", "Extended Euclid.")
        },
        k("Key space size", "Brute force tries all keys") {
            q("How many keys does a ${m + 30}-bit key space have?", "2^${m + 30}", "Each bit doubles it.")
        },
        k("Birthday bound", "≈ √(2N ln 2) for 50%") {
            q("Estimate how many ${2 * m}-bit hashes give a 50% collision chance.", "≈ 2^$m × 1.18", "√(2·2^${2 * m}·ln 2).")
        },
        k("Vigenère shift", "Each key letter shifts its column") {
            q("Encrypt ${'A' + a} with Vigenère key letter ${'A' + (m % 26)}.", "${'A' + ((a + m) % 26)}", "${'A' + a} is $a, ${'A' + (m % 26)} is ${m % 26}.", "($a + ${m % 26}) mod 26 = ${(a + m) % 26}.")
        },
        k("One-time pad", "c = m ⊕ k") {
            q("Find $m XOR $a.", "${m xor a}", "Bitwise exclusive or.")
        },
        k("Discrete logarithm", "Find x with gˣ ≡ h") {
            val x = r % 10 + 1
            q("Find x with 3^x ≡ ${modPow(3, x.toLong(), 17)} (mod 17), 1 ≤ x ≤ 10 (case $m).", "$x", "Try powers of 3 mod 17.")
        },
        k("Euler totient for RSA", "φ(p²) = p(p − 1)") {
            val p = nthPrime(r % 10 + 1)
            q("Find φ(${p * p}) (case $m).", "${p * (p - 1)}", "$p·${p - 1}.")
        },
        k("Hash output size", "Outputs 2ⁿ") {
            q("How many outputs does a ${8 * m}-bit hash have?", "2^${8 * m}", "2^n.")
        },
        k("Frequency analysis", "E is the most common English letter") {
            q("In Caesar ciphertext #$m, the most common letter is ${'A' + ((4 + m) % 26)}. Guess the shift.", "${m % 26}", "It probably encrypts E.")
        },
        k("Elliptic curve point count bound", "|#E − (p + 1)| ≤ 2√p") {
            val p = nthPrime(r + 5)
            q("Bound #E over F₍$p₎ (Hasse).", "${p + 1 - floor(2 * sqrt(p.toDouble())).toLong()} to ${p + 1 + floor(2 * sqrt(p.toDouble())).toLong()}", "p + 1 ± 2√p.")
        },
        k("Fermat primality test", "a^(n−1) ≡ 1 for primes") {
            val n = listOf(91, 561, 97, 101, 15, 21, 103, 107)[r % 8]
            q("Find 2^${n - 1} mod $n (case $m).", "${modPow(2, (n - 1).toLong(), n.toLong())}", "Repeated squaring.")
        },
        k("ElGamal ciphertext", "(gᵏ, m·hᵏ) mod p") {
            q("p = 23, g = 5, h = 8, k = $a, message $m. Find the first part gᵏ.", "${modPow(5, a.toLong(), 23)}", "5^$a mod 23.")
        },
        k("Password entropy", "log₂(alphabet^length)") {
            q("Entropy of a $m-character password from 64 symbols.", "${6 * m} bits", "$m·log₂ 64.")
        },
    ),
)
