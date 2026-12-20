package org.gbasic.migration.examples.finio_tutorial;

import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Finio;
import org.gbasic.migration.stdlib.FinioAll;
import org.gbasic.migration.stdlib.FinioRegistry;
import org.gbasic.migration.stdlib.FinioWatch;

/** Converted from examples/finio_tutorial/04_counting_what_you_cannot_explain.bas. */
public final class Example04CountingWhatYouCannotExplain {
    static final String DEFAULT_DIR = "tests/finio/foreign/";
    private static final List<String> UNEXPLAINED =
            List.of("unknown_transaction_code", "unsupported_batch_kind", "non_ascii");

    private Example04CountingWhatYouCannotExplain() {}

    public static void main(String[] args) {
        Path root = Path.of(System.getProperty("gbasic.repo.root", ""));
        try {
            run(root.resolve(DEFAULT_DIR), "2026-09-16", "2027-10-01");
        } catch (Finio.FileException e) {
            throw new UncheckedIOException(e);
        }
    }

    @SuppressWarnings("unchecked")
    static void run(Path directory, String today, String reviewDate) throws Finio.FileException {
        Finio.Registry reg = FinioAll.registry();
        Finio.Scan found = Finio.scan(reg, directory);

        Map<String, Map<String, Object>> log = Map.of();
        for (Path path : found.files()) {
            if (found.unknown().contains(path)) {
                continue;
            }
            Finio.Document doc = Finio.readFile(reg, path, Map.of());
            for (Map<String, Object> issue : Finio.validate(reg, doc)) {
                String code = (String) issue.get("code");
                if (UNEXPLAINED.contains(code)) {
                    String kind = "non_ascii".equals(code) ? "unexpected_length" : "unknown_code";
                    Map<String, Object> obs = new LinkedHashMap<>();
                    obs.put("adapter", doc.adapter());
                    obs.put("revision", GbPrint.format(doc.revision()));
                    obs.put("kind", kind);
                    obs.put("detail", code + " " + GbPrint.format(issue.get("found")));
                    obs.put("where", path.getFileName().toString());
                    obs.put("seen", today);
                    log = FinioWatch.observe(log, obs);
                }
            }
        }

        GbPrint.print("what this adapter could not explain, across the whole drop:");
        for (Map<String, Object> o : FinioWatch.observationsFor(log, "aba.nacha")) {
            List<?> where = (List<?>) o.get("where");
            String joined = where.stream().map(GbPrint::format).collect(Collectors.joining(", "));
            GbPrint.print("  " + o.get("detail") + "   seen " + GbPrint.format(o.get("occurrences"))
                    + "x in " + joined);
        }
        GbPrint.print("");

        List<Map<String, Object>> entries = FinioRegistry.all(FinioAll.adapters());
        GbPrint.print("the review queue a year from now, ranked:");
        for (Map<String, Object> q : FinioWatch.reviewQueue(entries, log, reviewDate)) {
            if (positive(q.get("occurrences"))) {
                GbPrint.print("  " + q.get("id") + "  rank " + GbPrint.format(q.get("rank")));
                GbPrint.print("    " + q.get("why"));
            }
        }
        GbPrint.print("");
        GbPrint.print("Nothing here modifies an adapter. A check produces WORK, never a");
        GbPrint.print("patch: a process that edited the reader would silently change how a");
        GbPrint.print("file written in 2019 is read, and a source tripwire enforces that.");
    }

    private static boolean positive(Object value) {
        if (value instanceof GbNumber n) {
            return n.compare(GbNumber.integer(0)) == GbNumber.Order.GREATER;
        }
        if (value instanceof Number n) {
            return n.longValue() > 0;
        }
        return false;
    }
}
