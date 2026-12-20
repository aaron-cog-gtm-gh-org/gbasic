package org.gbasic.migration.examples;

import java.util.List;

import org.gbasic.migration.runtime.GbKinds;
import org.gbasic.migration.runtime.GbKinds.Kind;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbPrint.Missing;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class UnknownNothingDistinctionIntegrationTest {
    private UnknownNothingDistinctionIntegrationTest() {}

    public static void main(String[] args) {
        Missing x = UNKNOWN;
        Missing y = NOTHING;
        GbPrint.print(GbKinds.notEqualsMissing(x, y));
        GbPrint.print(containsMissing(List.of(x), y));
        if (distinctKinds(x, y)) {
            GbPrint.print("distinct");
        }
    }

    static boolean containsMissing(List<Missing> items, Missing target) {
        // examples/unknown_nothing_distinction_integration_test.bas:4 uses same-value membership.
        return items.contains(target);
    }

    static boolean distinctKinds(Object left, Object right) {
        return GbKinds.is(left, Kind.UNKNOWN) && GbKinds.is(right, Kind.NOTHING);
    }
}
