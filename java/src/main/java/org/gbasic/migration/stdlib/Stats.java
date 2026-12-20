package org.gbasic.migration.stdlib;

import java.util.function.IntConsumer;
import org.gbasic.migration.runtime.GbNumber;

import static java.lang.Math.*;

public final class Stats {
    private static final double SQRT_2PI = 2.5066282746310002;
    private static final double TINY = 1e-30;
    private static final double EPS = 1e-14;
    private static final double[] LANCZOS = {676.5203681218851, -1259.1392167224028, 771.3234287776531,
            -176.6150291621406, 12.507343278686905, -0.13857109526572012, 9.984369578019572e-6,
            1.5056327351493116e-7};

    private Stats() {}

    static double logGamma(double x) {
        if (x >= 1 && x <= 23 && x == floor(x)) {
            double factorial = 1;
            for (int i = 2; i < x; i++) factorial *= i;
            return log(factorial);
        }
        if (x < 0.5) return log(PI) - log(abs(sin(PI * x))) - logGamma(1 - x);
        double z = x - 1;
        double sum = 0.99999999999980993;
        for (int i = 0; i < LANCZOS.length; i++) sum += LANCZOS[i] / (z + i + 1);
        double t = z + 7.5;
        return log(SQRT_2PI) + (z + 0.5) * log(t) - t + log(sum);
    }

    private static double gammaSeries(double a, double x) {
        if (x <= 0) return 0;
        double ap = a;
        double sum = 1 / a;
        double term = sum;
        for (int i = 1; i <= 300; i++) {
            term = term * x / ++ap;
            sum += term;
            if (abs(term) < abs(sum) * EPS) break;
        }
        return sum * exp(-x + a * log(x) - logGamma(a));
    }

    private static double gammaFraction(double a, double x) {
        if (x == Double.POSITIVE_INFINITY) return 0;
        double b = x + 1 - a;
        double c = 1 / TINY;
        double d = 1 / b;
        double h = d;
        for (int i = 1; i <= 300; i++) {
            double an = -i * (i - a);
            b += 2;
            d = 1 / nonzero(an * d + b);
            c = nonzero(b + an / c);
            double term = d * c;
            h *= term;
            if (abs(term - 1) < EPS) break;
        }
        return exp(-x + a * log(x) - logGamma(a)) * h;
    }

    private static double nonzero(double value) { return abs(value) < TINY ? TINY : value; }

    static double erfc(double x) {
        if (Double.isNaN(x)) return x;
        double square = x * x;
        double tail = square < 1.5 ? 1 - gammaSeries(0.5, square) : gammaFraction(0.5, square);
        return x < 0 ? 2 - tail : tail;
    }

    /** Seeds the shared statistical resampling stream, like the native seed builtin. */
    public static void seedRandom(GbNumber seed) {
        StatsSemantics.seedRandom(seed);
    }

    public static GbNumber random() {
        return StatsSemantics.random(0);
    }

    public static GbNumber randomInt(GbNumber lower, GbNumber upper, String source, int line, int column) {
        return StatsSemantics.randomInt(source, line * 1000 + column, lower, upper);
    }

    // BEGIN GENERATED STATS EXPORTS
    public static Object normalPdf(Object x, Object mu, Object sigma) {
        return StatsDistributions.normalPdf(x, mu, sigma);
    }

    public static Object normalPdf(double x, double mu, double sigma) {
        return StatsDistributions.normalPdf(GbNumber.inexact(x), GbNumber.inexact(mu), GbNumber.inexact(sigma));
    }

    public static Object normalCdf(Object x, Object mu, Object sigma) {
        return StatsDistributions.normalCdf(x, mu, sigma);
    }

    public static Object normalCdf(double x, double mu, double sigma) {
        return StatsDistributions.normalCdf(GbNumber.inexact(x), GbNumber.inexact(mu), GbNumber.inexact(sigma));
    }

    public static Object normalQuantile(Object p, Object mu, Object sigma) {
        return StatsDistributions.normalQuantile(p, mu, sigma);
    }

    public static Object normalQuantile(double p, double mu, double sigma) {
        return StatsDistributions.normalQuantile(GbNumber.inexact(p), GbNumber.inexact(mu), GbNumber.inexact(sigma));
    }

    public static Object zscore(Object x, Object mu, Object sigma) {
        return StatsDistributions.zscore(x, mu, sigma);
    }

