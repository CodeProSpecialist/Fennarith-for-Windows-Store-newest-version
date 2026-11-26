package com.fennarith.solver

import com.fennarith.solver.engine.*
import java.io.File

/** Graphs 100 functions, checks each one samples cleanly, and draws a sheet. */
object T6Graphs {

    data class Spec(val expr: String, val label: String, val window: Window? = null)

    private val W = Window.STANDARD
    private val TRIG = Window(-2 * Math.PI, 2 * Math.PI, -2.5, 2.5)
    private val TIGHT = Window(-5.0, 5.0, -5.0, 5.0)
    private val POS = Window(-1.0, 10.0, -3.0, 6.0)

    val specs: List<Spec> = listOf(
        // Lines and absolute value — high-school algebra
        Spec("x", "identity"), Spec("2x+1", "slope 2, intercept 1"),
        Spec("-x+3", "negative slope"), Spec("0.5x-2", "fractional slope"),
        Spec("3", "horizontal line"), Spec("abs(x)", "absolute value"),
        Spec("abs(x-2)", "shifted absolute value"), Spec("abs(x)-3", "lowered absolute value"),
        Spec("-abs(x)+4", "reflected absolute value"), Spec("abs(2x+1)", "steeper V"),

        // Parabolas
        Spec("x^2", "basic parabola"), Spec("-x^2", "opens downward"),
        Spec("x^2-4", "two real roots"), Spec("x^2+1", "no real roots"),
        Spec("(x-2)^2", "shifted right"), Spec("(x+3)^2-4", "vertex form"),
        Spec("2x^2", "narrow"), Spec("0.25x^2", "wide"),
        Spec("x^2-5x+6", "factors to (x-2)(x-3)"), Spec("-x^2+4x-3", "downward with two roots"),
        Spec("x^2+2x+1", "perfect square"), Spec("3x^2-12", "roots at ±2"),

        // Cubics and higher
        Spec("x^3", "basic cubic"), Spec("x^3-x", "three roots"),
        Spec("x^3-3x", "local max and min"), Spec("x^3+1", "shifted cubic"),
        Spec("-x^3", "reflected cubic"), Spec("x^3-6x^2+11x-6", "roots 1, 2, 3"),
        Spec("x^4", "quartic"), Spec("x^4-5x^2+4", "four roots", TIGHT),
        Spec("x^4-16", "two real roots", TIGHT), Spec("x^5-x", "five roots", TIGHT),
        Spec("x^4-2x^2", "W shape", TIGHT), Spec("(x-1)^3", "shifted cubic"),

        // Rational functions
        Spec("1/x", "hyperbola"), Spec("1/x^2", "even hyperbola"),
        Spec("1/(x-2)", "asymptote at 2"), Spec("(x+1)/(x-1)", "slant intercepts"),
        Spec("x/(x^2+1)", "bounded rational"), Spec("(x^2-1)/(x-1)", "hole at x = 1"),
        Spec("1/(x^2-4)", "two asymptotes"), Spec("(x^2+1)/x", "slant asymptote"),
        Spec("2/(x+3)", "shifted hyperbola"), Spec("(x^2-4)/(x^2+1)", "horizontal asymptote"),

        // Radicals
        Spec("sqrt(x)", "square root", POS), Spec("sqrt(x-2)", "shifted root", POS),
        Spec("-sqrt(x)", "reflected root", POS), Spec("sqrt(4-x^2)", "upper semicircle", TIGHT),
        Spec("cbrt(x)", "cube root", TIGHT), Spec("sqrt(x^2+1)", "hyperbola branch"),
        Spec("sqrt(x)+1", "raised root", POS), Spec("x*sqrt(x)", "three-halves power", POS),

        // Exponential and logarithmic
        Spec("exp(x)", "natural exponential", TIGHT), Spec("exp(-x)", "decay", TIGHT),
        Spec("2^x", "base 2", TIGHT), Spec("3^x", "base 3", TIGHT),
        Spec("0.5^x", "decay base one half", TIGHT), Spec("ln(x)", "natural log", POS),
        Spec("log(x)", "common log", POS), Spec("log2(x)", "log base 2", POS),
        Spec("ln(x)+2", "raised log", POS), Spec("exp(x)-1", "shifted exponential", TIGHT),
        Spec("x*exp(-x)", "rise then decay", POS), Spec("exp(-x^2)", "bell curve", TIGHT),

        // Trigonometric
        Spec("sin(x)", "sine", TRIG), Spec("cos(x)", "cosine", TRIG),
        Spec("tan(x)", "tangent", TRIG), Spec("sin(2x)", "doubled frequency", TRIG),
        Spec("2sin(x)", "doubled amplitude", TRIG), Spec("sin(x)+1", "raised sine", TRIG),
        Spec("sin(x-1)", "phase shift", TRIG), Spec("cos(2x)", "doubled cosine", TRIG),
        Spec("sin(x)*cos(x)", "product identity", TRIG), Spec("sin(x)^2", "squared sine", TRIG),
        Spec("sin(x)+cos(x)", "sum of waves", TRIG), Spec("sin(x)/x", "sinc, hole at 0", TRIG),
        Spec("x*sin(x)", "growing oscillation", W), Spec("sin(1/x)", "wild near zero", Window(-1.0, 1.0, -1.5, 1.5)),
        Spec("atan(x)", "arctangent", Window(-10.0, 10.0, -2.0, 2.0)),
        Spec("asin(x)", "arcsine", Window(-1.2, 1.2, -2.0, 2.0)),
        Spec("sinh(x)", "hyperbolic sine", TIGHT), Spec("cosh(x)", "catenary", TIGHT),
        Spec("tanh(x)", "hyperbolic tangent", Window(-5.0, 5.0, -1.5, 1.5)),

        // Piecewise-looking and step
        Spec("floor(x)", "floor steps", TIGHT), Spec("ceil(x)", "ceiling steps", TIGHT),
        Spec("sign(x)", "sign function", Window(-5.0, 5.0, -2.0, 2.0)),
        Spec("abs(x)/x", "sign with a hole", Window(-5.0, 5.0, -2.0, 2.0)),

        // Calculus-flavoured pairs
        Spec("x^2-4x+3", "to differentiate"), Spec("2x-4", "its derivative"),
        Spec("x^3/3-x", "an antiderivative"), Spec("x^2-1", "its derivative"),
        Spec("exp(x)*sin(x)", "damped-looking product", TIGHT),
        Spec("ln(x)/x", "has a maximum", POS),
        Spec("x-x^3/6", "sine's Taylor start", TIGHT),
        Spec("1+x+x^2/2+x^3/6", "exponential's Taylor start", TIGHT),
        Spec("(x^2-1)/(x^2+1)", "rational limit at infinity"),
        Spec("x^2*exp(-x)", "gamma-shaped", POS),
        Spec("1/(1+exp(-x))", "logistic", Window(-8.0, 8.0, -0.2, 1.2)),
        Spec("x^3-3x^2+2", "cubic with turning points"),
        Spec("x^2*sin(1/x)", "oscillating envelope", Window(-1.0, 1.0, -1.0, 1.0)),
    )

