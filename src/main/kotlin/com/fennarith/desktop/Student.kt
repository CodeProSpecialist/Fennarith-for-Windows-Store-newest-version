package com.fennarith.desktop

import com.fennarith.solver.engine.*
import com.fennarith.solver.engine.Action
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import java.awt.event.KeyEvent
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.swing.*
import kotlin.math.abs

/*
 * Help for a student working through a long night of homework with pencil
 * and paper: checking their own answers, copying steps one at a time,
 * a saved and printable record of the session, and a study timer.
 */

/** Turns display text back into something the parser reads: π, √, |x|, "+ C", "d/dx =". */
internal fun cleanMath(s: String): String = s
    .replace("∫ =", "").replace("d²/dx² =", "").replace("d/dx =", "")
    .replace(Regex("\\+\\s*C\\s*$"), "")
    .replace("−", "-").replace("·", "*").replace("×", "*").replace("÷", "/")
    .trim()

private fun approxEqual(a: Double, b: Double) = abs(a - b) <= 1e-6 * maxOf(1.0, abs(a), abs(b))

/** Splits "x = 2 or x = 3" or "2, 3" into numbers. */
private fun values(text: String): List<Double>? {
    val parts = text.split(Regex("\\s+or\\s+|,|;|\\band\\b")).map { it.substringAfterLast("=").trim() }.filter { it.isNotEmpty() }
    if (parts.isEmpty()) return null
    return parts.map { p -> (tryEval(cleanMath(p)) as? EvalResult.Ok)?.value ?: return null }
}

/**
 * Compares the student's own answer with Fennarith's. Returns a short,
 * friendly verdict. Solutions are compared as sets of values, expressions by
 * evaluating both at several points, antiderivatives up to the constant C.
 */
fun checkAnswer(action: Action, work: Work, mine: String): Pair<Boolean, String> {
    val answer = mine.trim()
    if (answer.isEmpty()) return false to "Type your answer first."
    val result = work.result
    try {
        when (action) {
            Action.SOLVE, Action.EVALUATE -> {
                val theirs = values(result) ?: return false to "Fennarith's answer isn't a list of numbers, so compare it by eye."
                val yours = values(answer) ?: return false to "Couldn't read \"$answer\" as numbers. Try e.g. 2, 3 or x = 2 or x = 3."
                val missing = theirs.filter { t -> yours.none { approxEqual(it, t) } }
                val extra = yours.filter { y -> theirs.none { approxEqual(it, y) } }
                return when {
                    missing.isEmpty() && extra.isEmpty() -> true to "✔ Correct! Your answer matches."
                    extra.isEmpty() -> false to "Almost: you're missing ${missing.joinToString { prettyNum(it) }}."
                    else -> false to "✘ Not quite. ${extra.joinToString { prettyNum(it) }} doesn't check out. Look at the steps."
                }
            }
            Action.INEQUALITY -> {
                val same = result.replace(" ", "").equals(answer.replace(" ", ""), ignoreCase = true)
                return if (same) true to "✔ Correct!" else false to "Compare with Fennarith's answer: $result"
            }
            else -> {
                val target = cleanMath(result.substringAfterLast("=").let { if (action == Action.INTEGRATE) result.substringAfter("=") else it })
                val f = compileFn(target)
                val g = compileFn(cleanMath(answer.substringAfterLast("=")))
                val xs = listOf(0.37, 0.81, 1.29, 1.77, 2.43, -0.63, 3.1)
                val diffs = xs.mapNotNull { x ->
                    try { val a = f(x); val b = g(x); if (a.isFinite() && b.isFinite()) a - b else null } catch (e: MathError) { null }
                }
                if (diffs.size < 3) return false to "Couldn't compare these two. Check the steps by eye."
                return if (action == Action.INTEGRATE) {
                    // Antiderivatives may differ by a constant.
                    if (diffs.all { approxEqual(it, diffs.first()) }) true to "✔ Correct! (Up to the constant C.)"
                    else false to "✘ Not quite. Differentiate your answer: it should give back the integrand."
                } else {
                    if (diffs.all { abs(it) <= 1e-6 * maxOf(1.0, abs(it)) }) true to "✔ Correct! Same expression, even if written differently."
                    else false to "✘ Not quite. Your expression gives different values. Look at the steps."
                }
            }
        }
    } catch (e: MathError) {
        return false to "Couldn't read your answer: ${e.message}"
    }
}

/**
 * Copy to paper: one step at a time in very large type, with Back and Next
 * (or the arrow keys and Space), so a tired student can write each line
 * down without losing their place.
 */
