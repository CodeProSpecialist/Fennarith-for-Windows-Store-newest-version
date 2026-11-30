package com.fennarith.solver.engine

import kotlin.math.*

private fun data(r: R) = listOf(r.m, r.m + r.a, r.m + 2 * r.a, r.m + 3 * r.a, r.m + 4 * r.a)

internal val KINDS_Q: Map<String, List<Kind>> = mapOf(
    "Mathematical Statistics I" to listOf(
        ke("Sample statistics", { "Find the mean, median and standard deviation of ${data(this).joinToString(", ")}." }) { statsWork(data(this).joinToString(", ")) },
        k("Sample mean", "x̄ = Σx/n") {
            q("Find the mean of ${data(this).joinToString(", ")}.", "${m + 2 * a}", "Sum ${5 * m + 10 * a}, n = 5.")
        },
        k("Median", "Middle value of the sorted data") {
            q("Find the median of ${data(this).reversed().joinToString(", ")}.", "${m + 2 * a}", "Sort; the 3rd value.")
        },
        k("Sample variance", "s² = Σ(x − x̄)²/(n − 1)") {
            q("Find s² of ${data(this).joinToString(", ")}.", fr(10 * a * a, 4), "Squared deviations sum to ${10 * a * a}.", "Divide by 4.")
        },
        k("Standard error", "SE = σ/√n") {
            q("σ = ${2 * m}, n = ${a * a}. Find SE.", fr(2 * m, a), "${2 * m}/$a.")
        },
        k("z confidence interval", "x̄ ± z·σ/√n") {
            q("x̄ = ${10 * m}, σ = $a and n = ${4 * a * a}. Give the 95% confidence interval (z = 1.96).", "${d4(10 * m - 1.96 / 2)} to ${d4(10 * m + 1.96 / 2)}", "SE = $a/${2 * a} = 0.5.", "±1.96·0.5 = ±0.98.")
        },
        k("Method of moments (Poisson)", "λ̂ = x̄") {
            q("Poisson counts average ${m}.${a}. Estimate λ.", "$m.$a", "λ̂ = sample mean.")
        },
        k("MLE for a Bernoulli", "p̂ = successes/n") {
            q("$a successes in ${m + a} trials. Find p̂.", fr(a, m + a), "$a/${m + a}.")
        },
        k("MLE for an exponential", "λ̂ = 1/x̄") {
            q("Exponential data has mean $m. Find λ̂.", fr(1, m), "1/x̄.")
        },
        k("Bias of an estimator", "Bias = E[θ̂] − θ") {
            q("E[θ̂] = ${m + a}, θ = $m. Find the bias.", "$a", "${m + a} − $m.")
        },
        k("Mean squared error", "MSE = Var + Bias²") {
            q("Var = $m, Bias = $a. Find MSE.", "${m + a * a}", "$m + $a².")
        },
        k("Sampling distribution of a sum", "E[ΣX] = nμ") {
            q("n = $m draws with μ = $a. Find E[ΣX].", "${m * a}", "$m·$a.")
        },
        k("Variance of the mean", "Var(x̄) = σ²/n") {
            q("σ² = ${m * a}, n = $m. Find Var(x̄).", "$a", "${m * a}/$m.")
        },
        k("Covariance", "Cov(X, Y) = E[XY] − E[X]E[Y]") {
            q("E[XY] = ${m * a + 5}, E[X] = $m, E[Y] = $a. Find Cov.", "5", "${m * a + 5} − ${m * a}.")
        },
        k("Correlation", "ρ = Cov/(σₓσᵧ)") {
            q("Cov = ${m * a}, σₓ = ${2 * m}, σᵧ = $a. Find ρ.", "1/2", "${m * a}/(${2 * m * a}).")
        },
        k("Moment generating function of a Poisson", "M(t) = e^(λ(eᵗ − 1))") {
            q("Find M′(0) for Poisson with λ = $m.", "$m", "M′(0) = E[X] = λ.")
        },
        k("Chi-square degrees of freedom", "df = n − 1") {
            q("A sample variance from n = ${m + 1} has how many df?", "$m", "n − 1.")
        },
        k("Central limit theorem", "x̄ ≈ N(μ, σ²/n)") {
            q("μ = $m, σ = ${2 * a}, n = 4. Find the SD of x̄.", "$a", "${2 * a}/√4.")
        },
        k("Sample size for a margin", "n = (zσ/E)²") {
            q("z = 2, σ = ${m}, E = 1. Find n.", "${4 * m * m}", "(2·$m/1)².")
        },
    ),
    "Mathematical Statistics II" to listOf(
        k("Chi-square statistic", "χ² = Σ(O − E)²/E") {
            q("Observed ${m + a}, ${m - a + 10}; expected ${m + 5}, ${m + 5}. Find χ².", fr(2 * (a - 5) * (a - 5), m + 5), "Each term (${a - 5})²/${m + 5}.")
        },
        k("t statistic", "t = (x̄ − μ₀)/(s/√n)") {
            q("x̄ = ${m + a}, μ₀ = $m, s = ${2 * a}, n = 16. Find t.", "2", "$a/(${2 * a}/4).")
        },
        k("Two-sample z", "z = (x̄₁ − x̄₂)/√(σ₁²/n₁ + σ₂²/n₂)") {
            q("x̄₁ − x̄₂ = ${3 * m}, both variances are ${m * m}, and n₁ = n₂ = 2. Find z.", "3", "SE = √(${m * m}/2 + ${m * m}/2) = $m.", "z = ${3 * m}/$m.")
        },
        k("Degrees of freedom for a contingency table", "(r − 1)(c − 1)") {
            q("Find df for a ${m}×${a} table.", "${(m - 1) * (a - 1)}", "(${m - 1})(${a - 1}).")
        },
        k("F statistic", "F = MS_between/MS_within") {
            q("MS_between = ${m * a}, MS_within = $a. Find F.", "$m", "${m * a}/$a.")
        },
        k("ANOVA degrees of freedom", "df_between = k − 1, df_within = N − k") {
            q("$a groups, ${m * a} observations. Find both df.", "${a - 1} and ${m * a - a}", "k − 1 and N − k.")
        },
        k("p-value from z", "Two-sided p = 2(1 − Φ(|z|))") {
            q("z = ${m}.0 (case $a). Is the two-sided p below 0.05?", if (m >= 2) "yes" else "no", "|z| > 1.96.")
        },
        k("Power of a test", "1 − β") {
            q("β = 0.${a} (case $m). Find the power.", d(1 - a / 10.0), "1 − 0.$a.")
        },
        k("Type I error", "α = P(reject H₀ | H₀ true)") {
            q("A test uses α = 0.0$a. Over ${100 * m} true nulls, expected false rejections?", d(a * m.toDouble()), "${100 * m}·0.0$a.")
        },
        k("Sufficient statistic", "ΣXᵢ for Poisson") {
            q("For $m Poisson observations summing to ${m * a}, find the MLE of λ.", "$a", "ΣX/n.")
        },
        k("Fisher information (Bernoulli)", "I(p) = 1/(p(1 − p))") {
            q("Find I(p) at p = 1/$m.", fr(m * m, m - 1), "1/((1/$m)(${m - 1}/$m)).")
        },
        k("Cramér–Rao bound", "Var ≥ 1/(nI)") {
            q("I = $a per observation, n = $m. Bound the variance.", fr(1, m * a), "1/($m·$a).")
        },
        k("Likelihood ratio", "Λ = L(θ₀)/L(θ₁)") {
            q("L(θ₀) = 1/${m * a}, L(θ₁) = 1/$a. Find Λ.", fr(1, m), "(1/${m * a})/(1/$a).")
        },
        k("Bonferroni correction", "α/m") {
            q("Test $m hypotheses at overall α = 0.05. Per-test level?", d4(0.05 / m), "0.05/$m.")
        },
        k("Paired differences", "d̄ = mean of differences") {
            q("Differences $m, ${m + 2}, ${m + 4}. Find d̄.", "${m + 2}", "Average.")
        },
        k("Sign test", "Under H₀ each sign has p = 1/2") {
            q("P(all $m signs positive) under H₀?", fr(1L, 1L shl m), "(1/2)^$m.")
        },
        k("Pooled variance", "s_p² = ((n₁−1)s₁² + (n₂−1)s₂²)/(n₁+n₂−2)") {
            q("n₁ = n₂ = ${a + 1}, s₁² = $m and s₂² = ${m + 2}. Find s_p².", "${m + 1}", "Equal sizes: average of $m and ${m + 2}.")
        },
        k("Confidence level", "1 − α") {
            q("α = 0.0$a (case $m). Find the confidence level.", d(1 - a / 100.0), "1 − 0.0$a.")
        },
        k("Standard error of a proportion", "√(p(1 − p)/n)") {
            q("p = 1/2, n = ${4 * m * m}. Find SE.", fr(1, 4 * m), "√(1/4 / ${4 * m * m}) = 1/${4 * m}.")
        },
    ),
)
