package org.gbasic.migration.stdlib;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbPrint;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GbDateTime.parseCivil;
import static org.gbasic.migration.runtime.GbDurations.literal;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.record;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScheduleTest {
    private static final String MONDAY = "2026-08-17";
    private static final Map<String, Object> ONE_HOUR = calendar("9:00", "10:00");

    // stdlib/schedule.bas:23-28,64-66,89-95; tests/negative_schedule_no_hours.bas:5-6
    @Test
    void schV01MissingHoursPrecedesOtherWork() {
        var noHours = Dates.calendar(Map.of());
        var slotError = assertThrows(GbError.class,
                () -> Schedule.slots(MONDAY, Map.of("length", literal("20 minutes")), noHours));
        var layoutError = assertThrows(GbError.class,
                () -> Schedule.layout(Map.of("sessions", List.of()), List.of(), noHours));
        for (var error : List.of(slotError, layoutError)) {
            assertEquals("schedule: the calendar has no hours: { open:, close: } window", error.getMessage());
            assertEquals(2000, error.code());
            assertEquals("stdlib/schedule.bas", error.source());
            assertEquals(25, error.line());
            assertEquals(13, error.column());
        }
    }

    // stdlib/schedule.bas:64-87
    @Test
    void schV02UsesRequestedDayEvenOnAWeekendOrHolidayAndEndsAtClose() {
        var spec = Map.of("length", literal("30 minutes"));
        var saturday = "2026-08-15";
        assertEquals(List.of(slot(saturday, "09:00", "09:30"), slot(saturday, "09:30", "10:00")),
                Schedule.slots(parseCivil(saturday + " 13:14:15"), spec, ONE_HOUR));
        var holiday = Dates.calendar(Map.of("hours", ONE_HOUR.get("hours"), "holidays", List.of(parseCivil(MONDAY))));
        assertEquals(List.of(slot(MONDAY, "09:00", "09:30"), slot(MONDAY, "09:30", "10:00")),
                Schedule.slots(MONDAY, spec, holiday));
    }

    // stdlib/schedule.bas:75-86
    @Test
    void slotClockOffsetsCancelBeforeRounding() {
        var cal = calendar("2500000000000.001:-150000000000000:32400.4", "10:00");
        assertEquals(List.of(record("starts", parseCivil(MONDAY + " 09:00:04"),
                        "ends", parseCivil(MONDAY + " 09:30:04"))),
                Schedule.slots(MONDAY, Map.of("length", literal("30 minutes")), cal));
    }

    // stdlib/schedule.bas:75-86
    @Test
    void schV03OversizedSlotIsEmptyAndNonAdvancingSlotHitsCap() {
        assertTrue(Schedule.slots(MONDAY, Map.of("length", literal("61 minutes")), ONE_HOUR).isEmpty());
        var zeros = Schedule.slots(MONDAY, Map.of("length", literal("0 seconds")), ONE_HOUR);
        assertEquals(2000, zeros.size());
        assertTrue(zeros.stream().allMatch(slot(MONDAY, "09:00", "09:00")::equals));
    }

    // stdlib/schedule.bas:32-62,78-84
    @Test
    void schV04RescansUnsortedBreaksAndLetsSlotsTouchBoundaries() {
        var breaks = List.of(aBreak("9:30", "15 minutes"), aBreak("9:15", "20 minutes"));
        var spec = Map.of("length", literal("15 minutes"), "breaks", breaks);
        assertEquals(List.of(slot(MONDAY, "09:00", "09:15"), slot(MONDAY, "09:45", "10:00")),
                Schedule.slots(MONDAY, spec, ONE_HOUR));
        assertEquals(List.of(aBreak("9:30", "15 minutes"), aBreak("9:15", "20 minutes")), spec.get("breaks"));
    }

    // stdlib/schedule.bas:32-62,69-86,89-134; examples/schedule_test.bas:20-48,77-91
    @Test
    void schV05ConventionRolloverAndPhysicianGridMatchNativeRecords() {
        var cal = calendar("9:00", "17:00");
        var breaks = List.of(Map.of("at", "12:00", "length", literal("1 hour"), "name", "Lunch"));
        var sessions = List.of(session("Opening", "90 minutes"), session("Workshop", "2 hours"),
                session("Panel", "45 minutes"), session("QA", "90 minutes"),
                session("Monster", "10 hours"), session("Closing", "1 hour"));
        var plan = record("gap", literal("15 minutes"), "breaks", breaks, "sessions", sessions);
        var days = List.of(MONDAY, "2026-08-18", "2026-08-19");
        assertEquals("{\"scheduled\":["
                        + "{\"name\":\"Opening\",\"starts\":2026-08-17 09:00:00,\"ends\":2026-08-17 10:30:00,\"day\":1},"
                        + "{\"name\":\"Workshop\",\"starts\":2026-08-17 13:00:00,\"ends\":2026-08-17 15:00:00,\"day\":1},"
                        + "{\"name\":\"Panel\",\"starts\":2026-08-17 15:15:00,\"ends\":2026-08-17 16:00:00,\"day\":1},"
                        + "{\"name\":\"QA\",\"starts\":2026-08-18 09:00:00,\"ends\":2026-08-18 10:30:00,\"day\":2},"
                        + "{\"name\":\"Closing\",\"starts\":2026-08-18 10:45:00,\"ends\":2026-08-18 11:45:00,\"day\":2}],"
                        + "\"unplaced\":[\"Monster\"]}", GbPrint.format(Schedule.layout(plan, days, cal)));
        assertEquals(record("gap", literal("15 minutes"), "breaks", breaks, "sessions", sessions), plan);

        var grid = Schedule.slots(MONDAY,
                Map.of("length", literal("20 minutes"), "gap", literal("10 minutes"), "breaks", breaks), cal);
        var times = List.of("09:00/09:20", "09:30/09:50", "10:00/10:20", "10:30/10:50", "11:00/11:20",
                "11:30/11:50", "13:00/13:20", "13:30/13:50", "14:00/14:20", "14:30/14:50", "15:00/15:20",
                "15:30/15:50", "16:00/16:20", "16:30/16:50");
        assertEquals(times.stream().map(pair -> pair.split("/"))
                .map(pair -> slot(MONDAY, pair[0], pair[1])).toList(), grid);
        assertEquals(List.of("starts", "ends"), List.copyOf(grid.get(0).keySet()));
    }

    // stdlib/schedule.bas:95-134
    @Test
    void schV06EmptyInputsAndExhaustedDays() {
        var a = session("A", "30 minutes");
        var b = session("B", "45 minutes");
        assertEquals(Map.of("scheduled", List.of(), "unplaced", List.of()),
                Schedule.layout(Map.of("sessions", List.of()), List.of(MONDAY), ONE_HOUR));
        assertEquals(Map.of("scheduled", List.of(), "unplaced", List.of("A")),
                Schedule.layout(Map.of("sessions", List.of(a)), List.of(), ONE_HOUR));
        assertEquals("{\"scheduled\":[{\"name\":\"A\",\"starts\":2026-08-17 09:00:00,"
                        + "\"ends\":2026-08-17 09:30:00,\"day\":1}],\"unplaced\":[\"B\"]}",
                GbPrint.format(Schedule.layout(Map.of("sessions", List.of(a, b)), List.of(MONDAY), ONE_HOUR)));
    }

    // stdlib/schedule.bas:47-62
    @Test
    void schV07BreakScanStopsAfterFiftyPasses() {
        var breaks = IntStream.rangeClosed(0, 50).map(i -> 50 - i)
                .mapToObj(i -> aBreak(String.format(java.util.Locale.ROOT, "9:%02d", i), "1 minute")).toList();
        var spec = Map.of("length", literal("1 minute"), "breaks", breaks);
        assertEquals(slot(MONDAY, "09:50", "09:51"),
                Schedule.slots(MONDAY, spec, calendar("9:00", "17:00")).get(0));
    }

    // stdlib/schedule.bas:37-39,66-79,95,113
    @Test
    void nativeOperationErrorsRetainMessagesAndLocations() {
        assertError(66, 9, "day lens requires sufficient date/time precision",
                () -> Schedule.slots("2026-08", Map.of("length", literal("1 hour")), ONE_HOUR));
        assertError(78, 33, "unknown record field: length", () -> Schedule.slots(MONDAY, Map.of(), ONE_HOUR));
        assertError(79, 21, "arithmetic operator '+' expected number but got datetime",
                () -> Schedule.slots(MONDAY, Map.of("length", 5), ONE_HOUR));
        assertError(37, 9, "for in expects an array, a file, an sql block or a csv source",
                () -> Schedule.slots(MONDAY, Map.of("length", literal("1 hour"), "breaks", 3), ONE_HOUR));
        assertError(38, 32, "unknown record field: at",
                () -> Schedule.slots(MONDAY, Map.of("length", literal("1 hour"), "breaks", List.of(Map.of())), ONE_HOUR));
        assertError(95, 24, "unknown record field: sessions",
                () -> Schedule.layout(Map.of(), List.of(MONDAY), ONE_HOUR));
        assertError(113, 48, "unknown record field: name",
                () -> Schedule.layout(Map.of("sessions", List.of(Map.of("length", literal("1 hour")))),
                        List.of(MONDAY), ONE_HOUR));
    }

    // stdlib/schedule.bas:55,78-84,110-115
    @Test
    void nonDurationOperandsFollowNativeAdditionBeforeConditionChecks() {
        assertError(80, 19, "date/time comparison requires date/time values",
                () -> Schedule.slots(MONDAY, Map.of("length", "text"), ONE_HOUR));
        assertError(80, 13, "unknown cannot be used as a condition",
                () -> Schedule.slots(MONDAY, Map.of("length", UNKNOWN), ONE_HOUR));
        assertError(55, 44, "date/time comparison requires date/time values",
                () -> Schedule.slots(MONDAY,
                        Map.of("length", "text", "breaks", List.of(aBreak("9:15", "15 minutes"))), ONE_HOUR));
        var oneSession = List.of(session("A", "1 hour"));
        assertEquals(Schedule.layout(Map.of("sessions", oneSession), List.of(MONDAY), ONE_HOUR),
                Schedule.layout(Map.of("sessions", oneSession, "gap", "text"), List.of(MONDAY), ONE_HOUR));
        assertError(112, 23, "date/time comparison requires date/time values",
                () -> Schedule.layout(Map.of("sessions", List.of(session("A", "30 minutes"),
                        session("B", "30 minutes")), "gap", "text"), List.of(MONDAY), ONE_HOUR));
    }

    // stdlib/schedule.bas:67-68; stdlib/dates.bas:465-470
    @Test
    void slotsReportLocatedOpeningAndClosingClockErrors() {
        var spec = Map.of("length", literal("30 minutes"));
        assertClockFailure("466:33: number conversion failed: invalid numeric string",
                () -> Schedule.slots(MONDAY, spec, calendar("not a clock", "10:00")));
        assertClockFailure("466:33: number conversion failed: invalid numeric string",
                () -> Schedule.slots(MONDAY, spec, calendar("", "10:00")));
        assertClockFailure("470:9: that duration would be 32400.5 seconds, and a duration holds whole seconds; "
                        + "round the seconds first, such as (1 second) * round(n)",
                () -> Schedule.slots(MONDAY, spec, calendar("09:00:00.5", "10:00")));
        assertClockFailure("470:9: that duration would be 32400.12346 seconds, and a duration holds whole seconds; "
                        + "round the seconds first, such as (1 second) * round(n)",
                () -> Schedule.slots(MONDAY, spec, calendar("09:00:00.123456789", "10:00")));
        assertClockFailure("466:54: array index out of range",
                () -> Schedule.slots(MONDAY, spec, calendar("9:00", "10")));
        assertClockFailure("465:9: split expects a string",
                () -> Schedule.slots(MONDAY, spec, Map.of("hours", Map.of("open", 9, "close", "10:00"))));
    }

    // stdlib/schedule.bas:38,104-106; stdlib/dates.bas:466-470
    @Test
    void layoutReportsLocatedWindowAndBreakClockErrors() {
        var sessions = List.of(session("A", "20 minutes"));
        var days = List.of(MONDAY);
        assertClockFailure("470:9: that duration would be 32400.5 seconds, and a duration holds whole seconds; "
                        + "round the seconds first, such as (1 second) * round(n)",
                () -> Schedule.layout(Map.of("sessions", sessions), days, calendar("9:00:00.5", "10:00")));
        assertClockFailure("466:59: number conversion failed: invalid numeric string",
                () -> Schedule.layout(Map.of("sessions", sessions), days, calendar("9:00", "9:bad")));
        var breaks = List.of(aBreak("09:05:bad", "10 minutes"));
        assertClockFailure("468:25: number conversion failed: invalid numeric string",
                () -> Schedule.layout(Map.of("sessions", sessions, "breaks", breaks), days, ONE_HOUR));
    }

    private static void assertClockFailure(String locationAndMessage, Runnable action) {
        var stderr = new ByteArrayOutputStream();
        try (var stream = new PrintStream(stderr, true, StandardCharsets.UTF_8)) {
            assertEquals(1, runScheduleCaller(action, stream));
        }
        assertEquals("runtime error at stdlib/dates.bas:" + locationAndMessage + "\n",
                stderr.toString(StandardCharsets.UTF_8));
    }

    private static int runScheduleCaller(Runnable action, PrintStream stderr) {
        try {
            action.run();
            return 0;
        } catch (GbError error) {
            assertEquals(1003, error.code());
            GbPrint.print(stderr, "runtime error at " + error.source() + ":" + error.line() + ":"
                    + error.column() + ": " + error.getMessage());
            return 1;
        }
    }

    private static void assertError(int line, int column, String message, Runnable action) {
        var error = assertThrows(GbError.class, action::run);
        assertEquals(message, error.getMessage());
        assertEquals(1003, error.code());
        assertEquals("stdlib/schedule.bas", error.source());
        assertEquals(line, error.line());
        assertEquals(column, error.column());
    }

    private static Map<String, Object> calendar(String open, String close) {
        return Dates.calendar(Map.of("hours", Map.of("open", open, "close", close)));
    }

    private static Map<String, Object> slot(String day, String start, String end) {
        return record("starts", parseCivil(day + " " + start + ":00"), "ends", parseCivil(day + " " + end + ":00"));
    }

    private static Map<String, Object> aBreak(String at, String length) {
        return record("at", at, "length", literal(length));
    }

    private static Map<String, Object> session(String name, String length) {
        return record("name", name, "length", literal(length));
    }
}
