package com.fennarith.desktop

import com.fennarith.solver.engine.*
import com.fennarith.solver.engine.Action
import org.junit.Assert.*
import org.junit.Test
import java.awt.Component
import java.awt.Container
import javax.swing.JButton
import javax.swing.JTextArea
import javax.swing.SwingUtilities

class FloatingKeyboardTest {
    @Test fun numericRegressions() {
        assertEquals(7.0, evaluate("Ans+2", mapOf("ans" to 5.0)), 1e-12)
        assertEquals(1.0 / 6, evaluate("0.1(6)"), 1e-12)
        assertEquals(-1.0 / 3, evaluate("-0.(3)"), 1e-12)
        assertEquals(1.0, evaluate("sin(5*pi/2)"), 1e-12)
        assertTrue(tryEval("tan(5*pi/2)") is EvalResult.Err)
        assertEquals(-kotlin.math.ln(2e100), evaluate("asinh(-1e100)"), 1e-10)
        assertEquals(kotlin.math.ln(2e200), evaluate("acosh(1e200)"), 1e-10)
        assertEquals(120.0, evaluate("ncr(10,3)"), 1e-12)
        assertTrue(tryEval("ncr(1000000000,500000000)") is EvalResult.Err)
        assertTrue(tryEval("1/0") is EvalResult.Err)
        assertTrue(tryEval("sqrt(-1)") is EvalResult.Err)
    }

    @Test fun floatingKeysCallEngineAndTools() {
        SwingUtilities.invokeAndWait {
            val oldInput = KeypadHub.activeInput
            val oldCalculate = KeypadHub.calculate
            val oldAction = KeypadHub.setAction
            val oldTool = KeypadHub.openTool
            val oldAnswer = KeypadHub.answer
            val field = object : JTextArea() {
                override fun isShowing(): Boolean = true
            }
            var calculated = false
            var action: Action? = null
            var selected: Pair<String, String?>? = null
            try {
                KeypadHub.activeInput = { field }
                KeypadHub.calculate = { calculated = true }
                KeypadHub.setAction = { action = it }
                KeypadHub.openTool = { id, choice -> selected = id to choice }
                val pad = Keypad(floating = true)
                fun buttons(c: Component): List<JButton> =
                    (if (c is JButton) listOf(c) else emptyList()) +
                    (if (c is Container) c.components.flatMap { buttons(it) } else emptyList())
                val keys = buttons(pad).filter { it.parent != null && it.parent.isVisible }
                fun press(label: String) {
                    val b = keys.lastOrNull { it.text == label }
                    assertNotNull("Missing key: $label", b)
                    b!!.doClick(0)
                }
                press("7"); press("×"); press("8")
                assertEquals(56.0, evaluate(field.text), 1e-12)
                press("Compute"); assertTrue(calculated)
                press("d/dx"); assertEquals(Action.DIFFERENTIATE, action)
                press("Definite integral"); assertEquals("integral" to null, selected)
                press("Determinant"); assertEquals("matrix" to "Determinant", selected)
                for (tool in TOOLS) {
                    val button = keys.lastOrNull { it.text == tool.name && it.toolTipText == tool.blurb }
                    assertNotNull("Missing tool: ${tool.id}", button)
                    button!!.doClick(0)
                    assertEquals(tool.id to null, selected)
                }
                field.text = ""
                KeypadHub.answer = "0.5"
                press("Ans"); press("×"); press("8")
                assertEquals(4.0, evaluate(field.text), 1e-12)
            } finally {
                KeypadHub.activeInput = oldInput
                KeypadHub.calculate = oldCalculate
                KeypadHub.setAction = oldAction
                KeypadHub.openTool = oldTool
                KeypadHub.answer = oldAnswer
            }
        }
    }
}
