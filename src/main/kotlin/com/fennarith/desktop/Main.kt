package com.fennarith.desktop

import com.fennarith.solver.engine.*
import com.fennarith.solver.engine.Action
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import java.awt.Insets
import java.awt.RenderingHints
import java.util.concurrent.ExecutionException
import javax.swing.*

fun main() {
    SwingUtilities.invokeLater {
        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName())
        Desktop().show()
    }
}

private class Desktop {
    private val frame = JFrame("Fennarith Algebra Solver Pro")
    private val tabs = JTabbedPane()
    private val source = JTextField("2x + 3 = 11", 28)
    private val action = JComboBox(Action.entries.toTypedArray())
    private val graphAngle = JComboBox(arrayOf("Radians", "Degrees"))
    private val angle = JComboBox(arrayOf("Radians", "Degrees"))
    private val units get() = if (angle.selectedIndex == 1) Angle.DEG else Angle.RAD
    private val graphInput = JTextField("x^2 - 4", 30)
    private val graph = PlotPanel()
    private val graphStatus = JLabel(" ")
    private val deskOutput = outputArea()
    private val toolOutput = outputArea()
    private var lastPlot: Plots? = null

    fun show() {
        javaClass.getResource("/fennarith.png")?.let { frame.iconImage = ImageIcon(it).image }
        frame.defaultCloseOperation = JFrame.EXIT_ON_CLOSE
        frame.minimumSize = Dimension(720, 500)
        frame.size = Dimension(940, 660)
        frame.setLocationRelativeTo(null)
        tabs.addTab("Solve", desk())
        tabs.addTab("Tools", tools())
        tabs.addTab("Graph", graphTab())
        tabs.addTab("Learn", learn())
        tabs.addTab("College Math", collegeMath())
        frame.contentPane.add(tabs)
        frame.isVisible = true
    }

    private fun collegeMath(): JPanel {
        val courses = JComboBox(COLLEGE_COURSES.map { it.name }.toTypedArray())
        val number = JSpinner(SpinnerNumberModel(1, 1, COLLEGE_PROBLEMS_PER_COURSE, 1))
        val prompt = outputArea()
        val solution = outputArea()
        val solve = JButton("Show solution")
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
        val run = JButton("Calculate")
        val plot = JButton("Graph result").apply { isEnabled = false }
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
        source.addActionListener { calculate() }
        plot.addActionListener {
            lastPlot?.let { showGraph(it.exprs, it.variable) }
        }
        return page(
            row(JLabel("Expression or equation").apply { labelFor = source }, source, action, angle, run, plot),
            JScrollPane(deskOutput),
        )
    }

    private fun tools(): JPanel {
        val selection = JComboBox(TOOLS.map { "${it.group} • ${it.name}" }.toTypedArray())
        val form = JPanel(GridBagLayout())
        val fields = mutableListOf<javax.swing.text.JTextComponent>()
        val choices = JComboBox<String>()
        val run = JButton("Calculate")
        val description = JLabel()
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
                val input = if (field.multiline) JTextArea(field.initial, 8, 24) else JTextField(field.initial, 24)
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
            JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, JScrollPane(toolOutput)).apply { resizeWeight = 0.48 },
        )
    }

    private fun graphTab(): JPanel {
        val plot = JButton("Plot")
        val draw = {
            val mode = if (graphAngle.selectedIndex == 1) Angle.DEG else Angle.RAD
            drawGraph(graphInput.text.split(';'), "x", mode)
        }
        plot.addActionListener { draw() }
        graphInput.addActionListener { draw() }
        graphAngle.addActionListener { draw() }
        draw()
        return page(row(JLabel("Functions, separated by ;"), graphInput, graphAngle, plot), graph, graphStatus)
    }

    private fun showGraph(expressions: List<String>, variable: String = "x") {
        tabs.selectedIndex = 2
        graphInput.text = expressions.joinToString("; ") {
            if (variable == "x") it else it.replace(Regex("\\b${Regex.escape(variable)}\\b"), "x")
        }
        graphAngle.selectedIndex = angle.selectedIndex
        drawGraph(graphInput.text.split(';'), "x", units)
    }

    private fun drawGraph(expressions: List<String>, variable: String, mode: Angle) {
        val entries = expressions.map(String::trim).filter(String::isNotEmpty).take(4)
        val window = entries.firstOrNull()?.let {
            try { autoWindow(it, angle = mode) } catch (_: MathError) { Window.STANDARD }
        } ?: Window.STANDARD
        val curves = entries.map { sampleCurve(it, window, mode, variable) }
        graph.window = window
        graph.curves = curves
        graph.repaint()
        graphStatus.text = curves.mapNotNull { it.error }.firstOrNull()
            ?: "x from ${prettyNum(window.xMin)} to ${prettyNum(window.xMax)}   ·   y from ${prettyNum(window.yMin)} to ${prettyNum(window.yMax)}"
    }

    private fun learn(): JPanel {
        val selection = JComboBox(LESSONS.map { "${it.track} • ${it.title}" }.toTypedArray())
        val lessonText = outputArea()
        val example = JButton()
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
        return page(row(selection, example), JScrollPane(lessonText))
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

private fun outputArea() = JTextArea().apply {
    isEditable = false
    lineWrap = true
    wrapStyleWord = true
    font = font.deriveFont(16f)
    margin = Insets(16, 16, 16, 16)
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
