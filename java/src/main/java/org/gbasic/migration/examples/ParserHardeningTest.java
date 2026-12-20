package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;

public final class ParserHardeningTest {
    private ParserHardeningTest() {}

    public static void main(String[] args) {
        if (find("banana", "zz") == NOTHING) {
            GbPrint.print("missing");
        }
        if (find("banana", "na") != NOTHING) {
            GbPrint.print("found");
        }

        String name = "Joe";
        if (ParseTest.caselessNameEquals(name, "joe")) {
            GbPrint.print("caseless");
        }

        GbNumber amount = GbNumber.parse("1.234");
        GbNumber expected = GbNumber.parse("1.23");
        if (ModifierTest.roundedEquals(amount, expected, 2)) {
            GbPrint.print("rounded");
        }

        Object x = find("banana", "na");
        GbPrint.print(x);

        x = split(",", "a,b,c");
        GbPrint.print(x);
    }

    static Object find(String text, String needle) {
        int index = text.indexOf(needle);
        return index < 0 ? NOTHING : GbNumber.integer(text.codePointCount(0, index));
    }

    static String split(String separator, String value) {
        // examples/parser_hardening_test.bas:5-7: the local modifier returns value unchanged.
        return value;
    }
}
