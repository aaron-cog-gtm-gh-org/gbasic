package org.gbasic.migration.examples;

import java.util.List;

import org.gbasic.migration.runtime.GbPrint;

public final class RenamedOwnLinesTest {
    private RenamedOwnLinesTest() {}

    public static void main(String[] args) {
        GbPrint.print(lines("a\nb"));
    }

    static List<String> lines(String text) {
        return List.of(text.split("\n", -1));
    }
}
