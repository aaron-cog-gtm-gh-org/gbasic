package org.gbasic.migration.examples;

import static org.gbasic.migration.runtime.GbPrint.print;

import java.util.Optional;
import java.util.function.IntConsumer;

import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbErrorState;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

/**
 * Port of {@code examples/gosub_and_for_counter_test.bas}.
 *
 * <p>A {@code gosub} subroutine shares its function's locals and returns to the statement after
 * the {@code gosub}. Each subroutine here returns {@link Optional#empty()} for a bare
 * {@code return} (come back) and a value when it ends the enclosing FUNCTION (a valued
 * {@code return}, or running off the end, which returns {@code nothing}).
 *
 * <p>Counted {@code for} loops: the counter is an ordinary variable the body may assign. At
 * {@code next} the counter is stepped; when the stepped value passes the limit the loop ends and
 * the counter keeps the last value the body saw. {@code continue} goes to that step. A counter
 * the body made non-numeric is refused at the step. Spec: docs/specs/gosub_and_for_counter_test.md.
 */
public final class GosubAndForCounterTest {
    /** Warning 2112 needs a result at or above 2^53; these literal bounds cannot reach it. */
    static final IntConsumer UNREACHABLE_WARNING = code -> {
        throw new IllegalStateException("warning " + code + " is unreachable for these literal bounds");
    };

    private final GbErrorState error = new GbErrorState();

    public static void main(String[] args) {
        new GosubAndForCounterTest().run();
    }

    void run() {
        Object x = inIf();          // :156
        print(inWhile());           // :157
        print(inFor());             // :158
        print(returnsValue());      // :159
        print(goesTo());            // :160
        print(runsOff());           // :161
        print(breaks());            // :162
        print(skipAhead());         // :163
        print(goBack());            // :164
        print(down());              // :165
        print(decimal());           // :166
        print(toText());            // :167
    }

    /** :7-17. */
    static long inIf() {
        var f = new Object() {
            Optional<Object> s() {          // :14-16
                print("in s");
                return Optional.empty();
            }
        };
        if (true) {
            Optional<Object> r = f.s();     // :9
            if (r.isPresent()) {
                throw new AssertionError("s returns with a bare return");
            }
            print("inside the if, after the gosub");
        }
        print("after the if");
        return 0;
    }

    /** :20-30. */
    static long inWhile() {
        var f = new Object() {
            long n = 0;                     // :21

            Optional<Object> bump() {       // :27-29
                n = n + 1;
                return Optional.empty();
            }
        };
        while (f.n < 3) {
            f.bump();                       // :23
            print("pass " + GbPrint.format(f.n));
        }
        return f.n;
    }

    /** :33-45: nested gosubs see the loop counter. */
    static long inFor() {
        var f = new Object() {
            long t = 0;
            long k;

            Optional<Object> add() {        // :39-41
                addOnce();
                return Optional.empty();
            }

            Optional<Object> addOnce() {    // :42-44
                t = t + k;
                return Optional.empty();
            }
        };
        for (f.k = 1; f.k <= 3; f.k++) {    // :35-37 (the counter is not assigned in the body)
            f.add();
        }
        return f.t;
    }

    /** :49-57: the valued {@code return 42} in the subroutine returns from the function. */
    static Object returnsValue() {
        var f = new Object() {
            Optional<Object> s() {          // :55-56
                return Optional.of(42L);
            }
        };
        if (true) {
            Optional<Object> r = f.s();     // :51
            if (r.isPresent()) {
                return r.get();
            }
            print("not printed");
        }
        return 1L;
    }

    /** :59-73: a {@code goto} inside the subroutine stays in the function body. */
    static long goesTo() {
        var f = new Object() {
            long n = 0;

            Optional<Object> s() {          // :66-72
                n = n + 1;
                // :68 goto back skips :69 (n = n + 1000)
                n = n + 10;                 // :70-71
                return Optional.empty();
            }
        };
        if (true) {
            f.s();                          // :62
            f.n = f.n + 100;                // :63
        }
        return f.n;
    }

