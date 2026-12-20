# Stats

## Identity and entry contract

`stdlib/stats.bas` is a library, not an executable. It loads Matrix inside
its library block (line 16) and otherwise composes gBASIC builtins and local
functions. There is no library-level stdout or file output. The callers supply
input values, arrays, and records; the resampling APIs consume the process
PRNG, and bootstrap and optimize invoke caller-supplied functions.

## Distribution rules

| Rule | Source lines | Trigger and behavior |
|---|---|---|
| ST-R01 | 20–128 | Standard normal CDF is half the complementary error function. PDF, CDF, quantile, and z-score refuse nonpositive sigma. Quantile refuses probabilities outside the open unit interval and uses Acklam's lower-tail, central, or upper-tail polynomial followed by one Halley refinement. |
| ST-R02 | 133–275 | Incomplete gamma chooses a power series below a+1 and a continued fraction above; at zero the lower integral is zero. Incomplete beta handles [0,1] endpoints, using the direct or complementary continued fraction on either side of (a+1)/(a+b+2). Both iterations cap at 300, with relative threshold 1e-14 and fraction floor 1e-30. |
| ST-R03 | 279–326 | Student t refuses nonpositive df and closed-endpoint quantile probabilities. The CDF uses half the regularized beta, or its complement for positive x. Quantile bisects [-1e6,1e6] at 1e-10, up to 200 steps. |
| ST-R04 | 329–385 | Chi-square refuses nonpositive k; below zero its density is zero. At zero the density is unknown for k<2, 0.5 at k=2, and zero above; CDF is zero through x=0. Quantile requires open probability and bisects [0,1e6] at 1e-10 up to 300 steps. |
| ST-R05 | 389–455 | F refuses nonpositive degrees. The density at zero is unknown for d1<2, one at d1=2, and zero above; negative density and nonpositive CDF are zero. Quantile uses the chi-square limits and tolerance but its own CDF. |
| ST-R06 | 459–537 | Binomial refuses negative n or invalid success probability. PMF does not floor k; outside [0,n] is zero, with endpoint distributions degenerating at 0 or n. CDF floors k, is zero below 0 and one at/above n. Quantile takes the first k meeting the open probability, falling back to n. |
| ST-R07 | 541–592 | Poisson refuses negative lambda; floors k and gives zero for negative k. At lambda zero all mass is at zero. Quantile requires open probability, scans 0 through 9,999,999, and returns unknown if no answer. |
| ST-R08 | 4117–4155 | Uniform requires b>a; PDF includes both endpoints, CDF clamps outside; quantile accepts p=0 and p=1. Its quantile affine expression uses exact arithmetic when arguments support it. |
| ST-R09 | 4158–4187 | Exponential requires positive rate, gives zero at negative x, and allows p=0 but not p=1 for quantile. |
| ST-R10 | 4193–4261 | Gamma requires positive shape/rate. At x=0 PDF returns unknown for shape<1, rate for shape=1, and zero otherwise; CDF is zero through x=0. Open quantile doubles the upper bound starting at 1/rate, then bisects at 1e-10 up to 300 iterations. |
| ST-R11 | 4265–4345 | Beta requires positive shape parameters. PDF zero outside [0,1], unknown at a divergent endpoint, finite for corresponding shape=1, zero otherwise. CDF clamps at endpoints and quantile bisects [0,1] at 1e-12 (open p). |
| ST-R12 | 4349–4385 | Lognormal requires positive log-space sigma; PDF and CDF zero at x<=0. Open quantile exponentiates mu plus sigma times the normal score. |
| ST-R13 | 4389–4439 | Weibull requires positive shape/scale. PDF at zero treats shape<1 as unknown, shape=1 as reciprocal scale, otherwise zero; PDF and CDF zero for negative x. Quantile allows p=0 but not p=1. |
| ST-R14 | 4443–4501 | Negative binomial requires r>0 and 0<p<=1. Both mass and CDF floor k and give zero for negative k. Unlike binomial, PMF does not special-case p=1 before the logarithm; the native log domain error propagates. Open quantile scans k<1e6 then returns the cap. |

## Precision, errors, and test vectors

Probability math uses inexact builtins (log, exp, lgamma, erf/erfc); native
constant results and exact affine operations retain their native kind where
applicable. Invalid parameter combinations return unknown unless the source
passes them through to a builtin that raises (e.g. ST-R14).

