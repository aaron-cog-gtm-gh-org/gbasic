package org.gbasic.migration.stdlib;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.runtime.GbWarnings;

import static org.gbasic.migration.runtime.GbOps.Arithmetic.ADD;
import static org.gbasic.migration.runtime.GbOps.Arithmetic.SUBTRACT;
import static org.gbasic.migration.runtime.GbOps.Comparison.EQ;
import static org.gbasic.migration.runtime.GbOps.Comparison.NE;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.stdlib.Finio.record;

abstract class FinioValueValidator {
    private final String source;
    private final String library;
    final List<Map<String, Object>> issues = new ArrayList<>();

    FinioValueValidator(String adapter) {
        library = "finio_" + adapter;
        source = "stdlib/" + library + ".bas";
    }

    abstract List<Map<String, Object>> validate(Object doc);

    GbOps.Site site(int line, int column) {
        return new GbOps.Site(source, line, column);
    }

    Object field(Object row, String key, int line, int column, int enclosing) {
        return Finio.documentField(row, key, site(line, column), site(line, enclosing));
    }

    Object index(Object rows, Object key, int line, int column) {
        return GbOps.index(rows, key, site(line, column));
    }

    List<?> each(Object value, int line, int column) {
        return GbOps.iterable(value, site(line, column));
    }

    int count(Object value, int line, int column) {
        return GbOps.count(value, site(line, column));
    }

    int byteCount(Object value, int line, int column) {
        if (value instanceof Finio.Raw raw) return raw.bytes().length;
        if (value instanceof String text) return GbText.encodeUtf8(text).length;
        throw site(line, column).error(1003, "byte_count: argument must be a string");
    }

    Object compare(GbOps.Comparison op, Object a, Object b, int line, int column) {
        var site = site(line, column);
        Object result = GbOps.compare(op, a, b, site);
        if (op == EQ || op == NE) GbWarnings.numericTextComparison(site, a, b);
        return result;
    }

    boolean test(GbOps.Comparison op, Object a, Object b, int line, int column, int enclosing) {
        return condition(compare(op, a, b, line, column), line, enclosing);
    }

    boolean condition(Object value, int line, int column) {
        return GbOps.condition(value, site(line, column));
    }

    Object add(Object a, Object b, int line, int column) {
        return GbOps.arithmetic(ADD, a, b, site(line, column));
    }

    Object subtract(Object a, Object b, int line, int column) {
        return GbOps.arithmetic(SUBTRACT, a, b, site(line, column));
    }

    boolean has(Object value, String key, int line, int column) {
        var row = Finio.asRecord(value);
        if (row == null) throw site(line, column).error(1003, "has: first argument must be a record");
        return row.containsKey(key);
    }

    static String text(Object value) {
        if (value instanceof java.math.BigInteger integer) return integer.toString();
        return value instanceof Finio.Raw raw ? raw.toString() : GbPrint.format(value);
    }

    Object fields(Object rows, Object i, int line, int bracket, int dot, int enclosing) {
        return field(index(rows, i, line, bracket), "fields", line, dot, enclosing);
    }

    void issue(String code, String message) {
        issues.add(record("code", code, "severity", "error", "message", message));
    }

    void issue(String code, Object row, String message) {
        issues.add(record("code", code, "severity", "error", "record", row, "message", message));
    }

    String location(Object location, int line, int column) {
        return GbOps.libraryCall(library, "describe_location", site(line, column),
                () -> new FinioValueLocation().describe(location));
    }

    private static final class FinioValueLocation extends FinioValueValidator {
        FinioValueLocation() { super(""); }

        @Override GbOps.Site site(int line, int column) {
            return new GbOps.Site("stdlib/finio.bas", line, column);
        }

        @Override List<Map<String, Object>> validate(Object doc) { throw new UnsupportedOperationException(); }

        String describe(Object loc) {
            if (!has(loc, "kind", 1194, 5)) {
                throw site(1195, 9).error(2000, "finio.describe_location requires 'kind'");
            }
            Object kind = field(loc, "kind", 351, 9, 5);
            if (test(EQ, kind, "fixed_width", 352, 10, 5)) {
                String row = text(field(loc, "record", 353, 40, 9));
                Object offset = field(loc, "byte_offset", 353, 74, 9);
                Object length = field(loc, "byte_length", 354, 55, 9);
                Object end = subtract(add(offset, length, 354, 50), 1, 354, 71);
                return "record " + row + ", bytes " + text(offset) + ".." + text(end);
            }
            if (test(EQ, kind, "delimited", 356, 10, 5)) {
                return "row " + text(field(loc, "row", 357, 35, 9))
                        + ", column " + text(field(loc, "column", 357, 67, 9));
            }
            if (test(EQ, kind, "spreadsheet", 359, 10, 5)) {
                if (has(loc, "cell", 360, 9)) return text(field(loc, "sheet", 361, 30, 13))
                        + "!" + text(field(loc, "cell", 361, 56, 13));
                return text(field(loc, "sheet", 363, 26, 9)) + " row " + text(field(loc, "row", 363, 55, 9))
                        + ", column " + text(field(loc, "column", 363, 87, 9));
            }
            if (test(EQ, kind, "xml", 365, 10, 5)) {
                String value = text(field(loc, "path", 366, 21, 9)) + "["
                        + text(field(loc, "occurrence", 366, 45, 9)) + "]";
                return has(loc, "line", 367, 9) ? value + " (line " + text(field(loc, "line", 368, 48, 13)) + ")" : value;
            }
            if (test(EQ, kind, "json", 372, 10, 5)) return text(field(loc, "json_pointer", 373, 26, 9));
            throw site(375, 5).error(2000, "finio.describe_location: unknown location kind '" + text(kind) + "'");
        }
    }

    static Object and(Object a, Object b) {
        return Boolean.FALSE.equals(a) || Boolean.FALSE.equals(b) ? false : a == UNKNOWN || b == UNKNOWN ? UNKNOWN : true;
    }
}
