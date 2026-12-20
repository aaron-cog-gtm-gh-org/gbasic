package org.gbasic.migration.examples;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.IntConsumer;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;

import static org.gbasic.migration.runtime.GbNumber.Operator.ADD;
import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class ParseTest {
    private static final Comparator<GbNumber> SCORE_ORDER = (left, right) -> switch (left.compare(right)) {
        case LESS -> -1;
        case GREATER -> 1;
        case EQUAL -> 0;
        case UNORDERED -> Double.compare(left.doubleValue(), right.doubleValue());
    };

    private ParseTest() {}

    public static void main(String[] args) {
        String name = "Joe Barnes";
        Money balance = Money.of(Money.Unit.iso("USD"), GbNumber.parse("19.95"));
        if (caselessNameEquals(name, "joe barnes")) {
            GbPrint.print(balance);
        }

        List<GbNumber> scores = List.of(88L, 91L, 91L, 74L, 100L).stream().map(GbNumber::integer).toList();
        List<GbNumber> ordered = scores.stream().sorted(SCORE_ORDER).toList();
        GbPrint.print(GbNumber.integer(scores.size()));
        GbPrint.print(sum(scores, code -> GbPrint.print(System.err, "Warning " + code + ": approximate sum")));
        GbPrint.print(mean(scores));
        GbPrint.print(median(scores));
        Object modes = mode(scores);
        GbPrint.print(modes);
        GbPrint.print(firstMode(modes));
        GbPrint.print(ordered.get(0));
        GbPrint.print(ordered.get(ordered.size() - 1));
    }

    static boolean caselessNameEquals(String left, String right) {
        // The builtin comparison folds Unicode; the names in these examples are ASCII.
        return left.equalsIgnoreCase(right);
    }

    static GbNumber sum(List<GbNumber> scores, IntConsumer warning) {
        GbNumber total = GbNumber.integer(0);
        for (GbNumber score : scores) {
            total = total.calculate(ADD, score, warning);
        }
        return total;
    }

    static GbNumber mean(List<GbNumber> scores) {
        double total = 0;
        for (GbNumber score : scores) {
            total += score.doubleValue();
        }
        return GbNumber.inexact(total / scores.size());
    }

    static GbNumber median(List<GbNumber> ordered) {
        ordered = ordered.stream().sorted(SCORE_ORDER).toList();
        int middle = ordered.size() / 2;
        if (ordered.size() % 2 == 1) {
            return ordered.get(middle);
        }
        return GbNumber.inexact((ordered.get(middle - 1).doubleValue() + ordered.get(middle).doubleValue()) / 2);
    }

    static Object mode(List<GbNumber> ordered) {
        ordered = ordered.stream().sorted(SCORE_ORDER).toList();
        List<GbNumber> ties = new ArrayList<>();
        int best = 1;
        for (int start = 0; start < ordered.size();) {
            GbNumber value = ordered.get(start);
            int end = start + 1;
            while (end < ordered.size() && SCORE_ORDER.compare(value, ordered.get(end)) == 0) {
                end++;
            }
            int frequency = end - start;
            if (frequency > best) {
                ties.clear();
                best = frequency;
            }
            if (frequency == best && best > 1) {
                ties.add(value);
            }
            start = end;
        }
        return ties.isEmpty() ? UNKNOWN : List.copyOf(ties);
    }

    static Object firstMode(Object modes) {
        // examples/parse_test.gb:13-17: mode is a list even for one winner.
        if (!(modes instanceof List<?> list)) {
            throw new IllegalArgumentException("first expects an array");
        }
        return list.isEmpty() ? NOTHING : list.get(0);
    }
}
