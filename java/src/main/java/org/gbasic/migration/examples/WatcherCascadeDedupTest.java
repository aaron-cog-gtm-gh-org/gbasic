package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbWatchers;

public final class WatcherCascadeDedupTest {
    private WatcherCascadeDedupTest() {}

    public static void main(String[] args) {
        var scope = new GbWatchers();
        var a = scope.cell("a", 0L);
        var b = scope.cell("b", 0L);
        var bRuns = scope.cell("b_runs", 0L);
        scope.watch(5, () -> {
            GbPrint.print("A:" + a.get());
            b.set(7, b.get() + 1);
            b.set(8, b.get() + 1);
        }, "a");
        scope.watch(11, () -> {
            bRuns.set(12, bRuns.get() + 1);
            GbPrint.print("B:" + b.get());
        }, "b");

        GbPrint.print("cascade");
        a.set(17, 1L);
        GbPrint.print("b_runs:" + bRuns.get());

        GbPrint.print("top");
        b.set(21, 5L);
        b.set(22, 6L);
        GbPrint.print("b_runs:" + bRuns.get());

        var x = scope.cell("x", 0L);
        var y = scope.cell("y", 0L);
        scope.watch(28, () -> {
            GbPrint.print("X1:" + x.get());
            y.set(30, x.get());
        }, "x");
        scope.watch(33, () -> GbPrint.print("X2:" + x.get()), "x");
        scope.watch(37, () -> GbPrint.print("Y:" + y.get()), "y");
        GbPrint.print("order");
        x.set(42, 1L);
    }
}
