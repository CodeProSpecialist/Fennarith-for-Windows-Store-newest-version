package com.fennarith.desktop

import com.fennarith.solver.engine.*
import com.fennarith.solver.engine.Action
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import java.awt.GraphicsEnvironment
import java.awt.Insets
import java.awt.RenderingHints
import java.awt.event.ActionEvent
import java.awt.event.InputEvent
import java.awt.event.KeyEvent
import java.util.concurrent.ExecutionException
import javax.swing.*
import kotlin.math.pow

fun main() {
    SwingUtilities.invokeLater {
        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName())
        scaleFonts(if (Screen.small) 1.2f else 1.4f)
        Desktop().show()
    }
}

private class Desktop {
    private val frame = JFrame("Fennarith Algebra Solver Pro")
    private val tabs = JTabbedPane()
    private val source = JTextArea("2x + 3 = 11", if (Screen.small) 2 else 3, 40).apply {
        font = font.deriveFont(if (Screen.small) 21f else 24f)
        margin = Insets(12, 14, 12, 14)
        lineWrap = true
        wrapStyleWord = true
        toolTipText = "Type an expression or equation. Use the keypad below for π, √, sin and other symbols."
    }
    private val action = JComboBox(Action.entries.toTypedArray())
    private val graphAngle = JComboBox(arrayOf("Radians", "Degrees"))
    private val angle = JComboBox(arrayOf("Radians", "Degrees"))
    private val units get() = if (angle.selectedIndex == 1) Angle.DEG else Angle.RAD
    private val graphInput = JTextField("x^2 - 4", 36).apply {
        font = font.deriveFont(22f)
        margin = Insets(8, 10, 8, 10)
    }
    private val graph = PlotPanel()
    private val graphStatus = JLabel(" ")
    private var graphEntries = emptyList<String>()
    private var plottedAngle = Angle.RAD
    private var fittedWindow = Window.STANDARD
    private val deskOutput = outputArea()
    private val toolOutput = outputArea()
    private var lastPlot: Plots? = null

    fun show() {
        javaClass.getResource("/fennarith.png")?.let { frame.iconImage = ImageIcon(it).image }
        frame.defaultCloseOperation = JFrame.EXIT_ON_CLOSE
        val usable = GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
        frame.minimumSize = Dimension(minOf(720, usable.width), minOf(500, usable.height))
        // Fill most of the screen: 95% on small displays such as 1024 × 768, capped on large ones.
        frame.size = Dimension(minOf(1440, (usable.width * 0.96).toInt()), minOf(1000, (usable.height * 0.96).toInt()))
        frame.setLocation(usable.x + (usable.width - frame.width) / 2,
            usable.y + (usable.height - frame.height) / 2)
        tabs.font = tabs.font.deriveFont(Font.BOLD, tabs.font.size2D * 1.1f)
        tabs.addTab("  Solve  ", desk())
        tabs.addTab("  Tools  ", tools())
        tabs.addTab("  Graph  ", graphTab())
        tabs.addTab("  Math Tutor  ", tutor())
        tabs.addTab("  College Math  ", collegeMath())
        frame.contentPane.add(tabs)
        LastInput.target = source
        frame.isVisible = true
        source.requestFocusInWindow()
    }

    private fun collegeMath(): JPanel {
        val courses = JComboBox(COLLEGE_COURSES.map { it.name }.toTypedArray())
        val number = JSpinner(SpinnerNumberModel(1, 1, COLLEGE_PROBLEMS_PER_COURSE, 1))
        val prompt = outputArea()
        val solution = outputArea()
        val solve = primaryButton("Show solution")
        (number.editor as? JSpinner.DefaultEditor)?.textField?.columns = 4
        fun selected() = COLLEGE_COURSES[courses.selectedIndex].problem(number.value as Int)
        fun refresh() {
            val course = COLLEGE_COURSES[courses.selectedIndex]
            prompt.text = "${course.family}\n\n${selected().prompt}"
            prompt.caretPosition = 0
            solution.text = ""
        }
        courses.addActionListener { refresh() }
        number.addChangeListener { refresh() }
        solve.addActionListener {
            val problem = selected()
            courses.isEnabled = false
            number.isEnabled = false
            compute(solve, solution, problem.solve, onDone = {
                courses.isEnabled = true
                number.isEnabled = true
            })
        }
        refresh()
        val content = JSplitPane(JSplitPane.VERTICAL_SPLIT, JScrollPane(prompt), JScrollPane(solution)).apply {
            resizeWeight = 0.35
        }
        return page(
            row(JLabel("Course").apply { labelFor = courses }, courses,
                JLabel("Problem (1–$COLLEGE_PROBLEMS_PER_COURSE)").apply { labelFor = number }, number, solve),
            content,
        )
    }

