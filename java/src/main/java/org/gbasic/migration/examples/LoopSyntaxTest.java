package org.gbasic.migration.examples;

import java.io.PrintStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;

import static org.gbasic.migration.runtime.GbNumber.Operator.ADD;
import static org.gbasic.migration.runtime.GbNumber.Operator.MULTIPLY;
import static org.gbasic.migration.runtime.GbNumber.Operator.SUBTRACT;
import static org.gbasic.migration.runtime.GbNumber.integer;
import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class LoopSyntaxTest {
    private LoopSyntaxTest() {}

    public static void main(String[] args) {
        run(System.out, System.getenv("GBASIC_NO_SUCH_VAR"));
    }

    static void run(PrintStream out, String environmentValue) {
        List<Boolean> results = new ArrayList<>();
        Consumer<Check> check = item -> results.add(item.report(out));

        GbPrint.print(out, "-- `next` closes a for loop, and `end for` still does");
        terminators(check);

        GbPrint.print(out, "");
        GbPrint.print(out, "-- break and continue can name the loop they mean");
        countedLoopFlow(check);

        GbPrint.print(out, "");
        GbPrint.print(out, "-- compound assignment is exactly `x = x op e`");
        compoundAssignments(check);

        GbPrint.print(out, "");
        GbPrint.print(out, "-- default(value, fallback)");
        defaults(check, environmentValue);
        forEachFlow(check);

        int bad = 0;
        for (boolean verdict : results) {
            if (!verdict) {
                bad++;
            }
        }
        GbPrint.print(out, "");
        GbPrint.print(out, "checks: " + results.size());
        GbPrint.print(out, "mismatches: " + bad);
    }

    record Check(String label, Object expected, Object actual) {
        boolean report(PrintStream out) {
            boolean matches = expected instanceof GbNumber e && actual instanceof GbNumber a
                    ? e.compare(a) == GbNumber.Order.EQUAL
                    : expected.equals(actual);
            if (matches) {
                GbPrint.print(out, "ok   " + label);
            } else {
                GbPrint.print(out, "MISMATCH " + label + ": expected '" + GbPrint.format(expected)
                        + "', got '" + GbPrint.format(actual) + "'");
            }
            return matches;
        }
    }

    static void terminators(Consumer<Check> check) {
        StringBuilder seen = new StringBuilder();
        for (int i = 1; i <= 3; i++) {
            seen.append(i);
        }
        check.accept(new Check("next NAME closes the loop", "123", seen.toString()));

        seen.setLength(0);
        for (int i = 1; i <= 3; i++) {
            seen.append(i);
        }
        check.accept(new Check("bare next closes it too", "123", seen.toString()));

        seen.setLength(0);
        for (int i = 1; i <= 3; i++) {
            seen.append(i);
        }
        check.accept(new Check("and end for is unchanged", "123", seen.toString()));

        seen.setLength(0);
        for (String letter : List.of("a", "b", "c")) {
            seen.append(letter);
        }
        check.accept(new Check("for each takes the element name", "abc", seen.toString()));

        int next = 41;
        next += 1;
        check.accept(new Check("`next` is still an ordinary variable name", 42, next));
        String loop = "loop";
        check.accept(new Check("`loop` is an ordinary variable name too", "loop", loop));
    }

    static void countedLoopFlow(Consumer<Check> check) {
        StringBuilder pairs = new StringBuilder();
        outer:
        for (int x = 1; x <= 4; x++) {
            for (int y = 4; y >= 1; y--) {
                if (y == x) continue outer;
                appendPair(pairs, x, y);
            }
        }
        check.accept(new Check("continue NAME resumes the named loop", "14 13 12 24 23 34 ", pairs.toString()));

        pairs.setLength(0);
        outer:
        for (int x = 1; x <= 3; x++) {
            for (int y = 1; y <= 3; y++) {
                if (x == 2 && y == 2) break outer;
                appendPair(pairs, x, y);
            }
        }
        check.accept(new Check("break NAME leaves the named loop", "11 12 13 21 ", pairs.toString()));

        pairs.setLength(0);
        for (int x = 1; x <= 2; x++) {
            for (int y = 1; y <= 3; y++) {
                if (y == 2) break;
                appendPair(pairs, x, y);
            }
        }
        check.accept(new Check("bare break still means the innermost", "11 21 ", pairs.toString()));

        pairs.setLength(0);
        outer:
        for (int x = 1; x <= 3; x++) {
            int n = 0;
            while (n < 5) {
                n++;
                if (n == 2) continue outer;
                appendPair(pairs, x, n);
            }
        }
        check.accept(new Check("a named flow passes through a while", "11 21 31 ", pairs.toString()));
    }

    static void compoundAssignments(Consumer<Check> check) {
        GbNumber n = integer(10);
        n = n.calculate(ADD, integer(5), LoopSyntaxTest::warnExactness);
        check.accept(new Check("+= on a number", integer(15), n));
        n = n.calculate(SUBTRACT, integer(3), LoopSyntaxTest::warnExactness);
        check.accept(new Check("-= on a number", integer(12), n));
        n = n.calculate(MULTIPLY, integer(2), LoopSyntaxTest::warnExactness);
        check.accept(new Check("*= on a number", integer(24), n));
        n = n.divide(integer(4));
        check.accept(new Check("/= on a number", integer(6), n));

        String s = "ab";
        s += "cd";
        check.accept(new Check("+= concatenates strings", "abcd", s));

        LocalDate date = LocalDate.parse("2026-08-25");
        date = date.plusDays(3);
        check.accept(new Check("+= adds a duration to a date", "2026-08-28", date.toString()));

        Money cost = Money.of("USD", "10.50");
        Money more = Money.of("USD", "5.25");
        cost = cost.add(more);
        check.accept(new Check("+= adds money to money", "15.75", GbPrint.format(cost)));

        GbDuration span = new GbDuration(0, 0, 0, 3, 0, 0, 0);
        span = new GbDuration(0, 0, 0, span.days() * 2, 0, 0, 0);
        check.accept(new Check("*= scales a duration", "6 days", GbPrint.format(span)));

        CountRecord rec = new CountRecord();
        rec.count = 1;
        rec.count += 41;
        check.accept(new Check("+= through a field", 42, rec.count));

        int[] arr = {10, 20};
        arr[1] += 5;
        check.accept(new Check("+= through an index", 25, arr[1]));

        String name = "ab";
        // Apply the modifier after the fold (loop_syntax_test.bas:144–148).
        name = (name + "cd").toUpperCase(Locale.ROOT);
        check.accept(new Check("a modifier transforms the folded result", "ABCD", name));

        int counter = 0;
        counter += 1;
        counter += 1;
        check.accept(new Check("repeated compound assignment accumulates", 2, counter));
    }

    private static final class CountRecord {
        private int count;
    }

    private static void warnExactness(int code) {
        GbPrint.print(System.err, "warning " + code + ": exactness lost");
    }

    static void defaults(Consumer<Check> check, String environmentValue) {
        Object env = environmentValue == null ? UNKNOWN : environmentValue;
        check.accept(new Check("an unset variable falls back", "fallback", defaultValue(env, "fallback")));
        check.accept(new Check("a real value is kept", "real", defaultValue("real", "fallback")));
        check.accept(new Check("nothing falls back", "gave", defaultValue(NOTHING, "gave")));
        check.accept(new Check("a find miss falls back", -1, defaultValue(find(List.of("a"), "zzz"), -1)));
        check.accept(new Check("a find hit is kept", 1, defaultValue(find(List.of("a", "b"), "b"), -1)));
        check.accept(new Check("false is a value", false, defaultValue(false, "gave")));
        check.accept(new Check("zero is a value", 0, defaultValue(0, "gave")));
        check.accept(new Check("the empty string is a value", "", defaultValue("", "gave")));
    }

    static Object defaultValue(Object value, Object fallback) {
        return value == NOTHING || value == UNKNOWN ? fallback : value;
    }

    static Object find(List<String> values, String target) {
        int index = values.indexOf(target);
        return index < 0 ? NOTHING : index;
    }

    static void forEachFlow(Consumer<Check> check) {
        List<Integer> values = List.of(1, 2, 3);
        StringBuilder pairs = new StringBuilder();
        outer:
        for (int x : values) {
            for (int y : values) {
                if (x == 2 && y == 2) break outer;
                appendPair(pairs, x, y);
            }
        }
        check.accept(new Check("break NAME leaves a named `for each`", "11 12 13 21 ", pairs.toString()));

        pairs.setLength(0);
        outer:
        for (int x : values) {
            for (int y : values) {
                if (y == 2) continue outer;
                appendPair(pairs, x, y);
            }
        }
        check.accept(new Check("continue NAME resumes a named `for each`", "11 21 31 ", pairs.toString()));
    }

    private static void appendPair(StringBuilder pairs, int x, int y) {
        pairs.append(x).append(y).append(' ');
    }
}
