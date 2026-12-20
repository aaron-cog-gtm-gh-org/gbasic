package org.gbasic.migration.examples.credit_cookbook;

import static org.gbasic.migration.examples.credit_cookbook.Example01TheStatusTable.date;
import static org.gbasic.migration.examples.credit_cookbook.Example01TheStatusTable.n;
import static org.gbasic.migration.examples.credit_cookbook.Example01TheStatusTable.principal;
import static org.gbasic.migration.runtime.GbOps.Arithmetic.ADD;
import static org.gbasic.migration.runtime.GbOps.Arithmetic.SUBTRACT;
import static org.gbasic.migration.runtime.GbOps.Comparison.EQ;
import static org.gbasic.migration.runtime.GbOps.Comparison.GT;
import static org.gbasic.migration.runtime.GbOps.Comparison.LE;
import static org.gbasic.migration.runtime.GbOps.Comparison.NE;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.examples.credit_cookbook.Example01TheStatusTable.Recipe;
import org.gbasic.migration.stdlib.Credit;

/** Converted from examples/credit_cookbook/03_migration.bas. */
public final class Example03Migration {
    private static final Recipe R = new Recipe("03_migration");

    private Example03Migration() {}

    public static void main(String[] args) {
        R.run(Example03Migration::report);
    }

    private static void report() {
        var jan = date("2026-01-01");
        var amount = principal();
        var book = List.of(plain("L1", jan, amount, n(11)), plain("L2", jan, amount, n(11)),
                plain("L3", jan, amount, n(11)), plain("L4", jan, amount, n(3)),
                paidOffAt("L5", jan, amount, n(8)), plain("L6", jan, amount, n(11)));
        var full = R.call("credit", "observe", 38, 10,
                () -> Credit.observe(book, R.observationDates(jan, 35, 29, 41), "mba"));

        var sep = date("2026-09-01");
        var oct = date("2026-10-01");
        var table = new ArrayList<>();
        for (Object row : R.rows(full, 46, 3)) {
            if (R.condition(R.or(R.cmp(NE, R.dot(row, "id", 47, 9, 10), "L6", 47, 13),
                    () -> R.cmp(LE, R.dot(row, "as_of", 47, 24, 25), sep, 47, 31), 47, 21), 47, 5)) {
                table.add(row);
            }
        }
        Object result = R.call("credit", "migration", 53, 7, () -> Credit.migration(table, sep, oct));

        print("migration 2026-09-01 to 2026-10-01");
        print("  loans at the start:  " + format(R.dot(result, "total", 56, 45, 46)));
        print("  still observed:      " + format(R.dot(result, "observed", 57, 45, 46)));
        print("  no longer observed:  " + format(R.math(SUBTRACT, R.dot(result, "total", 58, 45, 46),
                R.dot(result, "observed", 58, 55, 56), 58, 53)));
        print("  new since the start: " + format(R.dot(result, "entered", 59, 45, 46)));

        print("");
        print("from            to              n");
        for (Object from : buckets(result, 63)) {
            if (R.test(GT, count(result, "starting", from, 64, 9), n(0), 64, 5, 23)) {
                for (Object to : buckets(result, 65)) {
                    if (R.test(GT, transition(result, from, to, 66, 13), n(0), 66, 9, 28)) {
                        print(row(from, to, transition(result, from, to, 67, 72)));
                    }
                }
                if (R.test(GT, count(result, "unobserved", from, 70, 11), n(0), 70, 7, 27)) {
                    print(row(from, "(unobserved)", count(result, "unobserved", from, 71, 73)));
                }
            }
        }

        print("");
        Object bad = n(0);
        for (Object from : buckets(result, 82)) {
            Object landed = n(0);
            for (Object to : buckets(result, 84)) {
                landed = R.math(ADD, landed, transition(result, from, to, 85, 25), 85, 23);
            }
            if (R.test(NE, R.math(ADD, landed, count(result, "unobserved", from, 87, 17), 87, 15),
                    count(result, "starting", from, 87, 36), 87, 5, 33)) {
                bad = R.math(ADD, bad, n(1), 88, 17);
            }
        }
        print("every starting bucket reconciles: " + format(R.cmp(EQ, bad, n(0), 91, 61)));
        R.refusal(() -> refuseEmptyDate(table, oct));
    }

    static Object refuseEmptyDate(Object table, Object to) {
        return R.call("credit", "migration", 97, 7, () -> Credit.migration(table, date("2020-01-01"), to));
    }

    private static List<?> buckets(Object result, int line) {
        return R.rows(R.dot(result, "buckets", line, 18, 19), line, 3);
    }

    private static Object count(Object result, String field, Object bucket, int line, int col) {
        return R.index(R.dot(result, field, line, col + 1, col + 2), bucket, line, col + field.length() + 2);
    }

    private static Object transition(Object result, Object from, Object to, int line, int col) {
        return R.index(count(result, "counts", from, line, col), to, line, col + 11);
    }

    private static String row(Object from, Object to, Object n) {
        return "  " + format(fill(from, n(14))) + format(fill(to, n(14))) + format(n);
    }

    static Object fill(Object value, Object width) {
        return R.fill(value, width, 141);
    }

    static Map<String, Object> terms(Object opened, Object amount) {
        return R.terms(opened, amount, 108);
    }

    static List<Object> stream(Object loan, Object count) {
        return R.stream(loan, count, 116, 118, 119);
    }

    static Map<String, Object> plain(Object id, Object opened, Object amount, Object count) {
        Object loan = terms(opened, amount);
        return R.entry(id, loan, stream(loan, count));
    }

    static Map<String, Object> paidOffAt(Object id, Object opened, Object amount, Object after) {
        Object loan = terms(opened, amount);
        var events = stream(loan, after);
        return R.payoffEntry(id, loan, events, after, 133);
    }
}
