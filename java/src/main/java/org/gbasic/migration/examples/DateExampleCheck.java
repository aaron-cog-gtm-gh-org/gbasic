package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;

final class DateExampleCheck {
    private DateExampleCheck() {}

    static void check(String label, Object got, Object want) {
        String actual = GbPrint.format(got);
        String expected = GbPrint.format(want);
        GbPrint.print(actual.equals(expected)
                ? "ok " + label
                : "MISMATCH " + label + ": got " + actual + " want " + expected);
    }
}
