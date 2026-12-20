package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;

public final class StringTest {
    private StringTest() {}

    public static void main(String[] args) {
        GbPrint.print("line1\nline2");
        GbPrint.print("tab:\tend");
        GbPrint.print("quote: \"hello\"");
    }
}
