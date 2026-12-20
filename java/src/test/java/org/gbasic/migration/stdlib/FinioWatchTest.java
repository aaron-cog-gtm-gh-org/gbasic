package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.record;
import static org.gbasic.migration.stdlib.FinioWatch.*;
import static org.junit.jupiter.api.Assertions.*;

class FinioWatchTest {
    private static final String TODAY = "today";
    private static final String SEEN = "2026-08-10";
    private static final String KEY = "due/r/unknown_code/é";
    private static final String PATH = "stdlib/finio_watch.bas";

    @Test
    void nativeTranscriptMatchesByteForByte() throws IOException {
        var fixture = Path.of(System.getProperty("gbasic.repo.root"), "java/src/test/resources/finio-watch.stdout");
        GoldenTestSupport.assertStdoutAgainst(fixture, args -> {
            GbPrint.print(sourceKinds());
            GbPrint.print(findingKinds());
            GbPrint.print(observationKinds());
            GbPrint.print(maxDetailBytes());
            var src = source("document", record("reference", "catalogue", "watching", "new edition"));
            GbPrint.print(src);
            GbPrint.print(check(src, record("ok", true, "content", ""), TODAY));
            var base = check(src, record("ok", true, "content", "é😀"), TODAY);
            GbPrint.print(base);
            var seen = source("document", record("reference", src.get("reference"), "watching", src.get("watching"),
                    "last_seen", base.get("fingerprint"), "last_checked", "yesterday"));
            GbPrint.print(seen);
            GbPrint.print(check(seen, record("ok", true, "content", "é😀"), TODAY));
            GbPrint.print(check(seen, record("ok", true, "content", "é😁"), TODAY));
            GbPrint.print(check(seen, record("ok", false), TODAY));
            GbPrint.print(check(seen, record("ok", false, "message", "HTTP 403"), TODAY));
            var obs = observationInput();
            var log = observe(Map.of(), obs);
            obs.put("seen", "2026-08-09");
            obs.put("where", "first");
            log = observe(log, obs);
            obs.put("seen", "2026-08-11");
            log = observe(log, obs);
            obs.put("where", "second");
            log = observe(log, obs);
            log = observe(log, record("adapter", "later", "revision", "r", "kind", "unexpected_length", "detail", 7, "seen", SEEN));
            log = observe(log, record("adapter", "later", "revision", "r", "kind", "unknown_field", "detail", "skipped", "seen", SEEN));
            GbPrint.print(log);
            GbPrint.print(observationsFor(log, "due"));
            var entries = List.of(record("id", "due", "next_review_due", "2026-09-15"),
                    record("id", "later", "next_review_due", "2027-09-15"),
                    record("id", "missing", "maintenance_priority", "active"),
                    record("id", "dormant", "maintenance_priority", "dormant", "next_review_due", "2020-01-01"));
            GbPrint.print(due(entries, "2026-09-15"));
            GbPrint.print(reviewQueue(entries, log, "2026-09-15"));
        });
    }

    @Test
    void sourceAndCheckValidationMatchNativeOrderAndLocations() {
        error(2000, 43, 9, "finio_watch.source: '1' is not one of version_catalogue, document, changelog, registry_page",
                () -> source(1, 2));
        error(2000, 330, 9, "finio_watch.source(document) expects a record", () -> source("document", 1));
        error(2000, 334, 13, "finio_watch.source(changelog): unknown field 'hostname' (known: reference, watching, last_seen, last_checked)",
                () -> source("changelog", record("hostname", "catalogue", "another", 1)));
        error(2000, 342, 9, "finio_watch.source requires 'reference'", () -> source("document", Map.of()));
        error(2000, 342, 9, "finio_watch.source requires 'watching'", () -> source("document", record("reference", "catalogue")));
        var src = source("document", record("reference", "catalogue", "watching", "new edition", "last_seen", UNKNOWN));
        error(2000, 342, 9, "finio_watch.check observed requires 'ok'", () -> check(src, Map.of(), TODAY));
        error(2000, 342, 9, "finio_watch.check observed requires 'content'", () -> check(src, record("ok", true), TODAY));
        error(1003, 110, 5, "byte_count: argument must be a string", () -> check(src, record("ok", 1, "content", 5), TODAY));
        error(1003, 75, 5, "unknown cannot be used as a condition", () -> check(src, record("ok", UNKNOWN), TODAY));
        error(1003, 75, 11, "money comparison requires money values",
                () -> check(src, record("ok", Money.of("USD", "1")), TODAY));
        error(1003, 90, 5, "unknown cannot be used as a condition", () -> check(src, record("ok", true, "content", "A"), TODAY));
        error(1003, 77, 32, "unknown record field: reference", () -> check(Map.of(), record("ok", false), TODAY));
        assertSame(NOTHING, check(src, record("ok", "true", "content", 5, "message", NOTHING), TODAY).get("why"));
        var plain = source("registry_page", record("reference", "r", "watching", "w"));
        assertEquals("6:039d63cc", check(plain, record("ok", GbNumber.parse("0.999999999999999999"),
                "content", new Finio.Raw("é😀")), TODAY).get("fingerprint"));
    }

