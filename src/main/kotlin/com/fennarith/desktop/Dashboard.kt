package com.fennarith.desktop

import com.fennarith.solver.engine.*
import com.fennarith.solver.engine.Action
import java.awt.*
import java.awt.datatransfer.StringSelection
import javax.swing.*
import javax.swing.event.DocumentEvent
import javax.swing.event.DocumentListener
import kotlin.math.PI
import kotlin.math.abs

/** Accent colours for the dashboard cards, one per card, as in the mockup. */
internal object Accent {
    val Blue = Color(0x1F, 0x5F, 0xB8)
    val Purple = Color(0x7A, 0x3F, 0xB8)
    val Green = Color(0x2E, 0x7D, 0x32)
    val Orange = Color(0xE6, 0x7E, 0x00)
    val Red = Color(0xD8, 0x43, 0x3A)
    val Mint = Color(0xE6, 0xF4, 0xEA)
    val SoftBlue = Color(0xE8, 0xF0, 0xFB)
    val SoftPurple = Color(0xF2, 0xEC, 0xFA)
    val SoftOrange = Color(0xFD, 0xF1, 0xE3)
}

/** Everything the app keeps track of for the status bar and Settings. */
internal object AppState {
    var precision = 6
    var lastResult = "—"
    var statusListener: () -> Unit = {}
    fun setResult(r: String) { lastResult = r; statusListener() }
}

/** A titled, rounded dashboard card with a coloured heading. */
internal class DashCard(number: Int?, title: String, subtitle: String? = null, private val tint: Color, icon: String) : JPanel(BorderLayout(0, 8)) {
    val body = JPanel().apply { isOpaque = false; layout = BoxLayout(this, BoxLayout.Y_AXIS) }

    init {
        isOpaque = false
        border = BorderFactory.createEmptyBorder(12, 14, 12, 14)
        add(JPanel(BorderLayout()).apply {
            isOpaque = false
            add(JLabel("$icon  " + (number?.let { "$it. " } ?: "") + title).apply {
                font = font.deriveFont(Font.BOLD, font.size2D * 1.15f)
                foreground = tint
            }, BorderLayout.NORTH)
            subtitle?.let { add(JLabel(it).apply { foreground = Ink.Muted; font = font.deriveFont(font.size2D * 0.85f) }, BorderLayout.SOUTH) }
        }, BorderLayout.NORTH)
        add(body, BorderLayout.CENTER)
    }

    fun add(c: JComponent): DashCard { c.alignmentX = 0f; body.add(c); body.add(Box.createVerticalStrut(6)); return this }

    override fun paintComponent(g: Graphics) {
        val g2 = antialias(g)
        g2.color = Color.WHITE
        g2.fillRoundRect(0, 0, width - 1, height - 1, 18, 18)
        g2.color = Color(tint.red, tint.green, tint.blue, 25)
        g2.fillRoundRect(0, 0, width - 1, 44, 18, 18)
        g2.fillRect(0, 26, width - 1, 18)
        g2.color = Ink.Rule
        g2.drawRoundRect(0, 0, width - 1, height - 1, 18, 18)
        g2.dispose()
    }
}

/** A text box with a vertical scrollbar, sized for a line or two of math. */
internal fun mathBox(text: String = "", rows: Int = 1, size: Float = 20f): Pair<JTextArea, JScrollPane> {
    val area = JTextArea(text, rows, 18).apply {
        font = font.deriveFont(size)
        lineWrap = true
        margin = Insets(6, 8, 6, 8)
    }
    val pane = JScrollPane(area).apply {
        verticalScrollBarPolicy = JScrollPane.VERTICAL_SCROLLBAR_ALWAYS
        horizontalScrollBarPolicy = JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
        val h = area.getFontMetrics(area.font).height * maxOf(rows, 1) + 20
        preferredSize = Dimension(220, h)
        maximumSize = Dimension(Int.MAX_VALUE, h)
    }
    return area to pane
}

