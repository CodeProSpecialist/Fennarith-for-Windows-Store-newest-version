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
    private var deskCalculate: () -> Unit = {}
    private var toolsRun: JButton? = null
    private var graphPlot: JButton? = null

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
        KeypadHub.owner = frame
        KeypadHub.calculate = {
            when (tabs.selectedIndex) {
                0 -> deskCalculate()
                1 -> toolsRun?.doClick()
                2 -> graphPlot?.doClick()
            }
        }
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
            // "Solve" needs an equation or inequality; otherwise pick the action that fits what was typed.
            if (action.selectedItem == Action.SOLVE && !Regex("[=<>≤≥]").containsMatchIn(expression) && expression.isNotBlank()) {
                action.selectedItem = actionsFor(expression).first()
            }
            val selected = action.selectedItem as Action
            val mode = units
            if (run.isEnabled) {
                plot.isEnabled = false
                compute(run, deskOutput, { runAction(selected, expression, mode) }, onResult = { work ->
                    if (selected == Action.EVALUATE) KeypadHub.answer = work.result.substringAfterLast("≈").trim()
                    lastPlot = work.plots
                    plot.isEnabled = lastPlot != null
                })
            }
        }
        run.addActionListener { calculate() }
        deskCalculate = calculate
        KeypadHub.setAction = { a ->
            tabs.selectedIndex = 0
            action.selectedItem = a
            calculate()
        }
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
        toolsRun = run
        KeypadHub.openTool = { id ->
            val index = TOOLS.indexOfFirst { it.id == id }
            if (index >= 0) {
                val typed = source.text.trim()
                selection.selectedIndex = index
                // Carry the expression from the Solve tab into the tool's first box.
                if (typed.isNotEmpty() && !typed.contains("=") && fields.isNotEmpty()) fields[0].text = typed
                tabs.selectedIndex = 1
                fields.firstOrNull()?.requestFocusInWindow()
            }
        }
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
        graphPlot = plot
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

/** Hooks the keypad uses to reach the rest of the window. */
private object KeypadHub {
    var owner: JFrame? = null
    var calculate: () -> Unit = {}
    var setAction: (Action) -> Unit = {}
    var openTool: (String) -> Unit = {}
    var answer: String? = null
    val docked = mutableListOf<Keypad>()
    var floating: JDialog? = null

    /** Shows the keypad in its own always-on-top window and hides the docked copies to free space. */
    fun popOut() {
        floating?.let { it.toFront(); return }
        val pad = Keypad(compact = false, floating = true)
        val dialog = JDialog(owner, "Fennarith Math Keyboard", false).apply {
            // The keyboard window never takes focus, so keys type into the main window.
            focusableWindowState = false
            isAlwaysOnTop = true
            defaultCloseOperation = WindowConstants.DISPOSE_ON_CLOSE
            contentPane.add(pad)
            pack()
            val o = owner
            if (o != null) setLocation(o.x + o.width - width - 20, o.y + o.height - height - 20)
            addWindowListener(object : java.awt.event.WindowAdapter() {
                override fun windowClosed(e: java.awt.event.WindowEvent) = dockBack()
            })
        }
        floating = dialog
        docked.forEach { it.isVisible = false; relayout(it) }
        dialog.isVisible = true
    }

    fun dockBack() {
        floating?.let { val d = it; floating = null; if (d.isDisplayable) d.dispose() }
        docked.forEach { it.isVisible = true; relayout(it) }
    }

    /** Lets the worked-solution pane take, or give back, the keyboard's space. */
    private fun relayout(pad: Keypad) {
        pad.parent?.revalidate()
        (SwingUtilities.getAncestorOfClass(JSplitPane::class.java, pad) as? JSplitPane)?.let { split ->
            SwingUtilities.invokeLater { split.resetToPreferredSizes() }
        }
    }
}

/**
 * A full scientific calculator keypad, in four pages: Basic, Scientific,
 * Calculus and Constants & units. Keys type into the box last clicked,
 * functions wrap any selected text and leave the caret inside the
 * parentheses, and keys never take focus, so typing continues.
 */
private class Keypad(compact: Boolean = false, floating: Boolean = false) : JPanel(BorderLayout()) {
    private sealed interface K { val label: String; val tip: String }
    private data class Ins(override val label: String, val text: String, val back: Int = 0, override val tip: String) : K
    private data class Do(override val label: String, override val tip: String, val run: (Keypad) -> Unit) : K

