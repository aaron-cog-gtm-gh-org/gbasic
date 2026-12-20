package org.gbasic.migration.examples.xlsx_cookbook;

import java.nio.file.Path;
import java.util.Map;

import org.gbasic.migration.examples.XlsxGridTest.Report;
import org.gbasic.migration.runtime.GbXlsx;

import static org.gbasic.migration.examples.XlsxGridTest.MESSY;
import static org.gbasic.migration.examples.XlsxGridTest.bounds;
import static org.gbasic.migration.examples.XlsxGridTest.columns;
import static org.gbasic.migration.runtime.GbPrint.format;

public final class Example09MessySheet {
    private static final String SOURCE = "examples/xlsx_cookbook/09_messy_sheet.bas";

    private Example09MessySheet() {}

    public static void main(String[] args) {
        int status = new Report(SOURCE, System.out, System.err)
                .run(report -> render(report, GbXlsx.resolvePath(MESSY)));
        if (status != 0) System.exit(status);
    }

    private static void render(Report report, Path workbook) {
        var grid = report.grid(report.open(workbook, MESSY, 12), "Report");
        report.print("blocks the blank rows reveal:");
        report.blocks(grid);

        report.print("");
        report.print("the automatic guess, with its reasons:");
        report.tables(grid, " ", false);

        report.print("");
        var result = grid.extract(Map.of("header_row", 4, "header_rows", 2, "drop_totals", true));
        report.print("spec: ok=" + result.get("ok") + " rows " + bounds(result));
        var frame = report.frame(result);
        report.print("columns: " + columns(frame));

        report.print("");
        report.print("sum of extracted Q1 Units = " + format(report.sum(frame, "Q1 Units", 51, 40)));
        report.print("the sheet's own TOTAL row = " + format(grid.at(11, 1)));
    }
}
