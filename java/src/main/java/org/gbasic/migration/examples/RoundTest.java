package org.gbasic.migration.examples;

import java.io.PrintStream;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

/** Converted from examples/round_test.bas. */
public final class RoundTest {
    private RoundTest() {}

    static void check(String label, GbNumber got, GbNumber want, PrintStream out) {
        if (GbPrint.format(got).equals(GbPrint.format(want))) {
            GbPrint.print(out, "ok   " + label);
        } else {
            GbPrint.print(out, "MISMATCH " + label + ": got " + GbPrint.format(got)
                    + ", want " + GbPrint.format(want));
        }
    }

    public static void main(String[] args) {
        PrintStream out = System.out;
        check("round up", GbNumber.parse("3.7").round(), GbNumber.integer(4), out);
        check("round down", GbNumber.parse("3.2").round(), GbNumber.integer(3), out);
        check("negative rounds away from zero", GbNumber.parse("-3.7").round(), GbNumber.integer(-4), out);
        check("a half rounds away from zero", GbNumber.parse("2.5").round(), GbNumber.integer(3), out);
        check("and so does a negative half", GbNumber.parse("-2.5").round(), GbNumber.integer(-3), out);
        check("a whole number is itself", GbNumber.integer(5).round(), GbNumber.integer(5), out);

        check("the default is zero places", GbNumber.parse("3.14159").round(), GbNumber.integer(3), out);

        check("two arguments still round to places",
                GbNumber.parse("3.14159").round(2), GbNumber.parse("3.14"), out);
        check("and to more places",
                GbNumber.parse("3.14159").round(4), GbNumber.parse("3.1416"), out);
        check("zero places asked for explicitly",
                GbNumber.parse("3.7").round(0), GbNumber.integer(4), out);

        check("the forms agree", GbNumber.parse("3.7").round(), GbNumber.parse("3.7").round(0), out);
        check("the forms agree on a negative",
                GbNumber.parse("-8.5").round(), GbNumber.parse("-8.5").round(0), out);
    }
}