/** A tinted read-only box for results, like the mockup's green answer panels. */
internal fun resultBox(size: Float = 20f, tint: Color = Accent.Mint) = JTextArea(" ").apply {
    isEditable = false
    lineWrap = true
    wrapStyleWord = true
    background = tint
    foreground = Ink.Chalk
    font = font.deriveFont(Font.BOLD, size)
    border = BorderFactory.createCompoundBorder(RoundBorder(Color(0xB9, 0xDC, 0xC2), 1, 12), BorderFactory.createEmptyBorder(6, 10, 6, 10))
}

internal fun onChange(field: javax.swing.text.JTextComponent, run: () -> Unit) {
    field.document.addDocumentListener(object : DocumentListener {
        override fun insertUpdate(e: DocumentEvent) = run()
        override fun removeUpdate(e: DocumentEvent) = run()
        override fun changedUpdate(e: DocumentEvent) = run()
    })
}

internal fun copyText(s: String) = Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(s), null)

/** Shows a number exactly when it is a simple fraction, otherwise to the chosen precision. */
internal fun showNumber(v: Double): String {
    if (!v.isFinite()) return "undefined"
    asRational(v, 1000, 1e-12)?.let { (p, q) -> return if (q == 1L) "$p" else "$p/$q" }
    val s = java.math.BigDecimal(v).round(java.math.MathContext(15)).setScale(AppState.precision, java.math.RoundingMode.HALF_UP)
        .stripTrailingZeros().toPlainString()
    return s
}

/** "x > 2" → "(2, ∞)" and similar, for the Interval Notation button. */
internal fun toInterval(result: String): String {
    val r = result.replace(" ", "").replace("≥", ">=").replace("≤", "<=")
    Regex("^x(<=|>=|<|>)(.+)$").find(r)?.let { m ->
        val v = m.groupValues[2]
        return when (m.groupValues[1]) {
            ">" -> "($v, ∞)"; ">=" -> "[$v, ∞)"; "<" -> "(-∞, $v)"; else -> "(-∞, $v]"
        }
    }
    Regex("^(.+?)(<=|<)x(<=|<)(.+)$").find(r)?.let { m ->
        return (if (m.groupValues[2] == "<=") "[" else "(") + m.groupValues[1] + ", " + m.groupValues[4] + (if (m.groupValues[3] == "<=") "]" else ")")
    }
    return result
}

/**
 * The Calculator dashboard: six cards (equation solver, fraction entry,
 * handy conversions, common conversions, quick operations, memory) over a
 * calculator keypad with memory keys, in the layout of the design mockup.
 */
