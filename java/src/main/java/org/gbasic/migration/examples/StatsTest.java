package org.gbasic.migration.examples;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import org.gbasic.migration.runtime.GbNumber;

import static org.gbasic.migration.runtime.GbNumber.Operator.SUBTRACT;
import static org.gbasic.migration.runtime.GbNumber.inexact;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class StatsTest {
    private StatsTest() {}

    public static void main(String[] args) {
        GbNumber[] xs = integers(2, 4, 4, 4, 5, 5, 7, 9);
        double average = mean(xs);
        Moments moments = moments(xs);
        line("mean", average);
        line("pvariance", moments.variance(false));
        line("pstdev", Math.sqrt(moments.variance(false)));
        line("variance", round(inexact(moments.variance(true)), 6));
        line("stdev", round(inexact(Math.sqrt(moments.variance(true))), 6));
        line("skewness", moments.skewness());
        line("kurtosis", moments.kurtosis());

        line("sqrt", Math.sqrt(144));
        GbNumber difference = GbNumber.integer(0).calculate(SUBTRACT, GbNumber.parse("3.5"), StatsTest::warn);
        line("abs", GbNumber.parse(difference.exactValue().abs().toPlainString()));
        line("exp0", Math.exp(0));
        line("log", round(inexact(Math.log(Math.exp(1))), 6));
        line("log10", Math.log10(1000));
        line("floor", wholeDecimal("2.7", RoundingMode.FLOOR));
        line("ceil", wholeDecimal("2.1", RoundingMode.CEILING));
        line("pow", Math.pow(2, 10));
        line("sign", GbNumber.integer(0).calculate(SUBTRACT, GbNumber.integer(42), StatsTest::warn).exactValue().signum());

        GbNumber[] ys = integers(1, 3, 5, 4, 6, 5, 8, 9);
        double[] sorted = Arrays.stream(xs).mapToDouble(GbNumber::doubleValue).sorted().toArray();
        line("range", sorted[sorted.length - 1] - sorted[0]);
        line("iqr", interpolate(sorted, 0.75) - interpolate(sorted, 0.25));
        line("q25", quantile(xs, 0.25));
        line("median_q", quantile(xs, 0.5));
        line("q75", quantile(xs, 0.75));
        line("p90", quantile(xs, 90 / 100.0));
        Pairs pairs = pairs(xs, ys);
        line("covariance", round(inexact(pairs.covariance()), 6));
        line("correlation", round(inexact(pairs.correlation()), 6));
    }

    private static void line(String name, Object value) {
        print(name + " " + format(value));
    }

    private static void warn(int code) {
        System.err.println("warning " + code + ": exactness");
    }

    static GbNumber[] integers(long... values) {
        return Arrays.stream(values).mapToObj(GbNumber::integer).toArray(GbNumber[]::new);
    }

    private static long wholeDecimal(String text, RoundingMode rounding) {
        return GbNumber.parse(text).exactValue().setScale(0, rounding).longValueExact();
    }

    static GbNumber round(GbNumber value, int places) {
        if (value.kind() == GbNumber.Kind.INTEGER) {
            return value;
        }
        if (value.kind() == GbNumber.Kind.DECIMAL) {
            BigDecimal exact = value.exactValue();
            int scale = Math.max(0, places);
            return scale >= exact.scale() ? value
                    : GbNumber.parse(exact.setScale(scale, RoundingMode.HALF_UP).toPlainString());
        }
        double factor = 1;
        for (int i = 0; i < places; i++) {
            factor *= 10;
        }
        double scaled = value.doubleValue() * factor;
        long rounded = (long) (scaled < 0 ? scaled - 0.5 : scaled + 0.5);
        if (places <= 0 && Math.abs(scaled) <= 0x1.0p53) {
            return GbNumber.integer(rounded);
        }
        return inexact(rounded / factor);
    }

    static double mean(GbNumber[] values) {
        if (values.length == 0) {
            throw new IllegalArgumentException("mean expects a non-empty array");
        }
        double total = 0;
        for (GbNumber value : values) {
            total += value.doubleValue();
        }
        return total / values.length;
    }

    record Moments(int count, double s2, double s3, double s4) {
        double variance(boolean sample) {
            if (sample && count < 2) {
                throw new IllegalArgumentException("sample variance expects at least two values");
            }
            return s2 / (sample ? count - 1 : count);
        }

        double skewness() {
            double population = nonzeroVariance("skewness");
            return (s3 / count) / Math.pow(population, 1.5);
        }

        double kurtosis() {
            double population = nonzeroVariance("kurtosis");
            return (s4 / count) / (population * population) - 3;
        }

        private double nonzeroVariance(String name) {
            double population = variance(false);
            if (population == 0) {
                throw new IllegalArgumentException(name + " is undefined for zero-variance data");
            }
            return population;
        }
    }

    static Moments moments(GbNumber[] values) {
        double mean = mean(values);
        double s2 = 0;
        double s3 = 0;
        double s4 = 0;
        for (GbNumber value : values) {
            double d = value.doubleValue() - mean;
            double squared = d * d;
            s2 += squared;
            s3 += squared * d;
            s4 += squared * squared;
        }
        return new Moments(values.length, s2, s3, s4);
    }

    static GbNumber quantile(GbNumber[] values, double cut) {
        if (values.length == 0 || !(cut >= 0 && cut <= 1)) {
            throw new IllegalArgumentException("quantile expects data and a cut point from 0 to 1");
        }
        GbNumber[] sorted = values.clone();
        Arrays.sort(sorted, (a, b) -> switch (a.compare(b)) {
            case LESS -> -1;
            case GREATER -> 1;
            case EQUAL, UNORDERED -> 0;
        });
        double h = (sorted.length - 1) * cut;
        int i = (int) Math.floor(h);
        if (i == sorted.length - 1 || h == i) {
            return sorted[i];
        }
        double lo = sorted[i].doubleValue();
        double hi = sorted[i + 1].doubleValue();
        return inexact(lo + (h - i) * (hi - lo));
    }

    private static double interpolate(double[] sorted, double cut) {
        double h = (sorted.length - 1) * cut;
        int i = (int) Math.floor(h);
        if (i == sorted.length - 1) {
            return sorted[i];
        }
        return sorted[i] + (h - i) * (sorted[i + 1] - sorted[i]);
    }

    record Pairs(int count, double sxy, double sxx, double syy) {
        double covariance() {
            return sxy / (count - 1);
        }

        double correlation() {
            if (sxx == 0 || syy == 0) {
                throw new IllegalArgumentException("correlation is undefined for zero-variance data");
            }
            return sxy / (Math.sqrt(sxx) * Math.sqrt(syy));
        }
    }

    static Pairs pairs(GbNumber[] xs, GbNumber[] ys) {
        if (xs.length != ys.length || xs.length < 2) {
            throw new IllegalArgumentException("paired statistics expect equal-length arrays of at least two values");
        }
        double mx = mean(xs);
        double my = mean(ys);
        double sxy = 0;
        double sxx = 0;
        double syy = 0;
        for (int i = 0; i < xs.length; i++) {
            double dx = xs[i].doubleValue() - mx;
            double dy = ys[i].doubleValue() - my;
            sxy += dx * dy;
            sxx += dx * dx;
            syy += dy * dy;
        }
        return new Pairs(xs.length, sxy, sxx, syy);
    }
}
