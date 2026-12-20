package org.gbasic.migration.examples.datetime_cookbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class DatetimeCookbookGoldenTest {
    @Test
    void datesAndDurationsMatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/datetime_cookbook/01_dates_and_durations.bas",
                Example01DatesAndDurations::main);
    }

    @Test
    void componentsMatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/datetime_cookbook/02_components.bas", Example02Components::main);
    }

    @Test
    void durationAlgebraMatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/datetime_cookbook/03_duration_algebra.bas",
                Example03DurationAlgebra::main);
    }

    // D06-V01–V02: 06_date_expressions.bas:9-39
    @Test
    void dateExpressionsMatchesGolden() throws IOException {
        assertOutput("06_date_expressions", Example06DateExpressions::main);
    }

    // D07-V01–V04: 07_recurring_schedules.bas:9-49
    @Test
    void recurringSchedulesMatchesGolden() throws IOException {
        assertOutput("07_recurring_schedules", Example07RecurringSchedules::main);
    }

    // D08-V01–V02: 08_mutual_calendars.bas:9-32
    @Test
    void mutualCalendarsMatchesGolden() throws IOException {
        assertOutput("08_mutual_calendars", Example08MutualCalendars::main);
    }

    // D11-V01–V02: 11_timezones_at_the_edges.bas:10-44
    @Test
    void timezonesAtTheEdgesMatchesGolden() throws IOException {
        assertOutput("11_timezones_at_the_edges", Example11TimezonesAtTheEdges::main);
    }

    // D12-V01–V02: 12_sla_clocks.bas:9-35
    @Test
    void slaClocksMatchesGolden() throws IOException {
        assertOutput("12_sla_clocks", Example12SlaClocks::main);
    }

    private static synchronized void assertOutput(String name, Consumer<String[]> main) throws IOException {
        ByteArrayOutputStream stderr = new ByteArrayOutputStream();
        PrintStream previous = System.err;
        try (PrintStream capture = new PrintStream(stderr, true, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            GoldenTestSupport.assertStdout("examples/datetime_cookbook/" + name + ".bas", main, "ignored");
        } finally {
            System.setErr(previous);
        }
        assertArrayEquals(new byte[0], stderr.toByteArray(), () -> "unexpected stderr for " + name);
    }
}
