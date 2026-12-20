package org.gbasic.migration.examples;

import java.util.List;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbXlsx;

public final class XlsxModernTest {
    private XlsxModernTest() {}

    public static void main(String[] args) {
        GbXlsx wb = GbXlsx.open("examples/fixtures/xlsx/modern.xlsx");
        String sheet = wb.sheets().get(0);

        GbPrint.print("== the data the criteria functions run over ==");
        for (int r : List.of(2, 3, 4, 5, 6, 7)) {
            String line = "  row " + r;
            line = line + "  " + GbPrint.format(wb.cell(sheet, "A" + r).value());
            line = line + "  " + GbPrint.format(wb.cell(sheet, "B" + r).value());
            line = line + "  " + GbPrint.format(wb.cell(sheet, "C" + r).value());
            GbPrint.print(line);
        }

        GbPrint.print("");
        GbPrint.print("== every formula, computed by us ==");
        for (GbXlsx.CellInfo c : wb.cells(sheet)) {
            if (c.formula() == null) {
                continue;
            }
            if (!c.ref().startsWith("F")) {
                continue;
            }
            String row = c.ref().substring(1);
            GbXlsx.CellInfo labelCell = wb.cell(sheet, "E" + row);
            String label = (labelCell == null || labelCell.value() == GbPrint.Missing.UNKNOWN)
                    ? ""
                    : GbPrint.format(labelCell.value());
            GbPrint.print("  " + label + " = " + GbPrint.format(wb.evaluate(sheet, c.ref())));
        }

        GbPrint.print("");
        GbPrint.print("== the on-disk spelling is prefixed; the evaluator sees through it ==");
        for (String ref : List.of("F19", "F26", "F41")) {
            GbPrint.print("  " + ref + " stored as: " + wb.cell(sheet, ref).formula());
        }

        GbPrint.print("");
        GbPrint.print("== compared against the values LibreOffice cached in the file ==");
        GbXlsx.CheckResult r = wb.check(sheet);
        GbPrint.print("agree       = " + r.agree());
        GbPrint.print("disagree    = " + r.disagree());
        GbPrint.print("unsupported = " + r.unsupported());
        for (GbXlsx.CheckNote note : r.notes()) {
            GbPrint.print("  " + note.verdict() + "  " + note.ref() + "  " + note.formula());
        }
    }
}
