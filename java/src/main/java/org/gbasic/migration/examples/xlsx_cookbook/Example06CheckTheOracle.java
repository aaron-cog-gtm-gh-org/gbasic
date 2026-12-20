package org.gbasic.migration.examples.xlsx_cookbook;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.XlsxWorkbook;

/**
 * Port of {@code examples/xlsx_cookbook/06_check_the_oracle.bas}.
 */
public final class Example06CheckTheOracle {
    private Example06CheckTheOracle() {}

    public static void main(String[] args) {
        XlsxWorkbook wb = XlsxWorkbook.open("examples/fixtures/xlsx/basic.xlsx");

        XlsxWorkbook.CheckResult r = XlsxWorkbook.check(wb, "Formulas");
        GbPrint.print("agree            = " + r.agree());
        GbPrint.print("disagree         = " + r.disagree());
        GbPrint.print("volatile skipped = " + r.volatileSkipped());
        GbPrint.print("unsupported      = " + r.unsupported());

        GbPrint.print("");
        for (XlsxWorkbook.CheckNote n : r.notes()) {
            GbPrint.print("  " + n.verdict() + " " + n.ref() + "  " + n.formula());
            if (n.blockedBy() != null && !n.blockedBy().isEmpty()) {
                GbPrint.print("      blocked_by=" + n.blockedBy());
            }
        }
    }
}
