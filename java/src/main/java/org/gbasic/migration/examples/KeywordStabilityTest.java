package org.gbasic.migration.examples;

import java.io.PrintStream;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Dates;

public final class KeywordStabilityTest {
    private KeywordStabilityTest() {}

    public static void main(String[] args) {
        run(System.out, System.err);
    }

    static void run(PrintStream out, PrintStream err) {
        // examples/keyword_stability_test.bas:4: `{date}` binds the civil date 2026-05-15.
        GbDateTime today = GbDateTime.parseCivil("2026-05-15");

        // examples/keyword_stability_test.bas:6-8: `end` and `next` are ordinary variable names here.
        GbNumber end = GbNumber.integer(5);
        GbNumber next = GbNumber.integer(10);
        GbPrint.print(out, end.calculate(GbNumber.Operator.ADD, next, code -> warn(err, code, 8, 11)));

        // examples/keyword_stability_test.bas:10-13: dates modifiers `end of month` and `next monday`.
        GbDateTime x = Dates.endOfMonth(today);
        GbDateTime y = Dates.nextMonday(today);
        GbPrint.print(out, x);
        GbPrint.print(out, y);

        // examples/keyword_stability_test.bas:15-16: label `end:` is fallen into; it is never a jump target.
        GbPrint.print(out, "ok");

        // examples/keyword_stability_test.bas:18-21
        end = GbNumber.integer(1);
        if (end.compare(GbNumber.integer(1)) == GbNumber.Order.EQUAL) {
            GbPrint.print(out, "works");
        }

        // examples/keyword_stability_test.bas:36-38: `loop` is a plain identifier.
        GbNumber loop = GbNumber.integer(3);
        GbPrint.print(out, loop);
        GbPrint.print(out, countsToTwo(err));
    }

    /** examples/keyword_stability_test.bas:41-47: label `loop:` and `goto loop` form a counted loop. */
    static GbNumber countsToTwo(PrintStream err) {
        GbNumber i = GbNumber.integer(0);
        do {
            i = i.calculate(GbNumber.Operator.ADD, GbNumber.integer(1), code -> warn(err, code, 44, 9));
        } while (i.compare(GbNumber.integer(2)) == GbNumber.Order.LESS);
        return i;
    }

    private static void warn(PrintStream err, int code, int line, int column) {
        GbPrint.print(err, "warning " + code + " at examples/keyword_stability_test.bas:" + line + ":" + column);
    }
}
