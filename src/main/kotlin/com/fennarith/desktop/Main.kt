package com.fennarith.desktop

import com.fennarith.solver.engine.*
import com.fennarith.solver.engine.Action
import java.awt.BorderLayout
import java.awt.Component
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
import java.awt.Rectangle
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
        // One calm page colour for the whole window, as in the design mockup.
        UIManager.put("Panel.background", javax.swing.plaf.ColorUIResource(Ink.Desk))
        UIManager.put("OptionPane.background", javax.swing.plaf.ColorUIResource(Ink.Desk))
        installTextMenus()
        // The Store gatekeeper opens Fennarith once the license allows it:
        // at once for the MSI build, after the license check for the Store package.
        lateinit var store: StoreAccess
        store = StoreAccess { Desktop(store).show() }
        store.start()
    }
}

private class Desktop(private val store: StoreAccess) {
    private val frame = JFrame("Fennarith Algebra Solver Pro")
    private val tabs = JTabbedPane()
    // Room for very large problems: 800 lines of 500 characters, scrolled inside its box.
    private val source = JTextArea("2x + 3 = 11", 800, 500).apply {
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
    private val graphInput = JTextArea("x^2 - 4", 2, 36).apply {
        font = font.deriveFont(22f)
        margin = Insets(8, 10, 8, 10)
        lineWrap = true
    }
    private val graph = PlotPanel()
    private val graphStatus = JLabel(" ")
    private var graphEntries = emptyList<String>()
    private var graphAnswer: Pair<String, Work>? = null
    private var graphAnswerBar: AnswerButtons? = null
    private var plottedAngle = Angle.RAD
    private var fittedWindow = Window.STANDARD
    private val deskOutput = outputArea()
    private val toolOutput = outputArea()
    private var lastPlot: Plots? = null
    private var deskCalculate: () -> Unit = {}
    private var toolsRun: JButton? = null
    private var toolsInput: () -> javax.swing.text.JTextComponent? = { null }
    private var graphPlot: JButton? = null
    private var collegeRun: JButton? = null

    private fun activeMathInput(): javax.swing.text.JTextComponent? {
        val page = tabs.selectedComponent ?: return null
        val t = LastInput.target
        if (t != null && t.isShowing && t.isEditable && t.getClientProperty("fraction") == null && SwingUtilities.isDescendingFrom(t, page) && t !== problemNo) return t
        return when (tabs.selectedIndex) {
            0 -> source
            1 -> toolsInput()
            2 -> graphInput
            3 -> tutorScreenRef?.keyboardInput()
            6 -> dashboardRef?.keyboardInput()
            else -> null
        }
    }

    fun show(): JFrame {
        javaClass.getResource("/fennarith.png")?.let { frame.iconImage = ImageIcon(it).image }
        frame.defaultCloseOperation = JFrame.EXIT_ON_CLOSE
        val usable = GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
        frame.minimumSize = Dimension(minOf(720, usable.width), minOf(500, usable.height))
        // Fill most of the screen: 95% on small displays such as 1024 × 768, capped on large ones.
        // A 1024 × 768 window by default; on smaller screens, 96% of the usable area.
        frame.size = Dimension(minOf(1024, (usable.width * 0.96).toInt()), minOf(768, (usable.height * 0.96).toInt()))
        frame.setLocation(usable.x + (usable.width - frame.width) / 2,
            usable.y + (usable.height - frame.height) / 2)
        // Pages keep their old positions (0-5) so every jump between them still works;
        // the new pages follow. The nav bar shows them in the mockup's order.
        tabs.addTab("Solve", desk())
        tabs.addTab("Tools", tools())
        tabs.addTab("Graphing", graphTab())
        tabs.addTab("Math Tutor", TutorScreen(
            { units },
            { text -> tabs.selectedIndex = 0; source.text = text; source.requestFocusInWindow() },
            { exprs -> showGraph(exprs) },
            { page -> selectPage(page) },
            { frame },
        ).also { tutorScreenRef = it }.build())
        tabs.addTab("College Math", collegeMath())
        tabs.addTab("Settings", settings())
        tabs.addTab("Calculator", Dashboard({ units }, { text -> tabs.selectedIndex = 0; source.text = text; deskCalculate() }, { frame })
            .also { dashboardRef = it }.build())
        tabs.addTab("Formulas", referenceSheet(FORMULAS_HTML) { text ->
            // Paste the formula where the cursor is in the problem, not over it.
            selectPage("Solve"); source.requestFocusInWindow(); source.replaceSelection(text)
        })
        tabs.addTab("Reference", referenceSheet(REFERENCE_HTML) { text -> tabs.selectedIndex = 0; source.text = text; source.requestFocusInWindow() })
        // The page bar is drawn by the nav buttons below, not by the tabbed pane.
        tabs.setUI(object : javax.swing.plaf.basic.BasicTabbedPaneUI() {
            override fun calculateTabAreaHeight(placement: Int, runs: Int, maxHeight: Int) = 0
            override fun paintTabArea(g: java.awt.Graphics, placement: Int, selected: Int) {}
            override fun getContentBorderInsets(placement: Int) = Insets(0, 0, 0, 0)
            override fun paintContentBorder(g: java.awt.Graphics, placement: Int, selected: Int) {}
        })
        frame.contentPane.add(JPanel(BorderLayout()).apply {
            background = Ink.Desk
            add(JPanel(BorderLayout()).apply {
                background = Ink.Desk
                add(header(), BorderLayout.NORTH)
                add(navBar(), BorderLayout.SOUTH)
            }, BorderLayout.NORTH)
            add(tabs, BorderLayout.CENTER)
            add(statusBar(), BorderLayout.SOUTH)
        })
        tabs.selectedIndex = 0 // opens on Solve
        LastInput.target = source
        KeypadHub.owner = frame
        AnswerActions.use = { text -> selectPage("Solve"); source.text = text; source.requestFocusInWindow() }
        AnswerActions.plot = { input, work -> plotAnswer(input, work) }
        KeypadHub.activeInput = { activeMathInput() }
        KeypadHub.calculate = {
            when (tabs.selectedIndex) {
                0 -> deskCalculate()
                1 -> toolsRun?.doClick()
                2 -> graphPlot?.doClick()
                3 -> tutorScreenRef?.solve()
                4 -> collegeRun?.doClick()
                6 -> dashboardRef?.keyboardCompute()
                else -> java.awt.Toolkit.getDefaultToolkit().beep()
            }
        }
        frame.isVisible = true
        source.requestFocusInWindow()
        return frame
    }

    /** App icon, name and tagline, with Show Tips and a Settings shortcut, as in the mockup. */
    private fun header(): JComponent = JPanel(BorderLayout(12, 0)).apply {
        background = Color.WHITE
        border = BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, Ink.Rule),
            BorderFactory.createEmptyBorder(if (Screen.small) 6 else 10, 16, if (Screen.small) 6 else 10, 16))
        val icon = javaClass.getResource("/fennarith.png")?.let {
            val size = if (Screen.small) 40 else 52
            JLabel(ImageIcon(ImageIcon(it).image.getScaledInstance(size, size, java.awt.Image.SCALE_SMOOTH)))
        } ?: JLabel()
        add(icon, BorderLayout.WEST)
        add(JPanel(java.awt.GridLayout(2, 1)).apply {
            isOpaque = false
            add(JLabel("Fennarith Algebra Solver Pro").apply {
                font = font.deriveFont(Font.BOLD, if (Screen.small) 22f else 28f); foreground = Color(0x0B, 0x2A, 0x5B)
            })
            add(JLabel("Your all-in-one algebra, calculus and college math assistant.").apply { foreground = Ink.Muted })
        }, BorderLayout.CENTER)
        add(JPanel(java.awt.FlowLayout(java.awt.FlowLayout.TRAILING, 8, 0)).apply {
            isOpaque = false
            add(PillButton("💡 Show Tips") { showTips() }.apply { toolTipText = "Tips for the page you are on" })
            add(PillButton("➡ Helpful Next Step info", primary = true) { nextStep.open(tabs.getTitleAt(tabs.selectedIndex)) }.apply {
                toolTipText = "Reveal the next step of the problem you are working on, one step at a time"
            })
            add(PillButton("⚙") { selectPage("Settings") }.apply { toolTipText = "Settings" })
        }, BorderLayout.EAST)
    }

    private val navButtons = mutableListOf<Pair<String, JButton>>()
    private var tutorScreenRef: TutorScreen? = null
    private var dashboardRef: Dashboard? = null
    private val nextStep by lazy { NextStepHelper({ frame }, { units }, ::stepTask) }
    private var collegeCurrent: (() -> Pair<String, CollegeProblem>)? = null
    private var toolsCurrent: (() -> StepTask?)? = null

    /** What the Helpful Next Step window walks through for each screen. */
    private fun stepTask(screen: String): StepTask? {
        fun typed(text: String?): StepTask? {
            val src = text?.trim().orEmpty().ifEmpty { return null }
            return StepTask(src) { runAction(actionsFor(src).first(), src, units) }
        }
        return when (screen) {
            "Solve" -> {
                // The calculation actually run (∫, d/dx, solve…) when the box still holds that problem.
                val typedText = source.text.trim()
                val done = feed.entries.lastOrNull { it.work != null && (typedText.isEmpty() || it.input.trim() == typedText) }
                if (done != null) StepTask(done.input) { done.work!! } else typed(typedText)
            }
            "Calculator" -> typed(dashboardRef?.solverText?.invoke())
            "Math Tutor" -> typed(tutorScreenRef?.problemText())
            "Tools" -> toolsCurrent?.invoke()
            "Graphing" -> graphInput.text.split(';').firstOrNull { it.isNotBlank() }?.trim()?.let { f ->
                typed(if (f.contains('=')) f else "$f = 0")
            }
            "College Math" -> collegeCurrent?.invoke()?.let { (label, problem) -> StepTask(label, problem.solve) }
            else -> null
        }
    }

    /** The problem the student is working on, on whichever page is showing. */
    private fun currentProblem(): String = when (tabs.getTitleAt(tabs.selectedIndex)) {
        "Math Tutor" -> tutorScreenRef?.problemText()
        "Calculator" -> dashboardRef?.solverText?.invoke()
        else -> null
    }?.takeIf { it.isNotBlank() } ?: source.text.takeIf { it.isNotBlank() } ?: feed.entries.lastOrNull()?.input ?: ""

    private fun selectPage(title: String) {
        val i = (0 until tabs.tabCount).firstOrNull { tabs.getTitleAt(it) == title } ?: return
        tabs.selectedIndex = i
    }

    /** The page bar: rounded buttons, the current page filled navy, like the mockup's tab row. */
    private fun navBar(): JComponent {
        val order = listOf(
            "College Math" to "🏛", "Graphing" to "📈", "Solve" to "✎", "Formulas" to "∑", "Tools" to "🧰",
            "Math Tutor" to "🎓", "Calculator" to "▦", "Reference" to "📖", "Settings" to "⚙",
        )
        val bar = JPanel(java.awt.GridLayout(1, 0, 6, 0)).apply {
            background = Ink.Desk
            border = BorderFactory.createEmptyBorder(8, 12, 8, 12)
        }
        for ((title, icon) in order) {
            val b = object : JButton(if (Screen.small) title else "$icon  $title") {
                override fun paintComponent(g: java.awt.Graphics) {
                    val on = tabs.selectedIndex >= 0 && tabs.getTitleAt(tabs.selectedIndex) == title
                    val g2 = antialias(g)
                    g2.color = when { on -> Color(0x0B, 0x2A, 0x5B); model.isRollover -> Color(0xE8, 0xEE, 0xF6); else -> Color.WHITE }
                    g2.fillRoundRect(0, 0, width - 1, height - 1, 14, 14)
                    if (!on) { g2.color = Ink.Rule; g2.drawRoundRect(0, 0, width - 1, height - 1, 14, 14) }
                    g2.dispose()
                    foreground = if (on) Color.WHITE else Ink.Chalk
                    paintLabel(g)
                }
            }.apply {
                isFocusable = false; isContentAreaFilled = false; isBorderPainted = false; isOpaque = false; isRolloverEnabled = true
                font = font.deriveFont(Font.BOLD, font.size2D * (if (Screen.small) 0.82f else 0.9f))
                border = BorderFactory.createEmptyBorder(8, 6, 8, 6)
                toolTipText = title
                addActionListener { selectPage(title) }
            }
            navButtons += title to b
            bar.add(b)
        }
        tabs.addChangeListener { navButtons.forEach { it.second.repaint() } }
        return bar
    }

    /** Ready · last result · mode · precision, like the mockup's status bar. */
    private fun statusBar(): JComponent {
        val left = JLabel()
        fun refresh() {
            left.text = "✔ Ready   |   Last Result: ${AppState.lastResult.let { if (it.length > 34) it.take(32) + "…" else it }}   |   Mode: Real Numbers · " +
                (if (units == Angle.DEG) "Degrees" else "Radians") + "   |   Precision: ${AppState.precision} decimals"
        }
        AppState.statusListener = { SwingUtilities.invokeLater { refresh() } }
        angle.addActionListener { refresh() }
        refresh()
        return JPanel(BorderLayout()).apply {
            background = Color.WHITE
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Ink.Rule), BorderFactory.createEmptyBorder(5, 16, 5, 16))
            add(left.apply { foreground = Ink.Muted }, BorderLayout.WEST)
            if (!Screen.small) add(JLabel("Built for college students ♡").apply { foreground = Ink.Muted }, BorderLayout.EAST)
        }
    }

    private fun showTips() {
        val page = tabs.getTitleAt(tabs.selectedIndex)
        val tips = TIPS[page] ?: emptyList()
        JOptionPane.showMessageDialog(frame,
            "<html><body style='width:440px'><h3>Tips: $page</h3><ul>" + tips.joinToString("") { "<li style='margin-bottom:6px'>$it</li>" } + "</ul></body></html>",
            "Show Tips", JOptionPane.INFORMATION_MESSAGE)
    }

    private fun collegeMath(): JPanel {
        val courses = JComboBox(COLLEGE_COURSES.map { it.name }.toTypedArray())
        val number = JSpinner(SpinnerNumberModel(1, 1, COLLEGE_PROBLEMS_PER_COURSE, 1))
        val prompt = outputArea()
        val solution = outputArea()
        val solve = primaryButton("Show solution")
        collegeRun = solve
        var collegeWork: Work? = null
        var collegeInput = ""
        val answerBar = answerButtons({ frame }) { collegeWork?.let { collegeInput to it } }
        val plot = JButton("📈 Plot the Graph of this Answer").apply { isEnabled = false }
        (number.editor as? JSpinner.DefaultEditor)?.textField?.columns = 4
        fun selected() = COLLEGE_COURSES[courses.selectedIndex].problem(number.value as Int)
        collegeCurrent = { "${COLLEGE_COURSES[courses.selectedIndex].name} #${number.value}" to selected() }
        fun refresh() {
            val course = COLLEGE_COURSES[courses.selectedIndex]
            prompt.text = "${selected().topic.ifEmpty { course.family }}\n\n${selected().prompt}"
            prompt.caretPosition = 0
            solution.text = ""
            collegeWork = null
            answerBar.refresh()
            plot.isEnabled = false
        }
        plot.addActionListener { collegeWork?.let { plotAnswer(selected().prompt, it) } }
        courses.addActionListener { refresh() }
        number.addChangeListener { refresh() }
        solve.addActionListener {
            val problem = selected()
            collegeInput = problem.prompt
            courses.isEnabled = false
            number.isEnabled = false
            collegeWork = null; answerBar.refresh()
            compute(solve, solution, problem.solve, onResult = { collegeWork = it; answerBar.refresh(); plot.isEnabled = true }, onDone = {
                courses.isEnabled = true
                number.isEnabled = true
            })
        }
        refresh()
        fun withCopy(box: JTextArea, what: String) = JPanel(BorderLayout()).apply {
            isOpaque = false
            add(JScrollPane(box), BorderLayout.CENTER)
            add(JPanel(FlowLayout(FlowLayout.TRAILING, 6, 2)).apply {
                isOpaque = false
                if (what == "solution") {
                    add(answerBar)
                    add(clearTextButton("Clear the solution") { solution.text = ""; collegeWork = null; answerBar.refresh(); plot.isEnabled = false })
                } else add(PillButton("📋 Copy $what", small = true) { copyText(box) }.apply { toolTipText = "Copy the $what (or just the selected part)" })
                add(PillButton("📥 Paste into Solve", small = true) {
                    val clip = runCatching {
                        java.awt.Toolkit.getDefaultToolkit().systemClipboard.getData(java.awt.datatransfer.DataFlavor.stringFlavor) as String
                    }.getOrNull()?.trim()
                    if (!clip.isNullOrEmpty()) { selectPage("Solve"); source.text = clip; source.requestFocusInWindow() }
                }.apply { toolTipText = "Paste what you copied into the Solve box" })
            }, BorderLayout.NORTH)
        }
        val content = JSplitPane(JSplitPane.VERTICAL_SPLIT, withCopy(prompt, "problem"), withCopy(solution, "solution")).apply {
            resizeWeight = 0.35
        }
        return page(
            row(JLabel("Course").apply { labelFor = courses }, courses,
                JLabel("Problem (1–$COLLEGE_PROBLEMS_PER_COURSE)").apply { labelFor = number }, number, solve, plot,
                PillButton("Pop Out Math Keyboard ⧉", small = true) { KeypadHub.popOut() }.apply {
                    toolTipText = "Open the floating math keyboard; use Solve to enter your own expression"
                }),
            content,
        )
    }

    private val feed = FeedPanel()
    private val feedScroll = JScrollPane(feed).apply {
        verticalScrollBarPolicy = JScrollPane.VERTICAL_SCROLLBAR_ALWAYS
        horizontalScrollBarPolicy = JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
        border = BorderFactory.createEmptyBorder()
        viewport.background = Ink.Desk
        verticalScrollBar.unitIncrement = 24
    }
    private val preview = MathLabel(" ").apply {
        foreground = Neon.Green
        font = font.deriveFont(Font.BOLD, 18f)
    }
    private val actionRow = JPanel(java.awt.GridLayout(1, 0, 8, 0)).apply { isOpaque = false }
    private var running = false
    private var feedScale = 1f
    private val problemNo = JTextField("1", 4).apply {
        font = font.deriveFont(Font.BOLD, 18f)
        horizontalAlignment = JTextField.CENTER
        toolTipText = "Your textbook or worksheet problem number. It goes up by one after each problem."
    }
    private val studyLabel = JLabel(" ").apply { font = font.deriveFont(Font.BOLD); foreground = Ink.Neon }

    private fun desk(): JPanel {
        source.text = ""
        val editor = JScrollPane(source).apply {
            // A vertical bar is always there: long equations scroll instead of vanishing.
            verticalScrollBarPolicy = JScrollPane.VERTICAL_SCROLLBAR_ALWAYS
            horizontalScrollBarPolicy = JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
            border = RoundBorder(Neon.Green, 3, 16)
            // The visible part of the 800-line box; the always-on bar scrolls the rest.
            preferredSize = Dimension(310, 150)
            minimumSize = Dimension(220, 110)
            verticalScrollBar.unitIncrement = 20
        }
        source.document.addDocumentListener(object : javax.swing.event.DocumentListener {
            override fun insertUpdate(e: javax.swing.event.DocumentEvent) = typed()
            override fun removeUpdate(e: javax.swing.event.DocumentEvent) = typed()
            override fun changedUpdate(e: javax.swing.event.DocumentEvent) = typed()
        })
        // Enter solves, the way a calculator does; Shift+Enter starts a new line.
        source.inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "calculate")
        source.inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.SHIFT_DOWN_MASK), "insert-break")
        source.inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.CTRL_DOWN_MASK), "calculate")
        source.actionMap.put("calculate", object : AbstractAction() {
            override fun actionPerformed(event: ActionEvent) = deskCalculate()
        })
        deskCalculate = { runEntry(actionsFor(source.text).first()) }
        KeypadHub.setAction = action@{ a ->
            val input = activeMathInput()?.text?.trim().orEmpty()
            if (input.isEmpty()) { java.awt.Toolkit.getDefaultToolkit().beep(); return@action }
            tabs.selectedIndex = 0
            source.text = input
            runEntry(a)
        }

        val angleToggle = SegmentToggle(listOf("RAD", "DEG")) { i -> angle.selectedIndex = i; typed() }
        val clearAll = LinkButton("Clear history") {
            if (feed.entries.isEmpty() || JOptionPane.showConfirmDialog(frame, "Remove every problem from the list?", "Clear history",
                    JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                feed.entries.clear(); saveHistory(); rebuildFeed()
            }
        }
        val timer = StudyTimer({ frame }, studyLabel) { feed.entries.count { it.work != null } }
        val pause = PillButton("Pause", small = true) {}.also { b ->
            b.addActionListener { b.text = if (timer.toggle()) "Pause" else "Resume" }
            b.toolTipText = "Pause or resume the study clock"
        }
        val smaller = PillButton("A−", small = true) { feedScale = maxOf(0.8f, feedScale - 0.1f); rebuildFeed() }.apply { toolTipText = "Smaller answer text" }
        val bigger = PillButton("A+", small = true) { feedScale = minOf(1.8f, feedScale + 0.1f); rebuildFeed() }.apply { toolTipText = "Bigger answer text" }
        val printIt = PillButton("Save / Print homework", small = true) { exportHomework() }.apply {
            toolTipText = "Make a printable page of every problem, answer and step"
        }
        val help = PillButton("How do I type this?", small = true) {
            JOptionPane.showMessageDialog(frame, TYPING_HELP, "How to type a problem", JOptionPane.INFORMATION_MESSAGE)
        }.apply { toolTipText = "Typing examples: powers, fractions, roots, functions" }
        val studyBar = JPanel(BorderLayout(8, 0)).apply {
            background = Ink.Desk
            border = BorderFactory.createEmptyBorder(6, 12, 6, 12)
            add(JPanel(FlowLayout(FlowLayout.LEADING, 6, 0)).apply { isOpaque = false; add(studyLabel); add(pause) }, BorderLayout.WEST)
            add(JPanel(FlowLayout(FlowLayout.TRAILING, 6, 0)).apply { isOpaque = false; add(smaller); add(bigger); add(printIt) }, BorderLayout.EAST)
        }
        timer.start()
        val neonPad = NeonKeypad(true, Keypad(compact = true, embedded = true))
        val right = JPanel(BorderLayout(0, 6)).apply {
            background = Neon.Night
            border = BorderFactory.createEmptyBorder(4, 6, 4, 6)
            add(JPanel(BorderLayout(0, 3)).apply {
                isOpaque = false
                add(JPanel(BorderLayout()).apply {
                    isOpaque = false
                    add(JPanel(FlowLayout(FlowLayout.LEADING, 6, 0)).apply {
                        isOpaque = false
                        add(heading("Problem #").apply { labelFor = problemNo; foreground = Neon.Text; font = font.deriveFont(Font.BOLD, 13f) })
                        add(problemNo.apply { font = font.deriveFont(Font.BOLD, 14f); preferredSize = Dimension(46, 23) })
                    }, BorderLayout.WEST)
                    add(angleToggle.apply {
                        components.filterIsInstance<JButton>().forEach { b -> b.font = b.font.deriveFont(11f); b.preferredSize = Dimension(43, 23) }
                    }, BorderLayout.EAST)
                }, BorderLayout.NORTH)
                add(editor, BorderLayout.CENTER)
                add(JPanel(BorderLayout(0, 4)).apply {
                    isOpaque = false
                    add(JPanel(BorderLayout()).apply {
                        isOpaque = false
                        add(JPanel(FlowLayout(FlowLayout.LEADING, 3, 0)).apply {
                            isOpaque = false
                            add(mathClipboardButtons(source))
                        }, BorderLayout.WEST)
                        add(preview.apply { font = font.deriveFont(Font.BOLD, 11f) }, BorderLayout.CENTER)
                        add(help.apply { font = font.deriveFont(11f); preferredSize = Dimension(104, 23); isFocusable = false }, BorderLayout.EAST)
                    }, BorderLayout.NORTH)
                    add(actionRow, BorderLayout.CENTER)
                }, BorderLayout.SOUTH)
            }, BorderLayout.CENTER)
            // Extra window height goes to the problem box, so the keys keep their size.
            add(neonPad, BorderLayout.SOUTH)
        }
        // The whole input side scrolls too, so nothing is ever out of reach on a small screen.
        val rightScroll = JScrollPane(WidthTracking(right).apply { background = Neon.Night }).apply {
            viewport.addComponentListener(object : java.awt.event.ComponentAdapter() {
                override fun componentResized(e: java.awt.event.ComponentEvent) {
                    // Room to spare: grow the keyboard with every key rather than leave empty space.
                    val spare = viewport.extentSize.height - (right.preferredSize.height - neonPad.preferredSize.height)
                    SwingUtilities.invokeLater { neonPad.fitTo(spare); System.getProperty("fennarith.debug")?.let { println("FIT spare=$spare neon=${neonPad.preferredSize.height}") } }
                }
            })
            viewport.background = Neon.Night
            verticalScrollBarPolicy = JScrollPane.VERTICAL_SCROLLBAR_ALWAYS
            horizontalScrollBarPolicy = JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
            border = BorderFactory.createEmptyBorder()
            verticalScrollBar.unitIncrement = 24
            minimumSize = Dimension(320, 200)
            preferredSize = Dimension(if (Screen.small) 355 else 430, 600)
        }
        val left = JPanel(BorderLayout()).apply {
            background = Ink.Desk
            add(studyBar, BorderLayout.NORTH)
            add(feedScroll, BorderLayout.CENTER)
            add(JPanel(FlowLayout(FlowLayout.TRAILING)).apply { background = Ink.Desk; add(clearTextButton("Clear the answer window") { clearAll.doClick() }); add(clearAll) }, BorderLayout.SOUTH)
        }
        loadHistory()
        rebuildFeed()
        typed()
        // Like Android on a tablet: the worked feed on the left, input and keypad on the right.
        return JPanel(BorderLayout()).apply {
            add(JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, rightScroll).apply {
                resizeWeight = 1.0
                isContinuousLayout = true
                border = BorderFactory.createEmptyBorder()
            }, BorderLayout.CENTER)
        }
    }

    /** Refreshes the live preview and the action buttons as the user types. */
    private fun typed() {
        val s = source.text.trim()
        preview.text = if (s.isEmpty() || Regex("[=<>≤≥]").containsMatchIn(s)) " " else
            when (val r = tryEval(s, emptyMap(), units)) {
                is EvalResult.Ok -> "= " + exactFraction(r.value)
                is EvalResult.Err -> " "
            }
        val actions = actionsFor(s).take(4)
        actionRow.removeAll()
        actions.forEachIndexed { i, a ->
            val label = when (a) { Action.EVALUATE -> "= Evaluate"; Action.INEQUALITY -> "Solve"; else -> a.label }
            actionRow.add(NeonKey(label, if (i == 0) Neon.Green else Neon.Cyan, 18f, a.hint) { runEntry(a) }.apply {
                preferredSize = Dimension(80, 34)
                font = font.deriveFont(Font.BOLD, 13f)
                toolTipText = a.hint + if (i == 0) "  (Ctrl+Enter)" else ""
            })
        }
        actionRow.revalidate()
        actionRow.repaint()
    }

    /** Runs [a] on the input and adds the result to the feed as a card. */
    private fun runEntry(a: Action) {
        val src = source.text.trim()
        if (src.isEmpty() || running) return
        running = true
        val mode = units
        val number = problemNo.text.trim().let { if (it.isEmpty()) "" else "#$it" }
        object : SwingWorker<Work, Unit>() {
            override fun doInBackground() = runAction(a, src, mode)
            override fun done() {
                running = false
                val entry = try {
                    FeedEntry(src, a, get(), null, number)
                } catch (e: ExecutionException) {
                    FeedEntry(src, a, null, (e.cause as? MathError)?.message ?: "I couldn't work that out.", number)
                } catch (e: InterruptedException) {
                    FeedEntry(src, a, null, "The calculation was interrupted.", number)
                }
                entry.work?.let { w ->
                    if (a == Action.EVALUATE) {
                        (tryEval(src, angle = mode) as? EvalResult.Ok)?.let { KeypadHub.answer = it.value.toString() }
                    }
                    AppState.setResult(w.result)
                }
                feed.entries += entry
                if (source.text.trim() == src) source.text = ""
                // Do not discard a new problem or problem number typed while calculating.
                if ("#${problemNo.text.trim()}" == number) problemNo.text.trim().toIntOrNull()?.let { problemNo.text = (it + 1).toString() }
                saveHistory()
                rebuildFeed()
                SwingUtilities.invokeLater {
                    feed.scrollRectToVisible(Rectangle(0, feed.height - 1, 1, 1))
                }
                source.requestFocusInWindow()
            }
        }.execute()
    }

    private fun rebuildFeed() {
        feed.removeAll()
        if (feed.entries.isEmpty()) feed.add(emptyDesk())
        for (e in feed.entries) {
            feed.add(entryCard(e))
            feed.add(Box.createVerticalStrut(10))
        }
        feed.revalidate()
        feed.repaint()
    }

    private fun emptyDesk(): JComponent = JPanel().apply {
        layout = BoxLayout(this, BoxLayout.Y_AXIS)
        isOpaque = false
        border = BorderFactory.createEmptyBorder(30, 24, 20, 24)
        add(JLabel("Fennarith").apply { font = font.deriveFont(Font.BOLD, 40f); foreground = Ink.Chalk; alignmentX = 0f })
        add(JLabel("Type a problem. The answer comes with the reasoning.").apply {
            foreground = Ink.Muted; alignmentX = 0f
        })
        add(Box.createVerticalStrut(20))
        listOf(
            "2x + 3 = 11" to "a linear equation",
            "x^2 - 5x + 6 = 0" to "a quadratic, with steps",
            "x*sin(x)" to "differentiate it",
            "1/7" to "see the repeating decimal",
            "x^2*exp(3x)" to "integrate by parts",
            "sin(x)^2 + cos(x)^2" to "simplify an identity",
        ).forEach { (expr, why) ->
            add(SampleRow(expr, why) { source.text = expr; source.requestFocusInWindow() }.apply { alignmentX = 0f })
            add(Box.createVerticalStrut(8))
        }
    }

    private fun entryCard(e: FeedEntry): JComponent {
        val card = Card()
        card.layout = BoxLayout(card, BoxLayout.Y_AXIS)
        fun line(c: JComponent) { c.alignmentX = 0f; card.add(c) }
        line(JPanel(BorderLayout()).apply {
            isOpaque = false
            add(JLabel((if (e.number.isNotEmpty()) e.number + "  ·  " else "") + (e.work?.title ?: "Couldn't do that")).apply {
                foreground = if (e.error != null) Ink.Danger else Ink.Muted
                font = font.deriveFont(Font.BOLD, font.size2D * 0.85f)
            }, BorderLayout.CENTER)
            add(JPanel(FlowLayout(FlowLayout.TRAILING, 2, 0)).apply {
                isOpaque = false
                add(IconLink("✎", "Edit this problem") { source.text = e.input; source.requestFocusInWindow() })
                add(IconLink("✕", "Remove this line") { feed.entries.remove(e); saveHistory(); rebuildFeed() })
            }, BorderLayout.EAST)
            maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height)
        })
        val k = feedScale
        line(wrapText(e.input, Ink.Muted, 17f * k, Font.PLAIN))
        line(Box.createVerticalStrut(4) as JComponent)
        if (e.error != null) {
            line(wrapText(e.error, Ink.Danger, 17f * k, Font.PLAIN))
        } else {
            line(wrapText(e.work!!.result, Ink.Neon, 26f * k, Font.BOLD))
        }
        val work = e.work
        if (work != null && work.lines.isNotEmpty()) {
            val steps = wrapText(work.lines.mapIndexed { i, s -> "${i + 1}.  $s" }.joinToString("\n\n"), Ink.Chalk, 16f * k, Font.PLAIN)
            steps.isVisible = e.stepsOpen
            steps.border = BorderFactory.createEmptyBorder(6, 4, 2, 4)
            lateinit var toggle: LinkButton
            toggle = LinkButton(if (e.stepsOpen) "▾ Hide the steps" else "▸ Show the steps") {
                e.stepsOpen = !e.stepsOpen
                steps.isVisible = e.stepsOpen
                toggle.text = if (e.stepsOpen) "▾ Hide the steps" else "▸ Show the steps"
                card.revalidate()
                feed.revalidate()
            }
            line(toggle)
            line(steps)
        }
        if (work != null) line(answerButtons({ frame }) { e.input to work })
        if (work != null) {
            val mine = JTextField(e.myAnswer, 14).apply {
                font = font.deriveFont(16f)
                toolTipText = "Type the answer you got on paper"
            }
            val verdict = JLabel(e.verdict?.second ?: " ").apply {
                foreground = if (e.verdict?.first == true) Ink.Neon else Ink.Danger
                font = font.deriveFont(Font.BOLD)
            }
            val check = {
                e.myAnswer = mine.text
                e.verdict = checkAnswer(e.action, work, mine.text)
                verdict.text = e.verdict!!.second
                verdict.foreground = if (e.verdict!!.first) Ink.Neon else Ink.Danger
            }
            mine.addActionListener { check() }
            line(JPanel(BorderLayout(6, 0)).apply {
                isOpaque = false
                add(JLabel("My answer:"), BorderLayout.WEST)
                add(withMathClipboard(mine), BorderLayout.CENTER)
                add(PillButton("Check it", small = true) { check() }, BorderLayout.EAST)
                maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height)
            })
            line(verdict)
        }
        return card
    }

    private fun saveHistory() = Homework.save(feed.entries.map { Triple(it.number, it.action, it.input) })

    /** Brings back last session's problems, re-solved, so an interrupted night picks up where it stopped. */
    private fun loadHistory() {
        val saved = Homework.load()
        if (saved.isEmpty()) return
        object : SwingWorker<List<FeedEntry>, Unit>() {
            override fun doInBackground() = saved.map { (n, a, p) ->
                try { FeedEntry(p, a, runAction(a, p, units), null, n) }
                catch (e: Exception) { FeedEntry(p, a, null, (e as? MathError)?.message ?: "I couldn't work that out.", n) }
            }
            override fun done() {
                val restored = try { get() } catch (e: Exception) { return }
                feed.entries.addAll(0, restored)
                restored.lastOrNull()?.number?.removePrefix("#")?.toIntOrNull()?.let { problemNo.text = (it + 1).toString() }
                rebuildFeed()
            }
        }.execute()
    }

    private fun exportHomework() {
        if (feed.entries.isEmpty()) {
            JOptionPane.showMessageDialog(frame, "Solve a problem first, then save or print your homework.")
            return
        }
        try {
            val file = Homework.export(feed.entries.map { Triple(it.number, it.input, it.work) })
            val opened = try { java.awt.Desktop.getDesktop().open(file); true } catch (e: Exception) { false }
            JOptionPane.showMessageDialog(frame,
                "Saved your homework to:\n${file.absolutePath}" + if (opened) "\n\nIt's open in your browser: press Ctrl+P to print." else "",
                "Homework saved", JOptionPane.INFORMATION_MESSAGE)
        } catch (e: Exception) {
            JOptionPane.showMessageDialog(frame, "Couldn't save the homework file: ${e.message}")
        }
    }

    private fun tools(): JPanel {
        val selection = JComboBox(TOOLS.map { "${it.group} • ${it.name}" }.toTypedArray())
        val form = JPanel(GridBagLayout())
        val fields = mutableListOf<javax.swing.text.JTextComponent>()
        val choicesRef = arrayOfNulls<JComboBox<String>>(1)
        val pickRef = arrayOfNulls<JComboBox<String>>(1)
        toolsCurrent = {
            val tool = TOOLS[pickRef[0]!!.selectedIndex]
            val inputs = fields.map { it.text }
            val choice = choicesRef[0]?.selectedItem as? String ?: ""
            if (inputs.all { it.isBlank() }) null
            else StepTask(tool.name + ": " + inputs.filter { it.isNotBlank() }.joinToString(", ") { it.trim().replace("\n", " ") }) { tool.compute(inputs, choice) }
        }
        val choices = JComboBox<String>()
        choicesRef[0] = choices; pickRef[0] = selection
        val run = primaryButton("Calculate")
        val description = heading("")
        var toolAnswer: Pair<String, Work>? = null
        val answerBar = answerButtons({ frame }) { toolAnswer }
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
                val input = JTextArea(field.initial, if (field.multiline) 6 else 1, 22).apply { lineWrap = true }
                input.font = input.font.deriveFont(20f)
                input.margin = Insets(6, 8, 6, 8)
                if (!field.multiline) {
                    // Enter runs the tool from a one-line box; long expressions wrap and scroll.
                    input.inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "run")
                    input.actionMap.put("run", object : AbstractAction() {
                        override fun actionPerformed(event: ActionEvent) = run.doClick()
                    })
                }
                val component = withMathClipboard(input, scrollBox(input, 0))
                form.add(JLabel(field.label).apply { labelFor = input }, constraints(0, index))
                form.add(component, constraints(1, index).apply { fill = GridBagConstraints.HORIZONTAL; weightx = 1.0 })
                fields += input
            }
            form.add(JPanel(), constraints(0, tool.fields.size).apply { weighty = 1.0 })
            choices.model = DefaultComboBoxModel(tool.choices.toTypedArray())
            choices.isVisible = tool.choices.isNotEmpty()
            toolOutput.text = ""
            toolAnswer = null; answerBar.refresh()
            form.revalidate()
            form.repaint()
        }
        selection.addActionListener { update() }
        toolsRun = run
        toolsInput = { fields.firstOrNull() }
        KeypadHub.openTool = toolRequest@{ id, choice ->
            if (!run.isEnabled) {
                java.awt.Toolkit.getDefaultToolkit().beep()
                return@toolRequest
            }
            val index = TOOLS.indexOfFirst { it.id == id }
            if (index >= 0) {
                val typed = activeMathInput()?.text?.trim().orEmpty()
                selection.selectedIndex = index
                if (choice != null && choice in TOOLS[index].choices) choices.selectedItem = choice
                // Only expression-based tools accept an arbitrary expression from another page.
                if (typed.isNotEmpty() && id in setOf("explog", "inequality", "deriv2", "integral", "improper", "limit", "series", "radius", "taylor", "calc2app", "dec2frac", "frac2dec", "primes") && fields.isNotEmpty()) fields[0].text = typed
                tabs.selectedIndex = 1
                fields.firstOrNull()?.let { LastInput.target = it; it.requestFocusInWindow() }
            }
        }
        run.addActionListener {
            val tool = TOOLS[selection.selectedIndex]
            val inputs = fields.map { it.text }
            val choice = choices.selectedItem as? String ?: ""
            selection.isEnabled = false
            if (run.isEnabled) {
                toolAnswer = null; answerBar.refresh()
                val label = tool.name + ": " + inputs.joinToString(", ")
                val original = if (tool.id in setOf("deriv2", "integral", "improper", "limit", "taylor", "explog", "inequality")) inputs.firstOrNull() ?: label else label
                choices.isEnabled = false
                fields.forEach { it.isEditable = false }
                compute(run, toolOutput, { tool.compute(inputs, choice) }, onResult = { toolAnswer = original to it; answerBar.refresh() }, onDone = {
                    selection.isEnabled = true; choices.isEnabled = true; fields.forEach { it.isEditable = true }
                })
            }
        }
        update()
        return page(
            row(description),
            JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, titled(JPanel(BorderLayout()).apply {
                add(JScrollPane(toolOutput), BorderLayout.CENTER)
                add(JPanel(BorderLayout()).apply {
                    isOpaque = false
                    add(answerBar, BorderLayout.CENTER)
                    add(JPanel(FlowLayout(FlowLayout.TRAILING, 6, 2)).apply { isOpaque = false; add(clearTextButton("Clear the result") { toolOutput.text = ""; toolAnswer = null; answerBar.refresh() }) }, BorderLayout.SOUTH)
                }, BorderLayout.SOUTH)
            }, "Result")).apply {
                resizeWeight = 0.5
                // Start with an even split; the keypad would otherwise push the result pane narrow.
                addComponentListener(object : java.awt.event.ComponentAdapter() {
                    var done = false
                    override fun componentResized(e: java.awt.event.ComponentEvent) {
                        if (!done && width > 0) { done = true; setDividerLocation(0.5) }
                    }
                })
            },
            Keypad(compact = true, toolsNumberPad = true),
        )
    }

    private fun graphTab(): JPanel {
        val plot = primaryButton("Plot")
        graphPlot = plot
        val answerBar = answerButtons({ frame }) { graphAnswer }
        graphAnswerBar = answerBar
        val draw = {
            val mode = if (graphAngle.selectedIndex == 1) Angle.DEG else Angle.RAD
            drawGraph(graphInput.text.split(';'), mode)
        }
        plot.addActionListener { draw() }
        // Enter plots; the box still grows a scrollbar for long lists of functions.
        graphInput.inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "plot")
        graphInput.actionMap.put("plot", object : AbstractAction() {
            override fun actionPerformed(event: ActionEvent) = draw()
        })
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
                    withMathClipboard(graphInput, scrollBox(graphInput, 640)), graphAngle), BorderLayout.NORTH)
                // The graph needs the height, so the keyboard floats here instead of docking.
                add(row(plot, zoomIn, zoomOut, reset,
                    PillButton("Pop Out Math Keyboard ⧉") { LastInput.target = graphInput; graphInput.requestFocusInWindow(); KeypadHub.popOut() }.apply {
                    toolTipText = "Open the math keyboard in its own window"
                }), BorderLayout.SOUTH)
            },
            graph, JPanel(BorderLayout()).apply {
                add(graphStatus, BorderLayout.NORTH)
                add(JPanel(BorderLayout()).apply {
                    isOpaque = false
                    add(answerBar, BorderLayout.CENTER)
                    add(JPanel(FlowLayout(FlowLayout.TRAILING, 6, 2)).apply { isOpaque = false; add(clearTextButton("Clear the graph answer text") { graphStatus.text = " "; graphAnswer = null; answerBar.refresh() }) }, BorderLayout.SOUTH)
                }, BorderLayout.SOUTH)
            },
        )
    }

    private fun plotAnswer(input: String?, work: Work) {
        val answer = answerGraph(input, work)
        val original = originalProblemGraph(input)
        val dialog = JDialog(frame, "Choose what to graph", true)
        val content = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            border = BorderFactory.createEmptyBorder(16, 18, 16, 18)
            add(JLabel("Choose a graphing option").apply {
                font = font.deriveFont(Font.BOLD, 18f)
                alignmentX = 0f
            })
            add(Box.createVerticalStrut(12))
            fun option(title: String, detail: String, expressions: List<String>?) {
                val button = PillButton(title, primary = title == "Plot the Graph of this Answer") {
                    if (expressions != null) {
                        dialog.dispose()
                        showGraph(expressions)
                    }
                }.apply {
                    isEnabled = expressions != null
                    toolTipText = if (expressions == null) "Not supported by the current function graphing engine for this result." else detail
                    alignmentX = 0f
                    maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height)
                }
                add(button)
                add(JLabel(if (expressions == null) "$detail (Unavailable for this problem)" else detail).apply {
                    foreground = Ink.Muted
                    font = font.deriveFont(12f)
                    alignmentX = 0f
                })
                add(Box.createVerticalStrut(12))
            }
            option("Plot the Graph of this Answer", "Graph only the calculated solution.", answer)
            option("Plot Original Problem", "Graph the original mathematical expression.", original)
            val comparison = if (original != null && answer != null && original.size + answer.size <= 4)
                original + answer else null
            option("Compare Problem and Answer", "Display both functions in different colors.", comparison)
            add(PillButton("Cancel", small = true) { dialog.dispose() }.apply { alignmentX = 0f })
        }
        dialog.contentPane.add(content)
        dialog.rootPane.registerKeyboardAction({ dialog.dispose() }, KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW)
        dialog.defaultCloseOperation = JDialog.DISPOSE_ON_CLOSE
        dialog.pack()
        dialog.setLocationRelativeTo(frame)
        dialog.isVisible = true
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
        val windows = graphEntries.map { autoWindow(it, angle = mode) }.filter { it.hasUsableBounds() }
        fittedWindow = if (windows.isEmpty()) Window.STANDARD else Window(
            windows.minOf { it.xMin }, windows.maxOf { it.xMax },
            windows.minOf { it.yMin }, windows.maxOf { it.yMax }
        )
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
        graphAnswer = graphEntries.takeIf { it.isNotEmpty() && curves.all { c -> c.error == null } }?.let { entries ->
            val input = entries.joinToString("; ")
            input to Work("Graph", listOf("Plot the entered functions of x using the selected angle mode."), input, Plots(entries, "x", "y", Plots.Frame.CURVES))
        }
        graphAnswerBar?.refresh()
        graphStatus.text = curves.mapNotNull { it.error }.firstOrNull()
            ?: "x from ${prettyNum(window.xMin)} to ${prettyNum(window.xMax)}   ·   y from ${prettyNum(window.yMin)} to ${prettyNum(window.yMax)}"
    }

    /** Settings: the Microsoft Store license, Restore purchase, updates and About. */
    private fun settings(): JPanel {
        val status = JTextArea().apply {
            isEditable = false; lineWrap = true; wrapStyleWord = true; isOpaque = false
            font = font.deriveFont(18f)
        }
        fun refresh() { status.text = store.statusText() }
        val restore = primaryButton("Restore purchase").apply {
            toolTipText = "Bought Fennarith already? Ask Microsoft Store to confirm your purchase again."
            addActionListener { store.restorePurchase { text -> refresh(); JOptionPane.showMessageDialog(frame, text, "Fennarith · Restore purchase", JOptionPane.INFORMATION_MESSAGE) } }
        }
        val updates = bigButton("Check for updates").apply {
            addActionListener { store.checkForUpdatesNow { text -> JOptionPane.showMessageDialog(frame, text, "Fennarith updates", JOptionPane.INFORMATION_MESSAGE) } }
        }
        val about = bigButton("About").apply { addActionListener { showAbout() } }
        val panel = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            border = BorderFactory.createEmptyBorder(20, 24, 20, 24)
            fun section(title: String) = add(heading(title).apply { alignmentX = 0f; border = BorderFactory.createEmptyBorder(14, 0, 6, 0) })
            section("Microsoft Store license")
            add(status.apply { alignmentX = 0f; maximumSize = Dimension(1200, 70) })
            add(row(restore, updates).apply { alignmentX = 0f })
            section("Display")
            val places = JSpinner(SpinnerNumberModel(AppState.precision, 0, 15, 1)).apply {
                addChangeListener { AppState.precision = value as Int; AppState.statusListener() }
            }
            add(row(JLabel("Decimal places on the Calculator page:"), places).apply { alignmentX = 0f })
            section("About Fennarith")
            add(JLabel("Privacy, open-source licences and support.").apply { alignmentX = 0f })
            add(row(about).apply { alignmentX = 0f })
            add(Box.createVerticalGlue())
        }
        // The status can change after a check; show the latest whenever Settings opens.
        tabs.addChangeListener { if (tabs.selectedComponent == panel) refresh() }
        refresh()
        return panel
    }

    private fun showAbout() {
        val dialog = JDialog(frame, "About Fennarith", true)
        val text = JEditorPane("text/html", ABOUT_HTML).apply {
            isEditable = false
            putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, true)
            font = font.deriveFont(16f)
            caretPosition = 0
            addHyperlinkListener { e ->
                if (e.eventType == javax.swing.event.HyperlinkEvent.EventType.ACTIVATED) openStore(e.url?.toString() ?: e.description)
            }
        }
        val close = primaryButton("Close").apply { addActionListener { dialog.dispose() } }
        dialog.contentPane.add(JPanel(BorderLayout(0, 10)).apply {
            border = BorderFactory.createEmptyBorder(16, 16, 12, 16)
            add(JScrollPane(text).apply {
                verticalScrollBarPolicy = JScrollPane.VERTICAL_SCROLLBAR_ALWAYS
                horizontalScrollBarPolicy = JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
            }, BorderLayout.CENTER)
            add(JPanel(FlowLayout(FlowLayout.TRAILING)).apply { add(close) }, BorderLayout.SOUTH)
        })
        dialog.rootPane.defaultButton = close
        dialog.setSize(680, 600)
        dialog.setLocationRelativeTo(frame)
        dialog.isVisible = true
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

