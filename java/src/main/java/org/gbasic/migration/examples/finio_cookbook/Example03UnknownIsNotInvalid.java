package org.gbasic.migration.examples.finio_cookbook;

import java.nio.file.Path;
import java.util.Map;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.stdlib.Finio;
import org.gbasic.migration.stdlib.FinioAll;

import static org.gbasic.migration.examples.finio_cookbook.Example01ReadingAFile.PAYROLL;
import static org.gbasic.migration.examples.finio_cookbook.Example01ReadingAFile.add;
import static org.gbasic.migration.examples.finio_cookbook.Example01ReadingAFile.fields;
import static org.gbasic.migration.examples.finio_cookbook.Example01ReadingAFile.launch;
import static org.gbasic.migration.examples.finio_cookbook.Example01ReadingAFile.readRaw;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

/** Port of examples/finio_cookbook/03_unknown_is_not_invalid.bas. */
public final class Example03UnknownIsNotInvalid {
    private Example03UnknownIsNotInvalid() {}

    private static final String SOURCE = "examples/finio_cookbook/03_unknown_is_not_invalid.bas";

    public static void main(String[] args) {
        launch(() -> run(Path.of("")));
    }

    static void run(Path cwd) {
        var registry = FinioAll.registry();
        var payroll = readRaw(cwd, PAYROLL, at(21, 5));
        var doc = fields(Finio.readText(registry, payroll, Map.of()));

        GbPrint.print("-- the file as it arrived");
        var field = firstReadField(doc, 0, "reference_code", 26);
        Object line = add("  reference_code   status ", GbOps.field(field, "status", at(27, 46)), at(27, 41));
        line = add(line, ", value is unknown: ", at(28, 12));
        line = add(line, GbPrint.format(GbOps.field(field, "value", at(28, 60)) == UNKNOWN), at(28, 37));
        line = add(line, ", raw [", at(29, 12));
        line = add(line, GbOps.field(field, "raw", at(29, 29)), at(29, 24));
        GbPrint.print(add(line, "]", at(29, 34)));

        field = firstReadField(doc, 2, "individual_name", 30);
        line = add("  individual_name  status ", GbOps.field(field, "status", at(31, 46)), at(31, 41));
        line = add(line, ", value [", at(32, 12));
        line = add(line, GbPrint.format(GbOps.field(field, "value", at(32, 38))), at(32, 26));
        line = add(line, "]", at(32, 46));
        line = add(line, ", raw [", at(33, 12));
        line = add(line, GbOps.field(field, "raw", at(33, 29)), at(33, 24));
        GbPrint.print(add(line, "]", at(33, 34)));
        GbPrint.print("");

        var broken = new Finio.Raw(GbText.encodeUtf8(GbText.decodeUtf8(payroll.bytes())
                .replace("0000125000EMP0001", "00001X5000EMP0001")));
        var brokenDoc = Finio.readText(registry, broken, Map.of());
        var brokenFields = fields(brokenDoc);
        GbPrint.print("-- the same file with one character changed");
        var records = GbOps.field(brokenFields, "records", at(42, 15));
        var row = GbOps.index(records, GbNumber.integer(2), at(42, 23));
        field = GbOps.field(GbOps.field(row, "fields", at(42, 26)), "amount", at(42, 33));

        GbPrint.print(add("  amount           status ", GbOps.field(field, "status", at(43, 46)), at(43, 41)));
        line = add("  value is unknown: ", GbPrint.format(GbOps.field(field, "value", at(44, 58)) == UNKNOWN),
                at(44, 35));
        line = add(line, "   (compared with 0: ", at(45, 12));
        Object equal = GbOps.compare(GbOps.Comparison.EQ, GbOps.field(field, "value", at(45, 50)),
                GbNumber.integer(0), at(45, 57));
        line = add(line, GbPrint.format(equal), at(45, 38));
        GbPrint.print(add(line, ")", at(45, 62)));

        line = add("  raw [", GbOps.field(field, "raw", at(46, 27)), at(46, 22));
        GbPrint.print(add(line, "]  — the bytes are kept, so you can see what was there", at(46, 32)));
        GbPrint.print(add("  why: ", GbPrint.format(GbOps.field(field, "why", at(47, 34))), at(47, 22)));
        GbPrint.print("");

        GbPrint.print(add("records read: ", GbPrint.format(GbOps.count(
                GbOps.field(brokenFields, "records", at(51, 48)), at(51, 38))), at(51, 29)));
        GbPrint.print(add("issues found by validate: ", GbPrint.format(GbOps.count(
                Finio.validate(registry, brokenDoc), at(52, 50))), at(52, 41)));
    }

    private static Object firstReadField(Object doc, int index, String key, int line) {
        var records = GbOps.field(doc, "records", at(line, 14));
        var row = GbOps.index(records, GbNumber.integer(index), at(line, 22));
        return GbOps.field(GbOps.field(row, "fields", at(line, 25)), key, at(line, 32));
    }

    private static GbOps.Site at(int line, int column) {
        return new GbOps.Site(SOURCE, line, column);
    }
}
