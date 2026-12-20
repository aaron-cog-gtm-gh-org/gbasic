package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.XlsxWorkbook;

import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.gbasic.migration.examples.WorkbookExample.*;

public final class XlsxWorkbookRecalcTest {
    public static void main(String[] args) {
        run(DEFAULT_FIXTURES, Path.of("."), System.out);
    }

    static void run(Path fixtures, Path work, PrintStream out) {
        requireIo(() -> {
            var wb = XlsxWorkbook.open(fixtures.resolve("chain.xlsx"));
            print(out, "sheet order (reverse of dependency order) = " + String.join(", ", wb.sheets()));
            print(out, "Inputs A1 = " + value(wb, "Inputs", "A1"));
            print(out, "Mid    A1 = " + value(wb, "Mid", "A1") + "   (Inputs!A1*2)");
            print(out, "Out    A1 = " + value(wb, "Out", "A1") + "   (Mid!A1+1)");
            wb.set("Inputs", "A1", 100);

            print(out, "");
            print(out, "== recalculating ONE sheet is not enough, and says so by being wrong ==");
            wb.recalc("Out");
            print(out, "after recalc(wb, \"Out\") : Out A1 = " + value(wb, "Out", "A1") + "   (stale; correct is 201)");

            print(out, "");
            print(out, "== recalculating the WORKBOOK orders across sheets ==");
            var r = wb.recalc();
            print(out, "evaluated = " + r.evaluated());
            print(out, "changed   = " + r.changed());
            print(out, "circular  = " + r.circular());
            print(out, "Mid A1 = " + value(wb, "Mid", "A1") + "   (Inputs!A1*2)");
            print(out, "Out A1 = " + value(wb, "Out", "A1") + "   (transitive: needed the NEW Mid)");
            print(out, "Out B1 = " + value(wb, "Out", "B1") + "   (SUM(Mid!A1:A2)+Inputs!A1)");

            print(out, "");
            print(out, "== a cycle ACROSS sheets is reported, not iterated ==");
            print(out, "Cycle  B1 (healthy neighbour) = " + value(wb, "Cycle", "B1"));

            print(out, "");
            print(out, "== the new values persist, and the formulas survive ==");
            var target = work.resolve("tmp_xlsx_wbrecalc.xlsx");
            wb.save(target);
            var again = XlsxWorkbook.open(target);
            print(out, "Out A1 value   = " + value(again, "Out", "A1"));
            print(out, "Out A1 formula = " + again.cell("Out", "A1").formula());
            print(out, "Mid A1 value   = " + value(again, "Mid", "A1"));
            print(out, "Mid A1 formula = " + again.cell("Mid", "A1").formula());
            Files.delete(target);
        });
    }

    private XlsxWorkbookRecalcTest() {}
}
