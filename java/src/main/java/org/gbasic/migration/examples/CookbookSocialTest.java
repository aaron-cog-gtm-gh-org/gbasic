package org.gbasic.migration.examples;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbArrays;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.stdlib.Stats;

import static org.gbasic.migration.runtime.GbNumber.Operator.ADD;
import static org.gbasic.migration.runtime.GbNumber.Operator.MULTIPLY;
import static org.gbasic.migration.runtime.GbNumber.Operator.SUBTRACT;
import static org.gbasic.migration.runtime.GbNumber.inexact;
import static org.gbasic.migration.runtime.GbNumber.parse;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.gbasic.migration.runtime.GbValues.record;

public final class CookbookSocialTest {
    private CookbookSocialTest() {}

    public static void main(String[] args) {
        var ages = numbers("22 25 29 31 24 27 40 35 28 26");
        var ageMean = mean(ages);
        print("describe mean " + rounded(ageMean, 3) + " sd " + rounded(stdev(ages, ageMean), 3)
                + " median " + format(median(ages)));

        var control = numbers("4.1 3.8 4.4 3.9 4.0 4.2 3.7 4.3");
        var treatment = numbers("4.6 4.9 4.4 5.1 4.8 4.7 5.0 4.5");
        var ttest = Stats.tTest2sample(control, treatment);
        print("ttest t " + rounded(field(ttest, "statistic"), 3) + " p " + rounded(field(ttest, "p_value"), 4)
                + " d " + rounded(Stats.cohensD(control, treatment), 3));

        var groups = List.of(numbers("5 6 4 5"), numbers("7 8 6 7"), numbers("9 10 8 9"));
        var anova = Stats.anovaOneway(groups);
        var eta = Stats.etaSquared(groups);
        print("anova F " + rounded(field(anova, "statistic"), 3) + " p " + rounded(field(anova, "p_value"), 5)
                + " eta2 " + rounded(field(eta, "eta_squared"), 3));
        var spearman = Stats.spearman(numbers("1 2 3 4 5 6 7 8"), numbers("2 1 4 3 6 5 8 9"));
        print("spearman rho " + rounded(field(spearman, "rho"), 3) + " p " + rounded(field(spearman, "p_value"), 4));

        var y = numbers("2.1 3.4 2.8 4.1 3.0 5.2 3.3 4.8 2.5 3.9 4.4 5.5");
        var x = numbers("1.0 2.0 1.5 3.0 2.2 3.5 1.8 3.1 1.2 2.7 2.9 3.8");
        var labels = List.of("A", "A", "A", "A", "B", "B", "B", "B", "C", "C", "C", "C");
        var dummy = field(Stats.dummyCode(labels), "columns");
        var predictors = List.of(x, item(dummy, 0), item(dummy, 1));
        var fit = Stats.ols(y, predictors);
        print("ols b0 " + rounded(item(field(fit, "coefficients"), 0), 3)
                + " bx " + rounded(item(field(fit, "coefficients"), 1), 3)
                + " r2 " + rounded(field(fit, "r_squared"), 3));
        var robust = Stats.olsRobust(y, predictors, "HC3");
        print("ols HC3 se_x " + rounded(item(field(robust, "std_errors"), 1), 4));

        var logistic = Stats.logisticRegression(numbers("0 0 1 0 1 1 0 1 1 1 0 1"), List.of(x));
        var odds = Stats.oddsRatios(logistic, parse("0.95"));
        var effects = Stats.marginalEffects(logistic, List.of(x));
        print("logit OR_x " + rounded(field(item(odds, 1), "odds_ratio"), 3)
                + " AME_x " + rounded(item(field(effects, "effects"), 0), 4)
                + " prsq " + rounded(field(logistic, "pseudo_r2"), 3));
        var ordinal = Stats.ordinalRegression(numbers("0 1 0 1 2 2 1 1 0 2 1 2"), List.of(x));
        print("ordinal b " + rounded(item(field(ordinal, "coefficients"), 0), 3)
                + " prsq " + rounded(field(ordinal, "pseudo_r2"), 3));

        var items = List.of(numbers("4 4 3"), numbers("5 5 4"), numbers("2 1 2"),
                numbers("3 3 4"), numbers("5 4 5"), numbers("1 2 1"));
        print("cronbach " + rounded(field(Stats.cronbachAlpha(items), "alpha"), 3));
        var coded = List.of(numbers("1 2 3 3 2"), numbers("1 2 3 2 2"), numbers("1 2 3 3 1"));
        print("krippendorff " + rounded(field(Stats.krippendorffAlpha(coded, "nominal"), "alpha"), 3));
        var ab = Stats.abTest(record("successes", num(90), "n", num(1000)),
                record("successes", num(120), "n", num(1000)));
        print("abtest lift " + rounded(field(ab, "lift"), 3) + " p " + rounded(field(ab, "p_value"), 4)
                + " sig " + format(field(ab, "significant")));

        var mx = numbers("1.0 2.0 3.0 1.5 2.5 3.5 1.2 2.8 3.2 1.8 2.2 3.8");
        var mm = numbers("2.0 2.6 3.9 2.2 3.1 4.0 1.9 3.6 3.8 2.4 2.9 4.4");
        var my = numbers("2.4 3.1 4.2 2.6 3.6 4.5 2.2 4.0 4.3 2.8 3.3 4.9");
        Stats.seedRandom(num(7));
        var mediation = Stats.mediation(my, mx, mm, num(1000));
        print("mediation indirect " + rounded(field(mediation, "indirect"), 3)
                + " direct " + rounded(field(mediation, "c_direct"), 3));
        var w = numbers("0.5 1.0 1.5 0.8 1.2 1.8 0.6 1.4 1.6 0.9 1.1 1.9");
        var mean = mean(w);
        var sd = stdev(w, mean);
        var slopes = Stats.simpleSlopes(y, x, w, List.of(mean.calculate(SUBTRACT, sd, code -> {}), mean,
                mean.calculate(ADD, sd, code -> {})));
        print("moderation intr_p " + rounded(field(slopes, "interaction_p"), 4)
                + " slope_hi " + rounded(field(item(field(slopes, "slopes"), 2), "slope"), 3));
        print("power2 " + rounded(Stats.powerTtest(parse("0.5"), num(30), parse("0.05"), num(2)), 3)
                + " n_needed " + format(Stats.sampleSizeTtest(parse("0.5"), parse("0.8"), parse("0.05"), num(2))));

        survival();
        metaAnalysis();
        factors();
    }

