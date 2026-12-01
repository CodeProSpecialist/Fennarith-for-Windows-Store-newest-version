package com.fennarith.desktop

import com.fennarith.solver.engine.*
import com.fennarith.solver.engine.Action
import java.awt.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.swing.*
import kotlin.math.abs

/**
 * The Math Tutor screen, laid out like the design mockup: a navigation
 * sidebar with Tip of the Day and course progress, quick topics, a
 * step-by-step solver whose steps are cards, and a graph, formula reference
 * and help column. Every control leads to a feature Fennarith already has.
 */
internal class TutorScreen(
    private val units: () -> Angle,
    private val openSolve: (String) -> Unit,
    private val openGraph: (List<String>) -> Unit,
    private val openPage: (String) -> Unit,
    private val owner: () -> JFrame,
) {
    private val navy = Color(0x0B, 0x2A, 0x5B)
    private val blue = Color(0x1F, 0x5F, 0xB8)
    private val center = CardLayout()
    private val centerPanel = JPanel(center).apply { isOpaque = false }
    private val stepsPanel = JPanel().apply { isOpaque = false; layout = BoxLayout(this, BoxLayout.Y_AXIS) }
    /** The tutor's problem box, for the header's Next Step button. */
    fun problemText(): String = problem.text
    internal fun keyboardInput(): JTextArea = problem
    private val problem = JTextArea("2x^3 - 5x^2 + 3x - 1 = 0", 2, 22).apply {
        font = font.deriveFont(20f); lineWrap = true; margin = Insets(6, 8, 6, 8)
    }
    private val verdict = JLabel(" ").apply { font = font.deriveFont(Font.BOLD) }
    private val graph = PlotPanel().apply { preferredSize = Dimension(260, 190) }
    private val graphNote = JLabel(" ").apply { foreground = Ink.Muted }
    private var lastWork: Work? = null
    private var solvedInput = ""
    private var solveRequest = 0L
    private var lastAction = Action.SOLVE
    private val opened = mutableSetOf<String>()
    private val progressBar = JProgressBar(0, LESSONS.size).apply { foreground = blue }
    private val progressText = JLabel()
    private val lessonPick = JComboBox(LESSONS.map { "${it.track} • ${it.title}" }.toTypedArray())
    private val lessonText = JTextArea().apply {
        isEditable = false; lineWrap = true; wrapStyleWord = true
        font = font.deriveFont(19f); margin = Insets(16, 18, 16, 18)
    }
    private val lessonTry = PillButton("Try it", primary = true) {}

    fun build(): JComponent {
        val main = JPanel(BorderLayout(12, 12)).apply {
            background = Ink.Desk
            border = BorderFactory.createEmptyBorder(12, 12, 12, 12)
            add(JPanel(BorderLayout(0, 12)).apply {
                isOpaque = false
                add(welcome(), BorderLayout.NORTH)
                add(quickTopics(), BorderLayout.CENTER)
            }, BorderLayout.NORTH)
            centerPanel.add(solverCard(), "solve")
            centerPanel.add(lessonsCard(), "lessons")
            add(centerPanel, BorderLayout.CENTER)
            add(rightColumn(), BorderLayout.EAST)
        }
        val scroll = JScrollPane(WidthTracking(main)).apply {
            verticalScrollBarPolicy = JScrollPane.VERTICAL_SCROLLBAR_ALWAYS
            horizontalScrollBarPolicy = JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
            border = BorderFactory.createEmptyBorder()
            verticalScrollBar.unitIncrement = 28
            startAtTop(this)
        }
        updateProgress()
        solve()
        return JPanel(BorderLayout()).apply {
            add(sidebar(), BorderLayout.WEST)
            add(scroll, BorderLayout.CENTER)
        }
    }

    // ---- left: navigation, tip of the day, progress --------------------------------
    private fun sidebar(): JComponent {
        val side = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            background = Color.WHITE
            border = BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Ink.Rule), BorderFactory.createEmptyBorder(0, 0, 10, 0))
        }
        fun add(c: JComponent) { c.alignmentX = 0f; side.add(c) }
        add(JLabel("  MAIN NAVIGATION").apply {
            isOpaque = true; background = blue; foreground = Color.WHITE
            font = font.deriveFont(Font.BOLD); border = BorderFactory.createEmptyBorder(10, 8, 10, 8)
            maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height)
        })
        val items = listOf(
            "🏠  Tutor home" to { center.show(centerPanel, "solve") },
            "🎓  Lessons" to { center.show(centerPanel, "lessons") },
            "✎  Examples" to { center.show(centerPanel, "lessons"); showLesson() },
            "🏛  Practice (College Math)" to { openPage("College Math") },
            "📈  Graphing Tool" to { openGraph(listOf(graphExpr())) },
            "∑  Formula Reference" to { openPage("Formulas") },
            "📖  Reference sheets" to { openPage("Reference") },
            "⚙  Settings" to { openPage("Settings") },
        )
        for ((label, run) in items) {
            add(object : JButton(label) {
                override fun paintComponent(g: Graphics) {
                    if (model.isRollover) { val g2 = antialias(g); g2.color = Color(0xE8, 0xEE, 0xF6); g2.fillRoundRect(4, 1, width - 9, height - 3, 10, 10); g2.dispose() }
                    super.paintComponent(g)
                }
            }.apply {
                isFocusable = false; isContentAreaFilled = false; isBorderPainted = false; isRolloverEnabled = true
                horizontalAlignment = SwingConstants.LEFT
                foreground = Ink.Chalk
                border = BorderFactory.createEmptyBorder(9, 14, 9, 14)
                maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height)
                addActionListener { run() }
            })
        }
        side.add(Box.createVerticalStrut(14))
        val tips = TIPS.values.flatten()
        val tip = tips[LocalDateTime.now().dayOfYear % tips.size]
        add(boxed(JPanel(BorderLayout(0, 6)).apply {
            isOpaque = false
            add(JLabel("💡 Tip of the Day").apply { font = font.deriveFont(Font.BOLD); foreground = blue }, BorderLayout.NORTH)
            add(wrapText(tip, Ink.Chalk, 14f, Font.PLAIN), BorderLayout.CENTER)
        }, Color(0xE8, 0xF0, 0xFB)))
        side.add(Box.createVerticalStrut(10))
        add(boxed(JPanel(BorderLayout(0, 6)).apply {
            isOpaque = false
            add(JLabel("COURSE PROGRESS").apply { font = font.deriveFont(Font.BOLD) }, BorderLayout.NORTH)
            add(JPanel(BorderLayout(0, 4)).apply { isOpaque = false; add(progressText, BorderLayout.NORTH); add(progressBar, BorderLayout.CENTER) }, BorderLayout.CENTER)
            add(PillButton("View lessons", small = true) { center.show(centerPanel, "lessons") }, BorderLayout.SOUTH)
        }, Color.WHITE))
        side.add(Box.createVerticalGlue())
        return side.apply { preferredSize = Dimension(if (Screen.small) 200 else 240, 400) }
    }

    private fun boxed(c: JComponent, fill: Color) = object : JPanel(BorderLayout()) {
        init { isOpaque = false; border = BorderFactory.createEmptyBorder(12, 12, 12, 12); add(c); alignmentX = 0f }
        override fun paintComponent(g: Graphics) {
            val g2 = antialias(g)
            g2.color = fill; g2.fillRoundRect(6, 0, width - 13, height - 1, 14, 14)
            g2.color = Ink.Rule; g2.drawRoundRect(6, 0, width - 13, height - 1, 14, 14)
            g2.dispose()
        }
        override fun getMaximumSize() = Dimension(Int.MAX_VALUE, preferredSize.height)
    }

    private fun updateProgress() {
        progressBar.value = opened.size
        progressText.text = "Lessons opened: ${opened.size} of ${LESSONS.size}"
    }

    // ---- top: welcome and quick topics ---------------------------------------------
    private fun welcome() = JPanel(BorderLayout()).apply {
        isOpaque = false
        add(JPanel(GridLayout(2, 1)).apply {
            isOpaque = false
            add(JLabel("Welcome to the Fennarith Math Tutor").apply { font = font.deriveFont(Font.BOLD, if (Screen.small) 24f else 30f); foreground = navy })
            add(JLabel("Learn. Practice. Graph. Succeed — every problem with its reasoning.").apply { foreground = Ink.Muted })
        }, BorderLayout.CENTER)
        add(JPanel(GridLayout(2, 1)).apply {
            isOpaque = false
            add(JLabel(LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMMM d, yyyy"))).apply { horizontalAlignment = SwingConstants.RIGHT })
            add(JLabel("● Ready to learn").apply { foreground = Accent.Green; horizontalAlignment = SwingConstants.RIGHT })
        }, BorderLayout.EAST)
    }

    private fun quickTopics(): JComponent {
        data class Topic(val title: String, val sub: String, val example: String, val tint: Color, val soft: Color)
        val topics = listOf(
            Topic("Linear Equations", "ax + b = c", "3(x+4) = 2x+18", Accent.Blue, Accent.SoftBlue),
            Topic("Quadratic Equations", "ax² + bx + c = 0", "2x^2 - 5x - 3 = 0", Accent.Green, Accent.Mint),
            Topic("Functions & Graphs", "y = f(x)", "x^2 - 4x + 3", Accent.Purple, Accent.SoftPurple),
            Topic("Polynomials", "Factor · Expand", "x^3 - 6x^2 + 11x - 6 = 0", Accent.Orange, Accent.SoftOrange),
            Topic("Rational Expressions", "Simplify · Solve", "1/(x-1) + 1/(x+1) = 1", Accent.Green, Accent.Mint),
            Topic("Exponents & Logs", "Properties · Equations", "2^x = 32", Accent.Blue, Accent.SoftBlue),
            Topic("Inequalities", "Intervals", "x^2 - 4 < 0", Accent.Purple, Accent.SoftPurple),
            Topic("Calculus", "d/dx · ∫", "x^2*sin(x)", Accent.Red, Color(0xFD, 0xEC, 0xEA)),
        )
        val row = JPanel(GridLayout(if (Screen.small) 2 else 1, 0, 8, 8)).apply { isOpaque = false }
        for (t in topics) {
            row.add(object : JButton("<html><b>${t.title}</b><br><span style='color:#4A5750'>${t.sub}</span></html>") {
                override fun paintComponent(g: Graphics) {
                    val g2 = antialias(g)
                    g2.color = if (model.isRollover) t.soft.darker() else t.soft
                    g2.fillRoundRect(0, 0, width - 1, height - 1, 14, 14)
                    g2.color = t.tint; g2.drawRoundRect(0, 0, width - 1, height - 1, 14, 14)
                    g2.dispose()
                    super.paintComponent(g)
                }
            }.apply {
                isFocusable = false; isContentAreaFilled = false; isBorderPainted = false; isRolloverEnabled = true
                foreground = t.tint
                border = BorderFactory.createEmptyBorder(8, 10, 8, 10)
                toolTipText = "Try: ${t.example}"
                addActionListener { problem.text = t.example; center.show(centerPanel, "solve"); solve() }
            })
        }
        return DashCard(null, "QUICK TOPICS", null, navy, "📘").add(row)
    }

    // ---- center: the step-by-step solver --------------------------------------------
    private fun solverCard(): JComponent {
        val go = PillButton("▶  Solve", primary = true) { solve() }
        // Enter solves; Shift+Enter starts a new line.
        problem.inputMap.put(KeyStroke.getKeyStroke("ENTER"), "solve")
        problem.inputMap.put(KeyStroke.getKeyStroke("shift ENTER"), "insert-break")
        problem.actionMap.put("solve", object : AbstractAction() { override fun actionPerformed(e: java.awt.event.ActionEvent) = solve() })
        val multiple = PillButton("Show in Solve tab") { openSolve(problem.text) }.apply { toolTipText = "Open it on the Solve page, with copy to paper and Check my answer" }
        val actions = JPanel(FlowLayout(FlowLayout.LEADING, 6, 4)).apply {
            isOpaque = false
            add(PillButton("✔ Verify Solution", small = true) { verify() })
            add(PillButton("📈 Show Graph", small = true) { openGraph(listOf(graphExpr())) })

            add(PillButton("⬇ Save / Print", small = true) { save() })
            add(verdict)
        }
        val card = DashCard(null, "SOLVE YOUR PROBLEM STEP-BY-STEP", null, navy, "✏")
        card.add(JLabel("Enter your problem:"))
        card.add(withMathClipboard(problem, JScrollPane(problem).apply {
            verticalScrollBarPolicy = JScrollPane.VERTICAL_SCROLLBAR_ALWAYS
            horizontalScrollBarPolicy = JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
            maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height + 6)
        }))
        card.add(JPanel(FlowLayout(FlowLayout.LEADING, 6, 0)).apply {
            isOpaque = false; add(go); add(multiple)
            add(PillButton("Pop Out Math Keyboard ⧉", small = true) {
                LastInput.target = problem
                problem.requestFocusInWindow()
                KeypadHub.popOut()
            }.apply { toolTipText = "Open the floating math keyboard for the tutor problem" })
            maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height)
        })
        card.add(stepsPanel)
        card.add(JPanel(FlowLayout(FlowLayout.LEADING, 6, 2)).apply {
            isOpaque = false
            add(clearTextButton("Clear the steps and answer") {
                solveRequest++; lastWork = null; solvedInput = ""; verdict.text = " "
                stepsPanel.removeAll(); stepsPanel.revalidate(); stepsPanel.repaint()
            })
            maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height)
            alignmentX = 0f
        })
        card.add(actions)
        return card
    }

    private fun graphExpr(): String {
        val s = problem.text
        val sides = s.split("=")
        return if (sides.size == 2 && !Regex("[<>≤≥]").containsMatchIn(s)) "(${sides[0]}) - (${sides[1]})" else s.replace(Regex("[<>≤≥]=?.*$"), "")
    }

    fun solve() {
        val src = problem.text.trim()
        if (src.isEmpty()) return
        val request = ++solveRequest
        lastWork = null
        solvedInput = ""
        lastAction = actionsFor(src).first()
        val action = lastAction
        val mode = units()
        verdict.text = " "
        stepsPanel.removeAll()
        stepsPanel.add(JLabel("Working…"))
        stepsPanel.revalidate()
        worker({ runAction(action, src, mode) }) { w, err ->
            if (request != solveRequest || problem.text.trim() != src) return@worker
            lastWork = w
            solvedInput = src
            stepsPanel.removeAll()
            if (w == null) {
                stepsPanel.add(wrapText(err, Ink.Danger, 17f, Font.PLAIN))
            } else {
                w.lines.forEachIndexed { i, line -> stepsPanel.add(stepCard("Step ${i + 1}", line)); stepsPanel.add(Box.createVerticalStrut(6)) }
                stepsPanel.add(stepCard("Answer", w.result, answer = true))
                stepsPanel.add(answerButtons(owner) { src to w })
                AppState.setResult(w.result)
            }
            stepsPanel.revalidate(); stepsPanel.repaint()
            drawGraph()
        }
    }

    private fun stepCard(title: String, text: String, answer: Boolean = false): JComponent = object : JPanel(BorderLayout(0, 4)) {
        init {
            isOpaque = false
            alignmentX = 0f
            border = BorderFactory.createEmptyBorder(10, 14, 10, 14)
            add(JLabel(title + ":").apply { font = font.deriveFont(Font.BOLD); foreground = if (answer) Ink.Neon else navy }, BorderLayout.NORTH)
            add(wrapText(text, if (answer) Ink.Neon else Ink.Chalk, if (answer) 22f else 17f, if (answer) Font.BOLD else Font.PLAIN), BorderLayout.CENTER)
        }
        override fun getMaximumSize() = Dimension(Int.MAX_VALUE, preferredSize.height)
        override fun paintComponent(g: Graphics) {
            val g2 = antialias(g)
            g2.color = if (answer) Accent.Mint else Color.WHITE
            g2.fillRoundRect(0, 0, width - 1, height - 1, 14, 14)
            g2.color = Ink.Rule; g2.drawRoundRect(0, 0, width - 1, height - 1, 14, 14)
            g2.dispose()
        }
    }

    /** Verify: put each solution back into the equation and check both sides agree. */
    private fun verify() {
        val w = lastWork?.takeIf { problem.text.trim() == solvedInput } ?: run {
            JOptionPane.showMessageDialog(owner(), "Solve the current problem first.")
            return
        }
        val sides = problem.text.split("=")
        if (lastAction != Action.SOLVE || sides.size != 2) {
            verdict.text = "Verify works on equations; for other problems use Check my answer on the Solve page."
            verdict.foreground = Ink.Muted
            return
        }
        val roots = w.result.split(Regex("\\s+or\\s+")).mapNotNull { (tryEval(cleanMath(it.substringAfterLast("="))) as? EvalResult.Ok)?.value }
        if (roots.isEmpty()) { verdict.text = "No real solutions to check."; verdict.foreground = Ink.Muted; return }
        val f = compileFn("(${sides[0]}) - (${sides[1]})", units())
        val ok = roots.all { r -> try { abs(f(r)) < 1e-6 * maxOf(1.0, abs(r)) } catch (e: MathError) { false } }
        verdict.text = if (ok) "✔ Solution verified! Every answer makes both sides equal." else "✘ A value does not check out."
        verdict.foreground = if (ok) Accent.Green else Ink.Danger
    }

    private fun save() {
        val w = lastWork?.takeIf { problem.text.trim() == solvedInput } ?: run {
            JOptionPane.showMessageDialog(owner(), "Solve the current problem first.")
            return
        }
        try {
            val file = Homework.export(listOf(Triple("Math Tutor", problem.text, w)))
            try { java.awt.Desktop.getDesktop().open(file) } catch (e: Exception) { }
            JOptionPane.showMessageDialog(owner(), "Saved to:\n${file.absolutePath}\n\nIt opens in your browser: press Ctrl+P to print or save as PDF.")
        } catch (e: Exception) {
            JOptionPane.showMessageDialog(owner(), "Couldn't save: ${e.message}")
        }
    }

    // ---- lessons -------------------------------------------------------------------
    private fun lessonsCard(): JComponent {
        lessonPick.addActionListener { showLesson() }
        lessonTry.addActionListener {
            val lesson = LESSONS[lessonPick.selectedIndex]
            lesson.tryGraph?.let { openGraph(listOf(it)) } ?: lesson.tryInput?.let { problem.text = it; center.show(centerPanel, "solve"); solve() }
        }
        showLesson()
        val card = DashCard(null, "LESSONS", "Read a lesson, then try its example", navy, "🎓")
        card.add(JPanel(BorderLayout(8, 0)).apply { isOpaque = false; add(lessonPick, BorderLayout.CENTER); add(lessonTry, BorderLayout.EAST); maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height) })
        card.add(JScrollPane(lessonText).apply {
            verticalScrollBarPolicy = JScrollPane.VERTICAL_SCROLLBAR_ALWAYS
            preferredSize = Dimension(400, 320)
        })
        card.add(PillButton("◀ Back to the solver", small = true) { center.show(centerPanel, "solve") })
        return card
    }

    private fun showLesson() {
        val lesson = LESSONS[lessonPick.selectedIndex]
        lessonText.text = (listOf(lesson.title) + lesson.body).joinToString("\n\n")
        lessonText.caretPosition = 0
        lessonTry.text = lesson.tryLabel
        lessonTry.isEnabled = lesson.tryInput != null || lesson.tryGraph != null
        opened += lesson.id
        updateProgress()
    }

    // ---- right: graph, formulas, help ------------------------------------------------
    private fun rightColumn(): JComponent {
        val col = JPanel().apply { isOpaque = false; layout = BoxLayout(this, BoxLayout.Y_AXIS) }
        val graphCard = DashCard(null, "GRAPHING TOOL", null, navy, "📈")
        (graphCard.getComponent(0) as JPanel).add(PillButton("Launch", small = true) { openGraph(listOf(graphExpr())) }, BorderLayout.EAST)
        graphCard.add(graph).add(graphNote)
        val formulas = DashCard(null, "FORMULA REFERENCE", null, navy, "∑")
        (formulas.getComponent(0) as JPanel).add(LinkButton("View All") { openPage("Formulas") }, BorderLayout.EAST)
        listOf(
            "Quadratic formula" to "x = (−b ± √(b² − 4ac)) / 2a",
            "Difference of squares" to "a² − b² = (a − b)(a + b)",
            "Sum of cubes" to "a³ + b³ = (a + b)(a² − ab + b²)",
            "Log of a product" to "log(xy) = log x + log y",
        ).forEach { (n, f) ->
            formulas.add(JPanel(BorderLayout()).apply {
                isOpaque = false
                border = BorderFactory.createCompoundBorder(RoundBorder(Ink.Rule, 1, 10), BorderFactory.createEmptyBorder(4, 8, 4, 8))
                add(JLabel(n).apply { foreground = Ink.Muted; font = font.deriveFont(font.size2D * 0.85f) }, BorderLayout.NORTH)
                add(MathLabel(f).apply { font = Font("Serif", Font.PLAIN, 16) }, BorderLayout.CENTER)
                maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height)
            })
        }
        val help = DashCard(null, "NEED HELP?", null, navy, "🛟")
        fun helpRow(title: String, sub: String, run: () -> Unit) = PillButton("<html><b>$title</b><br><span style='color:#4A5750'>$sub</span></html>", small = true, onClick = run).apply {
            horizontalAlignment = SwingConstants.LEFT; maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height)
        }
        help.add(helpRow("🎓 Read a lesson", "Short explanations with examples") { center.show(centerPanel, "lessons") })
        help.add(helpRow("✍ Copy to paper", "Big step-by-step view") { lastWork?.takeIf { problem.text.trim() == solvedInput }?.let { showStepByStep(owner(), "Steps", solvedInput, it) } ?: JOptionPane.showMessageDialog(owner(), "Solve the current problem first.") })
        help.add(helpRow("⌨ How do I type this?", "Typing examples") { JOptionPane.showMessageDialog(owner(), TYPING_HELP, "How to type a problem", JOptionPane.INFORMATION_MESSAGE) })
        for (c in listOf(graphCard, formulas, help)) { c.alignmentX = 0f; col.add(c); col.add(Box.createVerticalStrut(10)) }
        return col.apply { preferredSize = Dimension(if (Screen.small) 290 else 340, preferredSize.height) }
    }

    private fun drawGraph() {
        val expr = graphExpr()
        try {
            val window = autoWindow(expr, angle = units()).takeIf { it.width.isFinite() && it.width > 0 && it.height > 0 } ?: Window.STANDARD
            graph.window = window
            graph.curves = listOf(sampleCurve(expr, window, units()))
            graphNote.text = "y = ${problem.text.substringBefore("=").trim()}".take(40)
        } catch (e: MathError) {
            graph.curves = emptyList()
            graphNote.text = "Nothing to graph for this problem."
        }
        graph.repaint()
    }
}
