package com.fennarith.solver.engine

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import kotlin.math.abs

private fun bigGcd(a: BigInteger, b: BigInteger): BigInteger = a.abs().gcd(b.abs())

private fun reduce(n: BigInteger, d: BigInteger): Pair<BigInteger, BigInteger> {
    var nn = n
    var dd = d
    if (dd.signum() < 0) { nn = nn.negate(); dd = dd.negate() }
    val g = bigGcd(nn, dd)
    if (g.signum() == 0) return nn to dd
    return nn / g to dd / g
}

/** Reads a number, allowing a small expression like 2/3 or sqrt(2). */
private fun readNum(v: String, label: String): Double {
    val text = v.trim()
    if (text.isEmpty()) fail("$label needs a number.")
    text.toDoubleOrNull()?.takeIf { it.isFinite() }?.let { return it }
    return when (val r = tryEval(text)) {
        is EvalResult.Ok -> r.value
        is EvalResult.Err -> fail("$label needs a number.")
    }
}

// ---------------------------------------------------------------------------
// Fractions and decimals
// ---------------------------------------------------------------------------

private val REPEATING = Regex("^([-+]?)(\\d*)\\.(\\d*)\\((\\d+)\\)$")
// Accepts 0.5, .5, -.25, +3, 5. and 12.
private val PLAIN = Regex("^([-+]?)(\\d*)(?:\\.(\\d*))?$")
private val SCIENTIFIC = Regex("^[-+]?(\\d+\\.?\\d*|\\.\\d+)[eE][-+]?\\d+$")
private val GROUPED = Regex("^[-+]?\\d{1,3}(,\\d{3})+(\\.\\d*)?$")

fun decimalToFraction(input: String): Work {
    var s = input.trim().replace(Regex("\\s+"), "").replace('−', '-')
    if (GROUPED.matches(s)) s = s.replace(",", "")
    if (SCIENTIFIC.matches(s)) s = BigDecimal(s).toPlainString()
    REPEATING.find(s)?.let { m ->
        val sign = if (m.groupValues[1] == "-") BigInteger.valueOf(-1) else BigInteger.ONE
        val whole = m.groupValues[2].ifEmpty { "0" }.toBigInteger()
        val non = m.groupValues[3]
        val block = m.groupValues[4]
        if (block.isEmpty()) fail("Put the repeating digits in parentheses, like 0.(3) or 0.1(6).")
        val joined = (non + block).ifEmpty { "0" }.toBigInteger()
        val head = non.ifEmpty { "0" }.toBigInteger()
        val numerator = joined - head
        val den = (BigInteger.TEN.pow(block.length) - BigInteger.ONE) * BigInteger.TEN.pow(non.length)
        val total = (whole * den + numerator) * sign
        val (rn, rd) = reduce(total, den)
        return Work(
            title = "Repeating decimal",
            lines = listOf(
                "$s means the block ($block) repeats forever${if (non.isNotEmpty()) ", after the digits $non" else ""}.",
                "Call the number N. Shift it past one full repeat, and shift it past just the non-repeating digits.",
                "Subtract the two. The endless tail cancels exactly, leaving whole numbers.",
                "That difference is $numerator, over ${block.length} nine${if (block.length == 1) "" else "s"}${if (non.isNotEmpty()) " followed by ${non.length} zero${if (non.length == 1) "" else "s"}" else ""}, which is $den.",
                if (whole.signum() != 0) "Add the whole part $whole over the same denominator, then reduce."
                else "Reduce by the greatest common divisor.",
            ),
            result = if (rd == BigInteger.ONE) rn.toString() else "$rn/$rd",
        )
    }
    val plain = PLAIN.find(s)?.takeIf { it.groupValues[2].isNotEmpty() || it.groupValues[3].isNotEmpty() }
        ?: fail("Use a decimal like 0.25, or mark a repeat like 0.(3) or 0.1(6).")
    val sign = if (plain.groupValues[1] == "-") BigInteger.valueOf(-1) else BigInteger.ONE
    val fracDigits = plain.groupValues[3]
    if (fracDigits.isEmpty()) {
        return Work("Already whole", listOf("There is no decimal part to convert."),
            (sign * plain.groupValues[2].ifEmpty { "0" }.toBigInteger()).toString())
    }
    val den = BigInteger.TEN.pow(fracDigits.length)
    val numerator = sign * (plain.groupValues[2].ifEmpty { "0" } + fracDigits).toBigInteger()
    val (rn, rd) = reduce(numerator, den)
    return Work(
        title = "Terminating decimal",
        lines = listOf(
            "$s has ${fracDigits.length} digit${if (fracDigits.length == 1) "" else "s"} after the point, so start over $den.",
            "The numerator is the digits with the point pushed to the end: $numerator.",
            "Divide top and bottom by their greatest common divisor.",
            "A decimal terminates exactly when the reduced denominator's only prime factors are 2 and 5.",
        ),
        result = if (rd == BigInteger.ONE) rn.toString() else "$rn/$rd",
    )
}

private val MIXED = Regex("^([-+]?)\\s*(\\d+)\\s+(\\d+)\\s*/\\s*(\\d+)$")
// A sign may sit on the top, the bottom, or both: 1/-2, -1/-2, (-3)/(4).
private val SIMPLE = Regex("^\\(?\\s*([-+]?)\\s*(\\d+)\\s*\\)?\\s*/\\s*\\(?\\s*([-+]?)\\s*(\\d+)\\s*\\)?$")

