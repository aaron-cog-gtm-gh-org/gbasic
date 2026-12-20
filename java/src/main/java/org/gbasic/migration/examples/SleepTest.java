package org.gbasic.migration.examples;

import java.util.function.DoubleFunction;

import org.gbasic.migration.runtime.GbClock;
import org.gbasic.migration.runtime.GbPrint;

public final class SleepTest {
    private SleepTest() {}

    public static void main(String[] args) {
        run(GbClock::sleep);
    }

    static void run(DoubleFunction<?> sleep) {
        GbPrint.print(sleep.apply(0) == GbPrint.Missing.NOTHING);
        GbPrint.print(sleep.apply(0.001) == GbPrint.Missing.NOTHING);
        GbPrint.print(sleep.apply(0.125) == GbPrint.Missing.NOTHING);
    }
}
