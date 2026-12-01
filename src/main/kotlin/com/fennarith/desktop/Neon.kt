package com.fennarith.desktop

import com.fennarith.solver.engine.Action
import java.awt.*
import javax.swing.*

/** The dark "neon" look for the Solve screen's input side, from the design mockup. */
internal object Neon {
    val Night = Color(0x07, 0x14, 0x20)
    val Panel = Color(0x0B, 0x1E, 0x2D)
    val Section = Color(0x0A, 0x19, 0x27)
    val Cyan = Color(0x3F, 0xD8, 0xF0)
    val Purple = Color(0xA4, 0x5C, 0xFF)
    val Green = Color(0x3C, 0xF0, 0x8C)
    val Text = Color(0xEA, 0xF6, 0xFF)
    val Dim = Color(0x9F, 0xB8, 0xC8)

    /** A soft glow: the outline drawn several times, wider and fainter each time. */
    fun glow(g: Graphics2D, w: Int, h: Int, color: Color, arc: Int, strength: Int = 4) {
        for (i in strength downTo 1) {
            g.color = Color(color.red, color.green, color.blue, 26 + (strength - i) * 8)
            g.stroke = BasicStroke(i * 2f)
            g.drawRoundRect(i, i, w - 1 - 2 * i, h - 1 - 2 * i, arc, arc)
        }
        g.color = color
        g.stroke = BasicStroke(2f)
        g.drawRoundRect(3, 3, w - 7, h - 7, arc, arc)
    }
}

/** A dark key with a glowing outline. */
internal class NeonKey(label: String, private val color: Color, size: Float, tip: String, onClick: () -> Unit) : JButton(label) {
    init {
        isFocusable = false; isContentAreaFilled = false; isBorderPainted = false; isOpaque = false; isRolloverEnabled = true
        foreground = Neon.Text
        font = font.deriveFont(Font.BOLD, if (label.length > 4) size * 0.8f else size)
        toolTipText = tip
        getAccessibleContext().accessibleName = tip
        preferredSize = Dimension(56, 34)
        addActionListener { onClick() }
    }

    override fun paintComponent(g: Graphics) {
        val g2 = antialias(g)
        val pressed = model.isPressed
        g2.color = when {
            pressed -> Color(color.red / 3, color.green / 3, color.blue / 3)
            model.isRollover -> Color(0x12, 0x2C, 0x40)
            else -> Neon.Panel
        }
        g2.fillRoundRect(3, 3, width - 7, height - 7, 14, 14)
        Neon.glow(g2, width, height, color, 14, if (model.isRollover) 5 else 3)
        g2.dispose()
        paintLabel(g)
    }
}

/** A labelled group of neon keys: MATRICES, CALCULUS, GREEK, ADVANCED. */
internal class NeonSection(title: String, content: JComponent, extra: JComponent? = null, inline: Boolean = false) : JPanel(BorderLayout(4, 2)) {
    init {
        isOpaque = false
        border = BorderFactory.createEmptyBorder(2, 5, 3, 5)
        if (inline) {
            // Title beside the keys: saves a line of height on small screens.
            add(JLabel(title).apply { foreground = Neon.Text; font = font.deriveFont(Font.BOLD, 11f); preferredSize = Dimension(66, 20) }, BorderLayout.WEST)
            add(content, BorderLayout.CENTER)
        } else add(JPanel(BorderLayout()).apply {
            isOpaque = false
            add(JLabel(title).apply { foreground = Neon.Text; font = font.deriveFont(Font.BOLD, 12f) }, BorderLayout.WEST)
            // Buttons go on their own line, so a narrow window never overlaps them with the title.
            extra?.let { add(it, BorderLayout.SOUTH) }
        }, BorderLayout.NORTH)
        if (!inline) add(content, BorderLayout.CENTER)
    }

    // Never stretch taller than needed: on a big window the keys keep their size.
    override fun getMaximumSize(): Dimension = Dimension(Int.MAX_VALUE, preferredSize.height)

    override fun paintComponent(g: Graphics) {
        val g2 = antialias(g)
        g2.color = Neon.Section
        g2.fillRoundRect(0, 0, width - 1, height - 1, 16, 16)
        g2.color = Color(0x1C, 0x3A, 0x50)
        g2.drawRoundRect(0, 0, width - 1, height - 1, 16, 16)
        g2.dispose()
    }
}

