package org.gbasic.migration.examples;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbFunction;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

public final class FirstClassFunctionTest {
    static final GbFunction GREET = new GbFunction(new GbFunction.Name("greet", null), 1,
            call -> "hello, " + GbPrint.format(call.argument(0)));
    static final GbFunction DOUBLE = new GbFunction(new GbFunction.Name("double", null), 1,
            call -> ((GbNumber) call.argument(0)).calculate(GbNumber.Operator.MULTIPLY, GbNumber.integer(2),
                    code -> GbPrint.print(System.err, "warning: exact product is approximate [" + code + "]")));

    private FirstClassFunctionTest() {}

    static Object applyTwice(GbFunction f, Object x) {
        return f.invoke(f.invoke(x));
    }

    static List<GbFunction> functionArray() {
        return List.of(GREET, DOUBLE);
    }

    static Map<String, GbFunction> functionRecord() {
        return Map.of("fn", DOUBLE);
    }

    public static void main(String[] args) {
        GbFunction g = GREET;
        GbPrint.print(g.type());
        GbPrint.print(g.invoke("world"));

        GbFunction d = DOUBLE;
        GbPrint.print(d.invoke(GbNumber.integer(21)));

        GbPrint.print(g.equals(GREET));
        GbPrint.print(g.equals(DOUBLE));
        GbPrint.print(!g.equals(DOUBLE));
        GbPrint.print(g);
        GbPrint.print(GbPrint.format(DOUBLE));
        GbPrint.print(applyTwice(DOUBLE, GbNumber.integer(5)));

        List<GbFunction> arr = functionArray();
        GbPrint.print(arr.get(0).type());
        Map<String, GbFunction> rec = functionRecord();
        GbPrint.print(rec.get("fn"));
    }
}
