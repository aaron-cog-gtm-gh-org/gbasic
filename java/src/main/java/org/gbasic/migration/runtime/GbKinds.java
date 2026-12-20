package org.gbasic.migration.runtime;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class GbKinds {
    public enum Kind {
        NUMBER, STRING, BOOLEAN, ARRAY, RECORD, NOTHING, UNKNOWN, MONEY, DATETIME, DURATION;

        public String label() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private GbKinds() {}

    public static Kind kindOf(Object value) {
        if (value instanceof GbNumber) return Kind.NUMBER;
        if (value instanceof String) return Kind.STRING;
        if (value instanceof Boolean) return Kind.BOOLEAN;
        if (value instanceof List<?>) return Kind.ARRAY;
        if (value instanceof Map<?, ?>) return Kind.RECORD;
        if (value == NOTHING) return Kind.NOTHING;
        if (value == UNKNOWN) return Kind.UNKNOWN;
        if (value instanceof Money) return Kind.MONEY;
        if (value instanceof GbDateTime) return Kind.DATETIME;
        if (value instanceof GbDuration) return Kind.DURATION;
        throw new IllegalArgumentException("Unsupported gBASIC value");
    }

    public static boolean is(Object value, Kind kind) {
        return kindOf(value) == kind;
    }

    public static String type(Object value) {
        return kindOf(value).label();
    }

    public static Object equalsMissing(Object value, GbPrint.Missing missing) {
        if (value == UNKNOWN || missing == UNKNOWN) {
            return UNKNOWN;
        }
        return value == missing;
    }

    public static Object notEqualsMissing(Object value, GbPrint.Missing missing) {
        Object result = equalsMissing(value, missing);
        return result instanceof Boolean equal ? !equal : result;
    }
}
