package org.gbasic.migration.examples;

import java.io.PrintStream;
import java.util.List;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbText;

public final class SplitFindJoinIntegrationTest {
    private SplitFindJoinIntegrationTest() {}

    public static void main(String[] args) {
        printIfFound(System.out, "apple banana orange", "banana");
    }

    static void printIfFound(PrintStream out, String text, String target) {
        List<String> words = GbText.split(text);
        // examples/split_find_join_integration_test.bas:2 — zero is also a hit.
        if (words.indexOf(target) >= 0) {
            GbPrint.print(out, GbText.join(words, ", "));
        }
    }
}
