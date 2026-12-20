package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public final class CountBuiltinTest {
    private CountBuiltinTest() {}

    public static void main(String[] args) {
        GbPrint.print(count("hello"));
        GbPrint.print(count(List.of(1, 2, 3)));
        GbPrint.print(count(Map.of("x", 1, "y", 2)));
        GbPrint.print(count(""));
        GbPrint.print(count(List.of()));
        GbPrint.print(count(Map.of()));
    }

    static long count(Object value) {
        if (value instanceof String text) {
            // src/eval.c:44375 uses strlen, not the stored text length.
            int nul = text.indexOf('\0');
            return (nul < 0 ? text : text.substring(0, nul)).getBytes(StandardCharsets.UTF_8).length;
        }
        if (value instanceof List<?> array) {
            return array.size();
        }
        if (value instanceof Map<?, ?> record) {
            return record.size();
        }
        throw new IllegalArgumentException("count: argument must be a string, array, or record");
    }
}
