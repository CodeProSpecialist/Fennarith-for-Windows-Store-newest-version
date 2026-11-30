package com.fennarith.solver

import com.fennarith.solver.engine.*
import kotlin.math.*
import kotlin.random.Random

/**
 * 1000 generated problems: 250 calculus, 250 college algebra, 250 geometry,
 * 250 trigonometry. Every answer is verified independently of the engine's
 * own rules: roots are substituted back, derivatives and antiderivatives are
 * checked by numeric differentiation, triangles by the law of cosines, and
 * trig values against java.lang.Math.
 */
object T7Thousand {
    private val rnd = Random(20261129)
    private fun ri(a: Int, b: Int) = rnd.nextInt(a, b + 1)
    private fun nz(a: Int, b: Int): Int { var v: Int; do { v = ri(a, b) } while (v == 0); return v }
    private fun rd(a: Double, b: Double) = a + (b - a) * rnd.nextDouble()
    private fun close(a: Double, b: Double, tol: Double = 1e-8) = abs(a - b) <= tol * maxOf(1.0, abs(b))

    private fun clean(s: String) = s.replace("√", "sqrt").replace("π", "pi").replace("−", "-")
        .replace("·", "*").replace("×", "*").replace(Regex("\\|([^|]+)\\|"), "abs($1)")

    private fun nd(f: (Double) -> Double, x: Double): Double {
        val h = 1e-5 * maxOf(1.0, abs(x))
        return (-f(x + 2 * h) + 8 * f(x + h) - 8 * f(x - h) + f(x - 2 * h)) / (12 * h)
    }

    /** Pulls the "x = v" values out of an equation result. */
    private fun roots(result: String): List<Double>? {
        if (result.contains("i")) return null
        return result.split(Regex("\\s+or\\s+")).map { part ->
            val rhs = part.substringAfter("=").trim()
            evaluate(clean(rhs))
        }
    }

    // ---------------------------------------------------------------- calculus
    private fun randTerm(): String = when (ri(0, 9)) {
        0 -> "${nz(-6, 6)}x^${ri(2, 6)}"
        1 -> "sin(${nz(-4, 4)}x)"
        2 -> "cos(${nz(-4, 4)}x+${ri(0, 3)})"
        3 -> "exp(${nz(-3, 3)}x/${ri(2, 5)})"
        4 -> "ln(x^2+${ri(1, 5)})"
        5 -> "sqrt(x^2+${ri(1, 9)})"
        6 -> "x*sin(x)"
        7 -> "(x^2+1)/(x^2+${ri(2, 6)})"
        8 -> "x^2*exp(-x)"
        else -> "atan(${nz(1, 4)}x)"
    }

