package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;

public final class Utf8BomTest {
    private Utf8BomTest() {}

    public static void main(String[] args) {
        GbPrint.print("ran: the byte-order mark was skipped");
    }
}
