package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbWatchers;

public final class WatchTest {
    private WatchTest() {}

    public static void main(String[] args) {
        var scope = new GbWatchers();
        var a = scope.cell("a", 10L);
        var b = scope.cell("b", 20L);
        var c = scope.cell("c", 0L);
        scope.watch(4, () -> c.set(5, a.get() + b.get()), "a", "b");
        GbPrint.print(c.get());
        a.set(10, 15L);
        GbPrint.print(c.get());
        scope.withoutWatchers(() -> a.set(14, 100L));
        GbPrint.print(c.get());
        b.set(19, 5L);
        GbPrint.print(c.get());
    }
}
