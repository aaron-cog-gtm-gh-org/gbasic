package org.gbasic.migration.stdlib;

import java.util.function.DoubleUnaryOperator;
import java.util.function.IntConsumer;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;

import static java.lang.Math.*;
import static org.gbasic.migration.runtime.GbNumber.Operator.*;
import static org.gbasic.migration.runtime.GbNumber.inexact;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.num;

public final class Stats {
    private static final double SQRT_2 = 1.4142135623730951;
    private static final double SQRT_2PI = 2.5066282746310002;
    private static final double TINY = 1e-30;
    private static final double EPS = 1e-14;
    private static final double[] LANCZOS = {676.5203681218851, -1259.1392167224028, 771.3234287776531,
            -176.6150291621406, 12.507343278686905, -0.13857109526572012, 9.984369578019572e-6,
            1.5056327351493116e-7};

    private Stats() {}

    private static boolean openProbability(double p) { return p > 0 && p < 1; }
    private static boolean closedProbability(double p) { return p >= 0 && p <= 1; }

    static double logGamma(double x) {
        if (x < 0.5) return log(PI) - log(sin(PI * x)) - logGamma(1 - x);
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

    private static double gammaP(double a, double x) {
        return x < a + 1 ? gammaSeries(a, x) : 1 - gammaFraction(a, x);
    }

    private static double betaFraction(double a, double b, double x) {
        double qab = a + b, qap = a + 1, qam = a - 1;
        double c = 1, d = 1 / nonzero(1 - qab * x / qap), h = d;
        for (int m = 1; m <= 300; m++) {
            int twice = 2 * m;
            double q = m * (b - m) * x / ((qam + twice) * (a + twice));
            d = 1 / nonzero(1 + q * d);
            c = nonzero(1 + q / c);
            h = h * d * c;
            q = -(a + m) * (qab + m) * x / ((a + twice) * (qap + twice));
            d = 1 / nonzero(1 + q * d);
            c = nonzero(1 + q / c);
            double term = d * c;
            h *= term;
            if (abs(term - 1) < EPS) break;
        }
        return h;
    }

    static double betaI(double a, double b, double x) {
        if (x == 0 || x == 1) return x;
        double term = exp(logGamma(a + b) - logGamma(a) - logGamma(b) + a * log(x) + b * log(1 - x));
        return x < (a + 1) / (a + b + 2) ? term * betaFraction(a, b, x) / a
                : 1 - term * betaFraction(b, a, 1 - x) / b;
    }

    static double normal(double z) {
        double x = z / SQRT_2;
        double square = x * x;
        double tail = square < 1.5 ? 1 - gammaSeries(0.5, square) : gammaFraction(0.5, square);
        return z <= 0 ? 0.5 * tail : 1 - 0.5 * tail;
    }

    static double probit(double p) {
        double z;
        if (p < 0.02425 || p > 0.97575) {
            double q = sqrt(-2 * log(p < 0.02425 ? p : 1 - p));
            z = (((((-0.007784894002430293 * q - 0.3223964580411365) * q - 2.400758277161838) * q
                    - 2.549732539343734) * q + 4.374664141464968) * q + 2.938163982698783)
                    / ((((0.007784695709041462 * q + 0.3224671290700398) * q + 2.445134137142996) * q
                    + 3.754408661907416) * q + 1);
            if (p > 0.97575) z = -z;
        } else {
            double q = p - 0.5;
            double r = q * q;
            z = (((((-39.69683028665376 * r + 220.9460984245205) * r - 275.9285104469687) * r
                    + 138.3577518672690) * r - 30.66479806614716) * r + 2.506628277459239) * q
                    / (((((-54.47609879822406 * r + 161.5858368580409) * r - 155.6989798598866) * r
                    + 66.80131188771972) * r - 13.28068155288572) * r + 1);
        }
        double u = (normal(z) - p) * SQRT_2PI * exp(z * z / 2);
        return z - u / (1 + z * u / 2);
    }

    public static Object normalPdf(double x, double mu, double sigma) {
        if (sigma <= 0) return UNKNOWN;
        double z = (x - mu) / sigma;
        return inexact(exp(-z * z / 2) / (sigma * SQRT_2PI));
    }

    public static Object normalCdf(double x, double mu, double sigma) {
        return sigma <= 0 ? UNKNOWN : inexact(normal((x - mu) / sigma));
    }

    public static Object normalQuantile(double p, double mu, double sigma) {
        return sigma <= 0 || !openProbability(p) ? UNKNOWN : inexact(mu + sigma * probit(p));
    }

    public static Object zscore(double x, double mu, double sigma) {
        return sigma <= 0 ? UNKNOWN : inexact((x - mu) / sigma);
    }

    private static GbNumber bisect(double p, double lo, double hi, double tolerance, int steps,
                                   DoubleUnaryOperator cdf) {
        for (int i = 0; i < steps; i++) {
            double midpoint = (lo + hi) / 2;
            if (cdf.applyAsDouble(midpoint) < p) lo = midpoint;
            else hi = midpoint;
            if (hi - lo < tolerance) break;
        }
        return inexact((lo + hi) / 2);
    }

    public static Object tPdf(double x, double df) {
        if (df <= 0) return UNKNOWN;
        double lc = logGamma((df + 1) / 2) - logGamma(df / 2);
        return inexact(exp(lc) / sqrt(df * PI) * pow(1 + x * x / df, -(df + 1) / 2));
    }

    private static double studentCdf(double x, double df) {
        double ib = 0.5 * betaI(df / 2, 0.5, df / (df + x * x));
        return x > 0 ? 1 - ib : ib;
    }

    public static Object tCdf(double x, double df) {
        return df <= 0 ? UNKNOWN : inexact(studentCdf(x, df));
    }

    public static Object tQuantile(double p, double df) {
        return df <= 0 || !openProbability(p) ? UNKNOWN
                : bisect(p, -1e6, 1e6, 1e-10, 200, x -> studentCdf(x, df));
    }

    public static Object chi2Pdf(double x, double k) {
        if (k <= 0) return UNKNOWN;
        if (x < 0) return num(0);
        if (x == 0) return k == 2 ? GbNumber.parse("0.5") : k > 2 ? num(0) : UNKNOWN;
        double a = k / 2;
        return inexact(exp((a - 1) * log(x) - x / 2 - a * log(2) - logGamma(a)));
    }

    public static Object chi2Cdf(double x, double k) {
        return k <= 0 ? UNKNOWN : x <= 0 ? num(0) : inexact(gammaP(k / 2, x / 2));
    }

    public static Object chi2Quantile(double p, double k) {
        return k <= 0 || !openProbability(p) ? UNKNOWN
                : bisect(p, 0, 1e6, 1e-10, 300, x -> gammaP(k / 2, x / 2));
    }

    public static Object fPdf(double x, double d1, double d2) {
        if (d1 <= 0 || d2 <= 0) return UNKNOWN;
        if (x < 0) return num(0);
        if (x == 0) return d1 == 2 ? num(1) : d1 > 2 ? num(0) : UNKNOWN;
        double lb = logGamma((d1 + d2) / 2) - logGamma(d1 / 2) - logGamma(d2 / 2);
        return inexact(exp(lb + d1 / 2 * log(d1 / d2) + (d1 / 2 - 1) * log(x)
                - (d1 + d2) / 2 * log(1 + d1 * x / d2)));
    }

    private static double fisherCdf(double x, double d1, double d2) {
        return betaI(d1 / 2, d2 / 2, d1 * x / (d1 * x + d2));
    }

    public static Object fCdf(double x, double d1, double d2) {
        return d1 <= 0 || d2 <= 0 ? UNKNOWN : x <= 0 ? num(0) : inexact(fisherCdf(x, d1, d2));
    }

    public static Object fQuantile(double p, double d1, double d2) {
        return d1 <= 0 || d2 <= 0 || !openProbability(p) ? UNKNOWN
                : bisect(p, 0, 1e6, 1e-10, 300, x -> fisherCdf(x, d1, d2));
    }

    public static Object binomPmf(double k, double n, double p) {
        if (n < 0 || !closedProbability(p)) return UNKNOWN;
        if (k < 0 || k > n) return num(0);
        if (p == 0) return num(k == 0 ? 1 : 0);
        if (p == 1) return num(k == n ? 1 : 0);
        if (n <= 52 && n == floor(n) && k == floor(k)) {
            long coefficient = 1;
            int factors = (int) min(k, n - k);
            for (int i = 1; i <= factors; i++) {
                coefficient = coefficient * ((long) n - i + 1) / i;
            }
            return inexact(coefficient * pow(p, k) * pow(1 - p, n - k));
        }
        double lc = logGamma(n + 1) - logGamma(k + 1) - logGamma(n - k + 1);
        return inexact(exp(lc + k * log(p) + (n - k) * log(1 - p)));
    }

    private static double binomialCdf(double k, double n, double p) {
        return k < 0 ? 0 : k >= n ? 1 : betaI(n - k, k + 1, 1 - p);
    }

    public static Object binomCdf(double k, double n, double p) {
        if (n < 0 || !closedProbability(p)) return UNKNOWN;
        double kk = floor(k);
        if (kk < 0 || kk >= n || p == 1 || p == 0) return num((long) binomialCdf(kk, n, p));
        return inexact(binomialCdf(kk, n, p));
    }

    public static Object binomQuantile(double p, double n, double prob) {
        if (n < 0 || !openProbability(p) || !closedProbability(prob)) return UNKNOWN;
        for (long k = 0; k <= n; k++) {
            if (binomialCdf(k, n, prob) >= p) return num(k);
        }
        return n == floor(n) && n <= Long.MAX_VALUE ? num((long) n) : inexact(n);
    }

    public static Object poisPmf(double k, double lambda) {
        if (lambda < 0) return UNKNOWN;
        if (k < 0) return num(0);
        double kk = floor(k);
        return lambda == 0 ? num(kk == 0 ? 1 : 0) : inexact(exp(kk * log(lambda) - lambda - logGamma(kk + 1)));
    }

    public static Object poisCdf(double k, double lambda) {
        if (lambda < 0) return UNKNOWN;
        double kk = floor(k);
        return kk < 0 ? num(0) : lambda == 0 ? num(1) : inexact(1 - gammaP(kk + 1, lambda));
    }

    public static Object poisQuantile(double p, double lambda) {
        if (lambda < 0 || !openProbability(p)) return UNKNOWN;
        if (lambda == 0) return num(0);
        for (int k = 0; k < 10_000_000; k++) {
            if (1 - gammaP(k + 1, lambda) >= p) return num(k);
        }
        return UNKNOWN;
    }

    public static Object uniformPdf(GbNumber x, GbNumber a, GbNumber b, IntConsumer warnings) {
        if (b.compare(a) != GbNumber.Order.GREATER) return UNKNOWN;
        if (x.compare(a) == GbNumber.Order.LESS || x.compare(b) == GbNumber.Order.GREATER) return num(0);
        return num(1).divide(b.calculate(SUBTRACT, a, warnings));
    }

    public static Object uniformCdf(GbNumber x, GbNumber a, GbNumber b, IntConsumer warnings) {
        if (b.compare(a) != GbNumber.Order.GREATER) return UNKNOWN;
        if (x.compare(a) == GbNumber.Order.LESS) return num(0);
        if (x.compare(b) == GbNumber.Order.GREATER) return num(1);
        return x.calculate(SUBTRACT, a, warnings).divide(b.calculate(SUBTRACT, a, warnings));
    }

    public static Object uniformQuantile(GbNumber p, GbNumber a, GbNumber b, IntConsumer warnings) {
        if (b.compare(a) != GbNumber.Order.GREATER || p.compare(num(0)) == GbNumber.Order.LESS
                || p.compare(num(1)) == GbNumber.Order.GREATER) return UNKNOWN;
        return a.calculate(ADD, p.calculate(MULTIPLY, b.calculate(SUBTRACT, a, warnings), warnings), warnings);
    }

    public static Object exponPdf(double x, double rate) {
        return rate <= 0 ? UNKNOWN : x < 0 ? num(0) : inexact(rate * exp(-rate * x));
    }

    public static Object exponCdf(double x, double rate) {
        return rate <= 0 ? UNKNOWN : x < 0 ? num(0) : inexact(1 - exp(-rate * x));
    }

    public static Object exponQuantile(double p, double rate) {
        return rate <= 0 || p < 0 || p >= 1 ? UNKNOWN : inexact((0.0 - log(1 - p)) / rate);
    }

    public static Object gammaPdf(double x, double shape, GbNumber rate) {
        if (shape <= 0 || rate.compare(num(0)) != GbNumber.Order.GREATER) return UNKNOWN;
        if (x < 0 || x == 0 && shape > 1) return num(0);
        if (x == 0) return shape == 1 ? rate : UNKNOWN;
        double r = rate.doubleValue();
        return inexact(exp(shape * log(r) + (shape - 1) * log(x) - r * x - logGamma(shape)));
    }

    public static Object gammaCdf(double x, double shape, double rate) {
        return shape <= 0 || rate <= 0 ? UNKNOWN : x <= 0 ? num(0) : inexact(gammaP(shape, rate * x));
    }

    public static Object gammaQuantile(double p, double shape, double rate) {
        if (shape <= 0 || rate <= 0 || !openProbability(p)) return UNKNOWN;
        double hi = 1 / rate;
        while (hi > 0 && gammaP(shape, rate * hi) < p) hi *= 2;
        return bisect(p, 0, hi, 1e-10, 300, x -> gammaP(shape, rate * x));
    }

    public static Object betaPdf(double x, double a, double b) {
        if (a <= 0 || b <= 0) return UNKNOWN;
        if (x < 0 || x > 1) return num(0);
        double base = logGamma(a + b) - logGamma(a) - logGamma(b);
        if (x == 0) return a < 1 ? UNKNOWN : a == 1 ? inexact(exp(base)) : num(0);
        if (x == 1) return b < 1 ? UNKNOWN : b == 1 ? inexact(exp(base)) : num(0);
        return inexact(exp(base + (a - 1) * log(x) + (b - 1) * log(1 - x)));
    }

    public static Object betaCdf(double x, double a, double b) {
        return a <= 0 || b <= 0 ? UNKNOWN : x <= 0 ? num(0) : x >= 1 ? num(1) : inexact(betaI(a, b, x));
    }

    public static Object betaQuantile(double p, double a, double b) {
        return a <= 0 || b <= 0 || !openProbability(p) ? UNKNOWN
                : bisect(p, 0, 1, 1e-12, 300, x -> betaI(a, b, x));
    }

    public static Object lognormalPdf(double x, double mu, double sigma) {
        if (sigma <= 0) return UNKNOWN;
        if (x <= 0) return num(0);
        double z = (log(x) - mu) / sigma;
        return inexact(exp(-z * z / 2) / (x * sigma * SQRT_2PI));
    }

    public static Object lognormalCdf(double x, double mu, double sigma) {
        return sigma <= 0 ? UNKNOWN : x <= 0 ? num(0) : inexact(normal((log(x) - mu) / sigma));
    }

    public static Object lognormalQuantile(double p, double mu, double sigma) {
        return sigma <= 0 || !openProbability(p) ? UNKNOWN : inexact(exp(mu + sigma * probit(p)));
    }

    public static Object weibullPdf(double x, double shape, double scale) {
        if (shape <= 0 || scale <= 0) return UNKNOWN;
        if (x < 0 || x == 0 && shape > 1) return num(0);
        if (x == 0) return shape < 1 ? UNKNOWN : inexact(1 / scale);
        double z = x / scale;
        return inexact(shape / scale * pow(z, shape - 1) * exp(-pow(z, shape)));
    }

    public static Object weibullCdf(double x, double shape, double scale) {
        return shape <= 0 || scale <= 0 ? UNKNOWN : x < 0 ? num(0) : inexact(1 - exp(-pow(x / scale, shape)));
    }

    public static Object weibullQuantile(double p, double shape, double scale) {
        return shape <= 0 || scale <= 0 || p < 0 || p >= 1 ? UNKNOWN
                : inexact(scale * pow(0.0 - log(1 - p), 1 / shape));
    }

    public static Object negbinomPmf(double k, double r, double p) {
        if (r <= 0 || p <= 0 || p > 1) return UNKNOWN;
        if (k < 0) return num(0);
        if (p == 1) throw new GbError("log of a non-positive number", 1003, "stdlib/stats.bas", 4457, 84);
        double kk = floor(k);
        return inexact(exp(logGamma(kk + r) - logGamma(r) - logGamma(kk + 1) + r * log(p) + kk * log(1 - p)));
    }

    public static Object negbinomCdf(double k, double r, double p) {
        if (r <= 0 || p <= 0 || p > 1) return UNKNOWN;
        double kk = floor(k);
        return kk < 0 ? num(0) : p == 1 ? num(1) : inexact(betaI(r, kk + 1, p));
    }

    public static Object negbinomQuantile(double prob, double r, double p) {
        if (r <= 0 || p <= 0 || p > 1 || !openProbability(prob)) return UNKNOWN;
        for (int k = 0; k < 1_000_000; k++) {
            if (betaI(r, k + 1, p) >= prob) return num(k);
        }
        return num(1_000_000);
    }

    /** Seeds the shared statistical resampling stream, like the native seed builtin. */
    public static void seedRandom(GbNumber seed) {
        StatsSemantics.seedRandom(seed);
    }

    // BEGIN GENERATED STATS EXPORTS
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
