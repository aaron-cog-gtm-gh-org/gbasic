package org.gbasic.migration.examples;

import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Port of {@code examples/for_each_test.bas}: {@code for each} over an array, the older
 * {@code for x in} spelling, a record's {@code keys}/{@code values} in field order, and
 * {@code break}/{@code continue}. Spec: docs/specs/for_each_test.md.
 */
public final class ForEachTest {
    private ForEachTest() {}

    public static void main(String[] args) {
        List<Object> items = List.of("lamp", "key", "coin");        // :1

        print("Testing for each:");                                  // :3
        for (Object item : items) {                                  // :4
            print(item);                                             // :5
        }

        print("Testing old for in syntax:");                         // :8
        for (Object item : items) {                                  // :9
            print(item);                                             // :10
        }

        print("Testing record iteration:");                          // :13
        Map<String, Object> player = new LinkedHashMap<>();          // :14
        player.put("name", "Ada");
        player.put("score", 10L);

        for (String key : new ArrayList<>(player.keySet())) {        // :16 keys(player)
            print(key + ": " + format(player.get(key)));            // :17
        }

        print("Testing values iteration:");                          // :20
        for (Object value : new ArrayList<>(player.values())) {      // :21 values(player)
            print("Value: " + format(value));                        // :22
        }

        print("Testing break and continue:");                        // :25
        printNumbers(List.of(1L, 2L, 3L, 4L, 5L));                   // :26-36
        print("Done");                                               // :37
    }

    /** :28-36: skips 3 ({@code continue}), stops at 5 ({@code break}). */
    static void printNumbers(List<Long> numbers) {
        for (long num : numbers) {
            if (num == 3) {
                continue;
            }
            if (num == 5) {
                break;
            }
            print("Number: " + format(num));
        }
    }
}
