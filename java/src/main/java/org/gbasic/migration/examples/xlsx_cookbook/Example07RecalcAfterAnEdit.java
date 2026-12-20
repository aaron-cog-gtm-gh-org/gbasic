package org.gbasic.migration.examples.xlsx_cookbook;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.runtime.XlsxCookbookWorkbook;

/**
 * Port of {@code examples/xlsx_cookbook/07_recalc_after_an_edit.bas}.
 */
public final class Example07RecalcAfterAnEdit {
    private Example07RecalcAfterAnEdit() {}

    public static void main(String[] args) {
        XlsxCookbookWorkbook wb = XlsxCookbookWorkbook.open("examples/fixtures/xlsx/basic.xlsx");

        GbPrint.print("B5 = SUM(B2:B3), and D7 = B5*2 -- but D7 sits ABOVE B5 in sheet order.");
        GbPrint.print("before: B2=" + GbPrint.format(wb.cell("Ledger", "B2").value())
                + " B5=" + GbPrint.format(wb.cell("Ledger", "B5").value())
                + " D7=" + GbPrint.format(wb.cell("Ledger", "D7").value()));

        wb.set("Ledger", "B2", Money.of("USD", "1000"));

        XlsxCookbookWorkbook.RecalcResult r = wb.recalc("Ledger");
        GbPrint.print("");
        GbPrint.print("evaluated=" + r.evaluated() + " changed=" + r.changed() + " circular=" + r.circular());
        GbPrint.print("after:  B2=" + GbPrint.format(wb.cell("Ledger", "B2").value())
                + " B5=" + GbPrint.format(wb.cell("Ledger", "B5").value())
                + " D7=" + GbPrint.format(wb.cell("Ledger", "D7").value()));
        GbPrint.print("");
        GbPrint.print("D7 is 1801.5, not 2302.5 -- it was recomputed from the NEW B5, not the");
        GbPrint.print("stale one, because recalc walks dependencies rather than sheet order.");

        XlsxCookbookWorkbook.RecalcResult c = wb.recalc("Circular");
        GbPrint.print("");
        GbPrint.print("Circular sheet: evaluated=" + c.evaluated() + " circular=" + c.circular());
    }
}
