package org.gbasic.migration.examples.credit_cookbook;

import static org.gbasic.migration.examples.credit_cookbook.Example01TheStatusTable.date;
import static org.gbasic.migration.examples.credit_cookbook.Example01TheStatusTable.n;
import static org.gbasic.migration.examples.credit_cookbook.Example01TheStatusTable.principal;
import static org.gbasic.migration.runtime.GbOps.Arithmetic.SUBTRACT;
import static org.gbasic.migration.runtime.GbOps.Comparison.EQ;
import static org.gbasic.migration.runtime.GbOps.Comparison.GE;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.record;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.examples.credit_cookbook.Example01TheStatusTable.Recipe;
import org.gbasic.migration.runtime.GbOps.Comparison;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Credit;

/** Converted from examples/credit_cookbook/06_losses.bas. */
public final class Example06Losses {
    private static final Recipe R = new Recipe("06_losses");

    private Example06Losses() {}

    public static void main(String[] args) {
        R.run(Example06Losses::report);
    }

    private static void report() {
        var jan = date("2026-01-01");
        var amount = principal();
        var book = new ArrayList<>();
        for (int i = 1; i <= 6; i++) book.add(plain("G" + format(n(i)), jan, amount, n(11)));
        book.add(plain("X1", jan, amount, n(2)));
        book.add(plain("X2", jan, amount, n(2)));
        var observed = R.call("credit", "observe", 30, 14,
                () -> Credit.observe(book, R.observationDates(jan, 28, 29, 41), "mba"));

        var nov = date("2026-11-01");
        var recovery = Money.of("USD", "1500.00");
        var table = lossRows(observed, date("2026-10-01"), nov, date("2026-12-01"), recovery);
        Object result = R.call("credit", "losses", 60, 7,
                () -> Credit.losses(table, Map.of("cohort_by", "quarter")));

        print("charge-offs by cohort");
        for (Object cohort : R.rows(R.dot(result, "cohorts", 63, 18, 19), 63, 3)) {
            Object s = R.index(R.dot(result, "by_cohort", 64, 10, 11), cohort, 64, 20);
            print("  " + format(cohort));
            print("    accounts written off:  " + format(R.dot(s, "count", 66, 49, 50)));
            print("    gross charge-offs:     " + format(R.dot(s, "gross", 67, 49, 50)));
            print("    recoveries:            " + format(R.dot(s, "recoveries", 68, 49, 50)));
            print("    net charge-offs:       " + format(R.dot(s, "net", 69, 49, 50)));
        }
        print("");
        print("gross and net differ by the recoveries: ");
        Object s = R.index(R.dot(result, "by_cohort", 74, 8, 9),
                R.index(R.dot(result, "cohorts", 74, 20, 21), n(0), 74, 28), 74, 18);
        print("  " + format(R.math(SUBTRACT, R.dot(s, "gross", 75, 23, 24),
                R.dot(s, "recoveries", 75, 33, 34), 75, 30)) + " = " + format(R.dot(s, "net", 75, 64, 65)));
        print("");
        print("each account is counted once: " + format(R.dot(result, "count", 81, 59, 60)) + " accounts");

        R.refusal(() -> refuseMissingBalance(table, nov));
        R.refusal(() -> refuseEarlyRecovery(table, date("2026-03-01"), recovery));
    }

    static List<Object> lossRows(Object observed, Object oct, Object nov, Object dec, Object taken) {
        var table = new ArrayList<>();
        for (Object r : R.rows(observed, 41, 3)) {
            Object row = r;
            if (match(r, "X1", GE, oct, 43)) row = chargeOff(r, 44);
            if (match(r, "X2", GE, nov, 47)) row = chargeOff(r, 48);
            if (match(r, "X1", EQ, dec, 53)) row = withRecovery(chargeOff(r, 54), taken);
            table.add(row);
        }
        return table;
    }

    static Object refuseMissingBalance(Object table, Object nov) {
        var bare = new ArrayList<>();
        for (Object r : R.rows(table, 90, 3)) {
            if (match(r, "X2", EQ, nov, 91)) {
                bare.add(record("id", R.dot(r, "id", 92, 7, 27),
                        "opened", R.dot(r, "opened", 92, 7, 41),
                        "as_of", R.dot(r, "as_of", 92, 7, 58), "status", "charged_off"));
            } else {
                bare.add(r);
            }
        }
        return R.call("credit", "losses", 98, 7, () -> Credit.losses(bare, Map.of()));
    }

    static Object refuseEarlyRecovery(Object table, Object mar, Object recovery) {
        var early = new ArrayList<>();
        for (Object r : R.rows(table, 109, 3)) {
            if (match(r, "X1", EQ, mar, 110)) {
                early.add(record("id", R.dot(r, "id", 111, 7, 28),
                        "opened", R.dot(r, "opened", 111, 7, 42), "as_of", R.dot(r, "as_of", 111, 7, 59),
                        "status", R.dot(r, "status", 112, 7, 32),
                        "balance", R.dot(r, "balance", 112, 7, 51), "recovery", recovery));
            } else {
                early.add(r);
            }
        }
        return R.call("credit", "losses", 117, 7, () -> Credit.losses(early, Map.of()));
    }

    private static boolean match(Object row, String id, Comparison op, Object date, int line) {
        return R.condition(R.and(R.cmp(EQ, R.dot(row, "id", line, 13, 9), id, line, 13),
                () -> R.cmp(op, R.dot(row, "as_of", line, 32, 25), date, line, 32), line, 20), line, 5);
    }

    private static Map<String, Object> chargeOff(Object row, int line) {
        return record("id", R.dot(row, "id", line, 7, 20), "opened", R.dot(row, "opened", line, 7, 34),
                "as_of", R.dot(row, "as_of", line, 7, 51), "status", "charged_off",
                "balance", R.dot(row, "balance", line + 1, 7, 48));
    }

    private static Map<String, Object> withRecovery(Map<String, Object> row, Object amount) {
        var result = new java.util.LinkedHashMap<>(row);
        result.put("recovery", amount);
        return result;
    }

    static Map<String, Object> plain(Object id, Object opened, Object amount, Object count) {
        Object loan = R.terms(opened, amount, 128);
        return R.entry(id, loan, R.stream(loan, count, 132, 134, 135));
    }
}