    @Test
    void observationCapsBytesAndPreservesOriginalValues() {
        var input = observationInput();
        for (Object accepted : List.of("é".repeat(32), "", 123, UNKNOWN)) {
            input.put("detail", accepted);
            assertEquals(input, observation(input));
            assertSame(accepted, observation(input).get("detail"));
        }
        input.put("detail", "é".repeat(33));
        error(2000, 163, 9, "finio_watch.observation: the detail is 66 bytes and an observation records a TOKEN, not content "
                + "(limit 64). §9: observations record tokens and locations, never the content of a customer record.",
                () -> observation(input));
        input.put("kind", "oops");
        error(2000, 160, 9, "finio_watch.observation: 'oops' is not one of unknown_code, unknown_field, "
                + "unexpected_length, unparsed_region, contradictory_context", () -> observation(input));
        input.remove("seen");
        error(2000, 342, 9, "finio_watch.observation requires 'seen'", () -> observation(input));
        input.put("amount", 123);
        error(2000, 334, 13, "finio_watch.observation: unknown field 'amount' (known: adapter, revision, kind, detail, where, seen)",
                () -> observation(input));
    }

    @Test
    void observationKeepsFirstFiveDistinctLocationsAndSlashKeyCollisions() {
        var input = observationInput();
        var empty = observe(Map.of(), input);
        var log = empty;
        for (Object where : List.of(UNKNOWN, UNKNOWN, 1, true, "third", "fourth", "fifth", "ignored")) {
            input.put("where", where);
            log = observe(log, input);
        }
        assertEquals(List.of(UNKNOWN, 1, "third", "fourth", "fifth"), log.get(KEY).get("where"));
        assertEquals("9", GbPrint.format(log.get(KEY).get("occurrences")));
        assertEquals(List.of(), empty.get(KEY).get("where"));
        assertEquals(List.of(), observationsFor(log, "missing"));
        assertEquals(List.of(), observationsFor(Map.of(), "due"));
        var first = record("adapter", "x/y", "revision", "z", "kind", "unknown_field", "detail", "k", "seen", SEEN);
        var second = record("adapter", "x", "revision", "y/z", "kind", "unknown_field", "detail", "k", "seen", SEEN);
        var collision = observe(observe(Map.of(), first), second);
        assertEquals(1, collision.size());
        assertEquals("x/y", collision.get("x/y/z/unknown_field/k").get("adapter"));
        input.put("seen", UNKNOWN);
        error(1003, 181, 9, "unknown cannot be used as a condition", () -> observe(empty, input));
        error(1003, 211, 9, "unknown cannot be used as a condition",
                () -> observationsFor(Map.of("a", record("adapter", UNKNOWN)), "a"));
        input.put("seen", 1);
        error(1003, 181, 19, "a string and a number have no order; = and != answer, the ordering operators do not",
                () -> observe(empty, input));
        input.put("seen", SEEN);
        var malformed = record("occurrences", 1, "first_seen", SEEN, "last_seen", SEEN);
        error(1003, 190, 39, "unknown record field: where", () -> observe(Map.of(KEY, malformed), input));
        malformed.put("where", 4);
        error(1003, 190, 47, "count: argument must be a string, array, or record",
                () -> observe(Map.of(KEY, malformed), input));
    }

    @Test
    void dueComparesTextButReturnsOriginalValuesAndSkipsIrrelevantIds() {
        var entries = List.of(record("id", "a", "next_review_due", UNKNOWN), record("id", "b", "next_review_due", NOTHING),
                record("maintenance_priority", "dormant"), record("next_review_due", "😀"));
        assertEquals(List.of(record("id", "a", "due", UNKNOWN, "priority", "periodic"),
                record("id", "b", "due", NOTHING, "priority", "periodic")), due(entries, "z"));
        assertEquals(List.of(), due(List.of(), TODAY));
        assertEquals(List.of(), due(List.of(record("next_review_due", "😀")), "\uE000"));
        error(1003, 240, 36, "unknown record field: id", () -> due(List.of(Map.of()), TODAY));
        error(1003, 234, 9, "unknown cannot be used as a condition",
                () -> due(List.of(record("id", "a", "maintenance_priority", UNKNOWN)), TODAY));
    }

