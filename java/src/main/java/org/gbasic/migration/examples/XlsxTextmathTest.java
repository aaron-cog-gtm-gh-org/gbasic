package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.XlsxWorkbook;

import java.io.PrintStream;
import java.util.HashMap;
import java.util.Map;

import static org.gbasic.migration.examples.WorkbookExample.*;

public final class XlsxTextmathTest {
    public static void main(String[] args) {
        requireIo(() -> report(XlsxWorkbook.open(DEFAULT_FIXTURES.resolve("textmath.xlsx")), System.out));
    }

    static void report(XlsxWorkbook wb, PrintStream out) {
        String sheet = wb.sheets().get(0);
        var result = wb.check(sheet);
        print(out, "formulas judged = " + (result.agree() + result.disagree()));
        print(out, "disagree        = " + result.disagree());
        print(out, "unsupported     = " + result.unsupported());
        for (var note : result.notes()) {
            print(out, "  " + note.verdict() + "  " + note.ref() + "  " + note.formula());
            print(out, "      computed=" + note.computed() + "  cached=" + note.cached()
                    + "  blocked_by=" + note.blockedBy());
        }

        Map<String, Object> byRef = new HashMap<>();
        for (var cell : wb.cells(sheet)) byRef.put(cell.ref(), cell.value());
        print(out, "");
        print(out, "every case, by label:");
        for (int row = 2; row <= 80; row++) {
            Object label = byRef.get("D" + row);
            if (label != null) {
                Object shown = byRef.get("E" + row);
                print(out, "  " + show(label) + " = " + (shown == null ? "(empty)" : show(shown)));
            }
        }
    }

    private XlsxTextmathTest() {}
}