fun showStepByStep(owner: JFrame, title: String, problem: String, work: Work) {
    val steps = listOf("Problem:  $problem") + work.lines + listOf("Answer:  ${work.result}")
    var at = 0
    val dialog = JDialog(owner, "Copy to paper — $title", false)
    val counter = JLabel().apply { font = font.deriveFont(Font.BOLD, 18f); foreground = Ink.Muted }
    val text = JTextArea().apply {
        isEditable = false; lineWrap = true; wrapStyleWord = true
        font = font.deriveFont(30f)
        margin = java.awt.Insets(24, 28, 24, 28)
    }
    val back = JButton("◀ Back")
    val next = JButton("Next ▶")
    fun show() {
        at = at.coerceIn(0, steps.size - 1)
        text.text = steps[at]
        text.foreground = if (at == steps.size - 1) Ink.Neon else Ink.Chalk
        counter.text = when (at) { 0 -> "The problem"; steps.size - 1 -> "The answer"; else -> "Step $at of ${steps.size - 2}" }
        back.isEnabled = at > 0
        next.text = if (at == steps.size - 1) "Done ✔" else "Next ▶"
    }
    back.addActionListener { at--; show() }
    next.addActionListener { if (at == steps.size - 1) dialog.dispose() else { at++; show() } }
    listOf(back, next).forEach { it.font = it.font.deriveFont(Font.BOLD, 20f); it.preferredSize = Dimension(160, 50) }
    dialog.contentPane.add(JPanel(BorderLayout(0, 10)).apply {
        border = BorderFactory.createEmptyBorder(14, 16, 14, 16)
        add(counter, BorderLayout.NORTH)
        add(JScrollPane(text).apply { verticalScrollBarPolicy = JScrollPane.VERTICAL_SCROLLBAR_ALWAYS }, BorderLayout.CENTER)
        add(JPanel(BorderLayout()).apply {
            add(JLabel("Tip: arrow keys or Space move between steps").apply { foreground = Ink.Muted }, BorderLayout.WEST)
            add(JPanel(FlowLayout(FlowLayout.TRAILING)).apply { add(back); add(next) }, BorderLayout.EAST)
        }, BorderLayout.SOUTH)
    })
    val keys = dialog.rootPane
    fun bind(key: Int, name: String, run: () -> Unit) {
        keys.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key, 0), name)
        keys.actionMap.put(name, object : AbstractAction() { override fun actionPerformed(e: java.awt.event.ActionEvent) = run() })
    }
    bind(KeyEvent.VK_RIGHT, "next") { next.doClick() }
    bind(KeyEvent.VK_SPACE, "space") { next.doClick() }
    bind(KeyEvent.VK_LEFT, "back") { if (back.isEnabled) back.doClick() }
    bind(KeyEvent.VK_ESCAPE, "close") { dialog.dispose() }
    dialog.setSize(minOf(900, owner.width - 60), minOf(520, owner.height - 60))
    dialog.setLocationRelativeTo(owner)
    show()
    dialog.isVisible = true
}

/** Saved session: each line is number, action and the problem, tab-separated. */
object Homework {
    private val file: File get() = File(StoreFiles.stateDir, "homework-history.tsv")

    fun save(items: List<Triple<String, Action, String>>) {
        try {
            file.writeText(items.joinToString("\n") { (n, a, p) -> "${n.replace("\t", " ")}\t${a.name}\t${p.replace("\t", " ").replace("\n", "⏎")}" })
        } catch (e: Exception) { }
    }

    fun load(): List<Triple<String, Action, String>> = try {
        file.readLines().mapNotNull { line ->
            val parts = line.split("\t")
            if (parts.size != 3) null
            else runCatching { Triple(parts[0], Action.valueOf(parts[1]), parts[2].replace("⏎", "\n")) }.getOrNull()
        }
    } catch (e: Exception) { emptyList() }

