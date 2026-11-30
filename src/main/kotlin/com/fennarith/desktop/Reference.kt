package com.fennarith.desktop

import java.awt.BorderLayout
import java.awt.Color
import javax.swing.*
import javax.swing.event.HyperlinkEvent

/*
 * The Formulas and Reference tabs: quick-reference sheets for college algebra,
 * trigonometry and calculus. Formulas carry "Use" links that load an example
 * into the Solve tab.
 */

private const val STYLE = """<style>
body { font-family: 'Segoe UI', Arial, sans-serif; font-size: 15pt; color: #121512; margin: 10px 16px; }
h2 { color: #1F5FB8; font-size: 18pt; margin: 18px 0 6px 0; }
td { padding: 5px 12px 5px 0; vertical-align: top; }
.f { font-family: 'Cambria Math', 'Cambria', serif; font-size: 16pt; }
.n { color: #4A5750; }
a { color: #0F6E56; font-weight: bold; }
</style>"""

private fun use(expr: String) = "<a href=\"use:${expr.replace("\"", "&quot;")}\">Use ▸</a>"

val FORMULAS_HTML = """<html><head>$STYLE</head><body>
<h2>Algebra</h2>
<table>
<tr><td class=n>Quadratic formula</td><td class=f>x = (−b ± √(b² − 4ac)) / 2a</td><td>${use("2x^2 - 5x - 3 = 0")}</td></tr>
<tr><td class=n>Discriminant</td><td class=f>b² − 4ac &gt; 0: two roots · = 0: one · &lt; 0: complex</td><td></td></tr>
<tr><td class=n>Vertex of a parabola</td><td class=f>x = −b / 2a</td><td>${use("x^2 - 6x + 5")}</td></tr>
<tr><td class=n>Slope</td><td class=f>m = (y₂ − y₁) / (x₂ − x₁)</td><td></td></tr>
<tr><td class=n>Point-slope line</td><td class=f>y − y₁ = m(x − x₁)</td><td></td></tr>
<tr><td class=n>Distance</td><td class=f>d = √((x₂ − x₁)² + (y₂ − y₁)²)</td><td>${use("sqrt((7-1)^2 + (10-2)^2)")}</td></tr>
<tr><td class=n>Midpoint</td><td class=f>((x₁ + x₂)/2, (y₁ + y₂)/2)</td><td></td></tr>
<tr><td class=n>Difference of squares</td><td class=f>a² − b² = (a − b)(a + b)</td><td>${use("x^2 - 9")}</td></tr>
<tr><td class=n>Perfect square</td><td class=f>(a ± b)² = a² ± 2ab + b²</td><td>${use("(x + 4)^2")}</td></tr>
<tr><td class=n>Sum / difference of cubes</td><td class=f>a³ ± b³ = (a ± b)(a² ∓ ab + b²)</td><td></td></tr>
<tr><td class=n>Compound interest</td><td class=f>A = P(1 + r/n)<sup>nt</sup></td><td>${use("1000(1 + 0.05/12)^(12*10)")}</td></tr>
<tr><td class=n>Continuous growth</td><td class=f>A = Pe<sup>rt</sup></td><td>${use("1000*exp(0.05*10)")}</td></tr>
</table>
<h2>Exponents and logarithms</h2>
<table>
<tr><td class=f>aᵐ · aⁿ = aᵐ⁺ⁿ</td><td class=f>(aᵐ)ⁿ = aᵐⁿ</td><td class=f>a⁻ⁿ = 1/aⁿ</td></tr>
<tr><td class=f>log(xy) = log x + log y</td><td class=f>log(x/y) = log x − log y</td><td class=f>log(xⁿ) = n log x</td></tr>
<tr><td class=f>log<sub>b</sub> x = ln x / ln b</td><td class=f>b<sup>log<sub>b</sub> x</sup> = x</td><td>${use("2^x = 32")}</td></tr>
</table>
<h2>Trigonometry</h2>
<table>
<tr><td class=n>Pythagorean</td><td class=f>sin²θ + cos²θ = 1 · 1 + tan²θ = sec²θ</td><td>${use("sin(x)^2 + cos(x)^2")}</td></tr>
<tr><td class=n>Double angle</td><td class=f>sin 2θ = 2 sin θ cos θ · cos 2θ = cos²θ − sin²θ</td><td></td></tr>
<tr><td class=n>Law of sines</td><td class=f>a/sin A = b/sin B = c/sin C</td><td></td></tr>
<tr><td class=n>Law of cosines</td><td class=f>c² = a² + b² − 2ab cos C</td><td></td></tr>
<tr><td class=n>Arc length / sector</td><td class=f>s = rθ · A = ½r²θ</td><td></td></tr>
</table>
<h2>Calculus</h2>
<table>
<tr><td class=n>Power rule</td><td class=f>d/dx xⁿ = nxⁿ⁻¹ · ∫ xⁿ dx = xⁿ⁺¹/(n+1) + C</td><td>${use("x^5")}</td></tr>
<tr><td class=n>Product rule</td><td class=f>(fg)′ = f′g + fg′</td><td>${use("x^2*sin(x)")}</td></tr>
<tr><td class=n>Quotient rule</td><td class=f>(f/g)′ = (f′g − fg′)/g²</td><td>${use("sin(x)/x")}</td></tr>
<tr><td class=n>Chain rule</td><td class=f>(f(g(x)))′ = f′(g(x)) g′(x)</td><td>${use("sin(x^2)")}</td></tr>
<tr><td class=n>Integration by parts</td><td class=f>∫ u dv = uv − ∫ v du</td><td>${use("x*exp(x)")}</td></tr>
<tr><td class=n>Fundamental theorem</td><td class=f>∫ₐᵇ f(x) dx = F(b) − F(a)</td><td></td></tr>
<tr><td class=n>Geometric series</td><td class=f>Σ arⁿ = a/(1 − r) when |r| &lt; 1</td><td></td></tr>
<tr><td class=n>Taylor series</td><td class=f>f(x) = Σ f⁽ⁿ⁾(a)(x − a)ⁿ/n!</td><td></td></tr>
</table>
<h2>Geometry</h2>
<table>
<tr><td class=n>Circle</td><td class=f>A = πr² · C = 2πr</td><td>${use("pi*5^2")}</td></tr>
<tr><td class=n>Sphere</td><td class=f>V = (4/3)πr³ · S = 4πr²</td><td>${use("4/3*pi*3^3")}</td></tr>
<tr><td class=n>Cylinder</td><td class=f>V = πr²h</td><td></td></tr>
<tr><td class=n>Cone</td><td class=f>V = (1/3)πr²h</td><td></td></tr>
<tr><td class=n>Triangle</td><td class=f>A = ½bh · Heron: √(s(s−a)(s−b)(s−c))</td><td></td></tr>
</table>
</body></html>"""