private val ABOUT_HTML = """
<h2>Fennarith Algebra Solver Pro</h2>
<p>Algebra, calculus and college math solver with worked steps<br>
Copyright &copy; 2026 David Roark.<br>
Licensed under the GNU General Public License v3.0 (GPL-3.0). This program comes
with ABSOLUTELY NO WARRANTY. Source code:
<a href="https://github.com/CodeProSpecialist/Fennarith-for-Windows-Store-newest-version">github.com/CodeProSpecialist/Fennarith-for-Windows-Store-newest-version</a></p>

<h3>Privacy and data storage</h3>
<p>Everything you type and every answer stays on your computer. Fennarith never
uploads, transmits or shares your problems, answers or settings. It sends no
analytics, telemetry, crash reports or usage statistics, and the developer
receives no data about you.</p>

<h3>Network connections</h3>
<p>Fennarith solves every problem offline. Its only connection is to
<b>Microsoft Store</b>, to check your license and free trial, restore a purchase,
and check for Fennarith updates. These are handled by Microsoft under the
Microsoft Privacy Statement.</p>

<h3>Free trial</h3>
<p>The Microsoft Store version includes a 30-day free trial with every feature.
Buy Fennarith in Microsoft Store to keep using it after the trial. Already
bought it? Use Restore purchase in Settings.</p>

<h3>Open-source software included in this build</h3>
<ul>
<li><b>Symja</b> (matheclipse-core 3.2.0) &ndash; math engine &ndash; GPL-3.0 &ndash;
<a href="https://github.com/axkr/symja_android_library">github.com/axkr/symja_android_library</a></li>
<li>Kotlin standard library &ndash; Apache 2.0 &ndash; kotlinlang.org</li>
<li>OpenJDK runtime &ndash; GPL v2 with the Classpath Exception &ndash; openjdk.org</li>
</ul>
<p>Full license texts are available from each project's website.</p>

<h3>Questions or support</h3>
<p>davidroark.softwarehelpdesk@outlook.com<br>
Privacy policy: <a href="https://codeprospecialist.github.io/fennarith-windows/privacy.html">codeprospecialist.github.io/fennarith-windows/privacy.html</a></p>
"""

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

