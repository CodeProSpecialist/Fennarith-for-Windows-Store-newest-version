package com.fennarith.solver.engine

import kotlin.math.*

internal val KINDS_E: Map<String, List<Kind>> = mapOf(
    "Discrete Mathematics" to listOf(
        k("Permutations", "P(n, k) = n!/(n − k)!") {
            q("How many ways can $a of ${m + a} people line up?", "${fact(m + a) / fact(m)}", "P(${m + a}, $a) = ${m + a}!/$m!.")
        },
        k("Combinations", "C(n, k) = n!/(k!(n − k)!)") {
            q("Choose $a committee members from ${m + a}.", "${binomial(m + a, a)}", "C(${m + a}, $a).")
        },
        k("Pigeonhole principle", "n items in k boxes force a box with ⌈n/k⌉") {
            q("${m * a + 1} letters go into $a mailboxes. What is the least possible fullest box?", "${m + 1}", "⌈${m * a + 1}/$a⌉ = ${m + 1}.")
        },
        k("Recurrence (arithmetic)", "aₙ = aₙ₋₁ + d gives aₙ = a₀ + nd") {
            q("Solve aₙ = aₙ₋₁ + $a, a₀ = $m. Find a₁₀.", "${m + 10 * a}", "a₁₀ = $m + 10·$a.")
        },
        k("Recurrence (geometric)", "aₙ = r·aₙ₋₁ gives aₙ = a₀rⁿ") {
            q("Solve aₙ = ${a}aₙ₋₁, a₀ = $m. Find a₅.", "${m.toBigInteger() * a.toBigInteger().pow(5)}", "a₅ = $m·$a⁵.")
        },
        k("Handshake lemma", "Σ deg(v) = 2|E|") {
            q("A graph has ${2 * m} vertices of degree $a. How many edges?", "${m * a}", "Degree sum ${2 * m * a}, halved.")
        },
        k("Binary to decimal", "Σ bᵢ2ⁱ") {
            q("Convert ${Integer.toBinaryString(m * 13)} (base 2) to base 10.", "${m * 13}", "Add the powers of 2 under each 1.")
        },
        k("Modular arithmetic", "(a·b) mod n = ((a mod n)(b mod n)) mod n") {
            q("Find (${m * 17}·${a * 13}) mod 7.", "${(m * 17 % 7) * (a * 13 % 7) % 7}", "${m * 17} mod 7 = ${m * 17 % 7}.", "${a * 13} mod 7 = ${a * 13 % 7}.")
        },
        k("Truth table count", "n variables give 2ⁿ rows") {
            q("How many rows does a truth table with $m variables have?", "${1L shl m}", "2^$m.")
        },
        k("Subsets", "A set of n elements has 2ⁿ subsets") {
            q("How many subsets does a ${m}-element set have?", "${1L shl m}", "Each element is in or out.")
        },
        k("Stars and bars", "C(n + k − 1, k − 1)") {
            q("Count ways to give $m identical cookies to $a children.", "${binomial(m + a - 1, a - 1)}", "C(${m + a - 1}, ${a - 1}).")
        },
        k("Derangements", "Dₙ = n!Σ(−1)ᵏ/k!") {
            val n = r % 8 + 2
            val dd = Array(n + 1) { java.math.BigInteger.ZERO }; dd[0] = java.math.BigInteger.ONE
            for (i in 2..n) dd[i] = (i - 1).toBigInteger() * (dd[i - 1] + dd[i - 2])
            val prev = dd[n]
            q("Count derangements of $n letters (round ${b}).", "$prev", "D₁ = 0, D₂ = 1, Dₙ = (n − 1)(Dₙ₋₁ + Dₙ₋₂).")
        },
        k("Euler's formula for planar graphs", "V − E + F = 2") {
            q("A connected planar graph has ${m + 4} vertices and ${2 * m + 6} edges. How many faces?", "${m + 4}", "F = 2 − ${m + 4} + ${2 * m + 6}.")
        },
        k("Trees", "A tree with n vertices has n − 1 edges") {
            q("How many edges does a tree on $m vertices have?", "${m - 1}", "$m − 1.")
        },
        k("GCD by Euclid", "gcd(a, b) = gcd(b, a mod b)") {
            q("Find gcd(${m * 6}, ${m * 4}).", "${m * 2}", "${m * 6} = 1·${m * 4} + ${m * 2}.", "${m * 4} = 2·${m * 2}.")
        },
        k("Fibonacci numbers", "Fₙ = Fₙ₋₁ + Fₙ₋₂") {
            var x = 0L; var y = 1L; repeat(m) { val t = x + y; x = y; y = t }
            q("Find F₍$m₎ (F₀ = 0, F₁ = 1).", "$x", "Add the two previous terms $m times.")
        },
        k("Big-O of a sum", "1 + 2 + … + n = n(n + 1)/2") {
            q("How many times does the inner loop run for i = 1..${m * 10}, j = 1..i?", "${m * 10 * (m * 10 + 1) / 2}", "Sum 1 + 2 + … + ${m * 10}.")
        },
        k("Bit strings with a fixed count", "C(n, k)") {
            q("How many ${m + 2}-bit strings have exactly 2 ones?", "${binomial(m + 2, 2)}", "Choose the 2 positions.")
        },
        k("Inclusion–exclusion for two sets", "|A ∪ B| = |A| + |B| − |A ∩ B|") {
            q("|A| = ${10 * m}, |B| = ${5 * a}, |A ∩ B| = $m. Find |A ∪ B|.", "${9 * m + 5 * a}", "${10 * m} + ${5 * a} − $m.")
        },
    ),
    "Introduction to Mathematical Proofs" to listOf(
        k("Induction: sum of odds", "1 + 3 + … + (2n − 1) = n²") {
            q("Use the identity to find 1 + 3 + … + ${2 * m - 1}.", "${m * m}", "n = $m terms.", "n² = ${m * m}.")
        },
        k("Induction: sum of squares", "Σk² = n(n + 1)(2n + 1)/6") {
            q("Find 1² + 2² + … + $m².", "${m * (m + 1) * (2 * m + 1) / 6}", "$m·${m + 1}·${2 * m + 1}/6.")
        },
        k("Induction: sum of cubes", "Σk³ = (n(n + 1)/2)²") {
            q("Find 1³ + 2³ + … + $m³.", "${(m * (m + 1) / 2) * (m * (m + 1) / 2)}", "(${m * (m + 1) / 2})².")
        },
        k("Divisibility by induction", "n³ − n is divisible by 6") {
            q("Find (${m}³ − $m)/6.", "${(m * m * m - m) / 6}", "$m³ − $m = ${m * m * m - m}.", "Divide by 6.")
        },
        k("Contrapositive", "P → Q is equivalent to ¬Q → ¬P") {
            q("Write the contrapositive of: if n² is odd then n is odd (n = $m).", "If n is even then n² is even", "Negate both parts and swap them.")
        },
        k("Proof by contradiction: √2", "Assume p/q in lowest terms") {
            q("If √2 = p/q, p² = 2q². With q = $m, what must divide p?", "2", "p² is even, so p is even.")
        },
        k("Floor and ceiling", "⌊x⌋ ≤ x < ⌊x⌋ + 1") {
            q("Find ⌊${m * 7}/3⌋ + ⌈${m * 7}/3⌉.", "${(m * 7) / 3 + (m * 7 + 2) / 3}", "⌊⌋ = ${(m * 7) / 3}, ⌈⌉ = ${(m * 7 + 2) / 3}.")
        },
        k("Even and odd", "even + odd = odd") {
            q("Is ${2 * m} + ${2 * a + 1} even or odd?", "odd", "2($m + $a) + 1.")
        },
        k("Quantifier negation", "¬∀x P(x) ≡ ∃x ¬P(x)") {
            q("Negate: every x in {1..$m} satisfies x < ${m + a}.", "some x in {1..$m} has x ≥ ${m + a}", "Swap ∀ to ∃ and negate.")
        },
        k("Set equality", "A = B iff A ⊆ B and B ⊆ A") {
            q("Is {x : x² = ${m * m}} equal to {$m, −$m}?", "yes", "x² = ${m * m} has roots ±$m.")
        },
        k("Function injectivity", "f(a) = f(b) implies a = b") {
            q("Is f(x) = ${m}x + $a injective on ℝ?", "yes", "${m}a + $a = ${m}b + $a gives a = b.")
        },
        k("Counting functions", "|B|^|A| functions from A to B") {
            q("How many functions go from a ${a}-element set to a ${m}-element set?", "${m.toBigInteger().pow(a)}", "$m^$a.")
        },
        k("Counting injections", "n!/(n − k)!") {
            q("How many one-to-one functions go from a 2-element set to a ${m}-element set?", "${m * (m - 1)}", "$m·${m - 1}.")
        },
        k("Well-ordering", "Every nonempty set of naturals has a least element") {
            q("Find the least element of {n ≥ 1 : ${m} divides n·$a}.", "${m / gcd(m.toLong(), a.toLong()).toInt()}", "Need $m | n·$a.", "n = $m/gcd($m, $a).")
        },
        k("Strong induction", "Every n ≥ 2 is a product of primes") {
            val n = m * 6
            q("Write ${n} as a product of primes.", factorInteger("$n").result, "Split off small primes until only primes remain.")
        },
        k("Biconditional", "P ↔ Q is true when both match") {
            q("For n = $m: n is even ↔ n² is even. Is it true?", "true", "$m is ${if (m % 2 == 0) "even" else "odd"} and ${m * m} matches.")
        },
        k("Direct proof with algebra", "(n + 1)² − n² = 2n + 1") {
            q("Find (${m + 1})² − $m².", "${2 * m + 1}", "2·$m + 1.")
        },
        k("Pigeonhole for remainders", "n + 1 integers have two with the same remainder mod n") {
            q("How many integers guarantee two share a remainder mod $m?", "${m + 1}", "There are $m remainders.")
        },
        k("Triangle inequality", "|x + y| ≤ |x| + |y|") {
            q("Bound |$m + (−$a)| using the triangle inequality.", "${m + a}", "|$m| + |−$a|.")
        },
    ),
    "Set Theory" to listOf(
        k("Power set size", "|P(A)| = 2^|A|") {
            q("Find |P(A)| for |A| = $m.", "${1L shl m}", "2^$m.")
        },
        k("Cartesian product size", "|A × B| = |A||B|") {
            q("Find |A × B| for |A| = $m, |B| = $a.", "${m * a}", "$m·$a.")
        },
        k("Set difference", "|A − B| = |A| − |A ∩ B|") {
            q("|A| = ${m + a}, |A ∩ B| = $a. Find |A − B|.", "$m", "${m + a} − $a.")
        },
        k("Symmetric difference", "|A Δ B| = |A| + |B| − 2|A ∩ B|") {
            q("|A| = ${m + 4}, |B| = ${a + 4}, |A ∩ B| = 3. Find |A Δ B|.", "${m + a + 2}", "${m + 4} + ${a + 4} − 6.")
        },
        k("Three-set inclusion–exclusion", "|A∪B∪C| = Σ|A| − Σ|A∩B| + |A∩B∩C|") {
            q("Each set has ${10 * m} elements, each pair shares ${2 * m}, all three share $m. Find |A ∪ B ∪ C|.", "${25 * m}", "${30 * m} − ${6 * m} + $m.")
        },
        k("Relations count", "2^(n²) relations on an n-set") {
            q("How many relations are there on a set of ${r % 4 + 1} elements (case $m)?", "${1L shl ((r % 4 + 1) * (r % 4 + 1))}", "2^(${(r % 4 + 1)}²).")
        },
        k("Reflexive relations", "2^(n² − n)") {
            q("How many reflexive relations on a ${r % 4 + 2}-element set (case $m)?", "${1L shl ((r % 4 + 2) * (r % 4 + 1))}", "Diagonal fixed; the rest free.")
        },
        k("Equivalence classes mod n", "ℤ/nℤ has n classes") {
            q("How many equivalence classes does congruence mod $m have?", "$m", "Remainders 0 through ${m - 1}.")
        },
        k("Partitions (Bell numbers)", "B₀..B₅ = 1, 1, 2, 5, 15, 52") {
            val bell = listOf(1, 1, 2, 5, 15, 52, 203, 877); val n = r % 8
            q("How many partitions does a ${n}-element set have (case $m)?", "${bell[n]}", "Bell number B₍$n₎.")
        },
        k("Cardinal arithmetic", "ℵ₀ + n = ℵ₀") {
            q("Find ℵ₀ + $m.", "ℵ₀", "Adding finitely many keeps it countable.")
        },
        k("Countable unions", "A countable union of countable sets is countable") {
            q("Is the union of $m copies of ℕ countable?", "yes", "Interleave the copies.")
        },
        k("Cantor's theorem", "|P(A)| > |A|") {
            q("Compare |P(ℕ)| with |ℕ| (case $m).", "|P(ℕ)| > |ℕ|", "Diagonal argument.")
        },
        k("Ordinal addition", "1 + ω = ω but ω + 1 > ω") {
            q("Simplify $m + ω.", "ω", "Finite then ω has order type ω.")
        },
        k("Functions between finite sets (surjections)", "Surjections from n to 2 = 2ⁿ − 2") {
            q("How many onto functions from a ${m}-set to a 2-set?", "${(1L shl m) - 2}", "2^$m − 2.")
        },
        k("De Morgan's laws", "(A ∪ B)ᶜ = Aᶜ ∩ Bᶜ") {
            q("In a universe of ${20 * m}, |A ∪ B| = ${10 * m}. Find |Aᶜ ∩ Bᶜ|.", "${10 * m}", "Complement of the union.")
        },
        k("Subsets of a given size", "C(n, k)") {
            q("How many 3-element subsets does a ${m + 3}-element set have?", "${binomial(m + 3, 3)}", "C(${m + 3}, 3).")
        },
        k("Image of a set", "f(A) = {f(a) : a ∈ A}") {
            q("Find f({1, 2, 3}) for f(x) = ${m}x.", "{$m, ${2 * m}, ${3 * m}}", "Apply f to each element.")
        },
        k("Preimage", "f⁻¹(B) = {x : f(x) ∈ B}") {
            q("Find the preimage of {${m * m}} under f(x) = x².", "{−$m, $m}", "x² = ${m * m}.")
        },
        k("Intervals as sets", "[a, b] ∩ [c, d] = [max, min]") {
            q("Find [0, ${m + a}] ∩ [$a, ${m + 2 * a}].", "[$a, ${m + a}]", "max(0, $a) to min(${m + a}, ${m + 2 * a}).")
        },
    ),
    "Mathematical Logic" to listOf(
        k("Implication truth value", "P → Q is false only when P true and Q false") {
            q("Evaluate ($m > 1) → ($m < 0).", "false", "True → false is false.")
        },
        k("Tautology check", "P ∨ ¬P is always true") {
            q("Is (x > $m) ∨ (x ≤ $m) a tautology?", "yes", "Exactly one side holds.")
        },
        k("Satisfying assignments", "Count rows where the formula is true") {
            q("How many assignments of $m variables make p₁ ∧ p₂ true?", "${1L shl (m - 2)}", "p₁, p₂ fixed; others free.")
        },
        k("Disjunction count", "2ⁿ − 1 assignments make p₁ ∨ … ∨ pₙ true") {
            q("How many assignments make p₁ ∨ … ∨ p₍$m₎ true?", "${(1L shl m) - 1}", "All but the all-false row.")
        },
        k("XOR parity", "p₁ ⊕ … ⊕ pₙ is true for half the rows") {
            q("How many of the 2^$m rows make the XOR of $m variables true?", "${1L shl (m - 1)}", "Half of them.")
        },
        k("Boolean functions", "2^(2ⁿ) functions of n variables") {
            q("How many Boolean functions of ${r % 4 + 1} variables exist (case $m)?", "${java.math.BigInteger.TWO.pow(1 shl (r % 4 + 1))}", "2^(2^${r % 4 + 1}).")
        },
        k("Modus ponens", "P, P → Q ⊢ Q") {
            q("Given n = $m and (n = $m → n² = ${m * m}), conclude.", "n² = ${m * m}", "Apply modus ponens.")
        },
        k("CNF clause count", "Each falsifying row gives one clause") {
            q("p₁ ∧ … ∧ p₍$m₎ in full CNF over $m variables needs how many clauses?", "${(1L shl m) - 1}", "One for each falsifying row.")
        },
        k("Quantifier truth", "∀x∈S P(x) checks every element") {
            q("Is ∀x ∈ {1, …, $m}, x² ≤ ${m * m} true?", "true", "The largest square is ${m * m}.")
        },
        k("Existential witness", "∃x P(x) needs one example") {
            q("Find the least x ≥ 1 with x² > ${m * 10}.", "${(1..1000).first { it * it > m * 10 }}", "Try x = 1, 2, … until x² > ${m * 10}.")
        },
        k("Logical equivalence", "P → Q ≡ ¬P ∨ Q") {
            q("Rewrite (x > $m) → (y > $a) without →.", "x ≤ $m ∨ y > $a", "¬P ∨ Q.")
        },
        k("Gödel numbering", "Encode (a, b) as 2ᵃ3ᵇ") {
            q("Encode the pair ($a, $b) as 2^a·3^b (case $m).", "${(1L shl a) * 3.0.pow(b).toLong()}", "2^$a·3^$b.")
        },
        k("Resolution", "(P ∨ Q), (¬P ∨ R) ⊢ (Q ∨ R)") {
            q("Resolve (p ∨ q$m) with (¬p ∨ r$a).", "q$m ∨ r$a", "Cancel p and ¬p.")
        },
        k("Countable languages", "Finite strings over a finite alphabet are countable") {
            q("How many strings of length $a over a ${m}-letter alphabet?", "${m.toBigInteger().pow(a)}", "$m^$a.")
        },
        k("Natural deduction: ∧-elimination", "From P ∧ Q infer P") {
            q("From (n = $m) ∧ (k = $a), infer the first part.", "n = $m", "∧-elimination.")
        },
        k("Prenex form", "Move quantifiers to the front") {
            q("Put ∀x(x > $m) ∧ ∃y(y < $a) in prenex form.", "∀x∃y(x > $m ∧ y < $a)", "The variables are distinct, so pull both out.")
        },
        k("Truth table of a biconditional", "P ↔ Q is true on 2 of 4 rows") {
            q("How many rows make p ↔ q true among ${4 * m} copies of the 4-row table?", "${2 * m}", "2 per table.")
        },
        k("Majority function", "True when more than half are true") {
            val n = 2 * (r % 4) + 3
            q("How many assignments of $n variables make majority true (case $m)?", "${1L shl (n - 1)}", "By symmetry exactly half.")
        },
        k("Herbrand universe", "Terms built from constants and functions") {
            q("With constants c and f unary, how many terms have depth ≤ $a (case $m)?", "${a + 1}", "c, f(c), …, f^$a(c).")
        },
    ),
)
