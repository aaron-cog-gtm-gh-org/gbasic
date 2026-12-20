package org.gbasic.migration.examples;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.stdlib.Stats;

import static org.gbasic.migration.runtime.GbNumber.Operator.ADD;
import static org.gbasic.migration.runtime.GbNumber.Operator.MULTIPLY;
import static org.gbasic.migration.runtime.GbNumber.parse;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.gbasic.migration.runtime.GbValues.record;

public final class CookbookEconTest {
    private CookbookEconTest() {}

    public static void main(String[] args) {
        var prices = decimals("100.0 102.0 101.0 105.0 103.0 108.0 107.0 110.0 106.0 112.0 111.0 115.0");
        var returns = Stats.simpleReturns(prices);
        var logReturns = Stats.logReturns(prices);
        print("returns simple1 " + rounded(item(returns, 0), 4) + " log1 " + rounded(item(logReturns, 0), 4)
                + " cum " + rounded(Stats.cumulativeReturn(returns), 4));
        print("perf sharpe " + rounded(Stats.sharpeRatio(returns, parse("0.0"), num(252)), 3)
                + " sortino " + rounded(Stats.sortinoRatio(returns, parse("0.0"), num(252)), 3));
        var drawdown = Stats.maxDrawdown(prices);
        print("risk maxdd " + rounded(field(drawdown, "max_drawdown"), 4)
                + " var95 " + rounded(Stats.valueAtRisk(returns, parse("0.05"), "historical"), 4)
                + " cvar " + rounded(Stats.cvar(returns, parse("0.25")), 4));

        var asset = decimals("0.02 -0.01 0.03 0.01 -0.02 0.04 0.00 0.02 -0.03 0.05 0.01 0.02");
        var market = decimals("0.01 -0.005 0.02 0.008 -0.01 0.025 0.002 0.012 -0.02 0.03 0.005 0.015");
        var capm = Stats.capm(asset, market, parse("0.001"));
        print("capm alpha " + rounded(field(capm, "alpha"), 5) + " beta " + rounded(field(capm, "beta"), 3)
                + " r2 " + rounded(field(capm, "r_squared"), 3));

        var y = decimals("2.1 3.4 2.8 4.1 3.0 5.2 3.3 4.8 2.5 3.9 4.4 5.5 4.0 5.8 4.6 6.1");
        var x = List.of(decimals("1.0 2.0 1.5 3.0 2.2 3.5 1.8 3.1 1.2 2.7 2.9 3.8 2.4 4.0 3.2 4.3"));
        var fit = Stats.ols(y, x);
        var hac = Stats.neweyWest(y, x, num(2));
        var residuals = field(fit, "residuals");
        print("ols b1 " + rounded(item(field(fit, "coefficients"), 1), 4)
                + " se " + rounded(item(field(fit, "std_errors"), 1), 4)
                + " | HAC se " + rounded(item(field(hac, "std_errors"), 1), 4));
        print("het breusch_pagan p " + rounded(field(Stats.breuschPagan(residuals, x), "p_value"), 4));

        var levels = decimals("10.0 10.5 10.2 10.8 11.0 10.6 11.3 11.1 11.6 11.4 12.0 11.8 12.3 "
                + "12.1 12.6 12.4 13.0 12.7 13.2 13.5 13.1 13.8 13.6 14.1 14.4");
        var levelTest = Stats.adfTest(levels, num(1), "c");
        var differences = Stats.diff(levels, num(1));
        var diffTest = Stats.adfTest(differences, num(1), "c");
        print("adf level p " + rounded(field(levelTest, "p_value"), 3)
                + " -> diff p " + rounded(field(diffTest, "p_value"), 4));
        var acf = Stats.acf(differences, num(3));
        var pacf = Stats.pacf(differences, num(3));
        print("acf lag1 " + rounded(item(acf, 1), 3) + " pacf lag1 " + rounded(item(pacf, 1), 3));
        var arima = Stats.arimaFit(levels, num(1), num(1), num(0));
        var forecast = Stats.arimaForecast(arima, levels, num(3));
        print("arima phi1 " + rounded(item(field(arima, "phi"), 0), 3) + " aic " + rounded(field(arima, "aic"), 2)
                + " fcast1 " + rounded(item(forecast, 0), 3));

        var volatility = decimals("0.012 -0.018 0.025 -0.031 0.028 -0.015 0.009 -0.022 0.033 -0.027 0.019 -0.011 "
                + "0.024 -0.029 0.016 -0.008 0.021 -0.026 0.030 -0.014 0.013 -0.019 0.027 -0.023");
        var arch = Stats.archLm(volatility, num(2));
        var garch = Stats.garchFit(volatility);
        print("arch_lm p " + rounded(field(arch, "p_value"), 4)
                + " garch persistence " + rounded(field(garch, "persistence"), 3));
        var ljungBox = Stats.ljungBox(residuals, num(4));
        print("resid ljung_box p " + rounded(field(ljungBox, "p_value"), 3)
                + " dw " + rounded(Stats.durbinWatson(residuals), 3));

        eventStudy();
        differenceInDifferences();
        instrumentalVariables();
    }

