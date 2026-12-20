package org.gbasic.migration.examples;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDateTimeText;
import org.gbasic.migration.runtime.GbDurationModifier;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GbDateTime.Precision.*;
import static org.gbasic.migration.runtime.GbDateTimeText.Kind.*;
import static org.gbasic.migration.runtime.GbDateTimeText.read;
import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.*;

class TimeCalendarParityTest {
    private static final Instant INSTANT = Instant.parse("2026-07-01T15:00:00.500Z");
    private static final ZoneId LOCAL = ZoneId.of("America/New_York");
    private static final Clock FIXED = Clock.fixed(INSTANT, LOCAL);

    @Test
    void datetimeLensOperatorTestV01() throws IOException {
        assertStdout("examples/datetime_lens_operator_test.bas", DatetimeLensOperatorTest::main);
    }

    @Test
    void datetimeLensTestV01() throws IOException {
        assertStdout("examples/datetime_lens_test.bas", DatetimeLensTest::main);
    }

    @Test
    void datetimeModifierTestV01() throws IOException {
        assertStdout("examples/datetime_modifier_test.bas", DatetimeModifierTest::main);
    }

    @Test
    void datetimeReadLayoutTestV01() throws IOException {
        assertStdout("examples/datetime_read_layout_test.bas", DatetimeReadLayoutTest::main);
    }

    @Test
    void datetimeTestV01() throws IOException {
        assertStdout("examples/datetime_test.gb", DatetimeTest::main);
    }

    @Test
    void durationModifierTestV01() throws IOException {
        assertStdout("examples/duration_modifier_test.bas", DurationModifierTest::main);
    }

    @Test
    void durationSignScaleTestV01() throws IOException {
        assertStdout("examples/duration_sign_scale_test.bas", DurationSignScaleTest::main);
    }

    @Test
    void datetimeZoneTestV01() throws IOException {
        assertStdout("examples/datetime_zone_test.bas",
                args -> DatetimeZoneTest.run(FIXED, System.out, code -> fail("unexpected exit " + code)));
    }

    @Test
    void datetimeLensOperatorTestV02() {
        // examples/datetime_lens_operator_test.bas:16–82
        GbDateTime base = read(DATE, "2026-05-15 14:30:20");
        GbDateTime sameDay = read(DATE, "2026-05-15 23:59:59");
        GbDateTime nextDay = read(DATE, "2026-05-16 00:00:00");
        Map<String, Boolean> atEquality = Map.of("=", true, "!=", false, "<", false, "<=", true,
                ">", false, ">=", true, "!<", true, "!>", true);
        Map<String, Boolean> atLess = Map.of("=", false, "!=", true, "<", true, "<=", true,
                ">", false, ">=", false, "!<", false, "!>", true);
        Map<String, Boolean> atGreater = Map.of("=", false, "!=", true, "<", false, "<=", false,
                ">", true, ">=", true, "!<", true, "!>", false);
        atEquality.forEach((op, expected) -> assertEquals(expected, base.compare(op, sameDay, DAY), op));
        atLess.forEach((op, expected) -> assertEquals(expected, base.compare(op, nextDay, DAY), op));
        atGreater.forEach((op, expected) -> assertEquals(expected, nextDay.compare(op, base, DAY), op));
        assertFalse(base.compare("=", sameDay, null));
    }

    @Test
    void datetimeLensTestV02() {
        // examples/datetime_lens_test.bas:3–24
        GbDateTime d = read(DATE, "2026-05-15 14:30:20");
        assertEquals("2026", d.lens(YEAR).toString());
        assertEquals("2026-05-15 14:30", d.lens(MINUTE).toString());
        assertFalse(d.compare("=", read(DATE, "2026-05-15 14:31"), MINUTE));
        assertThrows(IllegalArgumentException.class, () -> read(DATE, "2026-05").lens(DAY));
        assertThrows(IllegalArgumentException.class, () -> read(TIME, "14:30").lens(DAY));
    }

