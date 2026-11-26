package com.fennarith.solver

import com.fennarith.solver.engine.*

/** Arithmetic, precedence, functions and parsing. */
object T1Arithmetic {
    fun run() {
        val r = Recorder("arithmetic")
        fun ev(s: String, angle: Angle = Angle.RAD) = evaluate(s, emptyMap(), angle)

        // --- basic four operations and precedence -------------------------
        r.num("2+3", 5.0) { ev("2+3") }
        r.num("7-9", -2.0) { ev("7-9") }
        r.num("6*7", 42.0) { ev("6*7") }
        r.num("84/4", 21.0) { ev("84/4") }
        r.num("2^10", 1024.0) { ev("2^10") }
        r.num("2+3*4", 14.0) { ev("2+3*4") }
        r.num("(2+3)*4", 20.0) { ev("(2+3)*4") }
        r.num("2+3*4-6/2", 11.0) { ev("2+3*4-6/2") }
        r.num("100-10-5", 85.0) { ev("100-10-5") }
        r.num("100/10/5", 2.0) { ev("100/10/5") }
        r.num("2-(3-4)", 3.0) { ev("2-(3-4)") }
        r.num("8/(4/2)", 4.0) { ev("8/(4/2)") }
        r.num("2*3+4*5", 26.0) { ev("2*3+4*5") }
        r.num("(1+2)*(3+4)", 21.0) { ev("(1+2)*(3+4)") }
        r.num("((2+3)*2-4)/3", 2.0) { ev("((2+3)*2-4)/3") }
        r.num("10/4", 2.5) { ev("10/4") }
        r.num("1/3", 1.0 / 3.0) { ev("1/3") }
        r.num("7/2+3/2", 5.0) { ev("7/2+3/2") }
        r.num("0.1+0.2", 0.3) { ev("0.1+0.2") }
        r.num("2.5*4", 10.0) { ev("2.5*4") }

        // --- powers and roots, including right associativity --------------
        r.num("2^3^2 is right-associative", 512.0) { ev("2^3^2") }
        r.num("-3^2", -9.0) { ev("-3^2") }
        r.num("(-3)^2", 9.0) { ev("(-3)^2") }
        r.num("-2^2", -4.0) { ev("-2^2") }
        r.num("2^-1", 0.5) { ev("2^-1") }
        r.num("2^0", 1.0) { ev("2^0") }
        r.num("0^0", 1.0) { ev("0^0") }
        r.num("4^0.5", 2.0) { ev("4^0.5") }
        r.num("16^(1/4)", 2.0) { ev("16^(1/4)") }
        r.num("(-8)^(1/3) odd root of a negative", -2.0, 1e-9) { ev("(-8)^(1/3)") }
        r.num("27^(2/3)", 9.0, 1e-9) { ev("27^(2/3)") }
        r.num("sqrt(16)", 4.0) { ev("sqrt(16)") }
        r.num("sqrt(2)", Math.sqrt(2.0)) { ev("sqrt(2)") }
        r.num("sqrt(sqrt(81))", 3.0) { ev("sqrt(sqrt(81))") }
        r.num("cbrt(27)", 3.0) { ev("cbrt(27)") }
        r.num("cbrt(-8)", -2.0) { ev("cbrt(-8)") }
        r.num("5^2+12^2 then root", 13.0) { ev("sqrt(5^2+12^2)") }

        // --- unary signs --------------------------------------------------
        r.num("--3", 3.0) { ev("--3") }
        r.num("3+-2", 1.0) { ev("3+-2") }
        r.num("3*-2", -6.0) { ev("3*-2") }
        r.num("-(-4)", 4.0) { ev("-(-4)") }
        r.num("+5", 5.0) { ev("+5") }
        r.num("-0.5*4", -2.0) { ev("-0.5*4") }

        // --- implicit multiplication --------------------------------------
        r.num("2(3+4)", 14.0) { ev("2(3+4)") }
        r.num("(2)(3)", 6.0) { ev("(2)(3)") }
        r.num("2pi", 2 * Math.PI) { ev("2pi") }
        r.num("3(2)(4)", 24.0) { ev("3(2)(4)") }
        r.num("(1+1)(2+2)", 8.0) { ev("(1+1)(2+2)") }
        r.num("2x with x=5", 10.0) { evaluate("2x", mapOf("x" to 5.0)) }
        r.num("xy with x=3 y=4", 12.0) { evaluate("xy", mapOf("x" to 3.0, "y" to 4.0)) }
        r.num("4x^2 with x=3", 36.0) { evaluate("4x^2", mapOf("x" to 3.0)) }

        // --- constants ----------------------------------------------------
        r.num("pi", Math.PI) { ev("pi") }
        r.num("e", Math.E) { ev("e") }
        r.num("tau", 2 * Math.PI) { ev("tau") }
        r.num("pi*e", Math.PI * Math.E) { ev("pi*e") }
        r.num("π symbol", Math.PI) { ev("π") }

        // --- scientific notation ------------------------------------------
        r.num("1e3", 1000.0) { ev("1e3") }
        r.num("1.5e-2", 0.015) { ev("1.5e-2") }
        r.num("2e2+1", 201.0) { ev("2e2+1") }
        r.num("3E4", 30000.0) { ev("3E4") }

        // --- percent and factorial ----------------------------------------
        r.num("50%", 0.5) { ev("50%") }
        r.num("200*15%", 30.0) { ev("200*15%") }
        r.num("10%+5", 5.1) { ev("10%+5") }
        r.num("3!", 6.0) { ev("3!") }
        r.num("5!", 120.0) { ev("5!") }
        r.num("0!", 1.0) { ev("0!") }
        r.num("10!", 3628800.0) { ev("10!") }
        r.num("(2+1)!", 6.0) { ev("(2+1)!") }
        r.num("fact(6)", 720.0) { ev("fact(6)") }

        // --- absolute value, floor, ceiling, rounding ---------------------
        r.num("abs(-7)", 7.0) { ev("abs(-7)") }
        r.num("|-5| bars", 5.0) { ev("|-5|") }
        r.num("|3-7| bars", 4.0) { ev("|3-7|") }
        r.num("floor(3.7)", 3.0) { ev("floor(3.7)") }
        r.num("floor(-3.2)", -4.0) { ev("floor(-3.2)") }
        r.num("ceil(3.2)", 4.0) { ev("ceil(3.2)") }
        r.num("ceil(-3.7)", -3.0) { ev("ceil(-3.7)") }
        r.num("round(2.5) half away from zero", 3.0) { ev("round(2.5)") }
        r.num("round(-2.5)", -3.0) { ev("round(-2.5)") }
        r.num("round(2.4)", 2.0) { ev("round(2.4)") }
        r.num("sign(-4)", -1.0) { ev("sign(-4)") }
        r.num("sign(9)", 1.0) { ev("sign(9)") }

        // --- exponentials and logs ----------------------------------------
        r.num("exp(0)", 1.0) { ev("exp(0)") }
        r.num("exp(1)", Math.E) { ev("exp(1)") }
        r.num("ln(e)", 1.0) { ev("ln(e)") }
        r.num("ln(1)", 0.0) { ev("ln(1)") }
        r.num("ln(exp(5))", 5.0) { ev("ln(exp(5))") }
        r.num("log(1000)", 3.0) { ev("log(1000)") }
        r.num("log(1)", 0.0) { ev("log(1)") }
        r.num("log(8,2) base form", 3.0) { ev("log(8,2)") }
        r.num("log(81,3)", 4.0) { ev("log(81,3)") }
        r.num("log2(1024)", 10.0) { ev("log2(1024)") }
        r.num("e^(ln(7))", 7.0) { ev("e^(ln(7))") }
        r.num("log(10^5)", 5.0) { ev("log(10^5)") }

        // --- trigonometry, radians ----------------------------------------
        r.num("sin(0)", 0.0) { ev("sin(0)") }
        r.num("sin(pi/2)", 1.0) { ev("sin(pi/2)") }
        r.num("sin(pi) snaps to 0", 0.0, 1e-9) { ev("sin(pi)") }
        r.num("cos(0)", 1.0) { ev("cos(0)") }
        r.num("cos(pi)", -1.0) { ev("cos(pi)") }
        r.num("tan(0)", 0.0) { ev("tan(0)") }
        r.num("tan(pi/4)", 1.0) { ev("tan(pi/4)") }
        r.num("sin^2+cos^2 identity", 1.0) { ev("sin(1.1)^2+cos(1.1)^2") }
        r.num("asin(1)", Math.PI / 2) { ev("asin(1)") }
        r.num("acos(0)", Math.PI / 2) { ev("acos(0)") }
        r.num("atan(1)", Math.PI / 4) { ev("atan(1)") }
        r.num("sin^2(x) power form", Math.pow(Math.sin(0.7), 2.0)) { ev("sin^2(0.7)") }

        // --- trigonometry, degrees ----------------------------------------
        r.num("deg sin(30)", 0.5, 1e-12) { ev("sin(30)", Angle.DEG) }
        r.num("deg sin(90)", 1.0) { ev("sin(90)", Angle.DEG) }
        r.num("deg sin(180) snaps to 0", 0.0, 1e-9) { ev("sin(180)", Angle.DEG) }
        r.num("deg cos(60)", 0.5, 1e-12) { ev("cos(60)", Angle.DEG) }
        r.num("deg cos(0)", 1.0) { ev("cos(0)", Angle.DEG) }
        r.num("deg tan(45)", 1.0, 1e-12) { ev("tan(45)", Angle.DEG) }
        r.num("deg asin(0.5)", 30.0, 1e-12) { ev("asin(0.5)", Angle.DEG) }
        r.num("deg acos(0.5)", 60.0, 1e-12) { ev("acos(0.5)", Angle.DEG) }
        r.num("deg atan(1)", 45.0, 1e-12) { ev("atan(1)", Angle.DEG) }
        r.num("deg cos(90) snaps to 0", 0.0, 1e-9) { ev("cos(90)", Angle.DEG) }

        // --- hyperbolics ---------------------------------------------------
        r.num("sinh(0)", 0.0) { ev("sinh(0)") }
        r.num("cosh(0)", 1.0) { ev("cosh(0)") }
        r.num("tanh(0)", 0.0) { ev("tanh(0)") }
        r.num("cosh^2-sinh^2 identity", 1.0) { ev("cosh(1.3)^2-sinh(1.3)^2") }

        // --- bare-function application -------------------------------------
        r.num("sqrt 9 without parens", 3.0) { ev("sqrt 9") }
        r.num("sin 0 without parens", 0.0) { ev("sin 0") }
        r.num("√16 symbol", 4.0) { ev("√16") }
        r.num("3² superscript", 9.0) { ev("3²") }
        r.num("2³ superscript", 8.0) { ev("2³") }
        r.num("× symbol", 12.0) { ev("3×4") }
        r.num("÷ symbol", 4.0) { ev("12÷3") }
        r.num("− unicode minus", 1.0) { ev("3−2") }

        // --- deep nesting and whitespace ------------------------------------
        r.num("nested parens", 42.0) { ev("((((42))))") }
        r.num("whitespace tolerant", 7.0) { ev("  3  +  4  ") }
        r.num("long chain", 55.0) { ev("1+2+3+4+5+6+7+8+9+10") }
        r.num("mixed deep", 1.5) { ev("(2*(3+(4-(5-3))))/((1+1)*2)-1") }

        // --- inputs that must be refused with a readable reason -------------
        r.rejects("2+ incomplete") { ev("2+") }
        r.rejects("(2+3 unbalanced") { ev("(2+3") }
        r.rejects("2+3) unbalanced") { ev("2+3)") }
        r.rejects("1/0 division by zero") { ev("1/0") }
        r.rejects("sqrt(-1) not real") { ev("sqrt(-1)") }
        r.rejects("ln(0)") { ev("ln(0)") }
        r.rejects("ln(-2)") { ev("ln(-2)") }
        r.rejects("log(-5)") { ev("log(-5)") }
        r.rejects("asin(2) out of domain") { ev("asin(2)") }
        r.rejects("acos(-3) out of domain") { ev("acos(-3)") }
        r.rejects("(-1)! negative factorial") { ev("(-1)!") }
        r.rejects("2.5! non-integer factorial") { ev("2.5!") }
        r.rejects("200! too large") { ev("200!") }
        r.rejects("deg tan(90) undefined") { ev("tan(90)", Angle.DEG) }
        r.rejects("unknown symbol @") { ev("2@3") }
        r.rejects("bare x has no value") { ev("x") }
        r.rejects("unmatched absolute bar") { ev("|3") }
        r.rejects("empty input") { ev("   ") }
        r.rejects("unknown function") { ev("frobnicate(2)") }
        r.rejects("log with no input") { ev("log()") }
        r.rejects("stray comma") { ev("2,3") }
        r.rejects("double operator") { ev("2**3") }
        r.rejects("3..5 malformed decimal") { ev("3..5") }
    }
}