    /** :75-83: the subroutine runs off the end of the function, which returns {@code nothing}. */
    static Object runsOff() {
        var f = new Object() {
            Optional<Object> tail() {       // :81-82
                print("in tail");
                return Optional.of(GbPrint.Missing.NOTHING);
            }
        };
        if (true) {
            Optional<Object> r = f.tail();  // :77
            if (r.isPresent()) {
                return r.get();
            }
            print("not printed");
        }
        return 1L;
    }

    /** :86-97: a {@code break} in a subroutine is refused, not a break of the loop around the gosub. */
    long breaks() {
        // :87 on error goto next
        long i = 1;                         // :88
        while (true) {
            try {
                breakOutsideLoop(96, 5);    // :89 gosub s -> :96 break
            } catch (GbError e) {
                error.caught(e);
            }
            if (error.check()) {            // :90
                print("pass " + GbPrint.format(i) + " refused: " + error.message());
            }
            if (i + 1 > 2) {                // :93 next
                break;
            }
            i = i + 1;
        }
        return i;
    }

    /** :100-106: assigning the counter moves the loop: passes see 4, 8, 12. */
    static long skipAhead() {
        long i = 1;
        while (true) {
            i = i + 3;                      // :102
            print(i);                       // :103
            if (i + 1 > 10) {               // :104 next
                break;
            }
            i = i + 1;
        }
        return i;
    }

    /** :109-118: moving the counter back repeats a pass. */
    static long goBack() {
        long tries = 0;
        long i = 1;
        while (true) {
            tries = tries + 1;              // :112
            if (i == 2 && tries < 4) {      // :113
                i = i - 1;                  // :114
            }
            if (i + 1 > 3) {                // :116 next
                break;
            }
            i = i + 1;
        }
        return tries;
    }

    /** :121-130: counting down, with a {@code continue} after moving the counter. */
    static long down() {
        long i = 10;
        while (true) {
            body:
            {
                if (i == 8) {               // :123
                    i = 4;                  // :124
                    break body;             // :125 continue -> the step at :128
                }
                print(i);                   // :127
            }
            if (i - 1 < 1) {                // :128 next (step -1)
                break;
            }
            i = i - 1;
        }
        return i;
    }

    /** :133-141: an exact decimal counter stays exact at the finer scale (0.625 + 0.25 = 0.875). */
    static boolean decimal() {
        GbNumber limit = GbNumber.integer(1);
        GbNumber step = GbNumber.parse("0.25");
        GbNumber x = GbNumber.integer(0);
        while (true) {
            if (x.compare(GbNumber.parse("0.5")) == GbNumber.Order.EQUAL) { // :135
                x = GbNumber.parse("0.625");                                 // :136
            }
            print(x);                                                        // :138
            GbNumber stepped = x.calculate(GbNumber.Operator.ADD, step, UNREACHABLE_WARNING);
            if (stepped.compare(limit) == GbNumber.Order.GREATER) {          // :139 next
                break;
            }
            x = stepped;
        }
        return x.compare(GbNumber.parse("0.875")) == GbNumber.Order.EQUAL;   // :140
    }

    /** :144-153: a counter the body made text is refused at the step. */
    long toText() {
        // :145 on error goto next -- the refused for statement is abandoned; :149 runs next.
        try {
            Object i = 1L;                  // :146
            while (true) {
                i = "two";                  // :147
                long counter = numericCounter("i", i, 146, 5); // :148 next
                if (counter + 1 > 3) {
                    break;
                }
                i = counter + 1;
            }
        } catch (GbError e) {
            error.caught(e);
        }
        if (error.check()) {                // :149
            print("refused: " + error.message());
        }
        return 0;
    }

    static void breakOutsideLoop(long line, long column) {
        throw new GbError("break outside loop", 1003, "invalid control flow", line, column);
    }

    static long numericCounter(String name, Object value, long line, long column) {
        if (value instanceof Long number) {
            return number;
        }
        throw new GbError("the for counter " + name + " must stay a number, and the loop's body made it "
                + typeName(value), 1003, "invalid operation", line, column);
    }

    private static String typeName(Object value) {
        if (value instanceof String) {
            return "string";
        }
        // The body at :147 can only make the counter text; other kinds are outside this program.
        throw new IllegalArgumentException("unexpected counter kind: " + value.getClass().getName());
    }
}
