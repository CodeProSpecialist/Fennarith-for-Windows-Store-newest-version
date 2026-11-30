package com.fennarith.solver.engine

import kotlin.math.*

internal val KINDS_V: Map<String, List<Kind>> = mapOf(
    "Mathematical Biology" to listOf(
        k("Exponential population growth", "N = N₀e^(rt)") {
            q("N₀ = ${100 * a} and the growth rate is r = $m/100 per day. Find N after 10 days.", d4(100.0 * a * exp(m / 10.0)), "rt = ${m}/10.", "N = ${100 * a}·e^(${d(m / 10.0)}).")
        },
        k("Logistic carrying capacity", "dN/dt = rN(1 − N/K)") {
            q("dN/dt = 0.$a·N(1 − N/${100 * m}). Find K.", "${100 * m}", "Read K.")
        },
        k("Logistic maximum growth", "Fastest at N = K/2") {
            q("K = ${200 * m}. Population at the fastest growth?", "${100 * m}", "K/2.")
        },
        k("SIR threshold", "R₀ = β/γ") {
            q("β = ${m * a}/10, γ = $a/10. Find R₀.", "$m", "β/γ.")
        },
        k("Herd immunity", "1 − 1/R₀") {
            q("R₀ = $m. Herd immunity fraction?", fr(m - 1, m), "1 − 1/$m.")
        },
        k("Hardy–Weinberg", "p² + 2pq + q² = 1") {
            q("Allele frequency p = 1/$m. Heterozygote frequency?", fr(2 * (m - 1), m * m), "2·(1/$m)(${m - 1}/$m).")
        },
        k("Doubling time", "T = ln 2/r") {
            q("r = 0.$a per hour (case $m). Doubling time?", d4(ln(2.0) / (a / 10.0)) + " h", "0.693/0.$a.")
        },
        k("Michaelis–Menten", "v = V_max S/(K_m + S)") {
            q("V_max = ${2 * m}, K_m = $a, S = $a. Find v.", "$m", "Half of V_max at S = K_m.")
        },
        k("Lotka–Volterra equilibrium", "(c/d, a/b)") {
            q("x′ = x(${m} − y), y′ = y(x − $a). Coexistence point?", "($a, $m)", "Set each bracket to 0.")
        },
        k("Leslie matrix growth", "λ = dominant eigenvalue") {
            q("A one-stage Leslie model with fecundity $m and survival 0. Growth factor?", "$m", "λ = $m.")
        },
        k("Drug half-life", "C = C₀(1/2)^(t/h)") {
            q("C₀ = ${8 * m} mg, half-life $a h. After ${3 * a} h?", "$m mg", "(1/2)³·${8 * m}.")
        },
        k("Allometric metabolism", "B ∝ M^(3/4)") {
            q("Mass increases by a factor ${m}⁴. Metabolic rate factor?", "${m * m * m}", "(${m}⁴)^(3/4).")
        },
        k("Fick's law of diffusion", "J = −D·dC/dx") {
            q("D = $m, dC/dx = −$a. Find J.", "${m * a}", "−$m·(−$a).")
        },
        k("Population genetics: selection", "p′ = p·w₁/w̄") {
            q("p = 1/2, w₁ = $m, w₂ = $a. Find p′.", fr(m, m + a), "(½·$m)/(½·$m + ½·$a).")
        },
        k("Mark–recapture", "N ≈ Mn/m") {
            q("Mark ${10 * a}, catch ${10 * m}, of which $a are marked. Estimate N.", "${100 * m}", "${10 * a}·${10 * m}/$a.")
        },
        k("Cell division", "N = N₀·2ⁿ") {
            q("Start with $a cells; $m divisions. Cells?", "${a.toBigInteger() * java.math.BigInteger.TWO.pow(m)}", "$a·2^$m.")
        },
        k("Predator functional response", "Holling II: aN/(1 + ahN)") {
            q("a = 1, h = 1, N = $m. Intake?", fr(m, m + 1), "$m/(1 + $m).")
        },
        k("Basic reproduction from contacts", "R₀ = contacts × transmission × duration") {
            q("$m contacts/day, p = 1/$a, $a days. R₀?", "$m", "$m·(1/$a)·$a.")
        },
        k("Steady state of a compartment", "In = out") {
            q("Inflow $m mg/h, elimination rate 1/$a per h. Steady amount?", "${m * a} mg", "$m/(1/$a).")
        },
    ),
    "Mathematical Finance" to listOf(
        k("Simple interest", "I = Prt") {
            q("P = ${1000 * m}, r = ${a}%, t = 3 years. Interest?", "${30 * m * a}", "${1000 * m}·($a/100)·3.")
        },
        k("Compound interest", "A = P(1 + r)ᵗ") {
            q("P = ${1000 * a}, r = 5%, t = $m years. Find A.", d4(1000.0 * a * 1.05.pow(m)), "${1000 * a}·1.05^$m.")
        },
        k("Present value", "PV = FV/(1 + r)ᵗ") {
            q("FV = ${1000 * m}, r = 10%, t = $a. Find PV.", d4(1000.0 * m / 1.1.pow(a)), "${1000 * m}/1.1^$a.")
        },
        k("Continuous compounding", "A = Pe^(rt)") {
            q("P = ${100 * m}, r = ${a}%, t = 10. Find A.", d4(100.0 * m * exp(a / 10.0)), "e^(${d(a / 10.0)}).")
        },
        k("Annuity future value", "FV = PMT((1 + r)ⁿ − 1)/r") {
            q("PMT = ${100 * m}, r = 10%, n = $a. FV?", d4(100.0 * m * (1.1.pow(a) - 1) / 0.1), "${100 * m}·(1.1^$a − 1)/0.1.")
        },
        k("Loan payment", "PMT = Pr/(1 − (1 + r)^(−n))") {
            q("P = ${1000 * m}, r = 1% per month, n = ${12 * a}. Payment?", d4(1000.0 * m * 0.01 / (1 - 1.01.pow(-12.0 * a))), "Amortization formula.")
        },
        k("Perpetuity", "PV = C/r") {
            q("C = ${10 * m} per year, r = ${a}%. PV?", d4(10.0 * m / (a / 100.0)), "${10 * m}/($a/100).")
        },
        k("Effective annual rate", "(1 + r/n)ⁿ − 1") {
            q("Nominal ${m}% compounded monthly. EAR?", d4((1 + m / 1200.0).pow(12) - 1), "(1 + ${m}/1200)¹² − 1.")
        },
        k("Rule of 72", "Doubling ≈ 72/r") {
            q("At ${m}% a year, roughly how long to double?", d4(72.0 / m) + " years", "72/$m.")
        },
        k("Bond price", "Σ C/(1 + y)ᵗ + F/(1 + y)ⁿ") {
            q("Zero-coupon bond, face ${1000 * m}, y = 10%, $a years. Price?", d4(1000.0 * m / 1.1.pow(a)), "Discount the face value.")
        },
        k("Expected return of a portfolio", "Σ wᵢrᵢ") {
            q("Half in ${m}% and half in ${a}%. Expected return?", "${d((m + a) / 2.0)}%", "Average.")
        },
        k("Portfolio variance (uncorrelated)", "w₁²σ₁² + w₂²σ₂²") {
            q("Equal weights, σ₁² = σ₂² = ${4 * m}. Variance?", "${2 * m}", "¼·${4 * m}·2.")
        },
        k("CAPM", "E[R] = r_f + β(E[R_m] − r_f)") {
            q("r_f = 2%, β = $a, market ${m + 2}%. Expected return?", "${2 + a * m}%", "2 + $a·$m.")
        },
        k("Put–call parity", "C − P = S − K e^(−rT)") {
            q("S = ${100 + m}, K = 100, r = 0. Find C − P.", "$m", "S − K.")
        },
        k("Forward price", "F = S e^(rT)") {
            q("S = ${100 * m}, r = 0, T = $a. Forward price?", "${100 * m}", "e⁰ = 1.")
        },
        k("Binomial option (one step)", "q = (1 + r − d)/(u − d)") {
            q("One-step binomial: u = 2, d = 1/2, r = 0, S = ${10 * m}, K = ${10 * m}. Find the call value.", fr(10 * m, 3), "q = (1 − 1/2)/(2 − 1/2) = 1/3.", "Payoff up: ${20 * m} − ${10 * m} = ${10 * m}; down: 0.", "Value = (1/3)·${10 * m}.")
        },
        k("Net present value", "NPV = −C₀ + Σ Cₜ/(1 + r)ᵗ") {
            q("Invest ${100 * m}, receive ${110 * m} next year, r = 10%. NPV?", "0", "${110 * m}/1.1 − ${100 * m}.")
        },
        k("Sharpe ratio", "(R − r_f)/σ") {
            q("R = ${m + 2}%, r_f = 2%, σ = $a%. Sharpe?", fr(m, a), "$m/$a.")
        },
        k("Inflation-adjusted return", "(1 + n)/(1 + i) − 1") {
            q("Nominal ${m + 3}%, inflation 3%. Approximate real return?", "about $m%", "Subtract inflation.")
        },
    ),
)
