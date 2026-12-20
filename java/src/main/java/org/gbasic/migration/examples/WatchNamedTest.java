package org.gbasic.migration.examples;

import java.util.Map;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbWatchers;

public final class WatchNamedTest {
    private WatchNamedTest() {}

    public static void main(String[] args) {
        var scope = new GbWatchers();
        var a = scope.cell("a", 10L);
        var b = scope.cell("b", 0L);
        var doubler = scope.watch("doubler", 17, () -> b.set(18, a.get() * 2), "a");

        GbPrint.print(b.get());
        a.set(22, 15L);
        GbPrint.print(b.get());

        GbPrint.print(doubler.name());
        GbPrint.print(doubler.targets());
        GbPrint.print(doubler.toString());
        var box = Map.of("w", doubler);
        GbPrint.print(box.get("w").name());
        var ws = scope.watchers();
        GbPrint.print(ws.size());
        GbPrint.print(ws.get(0).name());

        var old = doubler;
        scope.unwatch(doubler);
        a.set(40, 50L);
        GbPrint.print(b.get());
        scope.unwatch(old);
        GbPrint.print(b.get());

        var hits = scope.cell("hits", 0L);
        var x = scope.cell("x", 1L);
        scope.watch("counter", 48, () -> hits.set(49, hits.get() + 1), "x");
        x.set(51, 2L);
        GbPrint.print(hits.get());

        var counter = scope.watch("counter", 55, () -> hits.set(56, hits.get() + 100), "x");
        x.set(58, 3L);
        GbPrint.print(hits.get());
        GbPrint.print(scope.watchers().size());

        var c = scope.cell("c", 0L);
        scope.watch(64, () -> c.set(65, x.get()), "x");
        x.set(67, 7L);
        GbPrint.print(c.get());
        GbPrint.print(hits.get());

        scope.withoutWatchers(() -> x.set(73, 9L));
        GbPrint.print(hits.get());
        GbPrint.print(c.get());

        var w2 = counter;
        GbPrint.print(counter.equals(w2));
        GbPrint.print(old.equals(counter));
        GbPrint.print(!old.equals(counter));
        GbPrint.print(counter.equals(5L));
    }
}
