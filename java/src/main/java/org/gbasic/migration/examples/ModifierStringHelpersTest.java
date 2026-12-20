package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbStrings;

import java.util.List;

public final class ModifierStringHelpersTest {
    private ModifierStringHelpersTest() {}

    public static void main(String[] args) {
        String name = GbStrings.trim("  joe jones  ");
        GbPrint.print(name);

        List<String> words = GbStrings.splitWords("apple banana orange");
        GbPrint.print(words.size());
        GbPrint.print(words.get(1));

        List<String> csv = GbStrings.split("apple,banana,orange", ",");
        GbPrint.print(csv.get(2));

        String line = GbStrings.join(words, ", ");
        GbPrint.print(line);

        int n = GbStrings.length("abcdef");
        GbPrint.print(n);
    }
}
