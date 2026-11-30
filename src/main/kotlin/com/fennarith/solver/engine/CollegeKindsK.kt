package com.fennarith.solver.engine

import kotlin.math.*

private fun g(x: Int, y: Int) = gcd(x.toLong(), y.toLong()).toInt()

internal val KINDS_K: Map<String, List<Kind>> = mapOf(
    "Abstract Algebra II" to listOf(
        k("Units of ℤₙ", "|ℤₙ*| = φ(n)") {
            q("How many units does ℤ₍${m + 1}₎ have?", "${phi((m + 1).toLong())}", "φ(${m + 1}).")
        },
        k("Characteristic of a ring", "Least n with n·1 = 0") {
            q("Find the characteristic of ℤ₍$m₎.", "$m", "$m·1 = 0 first at $m.")
        },
        k("Field size", "|F_q[x]/(f)| = q^deg f") {
            val p = nthPrime(r % 5 + 1); val dgr = r / 5 + 2
            q("Find the size of F₍$p₎[x]/(f) for an irreducible f of degree $dgr.", "${p.toBigInteger().pow(dgr)}", "$p^$dgr.")
        },
        k("Polynomial remainder in ℤₚ", "f(a) mod p") {
            val p = nthPrime(r % 6 + 3)
            q("Find the remainder of x² + $m when divided by x − $a over ℤ₍$p₎.", "${(a * a + m) % p}", "f($a) = ${a * a + m} ≡ ${(a * a + m) % p}.")
        },
        k("Ideal generated in ℤ", "(a, b) = (gcd(a, b))") {
            q("Find a generator of the ideal (${m * 6}, ${m * 4}) in ℤ.", "${m * 2}", "gcd = ${m * 2}.")
        },
        k("Quotient ring size", "|ℤ/(n)| = n") {
            q("Find |ℤ/(n)| for n = $m·$a.", "${m * a}", "n = ${m * a} cosets.")
        },
        k("Zero divisors in ℤₙ", "Nonzero a with gcd(a, n) > 1") {
            val n = m + 2
            q("How many zero divisors does ℤ₍$n₎ have?", "${n - 1 - phi(n.toLong())}", "Nonzero non-units: ${n - 1} − φ($n).")
        },
        k("Eisenstein criterion", "p | aᵢ, p ∤ aₙ, p² ∤ a₀") {
            val p = nthPrime(r % 6 + 1)
            q("Is x^${a} + ${p * m}x + $p irreducible over ℚ (Eisenstein with p = $p)?", "yes", "$p divides ${p * m} and $p.", "$p² does not divide $p.")
        },
        k("Degree of a field extension", "[ℚ(ⁿ√p) : ℚ] = n") {
            val p = nthPrime(b)
            q("Find [ℚ(the $a-th root of $p) : ℚ].", "$a", "x^$a − $p is irreducible (Eisenstein at $p).")
        },
        k("Tower law", "[K : F] = [K : E][E : F]") {
            q("[K : E] = $m and [E : F] = $a. Find [K : F].", "${m * a}", "$m·$a.")
        },
        k("Chinese remainder theorem", "ℤₘₙ ≅ ℤₘ × ℤₙ for coprime m, n") {
            val p = nthPrime(r % 5 + 1); val qq = nthPrime(r / 5 + 6)
            q("Find |ℤ₍$p₎ × ℤ₍$qq₎| and say whether it is cyclic.", "${p * qq}, cyclic", "gcd($p, $qq) = 1.")
        },
        k("Ring homomorphism kernel", "ker(ℤ → ℤₙ) = nℤ") {
            q("Find the kernel of ℤ → ℤ₍$m₎.", "${m}ℤ", "Multiples of $m map to 0.")
        },
        k("Gaussian integer norm", "N(a + bi) = a² + b²") {
            q("Find N($m + ${a}i).", "${m * m + a * a}", "$m² + $a².")
        },
        k("Prime ideals of ℤ", "(p) for p prime") {
            q("Is (${m * 2}) a prime ideal of ℤ?", "no", "${m * 2} = 2·$m is composite.")
        },
        k("Maximal ideals of F[x]", "(f) with f irreducible") {
            q("Is (x − $m) maximal in ℝ[x]?", "yes", "ℝ[x]/(x − $m) ≅ ℝ is a field.")
        },
        k("Module rank", "rank of ℤⁿ is n") {
            q("Find the rank of ℤ^$m ⊕ ℤ₍$a₎.", "$m", "The torsion part adds no rank.")
        },
        k("Multiplicative order mod p", "Order divides p − 1") {
            val p = nthPrime(r % 8 + 4).toInt(); val base = r / 8 + 2
            val ord = (1..p).first { modPow(base.toLong(), it.toLong(), p.toLong()) == 1L }
            q("Find the order of $base mod $p.", "$ord", "Powers of $base mod $p return to 1 at exponent $ord.", "$ord divides ${p - 1}.")
        },
        k("Splitting field degree of xⁿ − 1", "[ℚ(ζₙ) : ℚ] = φ(n)") {
            q("Find [ℚ(ζ₍${m + 1}₎) : ℚ].", "${phi((m + 1).toLong())}", "φ(${m + 1}).")
        },
        k("Frobenius on F_p", "aᵖ = a") {
            val p = nthPrime(r % 6 + 2)
            q("Compute ${m}^$p mod $p.", "${m % p}", "Fermat: aᵖ ≡ a.")
        },
    ),
    "Number Theory" to listOf(
        k("Euler's totient", "φ(n) = n∏(1 − 1/p)") {
            q("Find φ(${m * 6}).", "${phi((m * 6).toLong())}", "Use the prime factors of ${m * 6}.")
        },
        k("Fermat's little theorem", "aᵖ⁻¹ ≡ 1 (mod p)") {
            val p = nthPrime(r % 8 + 4)
            q("Use Fermat's little theorem to find ${r / 8 + 2}^${p - 1} mod $p.", "1", "$p is prime and does not divide ${r / 8 + 2}.")
        },
        k("Euler's theorem", "a^φ(n) ≡ 1 (mod n)") {
            q("Find ${2 * m + 1}^${phi(16)} mod 16.", "1", "φ(16) = 8 and ${2 * m + 1} is odd.")
        },
        k("Linear congruence", "ax ≡ b (mod n)") {
            val n = nthPrime(r % 8 + 4); val x = r / 8 + 2
            q("Solve ${x}y ≡ 1 (mod $n).", "y ≡ ${modInv(x.toLong(), n)}", "Find the inverse of $x mod $n.")
        },
        k("Chinese remainder theorem", "x ≡ a (mod m), x ≡ b (mod n)") {
            val x = (0 until 35).first { it % 5 == a % 5 && it % 7 == m % 7 }
            q("Solve x ≡ ${a % 5} (mod 5), x ≡ ${m % 7} (mod 7) (case $m).", "x ≡ $x (mod 35)", "Check 0..34.")
        },
        k("Number of divisors", "τ(n) = Π(eᵢ + 1)") {
            val n = m * 12
            q("Find τ($n).", "${(1..n).count { n % it == 0 }}", "Factor $n and multiply exponents + 1.")
        },
        k("Sum of divisors", "σ(n) = Σ d") {
            val n = m * 4
            q("Find σ($n).", "${(1..n).filter { n % it == 0 }.sum()}", "Add every divisor of $n.")
        },
        k("Prime factorization", "Every n > 1 is a product of primes") {
            q("Factor ${m * 30}.", factorInteger("${m * 30}").result, "Divide by small primes.")
        },
        k("GCD and LCM", "gcd·lcm = ab") {
            q("Find lcm(${m * 4}, ${m * 6}).", "${m * 12}", "gcd = ${m * 2}.", "${m * 4}·${m * 6}/${m * 2}.")
        },
        k("Legendre symbol", "(a/p) = a^((p−1)/2) mod p") {
            val p = nthPrime(r % 8 + 4); val x = r / 8 + 2
            val v = modPow(x.toLong(), (p - 1) / 2, p)
            q("Find the Legendre symbol ($x/$p).", if (v == 1L) "1" else "−1", "$x^${(p - 1) / 2} ≡ ${if (v == 1L) 1 else -1} (mod $p).")
        },
        k("Wilson's theorem", "(p − 1)! ≡ −1 (mod p)") {
            val p = nthPrime(r + 2)
            q("Find ${p - 1}! mod $p.", "${p - 1}", "−1 ≡ ${p - 1}.")
        },
        k("Last digit of a power", "Cycle of last digits") {
            q("Find the last digit of ${m}^${a * 10 + 3}.", "${modPow(m.toLong(), (a * 10 + 3).toLong(), 10)}", "Work mod 10.")
        },
        k("Digit sum test for 9", "n ≡ digit sum (mod 9)") {
            val n = m * 1234 + a
            q("Find $n mod 9.", "${n % 9}", "Digit sum ${n.toString().sumOf { it - '0' }}.")
        },
        k("Pythagorean triples", "(m² − n², 2mn, m² + n²)") {
            q("Make the triple from m = ${m + 1}, n = 1.", "(${(m + 1) * (m + 1) - 1}, ${2 * (m + 1)}, ${(m + 1) * (m + 1) + 1})", "Plug in.")
        },
        k("Perfect numbers", "2^(p−1)(2ᵖ − 1)") {
            val ps = listOf(2, 3, 5, 7); val p = ps[r % 4]
            q("Find the perfect number from p = $p (case $m).", "${(1L shl (p - 1)) * ((1L shl p) - 1)}", "2^${p - 1}·${(1L shl p) - 1}.")
        },
        k("Diophantine ax + by = c", "Solvable iff gcd | c") {
            q("Does ${m * 2}x + ${m * 4}y = ${2 * m + 1} have integer solutions?", "no", "gcd = ${2 * m} does not divide ${2 * m + 1}.")
        },
        k("Order of 10 (repeating decimal)", "Period of 1/p = ord_p(10)") {
            val p = listOf(7, 11, 13, 17, 19, 23, 29, 31)[r % 8]
            val per = (1..p).first { modPow(10, it.toLong(), p.toLong()) == 1L }
            q("Find the period of 1/$p (case $m).", "$per", "Smallest k with 10ᵏ ≡ 1 (mod $p).")
        },
        k("Primes up to n", "Sieve of Eratosthenes") {
            val n = m * 5
            q("How many primes are ≤ $n?", "${(2..n).count { isPrime(it.toLong()) }}", "Cross out multiples.")
        },
        k("Modular exponent", "Square and multiply") {
            q("Find ${a + 1}^$m mod 13.", "${modPow((a + 1).toLong(), m.toLong(), 13)}", "Repeated squaring.")
        },
    ),
)