    @Test
    void queueKeepsDueDuplicatesAndUsesFirstUnscheduledRow() {
        var entries = List.of(record("id", "a"), record("id", "a"), record("id", "zero"),
                record("id", "d", "maintenance_priority", "dormant"));
        var log = record("a1", record("adapter", "a", "occurrences", GbNumber.parse("1.2")),
                "d1", record("adapter", "d", "occurrences", 2),
                "a2", record("adapter", "a", "occurrences", GbNumber.parse("1.1")),
                "d2", record("adapter", "d", "occurrences", 10),
                "zero", record("adapter", "zero", "occurrences", 0));
        var queue = reviewQueue(entries, rows(log), TODAY);
        assertEquals(List.of("a", "a", "d", "zero"), queue.stream().map(row -> row.get("id")).toList());
        assertEquals(List.of("2.3", "2.3", "2", "0"), queue.stream().map(row -> GbPrint.format(row.get("occurrences"))).toList());
        assertEquals(List.of("4", "4", "4", "1"), queue.stream().map(row -> GbPrint.format(row.get("rank"))).toList());
        assertEquals("review is due", queue.get(3).get("why"));
        assertEquals(List.of(), reviewQueue(List.of(), Map.of(), TODAY));
        assertSame(UNKNOWN, reviewQueue(List.of(), Map.of("a", record("adapter", "a", "occurrences", UNKNOWN)), TODAY).get(0).get("rank"));
        error(1003, 285, 63, "unknown record field: occurrences",
                () -> reviewQueue(List.of(), Map.of("a", record("adapter", "a")), TODAY));
        error(1003, 313, 17, "unknown cannot be used as a condition",
                () -> reviewQueue(List.of(), rows(record("a", record("adapter", "a", "occurrences", UNKNOWN),
                        "b", record("adapter", "b", "occurrences", 1))), TODAY));
    }

    @Test
    void warningsAndApproximateResultsMatchNative() {
        var warnings = new ArrayList<String>();
        var maximum = record("adapter", "a", "occurrences", Long.MAX_VALUE);
        var log = Map.of(KEY, record("occurrences", Long.MAX_VALUE, "first_seen", SEEN, "last_seen", SEEN));
        var updated = observe(log, observationInput(), warnings::add);
        assertEquals("9.223372036854776e+18", GbPrint.format(updated.get(KEY).get("occurrences")));
        var unscheduled = reviewQueue(List.of(), Map.of("a", maximum), TODAY, warnings::add);
        assertEquals("9.223372036854776e+18", GbPrint.format(unscheduled.get(0).get("rank")));
        var due = reviewQueue(List.of(record("id", "a")), rows(record("a", maximum,
                "b", record("adapter", "a", "occurrences", 1))), TODAY, warnings::add);
        assertEquals("9.223372036854776e+18", GbPrint.format(due.get(0).get("occurrences")));
        assertEquals(List.of(), observationsFor(Map.of("a", record("adapter", 12)), "12", warnings::add));
        assertEquals(List.of(overflow("180:39"), overflow("286:35"), overflow("259:27"),
                "warning: the number 12 and the text \"12\" are not equal, since text is never a number; convert one side "
                        + "with number() or {number} to compare them as numbers at " + PATH + ":211:27 [2122]"), warnings);
    }

    private static String overflow(String location) {
        return "warning: this sum of two exact integers does not fit a whole number the runtime can hold, "
                + "so the answer is approximate from here on at " + PATH + ":" + location + " [2112]";
    }

    private static Map<String, Object> observationInput() {
        return record("adapter", "due", "revision", "r", "kind", "unknown_code", "detail", "é", "seen", SEEN);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Map<String, ?>> rows(Map<String, Object> records) {
        var out = new LinkedHashMap<String, Map<String, ?>>();
        records.forEach((key, value) -> out.put(key, (Map<String, ?>) value));
        return out;
    }

    private static void error(long code, long line, long col, String message, Executable fn) {
        var error = assertThrows(GbError.class, fn);
        assertEquals(code, error.code());
        assertEquals(PATH, error.source());
        assertEquals(line, error.line());
        assertEquals(col, error.column());
        assertEquals(message, error.getMessage());
        assertEquals(0, error.getStackTrace().length);
    }
}
