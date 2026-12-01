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

    private fun withPad(body: (JTextArea, (String) -> Unit) -> Unit) {
        SwingUtilities.invokeAndWait {
            val oldInput = KeypadHub.activeInput
            val oldOwner = KeypadHub.owner
            val oldTarget = KeypadHub.mainTarget
            val field = object : JTextArea() { override fun isShowing(): Boolean = true }
            try {
                KeypadHub.owner = null           // no step-by-step window during the test
                KeypadHub.activeInput = { field }
                val keys = buttons(Keypad(floating = true))
                val press: (String) -> Unit = { label ->
                    val b = keys.lastOrNull { it.text == label }
                    assertNotNull("Missing button: $label", b)
                    b!!.doClick(0)
                }
                body(field, press)
            } finally {
                KeypadHub.activeInput = oldInput
                KeypadHub.owner = oldOwner
                KeypadHub.mainTarget = oldTarget
            }
        }
    }

    @Test fun fractionToDecimalButton() = withPad { f, press ->
        val cases = mapOf(
            "3/8" to "0.375", "1/3" to "0.(3)", "5/6" to "0.8(3)", "1/7" to "0.(142857)",
            "-1/4" to "-0.25", "1 1/2" to "1.5", "-2 3/4" to "-2.75", "10/5" to "2",
            "22/7" to "3.(142857)", "0/9" to "0", " 7 / 8 " to "0.875", "1/12" to "0.08(3)",
        )
        for ((src, want) in cases) {
            f.text = src; f.select(0, 0)
            press("Fraction to Decimal")
            assertEquals("whole box $src", want, f.text)
        }
        // Only the selection converts.
        f.text = "x + 3/4 = 2"; f.select(4, 7)
        press("Fraction to Decimal")
        assertEquals("x + 0.75 = 2", f.text)
    }

    @Test fun decimalToFractionButton() = withPad { f, press ->
        val cases = mapOf(
            "0.375" to "3/8", "0.(3)" to "1/3", "0.1(6)" to "1/6", "-0.25" to "-1/4",
            "2.5" to "5/2", "0.(142857)" to "1/7", "3" to "3", "1.0" to "1",
            "0.(9)" to "1", "-0.(3)" to "-1/3", "12.34" to "617/50", "0.08(3)" to "1/12",
        )
        for ((src, want) in cases) {
            f.text = src; f.select(0, 0)
            press("Decimal to Fraction")
            assertEquals("whole box $src", want, f.text)
        }
        f.text = "y = 0.5x"; f.select(4, 7)
        press("Decimal to Fraction")
        assertEquals("y = 1/2x", f.text)
    }

    @Test fun roundTrips() = withPad { f, press ->
        for (src in listOf("3/8", "1/3", "5/6", "-7/12", "22/7", "13/99", "1/1024")) {
            f.text = src; f.select(0, 0)
            press("Fraction to Decimal"); press("Decimal to Fraction")
            assertEquals("round trip $src", decimalToFraction(fractionToDecimal(src).result).result, f.text)
            assertEquals(evaluate(src), evaluate(f.text), 1e-12)
        }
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
}
