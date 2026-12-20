package org.gbasic.migration.examples;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.gbasic.migration.runtime.GbFunction;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.stdlib.Stats;

import static org.gbasic.migration.runtime.GbNumber.Operator.ADD;
import static org.gbasic.migration.runtime.GbNumber.Operator.MULTIPLY;
import static org.gbasic.migration.runtime.GbNumber.Operator.SUBTRACT;
import static org.gbasic.migration.runtime.GbNumber.inexact;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.gbasic.migration.runtime.GbValues.number;
import static org.gbasic.migration.runtime.GbValues.record;

public final class StatsOptimizeTest {
    private static final String SOURCE = "examples/stats_optimize_test.bas";
    private static final GbFunction ROSENBROCK = new GbFunction(new GbFunction.Name("rosenbrock", null),
            2, call -> rosenbrock((List<?>) call.argument(0)));
    private static final GbFunction EXP_MODEL = new GbFunction(new GbFunction.Name("expmodel", null),
            2, call -> exponential((GbNumber) call.argument(0), (List<?>) call.argument(1)));
    private static final GbFunction LOG_MODEL = new GbFunction(new GbFunction.Name("logmodel", null),
            2, call -> logistic((GbNumber) call.argument(0), (List<?>) call.argument(1)));

    private StatsOptimizeTest() {}

    public static void main(String[] args) {
        var minimum = (Map<?, ?>) Stats.optimize(ROSENBROCK, List.of(number("-1.2"), number("1.0")),
                record("max_iter", num(2000)), UNKNOWN);
        var params = (List<?>) minimum.get("params");
        print("rosen p " + rounded(params.get(0), 4) + " " + rounded(params.get(1), 4)
                + " conv " + format(minimum.get("converged")));

        var xs = IntStream.rangeClosed(0, 9).mapToObj(GbNumber::integer).toList();
        var decay = List.of(number("2.5"), number("0.4"), number("0.5"));
        var ys = xs.stream().map(x -> exponential(x, decay)).toList();
        var ones = List.of(number("1.0"), number("1.0"), number("1.0"));
        printFit("expfit", (Map<?, ?>) Stats.curveFit(EXP_MODEL, xs, ys, ones));

        var xs2 = IntStream.rangeClosed(0, 10).mapToObj(GbNumber::integer).toList();
        var growth = List.of(num(10), num(1), num(5));
        var ys2 = xs2.stream().map(x -> logistic(x, growth)).toList();
        printFit("logfit", (Map<?, ?>) Stats.curveFit(LOG_MODEL, xs2, ys2,
                List.of(number("8.0"), number("0.5"), number("4.0"))));

        print("guard_opt " + format(Stats.optimize(ROSENBROCK, List.of(), UNKNOWN, UNKNOWN)));
        print("guard_fit " + format(Stats.curveFit(EXP_MODEL, List.of(num(1), num(2)), List.of(num(1)),
                List.of(num(1), num(1), num(1)))));
    }

    private static GbNumber rosenbrock(List<?> p) {
        var x = (GbNumber) p.get(0);
        var a = calculate(SUBTRACT, num(1), x, 10, 11);
        var b = calculate(SUBTRACT, (GbNumber) p.get(1), calculate(MULTIPLY, x, x, 11, 21), 11, 14);
        var aSquared = calculate(MULTIPLY, a, a, 12, 14);
        var weightedBSquared = calculate(MULTIPLY, calculate(MULTIPLY, num(100), b, 12, 24), b, 12, 28);
        return calculate(ADD, aSquared, weightedBSquared, 12, 18);
    }

    private static GbNumber exponential(GbNumber x, List<?> p) {
        var bx = calculate(MULTIPLY, (GbNumber) p.get(1), x, 17, 32);
        var decay = inexact(Math.exp(calculate(SUBTRACT, num(0), bx, 17, 25).doubleValue()));
        return calculate(ADD, calculate(MULTIPLY, (GbNumber) p.get(0), decay, 17, 17),
                (GbNumber) p.get(2), 17, 37);
    }

    private static GbNumber logistic(GbNumber x, List<?> p) {
        var offset = calculate(SUBTRACT, x, (GbNumber) p.get(2), 22, 42);
        var scaled = calculate(MULTIPLY, (GbNumber) p.get(1), offset, 22, 37);
        var growth = inexact(Math.exp(calculate(SUBTRACT, num(0), scaled, 22, 30).doubleValue()));
        return ((GbNumber) p.get(0)).divide(calculate(ADD, num(1), growth, 22, 22));
    }

    private static GbNumber calculate(GbNumber.Operator op, GbNumber left, GbNumber right, int line, int column) {
        return left.calculate(op, right, code -> {
            String operation = switch (op) {
                case ADD -> "sum";
                case SUBTRACT -> "difference";
                case MULTIPLY -> "product";
            };
            String kind = left.kind() == GbNumber.Kind.INTEGER && right.kind() == GbNumber.Kind.INTEGER
                    ? "integers" : "numbers";
            System.err.printf("warning: this %s of two exact %s does not fit a whole number the runtime can hold, "
                    + "so the answer is approximate from here on at %s:%d:%d [%d]%n",
                    operation, kind, SOURCE, line, column, code);
        });
    }

    private static void printFit(String label, Map<?, ?> fit) {
        var params = (List<?>) fit.get("params");
        print(label + " p " + rounded(params.get(0), 4) + " " + rounded(params.get(1), 4)
                + " " + rounded(params.get(2), 4) + " r2 " + rounded(fit.get("r_squared"), 6));
    }

    private static String rounded(Object value, int places) {
        return format(((GbNumber) value).round(places));
    }
}
