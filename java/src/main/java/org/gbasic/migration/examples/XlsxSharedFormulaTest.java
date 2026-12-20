package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.XlsxWorkbook;

import java.io.PrintStream;
import java.util.List;

import static org.gbasic.migration.examples.WorkbookExample.*;

public final class XlsxSharedFormulaTest {
    private static final String FILLED = "Filled";

    public static void main(String[] args) {
        requireIo(() -> report(XlsxWorkbook.open(DEFAULT_FIXTURES.resolve("shared.xlsx")), System.out));
    }

    static void report(XlsxWorkbook wb, PrintStream out) {
        print(out, "== the continuation reports the formula it stands for ==");
        formulas(wb, out, "C2", "C3", "C6");

        print(out, "");
        print(out, "== relative shifts, absolute does not ==");
        for (String ref : List.of("C2", "C3", "C4", "C5", "C6")) {
            var c = wb.cell(FILLED, ref);
            print(out, "  " + ref + "  " + c.formula() + "   = " + show(wb.evaluate(FILLED, ref))
                    + "   cached " + show(c.value()));
        }

        print(out, "");
        print(out, "== a reference inside a STRING is text, not a reference ==");
        formulas(wb, out, "D2", "D4", "D6");
        print(out, "");
        print(out, "== mixed anchoring: each half independent ==");
        formulas(wb, out, "E2", "E4", "E6");
        print(out, "");
        print(out, "== both endpoints of a RANGE shift ==");
        formulas(wb, out, "F2", "F4", "F6");

        print(out, "");
        print(out, "== the whole sheet agrees with its cached values ==");
        var check = wb.check(FILLED);
        print(out, "agree    = " + check.agree());
        print(out, "disagree = " + check.disagree());

        print(out, "");
        print(out, "== recalc leaves them alone rather than overwriting with #VALUE! ==");
        var r = wb.recalc(FILLED);
        print(out, "evaluated = " + r.evaluated() + "  changed = " + r.changed());
        print(out, "C6 after  = " + value(wb, FILLED, "C6"));
    }

    private static void formulas(XlsxWorkbook wb, PrintStream out, String... addresses) {
        for (String ref : addresses) print(out, "  " + ref + "  " + wb.cell(FILLED, ref).formula());
    }

    private XlsxSharedFormulaTest() {}
}