fun fractionToDecimal(input: String): Work {
    val s = input.trim().replace('−', '-')
    val lines = mutableListOf<String>()
    var numerator: BigInteger
    var den: BigInteger

    val mixed = MIXED.find(s)
    val simple = SIMPLE.find(s)
    when {
        mixed != null -> {
            val sign = if (mixed.groupValues[1] == "-") BigInteger.valueOf(-1) else BigInteger.ONE
            val whole = mixed.groupValues[2].toBigInteger()
            val n = mixed.groupValues[3].toBigInteger()
            val d = mixed.groupValues[4].toBigInteger()
            if (d.signum() == 0) fail("The denominator can't be 0.")
            numerator = sign * (whole * d + n)
            den = d
            lines += "$s is a mixed number: whole × denominator + numerator."
            lines += "That is $numerator/$den before reducing."
        }
        simple != null -> {
            val negative = (simple.groupValues[1] == "-") != (simple.groupValues[3] == "-")
            val sign = if (negative) BigInteger.valueOf(-1) else BigInteger.ONE
            numerator = sign * simple.groupValues[2].toBigInteger()
            den = simple.groupValues[4].toBigInteger()
            if (den.signum() == 0) fail("The denominator can't be 0.")
            lines += "Divide $numerator by $den by long division."
        }
        else -> fail("Use a fraction like 5/6, or a mixed number like 1 1/2.")
    }

    val (rn, rd) = reduce(numerator, den)
    if (rn != numerator || rd != den) lines += "Reduce first: $rn/$rd. Reducing never changes the value."
    lines += "At each step, bring down a zero: multiply the remainder by 10 and divide again."
    lines += "If a remainder repeats, everything between the two sightings repeats forever. Parentheses mark that block."
    return Work("Fraction to decimal", lines, longDivide(rn, rd))
}

private fun longDivide(n: BigInteger, d: BigInteger): String {
    val sign = if ((n.signum() < 0) != (d.signum() < 0)) "-" else ""
    val numerator = n.abs()
    val den = d.abs()
    val ip = numerator / den
    var rem = numerator % den
    if (rem.signum() == 0) return "$sign$ip"
    val digits = StringBuilder()
    val seen = HashMap<BigInteger, Int>()
    var repeatAt = -1
    var guard = 0
    while (rem.signum() != 0 && guard++ < 4000) {
        seen[rem]?.let { repeatAt = it; return@let }
        if (repeatAt >= 0) break
        seen[rem] = digits.length
        rem *= BigInteger.TEN
        digits.append((rem / den).toString())
        rem %= den
    }
    if (repeatAt < 0) return "$sign$ip.$digits"
    val head = digits.substring(0, repeatAt)
    val block = digits.substring(repeatAt)
    return "$sign$ip.$head($block)"
}

// ---------------------------------------------------------------------------
// Linear systems
// ---------------------------------------------------------------------------

fun solveSystem(a1s: String, b1s: String, c1s: String, a2s: String, b2s: String, c2s: String): Work {
    val a1 = readNum(a1s, "a₁"); val b1 = readNum(b1s, "b₁"); val c1 = readNum(c1s, "c₁")
    val a2 = readNum(a2s, "a₂"); val b2 = readNum(b2s, "b₂"); val c2 = readNum(c2s, "c₂")
    val work = solveLinearSystem(listOf(listOf(a1, b1, c1), listOf(a2, b2, c2)))
    return work.copy(
        title = "2×2 system",
        result = if (work.result.startsWith("Infinitely many solutions")) "Infinitely many solutions" else work.result,
    )
}

/** Solves a square system from its augmented rows using scaled Gauss–Jordan elimination. */
fun solveLinearSystem(rows: List<List<Double>>): Work {
    val n = rows.size
    if (n == 0) fail("Enter at least one equation.")
    if (rows.any { it.size != n + 1 }) fail("Each row needs $n coefficients and one constant.")
    if (rows.any { row -> row.any { !it.isFinite() } }) fail("Enter finite coefficients and constants.")
    val lines = mutableListOf("Write the augmented matrix and scale each nonzero coefficient row by its largest coefficient magnitude.")
    val m = rows.mapIndexed { index, row ->
        val scale = row.take(n).maxOf(::abs)
        if (scale == 0.0 && row[n] != 0.0) {
            return Work("Linear system", lines + "Row ${index + 1} has zero coefficients and a nonzero constant.", "No solution")
        }
        row.map { it / if (scale == 0.0) 1.0 else scale }.toDoubleArray()
    }.toMutableList()
    if (m.any { !it[n].isFinite() }) fail("The scaled constants exceed numeric range.")
    val rhsScale = m.maxOf { abs(it[n]) }
    val tolerance = 8 * n * Math.ulp(1.0)
    var rank = 0
    val pivotCol = mutableListOf<Int>()

    for (col in 0 until n) {
        val pivot = (rank until n).maxByOrNull { abs(m[it][col]) } ?: break
        if (abs(m[pivot][col]) <= tolerance) continue
        if (pivot != rank) {
            val row = m[pivot]
            m[pivot] = m[rank]
            m[rank] = row
            lines += "Swap rows ${pivot + 1} and ${rank + 1}."
        }
        val p = m[rank][col]
        for (j in col..n) m[rank][j] /= p
        lines += "Divide row ${rank + 1} by ${prettyNum(p, snapTiny = false)} to make its pivot 1."
        for (r in 0 until n) {
            if (r == rank) continue
            val factor = m[r][col]
            for (j in col + 1..n) m[r][j] -= factor * m[rank][j]
            m[r][col] = 0.0
        }
        lines += "Clear the other entries in column ${col + 1}."
        pivotCol += col
        rank++
    }

    if (m.any { row -> row.any { !it.isFinite() } }) fail("Elimination exceeded numeric range.")
    for (r in rank until n) {
        if (abs(m[r][n]) > tolerance * rhsScale) {
            lines += "Row ${r + 1} reduced to 0 = ${prettyNum(m[r][n], snapTiny = false)}, which is impossible."
            return Work("Linear system", lines, "No solution")
        }
    }
    val names = if (n <= 3) listOf("x", "y", "z").take(n) else List(n) { "x${it + 1}" }
    if (rank < n) {
        val free = names.indices.filter { it !in pivotCol }
        lines += "${free.joinToString { names[it] }} can take any real values."
        pivotCol.forEachIndexed { row, col ->
            val terms = free.filter { m[row][it] != 0.0 }
                .joinToString("") { " − (${prettyNum(m[row][it], snapTiny = false)})${names[it]}" }
            lines += "${names[col]} = ${prettyNum(m[row][n], snapTiny = false)}$terms."
        }
        return Work("Linear system", lines, "Infinitely many solutions (${free.size} free variable${if (free.size == 1) "" else "s"})")
    }
    val answer = names.indices.joinToString(",  ") { "${names[it]} = ${prettyNum(m[it][n], snapTiny = false)}" }
    lines += "The left block is now the identity, so the right column is the solution."
    return Work("Linear system", lines, answer)
}