    /** Writes a printable page of the whole session and returns it. */
    fun export(entries: List<Triple<String, String, Work?>>): File {
        fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val now = LocalDateTime.now()
        val docs = File(System.getProperty("user.home"), "Documents").takeIf { it.isDirectory } ?: File(System.getProperty("user.home"))
        val out = File(docs, "Fennarith homework " + now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH-mm")) + ".html")
        val body = entries.joinToString("\n") { (number, problem, work) ->
            val steps = work?.lines?.joinToString("") { "<li>${esc(it)}</li>" } ?: ""
            """<section><h2>${esc(number.ifBlank { "Problem" })}</h2><p class="q">${esc(problem)}</p>""" +
                (if (work != null) """<p class="a">${esc(work.result)}</p><ol>$steps</ol>""" else "<p>No answer.</p>") + "</section>"
        }
        out.writeText("""<!DOCTYPE html><html><head><meta charset="utf-8"><title>Fennarith homework</title>
<style>body{font-family:Segoe UI,Arial,sans-serif;max-width:820px;margin:24px auto;color:#121512}
h1{color:#0F6E56}section{border:1px solid #DDE4DF;border-radius:12px;padding:12px 18px;margin:12px 0;page-break-inside:avoid}
h2{font-size:15px;color:#4A5750;margin:0}.q{font-size:18px}.a{font-size:22px;font-weight:bold;color:#0F6E56}li{margin:4px 0}
@media print{button{display:none}}</style></head><body>
<h1>Fennarith homework — ${now.format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy h:mm a"))}</h1>
<button onclick="window.print()">Print</button>
$body
</body></html>""")
        return out
    }
}

/** A running study clock with a gentle break reminder every 50 minutes. */
class StudyTimer(private val owner: () -> JFrame?, private val label: JLabel, private val done: () -> Int) {
    private var seconds = 0
    private var running = true
    private var sinceBreak = 0
    private val tick = Timer(1000) {
        if (running) { seconds++; sinceBreak++ }
        label.text = "⏱ ${seconds / 3600}:${"%02d".format(seconds / 60 % 60)}:${"%02d".format(seconds % 60)}   ·   ✔ ${done()} done"
        if (running && sinceBreak >= 50 * 60) { sinceBreak = 0; breakReminder() }
    }

    fun start() = tick.start()
    fun toggle(): Boolean { running = !running; return running }

