package org.gbasic.migration.runtime;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Building gBASIC literals and the number() conversion. */
public final class GbValues {
    private static final double NEGATIVE_NAN = Double.longBitsToDouble(0xfff8000000000000L);

    private GbValues() {}

    /** An ordered record literal: alternating field names and values. */
    public static Map<String, Object> record(Object... namesAndValues) {
        if (namesAndValues.length % 2 != 0) {
            throw new IllegalArgumentException("a record literal takes name/value pairs");
        }
        Map<String, Object> out = new LinkedHashMap<>();
        for (int i = 0; i < namesAndValues.length; i += 2) {
            out.put((String) namesAndValues[i], namesAndValues[i + 1]);
        }
        return out;
    }

    public static List<Object> array(Object... items) {
        return new ArrayList<>(Arrays.asList(items));
    }

    public static GbNumber num(long value) {
        return GbNumber.integer(value);
    }

    /** number(text): decimal text (exact where the source is exact), inf, -inf, nan, -nan. */
    public static GbNumber number(String text) {
        switch (text.strip()) {
            case "inf", "+inf" -> {
                return GbNumber.inexact(Double.POSITIVE_INFINITY);
            }
            case "-inf" -> {
                return GbNumber.inexact(Double.NEGATIVE_INFINITY);
            }
            case "nan", "+nan" -> {
                return GbNumber.inexact(Double.NaN);
            }
            case "-nan" -> {
                return GbNumber.inexact(NEGATIVE_NAN);
            }
            default -> {
                try {
                    return GbNumber.parse(text);
                } catch (NumberFormatException e) {
                    throw new GbError("number conversion failed: invalid numeric string", e);
                }
            }
        }
    }

    /** gBASIC `=` between two numbers (NaN is never equal). */
    public static boolean numEquals(GbNumber a, GbNumber b) {
        return a.compare(b) == GbNumber.Order.EQUAL;
    }
}
