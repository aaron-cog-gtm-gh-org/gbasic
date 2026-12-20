package org.gbasic.migration.examples;

import java.util.List;
import java.util.OptionalInt;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbText;

public final class FindTest {
    private FindTest() {}

    public static void main(String[] args) {
        printIndex(GbText.find("banana", "na"));
        if (GbText.find("banana", "zz").isEmpty()) {
            GbPrint.print("missing");
        }
        printIndex(GbText.find("banana", ""));
        List<String> items = List.of("apple", "banana", "orange");
        printIndex(GbText.find(items, "banana"));
        if (GbText.find(items, "pear").isEmpty()) {
            GbPrint.print("missing array");
        }
    }

    private static void printIndex(OptionalInt index) {
        GbPrint.print(index.isPresent() ? index.getAsInt() : GbPrint.Missing.NOTHING);
    }
}
