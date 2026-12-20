package org.gbasic.migration.examples;

import java.util.Locale;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

public final class ModifierTest {
    private ModifierTest() {}

    public static void main(String[] args) {
        String name = "Joe Barnes";
        if (caselessEquals(name, "joe barnes")) {
            GbPrint.print("match");
        }

        GbNumber a = GbNumber.parse("1.234");
        GbNumber b = GbNumber.parse("1.234");
        if (roundedEquals(a, b, 2)) {
            GbPrint.print("rounded match");
        }
        if (roundedToEquals(a, b, 2)) {
            GbPrint.print("rounded multi-word match");
        }
        int places = 2;
        if (roundedEquals(a, b, places)) {
            GbPrint.print("rounded expression match");
        }
    }

    static boolean caselessEquals(String left, String right) {
        return left.toLowerCase(Locale.ROOT).equals(right.toLowerCase(Locale.ROOT));
    }

    static boolean roundedEquals(GbNumber left, GbNumber right, int places) {
        return left.roundExact(places).compare(right.roundExact(places)) == GbNumber.Order.EQUAL;
    }

    static boolean roundedToEquals(GbNumber left, GbNumber right, int places) {
        return roundedEquals(left, right, places);
    }
}
