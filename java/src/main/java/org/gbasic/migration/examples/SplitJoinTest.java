package org.gbasic.migration.examples;

import java.util.List;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbText;

import static org.gbasic.migration.runtime.GbPrint.print;

public final class SplitJoinTest {
    private SplitJoinTest() {}

    public static void main(String[] args) {
        print(GbText.trim("  joe jones  "));

        List<String> words = GbText.split("apple banana orange");
        print(GbNumber.integer(words.size()));
        print(words.get(0));
        print(words.get(1));
        print(words.get(2));

        List<String> csv = GbText.split("apple,banana,orange", ",");
        print(csv.get(0));
        print(csv.get(1));
        print(csv.get(2));

        print(GbText.join(words));
        print(GbText.join(words, ", "));
    }
}
