package org.gbasic.migration.examples;

import java.util.List;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

public final class BuiltinOverrideTest {
    private BuiltinOverrideTest() {}

    static GbNumber mean(List<GbNumber> values) {
        return GbNumber.integer(123);
    }

    public static void main(String[] args) {
        GbPrint.print(System.err, "note: local function 'mean' has the same name as a built-in; "
                + "unqualified calls in this file use this function at examples/builtin_override_test.bas:2:5 [2102]");
        GbPrint.print(mean(List.of(GbNumber.integer(1), GbNumber.integer(2), GbNumber.integer(3))));
    }
}