    private fun calculus() {
        val r = Recorder("1000: calculus")
        val pts = listOf(-2.1, -0.8, 0.35, 1.3, 2.7)
        fun derivOk(expr: String, second: Boolean): Pair<Boolean, String> {
            val n = parse(expr)
            val d = if (second) derivative(derivative(n)) else derivative(n)
            val f = { x: Double -> evalNode(n, mapOf("x" to x)) }
            val g: (Double) -> Double = if (second) { x -> nd({ y -> nd(f, y) }, x) } else { x -> nd(f, x) }
            var checked = 0
            for (x in pts) {
                val s = try { evalNode(d, mapOf("x" to x)) } catch (e: MathError) { continue }
                val num = g(x)
                if (!s.isFinite() || !num.isFinite()) continue
                checked++
                val tol = (if (second) 1e-3 else 1e-5) * maxOf(1.0, abs(num))
                if (abs(s - num) > tol) return false to "${fmt(d)}: at x=$x got ${prettyNum(s)}, numeric ${prettyNum(num)}"
            }
            return (checked > 0) to "${fmt(d)} ok at $checked points"
        }
        // 100 first derivatives: sums, products, quotients and compositions
        repeat(100) { i ->
            val e = when (i % 4) {
                0 -> "${randTerm()}+${randTerm()}"
                1 -> "(${randTerm()})*(${randTerm()})"
                2 -> "(${randTerm()})/(x^2+${ri(1, 4)})"
                else -> "sin(${randTerm()})"
            }
            r.check("d/dx $e", "matches numeric derivative") { derivOk(e, false) }
        }
        // 25 second derivatives
        repeat(25) {
            val e = "${randTerm()}+${randTerm()}"
            r.check("d²/dx² $e", "matches numeric 2nd derivative") { derivOk(e, true) }
        }
        // 50 antiderivatives: d/dx(F) must equal f
        val integrands = mutableListOf<String>()
        repeat(20) { integrands += "${nz(-5, 5)}x^${ri(0, 5)}+${nz(-9, 9)}x-${ri(0, 9)}" }
        repeat(10) { integrands += "${nz(-4, 4)}sin(${nz(-5, 5)}x)" }
        repeat(10) { integrands += "${nz(-4, 4)}cos(${nz(-5, 5)}x)" }
        repeat(10) { integrands += "${nz(-4, 4)}exp(${nz(-3, 3)}x)" }
        integrands.forEach { e ->
            r.check("∫ $e dx", "an antiderivative F with F' = f") {
                val res = explainIntegral(e).result
                if (!res.contains("=")) return@check false to res
                val F = clean(res.substringAfter("=").substringBeforeLast("+ C").trim())
                val fF = compileFn(F); val fe = compileFn(e)
                val bad = pts.firstOrNull { !close(nd(fF, it), fe(it), 1e-5) }
                (bad == null) to (if (bad == null) res else "$res — F'($bad)=${nd(fF, bad)} vs f=${fe(bad)}")
            }
        }
        // 50 definite integrals with closed forms
        repeat(20) {
            val a = ri(-3, 1).toDouble(); val b = a + ri(1, 4)
            val c3 = nz(-4, 4); val c1 = ri(-5, 5); val c0 = ri(-5, 5)
            val exact = c3 * (b.pow(4) - a.pow(4)) / 4 + c1 * (b * b - a * a) / 2 + c0 * (b - a)
            r.num("∫[$a,$b] ${c3}x^3+${c1}x+$c0", exact, 1e-9) {
                evaluate(clean(definiteIntegral("${c3}x^3+${c1}x+$c0", a, b).result))
            }
        }
        repeat(15) {
            val k = nz(1, 5); val b = rd(0.5, 4.0)
            r.num("∫[0,$b] sin(${k}x)", (1 - cos(k * b)) / k, 1e-9) {
                evaluate(clean(definiteIntegral("sin(${k}x)", 0.0, b).result))
            }
        }
        repeat(15) {
            val k = nz(-2, 2); val b = rd(0.5, 3.0)
            r.num("∫[0,$b] exp(${k}x)", (exp(k * b) - 1) / k, 1e-9) {
                evaluate(clean(definiteIntegral("exp(${k}x)", 0.0, b).result))
            }
        }
        // 25 limits
        repeat(10) {
            val p = nz(-6, 6); val q = nz(1, 6)
            val e = "(${p}x^2+${ri(-5, 5)}x+1)/(${q}x^2+${ri(1, 5)})"
            r.num("lim x→∞ $e", p.toDouble() / q, 1e-6) { evaluate(clean(explainLimit(e, "inf").result)) }
        }
        repeat(8) {
            val a = nz(-5, 5)
            val e = "(x^2-${a * a})/(x-($a))"
            r.num("lim x→$a $e", 2.0 * a, 1e-6) { evaluate(clean(explainLimit(e, "$a").result)) }
        }
        repeat(7) {
            val k = nz(1, 6)
            r.num("lim x→0 sin(${k}x)/x", k.toDouble(), 1e-6) { evaluate(clean(explainLimit("sin(${k}x)/x", "0").result)) }
        }
    }