    private companion object {
        fun f(label: String, name: String, tip: String) = Ins(label, "$name()", 1, tip)
        fun c(label: String, value: String, tip: String) = Ins(label, "($value)", 0, tip)

        val BASIC: List<List<K>> = listOf(
            listOf(Ins("7", "7", tip = "7"), Ins("8", "8", tip = "8"), Ins("9", "9", tip = "9"), Ins("÷", "/", tip = "divide"),
                Ins("(", "(", tip = "open parenthesis"), Ins(")", ")", tip = "close parenthesis"),
                Do("◀", "move cursor left") { it.move(-1) }, Do("▶", "move cursor right") { it.move(1) },
                Do("⌫", "delete the character before the cursor") { it.backspace() }, Do("C", "clear this box") { it.clearBox() }),
            listOf(Ins("4", "4", tip = "4"), Ins("5", "5", tip = "5"), Ins("6", "6", tip = "6"), Ins("×", "*", tip = "multiply"),
                Ins("x²", "^2", tip = "square"), Ins("√", "sqrt()", 1, "square root"), Ins("π", "pi", tip = "pi"),
                Ins("e", "e", tip = "Euler's number 2.71828…"), Ins("%", "%", tip = "percent"),
                Do("Ans", "insert the last evaluated answer") { k -> KeypadHub.answer?.let { k.insert(it, 0) } }),
            listOf(Ins("1", "1", tip = "1"), Ins("2", "2", tip = "2"), Ins("3", "3", tip = "3"), Ins("−", "-", tip = "subtract"),
                Ins("xʸ", "^", tip = "power"), Ins("x⁻¹", "^(-1)", tip = "reciprocal 1/x"), Do("±", "change sign") { it.negate() },
                Ins("EE", "e", tip = "times ten to a power: 6.02EE23 is 6.02 × 10²³ (type digits right after)"),
                Ins("x", "x", tip = "the variable x"), Ins("y", "y", tip = "the variable y")),
            listOf(Ins("0", "0", tip = "0"), Ins(".", ".", tip = "decimal point"), Ins(",", ", ", tip = "separate function inputs"),
                Ins("+", "+", tip = "add"), Ins("=", " = ", tip = "equals sign for an equation"),
                Ins("<", " < ", tip = "less than"), Ins("≤", " <= ", tip = "less than or equal"),
                Ins(">", " > ", tip = "greater than"), Ins("≥", " >= ", tip = "greater than or equal"),
                Do("Enter", "calculate (Ctrl+Enter)") { KeypadHub.calculate() }),
        )

        val SCIENTIFIC: List<List<K>> = listOf(
            listOf(f("sin", "sin", "sine"), f("cos", "cos", "cosine"), f("tan", "tan", "tangent"),
                f("sec", "sec", "secant"), f("csc", "csc", "cosecant"), f("cot", "cot", "cotangent"),
                f("sinh", "sinh", "hyperbolic sine"), f("cosh", "cosh", "hyperbolic cosine"), f("tanh", "tanh", "hyperbolic tangent")),
            listOf(f("sin⁻¹", "asin", "inverse sine"), f("cos⁻¹", "acos", "inverse cosine"), f("tan⁻¹", "atan", "inverse tangent"),
                f("sinh⁻¹", "asinh", "inverse hyperbolic sine"), f("cosh⁻¹", "acosh", "inverse hyperbolic cosine"),
                f("tanh⁻¹", "atanh", "inverse hyperbolic tangent"),
                Ins("°→rad", "*pi/180", tip = "convert degrees to radians"), Ins("rad→°", "*180/pi", tip = "convert radians to degrees"),
                Ins("θ", "theta", tip = "theta")),
            listOf(f("ln", "ln", "natural log"), f("log", "log", "log base 10"), f("log₂", "log2", "log base 2"),
                Ins("logₐ", "log(, )", 3, "log with any base: log(x, base)"), f("eˣ", "exp", "e to a power"),
                Ins("10ˣ", "10^()", 1, "10 to a power"), Ins("x³", "^3", tip = "cube"), f("∛", "cbrt", "cube root"),
                Ins("ʸ√x", "root(, )", 3, "nth root: root(x, n)")),
            listOf(f("|x|", "abs", "absolute value"), Ins("n!", "!", tip = "factorial"),
                Ins("nCr", "ncr(, )", 3, "combinations: ncr(n, r)"), Ins("nPr", "npr(, )", 3, "permutations: npr(n, r)"),
                Ins("mod", "mod(, )", 3, "remainder: mod(a, m)"), f("⌊x⌋", "floor", "round down"), f("⌈x⌉", "ceil", "round up"),
                f("round", "round", "round to nearest"), f("sign", "sign", "sign: −1, 0 or 1")),
        )

        val CALCULUS: List<List<K>> = listOf(
            listOf(Do("d/dx", "differentiate the Solve box") { KeypadHub.setAction(Action.DIFFERENTIATE) },
                Do("∫ dx", "antiderivative of the Solve box") { KeypadHub.setAction(Action.INTEGRATE) },
                Do("Solve", "solve the equation in the Solve box") { KeypadHub.setAction(Action.SOLVE) },
                Do("Evaluate", "work out the value") { KeypadHub.setAction(Action.EVALUATE) },
                Do("Simplify", "collect like terms") { KeypadHub.setAction(Action.SIMPLIFY) },
                Do("Expand", "multiply it out") { KeypadHub.setAction(Action.EXPAND) },
                Do("Factor", "write it as a product") { KeypadHub.setAction(Action.FACTOR) }),
            listOf(Do("d²/dx²", "second derivative tool") { KeypadHub.openTool("deriv2") },
                Do("∫ₐᵇ", "definite integral tool") { KeypadHub.openTool("integral") },
                Do("∫ to ∞", "improper integral tool") { KeypadHub.openTool("improper") },
                Do("lim", "limit tool") { KeypadHub.openTool("limit") },
                Do("Σ series", "infinite series tool") { KeypadHub.openTool("series") },
                Do("Taylor", "Taylor polynomial tool") { KeypadHub.openTool("taylor") },
                Do("Radius", "power series interval of convergence") { KeypadHub.openTool("radius") }),
            listOf(Do("Arc / Volume", "arc length, volumes, surface area, polar and parametric") { KeypadHub.openTool("calc2app") },
                Ins("∞", "inf", tip = "infinity, for limits and integrals"), Ins("x", "x", tip = "variable x"),
                Ins("n", "n", tip = "series index n"), Ins("t", "t", tip = "parameter t"),
                Ins(";", "; ", tip = "separate several graphs or parametric x(t); y(t)"), Ins("φ", "phi", tip = "golden ratio")),
            listOf(Ins("e^(-x²)", "exp(-x^2)", tip = "Gaussian"), Ins("1/x", "1/x", tip = "reciprocal of x"),
                Ins("√(1−x²)", "sqrt(1-x^2)", tip = "unit semicircle"), Ins("sin x/x", "sin(x)/x", tip = "sinc"),
                Ins("x·eˣ", "x*exp(x)", tip = "integration by parts example"), Ins("(1+1/n)ⁿ", "(1+1/n)^n", tip = "limit defining e"),
                Ins("1/n²", "1/n^2", tip = "Basel series term")),
        )

        val CONSTANTS: List<List<K>> = listOf(
            listOf(Ins("π", "pi", tip = "pi 3.14159…"), Ins("e", "e", tip = "Euler's number 2.71828…"), Ins("φ", "phi", tip = "golden ratio 1.61803…"),
                Ins("τ", "tau", tip = "tau = 2π"), c("c", "299792458", "speed of light, m/s"),
                c("g", "9.80665", "standard gravity, m/s²"), c("G", "6.6743e-11", "gravitational constant, N·m²/kg²"),
                c("h", "6.62607015e-34", "Planck constant, J·s"), c("ħ", "1.054571817e-34", "reduced Planck constant, J·s")),
            listOf(c("kB", "1.380649e-23", "Boltzmann constant, J/K"), c("NA", "6.02214076e23", "Avogadro constant, 1/mol"),
                c("R", "8.314462618", "gas constant, J/(mol·K)"), c("qe", "1.602176634e-19", "elementary charge, C"),
                c("me", "9.1093837015e-31", "electron mass, kg"), c("mp", "1.67262192369e-27", "proton mass, kg"),
                c("mn", "1.67492749804e-27", "neutron mass, kg"), c("u", "1.6605390666e-27", "atomic mass unit, kg"),
                c("a₀", "5.29177210903e-11", "Bohr radius, m")),
            listOf(c("ε₀", "8.8541878128e-12", "vacuum permittivity, F/m"), c("μ₀", "1.25663706212e-6", "vacuum permeability, N/A²"),
                c("kₑ", "8.9875517923e9", "Coulomb constant, N·m²/C²"), c("σ", "5.670374419e-8", "Stefan–Boltzmann, W/(m²·K⁴)"),
                c("F", "96485.33212", "Faraday constant, C/mol"), c("R∞", "10973731.56816", "Rydberg constant, 1/m"),
                c("atm", "101325", "standard atmosphere, Pa"), c("eV", "1.602176634e-19", "electronvolt, J"),
                c("0 K", "273.15", "0 °C in kelvin")),
            listOf(Ins("in→cm", "*2.54", tip = "inches to centimetres"), Ins("ft→m", "*0.3048", tip = "feet to metres"),
                Ins("mi→km", "*1.609344", tip = "miles to kilometres"), Ins("lb→kg", "*0.45359237", tip = "pounds to kilograms"),
                Ins("gal→L", "*3.785411784", tip = "US gallons to litres"), Ins("cal→J", "*4.184", tip = "calories to joules"),
                Ins("hp→W", "*745.69987", tip = "horsepower to watts"), Ins("psi→Pa", "*6894.757293", tip = "psi to pascals"),
                Ins("°→rad", "*pi/180", tip = "degrees to radians")),
        )
    }

