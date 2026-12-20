package org.gbasic.migration.examples;

import static org.gbasic.migration.runtime.GbPrint.print;

import java.util.ArrayList;
import java.util.List;

/**
 * Port of {@code examples/else_if_test.bas}: {@code else if} chains closed by one {@code end if},
 * inline rungs, the nested form, and {@code consider} on a value. Spec: docs/specs/else_if_test.md.
 */
public final class ElseIfTest {
    private ElseIfTest() {}

    public static void main(String[] args) {
        List<Boolean> results = new ArrayList<>();                                         // :17
        results.add(check("first rung", "newline", classify("n")));                        // :42
        results.add(check("middle rung", "tab", classify("t")));                           // :43
        results.add(check("last rung", "return", classify("r")));                          // :44
        results.add(check("final else", "literal", classify("q")));                        // :45
        results.add(check("no trailing else, matched", "two", noElse(2)));                 // :58
        results.add(check("no trailing else, unmatched", "none", noElse(9)));              // :59
        results.add(check("inline chain 1", "one", inlineChain(1)));                       // :68
        results.add(check("inline chain 2", "two", inlineChain(2)));                       // :69
        results.add(check("inline chain fallback", "many", inlineChain(5)));               // :70
        results.add(check("inline start, block rung", "two", mixed(2)));                   // :80
        results.add(check("inline start, falls through", "other", mixed(3)));              // :81
        results.add(check("nested form still works", "two", nested(2)));                   // :97
        results.add(check("nested form fallback", "many", nested(7)));                     // :98
        results.add(check("consider on a value", "tab", considered("t")));                 // :113
        results.add(check("consider fallback", "literal", considered("z")));               // :114
        results.add(check("nested chain inner", "12", grid(1, 2)));                        // :131
        results.add(check("nested chain inner fallthrough", "1x", grid(1, 9)));            // :132
        results.add(check("nested chain outer", "2x", grid(2, 1)));                        // :133

        long bad = 0;                                                                      // :135
        for (boolean v : results) {                                                        // :136
            if (!v) {
                bad += 1;                                                                  // :138
            }
        }
        print("");                                                                         // :142
        print("checks: " + results.size());                                                // :143
        print("mismatches: " + bad);                                                       // :144
    }

    /** :19-26: string {@code =} is case-sensitive equality. */
    static boolean check(String label, String expected, String actual) {
        if (expected.equals(actual)) {
            print("ok   " + label);
            return true;
        }
        print("MISMATCH " + label + ": expected '" + expected + "', got '" + actual + "'");
        return false;
    }

    /** :30-40. */
    static String classify(String esc) {
        if (esc.equals("n")) {
            return "newline";
        } else if (esc.equals("t")) {
            return "tab";
        } else if (esc.equals("r")) {
            return "return";
        } else {
            return "literal";
        }
    }

    /** :48-56. */
    static String noElse(long n) {
        String out = "none";
        if (n == 1) {
            out = "one";
        } else if (n == 2) {
            out = "two";
        }
        return out;
    }

    /** :62-66. */
    static String inlineChain(long n) {
        if (n == 1) {
            return "one";
        } else if (n == 2) {
            return "two";
        } else {
            return "many";
        }
    }

    /** :72-78. */
    static String mixed(long n) {
        if (n == 1) {
            return "one";
        } else if (n == 2) {
            return "two";
        }
        return "other";
    }

    /** :85-95. */
    static String nested(long n) {
        if (n == 1) {
            return "one";
        } else {
            if (n == 2) {
                return "two";
            } else {
                return "many";
            }
        }
    }

    /** :102-111. */
    static String considered(String esc) {
        if (esc.equals("n")) {
            return "newline";
        } else if (esc.equals("t")) {
            return "tab";
        } else {
            return "literal";
        }
    }

    /** :117-129. */
    static String grid(long a, long b) {
        if (a == 1) {
            if (b == 1) {
                return "11";
            } else if (b == 2) {
                return "12";
            }
            return "1x";
        } else if (a == 2) {
            return "2x";
        }
        return "xx";
    }
}
