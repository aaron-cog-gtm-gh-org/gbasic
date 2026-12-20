package org.gbasic.migration.examples;

import org.gbasic.migration.examples.libs.Tools;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

public final class UseFromTest {
    private UseFromTest() {}

    public static void main(String[] args) {
        // examples/use_from_test.bas:2: `use tools from "libs/tools.bas"` binds examples/libs/tools.bas.
        GbPrint.print(Tools.doubleValue(GbNumber.integer(21)));
        // examples/use_from_test.bas:6: assignment modifier `loud` (examples/libs/tools.bas:6-8).
        String msg = Tools.loud("hello");
        GbPrint.print(msg);
    }
}
