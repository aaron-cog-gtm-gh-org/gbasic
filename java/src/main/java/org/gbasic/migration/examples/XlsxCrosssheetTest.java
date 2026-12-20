package org.gbasic.migration.examples;

import java.util.List;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbXlsx;

public final class XlsxCrosssheetTest {
    private XlsxCrosssheetTest() {}

    public static void main(String[] args) {
        GbXlsx wb = GbXlsx.open("examples/fixtures/xlsx/crosssheet.xlsx");

        GbPrint.print("== the referenced sheet ==");
        for (int r : List.of(1, 2, 3, 4)) {
            GbPrint.print("  A" + r + "=" + GbPrint.format(wb.cell("Rate Table", "A" + r).value())
                    + "  B" + r + "=" + GbPrint.format(wb.cell("Rate Table", "B" + r).value()));
        }

        GbPrint.print("");
        GbPrint.print("== every cross-sheet formula, computed by us ==");
        for (GbXlsx.CellInfo c : wb.cells("Calc")) {
            if (c.formula() == null) {
                continue;
            }
            GbPrint.print("  " + c.formula());
            GbPrint.print("      = " + GbPrint.format(wb.evaluate("Calc", c.ref())));
        }

        GbPrint.print("");
        GbPrint.print("== compared against the values LibreOffice cached ==");
        GbXlsx.CheckResult r = wb.check("Calc");
        GbPrint.print("agree       = " + r.agree());
        GbPrint.print("disagree    = " + r.disagree());
        GbPrint.print("unsupported = " + r.unsupported());
    }
}
