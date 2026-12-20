package org.gbasic.migration.examples.xlsx_cookbook;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.XlsxCookbookWorkbook;

/**
 * Port of {@code examples/xlsx_cookbook/06_check_the_oracle.bas}.
 */
public final class Example06CheckTheOracle {
    private Example06CheckTheOracle() {}

    public static void main(String[] args) {
        XlsxCookbookWorkbook wb = XlsxCookbookWorkbook.open("examples/fixtures/xlsx/basic.xlsx");

        XlsxCookbookWorkbook.CheckResult r = XlsxCookbookWorkbook.check(wb, "Formulas");
        GbPrint.print("agree            = " + r.agree());
        GbPrint.print("disagree         = " + r.disagree());
        GbPrint.print("volatile skipped = " + r.volatileSkipped());
        GbPrint.print("unsupported      = " + r.unsupported());

        GbPrint.print("");
        for (XlsxCookbookWorkbook.CheckNote n : r.notes()) {
            GbPrint.print("  " + n.verdict() + " " + n.ref() + "  " + n.formula());
            if (n.blockedBy() != null && !n.blockedBy().isEmpty()) {
                GbPrint.print("      blocked_by=" + n.blockedBy());
            }
        }
    }
}
