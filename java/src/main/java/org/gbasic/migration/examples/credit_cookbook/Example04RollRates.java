package org.gbasic.migration.examples.credit_cookbook;

import static org.gbasic.migration.examples.credit_cookbook.Example01TheStatusTable.date;
import static org.gbasic.migration.examples.credit_cookbook.Example01TheStatusTable.n;
import static org.gbasic.migration.examples.credit_cookbook.Example01TheStatusTable.principal;
import static org.gbasic.migration.runtime.GbOps.Arithmetic.DIVIDE;
import static org.gbasic.migration.runtime.GbOps.Arithmetic.SUBTRACT;
import static org.gbasic.migration.runtime.GbOps.Comparison.EQ;
import static org.gbasic.migration.runtime.GbOps.Comparison.GT;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;

import java.util.ArrayList;
import java.util.Map;
import org.gbasic.migration.examples.credit_cookbook.Example01TheStatusTable.Recipe;
import org.gbasic.migration.stdlib.Credit;

/** Converted from examples/credit_cookbook/04_roll_rates.bas. */
public final class Example04RollRates {
    private static final Recipe R = new Recipe("04_roll_rates");
    private static final String CURRENT = "current";

    private Example04RollRates() {}

    public static void main(String[] args) {
        R.run(Example04RollRates::report);
    }

    private static void report() {
        var jan = date("2026-01-01");
        var amount = principal();
        var book = new ArrayList<>();
        for (int i = 1; i <= 8; i++) book.add(plain("C" + format(n(i)), jan, amount, n(11)));
        book.add(plain("D1", jan, amount, n(3)));
        book.add(plain("D2", jan, amount, n(4)));
        var full = R.call("credit", "observe", 35, 10,
                () -> Credit.observe(book, R.observationDates(jan, 33, 29, 41), "mba"));
        var sep = date("2026-09-01");
        var oct = date("2026-10-01");
        var table = new ArrayList<>();
        for (Object row : R.rows(full, 41, 3)) {
            Object gone = R.and(R.or(R.cmp(EQ, R.dot(row, "id", 42, 14, 15), "C7", 42, 18),
                    () -> R.cmp(EQ, R.dot(row, "id", 42, 29, 30), "C8", 42, 33), 42, 25),
                    () -> R.cmp(GT, R.dot(row, "as_of", 42, 46, 47), sep, 42, 53), 42, 41);
            if (R.condition(R.not(gone, 43, 8), 43, 5)) table.add(row);
        }
        Object rr = R.call("credit", "roll_rates", 48, 8, () -> Credit.rollRates(table, sep, oct));
        Object m = R.call("credit", "migration", 49, 7, () -> Credit.migration(table, sep, oct));

        print("from `current`, 2026-09-01 to 2026-10-01");
        print("  loans in the bucket:  " + format(byBucket(rr, "starting", CURRENT, 52, 44)));
        print("  stayed current:       " + pct(transition(rr, "rates", CURRENT, 53, 41)));
        print("  went unobserved:      " + pct(byBucket(rr, "unobserved", CURRENT, 54, 41)));

        Object stayed = transition(m, "counts", CURRENT, 58, 12);
        Object survivors = R.math(SUBTRACT, byBucket(m, "starting", CURRENT, 59, 17),
                byBucket(m, "unobserved", CURRENT, 59, 41), 59, 38);
        print("");
        print("counting only the loans still visible:");
        print("  " + format(stayed) + " of " + format(survivors) + " = "
                + pct(R.math(DIVIDE, stayed, survivors, 63, 23)) + " stayed current");
        print("counting the whole starting bucket, as the library does:");
        print("  " + format(stayed) + " of " + format(byBucket(m, "starting", CURRENT, 65, 48))
                + " = " + pct(transition(rr, "rates", CURRENT, 66, 16)));
        print("The first number is not wrong arithmetic. It answers a different");
        print("question, and nothing on a report distinguishes them.");

        print("");
        print("nothing was charged off in September:");
        print("  loans in the bucket:  " + format(byBucket(rr, "starting", "charged_off", 73, 44)));
        print("  roll to current:      " + pct(transition(rr, "rates", "charged_off", 74, 41)));
        print("  is that unknown?      " + format(R.condition(
                transition(rr, "rates", "charged_off", 75, 55) == UNKNOWN, 75, 46)));
        print("  is that zero?         " + format(R.cmp(EQ,
                transition(rr, "rates", "charged_off", 76, 44), n(0), 76, 77)));
    }

    private static Object byBucket(Object result, String key, String bucket, int line, int col) {
        return R.index(R.dot(result, key, line, col, col + 1), bucket, line, col + key.length() + 1);
    }

    private static Object transition(Object result, String key, String from, int line, int col) {
        return R.index(byBucket(result, key, from, line, col), CURRENT, line, col + key.length() + from.length() + 5);
    }

    static Map<String, Object> terms(Object opened, Object amount) {
        return R.terms(opened, amount, 81);
    }

    static Map<String, Object> plain(Object id, Object opened, Object amount, Object count) {
        Object loan = terms(opened, amount);
        return R.entry(id, loan, R.stream(loan, count, 90, 92, 93));
    }

    static String pct(Object rate) {
        return R.pct(rate, "unknown", 99, 102);
    }
}
