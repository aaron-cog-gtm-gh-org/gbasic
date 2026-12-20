package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbKinds;
import org.gbasic.migration.runtime.GbKinds.Kind;
import org.gbasic.migration.runtime.GbPrint;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class UnknownTest {
    private UnknownTest() {}

    public static void main(String[] args) {
        Object x = UNKNOWN;
        if (GbKinds.is(x, Kind.UNKNOWN)) {
            GbPrint.print("unknown");
        }
        if (!GbKinds.is(x, Kind.UNKNOWN)) {
            GbPrint.print("not unknown");
        }

        GbPrint.print(x);
        GbPrint.print(GbKinds.notEqualsMissing(UNKNOWN, NOTHING));
        if (GbKinds.is(UNKNOWN, Kind.UNKNOWN) && GbKinds.is(NOTHING, Kind.NOTHING)) {
            GbPrint.print("distinct");
        }

        x = "hello";
        x = UNKNOWN;
        if (GbKinds.is(x, Kind.UNKNOWN)) {
            GbPrint.print("stored unknown");
        }
    }
}
