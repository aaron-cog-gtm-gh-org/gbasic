package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

/** Converted from examples/number_string_modifier_test.bas. */
public final class NumberStringModifierTest {
    private NumberStringModifierTest() {}

    public static void main(String[] args) {
        GbNumber age = toNumber("42");
        GbPrint.print(age);

        GbNumber price = toNumber(" 19.95 ");
        GbPrint.print(price);

        GbNumber same = toNumber(GbNumber.integer(7));
        GbPrint.print(same);

        String s = toStringValue(GbNumber.integer(123));
        GbPrint.print(s);

        String b = toStringValue(true);
        GbPrint.print(b);

        String u = toStringValue(GbPrint.Missing.UNKNOWN);
        GbPrint.print(u);

        String n = toStringValue(GbPrint.Missing.NOTHING);
        GbPrint.print("[" + n + "]");
    }

    /** Implements gBASIC {number} assignment modifier coercion (src/eval.c:19904-19959). */
    public static GbNumber toNumber(Object value) {
        if (value instanceof GbNumber number) {
            return number;
        }
        if (!(value instanceof String text)) {
            throw new IllegalArgumentException("number modifier expects a number or numeric string");
        }
        String trimmed = text.strip();
        if (trimmed.isEmpty()) {
            throw new NumberFormatException("number modifier expects a valid number string");
        }
        return GbNumber.parse(trimmed);
    }

    /** Implements gBASIC {string} assignment modifier coercion (src/eval.c:19961-19963). */
    public static String toStringValue(Object value) {
        return GbPrint.format(value);
    }
}
