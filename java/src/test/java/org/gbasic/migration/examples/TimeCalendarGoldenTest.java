package org.gbasic.migration.examples;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.gbasic.migration.runtime.GbCalendar;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TimeCalendarGoldenTest {
    @Test
    void datetimeArithmeticMatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/datetime_arithmetic_test.bas", DatetimeArithmeticTest::main);
    }

    @Test
    void datetimeExactComparisonMatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/datetime_exact_comparison_test.bas",
                DatetimeExactComparisonTest::main);
    }

    @Test
    void datetimeFieldsMatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/datetime_fields_test.bas", DatetimeFieldsTest::main);
    }

    @Test
    void datetimeIsoMatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/datetime_iso_test.bas", DatetimeIsoTest::main);
    }

    @Test
    void datetimeLayoutMatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/datetime_layout_test.bas", DatetimeLayoutTest::main);
    }

    @Test
    void selfCheckingHelpersReportMismatchesNamingBothSides() {
        String out = capture(() -> {
            DatetimeArithmeticTest.check("a", "x", "y");
            DatetimeFieldsTest.check("b", 1L, 2L);
            DatetimeIsoTest.check("c", true, false);
            DatetimeLayoutTest.check("d", "7", "07");
        });
        assertEquals("MISMATCH a: got x want y\nMISMATCH b: got 1 want 2\n"
                + "MISMATCH c: got true, want false\nMISMATCH d: got 7, want 07\n", out);
    }

    @Test
    void uniqueKeepsFirstOfEachExactValueAndTrimmedStripsAsciiSpace() {
        var day = GbCalendar.parseDate("2026-05-15");
        var stamp = GbCalendar.parseDate("2026-05-15 00:00:00");
        assertEquals(List.of(day, stamp), DatetimeExactComparisonTest.unique(
                List.of(day, stamp, GbCalendar.parseDate("2026-05-15"), stamp)));
        assertEquals("a b", DatetimeLayoutTest.trimmed("\t\n\u000b\f\r a b \r\n"));
        assertEquals("", DatetimeLayoutTest.trimmed("   "));
        assertEquals("\u00a0x", DatetimeLayoutTest.trimmed("\u00a0x "));
    }

    static String capture(Runnable body) {
        PrintStream saved = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        try {
            body.run();
        } finally {
            System.setOut(saved);
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }
}
