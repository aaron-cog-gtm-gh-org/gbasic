package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;

public final class GotoTest {
    private GotoTest() {}

    public static void main(String[] args) {
        System.err.println("note: local function 'normalize' has the same name as a built-in; "
                + "unqualified calls in this file use this function at examples/goto_test.gb:1:1 [2102]");
        GbPrint.print(normalize(5));
        GbPrint.print(normalize(-3));
    }

    static long normalize(long x) {
        if (x < 0) {
            return 0;
        }
        return x;
    }
}