internal class Dashboard(
    private val units: () -> Angle,
    private val openSteps: (String) -> Unit,
    private val owner: () -> JFrame,
) {
    private val memory = linkedMapOf("A" to null as Double?, "B" to null, "C" to null)
    private var m: Double = 0.0
    private var ans: Double? = null
    private val memoryLabels = mutableMapOf<String, javax.swing.text.JTextComponent>()
    private val expr = JTextArea("2x^2 - 5x - 3", 2, 18).apply {
        font = font.deriveFont(22f); lineWrap = true; margin = Insets(6, 10, 6, 10)
        toolTipText = "Type here or use the keypad. Press Enter or = to work it out. A, B, C, M and Ans can be used."
    }
    private val result = resultBox(22f)
    private var currentAnswer: Pair<String, Work>? = null
    private val resultActions = answerButtons(owner) { currentAnswer }
    /** The Equation Solver's box, for the header's Next Step button. */
    var solverText: () -> String = { "" }
        private set

    internal fun keyboardInput(): JTextArea = expr
    internal fun keyboardCompute() = equals()

    private fun scope(): Map<String, Double> = buildMap {
        memory.forEach { (k, v) -> if (v != null) put(k.lowercase(), v) }
        ans?.let { put("ans", it) }
        put("m", m)
    }

    fun build(): JComponent {
        val grid = JPanel(GridLayout(2, 3, 12, 12)).apply {
            isOpaque = false
            add(solverCard()); add(fractionCard()); add(handyCard())
            add(commonCard()); add(quickCard()); add(memoryCard())
        }
        val page = JPanel(BorderLayout(0, 12)).apply {
            background = Ink.Desk
            border = BorderFactory.createEmptyBorder(12, 12, 12, 12)
            add(grid, BorderLayout.NORTH)
            add(keypadCard(), BorderLayout.CENTER)
        }
        return JScrollPane(WidthTracking(page)).apply {
            verticalScrollBarPolicy = JScrollPane.VERTICAL_SCROLLBAR_ALWAYS
            horizontalScrollBarPolicy = JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
            border = BorderFactory.createEmptyBorder()
            verticalScrollBar.unitIncrement = 28
            startAtTop(this)
        }
    }

    // ---- 1. Equation Solver ---------------------------------------------------
    private fun solverCard(): DashCard {
        val (input, pane) = mathBox("2x^2 - 5x - 3 = 0", 1, 20f)
        solverText = { input.text }
        val out = resultBox(19f)
        var solverAnswer: Pair<String, Work>? = null
        val solverActions = answerButtons(owner) { solverAnswer }
        val solve = PillButton("Solve", primary = true) {}
        var request = 0L
        val clear = PillButton("Clear") { request++; input.text = ""; out.text = " "; solverAnswer = null; solverActions.refresh(); input.requestFocusInWindow() }
        val steps = LinkButton("See the steps ▸") { solverAnswer?.let { (src, w) -> showStepByStep(owner(), w.title, src, w) } }
        steps.isEnabled = false
        onChange(input) { request++; solverAnswer = null; solverActions.refresh(); steps.isEnabled = false; out.text = " " }
        val run = {
            val src = input.text.trim()
            if (src.isNotEmpty()) {
                val action = actionsFor(src).first()
                val ticket = ++request
                solverAnswer = null; solverActions.refresh(); steps.isEnabled = false
                out.text = "Working…"
                worker({ runAction(action, src, units()) }) { w, err ->
                    if (ticket != request) return@worker
                    out.text = if (w != null) w.result.split(Regex("\\s+or\\s+")).let { parts ->
                        if (parts.size > 1) parts.mapIndexed { i, p -> p.replaceFirst("x =", "x${"₁₂₃₄₅₆₇₈₉".getOrElse(i) { ' ' }} =") }.joinToString("\n") else w.result
                    } else err
                    solverAnswer = w?.let { src to it }; solverActions.refresh(); steps.isEnabled = w != null
                    if (w != null) AppState.setResult(w.result)
                }
            }
        }
        solve.addActionListener { run() }
        input.inputMap.put(KeyStroke.getKeyStroke("ENTER"), "solve")
        input.actionMap.put("solve", object : AbstractAction() { override fun actionPerformed(e: java.awt.event.ActionEvent) = run() })
        return DashCard(1, "Equation Solver", null, Accent.Blue, "❓")
            .add(JLabel("Enter an equation to solve:"))
            .add(JPanel(BorderLayout(8, 0)).apply { isOpaque = false; add(withMathClipboard(input, pane), BorderLayout.CENTER); add(JPanel(GridLayout(2, 1, 0, 6)).apply { isOpaque = false; add(solve); add(clear) }, BorderLayout.EAST) })
            .add(JLabel("Solution(s):"))
            .add(out)
            .add(solverActions)
            .add(JPanel(BorderLayout()).apply { isOpaque = false; add(JLabel("Supports =, <, >, ≤, ≥").apply { foreground = Ink.Muted; font = font.deriveFont(font.size2D * 0.85f) }, BorderLayout.WEST); add(steps, BorderLayout.EAST) })
    }

    // ---- 2. Enter a Fraction --------------------------------------------------
    private fun fractionCard(): DashCard {
        val num = JTextField("3", 6).apply { font = font.deriveFont(Font.BOLD, 20f); horizontalAlignment = JTextField.CENTER }
        val den = JTextField("4", 6).apply { font = font.deriveFont(Font.BOLD, 20f); horizontalAlignment = JTextField.CENTER }
        val preview = JLabel().apply { font = font.deriveFont(Font.BOLD, 22f) }
        var negative = false
        var fractionAnswer: Pair<String, Work>? = null
        val fractionActions = answerButtons(owner) { fractionAnswer }
        fun update() {
            val src = (if (negative) "-" else "") + "(${num.text})/(${den.text})"
            fractionAnswer = runCatching { src to runAction(Action.EVALUATE, src, units()) }.getOrNull()
            fractionActions.refresh()
            preview.text = "<html><table cellspacing=0 cellpadding=0><tr><td>${if (negative) "−&nbsp;" else ""}</td><td align=center>" +
                "<u>&nbsp;${num.text.ifBlank { "?" }}&nbsp;</u><br>${den.text.ifBlank { "?" }}</td>" +
                (tryEval("(${num.text})/(${den.text})").let { r -> if (r is EvalResult.Ok) "<td>&nbsp;&nbsp;= ${showNumber((if (negative) -1 else 1) * r.value)}</td>" else "" }) +
                "</tr></table></html>"
        }
        onChange(num, ::update); onChange(den, ::update)
        val sign = PillButton("±") { negative = !negative; update() }.apply { toolTipText = "Make the fraction negative or positive" }
        val use = PillButton("Use in Calculator", primary = true) {
            insertExpr((if (negative) "-" else "") + "(${num.text.trim()})/(${den.text.trim()})")
        }
        update()
        return DashCard(2, "Enter a Fraction", "Numerator (top) and denominator (bottom)", Accent.Purple, "➗")
            .add(JPanel(GridBagLayout()).apply {
                isOpaque = false
                val c = GridBagConstraints().apply { insets = Insets(3, 3, 3, 8); anchor = GridBagConstraints.WEST }
                c.gridx = 0; c.gridy = 0; add(JLabel("Numerator"), c); c.gridx = 1; add(withMathClipboard(num), c)
                c.gridx = 0; c.gridy = 1; add(JLabel("Denominator"), c); c.gridx = 1; add(withMathClipboard(den), c)
                c.gridx = 2; c.gridy = 0; c.gridheight = 2; add(sign, c)
            })
            .add(JPanel(FlowLayout(FlowLayout.LEADING, 8, 0)).apply { isOpaque = false; add(JLabel("Preview:")); add(preview) })
            .add(use)
            .add(fractionActions)
    }

    // ---- 3. Handy Conversions -------------------------------------------------
    private fun handyCard(): DashCard {
        fun converter(label: String, start: String, convert: (String) -> Work): JComponent {
            val input = JTextField(start, 8).apply { font = font.deriveFont(18f) }
            val out = MathLabel().apply { font = font.deriveFont(Font.BOLD, 18f); foreground = Accent.Green }
            var converted: Pair<String, Work>? = null
            val actions = answerButtons(owner) { converted }
            val update = {
                converted = runCatching { input.text to convert(input.text) }.getOrNull()
                out.text = converted?.second?.result ?: "—"
                actions.refresh()
            }
            onChange(input) { update() }
            update()
            return JPanel(BorderLayout(6, 2)).apply {
                isOpaque = false
                border = BorderFactory.createCompoundBorder(RoundBorder(Ink.Rule, 1, 12), BorderFactory.createEmptyBorder(6, 10, 6, 6))
                add(JLabel(label), BorderLayout.NORTH)
                add(JPanel(FlowLayout(FlowLayout.LEADING, 6, 0)).apply {
                    isOpaque = false
                    add(withMathClipboard(input)); add(JLabel("→")); add(out)

                }, BorderLayout.CENTER)
                add(actions, BorderLayout.SOUTH)
                maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height)
            }
        }
        return DashCard(3, "Handy Conversions", null, Accent.Green, "⇄")
            .add(converter("Decimal → Fraction", "0.75") { decimalToFraction(it) })
            .add(converter("Fraction → Decimal", "2/3") { fractionToDecimal(it) })
            .add(converter("Number → Scientific notation", "123400") {
                val v = (tryEval(it) as EvalResult.Ok).value
                val formatted = String.format("%.${AppState.precision}e", v).replace(Regex("0+e"), "e").replace(".e", "e").replace("e+0", " × 10^").replace("e-0", " × 10^-").replace("e+", " × 10^").replace("e-", " × 10^-")
                Work("Scientific notation", listOf("Evaluate the expression, then express it as a coefficient times a power of ten."), formatted)
            })
    }

    // ---- 4. Common Conversions ------------------------------------------------
    private fun commonCard(): DashCard {
        data class Conv(val a: String, val b: String, val ab: (Double) -> String, val ba: (Double) -> String)
        val piText = { v: Double -> asRational(v / PI, 48, 1e-9)?.let { (p, q) -> (if (p == 1L) "" else if (p == -1L) "-" else "$p") + "π" + (if (q == 1L) "" else "/$q") } }
        val list = listOf(
            Conv("Degrees", "Radians", { d -> val r = d * PI / 180; (piText(r)?.let { "$it ≈ " } ?: "") + showNumber(r) + " rad" }, { r -> showNumber(r * 180 / PI) + "°" }),
            Conv("Decimal", "Percent", { d -> showNumber(d * 100) + "%" }, { p -> showNumber(p / 100) }),
            Conv("Feet", "Inches", { f -> showNumber(f * 12) + " in" }, { i -> showNumber(i / 12) + " ft" }),
            Conv("Meters", "Feet", { mm -> showNumber(mm / 0.3048) + " ft" }, { f -> showNumber(f * 0.3048) + " m" }),
            Conv("Km", "Miles", { k -> showNumber(k / 1.609344) + " mi" }, { mi -> showNumber(mi * 1.609344) + " km" }),
            Conv("°F", "°C", { f -> showNumber((f - 32) * 5 / 9) + " °C" }, { c -> showNumber(c * 9 / 5 + 32) + " °F" }),
        )
        val pick = JComboBox(list.map { "${it.a} ↔ ${it.b}" }.toTypedArray())
        val input = JTextField("45", 8).apply { font = font.deriveFont(18f) }
        val out = MathLabel().apply { font = font.deriveFont(Font.BOLD, 18f); foreground = Accent.Blue }
        var reverse = false
        val dir = JLabel()
        var conversionAnswer: Pair<String, Work>? = null
        val conversionActions = answerButtons(owner) { conversionAnswer }
        fun update() {
            val c = list[pick.selectedIndex]
            dir.text = if (reverse) "${c.b} → ${c.a}" else "${c.a} → ${c.b}"
            out.text = (tryEval(input.text, angle = units()) as? EvalResult.Ok)?.value?.let { if (reverse) c.ba(it) else c.ab(it) } ?: "—"
            conversionAnswer = out.text.takeIf { it != "—" }?.let { input.text to Work(dir.text, emptyList(), it) }
            conversionActions.refresh()
        }
        pick.addActionListener { update() }
        onChange(input) { update() }
        val swap = PillButton("⇄ Swap", small = true) { reverse = !reverse; update() }
        update()
        return DashCard(4, "Common Conversions", null, Accent.Blue, "📏")
            .add(pick.apply { maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height) })
            .add(JPanel(FlowLayout(FlowLayout.LEADING, 6, 0)).apply { isOpaque = false; add(dir); add(swap) })
            .add(JPanel(FlowLayout(FlowLayout.LEADING, 6, 0)).apply { isOpaque = false; add(withMathClipboard(input)); add(JLabel("=")); add(out) })
            .add(conversionActions)
            .add(JLabel("<html>45° = π/4 rad · 0.25 = 25% · 2 ft = 24 in<br>1 m ≈ 3.28084 ft · 1 km ≈ 0.621371 mi</html>").apply { foreground = Ink.Muted })
    }

    // ---- 5. Quick Operations --------------------------------------------------
    private fun quickCard(): DashCard {
        fun op(label: String, icon: String, tint: Color, soft: Color, tip: String, run: () -> Unit) = object : PillButton("$icon  $label", fill = soft, onClick = run) {}.apply {
            foreground = tint
            font = font.deriveFont(Font.BOLD)
            horizontalAlignment = SwingConstants.LEFT
            toolTipText = tip
        }
        fun act(a: Action) {
            val src = expr.text.trim()
            if (src.isEmpty()) return
            currentAnswer = null; resultActions.refresh()
            result.text = "Working…"
            worker({ runAction(a, src, units()) }) { w, err -> show(w?.result ?: err, w, src) }
        }
        return DashCard(5, "Quick Operations", "Work on the Expression below", Accent.Purple, "⚡")
            .add(JPanel(GridLayout(3, 2, 8, 8)).apply {
                isOpaque = false
                add(op("Simplify", "✔", Accent.Purple, Accent.SoftPurple, "Collect like terms") { act(Action.SIMPLIFY) })
                add(op("Factor", "⌗", Accent.Purple, Accent.SoftPurple, "Write it as a product") { act(Action.FACTOR) })
                add(op("Expand", "⇆", Accent.Blue, Accent.SoftBlue, "Multiply it out") { act(Action.EXPAND) })
                add(op("Find LCD", "▤", Accent.Orange, Accent.SoftOrange, "Least common denominator of the fractions") {
                    val src = expr.text.trim()
                    try {
                        val terms = src.split(Regex("""\s*[+-]\s*""")).filter { it.isNotBlank() }
                        val dens = terms.map { term ->
                            val match = Regex("""\s*\(?\s*\d+\s*\)?\s*/\s*\(?\s*(\d+)\s*\)?\s*""").matchEntire(term)
                                ?: throw IllegalArgumentException("Enter a sum or difference of integer fractions, such as 1/6 + 3/8.")
                            match.groupValues[1].toBigInteger().also { require(it.signum() > 0) { "Denominators must be positive." } }
                        }
                        require(dens.isNotEmpty()) { "Enter fractions first." }
                        val lcd = dens.reduce { a, b -> a.divide(a.gcd(b)).multiply(b) }
                        val result = lcd.toString()
                        show(result, Work("Least common denominator", listOf("Find the least common multiple of the denominators: " + dens.joinToString(", ")), result), src)
                    } catch (e: IllegalArgumentException) { show(e.message ?: "Check the fractions.") }
                })
                add(op("Prime Factors", "▦", Accent.Green, Accent.Mint, "Prime factorization of a whole number") {
                    val src = expr.text.trim()
                    try { val w = factorInteger(src); show(w.result, w, src) } catch (e: MathError) { show(e.message ?: "Type a whole number") }
                })
                add(op("Interval Notation", "[ ]", Accent.Green, Accent.Mint, "Solve an inequality and write it as an interval") {
                    val src = expr.text.trim()
                    worker({ inequalityWork(src) }) { w, err -> val converted = w?.copy(result = toInterval(w.result)); show(converted?.result ?: err, converted, src) }
                })
            })
    }

    // ---- 6. Memory / Variables ------------------------------------------------
    private fun memoryCard(): DashCard {
        val card = DashCard(6, "Memory / Variables", null, Accent.Green, "🧠")
        for (name in memory.keys) {
            val label = MathLabel("$name = —").apply { font = font.deriveFont(Font.BOLD, 18f) }
            memoryLabels[name] = label
            card.add(JPanel(BorderLayout(6, 0)).apply {
                isOpaque = false
                border = BorderFactory.createCompoundBorder(RoundBorder(Ink.Rule, 1, 12), BorderFactory.createEmptyBorder(4, 10, 4, 4))
                add(label, BorderLayout.CENTER)
                add(JPanel(FlowLayout(FlowLayout.TRAILING, 4, 0)).apply {
                    isOpaque = false
                    add(object : PillButton("Recall", small = true, fill = Accent.Green, onClick = { memory[name]?.let { insertExpr(name) } }) {}.apply {
                        foreground = Color.WHITE; toolTipText = "Put $name into the Expression"
                    })
                    add(PillButton("Store", small = true) { ans?.let { memory[name] = it; refreshMemory() } }.apply { toolTipText = "Store the last result (Ans) in $name" })
                    add(PillButton("⧉", small = true) { memory[name]?.let { copyText(showNumber(it)) } }.apply { toolTipText = "Copy $name" })
                }, BorderLayout.EAST)
                maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height)
            })
        }
        card.add(PillButton("Store Result (→ next free of A, B, C)") {
            val a = ans ?: return@PillButton
            val slot = memory.entries.firstOrNull { it.value == null }?.key ?: "A"
            memory[slot] = a; refreshMemory()
        }.apply { maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height) })
        card.add(PillButton("Clear Memory") { memory.keys.forEach { memory[it] = null }; m = 0.0; refreshMemory() }.apply {
            maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height)
        })
        return card
    }

    private fun refreshMemory() = memory.forEach { (k, v) -> memoryLabels[k]?.text = "$k = " + (v?.let { showNumber(it) } ?: "—") }

    // ---- Calculator keypad ----------------------------------------------------
    private fun keypadCard(): JComponent {
        fun key(label: String, face: Color = Ink.KeyDigit, ink: Color = Ink.KeyDigitInk, edge: Color = Ink.KeyShadow, run: () -> Unit) =
            PhysicalKey(label, face, edge, ink, 20f, run).apply { preferredSize = Dimension(70, 46) }
        fun ins(label: String, text: String = label, back: Int = 0) = key(label) { insertExpr(text, back) }
        val op = { label: String, text: String -> key(label, Ink.KeyOperator, Ink.KeyOperatorInk) { insertExpr(text) } }
        val memoryKeys = JPanel(GridLayout(4, 1, 6, 6)).apply {
            isOpaque = false
            add(key("MC", Ink.KeyBuild, Ink.KeyBuildInk, Ink.KeyBuildEdge) { m = 0.0 }.apply { toolTipText = "Memory clear" })
            add(key("MR", Ink.KeyBuild, Ink.KeyBuildInk, Ink.KeyBuildEdge) { insertExpr("($m)") }.apply { toolTipText = "Memory recall" })
            add(key("M+", Ink.KeyBuild, Ink.KeyBuildInk, Ink.KeyBuildEdge) { (evaluateNow() ?: ans)?.let { m += it } }.apply { toolTipText = "Add the result to memory" })
            add(key("M−", Ink.KeyBuild, Ink.KeyBuildInk, Ink.KeyBuildEdge) { (evaluateNow() ?: ans)?.let { m -= it } }.apply { toolTipText = "Subtract the result from memory" })
        }
        val pad = JPanel(GridLayout(5, 5, 6, 6)).apply {
            isOpaque = false
            listOf(
                key("+/−", Ink.KeyOperator, Ink.KeyOperatorInk) { negateLast() }, ins("("), ins(")"), op("%", "%"), op("÷", "/"),
                ins("7"), ins("8"), ins("9"), op("xʸ", "^"), op("×", "*"),
                ins("4"), ins("5"), ins("6"), ins("x"), op("−", "-"),
                ins("1"), ins("2"), ins("3"), ins("π", "pi"), op("+", "+"),
                ins("0"), ins("."), ins("1/x", "1/()", 1), ins("x²", "^2"), ins("√x", "sqrt()", 1),
            ).forEach { add(it) }
        }
        val exprPane = JScrollPane(expr).apply {
            verticalScrollBarPolicy = JScrollPane.VERTICAL_SCROLLBAR_ALWAYS
            horizontalScrollBarPolicy = JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
            preferredSize = Dimension(300, 80)
        }
        expr.inputMap.put(KeyStroke.getKeyStroke("ENTER"), "eq")
        expr.actionMap.put("eq", object : AbstractAction() { override fun actionPerformed(e: java.awt.event.ActionEvent) = equals() })
        val side = JPanel().apply {
            isOpaque = false
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            fun line(c: JComponent) { c.alignmentX = 0f; add(c); add(Box.createVerticalStrut(6)) }
            line(JLabel("Expression"))
            line(withMathClipboard(expr, exprPane))
            line(JLabel("Result (Ans)"))
            line(result)
            line(resultActions)
            line(JPanel(GridLayout(1, 3, 6, 0)).apply {
                isOpaque = false
                add(key("=", Accent.Orange, Color.WHITE, Color(0xB8, 0x62, 0x00)) { equals() }.apply { toolTipText = "Work it out (Enter)" })
                add(key("C", Accent.Red, Color.WHITE, Color(0xA0, 0x30, 0x28)) { expr.text = ""; show(" ") }.apply { toolTipText = "Clear the expression" })
                add(key("CE", Accent.Red, Color.WHITE, Color(0xA0, 0x30, 0x28)) { clearEntry() }.apply { toolTipText = "Clear the last number entered" })
            })
            line(JPanel(GridLayout(1, 2, 6, 0)).apply {
                isOpaque = false
                add(PillButton("← Backspace") { backspace() })
                add(PillButton("🗑 Clear All") { expr.text = ""; show(" "); ans = null; KeypadHub.answer = null })
            })
        }
        val popOut = object : PillButton("Pop Out Math Keyboard ⧉", fill = Accent.Blue, onClick = { LastInput.target = expr; expr.requestFocusInWindow(); KeypadHub.popOut() }) {}.apply {
            foreground = Color.WHITE; font = font.deriveFont(Font.BOLD)
        }
        val card = DashCard(null, "Calculator Keypad (Pop-out Keyboard)", null, Accent.Blue, "▦")
        card.body.layout = BorderLayout(12, 0)
        card.body.add(JPanel(BorderLayout(10, 0)).apply { isOpaque = false; add(memoryKeys, BorderLayout.WEST); add(pad, BorderLayout.CENTER) }, BorderLayout.CENTER)
        card.body.add(side.apply { preferredSize = Dimension(340, side.preferredSize.height) }, BorderLayout.EAST)
        (card.getComponent(0) as JPanel).add(popOut, BorderLayout.EAST)
        return card
    }

    private fun insertExpr(text: String, back: Int = 0) = insertKeyboardText(expr, text, back)

    private fun backspace() {
        val c = expr.caretPosition
        if (!expr.selectedText.isNullOrEmpty()) expr.replaceSelection("") else if (c > 0) expr.document.remove(c - 1, 1)
        expr.requestFocusInWindow()
    }

    /** CE: removes the last number typed, like a calculator's clear-entry key. */
    private fun clearEntry() {
        expr.text = expr.text.replace(Regex("[0-9.]+\\s*$"), "")
        expr.requestFocusInWindow()
    }

    private fun negateLast() = toggleSignAtCursor(expr)

    private fun evaluateNow(): Double? = (tryEval(expr.text, scope(), units()) as? EvalResult.Ok)?.value

    private fun show(text: String, work: Work? = null, input: String = expr.text) {
        currentAnswer = work?.let { input to it }; resultActions.refresh()
        result.text = text
        AppState.setResult(text)
    }

    /** =: a number when it is one, otherwise solve or simplify, so one key does the obvious thing. */
    private fun equals() {
        val src = expr.text.trim()
        if (src.isEmpty()) return
        evaluateNow()?.let { v -> ans = v; KeypadHub.answer = v.toString(); val text = showNumber(v); show(text, Work("Value", emptyList(), text), src); return }
        val action = actionsFor(src).first()
        currentAnswer = null; resultActions.refresh()
            result.text = "Working…"
        worker({ runAction(action, src, units()) }) { w, err -> show(w?.result ?: err, w, src) }
    }
}

