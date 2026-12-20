package org.gbasic.migration.examples.xlsx_cookbook;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.XlsxCookbookWorkbook;

import java.util.List;

/**
 * Port of {@code examples/xlsx_cookbook/02_cells_are_sparse.bas}.
 */
public final class Example02CellsAreSparse {
    private Example02CellsAreSparse() {}

    public static void main(String[] args) {
        XlsxCookbookWorkbook wb = XlsxCookbookWorkbook.open("examples/fixtures/xlsx/basic.xlsx");

        List<XlsxCookbookWorkbook.Cell> cells = wb.cells("Ledger");
        GbPrint.print("stored cells: " + cells.size());
        GbPrint.print("");

        for (XlsxCookbookWorkbook.Cell c : cells) {
            StringBuilder line = new StringBuilder("  ").append(c.ref()).append(" kind=").append(c.kind());
            if (c.formula() != null) {
                line.append(" formula=").append(c.formula());
            }
            GbPrint.print(line + " value=" + GbPrint.format(c.value()));
        }

        GbPrint.print("");
        GbPrint.print("the sheet has no row 4 and no column C, so those cells are simply not there:");
        GbPrint.print("  C2 present = " + (wb.cell("Ledger", "C2") != null));
        GbPrint.print("  A4 present = " + (wb.cell("Ledger", "A4") != null));
    }
}
