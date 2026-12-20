package org.gbasic.migration.examples.xlsx_cookbook;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.XlsxCookbookWorkbook;

/**
 * Port of {@code examples/xlsx_cookbook/03_formula_cells.bas}.
 */
public final class Example03FormulaCells {
    private Example03FormulaCells() {}

    public static void main(String[] args) {
        XlsxCookbookWorkbook wb = XlsxCookbookWorkbook.open("examples/fixtures/xlsx/basic.xlsx");

        XlsxCookbookWorkbook.Cell b5 = wb.cell("Ledger", "B5");
        GbPrint.print("B5 formula      = " + b5.formula());
        GbPrint.print("B5 cached value = " + GbPrint.format(b5.value()));
        GbPrint.print("B5 kind         = " + b5.kind());

        GbPrint.print("B5 evaluated    = " + GbPrint.format(wb.evaluate("Ledger", "B5")));

        XlsxCookbookWorkbook.Cell b2 = wb.cell("Ledger", "B2");
        GbPrint.print("");
        GbPrint.print("B2 has a formula = " + (b2.formula() != null));
        GbPrint.print("B2 value         = " + GbPrint.format(b2.value()));
    }
}
