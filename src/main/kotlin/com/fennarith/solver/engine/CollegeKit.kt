package com.fennarith.solver.engine

import kotlin.math.*

/** One kind of College Math problem: a formula, with problems made from a round number 0, 1, 2, … */
class Kind(val topic: String, val gen: (Int) -> CollegeProblem)

/** A worked problem: the prompt, the steps that apply the formula, and the answer. */
class Q(val prompt: String, val answer: String, val steps: List<String>)

internal fun q(prompt: String, answer: String, vararg steps: String) = Q(prompt, answer, steps.toList())

/** A formula problem. The first step names the formula; the rest substitute and compute. */
internal fun k(topic: String, formula: String, body: R.() -> Q) = Kind(topic) { round ->
    val made = R(round).body()
    CollegeProblem(made.prompt, topic) {
        Work(topic, listOf("Use the formula: $formula.") + made.steps + listOf("So the answer is ${made.answer}."), made.answer)
    }
}

/** A problem worked by the solver itself, which shows its own steps. */
internal fun ke(topic: String, prompt: R.() -> String, work: R.() -> Work) = Kind(topic) { round ->
    val r = R(round)
    CollegeProblem(r.prompt(), topic) { r.work().let { w -> w.copy(title = topic) } }
}

/** Numbers for round r (0 until 40): m is unique per round, and so is the pair (a, b). */
class R(val r: Int) {
    val m = r + 2
    val a = r % 8 + 2
    val b = r / 8 + 2
    val c = (r * 7) % 11 + 1
    val s = r % 5 + 1
}

internal fun d(x: Double): String = prettyNum(x, snapTiny = false)
internal fun d4(x: Double): String = prettyNum((x * 10000).roundToLong() / 10000.0, snapTiny = false)

internal fun fr(n: Long, den: Long): String {
    require(den != 0L)
    val g = gcd(abs(n), abs(den)).coerceAtLeast(1)
    var p = n / g; var q = den / g
    if (q < 0) { p = -p; q = -q }
    return if (q == 1L) "$p" else "$p/$q"
}
internal fun fr(n: Int, den: Int) = fr(n.toLong(), den.toLong())

internal fun fact(n: Int): java.math.BigInteger = (2..n).fold(java.math.BigInteger.ONE) { acc, i -> acc * i.toBigInteger() }
internal fun isPrime(n: Long): Boolean = n >= 2 && (2L..sqrt(n.toDouble()).toLong()).none { n % it == 0L }
internal fun nthPrime(n: Int): Long { var c = 0; var x = 1L; while (c < n) { x++; if (isPrime(x)) c++ }; return x }
internal fun modPow(b: Long, e: Long, m: Long): Long { var r = 1L; var base = ((b % m) + m) % m; var x = e; while (x > 0) { if (x and 1L == 1L) r = r * base % m; base = base * base % m; x = x shr 1 }; return r }
internal fun modInv(a: Long, m: Long): Long = (1 until m).first { (a * it) % m == 1L }
internal fun phi(n: Long): Long { var r = n; var x = n; var p = 2L; while (p * p <= x) { if (x % p == 0L) { while (x % p == 0L) x /= p; r -= r / p }; p++ }; if (x > 1) r -= r / x; return r }

/** n·π/d written the usual way: 7π/12, π/6, 3π. */
internal fun pf(n: Long, den: Long): String {
    val f = fr(n, den); val (p, q) = if ('/' in f) f.split('/') else listOf(f, "1")
    val top = when (p) { "1" -> "π"; "-1" -> "−π"; else -> "${p}π" }
    return if (q == "1") top else "$top/$q"
}
internal fun pf(n: Int, den: Int) = pf(n.toLong(), den.toLong())
