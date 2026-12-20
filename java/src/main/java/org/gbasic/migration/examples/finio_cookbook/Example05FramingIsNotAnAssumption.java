package org.gbasic.migration.examples.finio_cookbook;

import java.nio.file.Path;
import java.util.List;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.stdlib.FinioAll;

import static org.gbasic.migration.examples.finio_cookbook.Example01ReadingAFile.NACHA;
import static org.gbasic.migration.examples.finio_cookbook.Example01ReadingAFile.add;
import static org.gbasic.migration.examples.finio_cookbook.Example01ReadingAFile.fields;
import static org.gbasic.migration.examples.finio_cookbook.Example01ReadingAFile.launch;
import static org.gbasic.migration.examples.finio_cookbook.Example01ReadingAFile.readFile;
import static org.gbasic.migration.examples.finio_cookbook.Example01ReadingAFile.readRaw;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

/** Port of examples/finio_cookbook/05_framing_is_not_an_assumption.bas. */
public final class Example05FramingIsNotAnAssumption {
    private Example05FramingIsNotAnAssumption() {}

    private static final String SOURCE = "examples/finio_cookbook/05_framing_is_not_an_assumption.bas";

    public static void main(String[] args) {
        launch(() -> run(Path.of("")));
    }

    static void run(Path cwd) {
        var registry = FinioAll.registry();
        for (String name : List.of("payroll.ach", "blocked.ach", "crlf.ach")) {
            var raw = readRaw(cwd, (String) add(NACHA, name, at(30, 40)), at(31, 9));
            Object newlines = GbOps.arithmetic(GbOps.Arithmetic.SUBTRACT,
                    GbOps.count(GbText.split(GbText.decodeUtf8(raw.bytes()), GbText.chr(10)), at(32, 20)),
                    GbNumber.integer(1), at(32, 48));

            var doc = fields(readFile(registry, cwd, (String) add(NACHA, name, at(34, 57))));
            Object credits = creditCents(GbOps.field(doc, "records", at(36, 26)));

            GbPrint.print(name);
            GbPrint.print(add("  newlines in the file:  ", GbPrint.format(newlines), at(45, 44)));
            var source = GbOps.field(doc, "source", at(46, 49));
            GbPrint.print(add("  framing recognised:    ", GbOps.field(source, "framing", at(46, 56)), at(46, 44)));
            GbPrint.print(add("  records read:          ", GbPrint.format(GbOps.count(
                    GbOps.field(doc, "records", at(47, 62)), at(47, 53))), at(47, 44)));
            GbPrint.print(add("  credits, in cents:     ", GbPrint.format(credits), at(48, 44)));
            GbPrint.print("");
        }

        GbPrint.print("");
        GbPrint.print("Same file, three framings, one answer.");
        GbPrint.print("A reader that assumed newlines would read the blocked file as one");
        GbPrint.print("94*140-byte record. Here it would not get that far: framing is");
        GbPrint.print("decided once, and recognition goes through the same decision, so");
        GbPrint.print("such a reader refuses the file rather than misreading it.");
    }

    static Object creditCents(Object records) {
        Object credits = GbNumber.integer(0);
        for (Object row : GbOps.iterable(records, at(36, 9))) {
            Object entry = GbOps.compare(GbOps.Comparison.EQ,
                    GbOps.field(row, "kind", at(37, 17)), "entry_detail", at(37, 23));
            if (entry != UNKNOWN && !GbOps.condition(entry, at(37, 40))) continue;
            Object amount = GbOps.field(GbOps.field(row, "fields", at(37, 45)), "amount", at(37, 52));
            Object ok = GbOps.compare(GbOps.Comparison.EQ,
                    GbOps.field(amount, "status", at(37, 59)), "ok", at(37, 67));
            Object eligible = entry == UNKNOWN && ok != Boolean.FALSE ? UNKNOWN : ok;
            if (GbOps.condition(eligible, at(37, 13))) {
                Object code = GbOps.field(GbOps.field(row, "fields", at(38, 21)),
                        "transaction_code", at(38, 28));
                Object credit = GbOps.compare(GbOps.Comparison.EQ,
                        GbOps.field(code, "direction", at(38, 45)), "credit", at(38, 56));
                if (GbOps.condition(credit, at(38, 17))) {
                    amount = GbOps.field(GbOps.field(row, "fields", at(39, 42)), "amount", at(39, 49));
                    credits = add(credits, GbOps.field(amount, "cents", at(39, 56)), at(39, 39));
                }
            }
        }
        return credits;
    }

    private static GbOps.Site at(int line, int column) {
        return new GbOps.Site(SOURCE, line, column);
    }
}
