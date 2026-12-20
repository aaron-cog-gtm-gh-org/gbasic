package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;

public final class AddUsesTest {
    private AddUsesTest() {}

    public static void main(String[] args) {
        // examples/add_uses_test.bas:2 -- add is unbound; neither print nor shout is reached.
        GbPrint.print(System.err, "runtime error at examples/add_uses_test.bas:2:5: undefined function: add -- "
                + "no function, library function or builtin of that name is in scope at this call "
                + "(has_builtin(\"add\") asks without raising)");
        System.exit(1);
    }
}
