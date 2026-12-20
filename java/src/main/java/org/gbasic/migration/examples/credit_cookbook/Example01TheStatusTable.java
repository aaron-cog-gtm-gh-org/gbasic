package org.gbasic.migration.examples.credit_cookbook;

import static org.gbasic.migration.runtime.GbValues.record;
import static org.gbasic.migration.runtime.GbOps.Arithmetic.ADD;
import static org.gbasic.migration.runtime.GbOps.Arithmetic.MULTIPLY;
import static org.gbasic.migration.runtime.GbOps.Comparison.EQ;
import static org.gbasic.migration.runtime.GbOps.Comparison.LE;
import static org.gbasic.migration.runtime.GbOps.Comparison.LT;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.runtime.GbWarnings;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Credit;
import org.gbasic.migration.stdlib.Lending;

/** Converted from examples/credit_cookbook/01_the_status_table.bas. */
public final class Example01TheStatusTable {
    private static final Recipe R = new Recipe("01_the_status_table");

    private Example01TheStatusTable() {}

    public static void main(String[] args) {
        R.run(Example01TheStatusTable::report);
    }

    private static void report() {
        Object jan = date("2026-01-01");
        Object apr = date("2026-04-01");
        Money amount = principal();
        var book = List.of(
                entry("L1", terms(jan, amount), n(11)), entry("L2", terms(jan, amount), n(3)),
                entry("L3", terms(jan, amount), n(11)), entry("L4", terms(apr, amount), n(8)),
                entry("L5", terms(apr, amount), n(8)), entry("L6", terms(apr, amount), n(8)));
        var table = R.call("credit", "observe", 43, 11,
                () -> Credit.observe(book, R.observationDates(jan, 40, 29, 41), "mba"));

        print("rows in the table: " + format(R.call("credit", "check", 47, 40, () -> Credit.check(table))));
        print("  not 72 — a loan contributes a row only from the month it was");
        print("  written. Emitting rows before origination would put unwritten");
        print("  loans in `current` and inflate every denominator behind them.");

        print("");
        print("the loans, on 2026-12-01:");
        Object dec = date("2026-12-01");
        for (Object row : R.rows(table, 55, 3)) {
            if (R.test(EQ, R.dot(row, "as_of", 56, 9, 10), dec, 56, 5, 16)) {
                print("  " + format(R.dot(row, "id", 57, 19, 20)) + "  "
                        + format(fill(R.dot(row, "status", 57, 38, 39), n(14)))
                        + format(R.dot(row, "balance", 57, 64, 65)));
            }
        }

        print("");
        print("L2, which paid three times and stopped:");
        for (Object row : R.rows(table, 64, 3)) {
            if (R.test(EQ, R.dot(row, "id", 65, 9, 10), "L2", 65, 5, 13)) {
                print("  " + ymd(R.dot(row, "as_of", 66, 25, 26))
                        + "  " + format(R.dot(row, "status", 66, 46, 47)));
            }
        }
    }

    static Map<String, Object> terms(Object opened, Object amount) {
        return R.terms(opened, amount, 73);
    }

    static Map<String, Object> entry(Object id, Object loan, Object count) {
        return R.entry(id, loan, R.stream(loan, count, 81, 83, 84));
    }

    static String ymd(Object value) {
        return R.ymd(value, 90, 94);
    }

    static String two(Object value) {
        return R.two(value, 94);
    }

    static Object fill(Object value, Object width) {
        return R.fill(value, width, 102);
    }

    static GbNumber n(long value) {
        return GbNumber.integer(value);
    }

    static GbDateTime date(String value) {
        return GbDateTime.parseCivil(value);
    }

    static Money principal() {
        return Money.of("USD", "12000.00");
    }

    static final class Recipe {
        private static final GbDuration MONTH = GbDuration.fromTotals(1, 0);
        private final String source;

        Recipe(String name) {
            source = "examples/credit_cookbook/" + name + ".bas";
        }

        GbOps.Site site(int line, int col) {
            return new GbOps.Site(source, line, col);
        }

        void run(Runnable report) {
            try {
                GbWarnings.inNewRun(report);
            } catch (GbRuntimeException error) {
                GbPrint.print(System.err, error.diagnostic());
                System.exit(1);
            }
        }

        <T> T call(String library, String function, int line, int col, Supplier<T> body) {
            return GbOps.libraryCall(library, function, site(line, col), body);
        }

        void refusal(Runnable body) {
            try {
                body.run();
            } catch (GbRuntimeException error) {
                print("");
                print("refused: " + error.getMessage());
            }
        }

        Object dot(Object row, String key, int line, int access, int field) {
            return GbOps.field(row, key, site(line, field), site(line, access));
        }

        Object index(Object row, Object key, int line, int col) {
            return GbOps.index(row, key, site(line, col));
        }

        List<?> rows(Object value, int line, int col) {
            return GbOps.iterable(value, site(line, col));
        }

        Object cmp(GbOps.Comparison op, Object a, Object b, int line, int col) {
            return GbOps.compare(op, a, b, site(line, col));
        }