// ---------------------------------------------------------------------------
// Exponential and logarithmic equations
// ---------------------------------------------------------------------------

fun solveExpLog(src: String): Work {
    val parts = src.split("=")
    if (parts.size != 2) fail("Use one = sign, like log(x) = 2 or 2^x = 32.")
    val left = parts[0].trim().lowercase().replace(Regex("\\s+"), "")
    val right = when (val r = tryEval(parts[1])) {
        is EvalResult.Ok -> r.value
        is EvalResult.Err -> fail("The right side should be a number for this tool.")
    }

    Regex("^(log|ln|log2)\\((.+)\\)$").find(left)?.let { m ->
        val kind = m.groupValues[1]
        val inside = m.groupValues[2]
        val baseName = when (kind) { "ln" -> "e"; "log2" -> "2"; else -> "10" }
        val value = when (kind) { "ln" -> Math.exp(right); "log2" -> Math.pow(2.0, right); else -> Math.pow(10.0, right) }
        val lin = toPoly(parse(inside), "x")
        if (lin == null || lin.size > 2) fail("This tool handles $kind of a straight line in x, like $kind(2x+1) = 3.")
        val mm = lin.getOrElse(1) { 0.0 }
        val bb = lin.getOrElse(0) { 0.0 }
        if (abs(mm) < 1e-12) fail("There is no x inside the log.")
        val x = (value - bb) / mm
        return Work(
            title = if (inside == "x") (if (kind == "ln") "Natural log" else "Log equation") else "Log equation",
            lines = listOf(
                "$kind($inside) = ${prettyNum(right)} says: the exponent on $baseName that produces $inside is ${prettyNum(right)}.",
                "Undo the log by raising $baseName to both sides, which leaves $inside = ${prettyNum(value)}.",
                if (inside == "x") "That is already x." else "Then undo the straight line: subtract ${prettyNum(bb)} and divide by ${prettyNum(mm)}.",
                "Check the answer keeps the inside of the log positive — logs of zero or negatives don't exist.",
            ),
            result = "x = ${exactFraction(x)}",
        )
    }

    Regex("^([0-9.]+)\\^\\(?(.+?)\\)?$").find(left)?.let { m ->
        val base = m.groupValues[1].toDoubleOrNull() ?: fail("I couldn't read the base.")
        val expPoly = toPoly(parse(m.groupValues[2]), "x")
        if (expPoly == null || expPoly.size > 2) fail("This tool handles a base to a straight line in x, like 2^(x+1) = 32.")
        val mm = expPoly.getOrElse(1) { 0.0 }
        val bb = expPoly.getOrElse(0) { 0.0 }
        if (base <= 0 || base == 1.0) fail("The base should be positive and not 1.")
        if (abs(mm) < 1e-12) fail("x needs a nonzero coefficient in the exponent.")
        if (right <= 0) fail("A positive base to a real power is always positive, so it can never equal ${prettyNum(right)}.")
        val expo = Math.log(right) / Math.log(base)
        val x = (expo - bb) / mm
        return Work(
            title = "Exponential equation",
            lines = listOf(
                "${prettyNum(base)} raised to (${fmtPoly(expPoly)}) equals ${prettyNum(right)}.",
                "Take a log of both sides. The power rule turns the exponent into a factor: ln(aᵘ) = u·ln(a).",
                "So ${fmtPoly(expPoly)} = ln(${prettyNum(right)})/ln(${prettyNum(base)}) = ${prettyNum(expo)}.",
                "Then subtract ${prettyNum(bb)} and divide by ${prettyNum(mm)}.",
            ),
            result = "x = ${exactFraction(x)}",
        )
    }
    fail("Try log(x) = 2, ln(2x+1) = 3, or 2^(x+1) = 32.")
}

