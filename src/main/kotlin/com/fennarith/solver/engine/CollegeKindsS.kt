package com.fennarith.solver.engine

import kotlin.math.*

internal val KINDS_S: Map<String, List<Kind>> = mapOf(
    "Stochastic Processes" to listOf(
        k("Two-step transition", "P² gives two-step probabilities") {
            q("P(1→1) = 1/$m, P(1→2) = ${m - 1}/$m, P(2→1) = 1, P(2→2) = 0. Find P²(1→1).", fr(1 + (m - 1) * m, m * m), "1/$m·1/$m + ${m - 1}/$m·1.")
        },
        k("Expected steps of a random walk", "Gambler's ruin: E = k(N − k)") {
            q("A fair walk starts at $a on {0, …, ${m + a}}. Expected time to absorb?", "${a * m}", "$a·$m.")
        },
        k("Gambler's ruin probability", "P(reach N) = k/N") {
            q("Fair game, start with $a, target ${m + a}. P(reach target)?", fr(a, m + a), "$a/${m + a}.")
        },
        k("Poisson process count", "N(t) ~ Poisson(λt)") {
            q("Rate $m per hour. Expected arrivals in $a hours?", "${m * a}", "λt.")
        },
        k("Interarrival time", "Exponential with mean 1/λ") {
            q("Rate $m per minute. Mean waiting time?", "1/$m min", "1/λ.")
        },
        k("Memoryless property", "P(T > s + t | T > s) = P(T > t)") {
            q("Rate 1/$m. Given no arrival in $a minutes, P(none in the next $m)?", d4(exp(-1.0)), "e^(−$m/$m).")
        },
        k("Branching process extinction", "Mean offspring ≤ 1 dies out") {
            q("Mean offspring 1/$m (case $a). Does it die out surely?", "yes", "Mean < 1.")
        },
        k("Expected generation size", "E[Zₙ] = μⁿ") {
            q("μ = $a. Find E[Z₍$b₎].", "${a.toBigInteger().pow(b)}", "$a^$b.")
        },
        k("Brownian motion variance", "Var(B_t) = t") {
            q("Find Var(B₍${m + a}₎ − B₍$a₎) for Brownian motion.", "$m", "Increments have variance t − s = ${m + a} − $a.")
        },
        k("Stationary distribution (two states)", "π₁ = q/(p + q)") {
            q("P(1→2) = 1/$m, P(2→1) = 1/$a. Find π₁.", fr(m, m + a), "(1/$a)/(1/$m + 1/$a).")
        },
        k("Mean return time", "mᵢ = 1/πᵢ") {
            q("π₁ = 1/$m. Mean return time to state 1?", "$m", "1/π₁.")
        },
        k("Absorption probability", "Solve h = Ph on transient states") {
            q("From state 1: to 0 with 1/$m, to 2 (absorbing win) with ${m - 1}/$m. P(win)?", fr(m - 1, m), "One step decides.")
        },
        k("M/M/1 utilization", "ρ = λ/μ") {
            q("λ = $a, μ = ${a + m}. Find ρ.", fr(a, a + m), "$a/${a + m}.")
        },
        k("M/M/1 mean number in system", "L = ρ/(1 − ρ)") {
            q("λ = $a, μ = ${a + m}. Find L.", fr(a, m), "ρ/(1 − ρ) = $a/$m.")
        },
        k("Little's law", "L = λW") {
            q("λ = $a per minute, W = $m minutes. Find L.", "${a * m}", "λW.")
        },
        k("Martingale expectation", "E[Xₙ] = E[X₀]") {
            q("A martingale starts at $m. Find E[X₍$a₎].", "$m", "Martingales keep their mean.")
        },
        k("Superposition of Poisson processes", "Rates add") {
            q("Rates $m and $a. Combined rate?", "${m + a}", "$m + $a.")
        },
        k("Thinning", "Keep each arrival with prob p") {
            q("Rate ${m * a}, keep with p = 1/$a. New rate?", "$m", "${m * a}/$a.")
        },
        k("Renewal rate", "Long-run rate = 1/mean interval") {
            q("Mean interval $m minutes. Renewals per hour?", fr(60, m), "60/$m.")
        },
    ),
    "Time Series" to listOf(
        k("AR(1) mean", "μ = c/(1 − φ)") {
            q("Xₜ = $m + 0.5Xₜ₋₁ + εₜ (case $a). Find the mean.", "${2 * m}", "$m/(1 − 0.5).")
        },
        k("AR(1) variance", "σ²/(1 − φ²)") {
            q("φ = 1/2, σ² = ${3 * m}. Find Var(Xₜ).", "${4 * m}", "${3 * m}/(3/4).")
        },
        k("AR(1) autocorrelation", "ρ(k) = φᵏ") {
            q("φ = 1/$m. Find ρ($a).", fr(1L, m.toBigInteger().pow(a).toLong()), "(1/$m)^$a.")
        },
        k("Stationarity of AR(1)", "|φ| < 1") {
            q("Is Xₜ = ${m}Xₜ₋₁ + εₜ stationary?", "no", "|$m| ≥ 1.")
        },
        k("Differencing", "∇Xₜ = Xₜ − Xₜ₋₁") {
            q("Xₜ = ${m}t + $a. Find ∇Xₜ.", "$m", "Constant slope.")
        },
        k("Moving average", "Average of the last k values") {
            q("Find the 3-term moving average of $m, ${m + a}, ${m + 2 * a}.", "${m + a}", "(${3 * m + 3 * a})/3.")
        },
        k("Exponential smoothing", "Sₜ = αxₜ + (1 − α)Sₜ₋₁") {
            q("α = 1/2, S₀ = ${2 * m}, x₁ = ${2 * a}. Find S₁.", "${m + a}", "Half of each.")
        },
        k("AR(1) forecast", "X̂ₜ₊ₕ = μ + φʰ(xₜ − μ)") {
            q("μ = 0, φ = 1/2, xₜ = ${m * 4}. Forecast two steps ahead.", "$m", "${m * 4}·1/4.")
        },
        k("MA(1) autocorrelation", "ρ(1) = θ/(1 + θ²)") {
            q("θ = 1/$m. Find ρ(1).", fr(m, m * m + 1), "(1/$m)/(1 + 1/${m * m}).")
        },
        k("Random walk variance", "Var(Xₜ) = tσ²") {
            q("σ² = $a. Find Var(X₍$m₎) of a random walk from 0.", "${m * a}", "$m·$a.")
        },
        k("Seasonal period", "Monthly data with yearly cycle: s = 12") {
            q("Quarterly data over $m years: how many seasonal cycles?", "$m", "One per year, period 4.")
        },
        k("Lag operator", "Lᵏxₜ = xₜ₋ₖ") {
            q("Apply L^$a to x₍${m + a}₎.", "x₍$m₎", "Shift back $a.")
        },
        k("Mean absolute error", "MAE = Σ|e|/n") {
            q("Errors $m, −$m, ${2 * m}, −${2 * m}. Find MAE.", fr(3 * m, 2), "${6 * m}/4.")
        },
        k("Root mean squared error", "RMSE = √(Σe²/n)") {
            q("Errors $m, −$m, $m, −$m. Find RMSE.", "$m", "√(${4 * m * m}/4).")
        },
        k("Trend line", "Xₜ = a + bt") {
            q("X₀ = $a, X₍$m₎ = ${a + m * b}. Find the trend slope.", "$b", "${m * b}/$m.")
        },
        k("White noise autocorrelation", "ρ(k) = 0 for k ≠ 0") {
            q("Find ρ($m) for white noise.", "0", "Uncorrelated.")
        },
        k("ARIMA order", "(p, d, q)") {
            q("AR terms $a, differenced once, MA terms $m. Name the model.", "ARIMA($a, 1, $m)", "(p, d, q).")
        },
        k("Ljung–Box degrees of freedom", "df = h − p − q") {
            q("h = ${m + 5}, ARMA(1, 1). df?", "${m + 3}", "${m + 5} − 2.")
        },
        k("Growth rate", "(xₜ − xₜ₋₁)/xₜ₋₁") {
            q("From ${100 * m} to ${100 * m + m * a}. Percent growth?", "$a%", "${m * a}/${100 * m}.")
        },
    ),
)
