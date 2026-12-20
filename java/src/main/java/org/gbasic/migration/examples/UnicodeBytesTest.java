package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbText;

import java.nio.charset.StandardCharsets;

public final class UnicodeBytesTest {
    private UnicodeBytesTest() {}

    public static void main(String[] args) {
        GbPrint.print(GbText.chr(128512));
        GbPrint.print(GbText.code(GbText.chr(128512)));
        GbPrint.print(GbText.code("é"));
        GbPrint.print(GbText.chr(233));
        GbPrint.print(GbText.byteCount("café"));
        GbPrint.print(GbText.byteAt("café", 4));
        GbPrint.print(new String(GbText.fromBytes(72, 105), StandardCharsets.UTF_8));
        String nul = "a" + GbText.chr(0) + "b";
        GbPrint.print(GbText.byteCount(nul));
        GbPrint.print(GbText.byteAt(nul, 1));
        String round = GbText.decodeString(GbText.encodeString(nul));
        GbPrint.print(GbText.byteCount(round));
        GbPrint.print(round.equals(nul));
    }
}