    @Test
    void datetimeModifierTestV02() {
        // examples/datetime_modifier_test.bas:6–27
        GbDateTime midnight = read(DATETIME, "2026-05-15");
        GbDateTime day = read(DATE, "2026-05-15");
        assertEquals(midnight.value(), day.value());
        assertEquals(SECOND, midnight.precision());
        assertFalse(midnight.compare("=", day, null));
        assertTrue(midnight.compare("=", day, DAY));
        assertFalse(midnight.compare("=", read(DATETIME, "2026-05-16"), DAY));
        assertEquals("2026-05-15 02:00:00", midnight.plus(GbDurationModifier.read("2 hours")).toString());
    }

    @Test
    void datetimeTestV02() {
        // examples/datetime_test.gb:1–25
        GbDateTime day = read(DATE, "2026-05-15");
        GbDateTime month = read(DATE, "2026-05");
        assertTrue(day.compare("=", read(DATE, "2026-05-15"), null));
        assertFalse(day.compare(">", read(DATE, "2026-05-16"), null));
        assertFalse(month.compare("=", read(DATE, "2026-06-01"), MONTH));
    }

    @Test
    void datetimeReadLayoutTestV02() {
        // examples/datetime_read_layout_test.bas:16–23,50–79,96–115,151–157,189–248
        var bytes = new ByteArrayOutputStream();
        DatetimeReadLayoutTest.check(new PrintStream(bytes, false, StandardCharsets.UTF_8), "control", false, true);
        assertEquals("MISMATCH control: got false, want true\n", bytes.toString(StandardCharsets.UTF_8));
        assertEquals("2000-02-29", read(DATE, "00-02-29", "YY-MM-DD").toString());
        assertEquals("2068-03-07", read(DATE, "68-03-07", "YY-MM-DD").toString());
        assertEquals("1969-03-07", read(DATE, "69-03-07", "YY-MM-DD").toString());
        assertEquals("2026-07-03", read(DATE, "07/03/2026", "MM/DD/YYYY", "DD/MM/YYYY").toString());
        assertEquals("2026-03-15", read(DATE, "03/15/2026", "DD/MM/YYYY", "MM/DD/YYYY").toString());
        assertEquals("2026-03-07 00:05:00", read(DATETIME, "2026-03-07T02:05:00+02").toString());
        assertEquals("`7 Mar 2026` does not fit any of the layouts given to `{date}`: \"YYYY-MM-DD\", \"DD/MM/YYYY\"",
                assertThrows(IllegalArgumentException.class,
                        () -> read(DATE, "7 Mar 2026", "YYYY-MM-DD", "DD/MM/YYYY")).getMessage());
        assertEquals("`Sunday, 7 March 2026` is not a real date -- 7 March 2026 was a Saturday, not a Sunday",
                assertThrows(IllegalArgumentException.class,
                        () -> read(DATE, "Sunday, 7 March 2026", "DDDD, D MMMM YYYY")).getMessage());
        assertEquals("Saturday, 7 March 2026 12:30 am", GbDateTimeText.render(read(DATETIME, "2026-03-07 00:30:00"),
                "DDDD, D MMMM YYYY h:mm pm"));
    }

    @Test
    void datetimeZoneTestV02() {
        // examples/datetime_zone_test.bas:28–67; gap/overlap defaults in src/eval.c:4312–4352
        assertEquals("2026-07-01 15:00:00", DatetimeZoneTest.now(FIXED, "UTC").toString());
        assertEquals("2026-07-01 11:00:00", DatetimeZoneTest.now(FIXED, "local").toString());
        assertEquals("2026-07-02 00:00:00", DatetimeZoneTest.now(FIXED, "Asia/Tokyo").toString());
        assertEquals(Instant.parse("2026-03-08T07:30:00Z").getEpochSecond(),
                DatetimeZoneTest.toEpoch(read(DATETIME, "2026-03-08 02:30:00"), "local", LOCAL));
        assertEquals(Instant.parse("2026-11-01T05:30:00Z").getEpochSecond(),
                DatetimeZoneTest.toEpoch(read(DATETIME, "2026-11-01 01:30:00"), "local", LOCAL));
        assertThrows(IllegalArgumentException.class, () -> DatetimeZoneTest.now(FIXED, "Mars/Olympus"));
        assertEquals(0, DatetimeZoneTest.exitStatus(0));
        assertEquals(255, DatetimeZoneTest.exitStatus(255));
        assertThrows(IllegalArgumentException.class, () -> DatetimeZoneTest.exitStatus(-1));
        assertThrows(IllegalArgumentException.class, () -> DatetimeZoneTest.exitStatus(256));
    }

