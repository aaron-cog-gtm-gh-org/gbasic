package org.gbasic.migration.examples.finio_tutorial;

import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Finio;
import org.gbasic.migration.stdlib.FinioAll;

/** Converted from examples/finio_tutorial/02_which_ones_can_you_trust.bas. */
public final class Example02WhichOnesCanYouTrust {
    static final String DEFAULT_DIR = "tests/finio/foreign/";

    private Example02WhichOnesCanYouTrust() {}

    public static void main(String[] args) {
        Path root = Path.of(System.getProperty("gbasic.repo.root", ""));
        try {
            run(root.resolve(DEFAULT_DIR));
        } catch (Finio.FileException e) {
            throw new UncheckedIOException(e);
        }
    }

    static void run(Path directory) throws Finio.FileException {
        Finio.Registry reg = FinioAll.registry();
        Finio.Scan found = Finio.scan(reg, directory);

        int clean = 0;
        int totalIssues = 0;
        for (Path path : found.files()) {
            if (found.unknown().contains(path)) {
                continue;
            }
            Finio.Document doc = Finio.readFile(reg, path, Map.of());
            List<Map<String, Object>> issues = Finio.validate(reg, doc);
            totalIssues += issues.size();
            String mark = "  ";
            if (issues.isEmpty()) {
                clean++;
                mark = "ok";
            }
            List<?> records = (List<?>) doc.records();
            GbPrint.print(mark + "  " + path.getFileName().toString()
                    + "   " + GbPrint.format(records.size()) + " records"
                    + ",  issues " + GbPrint.format(issues.size()));
        }
        GbPrint.print("");
        GbPrint.print(GbPrint.format(clean) + " of 10 validate completely clean; "
                + GbPrint.format(totalIssues) + " issues in all");
        GbPrint.print("");

        Map<String, Integer> byCode = new LinkedHashMap<>();
        for (Path path : found.files()) {
            if (found.unknown().contains(path)) {
                continue;
            }
            Finio.Document doc = Finio.readFile(reg, path, Map.of());
            for (Map<String, Object> issue : Finio.validate(reg, doc)) {
                String code = (String) issue.get("code");
                byCode.merge(code, 1, Integer::sum);
            }
        }

        GbPrint.print("what kind of thing is wrong:");
        for (Map.Entry<String, Integer> entry : byCode.entrySet()) {
            GbPrint.print("  " + entry.getKey() + "   " + GbPrint.format(entry.getValue()));
        }
    }
}
