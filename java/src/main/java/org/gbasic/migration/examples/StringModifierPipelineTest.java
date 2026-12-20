package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbText;

public final class StringModifierPipelineTest {
    private StringModifierPipelineTest() {}

    static String pipeline(String raw, String delimiter, String separator) {
        String clean = GbText.trim(raw);
        var words = GbText.split(clean, delimiter);
        return GbText.join(words, separator);
    }

    public static void main(String[] args) {
        GbPrint.print(pipeline("  apple,banana,orange  ", ",", " | "));
    }
}