internal fun Window.hasUsableBounds() =
    width.isFinite() && height.isFinite() && width > 0 && height > 0

/** 1/4 inch in Java's logical pixels (96 per inch; Windows display scaling is applied on top). */
internal const val QUARTER_INCH = 24

internal fun outputArea() = JTextArea().apply {
    isEditable = false
    lineWrap = true
    wrapStyleWord = true
    font = font.deriveFont(19f)
    margin = Insets(16, 18, 16, 18)
}

/** Screen size class: 1024 × 768 and similar get a tighter layout. */
internal object Screen {
    /** The window is at most 768 pixels tall, so the compact layout always applies at that height or less. */
    val small: Boolean = try {
        minOf(768, (GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds.height * 0.96).toInt()) < 900
    } catch (e: Exception) { true }
}

/** Enlarges every default font so the whole window is easy to read. */
internal fun scaleFonts(factor: Float) {
    val defaults = UIManager.getLookAndFeelDefaults()
    for (key in defaults.keys.toList()) {
        val value = defaults[key]
        if (value is java.awt.Font) {
            UIManager.put(key, javax.swing.plaf.FontUIResource(value.deriveFont(maxOf(value.size2D * factor, 15f))))
        }
    }
}

internal fun bigButton(text: String) = JButton(text).apply {
    margin = Insets(8, 16, 8, 16)
}

