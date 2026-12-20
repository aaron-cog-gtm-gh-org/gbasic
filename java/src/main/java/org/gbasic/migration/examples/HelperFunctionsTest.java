package org.gbasic.migration.examples;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbPrint.Missing;

public final class HelperFunctionsTest {
    private HelperFunctionsTest() {}

    private static List<?> array(Object value, String message) {
        if (!(value instanceof List<?> list)) {
            throw new IllegalArgumentException(message);
        }
        return list;
    }

    private static boolean equal(Object left, Object right) {
        if (left instanceof GbNumber a && right instanceof GbNumber b) {
            return a.compare(b) == GbNumber.Order.EQUAL;
        }
        return Objects.equals(left, right);
    }

    private static int find(List<?> values, Object target) {
        for (int i = 0; i < values.size(); i++) {
            if (equal(values.get(i), target)) {
                return i;
            }
        }
        return -1;
    }

    static boolean contains(List<?> values, Object target) {
        return find(values, target) >= 0;
    }

    static void removeValue(Object value, Object target) {
        List<?> values = array(value, "remove_value expects an array");
        int match = find(values, target);
        if (match >= 0) {
            values.remove(match);
        }
    }

    static Object findBy(Object value, Object fieldName, Object target) {
        List<?> records = array(value, "find_by expects array, string, value");
        if (!(fieldName instanceof String field)) {
            throw new IllegalArgumentException("find_by expects array, string, value");
        }
        for (int i = 0; i < records.size(); i++) {
            if (records.get(i) instanceof Map<?, ?> record && record.containsKey(field)
                    && equal(record.get(field), target)) {
                return GbNumber.integer(i);
            }
        }
        return Missing.NOTHING;
    }

    static String joinFrom(Object value, Object start, String separator) {
        List<?> words = array(value, "join_from expects array, number, string");
        if (!(start instanceof GbNumber number)) {
            throw new IllegalArgumentException("join_from expects array, number, string");
        }
        double indexValue = number.doubleValue();
        int index = (int) indexValue;
        if ((double) index != indexValue) {
            throw new IllegalArgumentException("join_from index must be an integer");
        }
        if (index < 0 || index >= words.size()) {
            return "";
        }
        StringJoiner joined = new StringJoiner(separator);
        for (int i = index; i < words.size(); i++) {
            joined.add(GbPrint.format(words.get(i)));
        }
        return joined.toString();
    }

    static Object first(Object value) {
        List<?> values = array(value, "first expects an array");
        return values.isEmpty() ? Missing.NOTHING : values.get(0);
    }

    static List<?> rest(Object value) {
        List<?> values = array(value, "rest expects an array");
        return new ArrayList<>(values.subList(Math.min(1, values.size()), values.size()));
    }

    private static Map<String, String> item(String name, String location) {
        Map<String, String> item = new LinkedHashMap<>();
        item.put("name", name);
        item.put("location", location);
        return item;
    }

    public static void main(String[] args) {
        List<String> inventory = new ArrayList<>(List.of("lamp", "key"));
        GbPrint.print(contains(inventory, "lamp"));
        GbPrint.print(contains(inventory, "coin"));
        List<String> empty = List.of();
        GbPrint.print(contains(empty, "lamp"));

        removeValue(inventory, "lamp");
        GbPrint.print(inventory.size());
        GbPrint.print(inventory.get(0));
        removeValue(inventory, "coin");
        GbPrint.print(inventory.size());
        GbPrint.print(inventory.get(0));

        var items = List.of(item("lamp", "cellar"), item("key", "kitchen"));
        GbPrint.print(findBy(items, "name", "key"));
        GbPrint.print(findBy(items, "missing", "key"));
        GbPrint.print(findBy(items, "name", "coin"));

        List<String> words = List.of("take", "brass", "key");
        GbPrint.print(joinFrom(words, GbNumber.integer(0), " "));
        GbPrint.print(joinFrom(words, GbNumber.integer(1), " "));
        GbPrint.print(joinFrom(words, GbNumber.integer(5), " "));

        GbPrint.print(first(words));
        GbPrint.print(first(empty));

        List<?> tail = rest(words);
        GbPrint.print(tail.size());
        GbPrint.print(tail.get(0));
        GbPrint.print(tail.get(1));

        List<?> emptyTail = rest(empty);
        GbPrint.print(emptyTail.size());
        List<?> oneTail = rest(List.of("solo"));
        GbPrint.print(oneTail.size());
    }
}
