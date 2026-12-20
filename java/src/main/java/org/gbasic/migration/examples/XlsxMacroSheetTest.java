package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbXlsx;

public final class XlsxMacroSheetTest {
    private XlsxMacroSheetTest() {}

    public static void main(String[] args) {
        GbXlsx wb = GbXlsx.open("examples/fixtures/xlsx/macro_sheet.xlsx");

        GbPrint.print("== the sheet list includes the partless sheets ==");
        for (String s : wb.sheets()) {
            GbPrint.print("  [" + s + "]");
        }

        GbPrint.print("");
        GbPrint.print("== the natural loop completes instead of raising ==");
        long total = 0;
        for (String s : wb.sheets()) {
            long n = wb.cells(s).size();
            GbPrint.print("  " + s + " -> " + n + " cells");
            total = total + n;
        }
        GbPrint.print("  total cells across every sheet = " + total);

        GbPrint.print("");
        GbPrint.print("== a partless sheet answers as an empty sheet ==");
        GbPrint.print("cells      = " + wb.cells("Module1").size());
        GbXlsx.CellInfo modA1 = wb.cell("Module1", "A1");
        GbPrint.print("cell A1    = " + GbPrint.format(modA1 == null ? GbPrint.Missing.UNKNOWN : modA1));
        GbPrint.print("evaluate   = " + GbPrint.format(wb.evaluate("Module1", "A1")));
        GbXlsx.Dims d = wb.dims("Module1");
        GbPrint.print("dims.cells = " + d.cells());
        GbXlsx.CheckResult c = wb.check("Module1");
        GbPrint.print("check      = agree " + c.agree() + ", disagree " + c.disagree());
        GbXlsx.RecalcResult r = wb.recalc("Module1");
        GbPrint.print("recalc     = evaluated " + r.evaluated() + ", changed " + r.changed());

        GbPrint.print("");
        GbPrint.print("== the trailing space in the name is significant ==");
        GbPrint.print("cells in [VBACode ] = " + wb.cells("VBACode ").size());

        GbPrint.print("");
        GbPrint.print("== a name that is not in the workbook at all ==");
        GbPrint.print("sheet [Nope] present = " + wb.sheets().contains("Nope"));

        GbPrint.print("");
        GbPrint.print("== the real sheets are unaffected ==");
        GbPrint.print("Data B1 formula  = " + wb.cell("Data", "B1").formula());
        GbPrint.print("Data B1 computed = " + GbPrint.format(wb.evaluate("Data", "B1")));
        GbPrint.print("After A1         = " + GbPrint.format(wb.cell("After", "A1").value()));
    }
}
