package com.fennarith.solver

import com.fennarith.solver.engine.*
import kotlin.math.abs

/** Number formatting, simplification and graph sampling. */
object T5Format {
    fun run() {
        val r = Recorder("format")

        // --- number display -------------------------------------------------
        listOf(
            5.0 to "5", -3.0 to "-3", 0.0 to "0", 0.5 to "0.5", 2.5 to "2.5",
            1.0 / 3.0 to "1/3", 2.0 / 3.0 to "2/3", 0.25 to "0.25",
            1e-13 to "0", 1000000.0 to "1000000", -0.0 to "0",
            1.5 to "1.5", 100.0 to "100", 0.125 to "0.125",
        ).forEach { (v, want) ->
            r.text("display ${v}", want) { prettyNum(v) }
        }
        r.check("very large numbers use exponent form", "exponential") {
            val s = prettyNum(1.23e20)
            s.contains("e") to s
        }
        r.check("arithmetic noise reads as zero", "0") {
            val s = prettyNum(0.1 + 0.2 - 0.3)
            (s == "0") to s
        }
        r.check("a genuinely tiny value survives when asked", "exponential") {
            val s = prettyNum(1.23e-20, snapTiny = false)
            s.contains("e") to s
        }
        r.text("exact fraction of 0.75", "3/4") { exactFraction(0.75) }
        r.text("exact fraction of 0.2", "1/5") { exactFraction(0.2) }
        r.text("exact fraction of 4", "4") { exactFraction(4.0) }

        // --- expression display ----------------------------------------------
        listOf(
            "x+x" to "2x",
            "x*x" to "x^2",
            "2*x" to "2x",
            "x*2" to "2x",
            "x+0" to "x",
            "x*1" to "x",
            "x*0" to "0",
            "x-x" to "0",
            "x/1" to "x",
            "x^1" to "x",
            "x^0" to "1",
            "2x+3x" to "5x",
            "x^2+x^2" to "2x^2",
            "3*4" to "12",
            "(x+1)*2" to "2x + 2",
            "x+1+2" to "x + 3",
            "2*(3*x)" to "6x",
            "-(x)" to "-x",
            "--x" to "x",
            "(x+1)^2" to "x^2 + 2x + 1",
            "(x+1)*(x-1)" to "x^2 - 1",
            "(x-2)*(x-3)" to "x^2 - 5x + 6",
        ).forEach { (input, want) ->
            r.text("simplify $input", want) { fmt(parse(input)) }
        }

        // --- polynomial display ------------------------------------------------
        r.text("poly [1,2,3] display", "3x^2 + 2x + 1") { fmtPoly(listOf(1.0, 2.0, 3.0)) }
        r.text("poly [0,0,1] display", "x^2") { fmtPoly(listOf(0.0, 0.0, 1.0)) }
        r.text("poly [-4,0,1] display", "x^2 − 4") { fmtPoly(listOf(-4.0, 0.0, 1.0)) }
        r.text("poly zero display", "0") { fmtPoly(listOf(0.0)) }
        r.text("poly [1] display", "1") { fmtPoly(listOf(1.0)) }

        // --- round-trip: display then re-parse must keep the value ---------------
        listOf("2x+3", "x^2-4", "(x+1)*(x-1)", "3x^2+2x+1", "x^3-x", "2*(x+1)-3")
            .forEach { src ->
                r.check("round-trip $src through display and back", "same value at x = 1.7") {
                    val once = fmt(parse(src))
                    val a = evalNode(parse(src), mapOf("x" to 1.7))
                    val b = evalNode(parse(once), mapOf("x" to 1.7))
                    (abs(a - b) < 1e-9) to "“$once” gives ${prettyNum(b)} vs ${prettyNum(a)}"
                }
            }

        // --- toPoly extraction -----------------------------------------------------
        r.check("toPoly of 2x+3", "[3, 2]") {
            val p = toPoly(parse("2x+3"))
            (p == listOf(3.0, 2.0)) to p.toString()
        }
        r.check("toPoly of (x+1)^2", "[1, 2, 1]") {
            val p = toPoly(parse("(x+1)^2"))
            (p == listOf(1.0, 2.0, 1.0)) to p.toString()
        }
        r.check("toPoly refuses sin(x)", "null") {
            val p = toPoly(parse("sin(x)"))
            (p == null) to p.toString()
        }

        // --- graph sampling ----------------------------------------------------------
        val g = Recorder("graphing")
        g.check("sampling x^2 gives one unbroken run", "1 run") {
            val c = sampleCurve("x^2", Window.STANDARD)
            (c.runs.size == 1 && c.error == null) to "${c.runs.size} run(s)"
        }
        g.check("sampling 1/x breaks at the asymptote", "2 runs") {
            val c = sampleCurve("1/x", Window.STANDARD)
            (c.runs.size == 2) to "${c.runs.size} run(s)"
        }
        g.check("sampling tan(x) breaks at each asymptote", "several runs") {
            val c = sampleCurve("tan(x)", Window.STANDARD)
            (c.runs.size >= 4) to "${c.runs.size} run(s)"
        }
        g.check("sampling sqrt(x) stops at the domain edge", "starts at x >= 0") {
            val c = sampleCurve("sqrt(x)", Window.STANDARD)
            val minX = c.runs.flatMap { it.points }.minOfOrNull { it.first } ?: -99.0
            (minX >= -0.05) to "first point at x = ${prettyNum(minX)}"
        }
        g.check("a bad expression reports an error instead of crashing", "error message") {
            val c = sampleCurve("x^^2", Window.STANDARD)
            (c.error != null) to (c.error ?: "no error")
        }

        // --- the root-labelling bug from the old build ---------------------------------
        g.check("roots of x^2-4 land exactly on ±2", "-2 and 2 exactly") {
            val f = featuresOf("x^2-4", Window.STANDARD).filter { it.kind == Feature.Kind.ROOT }
            val xs = f.map { it.x }.sorted()
            val ok = xs.size == 2 && abs(xs[0] + 2.0) < 1e-9 && abs(xs[1] - 2.0) < 1e-9
            ok to xs.joinToString(", ") { prettyNum(it) }
        }
        g.check("roots of x^2-2 are ±√2", "±1.4142135624") {
            val xs = featuresOf("x^2-2", Window.STANDARD).filter { it.kind == Feature.Kind.ROOT }.map { it.x }.sorted()
            val ok = xs.size == 2 && abs(xs[1] - Math.sqrt(2.0)) < 1e-9
            ok to xs.joinToString(", ") { prettyNum(it) }
        }
        g.check("vertex of x^2 is a minimum at the origin", "min at (0, 0)") {
            val f = featuresOf("x^2", Window.STANDARD).firstOrNull { it.kind == Feature.Kind.MIN }
            (f != null && abs(f.x) < 1e-6 && abs(f.y) < 1e-6) to (f?.let { "(${prettyNum(it.x)}, ${prettyNum(it.y)})" } ?: "none")
        }
        g.check("vertex of -(x-3)^2+5 is a maximum at (3, 5)", "max at (3, 5)") {
            val f = featuresOf("-(x-3)^2+5", Window.STANDARD).firstOrNull { it.kind == Feature.Kind.MAX }
            (f != null && abs(f.x - 3) < 1e-5 && abs(f.y - 5) < 1e-5) to (f?.let { "(${prettyNum(it.x)}, ${prettyNum(it.y)})" } ?: "none")
        }
        g.check("x^2 and x+2 meet at -1 and 2", "two intersections") {
            val pts = intersections("x^2", "x+2", Window.STANDARD).map { it.first }.sorted()
            val ok = pts.size == 2 && abs(pts[0] + 1) < 1e-7 && abs(pts[1] - 2) < 1e-7
            ok to pts.joinToString(", ") { prettyNum(it) }
        }
        g.check("auto window frames sin(x)", "roughly -1 to 1") {
            val w = autoWindow("sin(x)")
            (w.yMin < -0.5 && w.yMax > 0.5 && w.yMax < 3) to "y from ${prettyNum(w.yMin)} to ${prettyNum(w.yMax)}"
        }
        g.check("grid step for a span of 20", "2") {
            val s = niceStep(20.0)
            (abs(s - 2.0) < 1e-9) to prettyNum(s)
        }
        g.check("grid step for a span of 1", "0.1") {
            val s = niceStep(1.0)
            (abs(s - 0.1) < 1e-12) to prettyNum(s)
        }
        g.check("zooming keeps the centre fixed", "same centre") {
            val w = Window.STANDARD.zoom(0.5)
            (abs((w.xMin + w.xMax) / 2) < 1e-12 && abs(w.width - 10.0) < 1e-12) to
                "width ${prettyNum(w.width)}"
        }
        g.check("panning shifts both edges equally", "shifted by 3") {
            val w = Window.STANDARD.pan(3.0, 0.0)
            (abs(w.xMin + 7.0) < 1e-12 && abs(w.xMax - 13.0) < 1e-12) to "x from ${prettyNum(w.xMin)} to ${prettyNum(w.xMax)}"
        }
    }
}
