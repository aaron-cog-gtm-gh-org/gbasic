package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;

public final class IfElseTest {
    private IfElseTest() {}

    public static void main(String[] args) {
        if (true) {
            GbPrint.print("true branch");
        } else {
            GbPrint.print("bad");
        }

        if (false) {
            GbPrint.print("bad");
        } else {
            GbPrint.print("false branch");
        }

        long x = 2;
        GbPrint.print(nestedThen(x));
        GbPrint.print(nestedElse(x));
    }

    static String nestedThen(long x) {
        if (x > 1) {
            if (x == 2) {
                return "nested true";
            }
        }
        return "bad";
    }

    static String nestedElse(long x) {
        if (x < 1) {
            return "bad";
        } else {
            if (x == 2) {
                return "nested else";
            }
            return "bad";
        }
    }
}