internal fun primaryButton(text: String) = bigButton(text).apply {
    font = font.deriveFont(Font.BOLD)
}

internal fun heading(text: String, small: Boolean = false) = JLabel(text).apply {
    font = if (small) font.deriveFont(Font.ITALIC) else font.deriveFont(Font.BOLD, font.size2D * 1.1f)
}

internal fun titled(component: JComponent, title: String) = component.apply {
    border = BorderFactory.createTitledBorder(title)
}

/** The text box the user last typed in, so keypad buttons know where to insert. */
internal object LastInput {
    var target: javax.swing.text.JTextComponent? = null

    init {
        java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().addPropertyChangeListener("permanentFocusOwner") { e ->
            val c = e.newValue as? javax.swing.text.JTextComponent
            if (c != null && c.isEditable) target = c
        }
    }
}

/** The Android light palette ("scheme A"), so both apps look like one product. */
internal object Ink {
    val Void = Color(0xF1, 0xF3, 0xF1)
    val Desk = Color(0xFB, 0xFC, 0xFB)
    val Panel = Color.WHITE
    val KeyEdge = Color(0xCD, 0xD2, 0xCE)
    val Rule = Color(0xDD, 0xE4, 0xDF)
    val Chalk = Color(0x12, 0x15, 0x12)
    val Muted = Color(0x4A, 0x57, 0x50)
    val Neon = Color(0x0F, 0x6E, 0x56)
    val NeonDim = Color(0x0B, 0x52, 0x40)
    val Danger = Color(0xB3, 0x26, 0x1E)
    val KeyDigit = Color.WHITE
    val KeyDigitInk = Color(0x12, 0x15, 0x12)
    val KeyOperator = Color(0xE8, 0xEA, 0xE8)
    val KeyOperatorInk = Color(0x3A, 0x40, 0x3C)
    val KeyBuild = Color(0xE1, 0xF5, 0xEE)
    val KeyBuildInk = Color(0x0F, 0x6E, 0x56)
    val KeyBuildEdge = Color(0xB4, 0xDC, 0xCB)
    val KeyShadow = Color(0xCD, 0xD2, 0xCE)
    val Pop = Color(255, 205, 40)
}

internal class FeedEntry(val input: String, val action: Action, val work: Work?, val error: String?, val number: String = "") {
    var stepsOpen = false
    var myAnswer = ""
    var verdict: Pair<Boolean, String>? = null
}

/** Holds a panel in a scroll pane at the pane's width, so it scrolls up and down only. */
internal class WidthTracking(content: JComponent) : JPanel(BorderLayout()), Scrollable {
    init { add(content, BorderLayout.CENTER); background = Ink.Void }
    override fun getPreferredScrollableViewportSize(): Dimension = preferredSize
    override fun getScrollableUnitIncrement(r: Rectangle, o: Int, d: Int) = 24
    override fun getScrollableBlockIncrement(r: Rectangle, o: Int, d: Int) = r.height - 40
    override fun getScrollableTracksViewportWidth() = true
    // Fill the height when there is room; scroll when there is not.
    override fun getScrollableTracksViewportHeight() = parent is JViewport && parent.height > preferredSize.height
}

/** The answer feed: a column that tracks the viewport width so text wraps instead of scrolling sideways. */
internal class FeedPanel : JPanel(), Scrollable {
    val entries = mutableListOf<FeedEntry>()
    init {
        layout = BoxLayout(this, BoxLayout.Y_AXIS)
        background = Ink.Desk
        border = BorderFactory.createEmptyBorder(12, 12, 12, 12)
    }
    override fun getPreferredScrollableViewportSize(): Dimension = preferredSize
    override fun getScrollableUnitIncrement(r: Rectangle, o: Int, d: Int) = 24
    override fun getScrollableBlockIncrement(r: Rectangle, o: Int, d: Int) = r.height - 40
    override fun getScrollableTracksViewportWidth() = true
    override fun getScrollableTracksViewportHeight() = false
}

internal fun antialias(g: Graphics): Graphics2D = (g.create() as Graphics2D).apply {
    setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
}

/** A white rounded card with a hairline border, like the Android entry cards. */
internal class Card : JPanel() {
    init {
        isOpaque = false
        border = BorderFactory.createEmptyBorder(12, 14, 10, 14)
        alignmentX = 0f
    }
    override fun getMaximumSize(): Dimension = Dimension(Int.MAX_VALUE, preferredSize.height)
    override fun paintComponent(g: Graphics) {
        val g2 = antialias(g)
        g2.color = Ink.Panel
        g2.fillRoundRect(0, 0, width - 1, height - 1, 22, 22)
        g2.color = Ink.Rule
        g2.drawRoundRect(0, 0, width - 1, height - 1, 22, 22)
        g2.dispose()
    }
}

internal class RoundBorder(val color: Color, val thickness: Int, val radius: Int) : javax.swing.border.AbstractBorder() {
    override fun paintBorder(c: java.awt.Component, g: Graphics, x: Int, y: Int, w: Int, h: Int) {
        val g2 = antialias(g)
        g2.color = color
        g2.stroke = java.awt.BasicStroke(thickness.toFloat())
        g2.drawRoundRect(x + thickness / 2, y + thickness / 2, w - thickness, h - thickness, radius, radius)
        g2.dispose()
    }
    override fun getBorderInsets(c: java.awt.Component) = Insets(thickness + 2, thickness + 2, thickness + 2, thickness + 2)
}

/** Read-only wrapping text that can be selected and copied. */
internal fun wrapText(text: String, color: Color, size: Float, style: Int) = JTextArea(text).apply {
    isEditable = false
    lineWrap = true
    wrapStyleWord = true
    isOpaque = false
    foreground = color
    font = font.deriveFont(style, size)
    border = BorderFactory.createEmptyBorder(2, 0, 2, 0)
}

/** A rounded button painted by hand, so it looks the same on every Windows theme. */
internal open class PillButton(
    text: String,
    private val primary: Boolean = false,
    small: Boolean = false,
    private val fill: Color? = null,
    onClick: () -> Unit,
) : JButton(text) {
    init {
        isFocusable = false
        isContentAreaFilled = false
        isBorderPainted = false
        isOpaque = false
        isRolloverEnabled = true
        foreground = if (primary) Color.WHITE else Ink.Chalk
        font = font.deriveFont(if (primary) Font.BOLD else Font.PLAIN, if (small) font.size2D * 0.85f else font.size2D)
        border = BorderFactory.createEmptyBorder(if (small) 5 else 9, if (small) 12 else 14, if (small) 5 else 9, if (small) 12 else 14)
        addActionListener { onClick() }
    }
    override fun paintComponent(g: Graphics) {
        val g2 = antialias(g)
        val base = fill ?: if (primary) Ink.Neon else Ink.Panel
        g2.color = when {
            model.isPressed -> base.darker()
            model.isRollover -> if (primary || fill != null) base.brighter() else Color(0xF0, 0xF5, 0xF2)
            else -> base
        }
        g2.fillRoundRect(0, 0, width - 1, height - 1, 18, 18)
        if (!primary && fill == null) {
            g2.color = Ink.KeyEdge
            g2.drawRoundRect(0, 0, width - 1, height - 1, 18, 18)
        }
        g2.dispose()
        super.paintComponent(g)
    }
}

internal class LinkButton(text: String, onClick: () -> Unit) : JButton(text) {
    init {
        isFocusable = false; isContentAreaFilled = false; isBorderPainted = false; isOpaque = false
        foreground = Ink.Neon
        font = font.deriveFont(Font.BOLD, font.size2D * 0.9f)
        border = BorderFactory.createEmptyBorder(4, 0, 4, 0)
        cursor = java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR)
        addActionListener { onClick() }
    }
}

internal class IconLink(text: String, tip: String, onClick: () -> Unit) : JButton(text) {
    init {
        isFocusable = false; isContentAreaFilled = false; isBorderPainted = false; isOpaque = false
        foreground = Ink.Muted
        toolTipText = tip
        getAccessibleContext().accessibleName = tip
        border = BorderFactory.createEmptyBorder(2, 8, 2, 8)
        cursor = java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR)
        addActionListener { onClick() }
    }
}