    public static Object zscore(double x, double mu, double sigma) {
        return StatsDistributions.zscore(GbNumber.inexact(x), GbNumber.inexact(mu), GbNumber.inexact(sigma));
    }

    public static Object tPdf(Object x, Object df) {
        return StatsDistributions.tPdf(x, df);
    }

    public static Object tPdf(double x, double df) {
        return StatsDistributions.tPdf(GbNumber.inexact(x), GbNumber.inexact(df));
    }

    public static Object tCdf(Object x, Object df) {
        return StatsDistributions.tCdf(x, df);
    }

    public static Object tCdf(double x, double df) {
        return StatsDistributions.tCdf(GbNumber.inexact(x), GbNumber.inexact(df));
    }

    public static Object tQuantile(Object p, Object df) {
        return StatsDistributions.tQuantile(p, df);
    }

    public static Object tQuantile(double p, double df) {
        return StatsDistributions.tQuantile(GbNumber.inexact(p), GbNumber.inexact(df));
    }

    public static Object chi2Pdf(Object x, Object k) {
        return StatsDistributions.chi2Pdf(x, k);
    }

    public static Object chi2Pdf(double x, double k) {
        return StatsDistributions.chi2Pdf(GbNumber.inexact(x), GbNumber.inexact(k));
    }

    public static Object chi2Cdf(Object x, Object k) {
        return StatsDistributions.chi2Cdf(x, k);
    }

    public static Object chi2Cdf(double x, double k) {
        return StatsDistributions.chi2Cdf(GbNumber.inexact(x), GbNumber.inexact(k));
    }

    public static Object chi2Quantile(Object p, Object k) {
        return StatsDistributions.chi2Quantile(p, k);
    }

    public static Object chi2Quantile(double p, double k) {
        return StatsDistributions.chi2Quantile(GbNumber.inexact(p), GbNumber.inexact(k));
    }

    public static Object fPdf(Object x, Object d1, Object d2) {
        return StatsDistributions.fPdf(x, d1, d2);
    }

    public static Object fPdf(double x, double d1, double d2) {
        return StatsDistributions.fPdf(GbNumber.inexact(x), GbNumber.inexact(d1), GbNumber.inexact(d2));
    }

    public static Object fCdf(Object x, Object d1, Object d2) {
        return StatsDistributions.fCdf(x, d1, d2);
    }

    public static Object fCdf(double x, double d1, double d2) {
        return StatsDistributions.fCdf(GbNumber.inexact(x), GbNumber.inexact(d1), GbNumber.inexact(d2));
    }

    public static Object fQuantile(Object p, Object d1, Object d2) {
        return StatsDistributions.fQuantile(p, d1, d2);
    }

    public static Object fQuantile(double p, double d1, double d2) {
        return StatsDistributions.fQuantile(GbNumber.inexact(p), GbNumber.inexact(d1), GbNumber.inexact(d2));
    }

    public static Object binomPmf(Object k, Object n, Object p) {
        return StatsDistributions.binomPmf(k, n, p);
    }

    public static Object binomPmf(double k, double n, double p) {
        return StatsDistributions.binomPmf(GbNumber.inexact(k), GbNumber.inexact(n), GbNumber.inexact(p));
    }

    public static Object binomCdf(Object k, Object n, Object p) {
        return StatsDistributions.binomCdf(k, n, p);
    }

    public static Object binomCdf(double k, double n, double p) {
        return StatsDistributions.binomCdf(GbNumber.inexact(k), GbNumber.inexact(n), GbNumber.inexact(p));
    }

    public static Object binomQuantile(Object p, Object n, Object prob) {
        return StatsDistributions.binomQuantile(p, n, prob);
    }

    public static Object binomQuantile(double p, double n, double prob) {
        return StatsDistributions.binomQuantile(GbNumber.inexact(p), GbNumber.inexact(n), GbNumber.inexact(prob));
    }

    public static Object poisPmf(Object k, Object lambda) {
        return StatsDistributions.poisPmf(k, lambda);
    }

    public static Object poisPmf(double k, double lambda) {
        return StatsDistributions.poisPmf(GbNumber.inexact(k), GbNumber.inexact(lambda));
    }

    public static Object poisCdf(Object k, Object lambda) {
        return StatsDistributions.poisCdf(k, lambda);
    }

    public static Object poisCdf(double k, double lambda) {
        return StatsDistributions.poisCdf(GbNumber.inexact(k), GbNumber.inexact(lambda));
    }

