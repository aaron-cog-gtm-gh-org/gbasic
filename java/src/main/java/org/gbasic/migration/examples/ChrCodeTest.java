package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbText;

public final class ChrCodeTest {
    private ChrCodeTest() {}

    public static void main(String[] args) {
        GbPrint.print(GbText.chr(110));
        GbPrint.print(GbText.chr(65) + GbText.chr(66) + GbText.chr(67));
        GbPrint.print(GbText.code("n"));
        GbPrint.print(GbText.code("ABC"));
        GbPrint.print(GbText.chr(GbText.code("Z")));
        GbPrint.print(GbText.chr(233));
        GbPrint.print(GbText.code(GbText.chr(200)));
        GbPrint.print(GbText.code(" "));
        GbPrint.print(GbText.chr(32).equals(" "));
    }
}