/** Two or more joined pills, one selected: the DEG/RAD switch from Android. */
internal class SegmentToggle(labels: List<String>, onPick: (Int) -> Unit) : JPanel(java.awt.GridLayout(1, 0, 3, 0)) {
    private val buttons = mutableListOf<PillButton>()
    var selected = 0
        private set
    init {
        isOpaque = false
        labels.forEachIndexed { i, l ->
            buttons += object : PillButton(l, small = true, onClick = { select(i); onPick(i) }) {
                override fun paintComponent(g: Graphics) {
                    val on = i == selected
                    foreground = if (on) Color.WHITE else Ink.Muted
                    val g2 = antialias(g)
                    g2.color = if (on) Ink.Neon else Ink.Panel
                    g2.fillRoundRect(0, 0, width - 1, height - 1, 16, 16)
                    g2.color = if (on) Ink.Neon else Ink.KeyEdge
                    g2.drawRoundRect(0, 0, width - 1, height - 1, 16, 16)
                    g2.dispose()
                    paintLabel(g)
                }
            }
        }
        buttons.forEach { add(it) }
    }
    fun select(i: Int) { selected = i; repaint() }
}

/** Paints only the label of a button, for buttons that draw their own face. */
internal fun JButton.paintLabel(g: Graphics) {
    val g2 = antialias(g)
    g2.font = font
    g2.color = foreground
    val fm = g2.fontMetrics
    val w = fm.stringWidth(text)
    g2.drawString(text, (width - w) / 2, (height - fm.height) / 2 + fm.ascent)
    g2.dispose()
}

/** One clickable sample problem on the empty desk. */
internal class SampleRow(expr: String, why: String, onPick: () -> Unit) : JPanel(BorderLayout(12, 0)) {
    init {
        isOpaque = false
        border = BorderFactory.createEmptyBorder(12, 16, 12, 16)
        add(JLabel(expr).apply { foreground = Ink.Neon; font = font.deriveFont(Font.BOLD, 19f) }, BorderLayout.CENTER)
        add(JLabel(why).apply { foreground = Ink.Muted }, BorderLayout.EAST)
        cursor = java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR)
        toolTipText = "Put $expr in the input box"
        addMouseListener(object : java.awt.event.MouseAdapter() {
            override fun mouseClicked(e: java.awt.event.MouseEvent) = onPick()
        })
    }
    override fun getMaximumSize(): Dimension = Dimension(Int.MAX_VALUE, preferredSize.height)
    override fun paintComponent(g: Graphics) {
        val g2 = antialias(g)
        g2.color = Ink.Panel
        g2.fillRoundRect(0, 0, width - 1, height - 1, 20, 20)
        g2.color = Ink.Rule
        g2.drawRoundRect(0, 0, width - 1, height - 1, 20, 20)
        g2.dispose()
    }
}

/**
 * A key with a 2 px darker bottom edge, the detail that makes the Android
 * pad read as physical buttons rather than flat tiles.
 */
internal class PhysicalKey(label: String, private val face: Color, private val edge: Color, ink: Color, size: Float, onClick: () -> Unit) : JButton(label) {
    init {
        isFocusable = false; isContentAreaFilled = false; isBorderPainted = false; isOpaque = false
        isRolloverEnabled = true
        foreground = ink
        font = font.deriveFont(Font.BOLD, if (label.length > 4) size * 0.78f else size)
        margin = Insets(0, 0, 0, 0)
        addActionListener { onClick() }
    }
    override fun paintComponent(g: Graphics) {
        val g2 = antialias(g)
        val pressed = model.isPressed
        g2.color = edge
        g2.fillRoundRect(0, 0, width - 1, height - 1, 12, 12)
        val f = when { pressed -> face.darker(); model.isRollover -> blend(face, Color.WHITE); else -> face }
        g2.color = f
        g2.fillRoundRect(0, if (pressed) 2 else 0, width - 1, height - 3, 12, 12)
        g2.color = Ink.KeyEdge
        g2.drawRoundRect(0, if (pressed) 2 else 0, width - 1, height - 3, 12, 12)
        g2.dispose()
        paintLabel(g)
    }
    private fun blend(a: Color, b: Color) = Color((a.red * 3 + b.red) / 4, (a.green * 3 + b.green) / 4, (a.blue * 3 + b.blue) / 4)
}

/** Hooks the keypad uses to reach the rest of the window. */
internal object KeypadHub {
    var owner: JFrame? = null
    var activeInput: () -> javax.swing.text.JTextComponent? = { LastInput.target }
    var calculate: () -> Unit = {}
    var setAction: (Action) -> Unit = {}
    var openTool: (String, String?) -> Unit = { _, _ -> }
    var answer: String? = null
    val docked = mutableListOf<Keypad>()
    var floating: JDialog? = null
    var floatingPad: Keypad? = null
    /** The problem box the keyboard's tools write into (never a fraction box). */
    var mainTarget: javax.swing.text.JTextComponent? = null

    fun rememberTarget() {
        mainTarget = activeInput()?.takeIf { it.getClientProperty("fraction") == null && it.isShowing && it.isEditable }
    }

    /** Puts text into the problem at its cursor, replacing any selection. */
    fun insertMain(text: String) {
        val t = mainTarget?.takeIf { it.isShowing && it.isEditable } ?: activeInput()?.takeIf { it.isShowing && it.isEditable } ?: return
        t.replaceSelection(text)
        t.requestFocusInWindow()
    }

    /** Type a fraction: pops the keyboard out if needed and opens the numerator and denominator boxes. */
    fun typeFraction() {
        rememberTarget()
        if (floatingPad == null) popOut()
        floatingPad?.openFraction()
    }

    /**
     * Fraction to Decimal / Decimal to Fraction: pops the keyboard out if needed and
     * expands it to show the numerator, denominator and decimal boxes. The selection
     * (or the whole problem box) is loaded into the boxes when it fits.
     */
    fun convert(toDecimal: Boolean) {
        rememberTarget()
        val t = mainTarget?.takeIf { it.isShowing && it.isEditable }
        val picked = t?.selectedText?.takeIf { it.isNotBlank() }
        val src = (picked ?: t?.text ?: "").trim()
        // Insert later replaces what was converted: the selection, or the whole box.
        convertSpan = when {
            t == null || src.isEmpty() -> null
            picked != null -> Triple(t, t.selectionStart, t.selectionEnd)
            else -> Triple(t, 0, t.document.length)
        }
        convertOriginal = picked ?: t?.text
        if (floatingPad == null) popOut()
        floatingPad?.openConvert(toDecimal, src)
    }

    /** Puts a conversion result back: over the selection if there was one, otherwise at the cursor. */
    fun insertConverted(text: String) {
        val span = convertSpan
        convertSpan = null
        if (span != null) {
            val (t, from, to) = span
            val still = runCatching { t.document.getText(from, to - from) }.getOrNull()
            if (t.isShowing && t.isEditable && still != null && still == convertOriginal) {
                t.select(from, to)
                t.replaceSelection(text)
                t.requestFocusInWindow()
                return
            }
        }
        insertMain(text)
    }
    private var convertSpan: Triple<javax.swing.text.JTextComponent, Int, Int>? = null
    private var convertOriginal: String? = null

    /** Paste a Formula: every formula from the Formulas page; Use pastes it at the cursor. */
    fun pasteFormula() {
        rememberTarget()
        val d = JDialog(owner, "Paste a Formula", false)
        d.isAlwaysOnTop = true
        d.contentPane.add(referenceSheet(FORMULAS_HTML) { insertMain(it) })
        d.setSize(760, 640)
        d.setLocationRelativeTo(owner)
        d.isVisible = true
    }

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
            val gc = owner?.graphicsConfiguration
            val bounds = gc?.bounds ?: java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
            val insets = gc?.let { java.awt.Toolkit.getDefaultToolkit().getScreenInsets(it) } ?: Insets(0, 0, 0, 0)
            val usableWidth = bounds.width - insets.left - insets.right
            val usableHeight = bounds.height - insets.top - insets.bottom
            setSize(minOf(1330, usableWidth.coerceAtLeast(1)), minOf(488 + 6 * QUARTER_INCH, usableHeight.coerceAtLeast(1)))
            val o = owner
            if (o != null) setLocationRelativeTo(o)
            addWindowListener(object : java.awt.event.WindowAdapter() {
                override fun windowClosed(e: java.awt.event.WindowEvent) = dockBack()
            })
        }
        floating = dialog
        floatingPad = pad
        docked.forEach { it.isVisible = false; relayout(it) }
        dialog.isVisible = true
    }

    fun dockBack() {
        floating?.let { val d = it; floating = null; floatingPad = null; if (d.isDisplayable) d.dispose() }
        docked.forEach { it.isVisible = true; relayout(it) }
    }

    /** Lets neighbouring panes take, or give back, the keyboard's space. */
    private fun relayout(pad: Keypad) {
        pad.parent?.revalidate()
        (SwingUtilities.getAncestorOfClass(JSplitPane::class.java, pad) as? JSplitPane)?.let { split ->
            if (split.orientation == JSplitPane.VERTICAL_SPLIT) SwingUtilities.invokeLater { split.resetToPreferredSizes() }
        }
    }
}

/**
 * The math keyboard. The first five pads are the Android app's pads, key for
 * key and colour for colour: structure keys tinted green in the left rail,
 * operators grey down the right, digits white. Four more pads carry the rest
 * of a scientific calculator: f(x), calculus tools, constants and units.
 * Keys type into the box last clicked and never take focus.
 */
internal class Keypad(compact: Boolean = false, private val floating: Boolean = false, private val embedded: Boolean = false, private val toolsNumberPad: Boolean = false) : JPanel(BorderLayout(0, 6)) {
    private fun fractionBox() = JTextArea(1, 18).apply {
        lineWrap = true
        font = font.deriveFont(20f)
        margin = Insets(4, 8, 4, 8)
        putClientProperty("fraction", true)
        (document as? javax.swing.text.AbstractDocument)?.documentFilter = object : javax.swing.text.DocumentFilter() {
            override fun insertString(fb: FilterBypass, offset: Int, string: String?, attr: javax.swing.text.AttributeSet?) =
                replace(fb, offset, 0, string, attr)
            override fun replace(fb: FilterBypass, offset: Int, length: Int, text: String?, attrs: javax.swing.text.AttributeSet?) {
                val clean = (text ?: "").replace("\n", "")
                val room = 35 - (fb.document.length - length)
                if (room >= 0) fb.replace(offset, length, clean.take(room), attrs)
            }
        }
    }
    private val numerator = fractionBox()
    private val denominator = fractionBox()
    private val decimalBox = fractionBox()
    private var lastFraction: JTextArea = numerator
    private val fractionTitle = JLabel("Type a fraction")
    private val decimalLabel = JLabel("Decimal")
    private val decimalRow = mutableListOf<Component>()
    private val status = JLabel(" ")
    /** null: plain fraction entry; true: fraction to decimal; false: decimal to fraction. */
    internal var convertMode: Boolean? = null
        private set
    private var lastWork: Work? = null
    private var lastSource = ""
    private val convertButton = PillButton("Convert", primary = true, small = true) { runConvert() }
    private val copyButton = PillButton("📋 Copy fraction", small = true) { panelText()?.let { copyText(it) } }
    private val stepsButton = PillButton("Steps", small = true) {
        val w = lastWork ?: return@PillButton
        KeypadHub.owner?.let { showStepByStep(it, if (convertMode == true) "Fraction to Decimal" else "Decimal to Fraction", lastSource, w) }
    }
    internal val numeratorBox get() = numerator
    internal val denominatorBox get() = denominator
    internal val decimalField get() = decimalBox
    internal val statusText: String get() = status.text
    private val fraction = JPanel(GridBagLayout()).apply {
        isOpaque = false
        isVisible = false
    }

    /** Shows the numerator and denominator boxes at the top of the floating keyboard. */
    fun openFraction() {
        if (!floating) return
        setMode(null)
        expand()
        SwingUtilities.invokeLater { numerator.requestFocusInWindow() }
    }

    /**
     * Expands the keyboard to show the numerator, denominator and decimal boxes for a conversion.
     * [source] is loaded into the matching boxes when it is a fraction (or a decimal).
     */
    fun openConvert(toDecimal: Boolean, source: String) {
        if (!floating) return
        setMode(toDecimal)
        status.text = " "; lastWork = null
        val src = source.trim()
        val frac = Regex("^\\(?\\s*([-+−]?\\s*\\d+(?:\\s+\\d+)?)\\s*\\)?\\s*/\\s*\\(?\\s*([-+−]?\\s*\\d+)\\s*\\)?$").find(src)
        if (toDecimal) {
            decimalBox.text = ""
            if (frac != null) { numerator.text = frac.groupValues[1].trim(); denominator.text = frac.groupValues[2].trim() }
            else if (src.isNotEmpty()) { numerator.text = ""; denominator.text = "" }
        } else {
            numerator.text = ""; denominator.text = ""
            if (src.isNotEmpty() && frac == null) decimalBox.text = src.take(35)
        }
        expand()
        val ready = if (toDecimal) numerator.text.isNotBlank() && denominator.text.isNotBlank() else decimalBox.text.isNotBlank()
        if (ready) runConvert()
        SwingUtilities.invokeLater { (if (toDecimal) numerator else decimalBox).requestFocusInWindow() }
    }

    private fun setMode(mode: Boolean?) {
        convertMode = mode
        fractionTitle.text = when (mode) { null -> "Type a fraction"; true -> "Fraction to Decimal"; false -> "Decimal to Fraction" }
        decimalLabel.text = when (mode) { null -> "Fraction"; false -> "Decimal"; true -> "= Decimal" }
        // Plain fraction entry: the third box shows the fraction as one line, ready to copy.
        decimalRow.forEach { it.isVisible = true }
        decimalBox.isEditable = mode != null
        copyButton.text = if (mode == true) "📋 Copy decimal" else "📋 Copy fraction"
        if (mode == null) showFraction()
        convertButton.isVisible = mode != null
        stepsButton.isVisible = mode != null
        convertButton.text = when (mode) { false -> "Convert to fraction"; else -> "Convert to decimal" }
        status.isVisible = mode != null
    }

    /** Converts what is in the boxes and fills the other side. Problems show on the keyboard, not in a pop-up. */
    internal fun runConvert() {
        val toDecimal = convertMode ?: return
        try {
            if (toDecimal) {
                val n = numerator.text.trim(); val d = denominator.text.trim()
                if (n.isEmpty() || d.isEmpty()) { status.text = "Type a numerator and a denominator, like 3 over 8."; return }
                lastSource = "$n/$d"
                val w = fractionToDecimal(lastSource)
                decimalBox.text = w.result
                lastWork = w
            } else {
                val x = decimalBox.text.trim()
                if (x.isEmpty()) { status.text = "Type a decimal like 0.375 or a repeat like 0.(3)."; return }
                lastSource = x
                val w = decimalToFraction(x)
                val parts = w.result.split("/")
                numerator.text = parts[0]
                denominator.text = parts.getOrElse(1) { "1" }
                lastWork = w
            }
            status.text = "$lastSource = ${lastWork!!.result}"
        } catch (e: Exception) {
            lastWork = null
            status.text = e.message ?: "That can't be converted."
        }
    }

