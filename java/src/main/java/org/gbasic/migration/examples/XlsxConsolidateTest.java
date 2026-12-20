package org.gbasic.migration.examples;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbXlsx;
import org.gbasic.migration.stdlib.Consolidate;
import org.gbasic.migration.stdlib.Frame;

import static org.gbasic.migration.examples.XlsxGridTest.columns;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbValues.record;

public final class XlsxConsolidateTest {
    private static final String SOURCE = "examples/xlsx_consolidate_test.bas";
    public static final String TAPES = "examples/fixtures/xlsx/tapes.xlsx";

    private XlsxConsolidateTest() {}

    public static void main(String[] args) {
        int status = new XlsxGridTest.Report(SOURCE, System.out, System.err)
                .run(report -> render(report, GbXlsx.resolvePath(TAPES)));
        if (status != 0) System.exit(status);
    }

    private static void render(XlsxGridTest.Report report, Path workbook) {
        GbXlsx wb = report.open(workbook, TAPES, 25);
        report.print("== the four tapes, as they arrive ==");
        var sources = sources(wb, report, "  ");

        report.print("");
        report.print("== consolidating ==");
        var result = merge(sources);
        decisions(report, result, "false because a source was rejected");

        report.print("");
        report.print("== one frame, one set of names, provenance on every row ==");
        var frame = (Frame) result.get("frame");
        report.print("columns: " + columns(frame));
        printRows(report, frame);

        report.print("");
        report.print("== every rate is now on ONE scale, whatever the tape wrote ==");
        for (var row : frame.toRows()) {
            Object rate = row.get("rate");
            if (!(rate instanceof GbNumber value)) {
                throw report.fail(69, 39, "round expects a number");
            }
            var product = value.calculate(GbNumber.Operator.MULTIPLY, GbNumber.integer(100),
                    code -> report.warn(69, 54, code, "this product of two exact "
                            + (value.kind() == GbNumber.Kind.INTEGER ? "integers" : "numbers")
                            + " does not fit a whole number the runtime can hold, so the answer is approximate from here on"));
            report.print("  " + format(row.get("loan_id")) + " -> " + roundPercent(product) + "%");
        }

        report.print("");
        report.print("== declaring beats inferring, and the report shows the difference ==");
        var legacy = record("columns", record(
                "loan_id", record("names", List.of("Note ID"), "kind", "text", "required", true),
                "rate", record("names", List.of("Interest Rate"), "kind", "percent", "scale", "fraction")));
        var onlyB = sources.stream().filter(s -> s.get("name").equals("CU_B")).toList();
        notes(report, Consolidate.merge(onlyB, legacy));

        report.print("");
        report.print("== the money forms, checked one by one ==");
        money(report, "  1500        -> ", GbNumber.integer(1500));
        money(report, "  \"$1,500.00\" -> ", "$1,500.00");
        money(report, "  \"(1,200.00)\"-> ", "(1,200.00)");
        money(report, "  \"1,200.00-\" -> ", "1,200.00-");
        money(report, "  \"9,000\"     -> ", "9,000");
        money(report, "  \"n/a\"       -> ", "n/a");

        report.print("");
        report.print("== name matching is normalised, so punctuation and case do not matter ==");
        normalized(report, "  \"Rate (%)\" ~ \"rate\"        : ", "Rate (%)", "rate");
        normalized(report, "  \"Int. Rate\" ~ \"int rate\"   : ", "Int. Rate", "int rate");
        normalized(report, "  \"Loan #\" ~ \"loan\"          : ", "Loan #", "loan");
    }

    public static List<Map<String, Object>> sources(GbXlsx workbook, XlsxGridTest.Report report, String indent) {
        var sources = new ArrayList<Map<String, Object>>();
        for (String sheet : workbook.sheets()) {
            var result = report.grid(workbook, sheet).extract(Map.of("header_row", 1));
            var frame = (Frame) result.get("frame");
            report.print(indent + sheet + ": " + columns(frame));
            sources.add(record("name", sheet, "frame", frame));
        }
        return sources;
    }

    public static Map<String, Object> merge(List<Map<String, Object>> sources) {
        return Consolidate.merge(sources, record("columns", record(
                "loan_id", record("from", List.of("Loan #", "Note ID", "loan_number"), "kind", "text", "required", true),
                "balance", record("from", List.of("Balance", "Principal", "Amount"), "kind", "money", "required", true),
                "rate", record("from", List.of("Int Rate", "Interest Rate", "Rate (%)"), "kind", "percent")),
                "source_column", "tape"));
    }

    public static void decisions(XlsxGridTest.Report report, Map<String, Object> result, String statusNote) {
        report.print("ok       = " + result.get("ok") + "   (" + statusNote + ")");
        report.print("accepted = " + joined(result.get("accepted")));
        report.print("rejected = " + joined(result.get("rejected")));
        report.print("");
        report.print("what it decided, and why:");
        notes(report, result);
    }

    public static void printRows(XlsxGridTest.Report report, Frame frame) {
        for (var row : frame.toRows()) {
            report.print("  " + format(row.get("tape")) + "  " + format(row.get("loan_id"))
                    + "  balance " + format(row.get("balance")) + "  rate " + format(row.get("rate")));
        }
    }

    private static String joined(Object values) {
        return String.join(", ", ((List<?>) values).stream().map(String.class::cast).toList());
    }

    private static GbNumber roundPercent(GbNumber value) {
        if (value.kind() == GbNumber.Kind.INEXACT) {
            double scaled = value.doubleValue() * 1_000;
            // Native binary64 round casts the scaled value to int64; Linux/x86-64 returns INT64_MIN out of range.
            if (!(scaled >= -0x1.0p63 && scaled < 0x1.0p63)) return GbNumber.inexact(-0x1.0p63 / 1_000);
        }
        return value.round(3);
    }

    private static void notes(XlsxGridTest.Report report, Map<String, Object> result) {
        for (Object note : (List<?>) result.get("notes")) report.print("  " + note);
    }

    private static void money(XlsxGridTest.Report report, String label, Object value) {
        report.print(label + format(Consolidate.toMoney(value)));
    }

    private static void normalized(XlsxGridTest.Report report, String label, String left, String right) {
        report.print(label + Consolidate.normalizeName(left).equals(Consolidate.normalizeName(right)));
    }
}