    public static Object poisQuantile(Object p, Object lambda) {
        return StatsDistributions.poisQuantile(p, lambda);
    }

    public static Object poisQuantile(double p, double lambda) {
        return StatsDistributions.poisQuantile(GbNumber.inexact(p), GbNumber.inexact(lambda));
    }

    public static Object uniformPdf(Object x, Object a, Object b) {
        return StatsDistributions.uniformPdf(x, a, b);
    }

    public static Object uniformPdf(GbNumber x, GbNumber a, GbNumber b, IntConsumer warnings) {
        return StatsSemantics.withWarnings(warnings, () -> StatsDistributions.uniformPdf(x, a, b));
    }

    public static Object uniformCdf(Object x, Object a, Object b) {
        return StatsDistributions.uniformCdf(x, a, b);
    }

    public static Object uniformCdf(GbNumber x, GbNumber a, GbNumber b, IntConsumer warnings) {
        return StatsSemantics.withWarnings(warnings, () -> StatsDistributions.uniformCdf(x, a, b));
    }

    public static Object uniformQuantile(Object p, Object a, Object b) {
        return StatsDistributions.uniformQuantile(p, a, b);
    }

    public static Object uniformQuantile(GbNumber p, GbNumber a, GbNumber b, IntConsumer warnings) {
        return StatsSemantics.withWarnings(warnings, () -> StatsDistributions.uniformQuantile(p, a, b));
    }

    public static Object exponPdf(Object x, Object rate) {
        return StatsDistributions.exponPdf(x, rate);
    }

    public static Object exponPdf(double x, double rate) {
        return StatsDistributions.exponPdf(GbNumber.inexact(x), GbNumber.inexact(rate));
    }

    public static Object exponCdf(Object x, Object rate) {
        return StatsDistributions.exponCdf(x, rate);
    }

    public static Object exponCdf(double x, double rate) {
        return StatsDistributions.exponCdf(GbNumber.inexact(x), GbNumber.inexact(rate));
    }

    public static Object exponQuantile(Object p, Object rate) {
        return StatsDistributions.exponQuantile(p, rate);
    }

    public static Object exponQuantile(double p, double rate) {
        return StatsDistributions.exponQuantile(GbNumber.inexact(p), GbNumber.inexact(rate));
    }

    public static Object gammaPdf(Object x, Object shape, Object rate) {
        return StatsDistributions.gammaPdf(x, shape, rate);
    }

    public static Object gammaPdf(double x, double shape, GbNumber rate) {
        return StatsDistributions.gammaPdf(GbNumber.inexact(x), GbNumber.inexact(shape), rate);
    }

    public static Object gammaCdf(Object x, Object shape, Object rate) {
        return StatsDistributions.gammaCdf(x, shape, rate);
    }

    public static Object gammaCdf(double x, double shape, double rate) {
        return StatsDistributions.gammaCdf(GbNumber.inexact(x), GbNumber.inexact(shape), GbNumber.inexact(rate));
    }

    public static Object gammaQuantile(Object p, Object shape, Object rate) {
        return StatsDistributions.gammaQuantile(p, shape, rate);
    }

    public static Object gammaQuantile(double p, double shape, double rate) {
        return StatsDistributions.gammaQuantile(GbNumber.inexact(p), GbNumber.inexact(shape), GbNumber.inexact(rate));
    }

    public static Object betaPdf(Object x, Object a, Object b) {
        return StatsDistributions.betaPdf(x, a, b);
    }

    public static Object betaPdf(double x, double a, double b) {
        return StatsDistributions.betaPdf(GbNumber.inexact(x), GbNumber.inexact(a), GbNumber.inexact(b));
    }

    public static Object betaCdf(Object x, Object a, Object b) {
        return StatsDistributions.betaCdf(x, a, b);
    }

    public static Object betaCdf(double x, double a, double b) {
        return StatsDistributions.betaCdf(GbNumber.inexact(x), GbNumber.inexact(a), GbNumber.inexact(b));
    }

    public static Object betaQuantile(Object p, Object a, Object b) {
        return StatsDistributions.betaQuantile(p, a, b);
    }

    public static Object betaQuantile(double p, double a, double b) {
        return StatsDistributions.betaQuantile(GbNumber.inexact(p), GbNumber.inexact(a), GbNumber.inexact(b));
    }