    // ------------------------------------------------------------ college algebra
    private fun algebra() {
        val r = Recorder("1000: algebra")
        fun rootsCheck(eq: String, expected: List<Double>): Pair<Boolean, String> {
            val res = solveEquation(eq).result
            val got = roots(res) ?: return false to res
            val ok = got.size == expected.size && expected.sorted().zip(got.sorted()).all { (e, g) -> close(e, g, 1e-7) }
            return ok to res
        }
        // 60 linear
        repeat(60) {
            val a = nz(-12, 12); val b = ri(-30, 30); val c = ri(-30, 30)
            r.check("${a}x+$b=$c", "x = ${prettyNum((c - b).toDouble() / a)}") { rootsCheck("${a}x+($b)=$c", listOf((c - b).toDouble() / a)) }
        }
        // 50 quadratics with integer roots, 20 with irrational roots, 10 with none
        repeat(50) {
            val p = ri(-9, 9); val q = ri(-9, 9); val k = nz(-4, 4)
            val eq = "${k}x^2+${-k * (p + q)}x+${k * p * q}=0"
            r.check(eq, "roots $p, $q") { rootsCheck(eq, listOf(p.toDouble(), q.toDouble()).distinct()) }
        }
        repeat(20) {
            var a: Int; var b: Int; var c: Int
            do { a = nz(-6, 6); b = ri(-12, 12); c = ri(-12, 12) } while (b * b - 4 * a * c <= 0 || sqrt((b * b - 4 * a * c).toDouble()).let { it == floor(it) })
            val s = sqrt((b * b - 4.0 * a * c))
            val eq = "${a}x^2+${b}x+${c}=0"
            r.check(eq, "quadratic formula roots") { rootsCheck(eq, listOf((-b + s) / (2 * a), (-b - s) / (2 * a))) }
        }
        repeat(10) {
            val a = nz(1, 5); val c = ri(1, 9)
            val eq = "${a}x^2+$c=0"
            r.check(eq, "no real roots (complex pair)") {
                val res = solveEquation(eq).result
                (res.contains("i") || res.contains("No real", true)) to res
            }
        }
        // 30 cubics from integer roots
        repeat(30) {
            val (p, q, s) = Triple(ri(-6, 6), ri(-6, 6), ri(-6, 6))
            val b = -(p + q + s); val c = p * q + q * s + p * s; val d = -p * q * s
            val eq = "x^3+${b}x^2+${c}x+$d=0"
            r.check(eq, "roots $p, $q, $s") { rootsCheck(eq, listOf(p, q, s).map { it.toDouble() }.distinct()) }
        }
        // 30 linear systems
        repeat(30) {
            val x = ri(-9, 9); val y = ri(-9, 9)
            var a1: Int; var b1: Int; var a2: Int; var b2: Int
            do { a1 = ri(-7, 7); b1 = ri(-7, 7); a2 = ri(-7, 7); b2 = ri(-7, 7) } while (a1 * b2 - a2 * b1 == 0)
            r.text("${a1}x+${b1}y=${a1 * x + b1 * y}, ${a2}x+${b2}y=${a2 * x + b2 * y}", "x = $x,  y = $y") {
                solveSystem("$a1", "$b1", "${a1 * x + b1 * y}", "$a2", "$b2", "${a2 * x + b2 * y}").result
            }
        }
        // 20 exponential / logarithmic
        repeat(10) {
            val b = ri(2, 9); val k = ri(-3, 5)
            r.num("$b^x = ${prettyNum(b.toDouble().pow(k))}", k.toDouble(), 1e-9) {
                evaluate(clean(solveExpLog("$b^x=${prettyNum(b.toDouble().pow(k))}").result.substringAfter("=")))
            }
        }
        repeat(10) {
            val b = ri(2, 6); val k = ri(1, 5)
            r.num("log_$b(x) = $k", b.toDouble().pow(k), 1e-9) {
                roots(solveEquation("log(x,$b)=$k").result)!!.single()
            }
        }
        // 20 linear inequalities
        repeat(20) {
            val a = nz(-9, 9); val b = ri(-20, 20); val c = ri(-20, 20)
            val bound = (c - b).toDouble() / a
            val op = if (a > 0) ">" else "<"
            r.check("${a}x+$b>$c", "x $op ${prettyNum(bound)}") {
                val res = inequalityWork("${a}x+($b)>$c").result
                val m = Regex("x\\s*([<>]=?)\\s*(.+)").find(res)
                val ok = m != null && m.groupValues[1] == op && close(evaluate(clean(m.groupValues[2])), bound)
                ok to res
            }
        }
        // 10 absolute-value equations
        repeat(10) {
            val h = ri(-8, 8); val k = ri(1, 9)
            r.check("|x-($h)|=$k", "x = ${h - k}, ${h + k}") { rootsCheck("abs(x-($h))=$k", listOf((h - k).toDouble(), (h + k).toDouble())) }
        }
    }

