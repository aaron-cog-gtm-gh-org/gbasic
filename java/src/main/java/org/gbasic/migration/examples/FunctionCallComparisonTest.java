package org.gbasic.migration.examples;

import java.io.PrintStream;
import java.math.RoundingMode;
import java.util.List;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbPrint.Missing;

public final class FunctionCallComparisonTest {
    private FunctionCallComparisonTest() {}

    static boolean empty(List<String> words) {
        return words.isEmpty();
    }

    static Object find(List<String> words, String word) {
        int index = words.indexOf(word);
        return index < 0 ? Missing.NOTHING : GbNumber.integer(index);
    }

    static boolean goodMean(List<GbNumber> scores) {
        if (scores.isEmpty()) {
            throw new IllegalArgumentException("mean expects a non-empty array");
        }
        double sum = 0;
        for (GbNumber score : scores) {
            sum += score.doubleValue();
        }
        return sum / scores.size() >= 80;
    }

    static <T> T foo(T x) {
        return x;
    }

    static boolean fooEqualsOne(GbNumber x) {
        return foo(x).compare(GbNumber.integer(1)) == GbNumber.Order.EQUAL;
    }

    static boolean caseless(String left, String right) {
        return left.equalsIgnoreCase(right);
    }

    static boolean rounded(Object left, String operator, Object right, int places) {
        GbNumber.Order order = round(left, places).compare(round(right, places));
        return switch (operator) {
            case "=" -> order == GbNumber.Order.EQUAL;
            case "!=" -> order != GbNumber.Order.EQUAL;
            case "<" -> order == GbNumber.Order.LESS;
            case "<=" -> order == GbNumber.Order.LESS || order == GbNumber.Order.EQUAL;
            case ">" -> order == GbNumber.Order.GREATER;
            case ">=" -> order == GbNumber.Order.GREATER || order == GbNumber.Order.EQUAL;
            default -> throw new IllegalArgumentException("Not a comparison operator: " + operator);
        };
    }

    private static GbNumber round(Object operand, int places) {
        if (!(operand instanceof GbNumber number)) {
            throw new IllegalArgumentException("round expects a number");
        }
        int digits = Math.max(0, places);
        if (number.kind() == GbNumber.Kind.INEXACT) {
            double scale = Math.pow(10, digits);
            double scaled = number.doubleValue() * scale;
            long rounded = (long) (scaled >= 0 ? scaled + 0.5 : scaled - 0.5);
            return digits == 0 && Math.abs(scaled) <= 0x1.0p53
                    ? GbNumber.integer(rounded) : GbNumber.inexact(rounded / scale);
        }
        var exact = number.exactValue();
        if (exact.scale() <= digits) {
            return number;
        }
        var rounded = exact.setScale(digits, RoundingMode.HALF_UP);
        return rounded.signum() == 0 ? GbNumber.integer(0) : GbNumber.parse(rounded.toPlainString());
    }

    static void printSearches(PrintStream out, List<String> words) {
        if (find(words, "lamp") == Missing.NOTHING) {
            GbPrint.print(out, "missing");
        }
        if (find(words, "key") == Missing.NOTHING) {
            GbPrint.print(out, "key missing");
        }
    }

    public static void main(String[] args) {
        List<String> words = List.of();
        if (empty(words)) {
            GbPrint.print("empty");
        }
        words = List.of("lamp");
        printSearches(System.out, words);

        List<GbNumber> scores = List.of(GbNumber.integer(80), GbNumber.integer(90), GbNumber.integer(70));
        if (goodMean(scores)) {
            GbPrint.print("good");
        }
        if (fooEqualsOne(GbNumber.integer(1))) {
            GbPrint.print("user function comparison ok");
        }
        GbNumber x = foo(GbNumber.integer(1));
        GbPrint.print(x);

        String name = "Joe";
        if (caseless(name, "joe")) {
            GbPrint.print("modifier ok");
        }
        GbNumber amount = GbNumber.parse("1.234");
        GbNumber expected = GbNumber.parse("1.23");
        if (rounded(amount, "=", expected, 2)) {
            GbPrint.print("parameterized modifier ok");
        }
    }
}
