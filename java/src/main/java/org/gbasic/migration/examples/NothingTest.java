package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbKinds;
import org.gbasic.migration.runtime.GbPrint;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;

public final class NothingTest {
    private NothingTest() {}

    public static void main(String[] args) {
        Object x = NOTHING;
        if (equalsNothing(x)) {
            GbPrint.print("nothing");
        }
        if (differsFromNothing(x)) {
            GbPrint.print("not nothing");
        }
        if (equalsNothing(x)) {
            GbPrint.print("still nothing");
        }

        x = "hello";
        x = NOTHING;
        if (equalsNothing(x)) {
            GbPrint.print("cleared");
        }
        GbPrint.print(x);
    }

    static boolean equalsNothing(Object value) {
        return (Boolean) GbKinds.equalsMissing(value, NOTHING);
    }

    static boolean differsFromNothing(Object value) {
        return (Boolean) GbKinds.notEqualsMissing(value, NOTHING);
    }
}