    // ---------------------------------------------------------------- geometry
    private fun geometry() {
        val r = Recorder("1000: geometry")
        fun numbers(s: String) = Regex("-?\\d+(\\.\\d+)?(/\\d+)?").findAll(s.substringAfter("·").let { s }).map { it.value }.toList()
        repeat(170) { i ->
            val a: Double; val b: Double; val c: Double
            if (i < 40) { val m = ri(1, 9); val n = ri(1, 9); val k = ri(1, 4) // integer & Pythagorean-ish
                a = (k * ri(1, 15)).toDouble(); b = (k * ri(1, 15)).toDouble(); c = ri(maxOf(1, abs(a - b).toInt() + 1), (a + b - 1).toInt()).toDouble(); m + n
            } else { a = rd(0.5, 50.0); b = rd(0.5, 50.0); c = rd(abs(a - b) + 0.05, a + b - 0.05) }
            val s = (a + b + c) / 2
            val area = sqrt(s * (s - a) * (s - b) * (s - c))
            val A = Math.toDegrees(acos((b * b + c * c - a * a) / (2 * b * c)))
            val B = Math.toDegrees(acos((a * a + c * c - b * b) / (2 * a * c)))
            val C = 180 - A - B
            r.check("triangle SSS ${prettyNum(a)}, ${prettyNum(b)}, ${prettyNum(c)}", "area ${prettyNum(area)}, A ${prettyNum(A)}°") {
                val res = triangleSSS(a, b, c).result
                fun grab(label: String) = Regex("$label = (-?[\\d.]+(?:/\\d+)?)").find(res)!!.groupValues[1].let { evaluate(it) }
                val ok = close(grab("Area"), area, 1e-7) && close(grab("Perimeter"), a + b + c) &&
                    close(grab("A"), A, 1e-6) && close(grab("B"), B, 1e-6) && close(grab("C"), C, 1e-6)
                ok to res.replace("\n", " | ")
            }
        }
        repeat(30) {
            val a = rd(1.0, 10.0); val b = rd(1.0, 10.0); val c = a + b + rd(0.0, 5.0)
            r.rejects("triangle SSS ${prettyNum(a)}, ${prettyNum(b)}, ${prettyNum(c)} (impossible)") { triangleSSS(a, b, c) }
        }
        // 50 formula evaluations through the expression evaluator
        repeat(10) { val rr = ri(1, 20); r.num("circle area r=$rr: pi*$rr^2", PI * rr * rr) { evaluate("pi*$rr^2") } }
        repeat(10) { val rr = ri(1, 12); r.num("sphere volume r=$rr: 4/3*pi*$rr^3", 4.0 / 3 * PI * rr.toDouble().pow(3)) { evaluate("4/3*pi*$rr^3") } }
        repeat(10) {
            val (x1, y1, x2, y2) = List(4) { ri(-10, 10) }
            r.num("distance ($x1,$y1)-($x2,$y2)", hypot((x2 - x1).toDouble(), (y2 - y1).toDouble())) { evaluate("sqrt(($x2-($x1))^2+($y2-($y1))^2)") }
        }
        repeat(10) { val rr = ri(1, 9); val h = ri(1, 15); r.num("cone volume r=$rr h=$h", PI * rr * rr * h / 3) { evaluate("1/3*pi*$rr^2*$h") } }
        repeat(10) { val n = ri(3, 12); r.num("interior angle sum of $n-gon", 180.0 * (n - 2)) { evaluate("($n-2)*180") } }
    }