// ---------------------------------------------------------------------------
// Factoring
// ---------------------------------------------------------------------------

fun factorQuadratic(aS: String, bS: String, cS: String): Work {
    val a = readNum(aS, "a"); val b = readNum(bS, "b"); val c = readNum(cS, "c")
    if (a == 0.0) fail("With a = 0 this is not a quadratic. Use Solve instead.")
    val d = b * b - 4 * a * c
    val lines = mutableListOf(
        "Factor ${fmtPoly(listOf(c, b, a))}.",
        "Look for two numbers that multiply to a·c = ${prettyNum(a * c)} and add to b = ${prettyNum(b)}, then split the middle term and group.",
        "The discriminant b² − 4ac is ${prettyNum(d)}.",
    )
    if (d < -1e-9) {
        lines += "A negative discriminant means it does not factor over the real numbers. It still factors over the complex numbers, using the same conjugate roots the quadratic formula gives."
        return Work("Factoring", lines, "Does not factor over the reals")
    }
    val s = Math.sqrt(maxOf(0.0, d))
    // Present the factors in ascending root order, the usual textbook form.
    val r1 = minOf((-b + s) / (2 * a), (-b - s) / (2 * a))
    val r2 = maxOf((-b + s) / (2 * a), (-b - s) / (2 * a))
    lines += "The factor theorem says that if r is a root then (x − r) is a factor."
    lines += "The roots are ${prettyNum(r1)} and ${prettyNum(r2)}."
    lines += if (abs(a - 1.0) < 1e-9) "With a leading coefficient of 1, the factorisation is just those two pieces."
    else "Keep the leading ${prettyNum(a)} out front so both factors stay monic."
    fun piece(r: Double) = when {
        abs(r) < 1e-9 -> "x"
        r < 0 -> "(x + ${prettyNum(-r)})"
        else -> "(x − ${prettyNum(r)})"
    }
    val result = if (abs(a - 1.0) < 1e-9) "${piece(r1)}${piece(r2)}" else "${prettyNum(a)}${piece(r1)}${piece(r2)}"
    return Work("Factoring", lines, result)
}

// ---------------------------------------------------------------------------
// Matrices
// ---------------------------------------------------------------------------

typealias Mat = List<Double>   // 2x2, row-major

fun matrixWork(op: String, A: Mat, B: Mat): Work {
    if (A.size != 4 || B.size != 4 || (A + B).any { !it.isFinite() }) {
        fail("Each 2×2 matrix needs four finite entries.")
    }
    val (a, b, c, d) = listOf(A[0], A[1], A[2], A[3])
    val (e, f, g, h) = listOf(B[0], B[1], B[2], B[3])
    val decimal = A.map(BigDecimal::valueOf)
    val det = decimal[0] * decimal[3] - decimal[1] * decimal[2]
    fun showDecimal(value: BigDecimal): String {
        val v = value.toDouble()
        if (!v.isFinite() || (v == 0.0 && value.signum() != 0)) {
            return value.round(MathContext.DECIMAL64).stripTrailingZeros().toString()
        }
        return exactFraction(v)
    }
    // Matrix entries read better as exact fractions than as 1.5 and 0.333.
    fun show(m: List<Double>) = "[ ${exactFraction(m[0])}  ${exactFraction(m[1])} ; ${exactFraction(m[2])}  ${exactFraction(m[3])} ]"

    return when (op) {
        "add" -> Work(
            "Matrix add",
            listOf("Add entry by entry; nothing moves position.", "Both matrices must have the same shape."),
            show(listOf(a + e, b + f, c + g, d + h)),
        )
        "sub" -> Work(
            "Matrix subtract",
            listOf("Subtract entry by entry."),
            show(listOf(a - e, b - f, c - g, d - h)),
        )
        "mul" -> Work(
            "Matrix multiply",
            listOf(
                "Entry (i, j) is row i of the first matrix dotted with column j of the second.",
                "Row 1 · column 1 = ${prettyNum(a)}·${prettyNum(e)} + ${prettyNum(b)}·${prettyNum(g)} = ${prettyNum(a * e + b * g)}.",
                "Order matters: A·B is generally not B·A.",
            ),
            show(listOf(a * e + b * g, a * f + b * h, c * e + d * g, c * f + d * h)),
        )
        "det" -> Work(
            "Determinant",
            listOf(
                "For a 2×2 matrix, det = ad − bc.",
                "${prettyNum(a)}·${prettyNum(d)} − ${prettyNum(b)}·${prettyNum(c)} = ${showDecimal(det)}.",
                "It is the factor by which the matrix scales area. Zero means it flattens the plane onto a line, so there is no inverse.",
            ),
            showDecimal(det),
        )
        "trace" -> Work(
            "Trace",
            listOf("The trace is the sum down the main diagonal.", "It equals the sum of the eigenvalues."),
            prettyNum(a + d),
        )
        "eigen" -> eigen2(decimal[0] + decimal[3], det)
        "transpose" -> Work(
            "Transpose",
            listOf("Reflect across the main diagonal: rows become columns."),
            show(listOf(a, c, b, d)),
        )
        else -> {
            if (det.signum() == 0) Work(
                "Inverse",
                listOf("det = ad − bc = 0, so there is no inverse. The columns lie along one line."),
                "Not invertible",
            ) else Work(
                "Inverse",
                listOf(
                    "det = ${showDecimal(det)}.",
                    "For 2×2: swap the main diagonal, negate the other two entries, then divide everything by the determinant.",
                    "Multiplying the inverse by the original gives the identity.",
                ),
                listOf(decimal[3], -decimal[1], -decimal[2], decimal[0])
                    .map { showDecimal(it.divide(det, MathContext.DECIMAL128)) }
                    .let { "[ ${it[0]}  ${it[1]} ; ${it[2]}  ${it[3]} ]" },
            )
        }
    }
}