    public static Object lognormalPdf(Object x, Object mu, Object sigma) {
        return StatsDistributions.lognormalPdf(x, mu, sigma);
    }

    public static Object lognormalPdf(double x, double mu, double sigma) {
        return StatsDistributions.lognormalPdf(GbNumber.inexact(x), GbNumber.inexact(mu), GbNumber.inexact(sigma));
    }

    public static Object lognormalCdf(Object x, Object mu, Object sigma) {
        return StatsDistributions.lognormalCdf(x, mu, sigma);
    }

    public static Object lognormalCdf(double x, double mu, double sigma) {
        return StatsDistributions.lognormalCdf(GbNumber.inexact(x), GbNumber.inexact(mu), GbNumber.inexact(sigma));
    }

    public static Object lognormalQuantile(Object p, Object mu, Object sigma) {
        return StatsDistributions.lognormalQuantile(p, mu, sigma);
    }

    public static Object lognormalQuantile(double p, double mu, double sigma) {
        return StatsDistributions.lognormalQuantile(GbNumber.inexact(p), GbNumber.inexact(mu), GbNumber.inexact(sigma));
    }

    public static Object weibullPdf(Object x, Object shape, Object scale) {
        return StatsDistributions.weibullPdf(x, shape, scale);
    }

    public static Object weibullPdf(double x, double shape, double scale) {
        return StatsDistributions.weibullPdf(GbNumber.inexact(x), GbNumber.inexact(shape), GbNumber.inexact(scale));
    }

    public static Object weibullCdf(Object x, Object shape, Object scale) {
        return StatsDistributions.weibullCdf(x, shape, scale);
    }

    public static Object weibullCdf(double x, double shape, double scale) {
        return StatsDistributions.weibullCdf(GbNumber.inexact(x), GbNumber.inexact(shape), GbNumber.inexact(scale));
    }

    public static Object weibullQuantile(Object p, Object shape, Object scale) {
        return StatsDistributions.weibullQuantile(p, shape, scale);
    }

    public static Object weibullQuantile(double p, double shape, double scale) {
        return StatsDistributions.weibullQuantile(GbNumber.inexact(p), GbNumber.inexact(shape), GbNumber.inexact(scale));
    }

    public static Object negbinomPmf(Object k, Object r, Object p) {
        return StatsDistributions.negbinomPmf(k, r, p);
    }

    public static Object negbinomPmf(double k, double r, double p) {
        return StatsDistributions.negbinomPmf(GbNumber.inexact(k), GbNumber.inexact(r), GbNumber.inexact(p));
    }

    public static Object negbinomCdf(Object k, Object r, Object p) {
        return StatsDistributions.negbinomCdf(k, r, p);
    }

    public static Object negbinomCdf(double k, double r, double p) {
        return StatsDistributions.negbinomCdf(GbNumber.inexact(k), GbNumber.inexact(r), GbNumber.inexact(p));
    }

    public static Object negbinomQuantile(Object prob, Object r, Object p) {
        return StatsDistributions.negbinomQuantile(prob, r, p);
    }

    public static Object negbinomQuantile(double prob, double r, double p) {
        return StatsDistributions.negbinomQuantile(GbNumber.inexact(prob), GbNumber.inexact(r), GbNumber.inexact(p));
    }

    public static Object ols(Object y, Object xs) {
        return StatsInference.ols(y, xs);
    }

    public static Object shuffle(Object xs) {
        return StatsInference.shuffle(xs);
    }

    public static Object sample(Object xs, Object k) {
        return StatsInference.sample(xs, k);
    }

    public static Object resample(Object xs, Object k) {
        return StatsInference.resample(xs, k);
    }

    public static Object bootstrap(Object xs, Object statistic, Object b) {
        return StatsInference.bootstrap(xs, statistic, b);
    }

    public static Object confidenceInterval(Object xs, Object level) {
        return StatsInference.confidenceInterval(xs, level);
    }

    public static Object tTest1sample(Object xs, Object mu0) {
        return StatsInference.tTest1sample(xs, mu0);
    }

    public static Object tTest2sample(Object xs, Object ys) {
        return StatsInference.tTest2sample(xs, ys);
    }

    public static Object tTestWelch(Object xs, Object ys) {
        return StatsInference.tTestWelch(xs, ys);
    }

    public static Object tTestPaired(Object xs, Object ys) {
        return StatsInference.tTestPaired(xs, ys);
    }

