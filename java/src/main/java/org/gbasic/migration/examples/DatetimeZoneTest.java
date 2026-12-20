package org.gbasic.migration.examples;

import java.io.PrintStream;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbPrint;

import static org.gbasic.migration.runtime.GbDateTime.Precision.SECOND;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class DatetimeZoneTest {
    private DatetimeZoneTest() {}

    public static void main(String[] args) {
        run(Clock.systemDefaultZone(), System.out, System::exit);
    }

    static void run(Clock clock, PrintStream out, IntConsumer processExit) {
        List<Boolean> results = new ArrayList<>();
        long e = toEpoch(now(clock, "UTC"));
        GbDateTime u = now(clock, "UTC");
        GbDateTime l = now(clock, "local");
        results.add(check(out, "to_epoch(now()) is the current instant", true, Math.abs(toEpoch(u) - e) <= 2));
        results.add(check(out, "to_epoch(now(\"UTC\"), \"UTC\") is the SAME instant", true,
                Math.abs(toEpoch(now(clock, "UTC"), "UTC", clock.getZone()) - e) <= 2));

        results.add(check(out, "number(dt) and to_epoch(dt) read a value the same way", number(u), toEpoch(u)));
        results.add(check(out, "...and both read it as UTC", 0L, toEpoch(u) - toEpoch(u, "UTC", clock.getZone())));
        results.add(check(out, "now(\"local\") read in \"local\" is the instant", true,
                Math.abs(toEpoch(l, "local", clock.getZone()) - e) <= 2));
        results.add(check(out, "to_zone(now(), \"local\") read in \"local\" is now()", toEpoch(u),
                toEpoch(toZone(u, "local", clock.getZone()), "local", clock.getZone())));
        GbDateTime t = now(clock, "Asia/Tokyo");
        results.add(check(out, "Tokyo civil read as UTC is 9 hours later", 32400L,
                toEpoch(t, "UTC", clock.getZone()) - toEpoch(u, "UTC", clock.getZone())));

        try {
            now(clock, "Mars/Olympus");
        } catch (IllegalArgumentException error) {
            results.add(check(out, "an unknown zone is refused", true, error.getMessage().contains("unknown timezone")));
        }
        try {
            processExit.accept(exitStatus(256));
            return;
        } catch (IllegalArgumentException error) {
            results.add(check(out, "exit(256) is refused, not truncated to 0", true, error.getMessage().contains("0..255")));
        }

        int badCount = 0;
        for (boolean result : results) {
            if (!result) {
                badCount++;
            }
        }
        print(out, "");
        print(out, "checks: " + results.size());
        print(out, "mismatches: " + badCount);
    }

    private static boolean check(PrintStream out, String label, Object expected, Object actual) {
        if (expected.equals(actual)) {
            print(out, "ok   " + label);
            return true;
        }
        print(out, "MISMATCH " + label + ": expected '" + GbPrint.format(expected) + "', got '"
                + GbPrint.format(actual) + "'");
        return false;
    }

    static GbDateTime now(Clock clock, String name) {
        ZoneId zone = zone(name, clock.getZone());
        return civil(LocalDateTime.ofInstant(clock.instant().truncatedTo(ChronoUnit.SECONDS), zone));
    }

    private static GbDateTime toZone(GbDateTime date, String name, ZoneId local) {
        return civil(LocalDateTime.ofInstant(date.value().toInstant(ZoneOffset.UTC), zone(name, local)));
    }

    static long toEpoch(GbDateTime date) {
        return date.value().toEpochSecond(ZoneOffset.UTC);
    }

    static long toEpoch(GbDateTime date, String name, ZoneId local) {
        return date.value().atZone(zone(name, local)).toEpochSecond();
    }

    private static long number(GbDateTime date) {
        return toEpoch(date);
    }

    private static GbDateTime civil(LocalDateTime value) {
        return new GbDateTime(value, SECOND, false);
    }

    private static ZoneId zone(String name, ZoneId local) {
        if (name.equals("local")) {
            return local;
        }
        try {
            return ZoneId.of(name);
        } catch (DateTimeException cause) {
            throw new IllegalArgumentException("unknown timezone '" + name
                    + "' (expected an IANA name like America/New_York, or UTC)", cause);
        }
    }

    static int exitStatus(int code) {
        if (code < 0 || code > 255) {
            throw new IllegalArgumentException("exit status must be 0..255 (the shell sees only the low byte)");
        }
        return code;
    }
}
