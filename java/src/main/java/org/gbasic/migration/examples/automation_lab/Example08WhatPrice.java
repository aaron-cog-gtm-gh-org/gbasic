package org.gbasic.migration.examples.automation_lab;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbWarnings;
import org.gbasic.migration.stdlib.Decision;
import org.gbasic.migration.stdlib.Fake;
import org.gbasic.migration.stdlib.Stats;

import static org.gbasic.migration.examples.automation_lab.Example07HowMuchEvidence.*;
import static org.gbasic.migration.runtime.GbNumber.Operator.ADD;
import static org.gbasic.migration.runtime.GbNumber.Operator.MULTIPLY;
import static org.gbasic.migration.runtime.GbNumber.Operator.SUBTRACT;
import static org.gbasic.migration.runtime.GbNumber.Order.EQUAL;
import static org.gbasic.migration.runtime.GbNumber.Order.GREATER;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.gbasic.migration.runtime.GbValues.record;

public final class Example08WhatPrice {
    private static final String SOURCE = "examples/automation_lab/08_what_price.bas";

    private Example08WhatPrice() {}

    private record Market(List<GbNumber> logPrices, List<GbNumber> logQuantities) {}

    public static void main(String[] args) {
        GbWarnings.inNewRun(Example08WhatPrice::run);
    }

    private static void run() {
        print("A product costing 10.00 to make, and a year of weekly prices and");
        print("volumes. What price maximises profit?");
        print("");
        print("For constant-elasticity demand the answer is  p* = cost * b/(1+b),");
        print("which exists only while the elasticity b is below -1. At -1 revenue");
        print("is flat in price and profit rises without bound; above it, the model");
        print("has no maximum at all.");
        print("");
        study("CASE A: clearly elastic", dec("-2.5"));
        study("CASE B: elastic, but close to the edge", dec("-1.25"));
        study("CASE C: barely elastic", dec("-1.15"));
        print("  THE SHAPE OF THE ANSWER IS THE FINDING. In case A the price is");
        print("  known about as well as the elasticity is. In case B the SAME");
        print("  quality of estimate -- an interval a shade over 1.5x wide -- gives");
        print("  a price anywhere from 27.6 to 373, because the model divides by");
        print("  (1 + b) and b is near -1. In case C there is no answer at all, and");
        print("  a point estimate would have named one anyway.");
    }

    private static void study(String label, GbNumber trueElasticity) {
        print(label);
        var result = estimate(trueElasticity);
        print("  elasticity  " + f2(field(result, "parameter", "estimate")) + "   95% interval "
                + f2(field(result, "parameter", "low")) + " to " + f2(field(result, "parameter", "high")));
        if (flag(result, "defined")) {
            print("  price       " + f2(result.get("recommended")) + "   from the interval "
                    + f2(result.get("low")) + " to " + f2(result.get("high")));
            print("  the elasticity interval is " + f2(result.get("parameter_spread"))
                    + "x wide and the price interval " + f2(result.get("quantity_spread")) + "x");
            print("  amplification " + f2(result.get("amplification")) + "   (1 would be proportional)");
        } else {
            print("  REFUSED");
            print("    " + result.get("why"));
        }
        print("");
    }

    static Map<String, Object> estimate(GbNumber trueElasticity) {
        var market = observeMarket(trueElasticity);
        var regression = Stats.ols(market.logQuantities(), List.of(market.logPrices()));
        var b = number(((List<?>) field(regression, "coefficients")).get(1));
        var critical = number(Stats.tQuantile(dec("0.975"), num(market.logQuantities().size() - 2)));
        var se = number(((List<?>) field(regression, "std_errors")).get(1));
        var radius = arithmetic(MULTIPLY, critical, se, SOURCE, 49, 48);
        return Decision.quantity(record("parameter", record("estimate", b,
                        "low", arithmetic(SUBTRACT, b, radius, SOURCE, 49, 41),
                        "high", arithmetic(ADD, b, radius, SOURCE, 49, 59)),
                "map", (Function<GbNumber, Object>) Example08WhatPrice::priceStar,
                "model", "constant-elasticity profit maximum, p* = cost*b/(1+b)"));
    }

    static Object priceStar(GbNumber b) {
        var order = b.compare(num(-1));
        if (order == EQUAL || order == GREATER) return UNKNOWN;
        return arithmetic(MULTIPLY, dec("10.0"), b, SOURCE, 77, 15)
                .divide(arithmetic(ADD, num(1), b, SOURCE, 77, 24));
    }

    private static Market observeMarket(GbNumber elasticity) {
        List<GbNumber> logPrices = new ArrayList<>(), logQuantities = new ArrayList<>();
        for (int w = 1; w <= 52; w++) {
            double p = 18 + Fake.between(31, w * 3L, 0, 1400) / 100.0;
            double shock = (Fake.between(97, w * 5L, 0, 600) - 300) / 1000.0;
            double logPrice = Math.log(p);
            double q = 40000 * Math.exp(elasticity.doubleValue() * logPrice) * Math.exp(shock);
            logPrices.add(GbNumber.inexact(logPrice));
            logQuantities.add(GbNumber.inexact(Math.log(q)));
        }
        return new Market(logPrices, logQuantities);
    }

    private static String f2(Object value) {
        return value == UNKNOWN ? "none" : rounded(value, 2);
    }
}
