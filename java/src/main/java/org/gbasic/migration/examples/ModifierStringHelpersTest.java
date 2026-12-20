package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbStrings;
import org.gbasic.migration.runtime.GbText;

import java.util.List;

public final class ModifierStringHelpersTest {
    private ModifierStringHelpersTest() {}

    public static void main(String[] args) {
        String name = GbText.trim("  joe jones  ");
        GbPrint.print(name);

        List<String> words = GbText.split("apple banana orange");
        GbPrint.print(words.size());
        GbPrint.print(words.get(1));

        List<String> csv = GbText.split("apple,banana,orange", ",");
        GbPrint.print(csv.get(2));

        String line = GbText.join(words, ", ");
        GbPrint.print(line);

        long n = GbStrings.codepointLength("abcdef");
        GbPrint.print(n);
    }
}