    /** In plain fraction entry, mirrors the numerator and denominator as a/b in the third box. */
    private fun showFraction() {
        if (convertMode == null) decimalBox.text = fractionText() ?: ""
    }

    /** Empties the numerator, denominator and decimal boxes and the result line. */
    internal fun clearBoxes() {
        numerator.text = ""; denominator.text = ""; decimalBox.text = ""
        status.text = " "; lastWork = null; lastSource = ""
        SwingUtilities.invokeLater { (if (convertMode == false) decimalBox else numerator).requestFocusInWindow() }
    }

    /** What Insert and Copy use: the result of the conversion, or the typed fraction. */
    private fun panelText(): String? = when (convertMode) {
        true -> decimalBox.text.trim().takeIf { it.isNotEmpty() }
        else -> fractionText()
    }

    /** How much taller the keyboard window was made to fit the boxes; given back by Close. */
    private var grownBy = 0

    /**
     * Opens the expanded text area above the keys and makes the keyboard window taller by
     * the area's height, so the keys keep their size. The area stays open, even when you
     * switch between Type a fraction, Fraction to Decimal and Decimal to Fraction, until
     * its own Close button is pressed.
     */
    private fun expand() {
        val wasOpen = fraction.isVisible
        fraction.isVisible = true
        val window = SwingUtilities.getWindowAncestor(this) as? JDialog
        window?.let {
            it.focusableWindowState = true      // the boxes need typing
            if (!wasOpen) {
                fraction.doLayout()
                val gc = it.graphicsConfiguration
                val bounds = gc?.bounds ?: java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
                val insets = gc?.let { g -> java.awt.Toolkit.getDefaultToolkit().getScreenInsets(g) } ?: Insets(0, 0, 0, 0)
                val maxHeight = bounds.height - insets.top - insets.bottom
                val want = fraction.preferredSize.height + 6
                val newHeight = minOf(it.height + want, maxHeight)
                grownBy = (newHeight - it.height).coerceAtLeast(0)
                it.setSize(it.width, newHeight)
                // Keep the taller window on screen.
                val bottom = bounds.y + bounds.height - insets.bottom
                if (it.y + it.height > bottom) it.setLocation(it.x, maxOf(bounds.y + insets.top, bottom - it.height))
            }
            it.toFront()
        }
        revalidate(); repaint()
    }

    /** The Close button inside the expanded area: hides it and shrinks the keyboard back. */
    internal fun collapse() {
        fraction.isVisible = false
        setMode(null)
        val window = SwingUtilities.getWindowAncestor(this) as? JDialog
        window?.let {
            if (grownBy > 0) it.setSize(it.width, it.height - grownBy)
            it.focusableWindowState = false
        }
        grownBy = 0
        KeypadHub.activeInput()?.requestFocusInWindow()
        revalidate(); repaint()
    }

    internal val expandedOpen: Boolean get() = fraction.isVisible

    private fun fractionText(): String? {
        val n = numerator.text.trim(); val d = denominator.text.trim()
        if (n.isEmpty() || d.isEmpty()) return null
        fun wrap(s: String) = if (s.matches(Regex("[0-9]+(?:\\.[0-9]+)?"))) s else "($s)"
        if (convertMode == false && d == "1") return n
        return "${wrap(n)}/${wrap(d)}"
    }

    private enum class Tone { DIGIT, BUILD, OP, ACCENT }
    private sealed interface K { val label: String; val tip: String; val tone: Tone }
    private data class Ins(override val label: String, val text: String = label, val back: Int = 0,
                           override val tone: Tone = Tone.DIGIT, override val tip: String = "inserts $text") : K
    private data class Do(override val label: String, override val tip: String, override val tone: Tone = Tone.BUILD,
                          val run: (Keypad) -> Unit) : K

    private companion object {
        val B = Tone.BUILD
        val O = Tone.OP
        fun c(label: String, value: String, tip: String) = Ins(label, "($value)", tip = tip)
        fun u(label: String, factor: String, tip: String) = Ins(label, "*$factor", tone = O, tip = tip)
        fun tool(label: String, id: String, tip: String, choice: String? = null) = Do(label, tip) { KeypadHub.openTool(id, choice) }
        fun act(label: String, a: Action, tip: String) = Do(label, tip, Tone.ACCENT) { KeypadHub.setAction(a) }

        // ---- Android pads, unchanged ------------------------------------------------
        val NUMBER = listOf(
            Ins("( )", "()", 1, B), Ins("1"), Ins("2"), Ins("3"), Ins("+", tone = O),
            Ins("a/b", "()/()", 4, B, "fraction"), Ins("4"), Ins("5"), Ins("6"), Ins("−", "-", tone = O),
            Ins("√", "sqrt()", 1, B, "square root"), Ins("7"), Ins("8"), Ins("9"), Ins("×", "*", tone = O),
            Ins("x²", "^2", tone = B, tip = "square"), Ins("."), Ins("0"), Ins("x", tone = B), Ins("÷", "/", tone = O),
        )
        val ALGEBRA = listOf(
            Ins("( )", "()", 1, B), Ins("x"), Ins("y"), Ins("z"), Ins("^", tone = O, tip = "power"),
            Ins("a/b", "()/()", 4, B, "fraction"), Ins("x²", "^2"), Ins("x³", "^3"), Ins("xⁿ", "^"), Ins("=", tone = O),
            Ins("√", "sqrt()", 1, B, "square root"), Ins("∛", "cbrt()", 1, tip = "cube root"), Ins("|x|", "abs()", 1, tip = "absolute value"),
            Do("±", "toggle + or - at the cursor", Tone.DIGIT) { it.negate() }, Ins("+", tone = O),
            Ins("<", tone = B), Ins(">", tone = B), Ins("≤", "<=", tone = B), Ins("≥", ">=", tone = B), Ins("−", "-", tone = O),
        )
        val TRIG = listOf(
            Ins("( )", "()", 1, B), Ins("sin", "sin()", 1), Ins("cos", "cos()", 1), Ins("tan", "tan()", 1), Ins("π", "pi", tone = O),
            Ins("√", "sqrt()", 1, B), Ins("sin⁻¹", "asin()", 1), Ins("cos⁻¹", "acos()", 1), Ins("tan⁻¹", "atan()", 1), Ins("θ", "theta", tone = O),
            Ins("x²", "^2", tone = B), Ins("sinh", "sinh()", 1), Ins("cosh", "cosh()", 1), Ins("tanh", "tanh()", 1), Ins("°", "*pi/180", tone = O, tip = "degrees: multiplies by π/180"),
            Ins("a/b", "()/()", 4, B), Ins("ln", "ln()", 1), Ins("log", "log()", 1), Ins("log₂", "log2()", 1), Ins("eˣ", "exp()", 1, O),
        )
        val CALCULUS = listOf(
            Ins("( )", "()", 1, B), Ins("x"), Ins("dx", " dx"), Ins("^"), Ins("e", tone = O),
            Ins("a/b", "()/()", 4, B), Ins("eˣ", "exp()", 1), Ins("ln", "ln()", 1), Ins("1/x", "1/x"), Ins("∞", "inf", tone = O),
            Ins("√", "sqrt()", 1, B), Ins("sin", "sin()", 1), Ins("cos", "cos()", 1), Ins("tan", "tan()", 1), Ins("π", "pi", tone = O),
            Ins("x²", "^2", tone = B), Ins("x³", "^3", tone = B), Ins("+"), Ins("−", "-"), Ins("=", tone = O),
        )
        val SYMBOLS = listOf(
            Ins("( )", "()", 1, B), Ins("π", "pi"), Ins("e"), Ins("τ", "tau"), Ins("∞", "inf", tone = O),
            Ins("|x|", "abs()", 1, B), Ins("φ", "phi"), Ins("i"), Ins("θ", "theta"), Ins("%", tone = O),
            Ins("⌊x⌋", "floor()", 1, B), Ins("a"), Ins("b"), Ins("c"), Ins("!", tone = O),
            Ins("⌈x⌉", "ceil()", 1, B), Ins("n"), Ins("k"), Ins("t"), Ins(",", ", ", tone = O),
        )

        // ---- Desktop additions: the rest of a scientific calculator -------------------
        val FUNCTIONS = listOf(
            Ins("sec", "sec()", 1), Ins("csc", "csc()", 1), Ins("cot", "cot()", 1), Ins("10ˣ", "10^()", 1), Ins("EE", "*10^", tone = O, tip = "Multiply by ten to a power: 6.02 × 10^23"),
            Ins("sinh⁻¹", "asinh()", 1), Ins("cosh⁻¹", "acosh()", 1), Ins("tanh⁻¹", "atanh()", 1), Ins("logₐ", "log(, )", 3, tip = "log(x, base)"), Ins("ʸ√x", "root(, )", 3, tip = "root(x, n)"),
            Ins("nCr", "ncr(, )", 3, B, "combinations ncr(n, r)"), Ins("nPr", "npr(, )", 3, B, "permutations npr(n, r)"), Ins("mod", "mod(, )", 3, B, "remainder mod(a, m)"), Ins("n!", "!", tone = B), Ins("x⁻¹", "^(-1)", tone = O),
            Ins("round", "round()", 1), Ins("sign", "sign()", 1), Ins("rad→°", "*180/pi", tone = O), Ins("°→rad", "*pi/180", tone = O),
            Do("Ans", "insert the last answer", Tone.OP) { k -> KeypadHub.answer?.let { k.insert("($it)", 0) } },
        )
        val TOOLS = listOf(
            act("d/dx", Action.DIFFERENTIATE, "differentiate the problem"), act("∫ dx", Action.INTEGRATE, "antiderivative"),
            act("Solve", Action.SOLVE, "solve the equation"), act("= Value", Action.EVALUATE, "work out the value"), act("Simplify", Action.SIMPLIFY, "collect like terms"),
            act("Expand", Action.EXPAND, "multiply it out"), act("Factor", Action.FACTOR, "write it as a product"),
            tool("d²/dx²", "deriv2", "second derivative tool"), tool("∫ₐᵇ", "integral", "definite integral tool"), tool("∫ to ∞", "improper", "improper integral tool"),
            tool("lim", "limit", "limit tool"), tool("Σ series", "series", "infinite series tool"), tool("Taylor", "taylor", "Taylor polynomial tool"),
            tool("Radius", "radius", "power series interval of convergence"), tool("Arc/Vol", "calc2app", "arc length, volume, surface, polar"),
            Ins("∞", "inf", tone = O), Ins("n"), Ins("t"), Ins(";", "; ", tone = O, tip = "separate graphs, or x(t); y(t)"), Ins("e^-x²", "exp(-x^2)"),
        )
        val CONSTANTS = listOf(
            c("c", "299792458", "speed of light, m/s"), c("g", "9.80665", "standard gravity, m/s²"), c("G", "6.6743e-11", "gravitational constant"),
            c("h", "6.62607015e-34", "Planck constant, J·s"), c("ħ", "1.054571817e-34", "reduced Planck constant"),
            c("kB", "1.380649e-23", "Boltzmann constant, J/K"), c("NA", "6.02214076e23", "Avogadro constant"), c("R", "8.314462618", "gas constant, J/(mol·K)"),
            c("qe", "1.602176634e-19", "elementary charge, C"), c("me", "9.1093837015e-31", "electron mass, kg"),
            c("mp", "1.67262192369e-27", "proton mass, kg"), c("mn", "1.67492749804e-27", "neutron mass, kg"), c("u", "1.6605390666e-27", "atomic mass unit, kg"),
            c("a₀", "5.29177210903e-11", "Bohr radius, m"), c("ε₀", "8.8541878128e-12", "vacuum permittivity, F/m"),
            c("μ₀", "1.25663706212e-6", "vacuum permeability"), c("kₑ", "8.9875517923e9", "Coulomb constant"), c("σ", "5.670374419e-8", "Stefan–Boltzmann constant"),
            c("F", "96485.33212", "Faraday constant, C/mol"), c("R∞", "10973731.56816", "Rydberg constant, 1/m"),
        )
        val UNITS = listOf(
            u("in→cm", "2.54", "inches to centimetres"), u("ft→m", "0.3048", "feet to metres"), u("yd→m", "0.9144", "yards to metres"),
            u("mi→km", "1.609344", "miles to kilometres"), u("mph→m/s", "0.44704", "miles per hour to metres per second"),
            u("oz→g", "28.349523125", "ounces to grams"), u("lb→kg", "0.45359237", "pounds to kilograms"), u("gal→L", "3.785411784", "US gallons to litres"),
            u("L→m³", "0.001", "litres to cubic metres"), u("acre→m²", "4046.8564224", "acres to square metres"),
            u("cal→J", "4.184", "calories to joules"), u("BTU→J", "1055.05585262", "BTU to joules"), u("kWh→J", "3.6e6", "kilowatt-hours to joules"),
            u("hp→W", "745.69987158", "horsepower to watts"), u("psi→Pa", "6894.757293", "psi to pascals"),
            u("atm→Pa", "101325", "atmospheres to pascals"), u("eV→J", "1.602176634e-19", "electronvolts to joules"),
            Ins("+273.15", "+273.15", tone = O, tip = "°C to kelvin"), u("°→rad", "pi/180", "degrees to radians"), u("rad→°", "180/pi", "radians to degrees"),
        )

        val PADS = listOf(
            "123" to NUMBER, "x y" to ALGEBRA, "sin" to TRIG, "∫ d/dx" to CALCULUS, "π ∞" to SYMBOLS,
            "f(x)" to FUNCTIONS, "Tools" to TOOLS, "Const" to CONSTANTS, "Units" to UNITS,
        )
    }

    private val cards = java.awt.CardLayout()
    private val body = JPanel(cards).apply { isOpaque = false }
    private val padButtons = mutableListOf<PillButton>()
    private var current = 0