private fun eigen2(trace: BigDecimal, det: BigDecimal): Work {
    val two = BigDecimal.valueOf(2)
    val disc = trace.pow(2) - BigDecimal.valueOf(4) * det
    val context = MathContext.DECIMAL128
    fun show(value: BigDecimal) = prettyNum(value.toDouble(), snapTiny = false)
    val title = "Eigenvalues"
    val lines = listOf(
        "Solve det(A − λI) = 0, which gives λ² − trace·λ + det = 0.",
        "Trace = ${show(trace)}, determinant = ${show(det)}, discriminant = ${show(disc)}.",
    )
    val halfTrace = trace.divide(two)
    if (disc.signum() < 0) {
        val im = sqrtDecimal(disc.abs()).divide(two)
        return Work(title, lines + "A negative discriminant gives a complex conjugate pair.",
            "λ = ${show(halfTrace)} ± ${show(im)}i")
    }
    if (disc.signum() == 0) {
        return Work(title, lines + "A zero discriminant gives a repeated eigenvalue.",
            "λ = ${show(halfTrace)} (repeated)")
    }
    val halfRoot = sqrtDecimal(disc).divide(two)
    val large = halfTrace + if (trace.signum() < 0) -halfRoot else halfRoot
    val small = det.divide(large, context)
    return Work(
        title,
        lines + "Find the larger-magnitude eigenvalue and recover the other from their product, the determinant.",
        "λ = ${show(maxOf(large, small))}  and  λ = ${show(minOf(large, small))}",
    )
}

// ---------------------------------------------------------------------------
// Complex numbers
// ---------------------------------------------------------------------------

fun complexWork(op: String, a: Double, b: Double, c: Double, d: Double): Work {
    fun show(re: Double, im: Double): String {
        if (abs(im) < 1e-10) return prettyNum(re)
        if (abs(re) < 1e-10) return "${prettyNum(im)}i"
        return "${prettyNum(re)} ${if (im < 0) "−" else "+"} ${prettyNum(abs(im))}i"
    }
    return when (op) {
        "add" -> Work("Complex add",
            listOf("Add the real parts, add the imaginary parts. i just labels its own axis."),
            show(a + c, b + d))
        "sub" -> Work("Complex subtract",
            listOf("Subtract the real parts and the imaginary parts separately."),
            show(a - c, b - d))
        "mul" -> Work("Complex multiply",
            listOf(
                "(a + bi)(c + di) = ac + adi + bci + bdi².",
                "Since i² = −1, the last term folds onto the real part: ac − bd.",
                "The imaginary part is ad + bc.",
            ),
            show(a * c - b * d, a * d + b * c))
        "div" -> {
            val den = c * c + d * d
            if (den == 0.0) fail("Can't divide by zero.")
            Work("Complex divide",
                listOf(
                    "Multiply top and bottom by the conjugate c − di.",
                    "The bottom becomes c² + d² = ${prettyNum(den)}, a positive real number.",
                    "Then divide both parts of the new top by it.",
                ),
                show((a * c + b * d) / den, (b * c - a * d) / den))
        }
        "conj" -> Work("Conjugate",
            listOf("Flip the sign of the imaginary part. A number times its conjugate is real."),
            show(a, -b))
        else -> {
            val r = Math.hypot(a, b)
            val th = Math.atan2(b, a)
            Work("Polar form",
                listOf(
                    "The modulus r is the distance from the origin: √(a² + b²).",
                    "The argument θ is the angle from the positive real axis, atan2(imaginary, real).",
                    "So the number is r(cos θ + i sin θ), or r·e^(iθ).",
                ),
                "r = ${prettyNum(r)},  θ = ${prettyNum(th)} rad  (${prettyNum(th * 180 / Math.PI)}°)")
        }
    }
}

// ---------------------------------------------------------------------------
// Statistics
// ---------------------------------------------------------------------------