    private fun desk(): JPanel {
        action.selectedItem = Action.SOLVE
        action.renderer = object : DefaultListCellRenderer() {
            override fun getListCellRendererComponent(
                list: JList<*>?, value: Any?, index: Int, selected: Boolean, focused: Boolean,
            ): java.awt.Component {
                val label = when (value) {
                    Action.EVALUATE -> "Evaluate"
                    Action.INEQUALITY -> "Inequality"
                    is Action -> value.label
                    else -> ""
                }
                return super.getListCellRendererComponent(list, label, index, selected, focused)
            }
        }
        val run = primaryButton("Calculate")
        val plot = bigButton("Graph result").apply { isEnabled = false }
        val clear = bigButton("Clear").apply {
            addActionListener { source.text = ""; deskOutput.text = ""; source.requestFocusInWindow() }
        }
        val calculate = {
            val expression = source.text
            val selected = action.selectedItem as Action
            val mode = units
            if (run.isEnabled) {
                plot.isEnabled = false
                compute(run, deskOutput, { runAction(selected, expression, mode) }, onResult = { work ->
                    lastPlot = work.plots
                    plot.isEnabled = lastPlot != null
                })
            }
        }
        run.addActionListener { calculate() }
        val shortcut = KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.CTRL_DOWN_MASK)
        source.inputMap.put(shortcut, "calculate")
        source.actionMap.put("calculate", object : AbstractAction() {
            override fun actionPerformed(event: ActionEvent) = calculate()
        })
        plot.addActionListener {
            lastPlot?.let { showGraph(it.exprs, it.variable) }
        }
        run.toolTipText = "Calculate (Ctrl+Enter)"
        val editor = JScrollPane(source).apply {
            preferredSize = Dimension(900, if (Screen.small) 84 else 130)
            minimumSize = Dimension(300, 90)
        }
        deskOutput.accessibleContext.accessibleName = "Worked solution"
        val solution = titled(JScrollPane(deskOutput), "Worked solution")
        val top = JPanel(BorderLayout(0, 8)).apply {
            add(JPanel(BorderLayout(0, 4)).apply {
                add(heading("Type an expression or equation").apply { labelFor = source }, BorderLayout.NORTH)
                add(editor, BorderLayout.CENTER)
            }, BorderLayout.NORTH)
            add(row(JLabel("Action:"), action, JLabel("Angles:"), angle, run, plot, clear), BorderLayout.CENTER)
            add(Keypad(compact = Screen.small), BorderLayout.SOUTH)
        }
        val panes = JSplitPane(JSplitPane.VERTICAL_SPLIT, top, solution).apply {
            resizeWeight = 0.0
            isContinuousLayout = true
        }
        return page(heading("Ctrl+Enter calculates. Click the keypad to insert symbols that are not on your keyboard.", small = true), panes)
    }

    private fun tools(): JPanel {
        val selection = JComboBox(TOOLS.map { "${it.group} • ${it.name}" }.toTypedArray())
        val form = JPanel(GridBagLayout())
        val fields = mutableListOf<javax.swing.text.JTextComponent>()
        val choices = JComboBox<String>()
        val run = primaryButton("Calculate")
        val description = heading("")
        val left = JPanel(BorderLayout()).apply {
            add(row(selection), BorderLayout.NORTH)
            add(JScrollPane(form), BorderLayout.CENTER)
            add(row(choices, run), BorderLayout.SOUTH)
        }

        fun update() {
            val tool = TOOLS[selection.selectedIndex]
            description.text = tool.blurb
            form.removeAll()
            fields.clear()
            tool.fields.forEachIndexed { index, field ->
                val input = if (field.multiline) JTextArea(field.initial, 6, 22) else JTextField(field.initial, 22)
                input.font = input.font.deriveFont(20f)
                input.margin = Insets(6, 8, 6, 8)
                val component = if (field.multiline) JScrollPane(input) else input
                form.add(JLabel(field.label).apply { labelFor = input }, constraints(0, index))
                form.add(component, constraints(1, index).apply { fill = GridBagConstraints.HORIZONTAL; weightx = 1.0 })
                fields += input
            }
            form.add(JPanel(), constraints(0, tool.fields.size).apply { weighty = 1.0 })
            choices.model = DefaultComboBoxModel(tool.choices.toTypedArray())
            choices.isVisible = tool.choices.isNotEmpty()
            toolOutput.text = ""
            form.revalidate()
            form.repaint()
        }
        selection.addActionListener { update() }
        run.addActionListener {
            val tool = TOOLS[selection.selectedIndex]
            val inputs = fields.map { it.text }
            val choice = choices.selectedItem as? String ?: ""
            selection.isEnabled = false
            compute(run, toolOutput, { tool.compute(inputs, choice) }, onDone = { selection.isEnabled = true })
        }
        update()
        return page(
            row(description),
            JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, titled(JScrollPane(toolOutput), "Result")).apply {
                resizeWeight = 0.5
                // Start with an even split; the keypad would otherwise push the result pane narrow.
                addComponentListener(object : java.awt.event.ComponentAdapter() {
                    var done = false
                    override fun componentResized(e: java.awt.event.ComponentEvent) {
                        if (!done && width > 0) { done = true; setDividerLocation(0.5) }
                    }
                })
            },
            Keypad(compact = true),
        )
    }

    private fun graphTab(): JPanel {
        val plot = primaryButton("Plot")
        val draw = {
            val mode = if (graphAngle.selectedIndex == 1) Angle.DEG else Angle.RAD
            drawGraph(graphInput.text.split(';'), mode)
        }
        plot.addActionListener { draw() }
        graphInput.addActionListener { draw() }
        graphAngle.addActionListener { draw() }
        val zoomIn = bigButton("Zoom In").apply { addActionListener { zoomGraph(0.8) } }
        val zoomOut = bigButton("Zoom Out").apply { addActionListener { zoomGraph(1.25) } }
        val reset = bigButton("Reset Zoom").apply { addActionListener { renderGraph(fittedWindow) } }
        graph.addMouseWheelListener { event ->
            val x = event.x.toDouble() / (graph.width - 1).coerceAtLeast(1)
            val y = 1 - event.y.toDouble() / (graph.height - 1).coerceAtLeast(1)
            zoomGraph(1.25.pow(event.preciseWheelRotation.coerceIn(-10.0, 10.0)), x, y)
        }
        draw()
        return page(
            JPanel(BorderLayout()).apply {
                add(row(JLabel("Functions of x, separated by ;").apply { labelFor = graphInput },
                    graphInput, graphAngle), BorderLayout.NORTH)
                add(JPanel(BorderLayout()).apply {
                    add(row(plot, zoomIn, zoomOut, reset), BorderLayout.NORTH)
                    add(Keypad(compact = true), BorderLayout.CENTER)
                }, BorderLayout.SOUTH)
            },
            graph, graphStatus,
        )
    }

    private fun showGraph(expressions: List<String>, variable: String = "x") {
        tabs.selectedIndex = 2
        graphInput.text = expressions.joinToString("; ") {
            if (variable == "x") it else it.replace(Regex("\\b${Regex.escape(variable)}\\b"), "x")
        }
        graphAngle.selectedIndex = angle.selectedIndex
        drawGraph(graphInput.text.split(';'), units)
    }

    private fun drawGraph(expressions: List<String>, mode: Angle) {
        graphEntries = expressions.map(String::trim).filter(String::isNotEmpty).take(4)
        plottedAngle = mode
        val window = graphEntries.firstOrNull()?.let { autoWindow(it, angle = mode) }
        fittedWindow = window?.takeIf { it.hasUsableBounds() } ?: Window.STANDARD
        renderGraph(fittedWindow)
    }

    private fun zoomGraph(factor: Double, xFraction: Double = 0.5, yFraction: Double = 0.5) {
        val window = graph.window
        // Zoom about the point under the pointer. Its screen coordinates stay fixed.
        val zoomed = window.zoom(factor).pan(
            (xFraction - 0.5) * window.width * (1 - factor),
            (yFraction - 0.5) * window.height * (1 - factor),
        )
        if (zoomed.hasUsableBounds() && zoomed.width / fittedWindow.width in 1e-6..1e6) {
            renderGraph(zoomed)
        }
    }

    private fun renderGraph(window: Window) {
        val curves = graphEntries.map { expression ->
            try {
                val extraVariables = varsOf(parse(expression)) - "x"
                if (extraVariables.isEmpty()) sampleCurve(expression, window, plottedAngle)
                else Curve(expression, emptyList(), "Plot a function of x. Unknown variable: ${extraVariables.joinToString()}.")
            } catch (error: MathError) {
                Curve(expression, emptyList(), error.message ?: "Check the function syntax.")
            }
        }
        graph.window = window
        graph.curves = curves
        graph.repaint()
        graphStatus.text = curves.mapNotNull { it.error }.firstOrNull()
            ?: "x from ${prettyNum(window.xMin)} to ${prettyNum(window.xMax)}   ·   y from ${prettyNum(window.yMin)} to ${prettyNum(window.yMax)}"
    }

    private fun tutor(): JPanel {
        val selection = JComboBox(LESSONS.map { "${it.track} • ${it.title}" }.toTypedArray())
        val lessonText = outputArea()
        val example = primaryButton("")
        fun update() {
            val lesson = LESSONS[selection.selectedIndex]
            lessonText.text = (listOf(lesson.title) + lesson.body).joinToString("\n\n")
            lessonText.caretPosition = 0
            example.text = lesson.tryLabel
            example.isEnabled = lesson.tryInput != null || lesson.tryGraph != null
        }
        selection.addActionListener { update() }
        example.addActionListener {
            val lesson = LESSONS[selection.selectedIndex]
            lesson.tryGraph?.let { showGraph(listOf(it)) } ?: lesson.tryInput?.let {
                tabs.selectedIndex = 0
                source.text = it
                action.selectedItem = actionsFor(it).first()
                source.requestFocusInWindow()
            }
        }
        update()
        lessonText.font = lessonText.font.deriveFont(20f)
        return page(
            JPanel(BorderLayout(0, 6)).apply {
                add(heading("Math Tutor — pick a lesson, read it, then try the example"), BorderLayout.NORTH)
                add(row(JLabel("Lesson:"), selection, example), BorderLayout.CENTER)
            },
            JScrollPane(lessonText),
        )
    }
}

