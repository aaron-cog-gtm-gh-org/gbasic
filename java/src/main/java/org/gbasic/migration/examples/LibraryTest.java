package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

public final class LibraryTest {
    private LibraryTest() {}

    public static GbNumber add(GbNumber a, GbNumber b) {
        return a.calculate(GbNumber.Operator.ADD, b,
                code -> GbPrint.print(System.err, "warning: exact sum is approximate [" + code + "]"));
    }

    public static void main(String[] args) {}
}
