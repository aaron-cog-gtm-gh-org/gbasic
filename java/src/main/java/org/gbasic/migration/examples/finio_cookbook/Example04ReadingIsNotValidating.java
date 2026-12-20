package org.gbasic.migration.examples.finio_cookbook;

import java.nio.file.Path;
import java.util.List;

import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Finio;
import org.gbasic.migration.stdlib.FinioAll;

import static org.gbasic.migration.examples.finio_cookbook.Example01ReadingAFile.NACHA;
import static org.gbasic.migration.examples.finio_cookbook.Example01ReadingAFile.add;
import static org.gbasic.migration.examples.finio_cookbook.Example01ReadingAFile.fields;
import static org.gbasic.migration.examples.finio_cookbook.Example01ReadingAFile.launch;
import static org.gbasic.migration.examples.finio_cookbook.Example01ReadingAFile.readFile;

/** Port of examples/finio_cookbook/04_reading_is_not_validating.bas. */
public final class Example04ReadingIsNotValidating {
    private Example04ReadingIsNotValidating() {}

    private static final String SOURCE = "examples/finio_cookbook/04_reading_is_not_validating.bas";

    public static void main(String[] args) {
        launch(() -> run(Path.of("")));
    }

    static void run(Path cwd) {
        var registry = FinioAll.registry();
        for (String name : List.of("payroll.ach", "bad_total.ach")) {
            var doc = readFile(registry, cwd, (String) add(NACHA, name, at(27, 57)));
            var issues = Finio.validate(registry, doc);
            GbPrint.print(name);
            GbPrint.print(add("  records read:  ", GbPrint.format(GbOps.count(
                    GbOps.field(fields(doc), "records", at(30, 54)), at(30, 45))), at(30, 36)));
            GbPrint.print(add("  issues found:  ", GbPrint.format(GbOps.count(issues, at(31, 45))), at(31, 36)));
            for (var issue : issues) {
                Object where = "";
                if (GbOps.condition(issue.containsKey("record"), at(34, 13))) {
                    where = add(" (record ", GbPrint.format(GbOps.field(issue, "record", at(35, 47))), at(35, 37));
                    where = add(where, ")", at(35, 56));
                }
                Object line = add("    ", GbOps.field(issue, "severity", at(37, 30)), at(37, 27));
                line = add(line, " ", at(37, 40));
                line = add(line, GbOps.field(issue, "code", at(37, 49)), at(37, 46));
                GbPrint.print(add(line, where, at(37, 55)));
                GbPrint.print(add("      ", GbOps.field(issue, "message", at(38, 32)), at(38, 29)));
            }
            GbPrint.print("");
        }

        var adapter = Finio.findAdapter(registry, "aba.nacha");
        GbPrint.print(add("aba.nacha declares a validator: ", GbPrint.format(adapter.validate() != null), at(48, 47)));
    }

    private static GbOps.Site at(int line, int column) {
        return new GbOps.Site(SOURCE, line, column);
    }
}