    @Test
    void datetimeZoneTestV02CountsLaterTokyoSampleAsMismatch() {
        // examples/datetime_zone_test.bas:47–51,69–78
        var bytes = new ByteArrayOutputStream();
        var samples = new AtomicInteger();
        Clock ticking = new Clock() {
            @Override public ZoneId getZone() { return LOCAL; }
            @Override public Clock withZone(ZoneId zone) { return Clock.fixed(instant(), zone); }
            @Override public Instant instant() { return INSTANT.plusSeconds(samples.incrementAndGet() == 5 ? 1 : 0); }
        };
        DatetimeZoneTest.run(ticking, new PrintStream(bytes, false, StandardCharsets.UTF_8),
                status -> fail("unexpected exit " + status));
        String result = bytes.toString(StandardCharsets.UTF_8);
        assertTrue(result.contains("MISMATCH Tokyo civil read as UTC is 9 hours later: expected '32400', got '32401'\n"));
        assertTrue(result.endsWith("\nchecks: 9\nmismatches: 1\n"));
    }

    @Test
    void durationModifierTestV02() {
        // examples/duration_modifier_test.bas:9–43
        var authored = GbDurationModifier.read("24 hours");
        var normalized = GbDurationModifier.read(GbNumber.integer(86400));
        assertEquals("24 hours", authored.toString());
        assertEquals("1 day", normalized.toString());
        assertTrue(authored.sameLength(normalized));
        assertFalse(authored.sameLength(GbDurationModifier.read("1 month")));
        assertSame(authored, GbDurationModifier.read(authored));
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> GbDurationModifier.read(GbNumber.parse("2.5"))).getMessage().contains("whole seconds"));
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> GbDurationModifier.read("2 parsecs")).getMessage().contains("'parsecs' is not a unit"));
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> GbDurationModifier.read("1.5 hours")).getMessage().contains("a part is not a whole number"));
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> GbDurationModifier.read(true)).getMessage().endsWith("this is boolean"));
    }

    @Test
    void durationSignScaleTestV02() {
        // examples/duration_sign_scale_test.bas:12–39,42–65
        var value = GbDurationModifier.read("90 minutes");
        assertEquals("-90 minutes", value.negate().toString());
        assertTrue(value.negate().sameLength(GbDurationModifier.read("-1 hour -30 minutes")));
        assertTrue(value.plus(value.negate()).sameLength(GbDurationModifier.read("0 seconds")));
        assertEquals("90 minutes", value.negate().negate().toString());
        assertSame(GbPrint.Missing.UNKNOWN, DurationSignScaleTest.negate(GbPrint.Missing.UNKNOWN));
        assertEquals("-2.50", GbPrint.format(DurationSignScaleTest.negate(Money.of("USD", "2.50"))));
        assertEquals("1 minute 30 seconds", DurationSignScaleTest.scale("1 minute", "1.5", false).toString());
        assertEquals("1 month", DurationSignScaleTest.scale("2 months", "0.5", false).toString());
        assertEquals("division by zero", assertThrows(IllegalArgumentException.class,
                () -> DurationSignScaleTest.scale("1 hour", "0", true)).getMessage());
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> DurationSignScaleTest.scale("1 second", "-2.5", false)).getMessage().contains("-2.5 seconds"));
        assertEquals("cannot scale a duration with months or years by a non-integer",
                assertThrows(IllegalArgumentException.class,
                        () -> DurationSignScaleTest.scale("1 month", "2.5", false)).getMessage());
    }
}
