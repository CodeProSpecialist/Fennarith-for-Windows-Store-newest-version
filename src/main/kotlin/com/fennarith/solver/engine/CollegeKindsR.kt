package com.fennarith.solver.engine

import kotlin.math.*

internal val KINDS_R: Map<String, List<Kind>> = mapOf(
    "Regression Analysis" to listOf(
        k("Least-squares slope", "b₁ = Σ(x − x̄)(y − ȳ)/Σ(x − x̄)²") {
            q("Fit a line to (0, $a), (1, ${a + m}), (2, ${a + 2 * m}).", "y = ${m}x + $a", "The points are exactly linear: slope $m.", "Intercept $a.")
        },
        k("Intercept", "b₀ = ȳ − b₁x̄") {
            q("x̄ = $a, ȳ = ${m * a + 3}, b₁ = $m. Find b₀.", "3", "${m * a + 3} − $m·$a.")
        },
        k("Prediction", "ŷ = b₀ + b₁x") {
            q("ŷ = $a + ${m}x. Predict at x = $b.", "${a + m * b}", "$a + $m·$b.")
        },
        k("Residual", "e = y − ŷ") {
            q("Observed ${m + a}, predicted $m. Find the residual.", "$a", "${m + a} − $m.")
        },
        k("R²", "R² = 1 − SSE/SST") {
            q("SSE = $a, SST = ${m * a}. Find R².", fr(m - 1, m), "1 − $a/${m * a}.")
        },
        k("Correlation from R²", "r = ±√R²") {
            q("R² = ${m * m}/${(m + 1) * (m + 1)} with a positive slope. Find r.", fr(m, m + 1), "√R².")
        },
        k("Adjusted R²", "1 − (1 − R²)(n − 1)/(n − p − 1)") {
            q("R² = 1/2, n = ${m + 3}, p = 2. Find adjusted R².", fr(m - 2 , 2 * m), "1 − (1/2)(${m + 2}/$m).")
        },
        k("Standard error of the regression", "s = √(SSE/(n − 2))") {
            q("SSE = ${m * m * a}, n = ${a + 2}. Find s.", "$m", "√(${m * m * a}/$a).")
        },
        k("Slope t test", "t = b₁/SE(b₁)") {
            q("b₁ = ${m * a}, SE = $a. Find t.", "$m", "${m * a}/$a.")
        },
        k("Degrees of freedom in regression", "n − p − 1") {
            q("n = ${m + 10}, p = $a. Find the residual df.", "${m + 9 - a}", "${m + 10} − $a − 1.")
        },
        k("Log transformation", "ln y = b₀ + b₁x gives y = e^(b₀)e^(b₁x)") {
            q("ln ŷ = ln $m + 0.${a}x. Find ŷ at x = 0.", "$m", "e^(ln $m).")
        },
        k("Interaction term", "y = b₀ + b₁x + b₂z + b₃xz") {
            q("b₁ = $m, b₃ = $a. Find the slope in x when z = 2.", "${m + 2 * a}", "$m + $a·2.")
        },
        k("Dummy variable", "Shift the intercept by the coefficient") {
            q("ŷ = $m + ${a}·Group. Predict for Group = 1.", "${m + a}", "$m + $a.")
        },
        k("Variance inflation factor", "VIF = 1/(1 − R²ⱼ)") {
            q("R²ⱼ = ${m - 1}/$m. Find VIF.", "$m", "1/(1/$m).")
        },
        k("Leverage of the mean", "h = 1/n at x̄") {
            q("Find the leverage at x̄ when n = $m.", "1/$m", "1/n.")
        },
        k("Cook's distance threshold", "D > 4/n") {
            q("With n = ${4 * m}, what Cook's distance flags a point?", "greater than ${fr(1, m)}", "4/${4 * m}.")
        },
        k("F test for regression", "F = (SSR/p)/(SSE/(n − p − 1))") {
            q("SSR = ${m * a * 2}, p = 2, SSE = $a, n − p − 1 = 1. Find F.", "$m", "(${m * a})/$a.")
        },
        k("Elasticity in a log-log model", "b₁ is the elasticity") {
            q("ln y = 2 + 0.${a} ln x (case $m). A 1% rise in x changes y by?", "about 0.$a%", "The slope is the elasticity.")
        },
        k("Sum of residuals", "Σe = 0 with an intercept") {
            q("A least-squares fit with an intercept has $m residuals. Their sum?", "0", "Normal equations force it.")
        },
    ),
    "Bayesian Statistics" to listOf(
        k("Beta–binomial update", "Beta(α + s, β + f)") {
            q("Prior Beta($a, $b). See $m successes and 2 failures. Posterior?", "Beta(${a + m}, ${b + 2})", "Add successes to α, failures to β.")
        },
        k("Posterior mean (beta)", "α/(α + β)") {
            q("Posterior Beta($m, $a). Find the mean.", fr(m, m + a), "$m/${m + a}.")
        },
        k("Gamma–Poisson update", "Gamma(α + Σx, β + n)") {
            q("Prior Gamma($a, 1). Observe $m counts summing to ${m * b}. Posterior?", "Gamma(${a + m * b}, ${1 + m})", "α + Σx, β + n.")
        },
        k("Posterior mean (gamma)", "α/β") {
            q("Posterior Gamma(${m * a}, $a). Find the mean.", "$m", "${m * a}/$a.")
        },
        k("Normal–normal update (equal variances)", "Posterior mean = (prior + data)/2 for one observation") {
            q("Prior N(${2 * m}, 1), one observation ${2 * a} with variance 1. Posterior mean?", "${m + a}", "Average of ${2 * m} and ${2 * a}.")
        },
        k("Prior odds × likelihood ratio", "Posterior odds = prior odds × LR") {
            q("Prior odds 1:$m, likelihood ratio ${m * a}. Posterior odds?", "$a:1", "${m * a}/$m.")
        },
        k("Bayes factor", "BF = P(D | H₁)/P(D | H₀)") {
            q("P(D | H₁) = ${m}/100, P(D | H₀) = 1/100. Find BF.", "$m", "$m/1.")
        },
        k("Diagnostic test", "P(D | +) = sens·prev/P(+)") {
            q("Prevalence 1/$m, sensitivity 1, false positive rate 0. P(disease | positive)?", "1", "No false positives.")
        },
        k("Uniform prior on a coin", "Beta(1, 1)") {
            q("Uniform prior, $m heads in $m flips. Posterior mean?", fr(m + 1, m + 2), "Beta(${m + 1}, 1) mean ${m + 1}/${m + 2}.")
        },
        k("MAP for a beta posterior", "(α − 1)/(α + β − 2)") {
            q("Posterior Beta(${m + 1}, ${a + 1}). Find the MAP.", fr(m, m + a), "$m/${m + a}.")
        },
        k("Credible interval width", "≈ 2·1.96·sd") {
            q("Posterior sd = $m/10. Approximate the 95% interval width.", d(3.92 * m / 10), "3.92·$m/10.")
        },
        k("Predictive probability (beta)", "P(next success) = α/(α + β)") {
            q("Posterior Beta(${m * 2}, ${a * 2}). P(next trial succeeds)?", fr(m, m + a), "${2 * m}/${2 * m + 2 * a}.")
        },
        k("Conjugacy", "Beta prior + binomial likelihood = beta posterior") {
            q("Which family is the posterior for a Beta($m, $a) prior with binomial data?", "beta", "Beta is conjugate to binomial.")
        },
        k("Jeffreys prior for a Bernoulli", "Beta(1/2, 1/2)") {
            q("Jeffreys prior, $m successes and $a failures. Posterior?", "Beta(${m}.5, ${a}.5)", "Add to (1/2, 1/2).")
        },
        k("Expected loss", "Squared loss → posterior mean") {
            q("Posterior N(${m * 3}, 4). Best estimate under squared loss?", "${m * 3}", "The posterior mean.")
        },
        k("Effective prior sample size", "α + β") {
            q("Prior Beta($m, $a). Effective prior sample size?", "${m + a}", "α + β.")
        },
        k("Posterior variance (beta)", "αβ/((α+β)²(α+β+1))") {
            q("Posterior Beta($m, $m). Find the variance.", fr(1, 4 * (2 * m + 1)), "${m * m}/(${4 * m * m}·${2 * m + 1}).")
        },
        k("Odds to probability", "p = o/(1 + o)") {
            q("Posterior odds $m:1. Find the probability.", fr(m, m + 1), "$m/${m + 1}.")
        },
        k("Shrinkage", "Weighted toward the prior") {
            q("Prior mean 0 weight $a, sample mean ${m * (a + 1)} weight 1. Posterior mean?", fr(m * (a + 1), a + 1), "${m * (a + 1)}/${a + 1}.")
        },
    ),
)
