package org.gbasic.migration.examples.libs;

import java.util.function.IntConsumer;

import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbStrings;
import org.gbasic.migration.runtime.Money;

public final class Tools {
    private static final GbNumber TWO = GbNumber.integer(2);

    private Tools() {}

    public static Object doubleValue(Object... arguments) {
        return doubleWithWarnings(code -> System.err.println("warning " + code
                + " at examples/libs/tools.bas:3: this product of two exact numbers does not fit"
                + " a whole number the runtime can hold, so the answer is approximate from here on"), arguments);
    }

    public static Object doubleWithWarnings(IntConsumer warnings, Object... arguments) {
        GbRuntimeException.requireArity("double", 1, arguments.length);
        Object value = arguments[0];
        if (value instanceof GbNumber number) {
            return number.calculate(GbNumber.Operator.MULTIPLY, TWO, warnings);
        }
        if (value instanceof Money money) {
            try {
                return money.multiply(TWO);
            } catch (ArithmeticException error) {
                throw new GbRuntimeException(1003, error.getMessage());
            }
        }
        if (value instanceof GbDuration duration) {
            return twice(duration);
        }
        if (value == GbPrint.Missing.UNKNOWN) {
            throw new GbRuntimeException(1003, "unknown cannot be used in arithmetic");
        }
        String kind = value instanceof String ? "string" : value == GbPrint.Missing.NOTHING ? "nothing"
                : value instanceof Boolean ? "boolean" : value instanceof java.util.List<?> ? "array"
                : value instanceof java.util.Map<?, ?> ? "record" : "value";
        throw new GbRuntimeException(1003, "arithmetic operator '*' expected number but got " + kind);
    }

    private static GbDuration twice(GbDuration value) {
        long months = 2L * (12L * value.years() + value.months());
        long seconds = 2L * (604800L * value.weeks() + 86400L * value.days()
                + 3600L * value.hours() + 60L * value.minutes() + value.seconds());
        return new GbDuration((int) (months / 12), (int) (months % 12), 0,
                (int) (seconds / 86400), (int) (seconds % 86400 / 3600),
                (int) (seconds % 3600 / 60), (int) (seconds % 60));
    }

    public static String loud(Object value) {
        return GbStrings.upper(value);
    }

    public static byte[] loudUtf8(byte[] value) {
        return GbStrings.upperUtf8(value);
    }
}