| Vector | Rules | Case |
|---|---|---|
| ST-V01 | R01 | Native stdout oracle `examples/stats_normal_test.out`: tails, center, parameterized IQ, roundtrip, invalid sigma/probability. |
| ST-V02 | R02–R07 | Textbook anchors and PMF/CDF/quantile roundtrips; exercise discrete endpoints, flooring, invalid parameters and boundary densities. |
| ST-V03 | R08–R14 | Uniform closed quantile endpoints, gamma/beta/Weibull singular endpoints, lognormal zero support, negative-binomial p=1 domain error. |
| ST-V04 | Inference and GLMs | Seeded sample, no-variance t test, full-rank and singular OLS, incompatible predictor length, and exact tagged multiplication. Also replay the resampling, inference, GLM, mediation, and robust-error fixture goldens. |
| ST-V05 | Multivariate and time series | Cluster count limits, population-standard-deviation outliers, a rolling window's leading unknowns, exact differences, and reverse ranks. Replay clustering, correlation, and time-series goldens. |
| ST-V06 | Experimental design | Undersized ANOVA, two-tailed power and sample-size refusal, perfect agreement versus unequal rater lengths, and invalid proportion denominator. Replay design, reliability, power, and proportion goldens. |
| ST-V07 | Optimization and econometrics | Function-valued objective with a context argument, empty initial vector, forecast recursion, and residual-diagnostic length guards. Replay optimizer, ARIMA, GARCH, and econometrics goldens. |
| ST-V08 | Finance and survival | Zero and negative return domains, a window with insufficient observations, fixed-effects pooling and study-count refusal, censoring at an event time, and misaligned flags. Replay event-study, meta-analysis, and survival goldens. |
| ST-V09 | Factor and causal models | Principal-axis factoring and too-few-variable refusal; a balanced difference-in-differences fit and nonbinary treatment refusal. Replay factor-analysis and causal goldens, including rotated loadings, pre-trend tests, and instrumental-variable diagnostics. |
| ST-V10 | Diagnostics | Exact integer multiplication exceeds int64 and prints warning 2112 at the corresponding Stats or Matrix operator without failing. Nonnumeric time-series and regression inputs raise at the offending operator and exit 1 without a Java stack trace. |
| ST-V11 | Exact boundaries and fractional indexes | The native `stats_native_exact_boundaries.bas` driver checks exact values on both sides of a boundary, decimal floors, fractional counts and periods, and fractional index reads and writes across the Stats families. |

Java exposes the 155 public functions on `Stats`. Exports accept the
corresponding tagged gBASIC inputs: `GbNumber`, `List`, ordered
`Map`, booleans, strings, absence sentinels, and `GbFunction` callbacks as
appropriate. Use `GbNumber` for exact numeric parameters; the legacy
distribution overloads with `double` parameters treat those inputs as
inexact. Comparisons, floors, and arithmetic follow the BASIC source's
numeric kinds until it invokes an inexact operation or exceeds the native
numeric representation. Array reads and writes use the native numeric
index conversion, truncating toward zero before checking bounds.
Rounding in the differential fixtures is at the display boundary, not in the
Java algorithms, and does not imply bit-identical host math implementations.
`Stats.seedRandom(GbNumber)` mirrors the separate native seed builtin.

The `java/src/test/resources/stats_native_*.bas` drivers are the
source for their neighboring `.stdout`, `.stderr`, and `.status`
snapshots. Regenerate with `make`, then run each driver from the repository
root with `GBASIC_PATH=stdlib ./gbasic "$driver"`, capturing both streams and
the process exit status independently. Maven replays the corresponding Java
callers against these snapshots without requiring a native interpreter.
`python3 tools/migrate_stats.py` regenerates the family Java sources, the
`Stats` facade and this index, and the Java drivers for the native fixtures.

## Public function index

The line ranges link to executable contracts in `stdlib/stats.bas`. The
return summary lists record fields in source order or the concluding value;
earlier conditional exits may return a shorter diagnostic record.

<!-- BEGIN GENERATED STATS INDEX -->

### Probability distributions

