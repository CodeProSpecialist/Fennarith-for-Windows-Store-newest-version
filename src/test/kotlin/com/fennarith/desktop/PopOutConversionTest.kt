package com.fennarith.desktop

import com.fennarith.solver.engine.*
import org.junit.Assert.*
import org.junit.Test
import java.awt.Component
import java.awt.Container
import javax.swing.JButton
import javax.swing.JTextArea
import javax.swing.SwingUtilities

/** Presses the pop-out keyboard's conversion buttons and runs its conversion tools. */
class PopOutConversionTest {
    private fun buttons(c: Component): List<JButton> =
        (if (c is JButton) listOf(c) else emptyList()) +
        (if (c is Container) c.components.flatMap { buttons(it) } else emptyList())

    private fun withPad(body: (JTextArea, Keypad, (String) -> Unit) -> Unit) {
        SwingUtilities.invokeAndWait {
            val oldInput = KeypadHub.activeInput
            val oldOwner = KeypadHub.owner
            val oldTarget = KeypadHub.mainTarget
            val oldPad = KeypadHub.floatingPad
            val field = object : JTextArea() { override fun isShowing(): Boolean = true }
            try {
                KeypadHub.owner = null
                KeypadHub.activeInput = { field }
                val pad = Keypad(floating = true)
                KeypadHub.floatingPad = pad
                val keys = buttons(pad)
                val press: (String) -> Unit = { label ->
                    val b = keys.lastOrNull { it.text == label }
                    assertNotNull("Missing button: $label", b)
                    b!!.doClick(0)
                }
                body(field, pad, press)
            } finally {
                KeypadHub.activeInput = oldInput
                KeypadHub.owner = oldOwner
                KeypadHub.mainTarget = oldTarget
                KeypadHub.floatingPad = oldPad
            }
        }
    }

    @Test fun panelHasAllButtons() = withPad { _, pad, press ->
        for (b in listOf("Fraction to Decimal", "Decimal to Fraction", "Convert to decimal", "Insert", "Steps", "Clear text", "📋 Copy fraction", "📥 Paste", "Close")) {
            assertTrue("Missing $b", buttons(pad).any { it.text == b || (b == "Convert to decimal" && it.text.startsWith("Convert")) })
        }
        press("Fraction to Decimal")
        assertEquals(true, pad.convertMode)
        assertTrue(pad.decimalField.isShowingInLayout())
    }

    @Test fun typeAFractionPanel() {
        var pad: Keypad? = null
        withPad { _, p, press ->
            pad = p
            press("½ Type a fraction")
            assertNull(p.convertMode)
            assertTrue(p.decimalField.isShowingInLayout())
            assertTrue(buttons(p).any { it.text == "📋 Copy fraction" })
            assertTrue(buttons(p).any { it.text == "Clear text" })
            p.numeratorBox.text = "3"; p.denominatorBox.text = "x+1"
        }
        SwingUtilities.invokeAndWait {}   // let the live fraction box update
        SwingUtilities.invokeAndWait {
            val p = pad!!
            assertEquals("3/(x+1)", p.decimalField.text)
            assertFalse(p.decimalField.isEditable)
            buttons(p).last { it.text == "Clear text" }.doClick(0)
        }
        SwingUtilities.invokeAndWait {}
        SwingUtilities.invokeAndWait {
            val p = pad!!
            assertEquals("", p.numeratorBox.text + p.denominatorBox.text + p.decimalField.text)
        }
    }

    private fun JTextArea.isShowingInLayout() = generateSequence(parent) { it.parent }.takeWhile { it !is Keypad }.all { it.isVisible }

    @Test fun fractionToDecimalPanel() = withPad { f, pad, press ->
        val cases = mapOf(
            ("3" to "8") to "0.375", ("1" to "3") to "0.(3)", ("5" to "6") to "0.8(3)", ("1" to "7") to "0.(142857)",
            ("-1" to "4") to "-0.25", ("1" to "-2") to "-0.5", ("-1" to "-2") to "0.5", ("1 1" to "2") to "1.5",
            ("10" to "5") to "2", ("22" to "7") to "3.(142857)", ("0" to "9") to "0", ("1" to "12") to "0.08(3)",
        )
        f.text = ""; press("Fraction to Decimal")
        for ((nd, want) in cases) {
            pad.numeratorBox.text = nd.first; pad.denominatorBox.text = nd.second
            pad.runConvert()
            assertEquals("${nd.first}/${nd.second}", want, pad.decimalField.text)
        }
        pad.numeratorBox.text = "1"; pad.denominatorBox.text = "0"; pad.runConvert()
        assertTrue(pad.statusText.contains("0"))
        // Clear empties every box.
        press("Clear text")
        assertEquals("", pad.numeratorBox.text + pad.denominatorBox.text + pad.decimalField.text)
        // A selected fraction loads into the boxes, converts, and Insert puts the decimal back over it.
        f.text = "x + 3/4 = 2"; f.select(4, 7)
        press("Fraction to Decimal")
        assertEquals("3", pad.numeratorBox.text); assertEquals("4", pad.denominatorBox.text)
        assertEquals("0.75", pad.decimalField.text)
        press("Insert")
        assertEquals("x + 0.75 = 2", f.text)
    }

