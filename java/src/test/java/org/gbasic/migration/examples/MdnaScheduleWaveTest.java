package org.gbasic.migration.examples;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.examples.datetime_cookbook.Example09ConventionLayout;
import org.gbasic.migration.examples.datetime_cookbook.Example10AppointmentSlots;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.gbasic.migration.runtime.GbDuration.exactSeconds;
import static org.gbasic.migration.runtime.GbValues.record;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class MdnaScheduleWaveTest {
    private static final String SOURCE = "examples/mdna_sections_test.bas";
    private static final String FOLDER = "examples/fixtures/edgar/";
    private static final String NAME = "tenk_crox_2025_sample.htm";
    private static final String PRIOR_NAME = "tenk_crox_2024_sample.htm";
    private static final String FILING = "<p>ITEM 1A. Risk here ITEM 2. ITEM 7. Results today ITEM 8.</p>";
    private static final String TITLE = "== tenk_crox_2025_sample.htm ==\n";
    private static final String MDNA = "mdna [21 chars]: ITEM 7. Results today\n";
    private static final String RISK = "risk [18 chars]: ITEM 1A. Risk here\n";
    private static final String SUCCESS_TAIL = RISK + "== " + PRIOR_NAME + " ==\n" + MDNA + RISK
            + "== headerless synthetic ==\nmdna unknown? true\nrisk unknown? true\nwhole-doc fallback text len=51\n";

    @TempDir Path fixtureRoot;

    @Test
    void mdV01RealFilingsAndSyntheticFallback() throws IOException {
        GoldenTestSupport.assertStdout(SOURCE, MdnaSectionsTest::main, "ignored");
    }

    @Test
    void mdV02ExcerptPreservesTabsAndSkipsEmptyFields() {
        assertEquals("one two", MdnaSectionsTest.firstWords("  one\n  two three", 2));
        assertEquals("one\ttwo", MdnaSectionsTest.firstWords("one\ttwo", 12));
        assertEquals("", MdnaSectionsTest.firstWords("one", 0));
    }

    @Test
    void mdV03FirstFileMissing() {
        assertEquals(new Result("", missing("tenk_crox_2025_sample.htm"), 1), runMdna());
    }

    @Test
    void mdV04ReadsInOrderAndKeepsOutputBeforeRefusal() throws IOException {
        writeFixture(FILING);
        assertEquals(new Result(TITLE + MDNA + "risk [18 chars]: ITEM 1A. Risk here\n",
                missing("tenk_crox_2024_sample.htm"), 1), runMdna());

        writeFixture("<p>headerless</p>");
        assertEquals(new Result(TITLE, "runtime error at " + SOURCE + ":16:24: len expects string or array\n", 1),
                runMdna());

        writeFixture("<p>ITEM 7. Results today ITEM 8.</p>");
        assertEquals(new Result(TITLE + MDNA,
                "runtime error at " + SOURCE + ":17:24: len expects string or array\n", 1), runMdna());
    }

    @Test
    void mdV05LocatedBomWarningPrecedesSecondFileRefusal() throws IOException {
        String fixture = "\ufeff" + FILING + "\r\n";
        Path input = writeFixture(fixture);
        String warning = "warning: read_lines: the text begins with a UTF-8 byte-order mark "
                + "(EF BB BF, written by Windows tools before the first character); it was skipped at "
                + SOURCE + ":13:9 [2132]\n";
        assertEquals(new Result(TITLE + MDNA + "risk [18 chars]: ITEM 1A. Risk here\n",
                warning + missing("tenk_crox_2024_sample.htm"), 1), runMdna());
        assertEquals(fixture, Files.readString(input));
    }

    @Test
    void mdV06EmptyFileFailsBeforeHeading() throws IOException {
        writeFixture("");
        assertEquals(new Result("", "runtime error at examples/../stdlib/mdna.bas:33:9: xml: could not parse HTML\n", 1),
                runMdna());
    }

    @Test
    void mdV07OneOrBothBomsWarnOnceAtTheSharedReadSite() throws IOException {
        Path first = writeFixture("\ufeff" + FILING + "\r\n");
        Path second = Files.writeString(first.resolveSibling(PRIOR_NAME), FILING + "\r\n");
        String warning = "warning: read_lines: the text begins with a UTF-8 byte-order mark "
                + "(EF BB BF, written by Windows tools before the first character); it was skipped at "
                + SOURCE + ":13:9 [2132]\n";
        assertMdnaBytes(TITLE + MDNA + SUCCESS_TAIL, warning);
        Files.writeString(second, "\ufeff" + FILING + "\r\n");
        assertMdnaBytes(TITLE + MDNA + SUCCESS_TAIL, warning);
        Files.writeString(first, FILING + "\r\n");
        assertMdnaBytes(TITLE + MDNA + SUCCESS_TAIL, warning);
    }

    @Test
    void mdV08InvalidVisibleByteUsesHtmlFallback() throws IOException {
        writeMdnaBytes(FILING.replace("Results", "Résults"));
        assertMdnaBytes(TITLE + "mdna [21 chars]: ITEM 7. Résults today\n" + SUCCESS_TAIL, "");
    }

    @Test
    void mdV09InvalidCommentByteIsNotPrintedOrRefused() throws IOException {
        writeMdnaBytes("<!-- ÿ -->" + FILING);
        assertMdnaBytes(TITLE + MDNA + SUCCESS_TAIL, "");
    }

    @Test
    void mdV10DeclaredWindows1252BytePrintsEuro() throws IOException {
        writeMdnaBytes("<meta charset=windows-1252>" + FILING.replace("Results", "Results\u0080"));
        assertMdnaBytes(TITLE + "mdna [22 chars]: ITEM 7. Results€ today\n" + SUCCESS_TAIL, "");
    }

    private void writeMdnaBytes(String input) throws IOException {
        Path first = writeFixture("");
        Files.write(first, (input + "\r\n").getBytes(StandardCharsets.ISO_8859_1));
        Files.writeString(first.resolveSibling(PRIOR_NAME), FILING + "\r\n");
    }

    private void assertMdnaBytes(String expectedOut, String expectedErr) {
        var stdout = new ByteArrayOutputStream();
        var stderr = new ByteArrayOutputStream();
        try (var out = new PrintStream(stdout, true, StandardCharsets.UTF_8);
             var err = new PrintStream(stderr, true, StandardCharsets.UTF_8)) {
            assertEquals(0, MdnaSectionsTest.run(fixtureRoot, out, err));
        }
        assertArrayEquals(expectedOut.getBytes(StandardCharsets.UTF_8), stdout.toByteArray());
        assertArrayEquals(expectedErr.getBytes(StandardCharsets.UTF_8), stderr.toByteArray());
    }

    @Test
    void stV01ChecksComputedScheduleAndSlotGrid() throws IOException {
        GoldenTestSupport.assertStdout("examples/schedule_test.bas", ScheduleTest::main, "ignored");
    }

    @Test
    void stV02CheckUsesRenderedEqualityAndReturnsExactZero() {
        var stdout = new ByteArrayOutputStream();
        try (var out = new PrintStream(stdout, true, StandardCharsets.UTF_8)) {
            var zero = ScheduleTest.check(out, "same", GbNumber.integer(2), "2");
            assertEquals(GbNumber.Kind.INTEGER, zero.kind());
            assertEquals("0", zero.toString());
            assertEquals("0", ScheduleTest.check(out, "different", true, false).toString());
        }
        assertEquals("ok same\nMISMATCH different: got true want false\n", stdout.toString(StandardCharsets.UTF_8));
    }

    @Test
    void stV03ChecksDetectIndependentViolationsAndAcceptTouchingEndpoints() {
        var plan = List.of(record("name", "X", "length", exactSeconds(3600)));
        assertEquals(new ScheduleTest.Properties(true, true, true), ScheduleTest.sessionProperties(
                List.of(interval("X", "11:00", "12:00"), interval("X", "13:00", "14:00")), plan));
        assertEquals(new ScheduleTest.Properties(true, false, true),
                ScheduleTest.sessionProperties(List.of(interval("X", "08:30", "09:30")), plan));
        assertEquals(new ScheduleTest.Properties(true, true, false),
                ScheduleTest.sessionProperties(List.of(interval("X", "11:30", "12:30")), plan));
        assertEquals(new ScheduleTest.Properties(false, true, true),
                ScheduleTest.sessionProperties(List.of(interval("other", "10:00", "11:00")), plan));
        assertEquals(false, ScheduleTest.slotSpans(List.of(interval("slot", "09:00", "09:19")), exactSeconds(1200)));
    }

    @Test
    void clV01LayoutRollsWholeSessionAndReportsImpossibleOneLast() throws IOException {
        GoldenTestSupport.assertStdout("examples/datetime_cookbook/09_convention_layout.bas",
                Example09ConventionLayout::main, "ignored");
    }

    @Test
    void asV01SlotsExcludeLunchAndStopBeforeClose() throws IOException {
        GoldenTestSupport.assertStdout("examples/datetime_cookbook/10_appointment_slots.bas",
                Example10AppointmentSlots::main, "ignored");
    }

    private static Map<String, Object> interval(String name, String start, String end) {
        return record("name", name, "starts", GbDateTime.parseCivil("2026-08-17 " + start + ":00"),
                "ends", GbDateTime.parseCivil("2026-08-17 " + end + ":00"));
    }

    private Path writeFixture(String html) throws IOException {
        Path target = fixtureRoot.resolve(FOLDER).resolve(NAME);
        Files.createDirectories(target.getParent());
        return Files.writeString(target, html);
    }

    private static String missing(String name) {
        return "runtime error at " + SOURCE + ":13:9: could not read file: "
                + FOLDER + name + " (No such file or directory)\n";
    }

    private record Result(String stdout, String stderr, int status) {}

    private Result runMdna() {
        var stdout = new ByteArrayOutputStream();
        var stderr = new ByteArrayOutputStream();
        try (var out = new PrintStream(stdout, true, StandardCharsets.UTF_8);
             var err = new PrintStream(stderr, true, StandardCharsets.UTF_8)) {
            int status = MdnaSectionsTest.run(fixtureRoot, out, err);
            return new Result(stdout.toString(StandardCharsets.UTF_8), stderr.toString(StandardCharsets.UTF_8), status);
        }
    }
}
