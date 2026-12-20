package org.gbasic.migration.examples;

import java.time.Clock;

import org.gbasic.migration.runtime.GbClock;
import org.gbasic.migration.runtime.GbPrint;

public final class EpochTest {
    private EpochTest() {}

    public static void main(String[] args) {
        run(Clock.systemUTC());
    }

    static void run(Clock clock) {
        long epoch = GbClock.toEpoch(GbClock.now(clock));
        GbPrint.print("epoch_int " + (epoch == Math.floor(epoch)));
        double delta = GbClock.number(GbClock.now(clock)) - epoch;
        GbPrint.print("now_matches " + (delta >= -2 && delta <= 2));
        GbPrint.print("rt_fixed " + (GbClock.number(GbClock.fromEpoch(1751313600)) == 1751313600));
        GbPrint.print("rt_now " + (GbClock.number(GbClock.fromEpoch(epoch)) == epoch));

        long start = 1000000000;
        double later = GbClock.number(GbClock.fromEpoch(start)) + 3600;
        GbPrint.print("plus_hour " + GbPrint.format(later - start));
        GbPrint.print("day_seconds " + GbPrint.format(GbClock.number(GbClock.fromEpoch(1000086400))
                - GbClock.number(GbClock.fromEpoch(start))));
    }
}
