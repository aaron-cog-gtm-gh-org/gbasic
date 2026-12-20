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

public final class Example13MakingAWorkbook {
    private Example13MakingAWorkbook() {}

    public static void main(String[] args) {
        GbXlsx wb = GbXlsx.create("Summary");
        wb.addSheet("Notes");

        wb.set("Summary", "A1", "Week");
        wb.set("Summary", "B1", "Counted");
        wb.set("Summary", "C1", "Value");
        wb.set("Summary", "A2", GbDateTime.date(LocalDate.of(2026, 11, 13), GbDateTime.Precision.DAY));
        wb.set("Summary", "B2", 412);
        wb.set("Summary", "C2", Money.of("USD", "18240.50"));
        wb.set("Summary", "A3", GbDateTime.date(LocalDate.of(2026, 11, 20), GbDateTime.Precision.DAY));
        wb.set("Summary", "B3", 398);
        wb.set("Summary", "C3", Money.of("USD", "17911.00"));
        wb.set("Summary", "D2", 0.031, GbXlsx.CellStyleOptions.format("0.0%"));
        wb.setFormula("Summary", "B4", "SUM(B2:B3)");
        wb.set("Notes", "A1", "Counted by the Tuesday team");
        GbXlsx.RecalcResult r = wb.recalc();
        GbPrint.print("formulas filled in: " + r.changed());

        Path out = null;
        try {
            out = Files.createTempFile("summary-", ".xlsx");
            wb.save(out);
            GbXlsx back = GbXlsx.open(out);
            for (String ref : List.of("A2", "B4", "C2", "D2")) {
                GbXlsx.CellInfo c = back.cell("Summary", ref);
                GbPrint.print(ref + "  " + c.kind() + "  " + GbPrint.format(c.value()) + "  [" + c.format() + "]");
            }
            GbPrint.print("sheets: " + GbPrint.format(back.sheets()));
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