/** Opens a scrolling page at its top, whichever box first took focus or grew. */
internal fun startAtTop(scroll: JScrollPane) {
    var settled = false
    val top = { if (!settled) scroll.viewport.viewPosition = Point(0, 0) }
    SwingUtilities.invokeLater { top() }
    scroll.addComponentListener(object : java.awt.event.ComponentAdapter() {
        override fun componentShown(e: java.awt.event.ComponentEvent) = top()
        override fun componentResized(e: java.awt.event.ComponentEvent) = top()
    })
    scroll.addHierarchyListener { e ->
        if (e.changeFlags and java.awt.event.HierarchyEvent.SHOWING_CHANGED.toLong() != 0L && scroll.isShowing) {
            SwingUtilities.invokeLater { top(); settled = true }
        }
    }
}

/** Runs [work] off the window thread and hands back the result or a readable error. */
internal fun worker(work: () -> Work, done: (Work?, String) -> Unit) {
    object : SwingWorker<Work, Unit>() {
        override fun doInBackground() = work()
        override fun done() {
            try { done(get(), "") } catch (e: java.util.concurrent.ExecutionException) {
                done(null, (e.cause as? MathError)?.message ?: "Couldn't work that out.")
            } catch (e: InterruptedException) { done(null, "Interrupted.") }
        }
    }.execute()
}
