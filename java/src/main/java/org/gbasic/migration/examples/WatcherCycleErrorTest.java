package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbWatchers;

public final class WatcherCycleErrorTest {
    private WatcherCycleErrorTest() {}

    public static void main(String[] args) {
        var scope = new GbWatchers();
        var x = scope.cell("x", 0L);
        var hits = scope.cell("hits", 0L);
        scope.watch(6, () -> {
            hits.set(7, hits.get() + 1);
            if (hits.get() > 1) {
                x.set(8, x.get() + 1);
            }
        }, "x");

        // examples/watcher_cycle_error_test.bas:1,11–21
        try {
            x.set(11, 1L);
        } catch (GbWatchers.CycleError error) {
            GbPrint.print(error.getMessage());
            GbPrint.print(error.code());
            GbPrint.print(error.source());
            GbPrint.print(error.line() > 0);
        }

        var y = scope.cell("y", 0L);
        var yHits = scope.cell("y_hits", 0L);
        scope.watch(26, () -> yHits.set(27, yHits.get() + 1), "y");
        y.set(30, 1L);
        GbPrint.print(yHits.get());
    }
}
