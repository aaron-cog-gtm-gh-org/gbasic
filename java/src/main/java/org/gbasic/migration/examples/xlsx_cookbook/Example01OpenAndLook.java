package org.gbasic.migration.examples.xlsx_cookbook;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.XlsxCookbookWorkbook;

/**
 * Port of {@code examples/xlsx_cookbook/01_open_and_look.bas}.
 */
public final class Example01OpenAndLook {
    private Example01OpenAndLook() {}

    public static void main(String[] args) {
        XlsxCookbookWorkbook wb = XlsxCookbookWorkbook.open("examples/fixtures/xlsx/basic.xlsx");

        GbPrint.print("sheets: " + String.join(", ", wb.sheets()));

        XlsxCookbookWorkbook.Dims d = wb.dims("Ledger");
        GbPrint.print("Ledger rows " + d.firstRow() + "-" + d.lastRow()
                + ", cols " + d.firstCol() + "-" + d.lastCol());

        GbPrint.print("");
        GbPrint.print("parts (modelled = something interpreted it):");
        for (XlsxCookbookWorkbook.PartInfo p : wb.parts()) {
            GbPrint.print("  " + p.name() + " bytes=" + p.bytes() + " modelled=" + p.modelled());
        }
    }
}