    // ------------------------------------------------------------ trigonometry
    private fun trig() {
        val r = Recorder("1000: trigonometry")
        // 60 random evaluations in degrees and radians
        repeat(30) {
            val d = rd(-720.0, 720.0); val fn = listOf("sin", "cos", "tan")[it % 3]
            val exp = when (fn) { "sin" -> sin(Math.toRadians(d)); "cos" -> cos(Math.toRadians(d)); else -> tan(Math.toRadians(d)) }
            r.num("$fn($d°)", exp, 1e-9) { evaluate("$fn($d)", angle = Angle.DEG) }
        }
        repeat(30) {
            val x = rd(-10.0, 10.0); val fn = listOf("sin", "cos", "tan")[it % 3]
            val exp = when (fn) { "sin" -> sin(x); "cos" -> cos(x); else -> tan(x) }
            r.num("$fn($x rad)", exp, 1e-9) { evaluate("$fn($x)") }
        }
        // 30 inverse trig
        repeat(30) {
            val v = rd(-1.0, 1.0); val fn = listOf("asin", "acos", "atan")[it % 3]
            val exp = Math.toDegrees(when (fn) { "asin" -> asin(v); "acos" -> acos(v); else -> atan(v * 5) })
            val arg = if (fn == "atan") v * 5 else v
            r.num("$fn($arg) in degrees", exp, 1e-9) { evaluate("$fn($arg)", angle = Angle.DEG) }
        }
        // 40 special angles exactly
        val special = listOf(0, 30, 45, 60, 90, 120, 135, 150, 180, 210, 225, 240, 270, 300, 315, 330, 360, -30, -45, 390)
        special.forEach { d ->
            r.num("sin($d°)", sin(Math.toRadians(d.toDouble())).let { if (abs(it) < 1e-15) 0.0 else it }, 1e-12) { evaluate("sin($d)", angle = Angle.DEG) }
            r.num("cos($d°)", cos(Math.toRadians(d.toDouble())).let { if (abs(it) < 1e-15) 0.0 else it }, 1e-12) { evaluate("cos($d)", angle = Angle.DEG) }
        }
        // 80 trig equations: every reported root and its period must satisfy the equation
        repeat(80) { i ->
            val fn = listOf("sin", "cos", "tan")[i % 3]
            val deg = i % 2 == 0
            val a = nz(-4, 4); val b = ri(-3, 3)
            val t = if (fn == "tan") rd(-5.0, 5.0) else rd(-0.99, 0.99)
            val tS = prettyNum(t)
            val eq = "$fn(${a}x+$b)=$tS"
            r.check("$eq (${if (deg) "deg" else "rad"})", "each root + k·period satisfies it") {
                val ang = if (deg) Angle.DEG else Angle.RAD
                val res = solveEquation(eq, ang).result
                val ms = Regex("x = (-?[\\d.]+) \\+ (-?[\\d.]+)k").findAll(res).toList()
                if (ms.isEmpty()) return@check false to res
                val f = compileFn("$fn(${a}x+$b)", ang)
                val ok = ms.all { m ->
                    val x0 = m.groupValues[1].toDouble(); val p = m.groupValues[2].toDouble()
                    listOf(-2, 0, 1, 3).all { k -> close(f(x0 + k * p), evaluate(tS), 1e-6) }
                } && ms.size == (if (fn == "tan") 1 else 2)
                ok to res
            }
        }
        // 40 identities evaluated at random points
        repeat(40) { i ->
            val x = rd(-6.0, 6.0)
            val (name, e) = when (i % 4) {
                0 -> "sin²+cos²=1" to "sin($x)^2+cos($x)^2"
                1 -> "sin2x=2sinxcosx" to "sin(2*$x)-2*sin($x)*cos($x)+1"
                2 -> "cos2x=1-2sin²x" to "cos(2*$x)+2*sin($x)^2"
                else -> "tan=sin/cos" to "tan($x)*cos($x)/sin($x)"
            }
            r.num("identity $name at x=${prettyNum(x)}", 1.0, 1e-10) { evaluate(e) }
        }
    }

    fun run() { calculus(); algebra(); geometry(); trig() }
}