fun statsWork(raw: String): Work {
    val rows = raw.split(Regex("\n+")).map { it.trim() }.filter { it.isNotEmpty() }
    val pairs = mutableListOf<Pair<Double, Double>>()
    val singles = mutableListOf<Double>()
    for (line in rows) {
        val bits = line.split(Regex("[,\\s\\t]+")).filter { it.isNotEmpty() }.map {
            it.toDoubleOrNull() ?: fail("“$it” is not a number.")
        }
        if (bits.size == 2) pairs += bits[0] to bits[1] else singles += bits
    }

    if (pairs.size >= 2 && singles.isEmpty()) {
        val n = pairs.size
        val mx = pairs.sumOf { it.first } / n
        val my = pairs.sumOf { it.second } / n
        var sxx = 0.0; var syy = 0.0; var sxy = 0.0
        for ((x, y) in pairs) { sxx += (x - mx) * (x - mx); syy += (y - my) * (y - my); sxy += (x - mx) * (y - my) }
        if (sxx == 0.0) fail("Every x is the same, so the best-fit line would be vertical.")
        val slope = sxy / sxx
        val intercept = my - slope * mx
        val r = if (syy > 0) sxy / Math.sqrt(sxx * syy) else Double.NaN
        return Work(
            title = "Linear regression",
            lines = listOf(
                "$n points. Least squares picks the line with the smallest total squared vertical gap.",
                "slope = Σ(x − x̄)(y − ȳ) / Σ(x − x̄)² = ${prettyNum(slope)}.",
                "The line always passes through the mean point (${prettyNum(mx)}, ${prettyNum(my)}), which fixes the intercept.",
                if (r.isFinite()) "The correlation r is ${prettyNum(r)}, and r² = ${prettyNum(r * r)} is the share of the variation the line explains." else "",
            ).filter { it.isNotEmpty() },
            result = "y = ${prettyNum(slope)}x ${if (intercept < 0) "− ${prettyNum(-intercept)}" else "+ ${prettyNum(intercept)}"}",
        )
    }

    val xs = if (singles.isNotEmpty()) singles else pairs.map { it.second }
    if (xs.isEmpty()) fail("Enter numbers one per line, or x y pairs for a fit.")
    val sorted = xs.sorted()
    val n = xs.size
    val mean = xs.sum() / n
    val median = if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2
    val sampleVar = if (n > 1) xs.sumOf { (it - mean) * (it - mean) } / (n - 1) else 0.0
    val popVar = xs.sumOf { (it - mean) * (it - mean) } / n
    fun quantile(p: Double): Double {
        val pos = p * (n - 1)
        val lo = Math.floor(pos).toInt()
        val hi = Math.ceil(pos).toInt()
        return sorted[lo] + (sorted[hi] - sorted[lo]) * (pos - lo)
    }
    return Work(
        title = "One-variable stats",
        lines = listOf(
            "$n value${if (n == 1) "" else "s"}, from ${prettyNum(sorted.first())} to ${prettyNum(sorted.last())}.",
            "The mean is the balance point. The median is the middle after sorting.",
            "s uses n − 1 (sample); σ uses n (whole population). Use s when the data is a sample of something larger.",
            "Q1 ${prettyNum(quantile(0.25))} · Q3 ${prettyNum(quantile(0.75))} · IQR ${prettyNum(quantile(0.75) - quantile(0.25))}.",
        ),
        result = "mean ${prettyNum(mean)} · median ${prettyNum(median)} · s ${prettyNum(Math.sqrt(sampleVar))} · σ ${prettyNum(Math.sqrt(popVar))}",
    )
}

// ---------------------------------------------------------------------------
// Number theory
// ---------------------------------------------------------------------------

fun factorInteger(raw: String): Work {
    var n = Math.round(readNum(raw, "n"))
    if (n < 2 || n > 1_000_000_000_000L) fail("Use a whole number from 2 up to a trillion.")
    val original = n
    val parts = mutableListOf<String>()
    var p = 2L
    while (p * p <= n) {
        var k = 0
        while (n % p == 0L) { n /= p; k++ }
        if (k > 0) parts += if (k == 1) "$p" else "$p^$k"
        p += if (p == 2L) 1 else 2
    }
    if (n > 1) parts += "$n"
    return Work(
        title = "Prime factorisation",
        lines = listOf(
            "Start at $original and divide out the smallest prime that fits, over and over.",
            "You only have to try divisors up to the square root of whatever is left: a larger factor would already have paired with a smaller one.",
            "By the fundamental theorem of arithmetic, this factorisation is unique apart from the order.",
        ),
        result = if (parts.size == 1 && parts[0] == "$original") "$original is prime" else parts.joinToString(" · "),
    )
}

fun gcdLcm(aRaw: String, bRaw: String): Work {
    var a = abs(Math.round(readNum(aRaw, "a")))
    var b = abs(Math.round(readNum(bRaw, "b")))
    if (a == 0L || b == 0L) fail("Use two whole numbers that aren't zero.")
    val A = a; val B = b
    val lines = mutableListOf("Euclid's algorithm: replace the pair by (smaller, remainder) until the remainder is 0.")
    var guard = 0
    while (b != 0L && guard++ < 200) {
        lines += "$a = ${a / b} · $b + ${a % b}."
        val t = a % b; a = b; b = t
    }
    val g = a
    val l = (A / g) * B
    lines += "The last nonzero remainder is the greatest common divisor, $g."
    lines += "Then lcm = |a·b| / gcd = $l. Dividing by the gcd avoids counting the shared primes twice."
    return Work("GCD and LCM", lines, "gcd $g · lcm $l")
}

fun baseConvert(value: String, fromRaw: String, toRaw: String): Work {
    val from = Math.round(readNum(fromRaw, "from base")).toInt()
    val to = Math.round(readNum(toRaw, "to base")).toInt()
    if (from < 2 || from > 36 || to < 2 || to > 36) fail("Bases run from 2 to 36.")
    val negative = value.trim().startsWith("-")
    val clean = value.trim().removePrefix("-").uppercase().trimStart('0').ifEmpty { "0" }
    if (!Regex("^[0-9A-Z]+$").matches(clean)) fail("Use digits 0-9 and letters A-Z only.")
    var n = BigInteger.ZERO
    for (ch in clean) {
        val digit = Character.digit(ch, 36)
        if (digit < 0 || digit >= from) fail("“$ch” is not a digit in base $from.")
        n = n * BigInteger.valueOf(from.toLong()) + BigInteger.valueOf(digit.toLong())
    }
    val out = (if (negative) n.negate() else n).toString(to).uppercase()
    return Work(
        title = "Base conversion",
        lines = listOf(
            "Read $clean in base $from: each step left means multiply the running total by $from and add the next digit.",
            "In base 10 that value is $n.",
            "Write it in base $to by dividing repeatedly by $to; the remainders read bottom-up give the digits.",
            "Letters carry on past 9: A is 10, through Z at 35.",
        ),
        result = out,
    )
}