    init {
        val keyFont = font.deriveFont(Font.BOLD, if (compact) 16f else 19f)
        val pages = JTabbedPane()
        listOf("Basic" to BASIC, "Scientific" to SCIENTIFIC, "Calculus" to CALCULUS, "Constants & units" to CONSTANTS)
            .forEach { (name, rows) -> pages.addTab(name, grid(rows, keyFont, compact)) }
        pages.isFocusable = false
        val header = JPanel(BorderLayout()).apply {
            add(JLabel("  Math keyboard — hover a key to see what it does").apply { font = font.deriveFont(Font.BOLD) }, BorderLayout.WEST)
            val toggle = object : JButton(if (floating) "Put Keyboard Back in Window" else "Pop Out Math Keyboard ⧉") {
                // Painted by hand so the bright colour shows on every Windows theme.
                override fun paintComponent(g: Graphics) {
                    val g2 = g.create() as Graphics2D
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
                    g2.color = when {
                        model.isPressed -> Color(230, 170, 20)
                        model.isRollover -> Color(255, 226, 110)
                        else -> Color(255, 205, 40)
                    }
                    g2.fillRoundRect(0, 0, width - 1, height - 1, 14, 14)
                    g2.color = Color(140, 95, 0)
                    g2.drawRoundRect(0, 0, width - 1, height - 1, 14, 14)
                    g2.dispose()
                    super.paintComponent(g)
                }
            }.apply {
                isBorderPainted = false
                isRolloverEnabled = true
                font = font.deriveFont(Font.BOLD, font.size2D * 1.05f)
                isFocusable = false
                foreground = Color(20, 20, 20)
                isOpaque = false
                isContentAreaFilled = false
                border = BorderFactory.createEmptyBorder(7, 16, 7, 16)
                toolTipText = if (floating) "Dock the keyboard back into the main window"
                    else "Open the math keyboard in its own window that stays on top and can be moved anywhere"
                addActionListener {
                    if (floating) KeypadHub.dockBack() else KeypadHub.popOut()
                }
            }
            add(toggle, BorderLayout.EAST)
        }
        add(header, BorderLayout.NORTH)
        add(pages, BorderLayout.CENTER)
        border = BorderFactory.createEmptyBorder(4, 0, 0, 0)
        if (!floating) KeypadHub.docked += this
    }