    init {
        background = Ink.Void
        border = BorderFactory.createEmptyBorder(6, 6, 6, 6)
        val size = if (floating) 13f else if (compact) 17f else 20f
        val keyHeight = if (floating) 20 else if (compact) 32 else 40

        // Pad switcher, like the Android pill row.
        val tabs = JPanel(java.awt.GridLayout(2, 5, 4, 3)).apply { isOpaque = false }
        PADS.forEachIndexed { i, (name, _) ->
            val b = object : PillButton(name, small = true, onClick = { show(i) }) {
                override fun paintComponent(g: Graphics) {
                    val on = i == current
                    foreground = if (on) Color.WHITE else Ink.Muted
                    val g2 = antialias(g)
                    g2.color = if (on) Ink.Neon else Ink.KeyOperator
                    g2.fillRoundRect(0, 0, width - 1, height - 1, 18, 18)
                    g2.dispose()
                    paintLabel(g)
                }
            }
            b.toolTipText = "Show the $name keys"
            padButtons += b
            tabs.add(b)
        }
        val popToggle = object : JButton(if (floating) "Pop in" else "Pop Out Math Keyboard ⧉") {
            override fun paintComponent(g: Graphics) {
                val g2 = antialias(g)
                g2.color = when { model.isPressed -> Color(230, 170, 20); model.isRollover -> Color(255, 226, 110); else -> Ink.Pop }
                g2.fillRoundRect(0, 0, width - 1, height - 1, 14, 14)
                g2.color = Color(140, 95, 0)
                g2.drawRoundRect(0, 0, width - 1, height - 1, 14, 14)
                g2.dispose()
                paintLabel(g)
            }
        }.apply {
            isFocusable = false; isContentAreaFilled = false; isBorderPainted = false; isOpaque = false; isRolloverEnabled = true
            foreground = Color(20, 20, 20)
            font = font.deriveFont(Font.BOLD)
            border = BorderFactory.createEmptyBorder(6, 16, 6, 16)
            toolTipText = if (floating) "Put the keyboard back in the main window"
                else "Open the math keyboard in its own window that stays on top and can be moved anywhere"
            addActionListener { if (floating) KeypadHub.dockBack() else KeypadHub.popOut() }
        }

        PADS.forEachIndexed { i, (_, keys) ->
            val grid = JPanel(java.awt.GridLayout(0, 5, 4, 4)).apply { isOpaque = false }
            keys.forEach { k ->
                if (toolsNumberPad && i == 0 && k.label == "x") grid.add(JPanel().apply { isOpaque = false })
                else grid.add(key(k, size).apply { preferredSize = Dimension(70, keyHeight) })
            }
            body.add(grid, i.toString())
        }

        // Caret, delete, clear and enter, as on the Android pad's bottom row.
        val bottom = JPanel(java.awt.GridLayout(1, 0, 4, 0)).apply {
            isOpaque = false
            add(PhysicalKey("◀", Ink.KeyOperator, Ink.KeyShadow, Ink.KeyOperatorInk, size) { move(-1) }.apply { toolTipText = "move the cursor left" })
            add(PhysicalKey("▶", Ink.KeyOperator, Ink.KeyShadow, Ink.KeyOperatorInk, size) { move(1) }.apply { toolTipText = "move the cursor right" })
            add(PhysicalKey("CLEAR", Ink.KeyOperator, Ink.KeyShadow, Ink.KeyOperatorInk, size) { clearBox() }.apply { toolTipText = "empty this box" })
            add(PhysicalKey("⌫", Ink.KeyBuild, Ink.KeyBuildEdge, Ink.KeyBuildInk, size) { backspace() }.apply { toolTipText = "delete before the cursor" })
            add(PhysicalKey("Enter", Ink.Neon, Ink.NeonDim, Color.WHITE, size) { KeypadHub.calculate() }.apply { toolTipText = "calculate (Ctrl+Enter)" })
            preferredSize = Dimension(300, keyHeight)
        }
        // Fraction boxes: 35 characters each; they widen and heighten with the window.
        if (floating) {
            numerator.addFocusListener(object : java.awt.event.FocusAdapter() { override fun focusGained(e: java.awt.event.FocusEvent) { lastFraction = numerator } })
            decimalBox.addFocusListener(object : java.awt.event.FocusAdapter() { override fun focusGained(e: java.awt.event.FocusEvent) { lastFraction = decimalBox } })
            // Enter in any box converts.
            listOf(numerator, denominator, decimalBox).forEach { box ->
                box.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "fennarith-convert")
                box.actionMap.put("fennarith-convert", object : AbstractAction() {
                    override fun actionPerformed(e: java.awt.event.ActionEvent) { if (convertMode != null) runConvert() else fractionText()?.let { KeypadHub.insertMain(it) } }
                })
            }
            denominator.addFocusListener(object : java.awt.event.FocusAdapter() { override fun focusGained(e: java.awt.event.FocusEvent) { lastFraction = denominator } })
            listOf(numerator, denominator).forEach { box ->
                box.document.addDocumentListener(object : javax.swing.event.DocumentListener {
                    override fun insertUpdate(e: javax.swing.event.DocumentEvent) = SwingUtilities.invokeLater { showFraction() }
                    override fun removeUpdate(e: javax.swing.event.DocumentEvent) = SwingUtilities.invokeLater { showFraction() }
                    override fun changedUpdate(e: javax.swing.event.DocumentEvent) {}
                })
            }
            fun gbc(x: Int, y: Int, wx: Double = 0.0, wy: Double = 0.0, w: Int = 1) = GridBagConstraints().apply {
                gridx = x; gridy = y; gridwidth = w; weightx = wx; weighty = wy; insets = Insets(3, 3, 3, 3)
                fill = if (wx > 0) GridBagConstraints.BOTH else GridBagConstraints.NONE; anchor = GridBagConstraints.WEST
            }
            fun boxed(t: JTextArea) = JScrollPane(t).apply { verticalScrollBarPolicy = JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED; horizontalScrollBarPolicy = JScrollPane.HORIZONTAL_SCROLLBAR_NEVER; minimumSize = Dimension(200, 44); preferredSize = Dimension(360, 48) }
            fraction.add(fractionTitle.apply { font = font.deriveFont(Font.BOLD); foreground = Ink.Muted }, gbc(0, 0, w = 2))
            fraction.add(JLabel("Numerator"), gbc(0, 1))
            fraction.add(withMathClipboard(numerator, boxed(numerator)), gbc(1, 1, 1.0, 1.0))
            fraction.add(JSeparator().apply { foreground = Ink.Chalk }, GridBagConstraints().apply { gridx = 1; gridy = 2; fill = GridBagConstraints.HORIZONTAL; weightx = 1.0; insets = Insets(0, 3, 0, 3) })
            fraction.add(JLabel("Denominator"), gbc(0, 3))
            fraction.add(withMathClipboard(denominator, boxed(denominator)), gbc(1, 3, 1.0, 1.0))
            val decimalEditor = withMathClipboard(decimalBox, boxed(decimalBox))
            fraction.add(decimalLabel, gbc(0, 4))
            fraction.add(decimalEditor, gbc(1, 4, 1.0, 1.0))
            fraction.add(status.apply { foreground = Ink.Muted }, gbc(0, 5, 1.0, 0.0, 2).apply { fill = GridBagConstraints.HORIZONTAL })
            decimalRow += listOf(decimalLabel, decimalEditor)
            setMode(null)
            fraction.add(JPanel(java.awt.GridLayout(1, 0, 6, 0)).apply {
                isOpaque = false
                add(convertButton)
                add(PillButton("Insert", primary = true, small = true) { panelText()?.let { KeypadHub.insertConverted(it) } })
                add(stepsButton)
                add(PillButton("Clear text", small = true) { clearBoxes() })
                add(copyButton)
                add(PillButton("📥 Paste", small = true) { lastFraction.requestFocusInWindow(); lastFraction.paste() })
                add(PillButton("Close", small = true) { collapse() }.apply { toolTipText = "Close the expanded text area" })
            }, gbc(0, 6, 1.0, 0.0, 2).apply { fill = GridBagConstraints.HORIZONTAL })
        }
        val extras = JPanel(java.awt.GridLayout(2, 2, 4, 3)).apply {
            isOpaque = false
            add(PillButton("½ Type a fraction", small = true) { KeypadHub.typeFraction() }.apply { toolTipText = "Type a numerator and a denominator in big boxes" })
            add(PillButton("📚 Paste a Formula", small = true) { KeypadHub.pasteFormula() }.apply { toolTipText = "Pick a formula and paste it at the cursor" })
            add(PillButton("Fraction to Decimal", small = true) { KeypadHub.convert(true) }.apply { toolTipText = "Open numerator, denominator and decimal boxes and convert a fraction to a decimal" })
            add(PillButton("Decimal to Fraction", small = true) { KeypadHub.convert(false) }.apply { toolTipText = "Open a decimal box and convert it to a fraction in numerator and denominator boxes" })
        }
        if (floating) {
            popToggle.font = popToggle.font.deriveFont(Font.BOLD, 11f)
            popToggle.preferredSize = Dimension(72, 23)
            extras.components.filterIsInstance<JButton>().forEach { b ->
                b.font = b.font.deriveFont(11f)
                b.preferredSize = Dimension(150, 20)
            }
        }
        if (embedded) {
            // Inside the Solve calculator: the pads and the cursor/Enter row, no header.
            add(tabs, BorderLayout.NORTH)
        } else add(JPanel(BorderLayout(0, 6)).apply {
            isOpaque = false
            add(JPanel(BorderLayout()).apply {
                isOpaque = false
                add(JLabel("Math keyboard").apply { font = font.deriveFont(Font.BOLD); foreground = Ink.Muted }, BorderLayout.WEST)
                add(popToggle, BorderLayout.EAST)
            }, BorderLayout.NORTH)
            add(JPanel(BorderLayout(0, 6)).apply {
                isOpaque = false
                add(fraction, BorderLayout.NORTH)
                add(extras, BorderLayout.CENTER)
                if (!floating) add(tabs, BorderLayout.SOUTH)
            }, BorderLayout.CENTER)
        }, BorderLayout.NORTH)
        add(if (floating) floatingWorkspace() else body, BorderLayout.CENTER)
        add(bottom, BorderLayout.SOUTH)
        if (!floating) KeypadHub.docked += this
    }

    /** Desktop-only palette: all existing pads and registered tools remain available. */
    private fun floatingWorkspace(): JComponent {
        val canvas = Color(16, 23, 35)
        val face = Color(35, 46, 62)
        val edge = Color(67, 82, 103)
        val text = Color(235, 242, 250)
        fun panel(title: String, color: Color, keys: List<K>, columns: Int): JPanel {
            val grid = JPanel(GridBagLayout()).apply {
                isOpaque = false
                keys.forEachIndexed { i, k ->
                    add(PhysicalKey(k.label, face, edge, text, 12f) {
                        when (k) {
                            is Ins -> insert(k.text, k.back)
                            is Do -> k.run(this@Keypad)
                        }
                    }.apply {
                        // Half the original key height; long labels retain enough width to be readable.
                        val labelWidth = getFontMetrics(font).stringWidth(k.label) + 12
                        preferredSize = Dimension(maxOf(46, labelWidth), 19 + QUARTER_INCH)
                        minimumSize = preferredSize
                        toolTipText = k.tip
                        getAccessibleContext().accessibleName = k.tip
                    }, GridBagConstraints().apply {
                        gridx = i % columns; gridy = i / columns
                        fill = GridBagConstraints.HORIZONTAL; weightx = 1.0
                        insets = Insets(1, 2, 1, 2)
                    })
                }
            }
            return JPanel(BorderLayout(0, 3)).apply {
                background = canvas
                border = BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(color, 1, true),
                    BorderFactory.createEmptyBorder(4, 4, 4, 4))
                add(JLabel(title).apply {
                    foreground = color
                    font = font.deriveFont(Font.BOLD, 12f)
                    border = BorderFactory.createEmptyBorder(1, 2, 2, 2)
                }, BorderLayout.NORTH)
                add(JPanel(BorderLayout()).apply { isOpaque = false; add(grid, BorderLayout.NORTH) }, BorderLayout.CENTER)
            }
        }
        fun catalog(group: String): List<K> = com.fennarith.solver.engine.TOOLS
            .filter { it.group == group }.flatMap { t ->
                listOf(tool(t.name, t.id, t.blurb)) + t.choices.map { c ->
                    tool(c, t.id, "${t.name}: $c", c)
                }
            }
        val purple = Color(187, 155, 255)
        val blue = Color(111, 185, 255)
        val green = Color(113, 218, 158)
        val gold = Color(243, 194, 112)
        val teal = Color(91, 213, 210)
        val rose = Color(248, 146, 170)
        val groups = JPanel(java.awt.GridLayout(0, 3, 4, 4)).apply {
            background = canvas
            add(panel("Algebra", purple, TOOLS.filter { it.label in listOf("Solve", "Simplify", "Expand", "Factor") } + ALGEBRA + catalog("Algebra"), 3))
            add(panel("Calculus", blue, TOOLS.filter { it.label !in listOf("Solve", "Simplify", "Expand", "Factor", "= Value") } + CALCULUS + catalog("Calculus"), 3))
            add(panel("Trigonometry", green, TRIG + FUNCTIONS.take(8), 3))
            add(panel("Linear algebra", gold, catalog("Linear algebra"), 2))
            add(panel("Statistics & probability", rose, catalog("Data") + catalog("Discrete mathematics") + FUNCTIONS.filter { it.label in listOf("nCr", "nPr", "n!") }, 2))
            add(panel("Scientific functions", teal, FUNCTIONS + TOOLS.filter { it.label == "= Value" } + catalog("Numbers") + catalog("Number theory"), 3))
            add(panel("Symbols & relations", purple, SYMBOLS, 3))
            add(panel("Constants", blue, CONSTANTS, 3))
            add(panel("Units & geometry", green, UNITS + catalog("Geometry"), 3))
        }
        val digits = listOf(
            Ins("7"), Ins("8"), Ins("9"), Ins("÷", "/"),
            Ins("4"), Ins("5"), Ins("6"), Ins("×", "*"),
            Ins("1"), Ins("2"), Ins("3"), Ins("−", "-"),
            Ins("0"), Ins("."), Ins("()", "()", 1), Ins("+"),
            Ins("x"), Ins("π", "pi"), Ins("=", "="),
            Do("Compute", "Calculate in the active Fennarith page") { KeypadHub.calculate() },
            Do("Ans", "Insert last answer") { k -> KeypadHub.answer?.let { k.insert("($it)", 0) } },
            Do("±", "Toggle + or - at the cursor") { it.negate() },
            Do("⌫", "Delete before cursor") { it.backspace() },
            Do("Clear", "Clear active input") { it.clearBox() }
        )
        return JPanel(BorderLayout(8, 0)).apply {
            background = canvas
            add(JScrollPane(groups).apply {
                border = BorderFactory.createEmptyBorder()
                verticalScrollBar.unitIncrement = 24
                horizontalScrollBarPolicy = JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED
                preferredSize = Dimension(860, 275)
            }, BorderLayout.CENTER)
            add(JPanel(BorderLayout()).apply {
                isOpaque = false
                add(panel("Numeric keypad", blue, digits, 4), BorderLayout.NORTH)
            }, BorderLayout.EAST)
        }
    }

    internal fun showAlgebraKeys() = show(1)

    private fun show(i: Int) {
        current = i
        cards.show(body, i.toString())
        padButtons.forEach { it.repaint() }
    }

    private fun key(k: K, size: Float): JButton {
        val (face, edge, ink) = when (k.tone) {
            Tone.ACCENT -> Triple(Ink.Neon, Ink.NeonDim, Color.WHITE)
            Tone.BUILD -> Triple(Ink.KeyBuild, Ink.KeyBuildEdge, Ink.KeyBuildInk)
            Tone.OP -> Triple(Ink.KeyOperator, Ink.KeyShadow, Ink.KeyOperatorInk)
            Tone.DIGIT -> Triple(Ink.KeyDigit, Ink.KeyShadow, Ink.KeyDigitInk)
        }
        return PhysicalKey(k.label, face, edge, ink, size) {
            when (k) {
                is Ins -> insert(k.text, k.back)
                is Do -> k.run(this)
            }
        }.apply {
            toolTipText = k.tip
            getAccessibleContext().accessibleName = k.tip
        }
    }

    private fun target(): javax.swing.text.JTextComponent? =
        LastInput.target?.takeIf { floating && fraction.isVisible && it.getClientProperty("fraction") == true && it.isShowing && it.isEditable }
            ?: KeypadHub.activeInput()?.takeIf { it.isShowing && it.isEditable }

    fun insert(text: String, back: Int) {
        val t = target() ?: return
        insertKeyboardText(t, text, back)
    }

    fun move(delta: Int) {
        val t = target() ?: return
        t.caretPosition = (t.caretPosition + delta).coerceIn(0, t.document.length)
        t.requestFocusInWindow()
    }

    fun backspace() {
        val t = target() ?: return
        val text = t.text
        val caret = t.caretPosition
        when {
            !t.selectedText.isNullOrEmpty() -> t.replaceSelection("")
            // Delete an empty bracket pair in one go, not one half of it.
            caret > 0 && caret < text.length && text[caret - 1] == '(' && text[caret] == ')' -> t.document.remove(caret - 1, 2)
            caret > 0 -> t.document.remove(caret - 1, 1)
        }
        t.requestFocusInWindow()
    }

    fun clearBox() {
        val t = target() ?: return
        t.text = ""
        t.requestFocusInWindow()
    }

    fun negate() {
        val t = target() ?: return
        toggleSignAtCursor(t)
    }
}

