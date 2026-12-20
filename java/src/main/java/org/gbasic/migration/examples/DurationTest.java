package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbPrint;

public final class DurationTest {
    private DurationTest() {}

    public static void main(String[] args) {
        GbDateTime start = GbDateTime.parseCivil("2026-05-15 13:10:00");
        GbDuration d1 = new GbDuration(0, 0, 0, 0, 1, 20, 0);
        GbDuration d2 = new GbDuration(0, 0, 0, 2, 0, 0, 0);
        GbPrint.print(start);
        GbPrint.print(start.plus(d1));
        GbPrint.print(start.plus(d2));
    }
}
