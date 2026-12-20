load stats

function squared_error(p, target)
    d = p[0] - target
    return d * d
end function

below = 0.99999999999999999
above = 1.00000000000000001
almost_zero = 0.000000000000000001

print "binomial pmf above one " + string(stats.binom_pmf(1, 1, above))
print "binomial cdf fractional floor " + string(stats.binom_cdf(below, 1, 0.5))
print "holt-winters fractional period " + string(stats.holt_winters([1, 2, 3, 4, 5, 6], 0.5, 0.5, 0.5, 1.5, 1).forecast)

print "normal quantile upper tail " + string(round(stats.normal_quantile(below, 0, 1), 6))
print "normal quantile outside " + string(stats.normal_quantile(above, 0, 1))
print "normal close subtraction " + string(stats.zscore(above, 1, almost_zero))
print "student quantile outside " + string(stats.t_quantile(above, 3.5))
print "student fractional degrees " + string(round(stats.t_cdf(1, 1.5), 6))
print "chi-square degrees below two " + string(stats.chi2_pdf(0, 1.99999999999999999))
print "chi-square degrees above two " + string(stats.chi2_pdf(0, 2.00000000000000001))
print "f numerator degrees above two " + string(stats.f_pdf(0, 2.00000000000000001, 5))
print "binomial fractional trials at support " + string(stats.binom_pmf(1, below, 1))
print "binomial fractional trial quantile " + string(stats.binom_quantile(0.8, 1.5, 0.2))
print "poisson floor " + string(round(stats.pois_pmf(below, 1), 6))
print "poisson cdf floor " + string(round(stats.pois_cdf(below, 1), 6))
print "uniform just outside support " + string(stats.uniform_pdf(above, 0, 1))
print "uniform exact quantile " + string(stats.uniform_quantile(almost_zero, 1, 2))
print "exponential tiny tail " + string(stats.expon_quantile(below, 1) > 30)
print "gamma below shape one " + string(stats.gamma_pdf(0, below, 2))
print "gamma above shape one " + string(stats.gamma_pdf(0, above, 2))
print "beta outside support " + string(stats.beta_pdf(above, 2, 2))
print "beta close to endpoint " + string(stats.beta_pdf(below, 1, 2) > 0)
print "lognormal quantile outside " + string(stats.lognormal_quantile(above, 0, 1))
print "weibull below shape one " + string(stats.weibull_pdf(0, below, 2))
print "weibull tiny tail " + string(stats.weibull_quantile(below, 1, 1) > 30)
print "negative-binomial outside " + string(stats.negbinom_cdf(1, 1, above))
print "negative-binomial cdf floor " + string(stats.negbinom_cdf(below, 1, 0.5))

seed(2024)
print "inference sample fractional count " + string(stats.sample([10, 20, 30], above))
print "inference sample outside " + string(stats.sample([10], above))
print "regression exact interaction " + string(stats.interaction([above, below], [1, 1]))
print "regression exact categories " + string(stats.dummy_code([below, 1, above]).levels)
print "multivariate clusters outside " + string(stats.kmeans([[1, 2]], above, 1.5))
print "series fractional window " + string(stats.sma([1, 2, 3], 1.5))
print "series fractional differences " + string(stats.diff([1, 3, 7], above))
print "series smoothing outside " + string(stats.ewma([1, 2], above))
print "design fractional sample below two " + string(stats.power_ttest(0.5, 1.99999999999999999, 0.05, 2))
print "design fractional proportions " + string(round(stats.prop_test_1(1.5, 3.5, 0.5).phat, 6))
print "design null proportion outside " + string(stats.prop_test_1(1, 2, above))
print "optimization fractional iteration cap " + string(stats.optimize(squared_error, [0], {max_iter: above}, 2).iterations)
print "econometrics fractional horizon " + string(stats.ar_forecast({const: 1, phi: [0.5]}, [2, 4], above))
print "finance exact event date " + string(stats.event_window([below, 1, above, 2], above, 0.5, 0.5).index)
print "survival fractional coefficient index " + string(round(stats.hr_per({ok: true, coefficients: [0.5, 1]}, 0.5, 1), 6))
print "survival exact timeline " + string(stats.kaplan_meier([below, 1, above], [1, 0, 1]).times)
print "latent factor count below one " + string(stats.factor_analysis([[1, 2, 4], [2, 1, 4], [1, 4, 5]], {factors: below}).ok)
print "causal exact treatment indicator " + string(stats.did([1], [above], [0], {}).message)

ix = [[10], [20]]
ix[1.5][0.5] = 30
append(ix[-0.5], 40)
print "fractional indexed read and writes " + string(ix[-0.5]) + " " + string(ix[1.5])
