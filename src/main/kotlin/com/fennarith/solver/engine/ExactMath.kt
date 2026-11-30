package com.fennarith.solver.engine

import java.math.BigInteger

internal fun binomial(n: Int, k: Int): BigInteger {
    require(n >= 0 && k in 0..n)
    var result = BigInteger.ONE
    for (i in 1..minOf(k, n - k)) {
        result = result.multiply((n - i + 1).toBigInteger()).divide(i.toBigInteger())
    }
    return result
}

/** Bareiss elimination preserves integer entries and performs only exact divisions. */
internal fun determinant(entries: List<List<BigInteger>>): BigInteger {
    val n = entries.size
    require(n > 0 && entries.all { it.size == n })
    val matrix = entries.map { it.toMutableList() }.toMutableList()
    var sign = BigInteger.ONE
    var previous = BigInteger.ONE
    for (k in 0 until n - 1) {
        if (matrix[k][k].signum() == 0) {
            val pivot = (k + 1 until n).firstOrNull { matrix[it][k].signum() != 0 } ?: return BigInteger.ZERO
            val row = matrix[k]
            matrix[k] = matrix[pivot]
            matrix[pivot] = row
            sign = sign.negate()
        }
        val diagonal = matrix[k][k]
        for (i in k + 1 until n) {
            for (j in k + 1 until n) {
                matrix[i][j] = (matrix[i][j] * diagonal - matrix[i][k] * matrix[k][j]) / previous
            }
            matrix[i][k] = BigInteger.ZERO
        }
        previous = diagonal
    }
    return sign * matrix.last().last()
}

internal fun modularPower(base: BigInteger, exponent: BigInteger, modulus: BigInteger): BigInteger {
    require(exponent.signum() >= 0 && modulus.signum() > 0)
    return base.modPow(exponent, modulus)
}

internal fun integerDeterminantWork(raw: String): Work {
    val rows = raw.lineSequence().filter(String::isNotBlank).take(33).map { line ->
        line.trim().split(Regex("[ ,\\t]+")).map { token ->
            exactInteger(token, "Matrix entry")
        }
    }.toList()
    if (rows.size !in 1..32 || rows.any { it.size != rows.size }) {
        fail("Enter a square matrix of 1 to 32 rows, with one row per line.")
    }
    return Work("Exact determinant", listOf("Use fraction-free elimination with integer pivots. Each row swap reverses the determinant's sign."), determinant(rows).toString())
}

internal fun binomialWork(nRaw: String, kRaw: String): Work {
    val n = nRaw.trim().toIntOrNull() ?: fail("Enter an integer for n.")
    val k = kRaw.trim().toIntOrNull() ?: fail("Enter an integer for k.")
    if (n !in 0..10_000 || k !in 0..n) fail("Use 0 ≤ k ≤ n ≤ 10000.")
    return Work("Binomial coefficient", listOf("Multiply the successive factors of C(n,k), dividing exactly at each step."), binomial(n, k).toString())
}

internal fun modularPowerWork(baseRaw: String, exponentRaw: String, modulusRaw: String): Work {
    val base = exactInteger(baseRaw, "Base")
    val exponent = exactInteger(exponentRaw, "Exponent")
    val modulus = exactInteger(modulusRaw, "Modulus")
    if (exponent.signum() < 0 || modulus.signum() <= 0) fail("Use a nonnegative exponent and a positive modulus.")
    return Work("Modular exponentiation", listOf("Compute the power with modular reductions so the unreduced power never needs to be stored."), modularPower(base, exponent, modulus).toString())
}

private fun exactInteger(raw: String, label: String): BigInteger {
    val value = raw.trim()
    if (value.length > 256) fail("$label exceeds 256 characters.")
    return value.toBigIntegerOrNull() ?: fail("$label must be an integer.")
}