    public static Object cohensD(Object xs, Object ys) {
        return StatsInference.cohensD(xs, ys);
    }

    public static Object anovaOneway(Object groups) {
        return StatsInference.anovaOneway(groups);
    }

    public static Object chiSquareGof(Object observed, Object expected) {
        return StatsInference.chiSquareGof(observed, expected);
    }

    public static Object chiSquareIndependence(Object table) {
        return StatsInference.chiSquareIndependence(table);
    }

    public static Object mannWhitney(Object xs, Object ys) {
        return StatsInference.mannWhitney(xs, ys);
    }

    public static Object wilcoxon(Object xs, Object ys) {
        return StatsInference.wilcoxon(xs, ys);
    }

    public static Object kruskalWallis(Object groups) {
        return StatsInference.kruskalWallis(groups);
    }

    public static Object bonferroni(Object pvals) {
        return StatsInference.bonferroni(pvals);
    }

    public static Object benjaminiHochberg(Object pvals) {
        return StatsInference.benjaminiHochberg(pvals);
    }

    public static Object logisticRegression(Object y, Object xs) {
        return StatsRegression.logisticRegression(y, xs);
    }

    public static Object poissonRegression(Object y, Object xs) {
        return StatsRegression.poissonRegression(y, xs);
    }

    public static Object confInt(Object model, Object level) {
        return StatsRegression.confInt(model, level);
    }

    public static Object oddsRatios(Object model, Object level) {
        return StatsRegression.oddsRatios(model, level);
    }

    public static Object dummyCode(Object labels) {
        return StatsRegression.dummyCode(labels);
    }

    public static Object interaction(Object a, Object b) {
        return StatsRegression.interaction(a, b);
    }

    public static Object olsRobust(Object y, Object xs, Object hc) {
        return StatsRegression.olsRobust(y, xs, hc);
    }

    public static Object marginalEffects(Object model, Object xs) {
        return StatsRegression.marginalEffects(model, xs);
    }

    public static Object simpleSlopes(Object y, Object x, Object w, Object wvals) {
        return StatsRegression.simpleSlopes(y, x, w, wvals);
    }

    public static Object mediation(Object y, Object x, Object m, Object nboot) {
        return StatsRegression.mediation(y, x, m, nboot);
    }

    public static Object probitRegression(Object y, Object xs) {
        return StatsRegression.probitRegression(y, xs);
    }

    public static Object negbinomRegression(Object y, Object xs) {
        return StatsRegression.negbinomRegression(y, xs);
    }

    public static Object ordinalRegression(Object y, Object xs) {
        return StatsRegression.ordinalRegression(y, xs);
    }

    public static Object multinomialRegression(Object y, Object xs) {
        return StatsRegression.multinomialRegression(y, xs);
    }

    public static Object zscoreOutliers(Object xs, Object threshold) {
        return StatsMultivariate.zscoreOutliers(xs, threshold);
    }

    public static Object iqrOutliers(Object xs, Object k) {
        return StatsMultivariate.iqrOutliers(xs, k);
    }

    public static Object kmeans(Object data, Object k, Object max_iter) {
        return StatsMultivariate.kmeans(data, k, max_iter);
    }

    public static Object hierarchical(Object data, Object method) {
        return StatsMultivariate.hierarchical(data, method);
    }

    public static Object cutTree(Object model, Object k) {
        return StatsMultivariate.cutTree(model, k);
    }

    public static Object pca(Object data, Object ncomp) {
        return StatsMultivariate.pca(data, ncomp);
    }

    public static Object sma(Object xs, Object window) {
        return StatsSeries.sma(xs, window);
    }

    public static Object ewma(Object xs, Object alpha) {
        return StatsSeries.ewma(xs, alpha);
    }

    public static Object diff(Object xs, Object d) {
        return StatsSeries.diff(xs, d);
    }

    public static Object acf(Object xs, Object nlags) {
        return StatsSeries.acf(xs, nlags);
    }

    public static Object pacf(Object xs, Object nlags) {
        return StatsSeries.pacf(xs, nlags);
    }

    public static Object ses(Object xs, Object alpha, Object h) {
        return StatsSeries.ses(xs, alpha, h);
    }

    public static Object holt(Object xs, Object alpha, Object beta, Object h) {
        return StatsSeries.holt(xs, alpha, beta, h);
    }

    public static Object holtWinters(Object xs, Object alpha, Object beta, Object gamma, Object period, Object h) {
        return StatsSeries.holtWinters(xs, alpha, beta, gamma, period, h);
    }

