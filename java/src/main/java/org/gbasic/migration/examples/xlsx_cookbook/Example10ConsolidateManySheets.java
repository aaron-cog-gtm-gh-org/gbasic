package org.gbasic.migration.examples.xlsx_cookbook;

import java.nio.file.Path;

import org.gbasic.migration.examples.XlsxConsolidateTest;
import org.gbasic.migration.examples.XlsxGridTest.Report;
import org.gbasic.migration.runtime.GbXlsx;
import org.gbasic.migration.stdlib.Frame;

import static org.gbasic.migration.examples.XlsxConsolidateTest.TAPES;

public final class Example10ConsolidateManySheets {
    private static final String SOURCE = "examples/xlsx_cookbook/10_consolidate_many_sheets.bas";

    private Example10ConsolidateManySheets() {}

    public static void main(String[] args) {
        int status = new Report(SOURCE, System.out, System.err)
                .run(report -> render(report, GbXlsx.resolvePath(TAPES)));
        if (status != 0) System.exit(status);
    }

    private static void render(Report report, Path workbook) {
        var wb = report.open(workbook, TAPES, 12);
        var result = XlsxConsolidateTest.merge(XlsxConsolidateTest.sources(wb, report, ""));
        report.print("");
        XlsxConsolidateTest.decisions(report, result, "false: a source was rejected");
        report.print("");
        report.print("every row carries its source, because an untraceable figure is not auditable:");
        XlsxConsolidateTest.printRows(report, (Frame) result.get("frame"));
    }
}