    private static void survival() {
        var treatedTimes = numbers("6 6 6 6 7 9 10 10 11 13 16 17 19 20 22 23 25 32 32 34 35");
        var treatedEvents = numbers("1 1 1 0 1 0 1 0 0 1 1 0 0 0 1 1 0 0 0 0 0");
        var controlTimes = numbers("1 1 2 2 3 4 4 5 5 8 8 8 8 11 11 12 12 15 17 22 23");
        var controlEvents = numbers("1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1");
        var km = Stats.kaplanMeier(treatedTimes, treatedEvents);
        print("survival median " + format(field(km, "median"))
                + " S(10) " + rounded(Stats.survivalAt(km, num(10)), 4));
        var logrank = Stats.logrank(treatedTimes, treatedEvents, controlTimes, controlEvents);
        print("logrank chi2 " + rounded(field(logrank, "chi_squared"), 2) + " p " + rounded(field(logrank, "p"), 6));
        var groups = concat(Collections.nCopies(treatedTimes.size(), num(1)), Collections.nCopies(controlTimes.size(), num(0)));
        var cox = Stats.coxPh(concat(treatedTimes, controlTimes), concat(treatedEvents, controlEvents), List.of(groups));
        print("cox hr " + rounded(item(field(cox, "hazard_ratios"), 0), 3)
                + " p " + rounded(item(field(cox, "p_values"), 0), 5));
    }