    @Test fun decimalToFractionPanel() = withPad { f, pad, press ->
        val cases = mapOf(
            "0.375" to ("3" to "8"), "0.(3)" to ("1" to "3"), "0.1(6)" to ("1" to "6"), "-0.25" to ("-1" to "4"),
            ".5" to ("1" to "2"), "-.25" to ("-1" to "4"), "2.5" to ("5" to "2"), "3" to ("3" to "1"),
            "0.(9)" to ("1" to "1"), "12.34" to ("617" to "50"), "1e-3" to ("1" to "1000"), "1,000.5" to ("2001" to "2"),
        )
        f.text = ""; press("Decimal to Fraction")
        for ((src, want) in cases) {
            pad.decimalField.text = src
            pad.runConvert()
            assertEquals(src, want, pad.numeratorBox.text to pad.denominatorBox.text)
        }
        pad.decimalField.text = "apple"; pad.runConvert()
        assertTrue(pad.statusText.startsWith("Use a decimal"))
        f.text = "y = 0.5x"; f.select(4, 7)
        press("Decimal to Fraction")
        assertEquals("0.5", pad.decimalField.text)
        assertEquals("1" to "2", pad.numeratorBox.text to pad.denominatorBox.text)
        press("Insert")
        assertEquals("y = 1/2x", f.text)
        press("Clear text")
        assertEquals("", pad.numeratorBox.text + pad.denominatorBox.text + pad.decimalField.text)
    }

    @Test fun conversionToolsOnThePad() {
        fun run(id: String, choice: String = "", vararg f: String) =
            TOOLS.first { it.id == id }.compute(f.toList(), choice).result
        // Defaults shown in the tool boxes.
        assertEquals("1/6", run("dec2frac", "", "0.1(6)"))
        assertEquals("0.8(3)", run("frac2dec", "", "5/6"))
        assertEquals("FF", run("base", "", "255", "10", "16"))
        // Base conversion both ways and odd bases.
        assertEquals("11111111", run("base", "", "255", "10", "2"))
        assertEquals("255", run("base", "", "FF", "16", "10"))
        assertEquals("255", run("base", "", "ff", "16", "10"))
        assertEquals("2S", run("base", "", "100", "10", "36"))
        assertEquals("0", run("base", "", "0", "10", "2"))
        assertEquals("511", run("base", "", "777", "8", "10"))
        // Complex polar form.
        val polar = run("complex", "Polar form of z₁", "3", "4", "0", "0")
        assertTrue("polar form: $polar", polar.contains("5"))
        // Bad inputs are refused, not mis-converted.
        for (bad in listOf(
            { decimalToFraction("apple") }, { decimalToFraction("") }, { decimalToFraction("0.()") },
            { fractionToDecimal("1/0") }, { fractionToDecimal("hello") }, { fractionToDecimal("") },
            { baseConvert("12", "10", "1") }, { baseConvert("12", "10", "37") }, { baseConvert("9", "8", "10") },
        )) assertTrue(runCatching { bad() }.isFailure)
    }

    @Test fun expandedAreaStaysUntilClose() = withPad { _, pad, press ->
        press("Fraction to Decimal")
        assertTrue(pad.expandedOpen)
        assertEquals(true, pad.convertMode)
        pad.numeratorBox.text = "3"; pad.denominatorBox.text = "8"
        pad.runConvert()
        assertEquals("0.375", pad.decimalField.text)
        press("Decimal to Fraction")
        assertTrue("stays open when switching", pad.expandedOpen)
        assertEquals(false, pad.convertMode)
        pad.decimalField.text = "0.75"; pad.runConvert()
        assertEquals("3", pad.numeratorBox.text); assertEquals("4", pad.denominatorBox.text)
        press("Close")
        assertFalse("only Close shuts it", pad.expandedOpen)
    }
}