private fun compute(
    button: JButton,
    output: JTextArea,
    operation: () -> Work,
    onResult: (Work) -> Unit = {},
    onDone: () -> Unit = {},
) {
    if (!button.isEnabled) return
    button.isEnabled = false
    output.text = "Calculating…"
    object : SwingWorker<Work, Unit>() {
        override fun doInBackground() = operation()
        override fun done() {
            try {
                val work = get()
                output.text = (listOf(work.title, work.result) + work.lines).joinToString("\n\n")
                onResult(work)
            } catch (failure: ExecutionException) {
                output.text = (failure.cause as? MathError)?.message ?: "The calculation could not be completed."
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                output.text = "The calculation was interrupted."
            } finally {
                output.caretPosition = 0
                button.isEnabled = true
                onDone()
            }
        }
    }.execute()
}

private fun Window.hasUsableBounds() =
    width.isFinite() && height.isFinite() && width > 0 && height > 0

private fun outputArea() = JTextArea().apply {
    isEditable = false
    lineWrap = true
    wrapStyleWord = true
    font = font.deriveFont(19f)
    margin = Insets(16, 18, 16, 18)
}

/** Screen size class: 1024 × 768 and similar get a tighter layout. */
private object Screen {
    val small: Boolean = try {
        GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds.height < 900
    } catch (e: Exception) { false }
}