// ---------------------------------------------------------------------------
// Sequences, vectors, inequalities, growth
// ---------------------------------------------------------------------------

fun sequenceWork(kind: String, aRaw: String, stepRaw: String, nRaw: String): Work {
    val a = readNum(aRaw, "first term")
    val step = readNum(stepRaw, if (kind == "arith") "common difference" else "common ratio")
    val n = Math.round(readNum(nRaw, "n")).toInt()
    if (n < 1 || n > 10000) fail("n should be a whole number from 1 to 10000.")
    if (kind == "arith") {
        val term = a + (n - 1) * step
        val sum = n / 2.0 * (2 * a + (n - 1) * step)
        return Work(
            "Arithmetic sequence",
            listOf(
                "Every term adds the same difference, ${prettyNum(step)}.",
                "aₙ = a + (n − 1)d = ${prettyNum(a)} + ($n − 1)·${prettyNum(step)}.",
                "The sum pairs the first and last terms: Sₙ = n/2 · (a₁ + aₙ).",
            ),
            "a$n = ${exactFraction(term)} · sum = ${exactFraction(sum)}",
        )
    }
    if (abs(step - 1.0) < 1e-12) {
        return Work("Geometric sequence",
            listOf("A ratio of 1 leaves every term equal to the first.", "So the sum is just n copies of it."),
            "a$n = ${exactFraction(a)} · sum = ${exactFraction(a * n)}")
    }
    val term = a * Math.pow(step, (n - 1).toDouble())
    val sum = a * (1 - Math.pow(step, n.toDouble())) / (1 - step)
    val lines = mutableListOf(
        "Every term multiplies by the same ratio, ${prettyNum(step)}.",
        "aₙ = a·rⁿ⁻¹.",
        "Sₙ = a(1 − rⁿ)/(1 − r), for r ≠ 1. This is the finite series, not the infinite one.",
    )
    if (abs(step) < 1) lines += "Since |r| < 1, the infinite sum converges to a/(1 − r) = ${prettyNum(a / (1 - step))}."
    else lines += "Since |r| ≥ 1, the infinite series does not converge."
    return Work("Geometric sequence", lines, "a$n = ${exactFraction(term)} · sum = ${exactFraction(sum)}")
}

fun vectorWork(op: String, a: List<Double>, b: List<Double>): Work {
    fun show(v: List<Double>) = "(${v.joinToString(", ") { prettyNum(it) }})"
    return when (op) {
        "add" -> Work("Vector add",
            listOf("Add matching coordinates.", "Geometrically: put the tail of the second on the head of the first."),
            show(a.zip(b) { x, y -> x + y }))
        "sub" -> Work("Vector subtract",
            listOf("Subtract matching coordinates. a − b points from the head of b to the head of a."),
            show(a.zip(b) { x, y -> x - y }))
        "dot" -> {
            val d = a.zip(b) { x, y -> x * y }.sum()
            val ma = Math.sqrt(a.sumOf { it * it })
            val mb = Math.sqrt(b.sumOf { it * it })
            val cos = if (ma > 0 && mb > 0) d / (ma * mb) else Double.NaN
            Work("Dot product",
                listOf(
                    "Multiply matching coordinates and add. The answer is a number, not a vector.",
                    "It also equals |u||v|cos θ, so it recovers the angle between them.",
                    if (abs(d) < 1e-12) "The dot product is zero, so the vectors are perpendicular." else "",
                ).filter { it.isNotEmpty() },
                if (cos.isFinite())
                    "${prettyNum(d)} · angle ${prettyNum(Math.acos(cos.coerceIn(-1.0, 1.0)) * 180 / Math.PI)}°"
                else prettyNum(d))
        }
        "cross" -> {
            val c = listOf(
                a[1] * b[2] - a[2] * b[1],
                a[2] * b[0] - a[0] * b[2],
                a[0] * b[1] - a[1] * b[0],
            )
            Work("Cross product",
                listOf(
                    "The cross product is perpendicular to both inputs, by the right-hand rule.",
                    "Its length equals the area of the parallelogram the two vectors span.",
                    "i(a₂b₃ − a₃b₂) − j(a₁b₃ − a₃b₁) + k(a₁b₂ − a₂b₁). Note the minus on the j term.",
                ),
                show(c))
        }
        else -> Work("Magnitude",
            listOf("Length is Pythagoras in as many dimensions as you have: √(x² + y² + z²)."),
            prettyNum(Math.sqrt(a.sumOf { it * it })))
    }
}

