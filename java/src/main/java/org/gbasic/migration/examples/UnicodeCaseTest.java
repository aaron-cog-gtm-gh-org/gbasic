package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbUnicodeCase;

public final class UnicodeCaseTest {
    private UnicodeCaseTest() {}

    public static void main(String[] args) {
        GbPrint.print(GbUnicodeCase.upper("hello"));
        GbPrint.print(GbUnicodeCase.lower("HELLO"));
        GbPrint.print(GbUnicodeCase.upper("café"));
        GbPrint.print(GbUnicodeCase.lower("CAFÉ"));
        GbPrint.print(GbUnicodeCase.upper("Ω greek ß"));
        String name = "Bob";
        if (GbUnicodeCase.caselessEquals(name, "bob")) {
            GbPrint.print("caseless ascii match");
        }
        if (GbUnicodeCase.caselessEquals("café", "CAFÉ")) {
            GbPrint.print("non-ascii folded too");
        }
        if (GbUnicodeCase.caselessEquals("café", "cafe")) {
            GbPrint.print("an accent is a different letter (should NOT print)");
        }
    }
}
