package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;

public final class GotoTest {
    private GotoTest() {}

    public static void main(String[] args) {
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
