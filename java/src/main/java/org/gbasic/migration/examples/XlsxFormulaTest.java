package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbXlsx;

public final class XlsxFormulaTest {
    private XlsxFormulaTest() {}

    public static void main(String[] args) {
        GbXlsx wb = GbXlsx.open("examples/fixtures/xlsx/basic.xlsx");

        GbPrint.print("== evaluate a single formula against the sheet's cached values ==");
        GbPrint.print("Ledger B5  formula = " + wb.cell("Ledger", "B5").formula());
        GbPrint.print("Ledger B5  computed= " + GbPrint.format(wb.evaluate("Ledger", "B5")));
        GbPrint.print("Ledger B5  cached  = " + GbPrint.format(wb.cell("Ledger", "B5").value()));

        GbPrint.print("");
        GbPrint.print("== the oracle over a whole sheet ==");
        GbXlsx.CheckResult r = wb.check("Formulas");
        GbPrint.print("agree            = " + r.agree());
        GbPrint.print("disagree         = " + r.disagree());
        GbPrint.print("volatile skipped = " + r.volatileSkipped());
        GbPrint.print("unsupported      = " + r.unsupported());

        GbPrint.print("");
        GbPrint.print("anything not agreeing is reported, never silently counted:");
        for (GbXlsx.CheckNote n : r.notes()) {
            GbPrint.print("  " + n.verdict() + "  " + n.ref() + "  " + n.formula());
            GbPrint.print("      computed=" + n.computed() + "  cached=" + n.cached());
        }

        GbPrint.print("");
        GbPrint.print("== what each formula exercises ==");
        GbPrint.print("precedence   A1+A2*A3      = " + GbPrint.format(wb.evaluate("Formulas", "B1")));
        GbPrint.print("parens      (A1+A2)*A3     = " + GbPrint.format(wb.evaluate("Formulas", "B2")));
        GbPrint.print("div by zero  A1/0          = " + GbPrint.format(wb.evaluate("Formulas", "B4")));
        GbPrint.print("exponent     2^10          = " + GbPrint.format(wb.evaluate("Formulas", "B5")));
        GbPrint.print("unary minus -A2+1          = " + GbPrint.format(wb.evaluate("Formulas", "B6")));
        GbPrint.print("percent      50%*A1        = " + GbPrint.format(wb.evaluate("Formulas", "B7")));
        GbPrint.print("concat      \"x\"&A1         = " + GbPrint.format(wb.evaluate("Formulas", "B8")));
        GbPrint.print("comparison   A1>A2         = " + GbPrint.format(wb.evaluate("Formulas", "B9")));
        GbPrint.print("IF                         = " + GbPrint.format(wb.evaluate("Formulas", "B10")));
        GbPrint.print("ROUND(2.5,0) half-away     = " + GbPrint.format(wb.evaluate("Formulas", "B11")));
        GbPrint.print("SUM range                  = " + GbPrint.format(wb.evaluate("Formulas", "B12")));
        GbPrint.print("AVERAGE range              = " + GbPrint.format(wb.evaluate("Formulas", "B13")));
        GbPrint.print("COUNT skips text           = " + GbPrint.format(wb.evaluate("Formulas", "B16")));
        GbPrint.print("IFERROR catches            = " + GbPrint.format(wb.evaluate("Formulas", "B17")));
    }
}