    public static Object spearman(Object x, Object y) {
        return StatsSeries.spearman(x, y);
    }

    public static Object kendallTau(Object x, Object y) {
        return StatsSeries.kendallTau(x, y);
    }

    public static Object partialCorrelation(Object x, Object y, Object z) {
        return StatsSeries.partialCorrelation(x, y, z);
    }

    public static Object pointBiserial(Object binary, Object x) {
        return StatsSeries.pointBiserial(binary, x);
    }

    public static Object cramersV(Object table) {
        return StatsSeries.cramersV(table);
    }

    public static Object hedgesG(Object a, Object b) {
        return StatsSeries.hedgesG(a, b);
    }

    public static Object oddsRatio(Object table) {
        return StatsSeries.oddsRatio(table);
    }

    public static Object etaSquared(Object groups) {
        return StatsSeries.etaSquared(groups);
    }

    public static Object anovaTwoway(Object cells) {
        return StatsDesign.anovaTwoway(cells);
    }

    public static Object anovaRepeated(Object data) {
        return StatsDesign.anovaRepeated(data);
    }

    public static Object friedman(Object data) {
        return StatsDesign.friedman(data);
    }

    public static Object tukeyHsd(Object groups) {
        return StatsDesign.tukeyHsd(groups);
    }

    public static Object nctCdf(Object x, Object df, Object ncp) {
        return StatsDesign.nctCdf(x, df, ncp);
    }

    public static Object ncfCdf(Object x, Object df1, Object df2, Object ncp) {
        return StatsDesign.ncfCdf(x, df1, df2, ncp);
    }

    public static Object powerTtest(Object effect_size, Object n, Object alpha, Object sided) {
        return StatsDesign.powerTtest(effect_size, n, alpha, sided);
    }

    public static Object powerTtestPaired(Object effect_size, Object n, Object alpha, Object sided) {
        return StatsDesign.powerTtestPaired(effect_size, n, alpha, sided);
    }

    public static Object powerAnova(Object k, Object n, Object effect_size, Object alpha) {
        return StatsDesign.powerAnova(k, n, effect_size, alpha);
    }

    public static Object sampleSizeTtest(Object effect_size, Object power, Object alpha, Object sided) {
        return StatsDesign.sampleSizeTtest(effect_size, power, alpha, sided);
    }

    public static Object cronbachAlpha(Object data) {
        return StatsDesign.cronbachAlpha(data);
    }

    public static Object cohensKappa(Object r1, Object r2) {
        return StatsDesign.cohensKappa(r1, r2);
    }

    public static Object icc(Object data) {
        return StatsDesign.icc(data);
    }

    public static Object krippendorffAlpha(Object data, Object level) {
        return StatsDesign.krippendorffAlpha(data, level);
    }

    public static Object propTest1(Object x, Object n, Object p0) {
        return StatsDesign.propTest1(x, n, p0);
    }

    public static Object propTest2(Object s1, Object n1, Object s2, Object n2) {
        return StatsDesign.propTest2(s1, n1, s2, n2);
    }

    public static Object abTest(Object control, Object variant) {
        return StatsDesign.abTest(control, variant);
    }

    public static Object rfm(Object transactions) {
        return StatsOptimization.rfm(transactions);
    }

    public static Object funnel(Object steps) {
        return StatsOptimization.funnel(steps);
    }

    public static Object cohortRetention(Object events) {
        return StatsOptimization.cohortRetention(events);
    }

    public static Object optimize(Object objective, Object initial, Object opts, Object ctx) {
        return StatsOptimization.optimize(objective, initial, opts, ctx);
    }

    public static Object curveFit(Object f, Object xs, Object ys, Object initial) {
        return StatsOptimization.curveFit(f, xs, ys, initial);
    }

    public static Object arFit(Object xs, Object p) {
        return StatsEconometrics.arFit(xs, p);
    }

    public static Object arForecast(Object model, Object xs, Object h) {
        return StatsEconometrics.arForecast(model, xs, h);
    }

    public static Object armaCssFit(Object xs, Object p, Object q) {
        return StatsEconometrics.armaCssFit(xs, p, q);
    }

    public static Object armaFit(Object xs, Object p, Object q) {
        return StatsEconometrics.armaFit(xs, p, q);
    }

