package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

public final class FunctionTest {
    private FunctionTest() {}

    static GbNumber add(GbNumber a, GbNumber b) {
        return a.calculate(GbNumber.Operator.ADD, b,
                code -> GbPrint.print(System.err, "warning: exact sum is approximate [" + code + "]"));
    }

    static String greet(String name) {
        return "Hello, " + name;
    }

    public static void main(String[] args) {
        GbPrint.print(add(GbNumber.integer(2), GbNumber.integer(3)));
        GbPrint.print(greet("Ada"));
    }
}