val REFERENCE_HTML = """<html><head>$STYLE</head><body>
<h2>Unit circle</h2>
<table>
<tr><td><b>θ</b></td><td>0</td><td>30° (π/6)</td><td>45° (π/4)</td><td>60° (π/3)</td><td>90° (π/2)</td></tr>
<tr><td><b>sin</b></td><td>0</td><td>1/2</td><td>√2/2</td><td>√3/2</td><td>1</td></tr>
<tr><td><b>cos</b></td><td>1</td><td>√3/2</td><td>√2/2</td><td>1/2</td><td>0</td></tr>
<tr><td><b>tan</b></td><td>0</td><td>√3/3</td><td>1</td><td>√3</td><td>undefined</td></tr>
</table>
<h2>Derivatives</h2>
<table>
<tr><td class=f>d/dx sin x = cos x</td><td class=f>d/dx cos x = −sin x</td><td class=f>d/dx tan x = sec²x</td></tr>
<tr><td class=f>d/dx eˣ = eˣ</td><td class=f>d/dx ln x = 1/x</td><td class=f>d/dx aˣ = aˣ ln a</td></tr>
<tr><td class=f>d/dx sec x = sec x tan x</td><td class=f>d/dx arcsin x = 1/√(1−x²)</td><td class=f>d/dx arctan x = 1/(1+x²)</td></tr>
</table>
<h2>Integrals</h2>
<table>
<tr><td class=f>∫ 1/x dx = ln|x| + C</td><td class=f>∫ eˣ dx = eˣ + C</td><td class=f>∫ sin x dx = −cos x + C</td></tr>
<tr><td class=f>∫ cos x dx = sin x + C</td><td class=f>∫ sec²x dx = tan x + C</td><td class=f>∫ 1/(1+x²) dx = arctan x + C</td></tr>
<tr><td class=f>∫ sec x dx = ln|sec x + tan x| + C</td><td class=f>∫ 1/√(1−x²) dx = arcsin x + C</td><td class=f>∫ tan x dx = −ln|cos x| + C</td></tr>
</table>
<h2>Interval notation</h2>
<table>
<tr><td class=f>x &gt; a</td><td class=f>(a, ∞)</td><td class=f>x ≥ a</td><td class=f>[a, ∞)</td></tr>
<tr><td class=f>x &lt; b</td><td class=f>(−∞, b)</td><td class=f>a ≤ x &lt; b</td><td class=f>[a, b)</td></tr>
</table>
<h2>Constants</h2>
<table>
<tr><td>π ≈ 3.14159265</td><td>e ≈ 2.71828183</td><td>φ ≈ 1.61803399</td><td>√2 ≈ 1.41421356</td></tr>
<tr><td>g = 9.80665 m/s²</td><td>c = 299,792,458 m/s</td><td>Nₐ = 6.02214076 × 10²³</td><td>R = 8.3144626 J/(mol·K)</td></tr>
</table>
<h2>Order of operations</h2>
<p>Parentheses → Exponents → Multiplication and Division (left to right) → Addition and Subtraction (left to right).
In Fennarith, 2x means 2·x and 2(x+1) means 2·(x+1).</p>
</body></html>"""