/**
 * The neon keypad of the mockup. Keys type into the box last clicked (the
 * same rules as the full keyboard); the calculus and matrix keys run the
 * action or open the tool for it. The full nine-pad keyboard is one click
 * away under More keys, and Pop Out Math Keyboard still floats it.
 */
internal class NeonKeypad(compact: Boolean, fullKeyboard: JComponent) : JPanel() {
    private val helper = Keypad(compact = true, floating = true)   // reuses insert / move / backspace / clear
    private lateinit var morePanel: JPanel
    private lateinit var moreToggle: JButton
    private var userChose = false

    /** Shows every key when the window has room for them, so no keyboard space sits empty. */
    fun fitTo(available: Int) {
        return  // extra window height goes to the problem box; More keys is the user's choice
        @Suppress("UNREACHABLE_CODE")
        if (userChose || !::morePanel.isInitialized) return
        val shown = morePanel.isVisible
        val base = preferredSize.height - (if (shown) morePanel.preferredSize.height + 3 else 0)
        val want = available - 4 >= base + morePanel.preferredSize.height + 3
        if (want != shown) {
            morePanel.isVisible = want
            moreToggle.text = if (want) "Fewer keys ▴" else "More keys ▾"
            revalidate(); repaint()
        }
    }

    init {
        isOpaque = false
        layout = BoxLayout(this, BoxLayout.Y_AXIS)
        val size = if (compact) 14f else 16f
        fun ins(label: String, text: String, color: Color, tip: String, back: Int = 0) = NeonKey(label, color, size, tip) { helper.insert(text, back) }.apply { preferredSize = Dimension(40, 25); minimumSize = Dimension(24, 22) }
        fun go(label: String, color: Color, tip: String, run: () -> Unit) = NeonKey(label, color, size, tip, run).apply { preferredSize = Dimension(40, 25); minimumSize = Dimension(24, 22) }
        fun row(vararg keys: JComponent) = JPanel(GridLayout(1, 0, 3, 0)).apply { isOpaque = false; keys.forEach { add(it) } }

        val matrices = row(
            go("[ ]", Neon.Cyan, "2×2 matrix: multiply, inverse, determinant and more") { KeypadHub.openTool("matrix", null) },
            go("det()", Neon.Cyan, "Exact determinant of any square integer matrix") { KeypadHub.openTool("exact-det", null) },
            go("inv()", Neon.Purple, "Inverse of a 2×2 matrix") { KeypadHub.openTool("matrix", "Inverse") },
        )
        val calculus = row(
            go("∫", Neon.Cyan, "Antiderivative of the problem") { KeypadHub.setAction(Action.INTEGRATE) },
            go("∂/dx", Neon.Cyan, "Derivative of the problem") { KeypadHub.setAction(Action.DIFFERENTIATE) },
            go("lim", Neon.Cyan, "Limit tool") { KeypadHub.openTool("limit", null) },
            go("Σ", Neon.Purple, "Infinite series tool") { KeypadHub.openTool("series", null) },
        )
        val greek = row(
            ins("α", "α", Neon.Cyan, "alpha"), ins("β", "β", Neon.Cyan, "beta"), ins("θ", "theta", Neon.Cyan, "theta"),
            ins("π", "pi", Neon.Purple, "pi"), ins("μ", "μ", Neon.Purple, "mu"),
        )

        // ADVANCED: a 5-column grid with a tall green Enter, as in the mockup.
        val adv = JPanel(GridBagLayout()).apply { isOpaque = false }
        fun put(c: JComponent, x: Int, y: Int, h: Int = 1) = adv.add(c, GridBagConstraints().apply {
            gridx = x; gridy = y; gridheight = h; weightx = 1.0; weighty = 1.0
            fill = GridBagConstraints.BOTH; insets = Insets(1, 2, 1, 2)
        })
        val left = listOf(
            ins("log", "log()", Neon.Cyan, "log base 10", 1), ins("ln", "ln()", Neon.Cyan, "natural log", 1),
            ins("mod", "mod(, )", Neon.Cyan, "remainder: mod(a, m)", 3), ins("x²", "^2", Neon.Cyan, "square"),
        )
        left.forEachIndexed { i, k -> put(k, 0, i) }
        val digits = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"))
        digits.forEachIndexed { y, r -> r.forEachIndexed { x, d -> put(ins(d, d, Neon.Purple, d), x + 1, y) } }
        put(ins("+", "+", Neon.Purple, "add"), 4, 0)
        put(ins("−", "-", Neon.Purple, "subtract"), 4, 1)
        put(ins(".", ".", Neon.Purple, "decimal point"), 1, 3)
        put(ins("0", "0", Neon.Purple, "0"), 2, 3)
        put(ins("×", "*", Neon.Purple, "multiply"), 3, 3)
        put(ins("÷", "/", Neon.Purple, "divide"), 4, 2)
        put(go("◀", Neon.Purple, "move the cursor left") { helper.move(-1) }, 0, 4)
        put(go("▶", Neon.Purple, "move the cursor right") { helper.move(1) }, 1, 4)
        put(go("CLEAR", Neon.Purple, "empty the box") { helper.clearBox() }, 2, 4)
        put(go("⌫", Neon.Cyan, "delete before the cursor") { helper.backspace() }, 3, 4)
        put(go("Enter", Neon.Green, "work it out (Enter)") { KeypadHub.calculate() }, 4, 3, 2)

        val more = JPanel(BorderLayout()).apply { isOpaque = false; add(fullKeyboard, BorderLayout.CENTER); isVisible = false }
        val moreButton = object : JButton("More keys ▾") {
            override fun paintComponent(g: Graphics) {
                val g2 = antialias(g)
                Neon.glow(g2, width, height, Neon.Cyan, 12, 2)
                g2.dispose()
                paintLabel(g)
            }
        }.apply {
            isFocusable = false; isContentAreaFilled = false; isBorderPainted = false; isOpaque = false
            foreground = Neon.Text
            border = BorderFactory.createEmptyBorder(2, 3, 2, 3)
            font = font.deriveFont(Font.BOLD, 11f)
            preferredSize = Dimension(140, 23)
            toolTipText = "Every key: the nine-pad keyboard with trig, calculus tools, constants and units"
            addActionListener {
                userChose = true
                more.isVisible = !more.isVisible
                if (more.isVisible) (fullKeyboard as? Keypad)?.showAlgebraKeys()
                text = if (more.isVisible) "Fewer keys ▴" else "More keys ▾"
                this@NeonKeypad.revalidate()
            }
        }
        val popOut = object : JButton("Pop Out Math Keyboard ⧉") {
            override fun paintComponent(g: Graphics) {
                val g2 = antialias(g)
                g2.color = Ink.Pop
                g2.fillRoundRect(2, 2, width - 5, height - 5, 12, 12)
                g2.dispose()
                paintLabel(g)
            }
        }.apply {
            isFocusable = false; isContentAreaFilled = false; isBorderPainted = false; isOpaque = false
            foreground = Color(20, 20, 20); font = font.deriveFont(Font.BOLD, 11f)
            border = BorderFactory.createEmptyBorder(2, 3, 2, 3)
            preferredSize = Dimension(140, 23)
            toolTipText = "Open the math keyboard in its own window that stays on top"
            addActionListener { KeypadHub.popOut() }
        }

        morePanel = more; moreToggle = moreButton
        fun section(s: JComponent) { s.alignmentX = 0f; add(s); add(Box.createVerticalStrut(3)) }
        section(NeonSection("MATRICES", matrices, inline = true))
        section(NeonSection("CALCULUS", calculus, inline = compact))
        section(NeonSection("GREEK", greek, inline = compact))
        section(NeonSection("ADVANCED", adv.apply { preferredSize = Dimension(290, 125) },
            JPanel(GridLayout(2, 2, 4, 2)).apply {
                isOpaque = false; add(moreButton); add(popOut)
                add(PillButton("½ Fraction", small = true) { KeypadHub.typeFraction() }.apply { toolTipText = "Type a fraction"; font = font.deriveFont(11f); preferredSize = Dimension(140, 23) })
                add(PillButton("📚 Formula", small = true) { KeypadHub.pasteFormula() }.apply { toolTipText = "Paste a Formula"; font = font.deriveFont(11f); preferredSize = Dimension(140, 23) })
            }))
        section(more)
    }
}
