package org.gbasic.migration.examples.credit_cookbook;

import static org.gbasic.migration.examples.credit_cookbook.Example01TheStatusTable.date;
import static org.gbasic.migration.examples.credit_cookbook.Example01TheStatusTable.n;
import static org.gbasic.migration.examples.credit_cookbook.Example01TheStatusTable.principal;
import static org.gbasic.migration.runtime.GbOps.Arithmetic.ADD;
import static org.gbasic.migration.runtime.GbOps.Comparison.EQ;
import static org.gbasic.migration.runtime.GbOps.Comparison.LE;
import static org.gbasic.migration.runtime.GbOps.Comparison.NE;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.examples.credit_cookbook.Example01TheStatusTable.Recipe;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.stdlib.Credit;

/** Converted from examples/credit_cookbook/05_vintage.bas. */
public final class Example05Vintage {
    private static final Recipe R = new Recipe("05_vintage");
    private static final String Q1 = "2026-Q1";

    private Example05Vintage() {}

    public static void main(String[] args) {
        R.run(Example05Vintage::report);
    }

    private static void report() {
        var jan = date("2026-01-01");
        var apr = date("2026-04-01");
        var jul = date("2026-07-01");
        var amount = principal();
        var book = new ArrayList<>();
        for (Object cohort : List.of(Map.of("opened", jan, "tag", "A", "prepay", n(2)),
                Map.of("opened", apr, "tag", "B", "prepay", n(0)),
                Map.of("opened", jul, "tag", "C", "prepay", n(0)))) {
            for (int i = 1; i <= 10; i++) {
                Object id = R.math(ADD, R.dot(cohort, "tag", 29, 13, 14), format(n(i)), 29, 18);
                if (R.test(LE, n(i), n(2), 30, 7, 12)) {
                    book.add(plain(id, R.dot(cohort, "opened", 31, 34, 35), amount, n(2)));
                } else if (R.test(LE, n(i), R.math(ADD, n(2), R.dot(cohort, "prepay", 32, 26, 27),
                        32, 23), 32, 12, 17)) {
                    book.add(prepaid(id, R.dot(cohort, "opened", 33, 36, 37), amount, n(4)));
                } else {
                    book.add(plain(id, R.dot(cohort, "opened", 35, 34, 35), amount, n(11)));
                }
            }
        }
        var table = R.call("credit", "observe", 44, 11,
                () -> Credit.observe(book, R.observationDates(jan, 42, 29, 41), "mba"));
        Object original = R.call("credit", "vintage", 46, 7,
                () -> Credit.vintage(table, Map.of("basis", "original", "cohort_by", "quarter")));

        print("cumulative bad rate by months on book (basis: original)");
        print("");
        String header = format(pad("age", n(5)));
        for (Object cohort : cohorts(original, 51)) header += "  " + format(pad(cohort, n(10)));
        print(GbText.trim(header));
        for (int age = 0; age <= 11; age++) {
            String line = format(pad(format(n(age)), n(5)));
            boolean any = false;
            for (Object cohort : cohorts(original, 58)) {
                Object rate = atAge(original, cohort, n(age));
                if (R.condition(rate == UNKNOWN, 60, 7)) {
                    line += "  " + format(pad("-", n(10)));
                } else {
                    line += "  " + format(pad(pct(rate), n(10)));
                    any = true;
                }
            }
            if (R.condition(any, 67, 5)) print(GbText.trim(line));
        }

        print("");
        print("  a dash is NO DATA, not a zero. The 2026-Q3 cohort is five months");
        print("  old; it has no month-nine bad rate to report.");
        Object outstanding = R.call("credit", "vintage", 85, 7,
                () -> Credit.vintage(table, Map.of("basis", "outstanding", "cohort_by", "quarter")));
        print("");
        print("the January cohort at month 9:");
        print("  original     " + pct(atAge(original, Q1, n(9))) + "   (2 bad out of the 10 written)");
        print("  outstanding  " + pct(atAge(outstanding, Q1, n(9)))
                + "   (2 bad out of the " + format(atRisk(outstanding, Q1, n(9))) + " still on the book)");
        print("  the two differ: " + format(R.cmp(NE, atAge(original, Q1, n(9)),
                atAge(outstanding, Q1, n(9)), 93, 64)));
        R.refusal(() -> refuseMissingBasis(table));
    }

    private static List<?> cohorts(Object result, int line) {
        int col = line == 51 ? 17 : 19;
        return R.rows(R.dot(result, "cohorts", line, col + 1, col + 2), line, line == 51 ? 3 : 5);
    }

    static Object refuseMissingBasis(Object table) {
        return R.call("credit", "vintage", 98, 7, () -> Credit.vintage(table, Map.of("cohort_by", "quarter")));
    }

    static Object atAge(Object result, Object cohort, Object age) {
        return point(result, cohort, age, "rate", 141);
    }

    static Object atRisk(Object result, Object cohort, Object age) {
        return point(result, cohort, age, "at_risk", 150);
    }

    private static Object point(Object result, Object cohort, Object age, String field, int line) {
        for (Object p : R.rows(R.index(R.dot(result, "series", line, 3, 18),
                cohort, line, 25), line, 3)) {
            if (R.test(EQ, R.dot(p, "age", line + 1, 14, 9), age, line + 1, 5, 14)) {
                return R.dot(p, field, line + 2, 7, 15);
            }
        }
        return UNKNOWN;
    }

    static Map<String, Object> terms(Object opened, Object amount) {
        return R.terms(opened, amount, 109);
    }

    static List<Object> stream(Object loan, Object count) {
        return R.stream(loan, count, 117, 119, 120);
    }

    static Map<String, Object> plain(Object id, Object opened, Object amount, Object count) {
        Object loan = terms(opened, amount);
        return R.entry(id, loan, stream(loan, count));
    }

    static Map<String, Object> prepaid(Object id, Object opened, Object amount, Object after) {
        Object loan = terms(opened, amount);
        var events = stream(loan, after);
        return R.payoffEntry(id, loan, events, after, 134);
    }

    static String pct(Object rate) {
        return R.pct(rate, "-", 159, 162);
    }

    static Object pad(Object value, Object width) {
        return R.fill(value, width, 167);
    }
}
