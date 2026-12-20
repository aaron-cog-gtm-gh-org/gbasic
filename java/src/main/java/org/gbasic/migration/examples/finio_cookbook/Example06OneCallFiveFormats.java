package org.gbasic.migration.examples.finio_cookbook;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbFs;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.stdlib.FinioAll;

import static org.gbasic.migration.examples.finio_cookbook.Example01ReadingAFile.PAYROLL;
import static org.gbasic.migration.examples.finio_cookbook.Example01ReadingAFile.add;
import static org.gbasic.migration.examples.finio_cookbook.Example01ReadingAFile.fields;
import static org.gbasic.migration.examples.finio_cookbook.Example01ReadingAFile.launch;
import static org.gbasic.migration.examples.finio_cookbook.Example01ReadingAFile.readFile;

/** Port of examples/finio_cookbook/06_one_call_five_formats.bas. */
public final class Example06OneCallFiveFormats {
    private Example06OneCallFiveFormats() {}

    private static final String SOURCE = "examples/finio_cookbook/06_one_call_five_formats.bas";

    public static void main(String[] args) {
        launch(() -> run(Path.of("")));
    }

    static void run(Path cwd) {
        var registry = FinioAll.registry();
        for (String path : List.of(PAYROLL, "tests/finio/bai2/statement.bai",
                "tests/finio/camt/statement.xml", "tests/finio/ofx/statement_v1.ofx",
                "tests/finio/pain/payments.xml")) {
            Map<String, Object> doc;
            try {
                doc = fields(readFile(registry, cwd, path));
            } catch (GbRuntimeException error) {
                throw error.addCallerFrame(new GbRuntimeException.Frame("main", null, SOURCE, 29, 9));
            }
            var kinds = new ArrayList<>();
            for (Object row : GbOps.iterable(GbOps.field(doc, "records", at(31, 26)), at(31, 9))) {
                if (GbOps.condition(!kinds.contains(GbOps.field(row, "kind", at(32, 37))), at(32, 13))) {
                    kinds.add(GbOps.field(row, "kind", at(33, 32)));
                }
            }
            GbPrint.print(GbFs.fileName(path));
            Object adapter = add("  adapter        ", GbOps.field(doc, "adapter", at(37, 41)), at(37, 36));
            adapter = add(adapter, " (", at(37, 50));
            adapter = add(adapter, GbOps.field(doc, "classification", at(37, 62)), at(37, 57));
            GbPrint.print(add(adapter, ")", at(37, 78)));
            GbPrint.print(add("  revision       ", GbPrint.format(GbOps.field(doc, "revision", at(38, 48))), at(38, 36)));
            GbPrint.print(add("  records        ", GbPrint.format(GbOps.count(
                    GbOps.field(doc, "records", at(39, 54)), at(39, 45))), at(39, 36)));
            GbPrint.print(add("  record kinds   ", GbText.join(kinds, ", "), at(40, 36)));
            var entities = (Map<?, ?>) GbOps.field(doc, "entities", at(41, 51));
            GbPrint.print(add("  entities       ", GbText.join(List.copyOf(entities.keySet()), ", "), at(41, 36)));
            GbPrint.print(add("  byte fidelity  ", GbPrint.format(GbOps.field(doc, "byte_fidelity", at(42, 48))),
                    at(42, 36)));
            GbPrint.print("");
        }
    }

    private static GbOps.Site at(int line, int column) {
        return new GbOps.Site(SOURCE, line, column);
    }
}