        boolean condition(Object value, int line, int col) {
            return GbOps.condition(value, site(line, col));
        }

        boolean test(GbOps.Comparison op, Object a, Object b, int line, int condCol, int cmpCol) {
            return condition(cmp(op, a, b, line, cmpCol), line, condCol);
        }

        Object and(Object left, Supplier<Object> right, int line, int col) {
            return logical(true, left, right, line, col);
        }

        Object or(Object left, Supplier<Object> right, int line, int col) {
            return logical(false, left, right, line, col);
        }

        private Object logical(boolean and, Object left, Supplier<Object> right, int line, int col) {
            if (left != UNKNOWN && condition(left, line, col) != and) return !and;
            Object result = right.get();
            if (result != UNKNOWN && condition(result, line, col) != and) return !and;
            return left == UNKNOWN || result == UNKNOWN ? UNKNOWN : and;
        }

        Object not(Object value, int line, int col) {
            return value == UNKNOWN ? UNKNOWN : !condition(value, line, col);
        }

        Object math(GbOps.Arithmetic op, Object a, Object b, int line, int col) {
            return GbOps.arithmetic(op, a, b, site(line, col));
        }

        Object addMonths(Object opened, Object k, int line, int addCol, int mulCol) {
            return math(ADD, opened, math(MULTIPLY, MONTH, k, line, mulCol), line, addCol);
        }

        List<Object> observationDates(Object start, int line, int addCol, int mulCol) {
            var dates = new ArrayList<>();
            for (int k = 0; k <= 11; k++) dates.add(addMonths(start, n(k), line, addCol, mulCol));
            return dates;
        }

        Map<String, Object> terms(Object opened, Object amount, int line) {
            return call("lending", "loan", line, 10, () -> Lending.loan(Map.of(
                    "principal", amount, "rate", GbNumber.parse("0.09"), "term", n(24), "opened", opened,
                    "basis", "amortized", "waterfall", "fees_interest_principal", "day_count", "30/360")));
        }

        List<Object> stream(Object loan, Object count, int paymentLine, int loopLine, int eventLine) {
            Object due = call("lending", "payment", paymentLine, 9, () -> Lending.payment(loan));
            var events = new ArrayList<>();
            GbNumber limit = GbOps.number(count);
            if (limit == null) throw site(loopLine, 3).error(1003, "for bounds and step must be numbers");
            Object k = limit.kind() == GbNumber.Kind.DECIMAL ? GbNumber.parse("1.0") : n(1);
            for (; test(LE, k, limit, loopLine, 3, 3); k = math(ADD, k, n(1), loopLine, 3)) {
                events.add(event(addMonths(dot(loan, "opened", eventLine, 32, 24), k,
                        eventLine, 32, 44), due));
            }
            return events;
        }

        Map<String, Object> event(Object on, Object amount) {
            return record("on", on, "kind", "payment", "amount", amount);
        }

        Map<String, Object> entry(Object id, Object loan, List<Object> events) {
            return record("id", id, "loan", loan, "events", events);
        }

        Map<String, Object> payoffEntry(Object id, Object loan, List<Object> events, Object after, int line) {
            Object clearOn = addMonths(dot(loan, "opened", line, 15, 16),
                    math(ADD, after, n(1), line, 47), line, 23, 35);
            Object quote = call("lending", "payoff", line + 1, 11, () -> Lending.payoff(loan, events, clearOn));
            events.add(event(clearOn, dot(quote, "total", line + 2, 65, 66)));
            return entry(id, loan, events);
        }

        String ymd(Object date, int line, int twoLine) {
            return format(dot(date, "year", line, 25, 18)) + "-"
                    + two(dot(date, "month", line, 33, 38), twoLine) + "-"
                    + two(dot(date, "day", line, 54, 59), twoLine);
        }

        String two(Object value, int line) {
            return (test(LT, value, n(10), line, 3, 8) ? "0" : "") + format(value);
        }

        Object fill(Object value, Object width, int line) {
            Object out = value;
            while (test(LT, n(length(out, line)), width, line, 3, 18)) {
                out = math(ADD, out, " ", line + 1, 15);
            }
            return out;
        }

        private int length(Object value, int line) {
            if (value instanceof String text) return GbText.len(text);
            if (value instanceof List<?> list) return list.size();
            throw site(line, 18).error(1003, "len expects string or array");
        }

        String pct(Object rate, String missing, int ifLine, int roundLine) {
            if (condition(rate == UNKNOWN, ifLine, 3)) return missing;
            Object scaled = math(MULTIPLY, rate, n(100), roundLine, 25);
            GbNumber number = GbOps.number(scaled);
            if (number == null) throw site(roundLine, 36).error(1003, "round expects a number");
            // The native binary64 round converts its scaled value to signed 64 bits.
            if (number.kind() == GbNumber.Kind.INEXACT && !(number.doubleValue() * 10 + 0.5 < 0x1p63)) {
                return format(GbNumber.inexact((double) Long.MIN_VALUE / 10)) + "%";
            }
            return format(number.round(1)) + "%";
        }
    }
}
