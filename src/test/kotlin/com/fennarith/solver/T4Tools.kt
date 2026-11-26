package com.fennarith.solver

import com.fennarith.solver.engine.*

/** Fractions, systems, matrices, complex numbers, stats and number theory. */
object T4Tools {
    fun run() {
        val r = Recorder("tools")

        // --- decimal to fraction ---------------------------------------------
        listOf(
            "0.5" to "1/2", "0.25" to "1/4", "0.75" to "3/4", "0.2" to "1/5",
            "0.125" to "1/8", "0.6" to "3/5", "1.5" to "3/2", "2.75" to "11/4",
            "0.05" to "1/20", "-0.5" to "-1/2", "3" to "3", "0.333" to "333/1000",
            "0.(3)" to "1/3", "0.(6)" to "2/3", "0.1(6)" to "1/6", "0.(142857)" to "1/7",
            "0.(09)" to "1/11", "1.(3)" to "4/3", "0.0(3)" to "1/30", "0.(1)" to "1/9",
        ).forEach { (input, want) ->
            r.text("decimal $input to a fraction", want) { decimalToFraction(input).result }
        }
        r.rejects("not a decimal") { decimalToFraction("apple") }
        r.rejects("empty repeat block") { decimalToFraction("0.()") }

        // --- fraction to decimal ----------------------------------------------
        listOf(
            "1/2" to "0.5", "1/4" to "0.25", "3/4" to "0.75", "1/8" to "0.125",
            "1/3" to "0.(3)", "2/3" to "0.(6)", "1/6" to "0.1(6)", "1/7" to "0.(142857)",
            "1/11" to "0.(09)", "5/6" to "0.8(3)", "1 1/2" to "1.5", "2 3/4" to "2.75",
            "7/2" to "3.5", "9/3" to "3", "-1/2" to "-0.5", "1/9" to "0.(1)",
        ).forEach { (input, want) ->
            r.text("fraction $input to a decimal", want) { fractionToDecimal(input).result }
        }
        r.rejects("zero denominator") { fractionToDecimal("1/0") }
        r.rejects("not a fraction") { fractionToDecimal("hello") }

        r.text("right triangle area, perimeter and angles",
            "Area = 6 · Perimeter = 12\nA = 36.8698976458° · B = 53.1301023542° · C = 90°"
        ) { triangleSSS(3.0, 4.0, 5.0).result }
        r.rejects("degenerate triangle") { triangleSSS(1.0, 2.0, 3.0) }
        r.text("system with differently scaled rows", "x = 2,  y = 3") {
            solveLinearSystem(listOf(listOf(1e-20, 0.0, 2e-20), listOf(0.0, 1e20, 3e20))).result
        }
        r.text("zero row with a tiny nonzero constant", "No solution") {
            solveLinearSystem(listOf(listOf(0.0, 0.0, 1e-20), listOf(1.0, 0.0, 1.0))).result
        }

        // --- 2x2 systems --------------------------------------------------------
        r.text("system x+y=5, x-y=1", "x = 3,  y = 2") { solveSystem("1", "1", "5", "1", "-1", "1").result }
        r.text("system 2x+3y=12, x-y=1", "x = 3,  y = 2") { solveSystem("2", "3", "12", "1", "-1", "1").result }
        r.text("system x+y=2, 2x+2y=4 same line", "Infinitely many solutions") {
            solveSystem("1", "1", "2", "2", "2", "4").result
        }
        r.text("system x+y=1, x+y=2 parallel", "No solution") {
            solveSystem("1", "1", "1", "1", "1", "2").result
        }
        r.text("system 3x+2y=16, 5x-y=5", "x = 2,  y = 5") { solveSystem("3", "2", "16", "5", "-1", "5").result }
        r.text("system 4x=8, y=3", "x = 2,  y = 3") { solveSystem("4", "0", "8", "0", "1", "3").result }

        // --- NxN linear systems by Gauss-Jordan ----------------------------------
        r.text("3x3 identity system", "x = 1,  y = 2,  z = 3") {
            solveLinearSystem(listOf(
                listOf(1.0, 0.0, 0.0, 1.0),
                listOf(0.0, 1.0, 0.0, 2.0),
                listOf(0.0, 0.0, 1.0, 3.0),
            )).result
        }
        r.text("3x3 general system", "x = 1,  y = 2,  z = 3") {
            solveLinearSystem(listOf(
                listOf(1.0, 1.0, 1.0, 6.0),
                listOf(2.0, -1.0, 1.0, 3.0),
                listOf(1.0, 2.0, -1.0, 2.0),
            )).result
        }
        r.text("3x3 inconsistent", "No solution") {
            solveLinearSystem(listOf(
                listOf(1.0, 1.0, 1.0, 1.0),
                listOf(1.0, 1.0, 1.0, 2.0),
                listOf(2.0, 2.0, 2.0, 3.0),
            )).result
        }
        r.check("3x3 dependent", "infinitely many") {
            val s = solveLinearSystem(listOf(
                listOf(1.0, 1.0, 1.0, 3.0),
                listOf(2.0, 2.0, 2.0, 6.0),
                listOf(3.0, 3.0, 3.0, 9.0),
            )).result
            s.startsWith("Infinitely many") to s
        }

        // --- exponential and log equations -----------------------------------------
        r.text("2^x=32", "x = 5") { solveExpLog("2^x=32").result }
        r.text("3^x=81", "x = 4") { solveExpLog("3^x=81").result }
        r.text("10^x=1000", "x = 3") { solveExpLog("10^x=1000").result }
        r.text("2^(x+1)=32", "x = 4") { solveExpLog("2^(x+1)=32").result }
        r.text("2^(2x)=16", "x = 2") { solveExpLog("2^(2x)=16").result }
        r.text("log(x)=2", "x = 100") { solveExpLog("log(x)=2").result }
        r.text("log(x)=3", "x = 1000") { solveExpLog("log(x)=3").result }
        r.text("ln(x)=0", "x = 1") { solveExpLog("ln(x)=0").result }
        r.text("ln(2x)=0", "x = 1/2") { solveExpLog("ln(2x)=0").result }
        r.text("log2(x)=5", "x = 32") { solveExpLog("log2(x)=5").result }
        r.text("log(2x+1)=1", "x = 9/2") { solveExpLog("log(2x+1)=1").result }
        r.rejects("2^x = -4 impossible") { solveExpLog("2^x=-4") }
        r.rejects("exp/log with no equals") { solveExpLog("2^x") }

        // --- factoring ----------------------------------------------------------
        r.text("factor x^2-5x+6", "(x − 2)(x − 3)") { factorQuadratic("1", "-5", "6").result }
        r.text("factor x^2-4", "(x + 2)(x − 2)") { factorQuadratic("1", "0", "-4").result }
        r.text("factor x^2+5x+6", "(x + 3)(x + 2)") { factorQuadratic("1", "5", "6").result }
        r.text("factor x^2-x-12", "(x + 3)(x − 4)") { factorQuadratic("1", "-1", "-12").result }
        r.text("factor x^2+1 has no real split", "Does not factor over the reals") {
            factorQuadratic("1", "0", "1").result
        }
        r.rejects("factor with a = 0") { factorQuadratic("0", "1", "2") }

        // --- matrices -------------------------------------------------------------
        val A = listOf(1.0, 2.0, 3.0, 4.0)
        val I = listOf(1.0, 0.0, 0.0, 1.0)
        r.text("matrix determinant of [1 2; 3 4]", "-2") { matrixWork("det", A, I).result }
        r.text("matrix trace of [1 2; 3 4]", "5") { matrixWork("trace", A, I).result }
        r.text("matrix A times identity", "[ 1  2 ; 3  4 ]") { matrixWork("mul", A, I).result }
        r.text("matrix A plus A", "[ 2  4 ; 6  8 ]") { matrixWork("add", A, A).result }
        r.text("matrix A minus A", "[ 0  0 ; 0  0 ]") { matrixWork("sub", A, A).result }
        r.text("matrix transpose of [1 2; 3 4]", "[ 1  3 ; 2  4 ]") { matrixWork("transpose", A, I).result }
        r.text("matrix inverse of identity", "[ 1  0 ; 0  1 ]") { matrixWork("inv", I, I).result }
        r.text("matrix inverse of [1 2; 3 4]", "[ -2  1 ; 3/2  -1/2 ]") { matrixWork("inv", A, I).result }
        r.text("singular matrix has no inverse", "Not invertible") {
            matrixWork("inv", listOf(1.0, 2.0, 2.0, 4.0), I).result
        }
        r.text("tiny determinant still gives an inverse", "[ 10000000000  0 ; 0  100000000000 ]") {
            matrixWork("inv", listOf(1e-10, 0.0, 0.0, 1e-11), I).result
        }
        r.text("eigenvalues survive cancellation", "λ = 1e16  and  λ = 1") {
            matrixWork("eigen", listOf(1e16, 0.0, 0.0, 1.0), I).result
        }
        r.text("eigenvalues of identity", "λ = 1 (repeated)") { matrixWork("eigen", I, I).result }
        r.text("eigenvalues of [2 0; 0 3]", "λ = 3  and  λ = 2") {
            matrixWork("eigen", listOf(2.0, 0.0, 0.0, 3.0), I).result
        }
        r.check("eigenvalues of a rotation are complex", "a conjugate pair") {
            val s = matrixWork("eigen", listOf(0.0, -1.0, 1.0, 0.0), I).result
            s.contains("i") to s
        }

        // --- complex numbers ---------------------------------------------------------
        r.text("complex (1+2i)+(3+4i)", "4 + 6i") { complexWork("add", 1.0, 2.0, 3.0, 4.0).result }
        r.text("complex (1+2i)-(3+4i)", "-2 − 2i") { complexWork("sub", 1.0, 2.0, 3.0, 4.0).result }
        r.text("complex (1+2i)(3+4i)", "-5 + 10i") { complexWork("mul", 1.0, 2.0, 3.0, 4.0).result }
        r.text("complex i squared is -1", "-1") { complexWork("mul", 0.0, 1.0, 0.0, 1.0).result }
        r.text("complex (1+i)(1-i)", "2") { complexWork("mul", 1.0, 1.0, 1.0, -1.0).result }
        r.text("complex (1+2i)/(3+4i)", "0.44 + 0.08i") { complexWork("div", 1.0, 2.0, 3.0, 4.0).result }
        r.text("complex conjugate of 3+4i", "3 − 4i") { complexWork("conj", 3.0, 4.0, 0.0, 0.0).result }
        r.check("polar form of 3+4i has modulus 5", "r = 5") {
            val s = complexWork("polar", 3.0, 4.0, 0.0, 0.0).result
            s.startsWith("r = 5") to s
        }
        r.rejects("complex divide by zero") { complexWork("div", 1.0, 1.0, 0.0, 0.0) }

        // --- statistics ------------------------------------------------------------
        r.check("stats of 1..5", "mean 3, median 3") {
            val s = statsWork("1\n2\n3\n4\n5").result
            (s.contains("mean 3") && s.contains("median 3")) to s
        }
        r.check("stats of an even count", "median averages the middle pair") {
            val s = statsWork("1\n2\n3\n4").result
            s.contains("median 2.5") to s
        }
        r.check("sample spread of 2,4,4,4,5,5,7,9", "s = 2.138") {
            val s = statsWork("2\n4\n4\n4\n5\n5\n7\n9").result
            (s.contains("mean 5") && s.contains("σ 2")) to s
        }
        r.check("regression through y=2x", "slope 2") {
            val s = statsWork("1 2\n2 4\n3 6\n4 8").result
            s.replace(" ", "").startsWith("y=2x") to s
        }
        r.check("regression with an intercept", "y = 2x + 1") {
            val s = statsWork("0 1\n1 3\n2 5\n3 7").result
            (s.replace(" ", "") == "y=2x+1") to s
        }
        r.rejects("stats on words") { statsWork("one\ntwo") }
        r.rejects("stats on nothing") { statsWork("") }

        // --- number theory ------------------------------------------------------------
        r.text("prime factors of 12", "2^2 · 3") { factorInteger("12").result }
        r.text("prime factors of 100", "2^2 · 5^2") { factorInteger("100").result }
        r.text("prime factors of 97", "97 is prime") { factorInteger("97").result }
        r.text("prime factors of 360", "2^3 · 3^2 · 5") { factorInteger("360").result }
        r.text("prime factors of 1024", "2^10") { factorInteger("1024").result }
        r.text("gcd and lcm of 12 and 18", "gcd 6 · lcm 36") { gcdLcm("12", "18").result }
        r.text("gcd and lcm of 7 and 13", "gcd 1 · lcm 91") { gcdLcm("7", "13").result }
        r.text("gcd and lcm of 48 and 180", "gcd 12 · lcm 720") { gcdLcm("48", "180").result }
        r.text("gcd and lcm of 100 and 75", "gcd 25 · lcm 300") { gcdLcm("100", "75").result }
        r.rejects("factor a number below 2") { factorInteger("1") }
        r.rejects("gcd with zero") { gcdLcm("0", "5") }

        // --- base conversion --------------------------------------------------------
        r.text("255 decimal to hex", "FF") { baseConvert("255", "10", "16").result }
        r.text("255 decimal to binary", "11111111") { baseConvert("255", "10", "2").result }
        r.text("FF hex to decimal", "255") { baseConvert("FF", "16", "10").result }
        r.text("1010 binary to decimal", "10") { baseConvert("1010", "2", "10").result }
        r.text("777 octal to decimal", "511") { baseConvert("777", "8", "10").result }
        r.text("100 decimal to base 36", "2S") { baseConvert("100", "10", "36").result }
        r.text("zero stays zero", "0") { baseConvert("0", "10", "2").result }
        r.rejects("digit outside the base") { baseConvert("2", "2", "10") }
        r.rejects("base above 36") { baseConvert("10", "10", "37") }

        // --- sequences ------------------------------------------------------------------
        r.text("arithmetic a=2 d=3 n=10", "a10 = 29 · sum = 155") { sequenceWork("arith", "2", "3", "10").result }
        r.text("arithmetic a=1 d=1 n=100", "a100 = 100 · sum = 5050") { sequenceWork("arith", "1", "1", "100").result }
        r.text("arithmetic a=5 d=0 n=4", "a4 = 5 · sum = 20") { sequenceWork("arith", "5", "0", "4").result }
        r.text("geometric a=1 r=2 n=10", "a10 = 512 · sum = 1023") { sequenceWork("geo", "1", "2", "10").result }
        r.text("geometric a=3 r=1 n=5", "a5 = 3 · sum = 15") { sequenceWork("geo", "3", "1", "5").result }
        r.text("geometric a=1 r=1/2 n=4", "a4 = 1/8 · sum = 15/8") { sequenceWork("geo", "1", "0.5", "4").result }
        r.rejects("sequence with n = 0") { sequenceWork("arith", "1", "1", "0") }

        // --- vectors -----------------------------------------------------------------------
        val u = listOf(1.0, 2.0, 3.0)
        val v = listOf(4.0, 5.0, 6.0)
        r.text("vector add", "(5, 7, 9)") { vectorWork("add", u, v).result }
        r.text("vector subtract", "(-3, -3, -3)") { vectorWork("sub", u, v).result }
        r.text("vector cross product", "(-3, 6, -3)") { vectorWork("cross", u, v).result }
        r.check("vector dot product", "32") {
            val s = vectorWork("dot", u, v).result
            s.startsWith("32") to s
        }
        r.text("vector magnitude of (3,4,0)", "5") { vectorWork("mag", listOf(3.0, 4.0, 0.0), v).result }
        r.check("perpendicular vectors dot to zero", "0") {
            val s = vectorWork("dot", listOf(1.0, 0.0, 0.0), listOf(0.0, 1.0, 0.0)).result
            (s.startsWith("0") && s.contains("90")) to s
        }

        // --- inequalities --------------------------------------------------------------------
        r.text("2x+1<7", "x < 3") { inequalityWork("2x+1<7").result }
        r.text("2x+1<=7", "x <= 3") { inequalityWork("2x+1<=7").result }
        r.text("-2x<6 flips the sign", "x > -3") { inequalityWork("-2x<6").result }
        r.text("3x>9", "x > 3") { inequalityWork("3x>9").result }
        r.text("x-4>=0", "x >= 4") { inequalityWork("x-4>=0").result }
        r.text("-x>2 flips the sign", "x < -2") { inequalityWork("-x>2").result }
        r.text("0x<1 always true", "All real x") { inequalityWork("x-x<1").result }
        r.text("0x<-1 never true", "No solution") { inequalityWork("x-x<-1").result }
        r.check("quadratic inequality x^2-4>0", "outside −2 and 2") {
            val s = inequalityWork("x^2-4>0").result
            (s.contains("−∞, -2") && s.contains("2, ∞")) to s
        }
        r.check("quadratic inequality x^2-4<0", "between −2 and 2") {
            val s = inequalityWork("x^2-4<0").result
            s.contains("(-2, 2)") to s
        }
        r.rejects("inequality with no comparison") { inequalityWork("2x+1") }

        // --- growth ------------------------------------------------------------------------
        r.num("compound 1000 at 5% for 10y yearly", 1628.894626777442, 1e-6) {
            growthWork("1000", "5", "10", "1", "n").result.toDouble()
        }
        r.num("compound 1000 at 5% for 10y monthly", 1647.0094976902801, 1e-6) {
            growthWork("1000", "5", "10", "12", "n").result.toDouble()
        }
        r.num("continuous 1000 at 5% for 10y", 1648.7212707001282, 1e-6) {
            growthWork("1000", "5", "10", "1", "cont").result.toDouble()
        }
        r.num("compound at 0% stays put", 500.0, 1e-9) {
            growthWork("500", "0", "7", "4", "n").result.toDouble()
        }
        r.rejects("compounding less than once a year") { growthWork("100", "5", "1", "0", "n") }
    }
}