/** A scrolling reference sheet whose "Use ▸" links load an expression into Solve. */
internal fun referenceSheet(html: String, onUse: (String) -> Unit): JComponent {
    val pane = JEditorPane("text/html", html).apply {
        isEditable = false
        background = Color.WHITE
        caretPosition = 0
        addHyperlinkListener { e ->
            if (e.eventType == HyperlinkEvent.EventType.ACTIVATED) {
                val d = e.description ?: return@addHyperlinkListener
                if (d.startsWith("use:")) onUse(d.removePrefix("use:").replace("&quot;", "\""))
            }
        }
    }
    return JPanel(BorderLayout()).apply {
        background = Ink.Desk
        border = BorderFactory.createEmptyBorder(12, 12, 12, 12)
        add(JScrollPane(pane).apply {
            verticalScrollBarPolicy = JScrollPane.VERTICAL_SCROLLBAR_ALWAYS
            verticalScrollBar.unitIncrement = 24
            border = RoundBorder(Ink.Rule, 1, 14)
        }, BorderLayout.CENTER)
    }
}

/** Tips per tab, for the header's Show Tips button. */
val TIPS = mapOf(
    "Calculator" to listOf(
        "Equation Solver: type an equation and press Enter. \"See the steps\" opens the full worked solution.",
        "The keypad's = works out numbers, and solves or simplifies anything with x.",
        "Store a result in A, B or C, then type A, B, C, M or Ans in any expression.",
        "Quick Operations act on the Expression box: try 1/6 + 3/8 then Find LCD.",
    ),
    "Solve" to listOf(
        "Enter solves, Shift+Enter adds a line. Problem # labels each answer card.",
        "✍ Copy to paper shows one step at a time in big type: arrow keys or Space move.",
        "Type your own answer under a card and press Check it.",
        "Save / Print homework makes a printable page of the whole session.",
    ),
    "Graphing" to listOf("Separate several functions with ;", "Scroll the mouse wheel on the graph to zoom where you point.", "Reset Zoom fits the graph again."),
    "Tools" to listOf("Pick a tool from the list, fill in the boxes, press Enter or Calculate.", "Calculus tools: improper integrals, series, Taylor, radius of convergence, arc length and volumes."),
    "Math Tutor" to listOf("Read a lesson, then press its example button to try it in Solve."),
    "College Math" to listOf("Pick a course and a problem number from 1 to 800, then Show solution."),
    "Formulas" to listOf("Click Use ▸ beside a formula to try an example in Solve."),
    "Reference" to listOf("Unit circle, derivative and integral tables, interval notation and constants, all in one place."),
    "Settings" to listOf("Restore purchase, check for updates, set decimal places, and see About."),
)
