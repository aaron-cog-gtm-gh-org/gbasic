package org.gbasic.migration.examples.xlsx_cookbook;

import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.XlsxException;
import org.gbasic.migration.runtime.XlsxCookbookWorkbook;

/**
 * Port of {@code examples/xlsx_cookbook/05_what_writing_refuses.bas}.
 */
public final class Example05WhatWritingRefuses {
    private Example05WhatWritingRefuses() {}

    public static void main(String[] args) {
        XlsxCookbookWorkbook wb = XlsxCookbookWorkbook.open("examples/fixtures/xlsx/basic.xlsx");

        String errorMessage = "";
        try {
            wb.set("Ledger", "B5", 1);
        } catch (XlsxException e) {
            errorMessage = e.getMessage();
        }
        GbPrint.print("overwrite a formula cell: " + errorMessage);
        errorMessage = "";

        try {
            wb.set("Ledger", "Z99", new GbDuration(0, 2, 0, 0, 0, 0, 0));
        } catch (XlsxException e) {
            errorMessage = e.getMessage();
        }
        GbPrint.print("a value no cell holds:    " + errorMessage);
        errorMessage = "";

        try {
            wb.cells("No Such Sheet");
        } catch (XlsxException e) {
            errorMessage = e.getMessage();
        }
        GbPrint.print("unknown sheet:            " + errorMessage);
    }
}
