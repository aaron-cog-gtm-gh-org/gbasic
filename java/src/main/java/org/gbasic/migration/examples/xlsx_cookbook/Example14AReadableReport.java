package org.gbasic.migration.examples.xlsx_cookbook;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbXlsx;
import org.gbasic.migration.runtime.Money;

public final class Example14AReadableReport {
    private Example14AReadableReport() {}

    public static void main(String[] args) {
        String usd = "#,##0.00 \"USD\"";
        GbXlsx wb = GbXlsx.create("Invoices");
        List<String> headers = List.of("Supplier", "Due", "Amount");
        List<String> headerRefs = List.of("A1", "B1", "C1");
        for (int i = 0; i < headers.size(); i++) {
            wb.set("Invoices", headerRefs.get(i), headers.get(i),
                    GbXlsx.CellStyleOptions.boldAndFill(true, "D9D9D9"));
        }

        List<Object[]> rows = List.of(
                new Object[]{"Harlow Paper", GbDateTime.date(LocalDate.of(2026, 11, 20), GbDateTime.Precision.DAY), Money.of("USD", "1840.00")},
                new Object[]{"Brant & Sons", GbDateTime.date(LocalDate.of(2026, 11, 27), GbDateTime.Precision.DAY), Money.of("USD", "312.40")},
                new Object[]{"Okafor Freight", GbDateTime.date(LocalDate.of(2026, 12, 1), GbDateTime.Precision.DAY), Money.of("USD", "5096.75")}
        );
        for (int i = 0; i < rows.size(); i++) {
            String n = Integer.toString(i + 2);
            Object[] r = rows.get(i);
            wb.set("Invoices", "A" + n, r[0]);
            wb.set("Invoices", "B" + n, r[1]);
            wb.set("Invoices", "C" + n, r[2]);
        }
        wb.set("Invoices", "B5", "Total", GbXlsx.CellStyleOptions.bold(true));
        wb.setFormula("Invoices", "C5", "SUBTOTAL(109,C2:C4)", GbXlsx.CellStyleOptions.formatAndBold(usd, true));
        wb.columnWidths("Invoices", List.of(22.0, 12.0, 14.0));
        wb.freeze("Invoices", 1, 0);
        wb.filter("Invoices", "A1:C4");

        Path out = null;
        try {
            out = Files.createTempFile("invoices-", ".xlsx");
            wb.save(out);
            GbXlsx back = GbXlsx.open(out);
            for (String ref : List.of("A1", "B2", "C3", "C5")) {
                GbXlsx.CellInfo c = back.cell("Invoices", ref);
                GbPrint.print(ref + "  " + c.kind() + "  [" + c.format() + "]");
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            if (out != null) {
                try {
                    Files.deleteIfExists(out);
                } catch (IOException ignored) {
                    // best-effort cleanup
                }
            }
        }
    }
}
