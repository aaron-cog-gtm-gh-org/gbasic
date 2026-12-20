package org.gbasic.migration.examples.xlsx_cookbook;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.runtime.XlsxCookbookWorkbook;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Port of {@code examples/xlsx_cookbook/04_edit_and_save.bas}.
 */
public final class Example04EditAndSave {
    private Example04EditAndSave() {}

    public static void main(String[] args) {
        String out = "examples/tmp_cookbook_edit.xlsx";
        Path outPath = XlsxCookbookWorkbook.resolvePath(out);

        XlsxCookbookWorkbook wb = XlsxCookbookWorkbook.open("examples/fixtures/xlsx/basic.xlsx");
        GbPrint.print("before: B2 = " + GbPrint.format(wb.cell("Ledger", "B2").value()));

        wb.set("Ledger", "B2", Money.of("USD", "9999.99"));
        wb.set("Ledger", "A1", "Renamed");
        wb.set("Ledger", "B6", false);

        int n = wb.save(outPath);
        GbPrint.print("wrote " + n + " bytes");

        try {
            XlsxCookbookWorkbook wb2 = XlsxCookbookWorkbook.open(outPath);
            GbPrint.print("");
            GbPrint.print("after:  A1 = " + GbPrint.format(wb2.cell("Ledger", "A1").value()));
            GbPrint.print("after:  B2 = " + GbPrint.format(wb2.cell("Ledger", "B2").value()));
            GbPrint.print("after:  B6 = " + GbPrint.format(wb2.cell("Ledger", "B6").value()));

            GbPrint.print("");
            GbPrint.print("vendor part still present = " + (wb2.part("xl/customData/vendor.xml") != null));
            GbPrint.print("sheets unchanged          = " + String.join(", ", wb2.sheets()));
        } finally {
            try {
                if (Files.exists(outPath)) {
                    Files.delete(outPath);
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }
}
