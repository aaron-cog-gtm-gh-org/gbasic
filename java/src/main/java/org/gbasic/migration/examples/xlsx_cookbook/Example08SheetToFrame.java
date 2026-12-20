package org.gbasic.migration.examples.xlsx_cookbook;

import java.nio.file.Path;
import java.util.Map;

import org.gbasic.migration.examples.XlsxGridTest.Report;
import org.gbasic.migration.runtime.GbXlsx;

import static org.gbasic.migration.examples.XlsxGridTest.MESSY;
import static org.gbasic.migration.examples.XlsxGridTest.columns;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbPrint.format;

public final class Example08SheetToFrame {
    private static final String SOURCE = "examples/xlsx_cookbook/08_sheet_to_frame.bas";

    private Example08SheetToFrame() {}

    public static void main(String[] args) {
        int status = new Report(SOURCE, System.out, System.err)
                .run(report -> render(report, GbXlsx.resolvePath(MESSY)));
        if (status != 0) System.exit(status);
    }

    private static void render(Report report, Path workbook) {
        var grid = report.grid(report.open(workbook, MESSY, 11), "Clean");
        var result = grid.extract(Map.of("header_row", 1));
        report.print("ok = " + result.get("ok"));
        var frame = report.frame(result);
        report.print("columns: " + columns(frame));
        report.print("rows: " + frame.shape().get(0));
        report.print("");
        for (var row : frame.toRows()) {
            report.print("  " + format(row.getOrDefault("Item", UNKNOWN))
                    + "  qty " + format(row.getOrDefault("Qty", UNKNOWN))
                    + "  @ " + format(row.getOrDefault("Price", UNKNOWN)));
        }

        report.print("");
        report.print("total units = " + format(report.sum(frame, "Qty", 28, 26)));

        report.print("");
        var miss = grid.extract(Map.of("starts", "No Such Anchor", "header_row", 1));
        report.print("spec matching nothing: ok = " + miss.get("ok"));
    }
}
