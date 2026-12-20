package org.gbasic.migration.examples.credit_cookbook;

import static org.gbasic.migration.examples.credit_cookbook.Example01TheStatusTable.date;
import static org.gbasic.migration.examples.credit_cookbook.Example01TheStatusTable.n;
import static org.gbasic.migration.runtime.GbOps.Arithmetic.ADD;
import static org.gbasic.migration.runtime.GbOps.Comparison.LE;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;

import java.util.List;
import org.gbasic.migration.examples.credit_cookbook.Example01TheStatusTable.Recipe;
import org.gbasic.migration.stdlib.Credit;

/** Converted from examples/credit_cookbook/02_delinquency.bas. */
public final class Example02Delinquency {
    private static final Recipe R = new Recipe("02_delinquency");

    private Example02Delinquency() {}

    public static void main(String[] args) {
        R.run(Example02Delinquency::report);
    }

    private static void report() {
        Object apr = date("2026-04-01");
        var unpaid = List.of(date("2026-02-01"), date("2026-03-01"), apr);
        print("date         payments due   mba            ots");
        for (Object d : R.rows(probeDates(), 22, 3)) {
            print("  " + format(ymd(d)) + "   " + format(dueBy(unpaid, d)) + "              "
                    + format(fill(bucket(unpaid, d, "mba", 24, 19), n(15)))
                    + bucket(unpaid, d, "ots", 25, 14));
        }
        print("");
        print("mba is at or ahead of ots on every row above.");

        Object jan = date("2026-01-15");
        print("");
        print("with nothing due yet:");
        print("  mba " + bucket(unpaid, jan, "mba", 39, 20));
        print("  ots " + bucket(unpaid, jan, "ots", 40, 20));
        R.refusal(() -> refuseMethod(unpaid, apr));
    }

    private static List<?> probeDates() {
        return List.of(date("2026-02-02"), date("2026-03-02"), date("2026-04-02"),
                date("2026-04-15"), date("2026-05-15"));
    }

    static Object dueBy(Object unpaid, Object asOf) {
        Object count = n(0);
        for (Object due : R.rows(unpaid, 65, 3)) {
            if (R.test(LE, due, asOf, 66, 5, 10)) {
                count = R.math(ADD, count, n(1), 67, 13);
            }
        }
        return count;
    }

    static Object ymd(Object value) {
        return R.ymd(value, 74, 78);
    }

    static String two(Object value) {
        return R.two(value, 78);
    }

    static Object fill(Object value, Object width) {
        return R.fill(value, width, 86);
    }

    static String refuseMethod(Object unpaid, Object asOf) {
        return bucket(unpaid, asOf, "whatever", 45, 7);
    }

    private static String bucket(Object unpaid, Object asOf, Object method, int line, int col) {
        return R.call("credit", "bucket", line, col, () -> Credit.bucket(unpaid, asOf, method));
    }
}
