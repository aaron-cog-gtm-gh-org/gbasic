package org.gbasic.migration.examples;

import java.time.Clock;
import java.util.function.DoubleSupplier;
import java.util.function.LongSupplier;

import org.gbasic.migration.runtime.GbClock;
import org.gbasic.migration.runtime.GbPrint;

public final class MonotonicTest {
    private MonotonicTest() {}

    public static void main(String[] args) {
        Clock clock = Clock.systemUTC();
        run(GbClock::monotonic, () -> GbClock.toEpoch(GbClock.now(clock)));
    }

    static void run(DoubleSupplier monotonic, LongSupplier epoch) {
        GbPrint.print("-- type and origin");
        Double t = monotonic.getAsDouble();
        GbPrint.print("is_number=" + (t instanceof Number));
        GbPrint.print("origin_is_not_1970=" + (t < epoch.getAsLong()));

        GbPrint.print("-- never goes backwards");
        double previous = monotonic.getAsDouble();
        boolean ok = true;
        for (int n = 0; n < 2000; n++) {
            double current = monotonic.getAsDouble();
            if (current < previous) {
                ok = false;
            }
            previous = current;
        }
        GbPrint.print("non_decreasing_over_2000_samples=" + ok);

        GbPrint.print("-- resolves what the wall clock cannot");
        boolean found = false;
        for (int tries = 0; tries < 1000; tries++) {
            long e0 = epoch.getAsLong();
            double m0 = monotonic.getAsDouble();
            double m1 = monotonic.getAsDouble();
            long e1 = epoch.getAsLong();
            if (m1 - m0 > 0 && e1 - e0 == 0) {
                found = true;
                break;
            }
        }
        GbPrint.print("sub_second_interval_epoch_reports_as_zero=" + found);

        GbPrint.print("-- measures real work");
        double start = monotonic.getAsDouble();
        StringBuilder work = new StringBuilder();
        for (int i = 0; i < 20000; i++) {
            work.append('x');
        }
        double elapsed = monotonic.getAsDouble() - start;
        GbPrint.print("work_len=" + work.length());
        GbPrint.print("elapsed_positive=" + (elapsed > 0));
        GbPrint.print("elapsed_plausible=" + (elapsed < 60));

        GbPrint.print("-- differences are what compose");
        double a0 = monotonic.getAsDouble();
        double b0 = monotonic.getAsDouble();
        int j = 0;
        while (j < 5000) {
            j++;
        }
        double b1 = monotonic.getAsDouble();
        double a1 = monotonic.getAsDouble();
        GbPrint.print("inner_within_outer=" + (b1 - b0 <= a1 - a0));
    }
}
