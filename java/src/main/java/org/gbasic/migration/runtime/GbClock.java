package org.gbasic.migration.runtime;

import java.time.Clock;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

public final class GbClock {
    private static final long MONOTONIC_ORIGIN = System.nanoTime();

    private GbClock() {}

    public static GbDateTime now(Clock clock) {
        return GbDateTime.utc(clock.instant().truncatedTo(ChronoUnit.SECONDS));
    }

    public static long toEpoch(GbDateTime date) {
        if (date.timeOnly()) {
            throw new IllegalArgumentException("to_epoch: a time-only value has no date and cannot be placed on the timeline");
        }
        return date.value().toEpochSecond(ZoneOffset.UTC);
    }

    public static double number(GbDateTime date) {
        if (date.timeOnly()) {
            throw new IllegalArgumentException("number conversion failed: a time-only value has no epoch");
        }
        return toEpoch(date);
    }

    public static GbDateTime fromEpoch(double seconds) {
        if (!Double.isFinite(seconds) || seconds != Math.floor(seconds)) {
            throw new IllegalArgumentException("from_epoch expects an integer number of seconds");
        }
        try {
            return GbDateTime.utc(Instant.ofEpochSecond((long) seconds));
        } catch (DateTimeException error) {
            throw new IllegalArgumentException("could not convert the given epoch time", error);
        }
    }

    public static double monotonic() {
        return (System.nanoTime() - MONOTONIC_ORIGIN) / 1e9;
    }

    public static GbPrint.Missing sleep(double seconds) {
        if (!Double.isFinite(seconds)) {
            throw new IllegalArgumentException("sleep: the time is a number of seconds or a duration (30 seconds)");
        }
        if (seconds < 0) {
            throw new IllegalArgumentException("sleep: the time must be at least 0");
        }
        long wholeSeconds = (long) seconds;
        int nanos = (int) ((seconds - wholeSeconds) * 1e9);
        try {
            Thread.sleep(Math.addExact(Math.multiplyExact(wholeSeconds, 1000), nanos / 1_000_000),
                    nanos % 1_000_000);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted", error);
        }
        return GbPrint.Missing.NOTHING;
    }
}
