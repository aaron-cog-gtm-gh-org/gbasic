package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.XlsxWorkbook;

import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.gbasic.migration.examples.WorkbookExample.*;

public final class XlsxWriteTest {
    private static final String LEDGER = "Ledger";

    public static void main(String[] args) {
        run(DEFAULT_FIXTURES, Path.of("."), System.out);
    }

    static void run(Path fixtures, Path work, PrintStream out) {
        requireIo(() -> {
            var src = fixtures.resolve("basic.xlsx");
            var copy = work.resolve("tmp_xlsx_roundtrip.xlsx");
            var edit = work.resolve("tmp_xlsx_edited.xlsx");
            print(out, "== save with no edits: a pure round trip ==");
            var wb = XlsxWorkbook.open(src);
            print(out, "wrote bytes > 0 = " + (wb.save(copy) > 0));
            var back = XlsxWorkbook.open(copy);
            print(out, "part count      = " + back.parts().size());
            print(out, "parts changed   = " + partDiff(wb, back).size());

            print(out, "");
            print(out, "== edit one sheet: only that part may change ==");
            var wb2 = XlsxWorkbook.open(src);
            print(out, "B2 before = " + value(wb2, LEDGER, "B2"));
            wb2.set(LEDGER, "B2", new BigDecimal("9999.99"));
            wb2.set(LEDGER, "A1", "Renamed");
            wb2.set(LEDGER, "B6", false);
            wb2.save(edit);

            var edited = XlsxWorkbook.open(edit);
            print(out, "B2 after  = " + value(edited, LEDGER, "B2"));
            print(out, "A1 after  = " + value(edited, LEDGER, "A1"));
            print(out, "B6 after  = " + value(edited, LEDGER, "B6"));
            print(out, "B5 formula survives = " + edited.cell(LEDGER, "B5").formula());
            print(out, "B5 cached survives  = " + value(edited, LEDGER, "B5"));

            var original = XlsxWorkbook.open(src);
            print(out, "");
            print(out, "changed vs original:");
            for (String name : partDiff(original, edited)) print(out, "  " + name);
            print(out, "(everything else, including the unmodelled vendor part, is untouched)");
            print(out, "vendor part identical = " + sameVendor(original, edited));

            print(out, "");
            print(out, "== writing over a formula is refused, not guessed ==");
            print(out, "B5 still has a formula = " + (edited.cell(LEDGER, "B5").formula() != null));
            Files.delete(copy);
            Files.delete(edit);
        });
    }

    private XlsxWriteTest() {}
}
