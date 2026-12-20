package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbWatchers;

public final class WatchPathTest {
    private record Nested(String text) {}
    private record State(String value, Nested nested) {}

    private WatchPathTest() {}

    public static void main(String[] args) {
        var scope = new GbWatchers();
        var state = scope.cell("state", new State("Ready", new Nested("A")));
        scope.watch(6, () -> GbPrint.print("root"), "state");
        scope.watch(10, () -> {
            GbPrint.print("value");
            GbPrint.print(state.get().value());
        }, "state.value");
        scope.watch(15, () -> {
            GbPrint.print("nested");
            GbPrint.print(state.get().nested().text());
        }, "state.nested.text");

        state.update("value", 20, old -> new State("Busy", old.nested()));
        state.update("nested.text", 21, old -> new State(old.value(), new Nested("B")));
    }
}