    private static void eventStudy() {
        var market = new ArrayList<GbNumber>();
        var asset = new ArrayList<GbNumber>();
        var marketScale = parse("0.001");
        var beta = parse("1.5");
        for (int i = 0; i < 200; i++) {
            var change = times(marketScale, num(i % 7 - 3));
            market.add(change);
            asset.add(times(beta, change));
        }
        asset.set(150, plus(asset.get(150), parse("0.04")));
        var event = Stats.abnormalReturns(asset, market,
                record("event", num(150), "pre", num(1), "post", num(1), "estimation", num(120)));
        print("event beta " + rounded(field(event, "beta"), 3) + " car " + rounded(field(event, "car"), 4)
                + " window " + format(field(event, "window")));
    }

    private static void differenceInDifferences() {
        var outcomes = decimals("10 11 12 13 20 21 26 27");
        var treatment = decimals("0 0 0 0 1 1 1 1");
        var post = decimals("0 0 1 1 0 0 1 1");
        var did = Stats.did(outcomes, treatment, post, record());
        print("did att " + rounded(field(did, "att"), 4) + " cells " + rounded(field(did, "diff_in_means"), 4)
                + " saturated " + format(field(did, "saturated")));
    }

    private static void instrumentalVariables() {
        var z = new ArrayList<GbNumber>();
        var x = new ArrayList<GbNumber>();
        var y = new ArrayList<GbNumber>();
        var confounderScale = parse("0.1");
        var noiseScale = parse("0.05");
        var slope = parse("1.5");
        for (int i = 0; i < 60; i++) {
            var zi = num(i % 2);
            var w = times(confounderScale, num(i % 7 - 3));
            var xi = plus(plus(plus(num(1), times(num(2), zi)), w), times(noiseScale, num(i % 5 - 2)));
            z.add(zi);
            x.add(xi);
            y.add(plus(plus(num(3), times(slope, xi)), times(num(2), w)));
        }
        var iv = Stats.iv2sls(y, x, z, record());
        var ols = Stats.ols(y, x);
        print("iv est " + rounded(field(iv, "estimate"), 4) + " vs ols " + rounded(item(field(ols, "coefficients"), 1), 4)
                + " firstF " + rounded(field(item(field(iv, "first_stage"), 0), "f_stat"), 1)
                + " weak " + format(field(iv, "weak")));
        print("iv endogeneity p " + rounded(field(field(iv, "wu_hausman"), "p_value"), 4)
                + " overid " + format(field(iv, "overidentified")));
    }

    private static List<GbNumber> decimals(String values) {
        return Arrays.stream(values.split(" ")).map(GbNumber::parse).toList();
    }

    private static GbNumber plus(GbNumber a, GbNumber b) {
        return a.calculate(ADD, b, code -> {});
    }

    private static GbNumber times(GbNumber a, GbNumber b) {
        return a.calculate(MULTIPLY, b, code -> {});
    }

    private static String rounded(Object value, int places) {
        return format(((GbNumber) value).round(places));
    }

    private static Object field(Object record, String name) {
        return ((Map<?, ?>) record).get(name);
    }

    private static Object item(Object array, int index) {
        return ((List<?>) array).get(index);
    }
}