/** Enlarges every default font so the whole window is easy to read. */
private fun scaleFonts(factor: Float) {
    val defaults = UIManager.getLookAndFeelDefaults()
    for (key in defaults.keys.toList()) {
        val value = defaults[key]
        if (value is java.awt.Font) {
            UIManager.put(key, javax.swing.plaf.FontUIResource(value.deriveFont(maxOf(value.size2D * factor, 15f))))
        }
    }
}

private fun bigButton(text: String) = JButton(text).apply {
    margin = Insets(8, 16, 8, 16)
}

private fun primaryButton(text: String) = bigButton(text).apply {
    font = font.deriveFont(Font.BOLD)
}

private fun heading(text: String, small: Boolean = false) = JLabel(text).apply {
    font = if (small) font.deriveFont(Font.ITALIC) else font.deriveFont(Font.BOLD, font.size2D * 1.1f)
}

private fun titled(component: JComponent, title: String) = component.apply {
    border = BorderFactory.createTitledBorder(title)
}

/** The text box the user last typed in, so keypad buttons know where to insert. */
private object LastInput {
    var target: javax.swing.text.JTextComponent? = null

    init {
        java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().addPropertyChangeListener("permanentFocusOwner") { e ->
            val c = e.newValue as? javax.swing.text.JTextComponent
            if (c != null && c.isEditable) target = c
        }
    }
}