    private fun breakReminder() {
        val w = owner() ?: return
        val choice = JOptionPane.showOptionDialog(w,
            "You've been working for 50 minutes.\nStand up, stretch, get some water — a 10-minute break helps the next hour go faster.",
            "Time for a short break", JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, null,
            arrayOf("Take a 10-minute break", "Keep going"), "Take a 10-minute break")
        if (choice == 0) {
            running = false
            Timer(10 * 60 * 1000) {
                running = true
                JOptionPane.showMessageDialog(owner(), "Break's over. You've got this!", "Back to it", JOptionPane.INFORMATION_MESSAGE)
            }.apply { isRepeats = false; start() }
        }
    }
}

val TYPING_HELP = """<html><body style='width:420px'>
<h3>How to type a problem</h3>
<table cellpadding='3'>
<tr><td><b>2x + 3 = 11</b></td><td>an equation (has =) — press Enter to solve</td></tr>
<tr><td><b>x^2</b> or <b>x²</b></td><td>powers</td></tr>
<tr><td><b>(x+1)/(x-2)</b></td><td>fractions: put tops and bottoms in brackets (or use a/b)</td></tr>
<tr><td><b>sqrt(x)</b> or <b>√x</b></td><td>square root</td></tr>
<tr><td><b>sin(x)</b>, <b>ln(x)</b>, <b>log(x, 2)</b></td><td>functions need brackets</td></tr>
<tr><td><b>2pi</b>, <b>3x</b>, <b>2(x+1)</b></td><td>multiplication signs can be left out</td></tr>
<tr><td><b>x^2 - 4 &lt; 0</b></td><td>inequalities</td></tr>
<tr><td><b>x*exp(x)</b> then <b>∫</b></td><td>integrals: type the function, press ∫</td></tr>
</table>
<p><b>Enter</b> solves &nbsp;·&nbsp; <b>Shift+Enter</b> new line &nbsp;·&nbsp; the keypad has every symbol.</p>
</body></html>""".replace("\n", "")

/**
 * Next Step: reveals the solution one step at a time, so a student can try
 * each step on paper before peeking at the next. A small window that stays
 * on top; a new problem starts again from step 1.
 */
/** One problem the Helpful Next Step window can walk through. */
class StepTask(val label: String, val work: () -> Work)

/** Screens the Helpful Next Step window can help with. */
val STEP_SCREENS = listOf("Calculator", "Solve", "Graphing", "Tools", "Math Tutor", "College Math")

class NextStepHelper(
    private val owner: () -> JFrame,
    private val units: () -> Angle,
    private val taskFor: (String) -> StepTask?,
) {
    private var problem = ""
    private var steps: List<String> = emptyList()
    private var shown = 0
    private var work: Work? = null
    private var dialog: JDialog? = null
    private var screen = "Solve"
    private val chooser = JPanel(java.awt.GridLayout(0, 3, 6, 6))
    private val counter = JLabel(" ").apply { font = font.deriveFont(Font.BOLD, 16f); foreground = Ink.Muted }
    private val text = JTextArea().apply {
        isEditable = false; lineWrap = true; wrapStyleWord = true
        font = font.deriveFont(22f); margin = java.awt.Insets(14, 16, 14, 16)
    }
    private val nextButton = JButton("Next step ▶")

    /** Opens the window on the page the student is on, with buttons for the other pages. */
    fun open(currentTab: String) {
        val current = currentTab.takeIf { it in STEP_SCREENS }
        chooser.removeAll()
        val order = listOfNotNull(current) + STEP_SCREENS.filter { it != current }
        val buttons = order.map { name ->
            JButton(if (name == current) "★ $name" else name).apply {
                isFocusable = false
                putClientProperty("screen", name)
                addActionListener { help(name) }
                if (name == current) toolTipText = "The screen you are on"
            }
        }
        buttons.forEach { chooser.add(it) }
        show()
        help(current ?: "Solve")
    }

    private fun highlight() {
        for (c in chooser.components) {
            val b = c as? JButton ?: continue
            val on = b.getClientProperty("screen") == screen
            b.font = b.font.deriveFont(if (on) Font.BOLD else Font.PLAIN)
            b.background = if (on) java.awt.Color(0x1F, 0x7A, 0x5C) else null
            b.foreground = if (on) java.awt.Color.WHITE else null
            b.isOpaque = on
        }
        chooser.revalidate(); chooser.repaint()
    }

    private fun help(name: String) {
        screen = name
        highlight()
        val task = taskFor(name)
        if (task == null) {
            problem = ""; work = null; steps = emptyList()
            counter.text = name
            text.text = "There is no problem on the $name screen yet. Type one there, then press Helpful Next Step info."
            nextButton.isEnabled = false
            return
        }
        val key = "$name|${task.label}"
        if (key == problem && work != null) { shown = 0; reveal(); return }
        problem = key
        shown = 0
        work = null
        steps = emptyList()
        counter.text = "$name  ·  ${task.label}"
        text.text = "Working…"
        nextButton.isEnabled = false
        object : SwingWorker<Work, Unit>() {
            override fun doInBackground() = task.work()
            override fun done() {
                if (problem != key) return
                try {
                    val w = get()
                    work = w
                    steps = w.lines + listOf("Answer:  ${w.result}")
                    reveal()
                } catch (e: Exception) {
                    val why = ((e as? java.util.concurrent.ExecutionException)?.cause as? MathError)?.message
                    text.text = why ?: "Couldn't work out the steps for this problem."
                    nextButton.isEnabled = false
                }
            }
        }.execute()
    }

    private val label get() = problem.substringAfter('|')

    private fun reveal() {
        if (steps.isEmpty()) return
        shown = (shown + 1).coerceAtMost(steps.size)
        val last = shown == steps.size
        counter.text = if (last) "The answer  ·  $label" else "Step $shown of ${steps.size - 1}  ·  $label"
        text.text = steps.take(shown).mapIndexed { i, s -> if (i == steps.size - 1) s else "${i + 1}.  $s" }.joinToString("\n\n")
        text.foreground = Ink.Chalk
        nextButton.isEnabled = !last
        nextButton.text = if (last) "All steps shown ✔" else "Next step ▶"
        SwingUtilities.invokeLater { text.caretPosition = text.document.length }
    }

    private fun show() {
        val d = dialog ?: JDialog(owner(), "Helpful Next Step info", false).also { d ->
            d.isAlwaysOnTop = true
            nextButton.font = nextButton.font.deriveFont(Font.BOLD, 18f)
            nextButton.addActionListener { reveal() }
            val all = JButton("Show all steps").apply {
                addActionListener { work?.let { showStepByStep(owner(), "All steps", label, it) } }
            }
            val restart = JButton("Start over").apply { addActionListener { shown = 0; reveal() } }
            val copyA = JButton("Copy Answer").apply { addActionListener { work?.let { copyAnswer(it) } } }
            val copyS = JButton("Copy All Steps").apply { addActionListener { work?.let { copySteps(label, it) } } }
            d.contentPane.add(JPanel(BorderLayout(0, 8)).apply {
                border = BorderFactory.createEmptyBorder(12, 14, 12, 14)
                add(JPanel(BorderLayout(0, 6)).apply { add(JLabel("Which screen do you need help with?").apply { font = font.deriveFont(Font.BOLD, 15f) }, BorderLayout.NORTH); add(chooser, BorderLayout.CENTER); add(counter, BorderLayout.SOUTH) }, BorderLayout.NORTH)
                add(JScrollPane(text).apply { verticalScrollBarPolicy = JScrollPane.VERTICAL_SCROLLBAR_ALWAYS }, BorderLayout.CENTER)
                add(JPanel(java.awt.GridLayout(2, 3, 6, 6)).apply { add(copyA); add(copyS); add(restart); add(all); add(JLabel()); add(nextButton) }, BorderLayout.SOUTH)
            })
            d.rootPane.defaultButton = nextButton
            d.setSize(660, 540)
            val o = owner()
            d.setLocation(o.x + o.width - d.width - 30, o.y + 120)
            dialog = d
        }
        d.isVisible = true
        d.toFront()
    }
}