    fun run() {
        val r = Recorder("graphs")
        val rendered = mutableListOf<Triple<Spec, Curve, List<Feature>>>()

        specs.forEachIndexed { i, spec ->
            val w = spec.window ?: W
            r.check("graph ${i + 1}: ${spec.expr}", "samples into a drawable curve") {
                val curve = sampleCurve(spec.expr, w)
                val pts = curve.runs.sumOf { it.points.size }
                val feats = try { featuresOf(spec.expr, w) } catch (e: Exception) { emptyList() }
                rendered += Triple(spec, curve, feats)
                when {
                    curve.error != null -> false to "error: ${curve.error}"
                    pts < 10 -> false to "only $pts points plotted"
                    else -> true to "$pts points in ${curve.runs.size} run(s), ${feats.size} feature(s)"
                }
            }
        }

        writeSheet(rendered)
    }

    // --- SVG rendering -------------------------------------------------------

    private const val CW = 320
    private const val CH = 220
    private const val PAD = 6

    private fun writeSheet(items: List<Triple<Spec, Curve, List<Feature>>>) {
        val dir = File("build/mathcheck").apply { mkdirs() }
        val html = StringBuilder()
        html.append(
            """<!DOCTYPE html><html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>Fennarith — 100 graphs</title>
<style>
 body{background:#14100D;color:#F2E8DA;font:14px/1.5 ui-sans-serif,system-ui,sans-serif;margin:0;padding:28px}
 h1{font:600 26px/1.2 ui-serif,Georgia,serif;margin:0 0 4px}
 p.sub{color:#A8998A;margin:0 0 24px}
 .grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(320px,1fr));gap:18px}
 .cell{background:#F7F1E6;border-radius:12px;padding:10px;color:#2B2119}
 .expr{font:600 15px/1.3 ui-serif,Georgia,serif;margin:2px 0 0}
 .label{color:#6B5B4B;font-size:12px;margin:0 0 6px}
 .n{float:right;color:#B08D4F;font-weight:600}
</style></head><body>
<h1>Fennarith — 100 graphs</h1>
<p class="sub">Rendered by the Kotlin engine's sampler. Dots mark roots; squares mark turning points.</p>
<div class="grid">
"""
        )
        items.forEachIndexed { i, (spec, curve, feats) ->
            val w = spec.window ?: W
            html.append("<div class=\"cell\"><span class=\"n\">${i + 1}</span>")
            html.append(svg(curve, feats, w))
            html.append("<p class=\"expr\">y = ${esc(spec.expr)}</p>")
            html.append("<p class=\"label\">${esc(spec.label)}</p></div>\n")
        }
        html.append("</div></body></html>")
        File(dir, "graphs.html").writeText(html.toString())
        println("mathcheck: wrote ${items.size} graphs -> ${dir.absolutePath}/graphs.html")
    }

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    private fun svg(curve: Curve, feats: List<Feature>, w: Window): String {
        fun px(x: Double) = PAD + (x - w.xMin) / w.width * (CW - 2 * PAD)
        fun py(y: Double) = CH - PAD - (y - w.yMin) / w.height * (CH - 2 * PAD)
        val s = StringBuilder()
        s.append("<svg viewBox=\"0 0 $CW $CH\" width=\"100%\" style=\"display:block\">")
        s.append("<rect x=\"0\" y=\"0\" width=\"$CW\" height=\"$CH\" fill=\"#FBF6EE\" rx=\"8\"/>")

        // grid
        val xs = niceStep(w.width)
        val ys = niceStep(w.height)
        var gx = Math.ceil(w.xMin / xs) * xs
        while (gx <= w.xMax) {
            s.append("<line x1=\"${f(px(gx))}\" y1=\"$PAD\" x2=\"${f(px(gx))}\" y2=\"${CH - PAD}\" stroke=\"#E3D8C6\" stroke-width=\"1\"/>")
            gx += xs
        }
        var gy = Math.ceil(w.yMin / ys) * ys
        while (gy <= w.yMax) {
            s.append("<line x1=\"$PAD\" y1=\"${f(py(gy))}\" x2=\"${CW - PAD}\" y2=\"${f(py(gy))}\" stroke=\"#E3D8C6\" stroke-width=\"1\"/>")
            gy += ys
        }
        // axes
        if (w.yMin <= 0 && w.yMax >= 0) {
            s.append("<line x1=\"$PAD\" y1=\"${f(py(0.0))}\" x2=\"${CW - PAD}\" y2=\"${f(py(0.0))}\" stroke=\"#8A7A68\" stroke-width=\"1.4\"/>")
        }
        if (w.xMin <= 0 && w.xMax >= 0) {
            s.append("<line x1=\"${f(px(0.0))}\" y1=\"$PAD\" x2=\"${f(px(0.0))}\" y2=\"${CH - PAD}\" stroke=\"#8A7A68\" stroke-width=\"1.4\"/>")
        }
        // curve
        for (run in curve.runs) {
            val d = StringBuilder("M")
            run.points.forEachIndexed { i, (x, y) ->
                if (i > 0) d.append("L")
                d.append("${f(px(x))} ${f(py(y.coerceIn(w.yMin - w.height, w.yMax + w.height)))} ")
            }
            s.append("<path d=\"$d\" fill=\"none\" stroke=\"#B5873A\" stroke-width=\"2\" stroke-linejoin=\"round\" stroke-linecap=\"round\" clip-path=\"inset(0 round 8)\"/>")
        }
        // features
        for (ft in feats.take(8)) {
            val cx = px(ft.x); val cy = py(ft.y)
            if (cx < 0 || cx > CW || cy < 0 || cy > CH) continue
            when (ft.kind) {
                Feature.Kind.ROOT -> s.append("<circle cx=\"${f(cx)}\" cy=\"${f(cy)}\" r=\"3.4\" fill=\"#2B2119\"/>")
                Feature.Kind.MIN, Feature.Kind.MAX ->
                    s.append("<rect x=\"${f(cx - 3)}\" y=\"${f(cy - 3)}\" width=\"6\" height=\"6\" fill=\"#8C5A2B\"/>")
                else -> {}
            }
        }
        s.append("</svg>")
        return s.toString()
    }

    private fun f(v: Double) = String.format("%.2f", v)
}
