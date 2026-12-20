package org.gbasic.migration.examples;

import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;

import java.util.List;
import java.util.function.IntConsumer;

import org.gbasic.migration.runtime.GbNumber;

/**
 * Port of {@code examples/for_range_test.bas}: the counted {@code for i = a to b [step c]} loop.
 * {@code to} is inclusive; bounds and step are evaluated once at entry; a negative step counts
 * down; the counter keeps the last value the body saw. Spec: docs/specs/for_range_test.md.
 */
public final class ForRangeTest {
    /** Warning 2112 needs a result at or above 2^53; these literal bounds cannot reach it. */
    static final IntConsumer UNREACHABLE_WARNING = code -> {
        throw new IllegalStateException("warning " + code + " is unreachable for these literal bounds");
    };

    private ForRangeTest() {}

    public static void main(String[] args) {
        print("ascending      : " + range(1, 5, 1));                   // :17-21
        print("step 2         : " + range(0, 10, 2));                  // :23-27
        print("step -1        : " + range(5, 1, -1));                  // :29-33
        print("fractional step: " + fractional());                     // :35-39
        print("5 to 1 ran     : " + ran(5, 1));                        // :43-47
        print("limit fixed    : " + limitFixed(3));                    // :51-57
        print("counter after  : " + counterAfter(1, 3));               // :61-63
        print("break/continue : " + breakContinue());                  // :65-75
        print("nested total   : " + nestedTotal(3));                   // :77-83
        long n = 2;                                                    // :86
        print("expr bounds    : " + range(n - 1, n * 2, 1));           // :87-91
        print("for each       : " + forEach(List.of(10L, 20L, 30L)));  // :94-98
    }

    /** {@code out = out + i + " "} over {@code for i = from to to step step}. */
    static String range(long from, long to, long step) {
        String out = "";
        for (long i = from; step > 0 ? i <= to : i >= to; i += step) {
            out = out + i + " ";
        }
        return out;
    }

    /** :35-38: exact decimal counter 0, 0.25, 0.5, 0.75, 1. */
    static String fractional() {
        GbNumber limit = GbNumber.integer(1);
        GbNumber step = GbNumber.parse("0.25");
        String out = "";
        for (GbNumber x = GbNumber.integer(0); x.compare(limit) != GbNumber.Order.GREATER;
                x = x.calculate(GbNumber.Operator.ADD, step, UNREACHABLE_WARNING)) {
            out = out + format(x) + " ";
        }
        return out;
    }

    /** :43-46: a limit already passed means the body never runs. */
    static String ran(long from, long to) {
        String ran = "no";
        for (long i = from; i <= to; i++) {
            ran = "yes";
        }
        return ran;
    }

    /** :51-56: the limit is read once at entry, so reassigning it in the body changes nothing. */
    static String limitFixed(long limit) {
        String out = "";
        final long to = limit;
        for (long i = 1; i <= to; i++) {
            limit = 99;
            out = out + i + " ";
        }
        return out;
    }

    /** :61-63: the counter holds the last value the body saw (3), not the stepped-past value. */
    static long counterAfter(long from, long to) {
        long i = 0;
        for (long v = from; v <= to; v++) {
            i = v;
        }
        return i;
    }

    /** :65-74. */
    static String breakContinue() {
        String out = "";
        for (long i = 1; i <= 10; i++) {
            if (i == 3) {
                continue;
            }
            if (i > 5) {
                break;
            }
            out = out + i + " ";
        }
        return out;
    }

    /** :77-82. */
    static long nestedTotal(long outer) {
        long total = 0;
        for (long i = 1; i <= outer; i++) {
            for (long j = 1; j <= i; j++) {
                total = total + 1;
            }
        }
        return total;
    }

    /** :94-97. */
    static String forEach(List<Long> values) {
        String out = "";
        for (long v : values) {
            out = out + v + " ";
        }
        return out;
    }
}