/**
 * Clickable buttons for math that a computer keyboard lacks: π, √, powers,
 * trig and logs. Functions wrap any selected text and leave the caret
 * inside the parentheses. Buttons never take focus, so typing continues.
 */
private class Keypad(compact: Boolean = false) : JPanel(GridBagLayout()) {
    private val compactKeys = compact
    private data class Key(val label: String, val insert: String, val back: Int = 0, val tip: String)

    private val groups = listOf(
        "Symbols" to listOf(
            Key("π", "pi", tip = "pi"), Key("e", "e", tip = "Euler's number"), Key("∞", "inf", tip = "infinity, for limits and integrals"),
            Key("θ", "theta", tip = "theta"), Key("( )", "()", 1, "parentheses"), Key(";", "; ", tip = "separate several graphs"),
        ),
        "Powers & roots" to listOf(
            Key("x²", "^2", tip = "square"), Key("x³", "^3", tip = "cube"), Key("xʸ", "^", tip = "power"),
            Key("x⁻¹", "^(-1)", tip = "reciprocal"), Key("√", "sqrt()", 1, "square root"), Key("∛", "cbrt()", 1, "cube root"),
            Key("|x|", "abs()", 1, "absolute value"), Key("n!", "!", tip = "factorial"),
        ),
        "Trig" to listOf(
            Key("sin", "sin()", 1, "sine"), Key("cos", "cos()", 1, "cosine"), Key("tan", "tan()", 1, "tangent"),
            Key("sec", "sec()", 1, "secant"), Key("csc", "csc()", 1, "cosecant"), Key("cot", "cot()", 1, "cotangent"),
            Key("sin⁻¹", "asin()", 1, "inverse sine"), Key("cos⁻¹", "acos()", 1, "inverse cosine"), Key("tan⁻¹", "atan()", 1, "inverse tangent"),
        ),
        "Logs & exp" to listOf(
            Key("ln", "ln()", 1, "natural log"), Key("log", "log()", 1, "log base 10"), Key("logₐ", "log(, )", 3, "log with a base: log(x, base)"),
            Key("eˣ", "exp()", 1, "e to a power"), Key("sinh", "sinh()", 1, "hyperbolic sine"), Key("cosh", "cosh()", 1, "hyperbolic cosine"),
        ),
    )

    init {
        border = BorderFactory.createTitledBorder("Math keypad")
        val keyFont = font.deriveFont(Font.BOLD, if (compact) 17f else 20f)
        var y = 0
        for ((name, keys) in groups) {
            add(JLabel(name), GridBagConstraints().apply { gridx = 0; gridy = y; anchor = GridBagConstraints.WEST; insets = if (compact) Insets(1, 6, 1, 10) else Insets(3, 6, 3, 10) })
            val line = JPanel(java.awt.GridLayout(1, 0, 6, 0))
            for (k in keys) line.add(keyButton(k.label, k.tip, keyFont) { insert(k.insert, k.back) })
            if (name == "Symbols") {
                line.add(keyButton("◀", "move cursor left", keyFont) { move(-1) })
                line.add(keyButton("▶", "move cursor right", keyFont) { move(1) })
                line.add(keyButton("⌫", "delete the character before the cursor", keyFont) { backspace() })
            }
            add(line, GridBagConstraints().apply {
                gridx = 1; gridy = y; weightx = 1.0; fill = GridBagConstraints.HORIZONTAL; insets = if (compact) Insets(1, 0, 1, 6) else Insets(3, 0, 3, 6)
            })
            y++
        }
    }