    private fun grid(rows: List<List<K>>, keyFont: java.awt.Font, compact: Boolean) = JPanel(java.awt.GridLayout(rows.size, 1, 0, if (compact) 2 else 4)).apply {
        border = BorderFactory.createEmptyBorder(4, 4, 4, 4)
        for (r in rows) {
            val line = JPanel(java.awt.GridLayout(1, 0, 5, 0))
            for (k in r) line.add(keyButton(k, keyFont, compact))
            add(line)
        }
    }

    private fun keyButton(k: K, keyFont: java.awt.Font, compact: Boolean) = JButton(k.label).apply {
        font = keyFont
        isFocusable = false
        toolTipText = when (k) { is Ins -> "${k.tip}  →  inserts ${k.text}"; else -> k.tip }
        margin = if (compact) Insets(2, 2, 2, 2) else Insets(6, 3, 6, 3)
        accessibleContext.accessibleName = k.tip
        addActionListener {
            when (k) {
                is Ins -> insert(k.text, k.back)
                is Do -> k.run(this@Keypad)
            }
        }
    }

    private fun target(): javax.swing.text.JTextComponent? = LastInput.target?.takeIf { it.isShowing && it.isEditable }

    fun insert(text: String, back: Int) {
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
        focusBack(t)
    }

    fun move(delta: Int) {
        val t = target() ?: return
        t.caretPosition = (t.caretPosition + delta).coerceIn(0, t.document.length)
        focusBack(t)
    }

    fun backspace() {
        val t = target() ?: return
        if (!t.selectedText.isNullOrEmpty()) t.replaceSelection("")
        else if (t.caretPosition > 0) t.document.remove(t.caretPosition - 1, 1)
        focusBack(t)
    }

    fun clearBox() {
        val t = target() ?: return
        t.text = ""
        focusBack(t)
    }

    fun negate() {
        val t = target() ?: return
        val selected = t.selectedText
        if (!selected.isNullOrEmpty()) t.replaceSelection("-($selected)") else t.replaceSelection("-")
        focusBack(t)
    }

    private fun focusBack(t: javax.swing.text.JTextComponent) {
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