/** Insert templates consistently, preserving selected math and advancing to the next empty argument. */
internal fun insertKeyboardText(field: javax.swing.text.JTextComponent, text: String, back: Int = 0) {
    if (!field.isEditable || !field.isEnabled) return
    val selected = field.selectedText
    val start = field.selectionStart
    val slot = (text.length - back).coerceIn(0, text.length)
    if (back > 0 && !selected.isNullOrEmpty() && slot > 0 && text[slot - 1] == '(') {
        field.replaceSelection(text.substring(0, slot) + selected + text.substring(slot))
        val next = when {
            text.getOrNull(slot) == ',' -> slot + 1 + if (text.getOrNull(slot + 1) == ' ') 1 else 0
            text.substring(slot).startsWith(")/(") -> slot + 3
            else -> text.length
        }
        field.caretPosition = (start + selected.length + next).coerceAtMost(field.document.length)
    } else {
        field.replaceSelection(text)
        field.caretPosition = (field.caretPosition - back).coerceAtLeast(0)
    }
    field.requestFocusInWindow()
}

/** Toggle a literal sign at the caret without negating or replacing the surrounding expression. */
internal fun toggleSignAtCursor(field: javax.swing.text.JTextComponent) {
    if (!field.isEditable || !field.isEnabled) return
    val caret = field.caretPosition
    val text = field.text
    fun isSign(c: Char) = c == '+' || c == '-' || c == '−'
    val at = when {
        caret > 0 && isSign(text[caret - 1]) -> caret - 1
        caret < text.length && isSign(text[caret]) -> caret
        else -> -1
    }
    if (at >= 0) {
        val replacement = if (text[at] == '+') "-" else "+"
        field.select(at, at + 1)
        field.replaceSelection(replacement)
        field.caretPosition = at + 1
    } else {
        field.caretPosition = caret
        field.replaceSelection("-")
    }
    field.requestFocusInWindow()
}

/** Wraps an entry box in a scroll pane whose vertical bar is always visible. */
internal fun scrollBox(input: JTextArea, width: Int) = JScrollPane(input).apply {
    verticalScrollBarPolicy = JScrollPane.VERTICAL_SCROLLBAR_ALWAYS
    horizontalScrollBarPolicy = JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
    val lineHeight = input.getFontMetrics(input.font).height
    val rows = maxOf(input.rows, 1)
    preferredSize = Dimension(if (width > 0) width else 300, lineHeight * maxOf(rows, 2) + 22)
}

internal fun row(vararg items: JComponent) = JPanel(FlowLayout(FlowLayout.LEADING)).apply {
    items.forEach { add(it) }
}

internal fun page(top: JComponent, center: JComponent, bottom: JComponent? = null) = JPanel(BorderLayout()).apply {
    border = BorderFactory.createEmptyBorder(12, 12, 12, 12)
    add(top, BorderLayout.NORTH)
    add(center, BorderLayout.CENTER)
    bottom?.let { add(it, BorderLayout.SOUTH) }
}

internal fun constraints(x: Int, y: Int) = GridBagConstraints().apply {
    gridx = x
    gridy = y
    anchor = GridBagConstraints.NORTHWEST
    insets = Insets(5, 7, 5, 7)
}

internal class PlotPanel : JPanel() {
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

/** Right-click Cut, Copy, Paste and Select All on every text box, including answers. */
internal fun installTextMenus() {
    java.awt.Toolkit.getDefaultToolkit().addAWTEventListener({ event ->
        val e = event as? java.awt.event.MouseEvent ?: return@addAWTEventListener
        if (!e.isPopupTrigger) return@addAWTEventListener
        val box = e.component as? javax.swing.text.JTextComponent ?: return@addAWTEventListener
        if (!box.isEnabled) return@addAWTEventListener
        box.requestFocusInWindow()
        val picked = box.selectionStart != box.selectionEnd
        val editable = box.isEditable
        val pasteOk = editable && runCatching {
            java.awt.Toolkit.getDefaultToolkit().systemClipboard.isDataFlavorAvailable(java.awt.datatransfer.DataFlavor.stringFlavor)
        }.getOrDefault(false)
        JPopupMenu().apply {
            add(JMenuItem("Cut").apply { isEnabled = editable && picked; addActionListener { box.cut() } })
            add(JMenuItem("Copy").apply { isEnabled = picked; addActionListener { box.copy() } })
            add(JMenuItem("Paste").apply { isEnabled = pasteOk; addActionListener { box.paste() } })
            add(JMenuItem("Delete").apply { isEnabled = editable && picked; addActionListener { box.replaceSelection("") } })
            addSeparator()
            add(JMenuItem("Select All").apply { addActionListener { box.requestFocusInWindow(); box.selectAll() } })
            add(JMenuItem("Copy All").apply {
                addActionListener {
                    java.awt.Toolkit.getDefaultToolkit().systemClipboard.setContents(java.awt.datatransfer.StringSelection(box.text), null)
                }
            })
        }.show(box, e.x, e.y)
        e.consume()
    }, java.awt.AWTEvent.MOUSE_EVENT_MASK)
}

/** Convert only explicitly supplied original math into function-plot expressions.
 * An equation is graphed as lhs-rhs, so its zeros are the solutions.
 * Do not guess an expression from prose or from answer metadata.
 */
internal fun originalProblemGraph(input: String?): List<String>? {
    val text = input?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val parts = text.replace("·", "*").replace("−", "-").split(';')
    if (parts.size > 4) return null
    return parts.map { part ->
        val sides = part.trim().split('=')
        val expr = when (sides.size) {
            1 -> sides[0].trim()
            2 -> {
                val lhs = sides[0].trim()
                val rhs = sides[1].trim()
                if (lhs == "y" || lhs == "f(x)") rhs
                else if (rhs == "0") lhs
                else "($lhs)-($rhs)"
            }
            else -> return null
        }
        if (expr.isBlank() || expr.any { it in "<>≤≥" }) return null
        val parsed = runCatching { parse(expr) }.getOrNull() ?: return null
        val vars = varsOf(parsed)
        if (vars.any { it != "x" }) return null
        if (vars.isEmpty() && !runCatching { evaluate(expr).isFinite() }.getOrDefault(false)) return null
        expr
    }
}

/** Only the calculated result may be plotted; never use the question or its plot metadata. */
@Suppress("UNUSED_PARAMETER")
internal fun answerGraph(input: String?, work: Work): List<String>? {
    val result = work.result.trim()
    // Solutions x = a are vertical lines, not horizontal functions y = a.
    // The current function plotter cannot represent them; do not substitute the question.
    if (Regex("""(?i)(?:^|\bor\s+)x\s*(?:=|≈|[<>≤≥])""").containsMatchIn(result)) return null
    if (Regex("""[<>≤≥]|\bor\b""", RegexOption.IGNORE_CASE).containsMatchIn(result)) return null
    val parts = result.split(';').map { it.trim() }
    if (parts.isEmpty() || parts.size > 4) return null
    val expressions = parts.map { part ->
        val eq = part.split('=')
        val raw = when (eq.size) {
            1 -> eq[0]
            2 -> {
                val lhs = eq[0].trim()
                if (!Regex("""(?:y|f\([a-z]\)|d(?:²|³|\^\d+)?/d[a-z](?:²|³|\^\d+)?|∫|F\([a-z]\)|T_\d+\([a-z]\))""").matches(lhs)) return null
                eq[1]
            }
            else -> return null
        }
        // The arbitrary integration constant is set to zero for a single representative curve.
        val t = raw.trim().replace("·", "*").replace("−", "-")
            .replace(Regex("""\s*\+\s*C$"""), "").trim()
        if (t.isEmpty()) return null
        val node = runCatching { parse(t) }.getOrNull() ?: return null
        val variables = varsOf(node)
        if (variables.any { it != "x" }) return null
        if (variables.isEmpty() && runCatching { evaluate(t).isFinite() }.getOrDefault(false).not()) return null
        t
    }
    return expressions
}

/** Looks like a label, but the math in it can be selected with the mouse and copied. */
internal class MathLabel(text: String = "") : JTextField(text) {
    init {
        isEditable = false
        isOpaque = false
        border = BorderFactory.createEmptyBorder()
        background = Color(0, 0, 0, 0)
        toolTipText = "Select with the mouse to copy; right-click for Copy"
    }
}

/** Copies the selected text, or all of it when nothing is selected. */
internal fun copyText(box: javax.swing.text.JTextComponent) {
    val t = box.selectedText?.takeIf { it.isNotEmpty() } ?: box.text
    java.awt.Toolkit.getDefaultToolkit().systemClipboard.setContents(java.awt.datatransfer.StringSelection(t), null)
}

/** Pastes at the cursor, replacing any selection. */
internal fun pasteText(box: javax.swing.text.JTextComponent) {
    box.requestFocusInWindow()
    box.paste()
}

/** Common answer actions, wired to the main desktop only after its pages are built. */
internal object AnswerActions {
    var use: (String) -> Unit = {}
    var plot: (String, Work) -> Unit = { _, _ -> }
}

internal class AnswerButtons(private val owner: () -> JFrame, private val answer: () -> Pair<String, Work>?) : JPanel() {
    private val keys = mutableListOf<JButton>()
    init {
        isOpaque = false
        layout = BoxLayout(this, BoxLayout.Y_AXIS)
        fun key(label: String, primary: Boolean = false, run: (String, Work) -> Unit): JButton =
            PillButton(label, primary = primary, small = true) {
                answer()?.let { (input, work) ->
                    try { run(input, work) } catch (_: Exception) {
                        JOptionPane.showMessageDialog(owner(), "This answer action could not be completed.", "Answer", JOptionPane.WARNING_MESSAGE)
                    }
                }
            }.apply { font = font.deriveFont(11f); keys.add(this) }
        fun line(vararg buttons: JButton) = JPanel(FlowLayout(FlowLayout.LEADING, 4, 2)).apply {
            isOpaque = false; buttons.forEach { add(it) }; alignmentX = 0f
        }
        add(line(key("✍ Copy to paper", true) { input, work -> showStepByStep(owner(), work.title, input, work) },
            key("Use answer") { _, work ->
                val result = work.result.trim()
                val candidate = result.substringAfter("= ").trim()
                AnswerActions.use(if (!candidate.contains(" or ") && runCatching { parse(candidate) }.isSuccess) candidate else result)
            },
            key("📋 Copy Answer") { _, work -> copyAnswer(work) }))
        add(line(key("📈 Plot the Graph of this Answer") { input, work -> AnswerActions.plot(input, work) },
            key("📋 Copy All Steps") { input, work -> copySteps(input, work) }))
        refresh()
    }
    fun refresh() { val ready = answer() != null; keys.forEach { it.isEnabled = ready } }
    override fun getMaximumSize() = Dimension(Int.MAX_VALUE, preferredSize.height)
}

internal fun answerButtons(owner: () -> JFrame, answer: () -> Pair<String, Work>?) = AnswerButtons(owner, answer)

/** Consistent per-field clipboard controls, independent of the last focused input. */
internal fun mathClipboardButtons(field: javax.swing.text.JTextComponent): JPanel =
    JPanel(FlowLayout(FlowLayout.LEADING, 3, 0)).apply {
        isOpaque = false
        fun button(label: String, tip: String, run: () -> Unit) =
            PillButton(label, small = true) {
                try { run() } catch (e: Exception) {
                    JOptionPane.showMessageDialog(field, "Clipboard unavailable. Please try again.", "Clipboard", JOptionPane.WARNING_MESSAGE)
                }
            }.apply {
                font = font.deriveFont(11f)
                preferredSize = Dimension(54, 23)
                toolTipText = tip
                accessibleContext.accessibleName = tip
            }
        add(button("Copy", "Copy selected text or the entire math field") { copyText(field) })
        add(button("Paste", "Paste into this math field at the cursor") {
            if (field.isEditable && field.isEnabled) pasteText(field)
        }.apply { isEnabled = field.isEditable && field.isEnabled })
        if (field.isEditable) add(clearTextButton("Clear all the text in this math field") {
            field.text = ""; field.requestFocusInWindow()
        })
    }

/** The same "Clear text" button for every math input and answer window. */
internal fun clearTextButton(tip: String = "Clear this text", run: () -> Unit): JButton =
    PillButton("Clear text", small = true) { run() }.apply {
        font = font.deriveFont(11f)
        preferredSize = Dimension(maxOf(78, preferredSize.width), 23)
        toolTipText = tip
        accessibleContext.accessibleName = tip
    }

internal fun withMathClipboard(field: javax.swing.text.JTextComponent, editor: JComponent = field): JPanel =
    JPanel(BorderLayout(0, 2)).apply {
        isOpaque = false
        add(editor, BorderLayout.CENTER)
        add(mathClipboardButtons(field), BorderLayout.SOUTH)
        maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height)
    }

/** Every step of a worked problem as plain text, ready to paste. */
internal fun stepsText(problem: String, w: Work): String = buildString {
    if (problem.isNotBlank()) append("Problem: ").append(problem.trim()).append("\n\n")
    w.lines.forEachIndexed { i, line -> append(i + 1).append(". ").append(line).append("\n") }
    append("\nAnswer: ").append(w.result)
}
internal fun copyAnswer(w: Work) = copyText(w.result)
internal fun copySteps(problem: String, w: Work) = copyText(stepsText(problem, w))
