package org.gbasic.migration.examples;

import java.time.Clock;

import org.gbasic.migration.runtime.GbClock;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbPrint;

public final class NowTest {
    private NowTest() {}

    public static void main(String[] args) {
        run(Clock.systemUTC());
    }

    static void run(Clock clock) {
        GbDateTime n = GbClock.now(clock);
        GbPrint.print("datetime");
        GbDateTime later = n.plus(GbDuration.exactSeconds(3600));
        GbPrint.print(later.compareTo(n) > 0);
        GbDateTime tomorrow = n.plus(GbDuration.exactSeconds(86400));
        GbPrint.print(tomorrow.compareTo(n) > 0);
        GbPrint.print(sameDay(n, n));
    }

    static boolean sameDay(GbDateTime left, GbDateTime right) {
        return left.truncate(GbDateTime.Precision.DAY).compareTo(right.truncate(GbDateTime.Precision.DAY)) == 0;
    }
}
