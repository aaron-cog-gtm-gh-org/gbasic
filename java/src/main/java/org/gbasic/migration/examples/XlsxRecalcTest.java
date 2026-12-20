package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.XlsxWorkbook;

import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.gbasic.migration.examples.WorkbookExample.*;

public final class XlsxRecalcTest {
    private static final String LEDGER = "Ledger";

    public static void main(String[] args) {
        run(DEFAULT_FIXTURES, Path.of("."), System.out);
    }

    static void run(Path fixtures, Path work, PrintStream out) {
        requireIo(() -> {
            var source = fixtures.resolve("basic.xlsx");
            var wb = XlsxWorkbook.open(source);
            print(out, "== before ==");
            print(out, "B2 = " + value(wb, LEDGER, "B2"));
            print(out, "B5 = " + value(wb, LEDGER, "B5") + "   (SUM(B2:B3))");
            print(out, "D7 = " + value(wb, LEDGER, "D7") + "   (B5*2, and it sits ABOVE B5)");

            print(out, "");
            print(out, "== change an input, then recalculate ==");
            wb.set(LEDGER, "B2", 1000);
            var r = wb.recalc(LEDGER);
            print(out, counts(r) + " unsupported=" + r.unsupported());
            print(out, "B2 = " + value(wb, LEDGER, "B2"));
            print(out, "B5 = " + value(wb, LEDGER, "B5") + "   (1000 + -99.25)");
            print(out, "D7 = " + value(wb, LEDGER, "D7") + "   (transitive: needed the NEW B5)");

            print(out, "");
            print(out, "== the new values persist, and the formulas do not ==");
            Path target = work.resolve("tmp_xlsx_recalc.xlsx");
            wb.save(target);
            var again = XlsxWorkbook.open(target);
            print(out, "B5 value   = " + value(again, LEDGER, "B5"));
            print(out, "B5 formula = " + again.cell(LEDGER, "B5").formula());
            print(out, "D7 value   = " + value(again, LEDGER, "D7"));
            print(out, "D7 formula = " + again.cell(LEDGER, "D7").formula());
            print(out, "oracle disagreements after recalc = " + again.check(LEDGER).disagree());

            print(out, "");
            print(out, "== only the edited sheet's part changed ==");
            var original = XlsxWorkbook.open(source);
            for (String changed : partDiff(original, again)) print(out, "  changed: " + changed);
            print(out, "vendor part still identical = " + sameVendor(original, again));

            print(out, "");
            print(out, "== a circular reference is reported, not iterated ==");
            print(out, counts(wb.recalc("Circular")));
            print(out, "the healthy cell on that sheet = " + show(wb.evaluate("Circular", "B2")));
            Files.delete(target);
        });
    }

    private static String counts(XlsxWorkbook.Recalc result) {
        return "evaluated=" + result.evaluated() + " changed=" + result.changed() + " circular=" + result.circular();
    }

    private XlsxRecalcTest() {}
}
