package org.gbasic.migration.examples;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.DoubleSupplier;
import java.util.function.LongSupplier;

import org.gbasic.migration.runtime.GbClock;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbZones;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GbDateTime.Precision.SECOND;
import static org.gbasic.migration.runtime.GbDateTime.parseCivil;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class TimeExamplesTest {
    @Test
    void durV01FixedDateAdditions() throws IOException {
        GoldenTestSupport.assertStdout("examples/duration_test.gb", DurationTest::main, "ignored");
    }

    @Test
    void epochV01LiveUtcWithDifferentHostZone() throws IOException {
        inHostZone("America/New_York",
                () -> GoldenTestSupport.assertStdout("examples/epoch_test.bas", EpochTest::main));
    }

    // examples/epoch_test.bas:8-13
    @Test
    void epochV02InclusiveToleranceInBothDirections() {
        for (int difference : new int[]{-3, -2, 0, 2, 3}) {
            AtomicInteger reads = new AtomicInteger();
            Clock clock = scriptedClock(() -> Instant.ofEpochSecond(
                    1_751_313_600L + (reads.getAndIncrement() == 0 ? 0 : difference)));
            List<String> lines = output(() -> EpochTest.run(clock));
            assertEquals(List.of("epoch_int true", "now_matches " + (Math.abs(difference) <= 2), "rt_fixed true",
                    "rt_now true", "plus_hour 3600", "day_seconds 86400"), lines);
            assertEquals(2, reads.get());
        }
    }

    // examples/epoch_test.bas:16-23; src/eval.c:42349-42385
    @Test
    void epochV03EpochZeroNegativeAndInvalidInput() {
        assertEquals("1970-01-01 00:00:00", GbClock.fromEpoch(0).toString());
        assertEquals("1969-12-31 23:59:59", GbClock.fromEpoch(-1).toString());
        assertEquals(0, GbClock.toEpoch(GbClock.fromEpoch(0)));
        assertEquals(-1, GbClock.toEpoch(GbClock.fromEpoch(-1)));
        for (double input : new double[]{0.5, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> GbClock.fromEpoch(input));
        }
        assertThrows(IllegalArgumentException.class, () -> GbClock.fromEpoch(1e30));
        GbDateTime timeOnly = GbDateTime.time(LocalTime.NOON, SECOND);
        assertThrows(IllegalArgumentException.class, () -> GbClock.toEpoch(timeOnly));
        assertThrows(IllegalArgumentException.class, () -> GbClock.number(timeOnly));
    }

    @Test
    void monoV01RealClockGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/monotonic_test.bas", MonotonicTest::main);
    }

    // examples/monotonic_test.bas:20-33
    @Test
    void monoV02TiesAndAnIsolatedDecrease() {
        for (boolean decrease : new boolean[]{false, true}) {
            AtomicInteger monotonicReads = new AtomicInteger();
            List<String> lines = output(() -> MonotonicTest.run(() -> {
                int i = monotonicReads.getAndIncrement();
                if (i < 2002) {
                    return decrease && i == 100 ? 1 : 2;
                }
                return i;
            }, () -> 5000));
            assertEquals("non_decreasing_over_2000_samples=" + !decrease, lines.get(4));
            assertEquals(2010, monotonicReads.get());
        }
    }

    // examples/monotonic_test.bas:35-58
    @Test
    void monoV03RetriesTiesAndSecondBoundaryOrExhausts() {
        for (boolean success : new boolean[]{true, false}) {
            AtomicInteger m = new AtomicInteger();
            AtomicInteger e = new AtomicInteger();
            DoubleSupplier monotonic = () -> {
                int i = m.getAndIncrement();
                if (i == 2002 || i == 2003 || (!success && i < 4002 && i >= 2002)) {
                    return 2002;
                }
                return i;
            };
            LongSupplier epoch = () -> e.getAndIncrement() >= 4 ? 5001 : 5000;
            assertEquals("sub_second_interval_epoch_reports_as_zero=" + success,
                    output(() -> MonotonicTest.run(monotonic, epoch)).get(6));
            assertEquals(success ? 7 : 2001, e.get());
            assertEquals(success ? 2014 : 4008, m.get());
        }
    }

    // examples/monotonic_test.bas:12-18,60-87
    @Test
    void monoV04OriginWorkAndNestingFailureBranches() {
        for (int elapsed : new int[]{0, 60}) {
            AtomicInteger readings = new AtomicInteger();
            List<String> lines = output(() -> MonotonicTest.run(() -> {
                int i = readings.getAndIncrement();
                return switch (i) {
                    case 0 -> 10_000;
                    case 2004 -> 5000;
                    case 2005 -> 5000 + elapsed;
                    case 2006 -> 6000;
                    case 2007 -> 6001;
                    case 2008 -> 6005;
                    case 2009 -> 6002;
                    default -> i;
                };
            }, () -> 10_000));
            assertEquals("origin_is_not_1970=false", lines.get(2));
            assertEquals("work_len=20000", lines.get(8));
            assertEquals("elapsed_positive=" + (elapsed > 0), lines.get(9));
            assertEquals("elapsed_plausible=" + (elapsed < 60), lines.get(10));
            assertEquals("inner_within_outer=false", lines.get(12));
        }
    }

    @Test
    void nowV01LiveAndUtcYearBoundary() throws IOException {
        GoldenTestSupport.assertStdout("examples/now_test.bas", NowTest::main);
        Clock clock = Clock.fixed(Instant.parse("2026-12-31T23:59:59.999Z"), ZoneId.of("Asia/Kolkata"));
        assertEquals(parseCivil("2026-12-31 23:59:59"), GbClock.now(clock));
        GoldenTestSupport.assertStdout("examples/now_test.bas", ignored -> NowTest.run(clock));
    }

    // examples/now_test.bas:20-22
    @Test
    void nowV02DayLensAndInsufficientPrecision() {
        GbDateTime midnight = parseCivil("2026-05-15 00:00");
        assertTrue(NowTest.sameDay(midnight, parseCivil("2026-05-15 23:59:59")));
        assertFalse(NowTest.sameDay(midnight, parseCivil("2026-05-16 00:00")));
        assertThrows(IllegalArgumentException.class, () -> NowTest.sameDay(midnight, parseCivil("2026-05")));
    }

    @Test
    void clockFailuresPropagateInsteadOfPrintingSuccess() {
        IllegalStateException brokenClock = new IllegalStateException("clock failed");
        Clock clock = scriptedClock(() -> { throw brokenClock; });
        assertSame(brokenClock, assertThrows(IllegalStateException.class, () -> NowTest.run(clock)));
        assertSame(brokenClock, assertThrows(IllegalStateException.class, () -> EpochTest.run(clock)));
        assertSame(brokenClock, assertThrows(IllegalStateException.class, () -> output(() ->
                MonotonicTest.run(() -> { throw brokenClock; }, () -> 0))));
    }

    // examples/sleep_test.bas:9,13-14
    @Test
    void sleepV01GoldenAndAllWaitRequestsInOrder() throws IOException {
        GoldenTestSupport.assertStdout("examples/sleep_test.bas", SleepTest::main);
        List<Double> delays = new ArrayList<>();
        assertEquals(List.of("true", "false", "true"), output(() -> SleepTest.run(delay -> {
            delays.add(delay);
            return delays.size() == 2 ? GbPrint.Missing.UNKNOWN : GbPrint.Missing.NOTHING;
        })));
        assertEquals(List.of(0.0, 0.001, 0.125), delays);
    }

    // tests/run_core.sh:35-64
    @Test
    void sleepV02RealBlockingAndPromptZero() {
        long start = System.nanoTime();
        assertSame(GbPrint.Missing.NOTHING, GbClock.sleep(0));
        assertTrue(System.nanoTime() - start < 2_000_000_000L);
        start = System.nanoTime();
        assertSame(GbPrint.Missing.NOTHING, GbClock.sleep(0.30));
        assertTrue(System.nanoTime() - start >= 300_000_000L);
    }

    @Test
    void sleepV03InvalidAndInterruptedSleepsAreNotSuccessful() {
        assertEquals("sleep: the time must be at least 0",
                assertThrows(IllegalArgumentException.class, () -> GbClock.sleep(-1)).getMessage());
        assertThrows(IllegalArgumentException.class, () -> GbClock.sleep(Double.NaN));
        Thread.currentThread().interrupt();
        try {
            assertEquals("interrupted", assertThrows(IllegalStateException.class, () -> GbClock.sleep(0.125)).getMessage());
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void zoneV01EveryConversionGoldenInDifferentHostZone() throws IOException {
        inHostZone("Pacific/Kiritimati",
                () -> GoldenTestSupport.assertStdout("examples/zone_test.bas", ZoneTest::main));
        GbZones.Resolution gap = GbZones.resolve(parseCivil("2026-03-08 02:30:00"), "America/New_York");
        assertEquals(parseCivil("2026-03-08 06:30:00"), gap.earlier());
        assertEquals(parseCivil("2026-03-08 07:30:00"), gap.later());
        assertEquals(gap.later(), gap.utc());
        GbZones.Resolution unique = GbZones.resolve(parseCivil("2026-08-17 08:00"), "America/New_York");
        assertEquals(unique.earlier(), unique.utc());
        assertEquals(unique.later(), unique.utc());
    }

    @Test
    void zoneV02CompareRenderedTextAndReportMismatch() {
        List<String> lines = output(() -> {
            assertEquals(0, ZoneTest.check("probe", 12, "13"));
            assertEquals(0, ZoneTest.check("probe", 12, "12"));
        });
        assertEquals(List.of("MISMATCH probe: got 12 want 13", "ok probe"), lines);
    }

    @Test
    void zoneV03RejectUnknownZoneAndDatetimesWithoutInstant() {
        GbDateTime datetime = parseCivil("2026-08-17 12:00:00");
        assertTrue(assertThrows(IllegalArgumentException.class, () -> GbZones.toZone(datetime, "No/Such_Zone"))
                .getMessage().startsWith("unknown timezone"));
        assertThrows(IllegalArgumentException.class, () -> GbZones.resolve(parseCivil("2026-08-17"), "UTC"));
        assertThrows(IllegalArgumentException.class,
                () -> GbZones.fromZone(GbDateTime.time(LocalTime.NOON, SECOND), "UTC"));
        assertThrows(IllegalArgumentException.class, () -> GbZones.zoneOffset(parseCivil("2026-08-17"), "UTC"));
    }

    private static Clock scriptedClock(java.util.function.Supplier<Instant> supplier) {
        return new Clock() {
            @Override public Instant instant() { return supplier.get(); }
            @Override public ZoneId getZone() { return ZoneOffset.UTC; }
            @Override public Clock withZone(ZoneId zone) { return Clock.tick(this, java.time.Duration.ZERO); }
        };
    }

    private static List<String> output(Runnable run) {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (PrintStream capture = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            run.run();
        } finally {
            System.setOut(original);
        }
        return buffer.toString(StandardCharsets.UTF_8).lines().toList();
    }

    private static void inHostZone(String zone, CheckedRun run) throws IOException {
        TimeZone original = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone(zone));
            run.run();
        } finally {
            TimeZone.setDefault(original);
        }
    }

    @FunctionalInterface
    private interface CheckedRun {
        void run() throws IOException;
    }
}
