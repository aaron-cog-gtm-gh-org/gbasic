package org.gbasic.migration.examples;

import java.util.Locale;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

public final class BuiltinTest {
    private BuiltinTest() {}

    public static void main(String[] args) {
        GbNumber[] scores = {GbNumber.integer(1), GbNumber.integer(2), GbNumber.integer(3)};
        GbPrint.print(scores.length);
        GbPrint.print(StatsTest.mean(scores));
        GbPrint.print("ada".toUpperCase(Locale.ROOT));
        GbPrint.print(StatsTest.round(GbNumber.parse("1.235"), 2));
    }
}
