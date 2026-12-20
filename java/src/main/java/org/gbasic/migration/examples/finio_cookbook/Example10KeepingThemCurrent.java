package org.gbasic.migration.examples.finio_cookbook;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.stdlib.FinioAll;
import org.gbasic.migration.stdlib.FinioRegistry;
import org.gbasic.migration.stdlib.FinioWatch;

public final class Example10KeepingThemCurrent {
    private static final String SOURCE = "examples/finio_cookbook/10_keeping_them_current.bas";
    private static final String REFERENCE = "https://example.invalid/bai2-guide.pdf";
    private static final String WATCHING = "a change to the record-code table";
    private static final String ORIGINAL = "record codes 01 02 03 16 49 88 98 99";

    private Example10KeepingThemCurrent() {}

    public static void main(String[] args) {
        String today = "2026-09-16";

        GbPrint.print("-- the four findings");
        var baseline = FinioWatch.check(FinioWatch.source("document", Map.of("reference", REFERENCE, "watching", WATCHING)),
                Map.of("ok", true, "content", ORIGINAL), today);
        GbPrint.print("  " + field(baseline, "finding", 39, 28) + ": " + field(baseline, "means", 39, 54));

        var seen = FinioWatch.source("document", Map.of("reference", REFERENCE, "watching", WATCHING,
                "last_seen", field(baseline, "fingerprint", 44, 30)));
        var same = FinioWatch.check(seen, Map.of("ok", true, "content", ORIGINAL), today);
        GbPrint.print("  " + field(same, "finding", 47, 24) + " (nothing to report)");

        var moved = FinioWatch.check(seen, Map.of("ok", true, "content", "record codes 01 02 03 16 49 88 90 98 99"), today);
        GbPrint.print("  " + field(moved, "finding", 50, 25) + ": " + field(moved, "means", 50, 48));

        var gone = FinioWatch.check(seen, Map.of("ok", false, "message", "HTTP 403"), today);
        GbPrint.print("  " + field(gone, "finding", 53, 24) + " (" + field(gone, "why", 53, 48)
                + "): " + field(gone, "means", 53, 67));
        GbPrint.print("");

        Map<String, Map<String, Object>> log = Map.of();
        for (var n : List.of(GbNumber.integer(1), GbNumber.integer(2), GbNumber.integer(3), GbNumber.integer(4))) {
            log = FinioWatch.observe(log, Map.of("adapter", "aba.nacha", "revision", "unresolved",
                    "kind", "unknown_code", "detail", "service class 280", "where", "batch " + GbPrint.format(n), "seen", today));
        }
        log = FinioWatch.observe(log, Map.of("adapter", "bai2", "revision", "2", "kind", "unknown_code",
                "detail", "type code 921", "where", "row 14", "seen", today));

        GbPrint.print("-- what production could not explain");
        for (var observation : FinioWatch.observationsFor(log, "aba.nacha")) {
            GbPrint.print("  " + field(observation, "adapter", 70, 25) + ": "
                    + field(observation, "kind", 70, 44) + " " + field(observation, "detail", 70, 59)
                    + ", seen " + GbPrint.format(field(observation, "occurrences", 71, 38)) + " times");
            GbPrint.print("    examples: " + join(field(observation, "where", 72, 41), 72, 34));
        }
        GbPrint.print("");

        try {
            log = FinioWatch.observe(log, Map.of("adapter", "bai2", "revision", "2", "kind", "unknown_field",
                    "detail", "16,409,10000,,,ACME WIDGETS INC PAYROLL 021000021 ACCT 12345678901234/", "seen", today));
        } catch (GbError error) {
            GbPrint.print("-- a whole record offered as a token");
            GbPrint.print("  refused: " + error.getMessage());
        }
        GbPrint.print("");

        var entries = FinioRegistry.all(FinioAll.adapters());
        GbPrint.print("-- the review queue, a year from now");
        var queue = FinioWatch.reviewQueue(entries, log, "2027-10-01");
        for (var item : queue) {
            GbPrint.print("  " + field(item, "id", 95, 25) + "  (rank "
                    + GbPrint.format(field(item, "rank", 95, 51)) + ", " + field(item, "priority", 95, 69) + ")");
            GbPrint.print("    " + field(item, "why", 96, 27));
        }
        GbPrint.print("");

        var listed = new ArrayList<Object>();
        for (var item : queue) {
            listed.add(field(item, "id", 107, 25));
        }
        GbPrint.print("  formats in the registry: " + GbOps.count(entries, site(109, 51)));
        GbPrint.print("  formats in the queue:    " + GbOps.count(queue, site(110, 51)));
        for (var entry : entries) {
            if (!listed.contains(field(entry, "id", 112, 35))) {
                GbPrint.print("  absent: " + field(entry, "id", 113, 37)
                        + " (" + field(entry, "maintenance_priority", 113, 51) + ")");
            }
        }
    }

    private static GbOps.Site site(int line, int column) {
        return new GbOps.Site(SOURCE, line, column);
    }

    private static Object field(Object record, String key, int line, int column) {
        return GbOps.field(record, key, site(line, column));
    }

    private static String join(Object values, int line, int column) {
        return GbOps.iterable(values, site(line, column)).stream().map(GbPrint::format)
                .collect(Collectors.joining(", "));
    }
}
