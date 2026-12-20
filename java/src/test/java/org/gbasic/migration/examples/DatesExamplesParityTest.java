package org.gbasic.migration.examples;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import org.gbasic.migration.examples.datetime_cookbook.Example04DeadlinesAndAges;
import org.gbasic.migration.examples.datetime_cookbook.Example05BusinessCalendar;
import org.gbasic.migration.stdlib.Dates;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import static org.gbasic.migration.runtime.GbCalendar.parseDate;
import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatesExamplesParityTest {
    @Test
    void calendarC02ThroughC10() throws IOException {
        assertStdout("examples/dates_calendar_test.bas", DatesCalendarTest::main, "ignored");
    }

    @Test
    void hoursH02ThroughH07() throws IOException {
        assertStdout("examples/dates_hours_test.bas", DatesHoursTest::main, "ignored");
    }

    @Test
    void libraryL01ThroughL03() throws IOException {
        assertStdout("examples/dates_lib_test.bas", DatesLibTest::main, "ignored");
    }

    @Test
    void selectorS02ThroughS14() throws IOException {
        assertStdout("examples/dates_select_test.bas", DatesSelectTest::main, "ignored");
    }

    @Test
    void deadlinesD01ThroughD04() throws IOException {
        assertStdout("examples/datetime_cookbook/04_deadlines_and_ages.bas", Example04DeadlinesAndAges::main, "ignored");
    }

    @Test
    void businessCalendarB01ThroughB05() throws IOException {
        assertStdout("examples/datetime_cookbook/05_business_calendar.bas", Example05BusinessCalendar::main, "ignored");
    }

    @Test
    void checkC01H01S01UsesRenderedValuesAndPreservesPadding() {
        // dates_calendar_test.bas:7–14; dates_hours_test.bas:12–19; dates_select_test.bas:9–16
        assertEquals("ok same  \nMISMATCH differ: got false want true\n",
                stdout(() -> {
                    DateExampleCheck.check("same  ", parseDate("2026-08-17"), "2026-08-17");
                    DateExampleCheck.check("differ", false, true);
                }));
    }

    @Test
    void calendarC05LawDetectsMissingConstraintOnLaterDay() {
        // dates_calendar_test.bas:59–71
        var start = parseDate("2026-12-21");
        var alice = Dates.calendar(Map.of("holidays", List.of(parseDate("2026-12-25"))));
        var bob = Dates.calendar(Map.of("weekend", List.of("friday", "saturday", "sunday")));
        assertTrue(DatesCalendarTest.mergeLawHolds(start, alice, bob, Dates.merge(List.of(alice, bob))));
        assertFalse(DatesCalendarTest.mergeLawHolds(start, alice, bob, Dates.calendar(Map.of())));
    }

    @Test
    void selectorS10ChecksWeekdayAndRuleIndependently() {
        // dates_select_test.bas:108–117
        var cal = Dates.calendar(Map.of());
        var monday = parseDate("2026-08-17");
        var tuesday = parseDate("2026-08-18");
        var mondayRule = Map.of("weekday", "monday");
        assertTrue(DatesSelectTest.standupsMatch(List.of(monday), mondayRule, cal));
        assertFalse(DatesSelectTest.standupsMatch(List.of(monday, tuesday), Map.of(), cal));
        assertFalse(DatesSelectTest.standupsMatch(List.of(monday), Map.of("weekday", "friday"), cal));
    }

    @Test
    void selectorS13S14RefusalsReportMessageAndDoNotLeakToNextProbe() {
        // dates_select_test.bas:138–164; stdlib/dates.bas:192–195,518–531
        var cal = Dates.calendar(Map.of());
        var jan5 = parseDate("2026-01-05");
        assertEquals("""
                MISMATCH selector: got refused: dates.matches: unknown spec field 'weekend' -- the vocabulary is weekday, day, month, kind, except, nth, within, after, on_or_after, before, on_or_before, roll, at, every, when want accepted
                MISMATCH calendar: got refused: dates.calendar: unknown spec field 'nth' -- the vocabulary is weekend, holidays, observe, hours want accepted
                ok next
                """,
                stdout(() -> {
                    DatesSelectTest.checkProbe("selector", () -> Dates.matches(jan5, Map.of("weekend", List.of()), cal));
                    DatesSelectTest.checkProbe("calendar", () -> Dates.calendar(Map.of("nth", 1)));
                    DatesSelectTest.checkProbe("next", () -> Dates.matches(jan5, Map.of("day", 6), cal));
                }));
    }

    static Stream<Class<?>> entryPoints() {
        return Stream.of(DatesCalendarTest.class, DatesHoursTest.class, DatesLibTest.class, DatesSelectTest.class,
                Example04DeadlinesAndAges.class, Example05BusinessCalendar.class);
    }

    @ParameterizedTest
    @MethodSource("entryPoints")
    void standaloneExitZeroWithoutStderr(Class<?> entryPoint) throws Exception {
        var java = Path.of(System.getProperty("java.home"), "bin", "java");
        var classes = Path.of(entryPoint.getProtectionDomain().getCodeSource().getLocation().toURI());
        var builder = new ProcessBuilder(java.toString(), "-cp", classes.toString(), entryPoint.getName(), "ignored")
                .redirectOutput(ProcessBuilder.Redirect.DISCARD);
        builder.environment().keySet().removeAll(List.of("JDK_JAVA_OPTIONS", "JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS"));
        var cli = builder.start();
        try {
            assertTrue(cli.waitFor(10, TimeUnit.SECONDS), "example did not exit");
            String stderr = new String(cli.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);
            assertEquals("", stderr);
            assertEquals(0, cli.exitValue());
        } finally {
            cli.destroyForcibly();
        }
    }

    private static String stdout(Runnable program) {
        var bytes = new ByteArrayOutputStream();
        var previous = System.out;
        try (var capture = new PrintStream(bytes, false, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            program.run();
        } finally {
            System.setOut(previous);
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }
}
