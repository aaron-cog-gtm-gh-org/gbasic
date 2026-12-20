package org.gbasic.migration.examples;

import java.util.List;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

/** Converted from examples/print_parens_test.gbas. */
public final class PrintParensTest {
    private PrintParensTest() {}

    public static void main(String[] args) {
        GbPrint.print("Hello");

        GbNumber x = GbNumber.integer(7);
        GbPrint.print(x);

        GbPrint.print(GbNumber.integer(1).calculate(
                GbNumber.Operator.ADD, GbNumber.integer(2), code -> {}));

        List<GbNumber> scores = List.of(
                GbNumber.integer(88),
                GbNumber.integer(91),
                GbNumber.integer(91),
                GbNumber.integer(74),
                GbNumber.integer(100));
        GbPrint.print(mean(scores));

        GbPrint.print("statement style");
        GbPrint.print(x);
    }

    /** Implements gBASIC numeric mean(array) builtin (src/eval.c:47769-47775). */
    public static GbNumber mean(List<GbNumber> values) {
        if (values == null || values.isEmpty()) {
            throw new IllegalArgumentException("mean expects a non-empty array");
        }
        double sum = 0.0;
        for (GbNumber v : values) {
            sum += v.doubleValue();
        }
        return GbNumber.inexact(sum / values.size());
    }
}