fun inequalityWork(src: String): Work {
    val m = Regex("^(.+?)(<=|>=|≤|≥|<|>)(.+)$").find(src.trim().replace(Regex("\\s+"), ""))
        ?: fail("Use a form like 2x+1 < 7.")
    val opRaw = m.groupValues[2]
    val op = when (opRaw) { "≤" -> "<="; "≥" -> ">="; else -> opRaw }
    val left = m.groupValues[1]
    val right = m.groupValues[3]
    val poly = toPoly(parse("($left)-($right)"), "x") ?: fail("This tool handles polynomial inequalities in x.")

    if (poly.size > 2) return polyInequality(poly, op, src)

    val b = poly.getOrElse(1) { 0.0 }
    val c = poly.getOrElse(0) { 0.0 }
    if (b == 0.0) {
        val ok = when (op) { "<" -> c < 0; ">" -> c > 0; "<=" -> c <= 0; else -> c >= 0 }
        return Work("Inequality",
            listOf("The x terms cancelled, so what is left is either always true or never true."),
            if (ok) "All real x" else "No solution")
    }
    val boundary = -c / b
    val flipped = b < 0
    val outOp = if (!flipped) op else when (op) { "<" -> ">"; ">" -> "<"; "<=" -> ">="; else -> "<=" }
    val closed = outOp == "<=" || outOp == ">="
    return Work(
        title = "Linear inequality",
        lines = listOf(
            "Move everything to the left: ${fmtPoly(poly)} $op 0.",
            if (flipped) "Dividing by the negative coefficient ${prettyNum(b)} reverses the inequality sign."
            else "The coefficient of x is positive, so the sign stays as it is.",
            "The boundary is x = ${prettyNum(boundary)}.",
            if (closed) "The inequality is not strict, so the boundary point is included (filled dot)."
            else "The inequality is strict, so the boundary point is excluded (open dot).",
        ),
        result = "x $outOp ${prettyNum(boundary)}",
        plots = Plots(listOf("($left)-($right)"), "x", "Y", Plots.Frame.ROOTS),
    )
}

/** Sign-chart method for a polynomial inequality of degree 2 or more. */
private fun polyInequality(poly: Poly, op: String, src: String): Work {
    val roots = polyRoots(poly)
    val lines = mutableListOf(
        "Move everything to one side: ${fmtPoly(poly)} $op 0.",
        "Find where that expression is zero — those points are the only places the sign can change.",
    )
    if (roots.isEmpty()) {
        val probe = polyEval(poly, 0.0)
        val ok = when (op) { "<" -> probe < 0; ">" -> probe > 0; "<=" -> probe <= 0; else -> probe >= 0 }
        lines += "It never reaches zero, so the sign is the same everywhere."
        return Work("Polynomial inequality", lines, if (ok) "All real x" else "No solution")
    }
    lines += "The zeros are at ${roots.joinToString(", ") { prettyNum(it) }}, which cut the line into ${roots.size + 1} intervals."
    lines += "Test one point inside each interval and keep the intervals with the right sign."

    val cuts = listOf(Double.NEGATIVE_INFINITY) + roots + listOf(Double.POSITIVE_INFINITY)
    val keep = mutableListOf<String>()
    val strict = op == "<" || op == ">"
    for (i in 0 until cuts.size - 1) {
        val lo = cuts[i]; val hi = cuts[i + 1]
        val probe = when {
            lo.isInfinite() && hi.isInfinite() -> 0.0
            lo.isInfinite() -> hi - 1.0
            hi.isInfinite() -> lo + 1.0
            else -> (lo + hi) / 2
        }
        val y = polyEval(poly, probe)
        val ok = when (op) { "<" -> y < 0; ">" -> y > 0; "<=" -> y < 0; else -> y > 0 }
        if (!ok) continue
        val l = if (lo.isInfinite()) "−∞" else prettyNum(lo)
        val h = if (hi.isInfinite()) "∞" else prettyNum(hi)
        val lb = if (lo.isInfinite() || strict) "(" else "["
        val rb = if (hi.isInfinite() || strict) ")" else "]"
        keep += "$lb$l, $h$rb"
    }
    if (!strict) roots.forEach { r -> if (keep.none { it.contains(prettyNum(r)) }) keep += "{${prettyNum(r)}}" }
    return Work(
        "Polynomial inequality", lines,
        if (keep.isEmpty()) "No solution" else keep.joinToString(" ∪ "),
        Plots(listOf(fmtPoly(poly).replace("−", "-"), "0"), "x", "Y", Plots.Frame.ROOTS),
    )
}

fun growthWork(pRaw: String, rRaw: String, tRaw: String, mRaw: String, mode: String): Work {
    val P = readNum(pRaw, "principal")
    val rPct = readNum(rRaw, "rate")
    val t = readNum(tRaw, "time")
    val r = rPct / 100
    if (mode == "cont") {
        val fv = P * Math.exp(r * t)
        return Work(
            "Continuous growth",
            listOf(
                "Continuous compounding is the limit of compounding more and more often.",
                "A = P·e^(rt), with r as a decimal rather than a percent.",
                "${prettyNum(rPct)}% becomes r = ${prettyNum(r)}, so the exponent is ${prettyNum(r * t)}.",
            ),
            prettyNum(fv),
        )
    }
    val m = Math.round(readNum(mRaw, "compounds per year")).toInt()
    if (m < 1) fail("It has to compound at least once a year.")
    val fv = P * Math.pow(1 + r / m, m * t)
    return Work(
        "Compound growth",
        listOf(
            "A = P(1 + r/m)^(mt).",
            "Split the annual rate across the $m period${if (m == 1) "" else "s"} a year, then raise it to the ${prettyNum(m * t)} compoundings.",
            "More frequent compounding grows slightly faster and approaches the continuous result, e^(rt).",
        ),
        prettyNum(fv),
    )
}
