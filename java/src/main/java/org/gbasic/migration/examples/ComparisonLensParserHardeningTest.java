package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbStrings;

import java.io.PrintStream;
import java.util.Locale;

public final class ComparisonLensParserHardeningTest {
    private ComparisonLensParserHardeningTest() {}

    public static void main(String[] args) {
        run(System.out, "Bob", "18");
    }

    static void run(PrintStream out, String name, String ageText) {
        GbNumber age = GbNumber.parse(ageText);
        GbNumber minimumAge = GbNumber.integer(18);

        if (atLeast(GbNumber.parse(ageText), minimumAge)) {
            GbPrint.print(out, "number call");
        }
        if (GbStrings.codepointLength(name) > 0) {
            GbPrint.print(out, "len call");
        }
        if (ComparisonLensTest.caseless(name, "bob")) {
            GbPrint.print(out, "brace lens");
        }
        if (name.toLowerCase(Locale.ROOT).equals("bob".toLowerCase(Locale.ROOT))) {
            GbPrint.print(out, "old comparison modifier");
        }
        if (atLeast(age, minimumAge)) {
            GbPrint.print(out, "assignment modifier");
        }
    }

    private static boolean atLeast(GbNumber left, GbNumber right) {
        GbNumber.Order order = left.compare(right);
        return order == GbNumber.Order.EQUAL || order == GbNumber.Order.GREATER;
    }
}
