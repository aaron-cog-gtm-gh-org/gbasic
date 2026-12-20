package org.gbasic.migration.examples;

import static org.gbasic.migration.runtime.GbPrint.print;

/**
 * Port of {@code examples/do_loop_test.bas}: the post-test {@code do ... until c} loop. The body
 * always runs once; {@code until} stops when its condition becomes true; {@code continue} goes to
 * the condition. Spec: docs/specs/do_loop_test.md.
 */
public final class DoLoopTest {
    private DoLoopTest() {}

    public static void main(String[] args) {
        long i = 0;                                       // :23
        do {
            i = i + 1;                                    // :25
        } while (!(i >= 3));                              // :26
        print("until           : i=" + i);                // :27

        long j = 0;                                       // :32
        do {
            j = j + 1;                                    // :34
        } while (!(!(j < 3)));                            // :35 `j !< 3` is `not (j < 3)`
        print("negated compare : j=" + j);                // :36

        long a = 0;                                       // :41
        long b = 0;                                       // :42
        do {
            a = a + 1;                                    // :44
            b = b + 2;                                    // :45
        } while (!(!(a < 3 && b < 3)));                   // :46
        print("compound        : a=" + a + " b=" + b);    // :47

        long n = 100;                                     // :51
        do {
            n = n + 1;                                    // :53
        } while (!true);                                  // :54
        print("always runs once: n=" + n);                // :55

        long m = 100;                                     // :58
        do {
            m = m + 1;                                    // :60
        } while (!(!false));                              // :61
        print("same, negated   : m=" + m);                // :62

        print("break/continue  : " + breakContinue());    // :64-76

        long total = 0;                                   // :79
        for (a = 1; a <= 3; a++) {                        // :80
            b = 0;                                        // :81
            do {
                b = b + 1;                                // :83
                total = total + 1;                        // :84
            } while (!(b >= a));                          // :85
        }
        print("nested in for   : " + total);              // :87

        long loop = 2;                                    // :93 `loop` is an ordinary name
        print("loop is a name  : " + (loop + 3));         // :94
    }

    /** :64-75: {@code continue} skips k = 2, {@code break} leaves at k = 5. */
    static String breakContinue() {
        String out = "";
        long k = 0;
        do {
            k = k + 1;
            if (k == 2) {
                continue;
            }
            if (k > 4) {
                break;
            }
            out = out + k + " ";
        } while (!false);
        return out;
    }
}