    private static void metaAnalysis() {
        var studies = List.of(record("effect", parse("0.30"), "variance", parse("0.010")),
                record("effect", parse("0.45"), "variance", parse("0.015")),
                record("effect", parse("0.20"), "variance", parse("0.008")),
                record("effect", parse("0.55"), "variance", parse("0.020")),
                record("effect", parse("0.35"), "variance", parse("0.012")));
        var pooled = Stats.metaAnalysis(studies, record("model", "random"));
        print("meta pooled " + rounded(field(pooled, "estimate"), 4) + " I2 " + rounded(field(pooled, "i_squared"), 1)
                + " Q p " + rounded(field(pooled, "q_p"), 4));
    }

    private static void factors() {
        var columns = new ArrayList<List<GbNumber>>();
        var weights = numbers("1 0.9 1.1 1 0.8 1.2");
        int[] noiseMultipliers = {1, 2, 4, 3, 5, 6};
        var noiseScale = parse("0.3");
        for (int j = 0; j < weights.size(); j++) {
            columns.add(new ArrayList<>());
        }
        for (int i = 0; i < 120; i++) {
            var factor1 = num(i * 7 % 11 - 5);
            var factor2 = num(i * 3 % 13 - 6);
            for (int j = 0; j < columns.size(); j++) {
                var factor = j < 3 ? factor1 : factor2;
                var signal = j == 0 || j == 3 ? factor : weights.get(j).calculate(MULTIPLY, factor, code -> {});
                var noise = noiseScale.calculate(MULTIPLY, num(i * noiseMultipliers[j] % 5 - 2), code -> {});
                columns.get(j).add(signal.calculate(ADD, noise, code -> {}));
            }
        }
        var model = Stats.factorAnalysis(columns, record("factors", num(2), "rotate", "varimax"));
        var explained = field(model, "variance_explained");
        var total = number(item(explained, 0)).calculate(ADD, number(item(explained, 1)), code -> {});
        print("factors ok " + format(field(model, "ok")) + " two clean blocks "
                + hasTwoCleanBlocks((List<?>) field(model, "loadings"))
                + " variance explained " + rounded(total, 3));
    }

    static boolean hasTwoCleanBlocks(List<?> loadings) {
        var leads = new ArrayList<Integer>();
        for (Object row : loadings) {
            leads.add(abs(number(item(row, 1))).compare(abs(number(item(row, 0)))) == GbNumber.Order.GREATER ? 1 : 0);
        }
        return leads.get(0).equals(leads.get(1)) && leads.get(1).equals(leads.get(2))
                && leads.get(3).equals(leads.get(4)) && leads.get(4).equals(leads.get(5))
                && !leads.get(0).equals(leads.get(3));
    }

    private static List<GbNumber> numbers(String values) {
        return Arrays.stream(values.split(" ")).map(GbNumber::parse).toList();
    }

    private static List<GbNumber> concat(List<GbNumber> first, List<GbNumber> second) {
        var result = new ArrayList<>(first);
        result.addAll(second);
        return result;
    }

    private static GbNumber mean(List<GbNumber> values) {
        double sum = 0;
        for (GbNumber value : values) {
            sum += value.doubleValue();
        }
        return inexact(sum / values.size());
    }

    private static GbNumber stdev(List<GbNumber> values, GbNumber mean) {
        double sumSquares = 0;
        for (GbNumber value : values) {
            double difference = value.doubleValue() - mean.doubleValue();
            sumSquares += difference * difference;
        }
        return inexact(Math.sqrt(sumSquares / (values.size() - 1)));
    }

    private static GbNumber median(List<GbNumber> values) {
        var sorted = GbArrays.sort(new ArrayList<>(values));
        int middle = sorted.size() / 2;
        if (sorted.size() % 2 == 1) {
            return sorted.get(middle);
        }
        return inexact((sorted.get(middle - 1).doubleValue() + sorted.get(middle).doubleValue()) / 2);
    }

    private static GbNumber number(Object value) {
        return (GbNumber) value;
    }

    private static GbNumber abs(GbNumber value) {
        return value.compare(num(0)) == GbNumber.Order.LESS ? value.negate() : value;
    }

    private static String rounded(Object value, int places) {
        return format(number(value).round(places));
    }

    private static Object field(Object record, String name) {
        return ((Map<?, ?>) record).get(name);
    }

    private static Object item(Object array, int index) {
        return ((List<?>) array).get(index);
    }
}
