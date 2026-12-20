package org.gbasic.migration.runtime;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;

public final class GbArrays {
    private GbArrays() {}

    // For nested writes, copy each container on the modified path before editing it.
    public static <T> List<T> copy(List<T> values) {
        return new ArrayList<>(values);
    }

    public static <T> List<T> append(List<T> target, T value) {
        return insert(target, target.size(), value);
    }

    public static <T> List<T> prepend(List<T> target, T value) {
        return insert(target, 0, value);
    }

    public static <T> List<T> insert(List<T> target, int index, T value) {
        target.add(index, value);
        return target;
    }

    public static <T> List<T> remove(List<T> target, int index) {
        target.remove(index);
        return target;
    }

    public static <T> T takeFirst(List<T> target) {
        return take(target, false);
    }

    public static <T> T takeLast(List<T> target) {
        return take(target, true);
    }

    private static <T> T take(List<T> target, boolean last) {
        if (target.isEmpty()) {
            throw new IllegalArgumentException((last ? "take_last" : "take_first") + " expects a non-empty array");
        }
        return target.remove(last ? target.size() - 1 : 0);
    }

    public static <T> List<T> reverse(List<T> target) {
        Collections.reverse(target);
        return target;
    }

    /** Stable scalar order for the number, text, boolean and absence values in these examples. */
    public static <T> List<T> sort(List<T> target) {
        Class<?> ordinaryKind = null;
        for (T value : target) {
            if (value instanceof GbPrint.Missing) {
                continue;
            }
            if (!(value instanceof GbNumber || value instanceof String || value instanceof Boolean)
                    || (ordinaryKind != null && ordinaryKind != value.getClass())) {
                throw new IllegalArgumentException("sort requires ordinary values of one supported scalar type");
            }
            ordinaryKind = value.getClass();
        }
        target.sort(GbArrays::compareScalars);
        return target;
    }

    private static int compareScalars(Object left, Object right) {
        boolean leftAbsent = left instanceof GbPrint.Missing;
        boolean rightAbsent = right instanceof GbPrint.Missing;
        if (leftAbsent || rightAbsent) {
            return Boolean.compare(leftAbsent, rightAbsent);
        }
        if (left instanceof GbNumber number) {
            return switch (number.compare((GbNumber) right)) {
                case LESS -> -1;
                case EQUAL, UNORDERED -> 0;
                case GREATER -> 1;
            };
        }
        if (left instanceof String text) {
            return Arrays.compareUnsigned(text.getBytes(StandardCharsets.UTF_8),
                    ((String) right).getBytes(StandardCharsets.UTF_8));
        }
        return Boolean.compare((Boolean) left, (Boolean) right);
    }

    public static <T> List<T> unique(List<T> target) {
        List<T> kept = new ArrayList<>();
        for (T value : target) {
            if (kept.stream().noneMatch(previous -> structurallyEqual(previous, value))) {
                kept.add(value);
            }
        }
        target.clear();
        target.addAll(kept);
        return target;
    }

    public static boolean structurallyEqual(Object left, Object right) {
        if (left instanceof GbNumber a && right instanceof GbNumber b) {
            return a.compare(b) == GbNumber.Order.EQUAL;
        }
        if (left instanceof List<?> a && right instanceof List<?> b) {
            if (a.size() != b.size()) {
                return false;
            }
            for (int i = 0; i < a.size(); i++) {
                if (!structurallyEqual(a.get(i), b.get(i))) {
                    return false;
                }
            }
            return true;
        }
        if (left instanceof Map<?, ?> a && right instanceof Map<?, ?> b) {
            return a.keySet().equals(b.keySet())
                    && a.entrySet().stream().allMatch(e -> structurallyEqual(e.getValue(), b.get(e.getKey())));
        }
        return Objects.equals(left, right);
    }

    public static String join(List<?> values, String delimiter) {
        StringJoiner join = new StringJoiner(delimiter);
        values.forEach(value -> join.add(GbPrint.format(value)));
        return join.toString();
    }
}
