package org.gbasic.migration.runtime;

import java.io.PrintStream;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.StringJoiner;

public final class GbPrint {
    public enum Missing {
        NOTHING, UNKNOWN;

        @Override
        public String toString() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public record ExactDecimal(BigDecimal value, String display) {
        public ExactDecimal {
            if (value.compareTo(new BigDecimal(display)) != 0) {
                throw new IllegalArgumentException("Decimal display must represent the exact value");
            }
        }
    }

    private GbPrint() {}

    public static void print(Object value) {
        print(System.out, value);
    }

    public static void print(PrintStream out, Object value) {
        byte[] bytes = (format(value) + "\n").getBytes(StandardCharsets.UTF_8);
        out.write(bytes, 0, bytes.length);
    }

    public static String format(Object value) {
        return render(value, false);
    }

    public static String quoteScalar(Object value) {
        if (value instanceof String || value instanceof GbNumber || value instanceof Double || value instanceof BigDecimal || value instanceof ExactDecimal
                || value instanceof Integer || value instanceof Long || value instanceof Boolean
                || value instanceof Missing) {
            return quote(format(value));
        }
        throw new IllegalArgumentException("quote expects a scalar value");
    }

    private static String render(Object value, boolean nested) {
        if (value instanceof String s) {
            return nested ? quote(s) : s;
        }
        if (value instanceof List<?> list) {
            StringJoiner result = new StringJoiner(",", "[", "]");
            for (Object element : list) {
                result.add(render(element, true));
            }
            return result.toString();
        }
        if (value instanceof GbRecord record) {
            StringJoiner result = new StringJoiner(",", "{", "}");
            for (GbRecord.Field field : record.fields()) {
                result.add(quote(field.name()) + ":" + render(field.value(), true));
            }
            return result.toString();
        }
        if (value instanceof Map<?, ?> record) {
            StringJoiner result = new StringJoiner(",", "{", "}");
            record.forEach((key, item) -> result.add(quote((String) key) + ":" + render(item, true)));
            return result.toString();
        }
        if (value instanceof ExactDecimal number) return number.display();
        if (value instanceof BigDecimal number) {
            long digitsBeforePoint = (long) number.precision() - number.scale();
            return digitsBeforePoint > 10_000 || digitsBeforePoint < -10_000
                    ? number.toString() : formatBigDecimal(number);
        }
        if (value instanceof Double number) {
            return formatDouble(number);
        }
        if (value instanceof GbNumber || value instanceof Money || value instanceof GbDateTime
                || value instanceof GbDuration || value instanceof Integer || value instanceof Long
                || value instanceof Boolean || value instanceof Missing || value instanceof GbFunction) {
            return value.toString();
        }
        throw new IllegalArgumentException("Not a supported gBASIC display value");
    }

    public static String quote(String text) {
        StringBuilder result = new StringBuilder().append('"');
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            switch (ch) {
                case '"' -> result.append("\\\"");
                case '\\' -> result.append("\\\\");
                case '\n' -> result.append("\\n");
                case '\r' -> result.append("\\r");
                case '\t' -> result.append("\\t");
                default -> {
                    if (ch < 0x20) {
                        result.append(String.format(Locale.ROOT, "\\u%04x", (int) ch));
                    } else {
                        result.append(ch);
                    }
                }
            }
        }
        return result.append('"').toString();
    }

    public static String formatDouble(double value) {
        if (!Double.isFinite(value)) {
            String sign = Double.doubleToRawLongBits(value) < 0 ? "-" : "";
            return sign + (Double.isNaN(value) ? "nan" : "inf");
        }
        if (value == 0.0) {
            return Double.doubleToRawLongBits(value) < 0 ? "-0" : "0";
        }
        if (Math.abs(value) < 0x1.0p53 && value == Math.rint(value)) {
            return Long.toString((long) value);
        }
        BigDecimal exact = new BigDecimal(value);
        for (int digits = 1; digits <= 17; digits++) {
            BigDecimal rounded = exact.round(new MathContext(digits, RoundingMode.HALF_EVEN)).stripTrailingZeros();
            if (rounded.doubleValue() == value) {
                int exponent = rounded.precision() - rounded.scale() - 1;
                if (exponent < -4 || exponent >= digits) {
                    return rounded.movePointLeft(exponent).toPlainString()
                            + String.format(Locale.ROOT, "e%+03d", exponent);
                }
                return rounded.toPlainString();
            }
        }
        throw new AssertionError("17 significant digits must round-trip binary64");
    }

    public static String formatBigDecimal(BigDecimal value) {
        if (value.compareTo(BigDecimal.ZERO) == 0) {
            return "0";
        }
        BigDecimal stripped = value.stripTrailingZeros();
        if (stripped.scale() < 0) {
            stripped = stripped.setScale(0);
        }
        return stripped.toPlainString();
    }
}