    private fun keyButton(label: String, tip: String, keyFont: java.awt.Font, onClick: () -> Unit) = JButton(label).apply {
        font = keyFont
        isFocusable = false
        toolTipText = tip
        margin = if (compactKeys) Insets(2, 3, 2, 3) else Insets(6, 4, 6, 4)
        accessibleContext.accessibleName = tip
        addActionListener { onClick() }
    }

    private fun target(): javax.swing.text.JTextComponent? = LastInput.target?.takeIf { it.isShowing && it.isEditable }

    private fun insert(text: String, back: Int) {
        val t = target() ?: return
        val selected = t.selectedText
        if (back > 0 && !selected.isNullOrEmpty()) {
            // Wrap the selection: sqrt() around "x+1" gives sqrt(x+1).
            val open = text.substring(0, text.length - back)
            t.replaceSelection(open + selected + text.substring(text.length - back))
        } else {
            t.replaceSelection(text)
            t.caretPosition = (t.caretPosition - back).coerceAtLeast(0)
        }
        t.requestFocusInWindow()
    }

    private fun move(delta: Int) {
        val t = target() ?: return
        t.caretPosition = (t.caretPosition + delta).coerceIn(0, t.document.length)
        t.requestFocusInWindow()
    }

    private fun backspace() {
        val t = target() ?: return
        if (!t.selectedText.isNullOrEmpty()) t.replaceSelection("")
        else if (t.caretPosition > 0) t.document.remove(t.caretPosition - 1, 1)
        t.requestFocusInWindow()
    }
}

private fun row(vararg items: JComponent) = JPanel(FlowLayout(FlowLayout.LEADING)).apply {
    items.forEach { add(it) }
}

private fun page(top: JComponent, center: JComponent, bottom: JComponent? = null) = JPanel(BorderLayout()).apply {
    border = BorderFactory.createEmptyBorder(12, 12, 12, 12)
    add(top, BorderLayout.NORTH)
    add(center, BorderLayout.CENTER)
    bottom?.let { add(it, BorderLayout.SOUTH) }
}

private fun constraints(x: Int, y: Int) = GridBagConstraints().apply {
    gridx = x
    gridy = y
    anchor = GridBagConstraints.NORTHWEST
    insets = Insets(5, 7, 5, 7)
}

private class PlotPanel : JPanel() {
    var window = Window.STANDARD
    var curves: List<Curve> = emptyList()
    private val palette = listOf(Color(21, 91, 166), Color(170, 57, 38), Color(26, 120, 71), Color(112, 53, 150))

    init { background = Color.WHITE }

    override fun paintComponent(graphics: Graphics) {
        super.paintComponent(graphics)
        val canvas = graphics.create() as Graphics2D
        try {
            canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            fun px(x: Double) = ((x - window.xMin) / window.width * (width - 1)).toInt()
            fun py(y: Double) = ((window.yMax - y) / window.height * (height - 1)).toInt()
            canvas.color = Color(137, 146, 154)
            if (0.0 in window.xMin..window.xMax) canvas.drawLine(px(0.0), 0, px(0.0), height)
            if (0.0 in window.yMin..window.yMax) canvas.drawLine(0, py(0.0), width, py(0.0))
            curves.forEachIndexed { index, curve ->
                canvas.color = palette[index]
                for (run in curve.runs) {
                    for ((a, b) in run.points.zipWithNext()) {
                        canvas.drawLine(px(a.first), py(a.second), px(b.first), py(b.second))
                    }
                }
                canvas.drawString(curve.expr, 12, 19 + 18 * index)
            }
        } finally {
            canvas.dispose()
        }
    }
}