    public static Object arimaFit(Object xs, Object p, Object d, Object q) {
        return StatsEconometrics.arimaFit(xs, p, d, q);
    }

    public static Object armaForecast(Object model, Object xs, Object h) {
        return StatsEconometrics.armaForecast(model, xs, h);
    }

    public static Object arimaForecast(Object model, Object xs, Object h) {
        return StatsEconometrics.arimaForecast(model, xs, h);
    }

    public static Object garchFit(Object r) {
        return StatsEconometrics.garchFit(r);
    }

    public static Object durbinWatson(Object resid) {
        return StatsEconometrics.durbinWatson(resid);
    }

    public static Object ljungBox(Object xs, Object lags) {
        return StatsEconometrics.ljungBox(xs, lags);
    }

    public static Object archLm(Object resid, Object lags) {
        return StatsEconometrics.archLm(resid, lags);
    }

    public static Object breuschPagan(Object resid, Object xs) {
        return StatsEconometrics.breuschPagan(resid, xs);
    }

    public static Object adfTest(Object xs, Object lags, Object trend) {
        return StatsEconometrics.adfTest(xs, lags, trend);
    }

    public static Object neweyWest(Object y, Object xs, Object maxlags) {
        return StatsEconometrics.neweyWest(y, xs, maxlags);
    }

    public static Object simpleReturns(Object prices) {
        return StatsFinance.simpleReturns(prices);
    }

    public static Object logReturns(Object prices) {
        return StatsFinance.logReturns(prices);
    }

    public static Object cumulativeReturn(Object rets) {
        return StatsFinance.cumulativeReturn(rets);
    }

    public static Object sharpeRatio(Object rets, Object rf, Object periods) {
        return StatsFinance.sharpeRatio(rets, rf, periods);
    }

    public static Object sortinoRatio(Object rets, Object rf, Object periods) {
        return StatsFinance.sortinoRatio(rets, rf, periods);
    }

    public static Object maxDrawdown(Object prices) {
        return StatsFinance.maxDrawdown(prices);
    }

    public static Object valueAtRisk(Object rets, Object alpha, Object method) {
        return StatsFinance.valueAtRisk(rets, alpha, method);
    }

    public static Object cvar(Object rets, Object alpha) {
        return StatsFinance.cvar(rets, alpha);
    }

    public static Object capm(Object asset, Object market, Object rf) {
        return StatsFinance.capm(asset, market, rf);
    }

    public static Object eventWindow(Object dates, Object event_date, Object pre, Object post) {
        return StatsFinance.eventWindow(dates, event_date, pre, post);
    }

    public static Object abnormalReturns(Object asset_r, Object market_r, Object spec) {
        return StatsFinance.abnormalReturns(asset_r, market_r, spec);
    }

    public static Object eventStudy(Object studies) {
        return StatsFinance.eventStudy(studies);
    }

    public static Object smdVariance(Object d, Object n1, Object n2) {
        return StatsFinance.smdVariance(d, n1, n2);
    }

    public static Object metaAnalysis(Object studies, Object spec) {
        return StatsFinance.metaAnalysis(studies, spec);
    }

    public static Object eggersTest(Object studies) {
        return StatsFinance.eggersTest(studies);
    }

    public static Object kaplanMeier(Object times, Object events) {
        return StatsSurvival.kaplanMeier(times, events);
    }

    public static Object survivalAt(Object km, Object t) {
        return StatsSurvival.survivalAt(km, t);
    }

    public static Object logrank(Object times_a, Object events_a, Object times_b, Object events_b) {
        return StatsSurvival.logrank(times_a, events_a, times_b, events_b);
    }

    public static Object coxPh(Object times, Object events, Object covars) {
        return StatsSurvival.coxPh(times, events, covars);
    }

    public static Object hrPer(Object fit, Object index, Object delta) {
        return StatsSurvival.hrPer(fit, index, delta);
    }

    public static Object factorAnalysis(Object cols, Object spec) {
        return StatsLatentModels.factorAnalysis(cols, spec);
    }

    public static Object did(Object y, Object treated, Object post, Object spec) {
        return StatsCausal.did(y, treated, post, spec);
    }

    public static Object preTrends(Object y, Object treated, Object period, Object treat_start) {
        return StatsCausal.preTrends(y, treated, period, treat_start);
    }

    public static Object iv2sls(Object y, Object endog, Object instruments, Object spec) {
        return StatsCausal.iv2sls(y, endog, instruments, spec);
    }
}