| Function | Native lines | Return / refusal |
|---|---|---|
| `normal_pdf(x, mu, sigma)` | [93–99](../../stdlib/stats.bas#L93-L99) | `exp(0 - z * z / 2) / (sigma * _sqrt2pi())`; may return `unknown` |
| `normal_cdf(x, mu, sigma)` | [102–107](../../stdlib/stats.bas#L102-L107) | `_norm_cdf_std((x - mu) / sigma)`; may return `unknown` |
| `normal_quantile(p, mu, sigma)` | [110–119](../../stdlib/stats.bas#L110-L119) | `mu + sigma * z`; may return `unknown` |
| `zscore(x, mu, sigma)` | [122–127](../../stdlib/stats.bas#L122-L127) | `(x - mu) / sigma`; may return `unknown` |
| `t_pdf(x, df)` | [279–285](../../stdlib/stats.bas#L279-L285) | `exp(lc) / sqrt(df * _pi()) * pow(1 + x * x / df, -(df + 1) / 2)`; may return `unknown` |
| `t_cdf(x, df)` | [287–296](../../stdlib/stats.bas#L287-L296) | `ib`; may return `unknown` |
| `t_quantile(p, df)` | [298–325](../../stdlib/stats.bas#L298-L325) | `(lo + hi) / 2`; may return `unknown` |
| `chi2_pdf(x, k)` | [329–346](../../stdlib/stats.bas#L329-L346) | `exp((k / 2 - 1) * log(x) - x / 2 - (k / 2) * log(2) - lgamma(k / 2))`; may return `unknown` |
| `chi2_cdf(x, k)` | [348–356](../../stdlib/stats.bas#L348-L356) | `_gammp(k / 2, x / 2)`; may return `unknown` |
| `chi2_quantile(p, k)` | [358–385](../../stdlib/stats.bas#L358-L385) | `(lo + hi) / 2`; may return `unknown` |
| `f_pdf(x, d1, d2)` | [389–410](../../stdlib/stats.bas#L389-L410) | `exp(lb + (d1 / 2) * log(d1 / d2) + (d1 / 2 - 1) * log(x) - ((d1 + d2) / 2) * log(1 + d1 * x / d2))`; may return `unknown` |
| `f_cdf(x, d1, d2)` | [412–423](../../stdlib/stats.bas#L412-L423) | `_betai(d1 / 2, d2 / 2, d1 * x / (d1 * x + d2))`; may return `unknown` |
| `f_quantile(p, d1, d2)` | [425–455](../../stdlib/stats.bas#L425-L455) | `(lo + hi) / 2`; may return `unknown` |
| `binom_pmf(k, n, p)` | [459–489](../../stdlib/stats.bas#L459-L489) | `exp(lc + k * log(p) + (n - k) * log(1 - p))`; may return `unknown` |
| `binom_cdf(k, n, p)` | [493–511](../../stdlib/stats.bas#L493-L511) | `_betai(n - kk, kk + 1, 1 - p)`; may return `unknown` |
| `binom_quantile(p, n, prob)` | [513–537](../../stdlib/stats.bas#L513-L537) | `n`; may return `unknown` |
| `pois_pmf(k, lambda)` | [541–556](../../stdlib/stats.bas#L541-L556) | `exp(kk * log(lambda) - lambda - lgamma(kk + 1))`; may return `unknown` |
| `pois_cdf(k, lambda)` | [560–572](../../stdlib/stats.bas#L560-L572) | `1 - _gammp(kk + 1, lambda)`; may return `unknown` |
| `pois_quantile(p, lambda)` | [574–592](../../stdlib/stats.bas#L574-L592) | `unknown` |

### Regression setup, resampling, and inference

| Function | Native lines | Return / refusal |
|---|---|---|
| `ols(y, xs)` | [606–730](../../stdlib/stats.bas#L606-L730) | Record: `coefficients`, `fitted`, `residuals`, `r_squared`, `adj_r_squared`, `std_errors`, `t_values`, `p_values`, `cov`, `n`, `df`; may return `unknown` |
| `shuffle(xs)` | [739–751](../../stdlib/stats.bas#L739-L751) | `result` |
| `sample(xs, k)` | [755–775](../../stdlib/stats.bas#L755-L775) | `result`; may return `unknown` |
| `resample(xs, k)` | [778–793](../../stdlib/stats.bas#L778-L793) | `result`; may return `unknown` |
| `bootstrap(xs, statistic, b)` | [801–816](../../stdlib/stats.bas#L801-L816) | `result`; may return `unknown` |
| `confidence_interval(xs, level)` | [831–847](../../stdlib/stats.bas#L831-L847) | Record: `mean`, `lower`, `upper`, `se`, `margin`, `df`, `level`; may return `unknown` |
| `t_test_1sample(xs, mu0)` | [850–864](../../stdlib/stats.bas#L850-L864) | Record: `statistic`, `df`, `p_value`, `mean`, `se`, `n`; may return `unknown` |
| `t_test_2sample(xs, ys)` | [867–889](../../stdlib/stats.bas#L867-L889) | Record: `statistic`, `df`, `p_value`, `mean1`, `mean2`, `se`, `n1`, `n2`; may return `unknown` |
| `t_test_welch(xs, ys)` | [893–916](../../stdlib/stats.bas#L893-L916) | Record: `statistic`, `df`, `p_value`, `mean1`, `mean2`, `se`, `n1`, `n2`; may return `unknown` |
| `t_test_paired(xs, ys)` | [919–938](../../stdlib/stats.bas#L919-L938) | Record: `statistic`, `df`, `p_value`, `mean_diff`, `se`, `n`; may return `unknown` |
| `cohens_d(xs, ys)` | [941–955](../../stdlib/stats.bas#L941-L955) | `(mean(xs) - mean(ys)) / sp`; may return `unknown` |
| `anova_oneway(groups)` | [958–1008](../../stdlib/stats.bas#L958-L1008) | Record: `statistic`, `df_between`, `df_within`, `p_value`, `ss_between`, `ss_within`, `ms_between`, `ms_within`; may return `unknown` |
| `chi_square_gof(observed, expected)` | [1012–1034](../../stdlib/stats.bas#L1012-L1034) | Record: `statistic`, `df`, `p_value`; may return `unknown` |
| `chi_square_independence(table)` | [1040–1098](../../stdlib/stats.bas#L1040-L1098) | Record: `statistic`, `df`, `p_value`, `expected`; may return `unknown` |
| `mann_whitney(xs, ys)` | [1170–1210](../../stdlib/stats.bas#L1170-L1210) | Record: `u`, `u1`, `u2`, `z`, `p_value`, `n1`, `n2`; may return `unknown` |
| `wilcoxon(xs, ys)` | [1216–1266](../../stdlib/stats.bas#L1216-L1266) | Record: `statistic`, `w_plus`, `w_minus`, `z`, `p_value`, `n`; may return `unknown` |
| `kruskal_wallis(groups)` | [1270–1318](../../stdlib/stats.bas#L1270-L1318) | Record: `statistic`, `df`, `p_value`; may return `unknown` |
| `bonferroni(pvals)` | [1324–1337](../../stdlib/stats.bas#L1324-L1337) | `out` |
| `benjamini_hochberg(pvals)` | [1342–1400](../../stdlib/stats.bas#L1342-L1400) | `out` |

### GLMs, model terms, and robust regression

| Function | Native lines | Return / refusal |
|---|---|---|
| `logistic_regression(y, xs)` | [1479–1567](../../stdlib/stats.bas#L1479-L1567) | `_glm_result(beta, cov, fitted, loglik, iter, converged, n, p, _bern_null_ll(y), "logit")`; may return `unknown` |
| `poisson_regression(y, xs)` | [1571–1652](../../stdlib/stats.bas#L1571-L1652) | `_glm_result(beta, cov, fitted, loglik, iter, converged, n, p, _pois_null_ll(y), "log")`; may return `unknown` |
| `conf_int(model, level)` | [1747–1778](../../stdlib/stats.bas#L1747-L1778) | `out`; may return `unknown` |
| `odds_ratios(model, level)` | [1783–1802](../../stdlib/stats.bas#L1783-L1802) | `out`; may return `unknown` |
| `dummy_code(labels)` | [1810–1845](../../stdlib/stats.bas#L1810-L1845) | Record: `columns`, `levels`, `reference`; may return `unknown` |
| `interaction(a, b)` | [1850–1862](../../stdlib/stats.bas#L1850-L1862) | `out`; may return `unknown` |
| `ols_robust(y, xs, hc)` | [1871–1977](../../stdlib/stats.bas#L1871-L1977) | Record: `coefficients`, `std_errors`, `z_values`, `p_values`, `cov_type`, `fitted`, `residuals`, `n`, `df`; may return `unknown` |
| `marginal_effects(model, xs)` | [2020–2096](../../stdlib/stats.bas#L2020-L2096) | Record: `effects`, `std_errors`, `z_values`, `p_values`; may return `unknown` |
| `simple_slopes(y, x, w, wvals)` | [2104–2138](../../stdlib/stats.bas#L2104-L2138) | Record: `interaction_coef`, `interaction_p`, `slopes`; may return `unknown` |
| `mediation(y, x, m, nboot)` | [2146–2198](../../stdlib/stats.bas#L2146-L2198) | Record: `a`, `b`, `c_total`, `c_direct`, `indirect`, `prop_mediated`, `boot_low`, `boot_high`, `nboot`; may return `unknown` |
| `probit_regression(y, xs)` | [2251–2346](../../stdlib/stats.bas#L2251-L2346) | `_glm_result(beta, cov, fitted, loglik, iter, converged, n, p, _bern_null_ll(y), "probit")`; may return `unknown` |
| `negbinom_regression(y, xs)` | [2434–2501](../../stdlib/stats.bas#L2434-L2501) | Record: `coefficients`, `std_errors`, `z_values`, `p_values`, `alpha`, `log_likelihood`, `aic`, `bic`, `n`, `converged`; may return `unknown` |
| `ordinal_regression(y, xs)` | [2554–2672](../../stdlib/stats.bas#L2554-L2672) | Record: `coefficients`, `std_errors`, `z_values`, `p_values`, `cutpoints`, `log_likelihood`, `null_log_likelihood`, `pseudo_r2`, `aic`, `bic`, `n`, `converged`; may return `unknown` |
| `multinomial_regression(y, xs)` | [2721–2800](../../stdlib/stats.bas#L2721-L2800) | Record: `coefficients`, `std_errors`, `z_values`, `p_values`, `log_likelihood`, `null_log_likelihood`, `pseudo_r2`, `aic`, `bic`, `n`, `converged`; may return `unknown` |

### Outliers, clustering, and principal components

| Function | Native lines | Return / refusal |
|---|---|---|
| `zscore_outliers(xs, threshold)` | [2819–2846](../../stdlib/stats.bas#L2819-L2846) | Record: `indices`, `values`, `scores`, `mean`, `stdev`, `threshold`; may return `unknown` |
| `iqr_outliers(xs, k)` | [2851–2875](../../stdlib/stats.bas#L2851-L2875) | Record: `indices`, `values`, `lower`, `upper`, `q1`, `q3`, `iqr`, `k`; may return `unknown` |
| `kmeans(data, k, max_iter)` | [2932–3069](../../stdlib/stats.bas#L2932-L3069) | Record: `labels`, `centroids`, `inertia`, `iterations`, `converged`, `k`; may return `unknown` |
| `hierarchical(data, method)` | [3125–3204](../../stdlib/stats.bas#L3125-L3204) | Record: `merges`, `n`, `method`; may return `unknown` |
| `cut_tree(model, k)` | [3208–3260](../../stdlib/stats.bas#L3208-L3260) | `labels`; may return `unknown` |
| `pca(data, ncomp)` | [3381–3522](../../stdlib/stats.bas#L3381-L3522) | Record: `components`, `explained_variance`, `explained_variance_ratio`, `scores`, `mean`, `n`; may return `unknown` |

### Time-series summaries, correlation, and effect sizes

| Function | Native lines | Return / refusal |
|---|---|---|
| `sma(xs, window)` | [3550–3575](../../stdlib/stats.bas#L3550-L3575) | `out`; may return `unknown` |
| `ewma(xs, alpha)` | [3580–3600](../../stdlib/stats.bas#L3580-L3600) | `out`; may return `unknown` |
| `diff(xs, d)` | [3605–3630](../../stdlib/stats.bas#L3605-L3630) | `cur`; may return `unknown` |
| `acf(xs, nlags)` | [3635–3670](../../stdlib/stats.bas#L3635-L3670) | `out`; may return `unknown` |
| `pacf(xs, nlags)` | [3675–3717](../../stdlib/stats.bas#L3675-L3717) | `out`; may return `unknown` |
| `ses(xs, alpha, h)` | [3724–3758](../../stdlib/stats.bas#L3724-L3758) | Record: `level`, `fitted`, `forecast`, `sse`, `alpha`; may return `unknown` |
| `holt(xs, alpha, beta, h)` | [3766–3813](../../stdlib/stats.bas#L3766-L3813) | Record: `level`, `trend`, `fitted`, `forecast`, `sse`; may return `unknown` |
| `holt_winters(xs, alpha, beta, gamma, period, h)` | [3821–3886](../../stdlib/stats.bas#L3821-L3886) | Record: `level`, `trend`, `season`, `fitted`, `forecast`, `period`; may return `unknown` |
| `spearman(x, y)` | [3929–3942](../../stdlib/stats.bas#L3929-L3942) | Record: `rho`, `p_value`, `n`; may return `unknown` |
| `kendall_tau(x, y)` | [3947–3981](../../stdlib/stats.bas#L3947-L3981) | Record: `tau`, `p_value`, `n`; may return `unknown` |
| `partial_correlation(x, y, z)` | [3984–4001](../../stdlib/stats.bas#L3984-L4001) | Record: `r`, `p_value`, `n`; may return `unknown` |
| `point_biserial(binary, x)` | [4005–4018](../../stdlib/stats.bas#L4005-L4018) | Record: `r`, `p_value`; may return `unknown` |
| `cramers_v(table)` | [4021–4043](../../stdlib/stats.bas#L4021-L4043) | Record: `v`, `chi2`, `dof`; may return `unknown` |
| `hedges_g(a, b)` | [4046–4059](../../stdlib/stats.bas#L4046-L4059) | Record: `g`, `d`; may return `unknown` |
| `odds_ratio(table)` | [4063–4080](../../stdlib/stats.bas#L4063-L4080) | Record: `odds_ratio`, `ci_low`, `ci_high`, `log_or_se`; may return `unknown` |
| `eta_squared(groups)` | [4083–4099](../../stdlib/stats.bas#L4083-L4099) | Record: `eta_squared`, `omega_squared`; may return `unknown` |

### Probability distributions

| Function | Native lines | Return / refusal |
|---|---|---|
| `uniform_pdf(x, a, b)` | [4117–4128](../../stdlib/stats.bas#L4117-L4128) | `1 / (b - a)`; may return `unknown` |
| `uniform_cdf(x, a, b)` | [4130–4141](../../stdlib/stats.bas#L4130-L4141) | `(x - a) / (b - a)`; may return `unknown` |
| `uniform_quantile(p, a, b)` | [4143–4154](../../stdlib/stats.bas#L4143-L4154) | `a + p * (b - a)`; may return `unknown` |
| `expon_pdf(x, rate)` | [4158–4166](../../stdlib/stats.bas#L4158-L4166) | `rate * exp(0 - rate * x)`; may return `unknown` |
| `expon_cdf(x, rate)` | [4168–4176](../../stdlib/stats.bas#L4168-L4176) | `1 - exp(0 - rate * x)`; may return `unknown` |
| `expon_quantile(p, rate)` | [4178–4189](../../stdlib/stats.bas#L4178-L4189) | `(0 - log(1 - p)) / rate`; may return `unknown` |
| `gamma_pdf(x, shape, rate)` | [4193–4213](../../stdlib/stats.bas#L4193-L4213) | `exp(shape * log(rate) + (shape - 1) * log(x) - rate * x - lgamma(shape))`; may return `unknown` |
| `gamma_cdf(x, shape, rate)` | [4215–4226](../../stdlib/stats.bas#L4215-L4226) | `_gammp(shape, rate * x)`; may return `unknown` |
| `gamma_quantile(p, shape, rate)` | [4228–4261](../../stdlib/stats.bas#L4228-L4261) | `(lo + hi) / 2`; may return `unknown` |
| `beta_pdf(x, a, b)` | [4265–4297](../../stdlib/stats.bas#L4265-L4297) | `exp(lgamma(a + b) - lgamma(a) - lgamma(b) + (a - 1) * log(x) + (b - 1) * log(1 - x))`; may return `unknown` |
| `beta_cdf(x, a, b)` | [4299–4313](../../stdlib/stats.bas#L4299-L4313) | `_betai(a, b, x)`; may return `unknown` |
| `beta_quantile(p, a, b)` | [4315–4345](../../stdlib/stats.bas#L4315-L4345) | `(lo + hi) / 2`; may return `unknown` |
| `lognormal_pdf(x, mu, sigma)` | [4349–4358](../../stdlib/stats.bas#L4349-L4358) | `exp(0 - z * z / 2) / (x * sigma * _sqrt2pi())`; may return `unknown` |
| `lognormal_cdf(x, mu, sigma)` | [4360–4368](../../stdlib/stats.bas#L4360-L4368) | `_norm_cdf_std((log(x) - mu) / sigma)`; may return `unknown` |
| `lognormal_quantile(p, mu, sigma)` | [4370–4385](../../stdlib/stats.bas#L4370-L4385) | `exp(mu + sigma * z)`; may return `unknown` |
| `weibull_pdf(x, shape, scale)` | [4389–4410](../../stdlib/stats.bas#L4389-L4410) | `(shape / scale) * pow(z, shape - 1) * exp(0 - pow(z, shape))`; may return `unknown` |
| `weibull_cdf(x, shape, scale)` | [4412–4423](../../stdlib/stats.bas#L4412-L4423) | `1 - exp(0 - pow(x / scale, shape))`; may return `unknown` |
| `weibull_quantile(p, shape, scale)` | [4425–4439](../../stdlib/stats.bas#L4425-L4439) | `scale * pow(0 - log(1 - p), 1 / shape)`; may return `unknown` |
| `negbinom_pmf(k, r, p)` | [4443–4458](../../stdlib/stats.bas#L4443-L4458) | `exp(lgamma(kk + r) - lgamma(r) - lgamma(kk + 1) + r * log(p) + kk * log(1 - p))`; may return `unknown` |
| `negbinom_cdf(k, r, p)` | [4462–4477](../../stdlib/stats.bas#L4462-L4477) | `_betai(r, kk + 1, p)`; may return `unknown` |
| `negbinom_quantile(prob, r, p)` | [4479–4503](../../stdlib/stats.bas#L4479-L4503) | `k`; may return `unknown` |

### Experimental design, power, and reliability

| Function | Native lines | Return / refusal |
|---|---|---|
| `anova_twoway(cells)` | [4605–4737](../../stdlib/stats.bas#L4605-L4737) | Record: `a`, `b`, `interaction`, `residual`; may return `unknown` |
| `anova_repeated(data)` | [4742–4817](../../stdlib/stats.bas#L4742-L4817) | Record: `statistic`, `df1`, `df2`, `p_value`, `partial_eta2`; may return `unknown` |
| `friedman(data)` | [4822–4862](../../stdlib/stats.bas#L4822-L4862) | Record: `statistic`, `df`, `p_value`; may return `unknown` |
| `tukey_hsd(groups)` | [4868–4928](../../stdlib/stats.bas#L4868-L4928) | `out`; may return `unknown` |
| `nct_cdf(x, df, ncp)` | [4938–4985](../../stdlib/stats.bas#L4938-L4985) | `tnc`; may return `unknown` |
| `ncf_cdf(x, df1, df2, ncp)` | [4989–5016](../../stdlib/stats.bas#L4989-L5016) | `s`; may return `unknown` |
| `power_ttest(effect_size, n, alpha, sided)` | [5020–5032](../../stdlib/stats.bas#L5020-L5032) | `1 - nct_cdf(crit, df, nc)`; may return `unknown` |
| `power_ttest_paired(effect_size, n, alpha, sided)` | [5036–5048](../../stdlib/stats.bas#L5036-L5048) | `1 - nct_cdf(crit, df, nc)`; may return `unknown` |
| `power_anova(k, n, effect_size, alpha)` | [5053–5066](../../stdlib/stats.bas#L5053-L5066) | `1 - ncf_cdf(crit, df1, df2, nc)`; may return `unknown` |
| `sample_size_ttest(effect_size, power, alpha, sided)` | [5070–5082](../../stdlib/stats.bas#L5070-L5082) | `unknown` |
| `cronbach_alpha(data)` | [5093–5132](../../stdlib/stats.bas#L5093-L5132) | Record: `alpha`, `n_items`, `n_subjects`; may return `unknown` |
| `cohens_kappa(r1, r2)` | [5136–5187](../../stdlib/stats.bas#L5136-L5187) | Record: `kappa`, `po`, `pe`; may return `unknown` |
| `icc(data)` | [5194–5267](../../stdlib/stats.bas#L5194-L5267) | Record: `icc1`, `icc2`, `icc3`, `icc1k`, `icc2k`, `icc3k`; may return `unknown` |
| `krippendorff_alpha(data, level)` | [5318–5422](../../stdlib/stats.bas#L5318-L5422) | Record: `alpha`; may return `unknown` |
| `prop_test_1(x, n, p0)` | [5434–5450](../../stdlib/stats.bas#L5434-L5450) | Record: `z`, `p_value`, `phat`, `ci_low`, `ci_high`; may return `unknown` |
| `prop_test_2(s1, n1, s2, n2)` | [5455–5475](../../stdlib/stats.bas#L5455-L5475) | Record: `z`, `p_value`, `diff`, `ci_low`, `ci_high`; may return `unknown` |
| `ab_test(control, variant)` | [5481–5496](../../stdlib/stats.bas#L5481-L5496) | Record: `lift`, `diff`, `p_value`, `ci_low`, `ci_high`, `significant`; may return `unknown` |

### Customer analytics and optimization

| Function | Native lines | Return / refusal |
|---|---|---|
| `rfm(transactions)` | [5516–5581](../../stdlib/stats.bas#L5516-L5581) | `out`; may return `unknown` |
| `funnel(steps)` | [5586–5617](../../stdlib/stats.bas#L5586-L5617) | `out`; may return `unknown` |
| `cohort_retention(events)` | [5640–5679](../../stdlib/stats.bas#L5640-L5679) | `out`; may return `unknown` |
| `optimize(objective, initial, opts, ctx)` | [5721–5850](../../stdlib/stats.bas#L5721-L5850) | Record: `params`, `value`, `iterations`, `converged`; may return `unknown` |
| `curve_fit(f, xs, ys, initial)` | [5871–5904](../../stdlib/stats.bas#L5871-L5904) | Record: `params`, `residuals`, `sse`, `r_squared`, `iterations`, `converged`; may return `unknown` |

### Forecasting and econometrics

| Function | Native lines | Return / refusal |
|---|---|---|
| `ar_fit(xs, p)` | [5917–5963](../../stdlib/stats.bas#L5917-L5963) | Record: `const`, `phi`, `sigma2`, `aic`, `bic`, `llf`, `n`; may return `unknown` |
| `ar_forecast(model, xs, h)` | [5967–5993](../../stdlib/stats.bas#L5967-L5993) | `out`; may return `unknown` |
| `arma_css_fit(xs, p, q)` | [6038–6069](../../stdlib/stats.bas#L6038-L6069) | Record: `const`, `phi`, `theta`, `sse`, `iterations`, `converged`; may return `unknown` |
| `arma_fit(xs, p, q)` | [6315–6353](../../stdlib/stats.bas#L6315-L6353) | Record: `const`, `phi`, `theta`, `sigma2`, `llf`, `aic`, `bic`; may return `unknown` |
| `arima_fit(xs, p, d, q)` | [6359–6376](../../stdlib/stats.bas#L6359-L6376) | Record: `p`, `d`, `q`, `const`, `phi`, `theta`, `sigma2`, `aic`, `bic`; may return `unknown` |
| `arma_forecast(model, xs, h)` | [6383–6427](../../stdlib/stats.bas#L6383-L6427) | `out`; may return `unknown` |
| `arima_forecast(model, xs, h)` | [6434–6464](../../stdlib/stats.bas#L6434-L6464) | `out`; may return `unknown` |
| `garch_fit(r)` | [6539–6556](../../stdlib/stats.bas#L6539-L6556) | Record: `mu`, `omega`, `alpha`, `beta`, `persistence`, `llf`, `aic`, `bic`; may return `unknown` |
| `durbin_watson(resid)` | [6604–6622](../../stdlib/stats.bas#L6604-L6622) | `num / den`; may return `unknown` |
| `ljung_box(xs, lags)` | [6628–6648](../../stdlib/stats.bas#L6628-L6648) | Record: `statistic`, `df`, `p_value`; may return `unknown` |
| `arch_lm(resid, lags)` | [6654–6702](../../stdlib/stats.bas#L6654-L6702) | Record: `statistic`, `df`, `p_value`; may return `unknown` |
| `breusch_pagan(resid, xs)` | [6708–6739](../../stdlib/stats.bas#L6708-L6739) | Record: `statistic`, `df`, `p_value`; may return `unknown` |
| `adf_test(xs, lags, trend)` | [6823–6871](../../stdlib/stats.bas#L6823-L6871) | Record: `statistic`, `p_value`, `lags`, `nobs`, `trend`, `crit_1`, `crit_5`, `crit_10`; may return `unknown` |
| `newey_west(y, xs, maxlags)` | [6878–6964](../../stdlib/stats.bas#L6878-L6964) | Record: `coefficients`, `std_errors`, `z_values`, `p_values`, `cov`, `cov_type`, `maxlags`, `fitted`, `residuals`, `n`, `df`; may return `unknown` |

### Returns, risk, event studies, and meta-analysis

| Function | Native lines | Return / refusal |
|---|---|---|
| `simple_returns(prices)` | [6970–6985](../../stdlib/stats.bas#L6970-L6985) | `out`; may return `unknown` |
| `log_returns(prices)` | [6988–7006](../../stdlib/stats.bas#L6988-L7006) | `out`; may return `unknown` |
| `cumulative_return(rets)` | [7010–7022](../../stdlib/stats.bas#L7010-L7022) | `acc - 1`; may return `unknown` |
| `sharpe_ratio(rets, rf, periods)` | [7027–7043](../../stdlib/stats.bas#L7027-L7043) | `mean(ex) / sd * sqrt(periods)`; may return `unknown` |
| `sortino_ratio(rets, rf, periods)` | [7048–7069](../../stdlib/stats.bas#L7048-L7069) | `(tot / n) / dd * sqrt(periods)`; may return `unknown` |
| `max_drawdown(prices)` | [7074–7101](../../stdlib/stats.bas#L7074-L7101) | Record: `max_drawdown`, `peak`, `trough`; may return `unknown` |
| `value_at_risk(rets, alpha, method)` | [7106–7124](../../stdlib/stats.bas#L7106-L7124) | `0 - quantile(s, alpha)`; may return `unknown` |
| `cvar(rets, alpha)` | [7129–7157](../../stdlib/stats.bas#L7129-L7157) | `0 - tot / cnt`; may return `unknown` |
| `capm(asset, market, rf)` | [7162–7183](../../stdlib/stats.bas#L7162-L7183) | Record: `alpha`, `beta`, `alpha_se`, `beta_se`, `alpha_t`, `beta_t`, `alpha_p`, `beta_p`, `r_squared`, `n`; may return `unknown` |
| `event_window(dates, event_date, pre, post)` | [7234–7270](../../stdlib/stats.bas#L7234-L7270) | Record: `ok`, `index`, `actual`, `shifted`, `start`, `last_ix`, `message`; refusals carry `ok: false` and `message` |
| `abnormal_returns(asset_r, market_r, spec)` | [7277–7389](../../stdlib/stats.bas#L7277-L7389) | Record: `ok`, `ar`, `car`, `alpha`, `beta`, `sigma`, `t`, `window`, `model`, `estimation`, `est_from`, `est_to`, `evt_from`, `evt_to`, `event`, `message`; refusals carry `ok: false` and `message` |
| `event_study(studies)` | [7392–7469](../../stdlib/stats.bas#L7392-L7469) | Record: `ok`, `n`, `caar`, `cars`, `sd`, `t`, `p`, `window`, `df`, `contaminated`, `message`, `note`; refusals carry `ok: false` and `message` |
| `smd_variance(d, n1, n2)` | [7496–7501](../../stdlib/stats.bas#L7496-L7501) | `(n1 + n2) / (n1 * n2) + (d * d) / (2 * (n1 + n2))`; may return `unknown` |
| `meta_analysis(studies, spec)` | [7510–7661](../../stdlib/stats.bas#L7510-L7661) | Record: `ok`, `model`, `scale`, `k`, `estimate`, `ci_low`, `ci_high`, `log_estimate`, `se`, `z`, `p`, `q`, `df`, `q_p`, `i_squared`, `tau_squared`, `weights`, `message`; refusals carry `ok: false` and `message` |
| `eggers_test(studies)` | [7670–7712](../../stdlib/stats.bas#L7670-L7712) | Record: `ok`, `k`, `intercept`, `se`, `t`, `p`, `slope`, `note`, `message`; refusals carry `ok: false` and `message` |

### Survival and hazards

| Function | Native lines | Return / refusal |
|---|---|---|
| `kaplan_meier(times, events)` | [7791–7880](../../stdlib/stats.bas#L7791-L7880) | Record: `ok`, `times`, `survival`, `at_risk`, `events`, `censored`, `se`, `lower`, `upper`, `median`, `median_reached`, `n`, `n_events`, `message`; refusals carry `ok: false` and `message` |
| `survival_at(km, t)` | [7884–7897](../../stdlib/stats.bas#L7884-L7897) | `s`; may return `unknown` |
| `logrank(times_a, events_a, times_b, events_b)` | [7911–7978](../../stdlib/stats.bas#L7911-L7978) | Record: `ok`, `chi_squared`, `df`, `p`, `observed_a`, `expected_a`, `observed_b`, `expected_b`, `variance`, `message`; refusals carry `ok: false` and `message` |
| `cox_ph(times, events, covars)` | [8046–8147](../../stdlib/stats.bas#L8046-L8147) | Record: `ok`, `coefficients`, `hazard_ratios`, `std_errors`, `z_values`, `p_values`, `ci_low`, `ci_high`, `log_likelihood`, `n`, `n_events`, `converged`, `iterations`, `ties`, `message`; refusals carry `ok: false` and `message` |
| `hr_per(fit, index, delta)` | [8153–8161](../../stdlib/stats.bas#L8153-L8161) | `exp(fit.coefficients[index] * delta)`; may return `unknown` |

### Latent factors

| Function | Native lines | Return / refusal |
|---|---|---|
| `factor_analysis(cols, spec)` | [8222–8427](../../stdlib/stats.bas#L8222-L8427) | Record: `ok`, `loadings`, `communalities`, `uniquenesses`, `eigenvalues`, `variance_explained`, `n_factors`, `iterations`, `converged`, `rotated`, `heywood`, `note`, `message`; refusals carry `ok: false` and `message` |

### Causal models

| Function | Native lines | Return / refusal |
|---|---|---|
| `did(y, treated, post, spec)` | [8916–9006](../../stdlib/stats.bas#L8916-L9006) | Record: `ok`, `att`, `std_error`, `t_value`, `p_value`, `conf_low`, `conf_high`, `level`, `means`, `counts`, `control_pre`, `control_post`, `treated_pre`, `treated_post`, `diff_in_means`, `saturated`, `coefficients`, `std_errors`, `residuals`, `cov_type`, `clusters`, `r_squared`, `n`, `df`, `message`; refusals carry `ok: false` and `message` |
| `pre_trends(y, treated, period, treat_start)` | [9020–9106](../../stdlib/stats.bas#L9020-L9106) | Record: `ok`, `f_stat`, `df1`, `df2`, `p_value`, `leads`, `reference`, `periods`, `n`, `note`, `message`; refusals carry `ok: false` and `message` |
| `iv_2sls(y, endog, instruments, spec)` | [9141–9354](../../stdlib/stats.bas#L9141-L9354) | Record: `ok`, `estimate`, `std_error`, `t_value`, `p_value`, `conf_low`, `conf_high`, `level`, `coefficients`, `std_errors`, `t_values`, `p_values`, `cov`, `cov_type`, `normal`, `clusters`, `residuals`, `fitted`, `rss`, `first_stage`, `weak`, `min_first_stage_f`, `sargan`, `wu_hausman`, `endogenous`, `instruments`, `exogenous`, `overidentified`, `n`, `df`, `note`, `message`; refusals carry `ok: false` and `message` |
