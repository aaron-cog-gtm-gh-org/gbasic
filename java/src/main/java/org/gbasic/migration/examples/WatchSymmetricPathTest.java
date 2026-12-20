package org.gbasic.migration.examples;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbWatchers;

public final class WatchSymmetricPathTest {
    private record Value(String inner) {}
    private record State(Value value, String other, List<String> items) {
        State(Value value, String other) {
            this(value, other, List.of());
        }
    }

    private WatchSymmetricPathTest() {}

    public static void main(String[] args) {
        var scope = new GbWatchers();
        var state = scope.cell("state", new State(new Value("A"), "O"));
        var hits = new ArrayList<String>();
        int[] counts = new int[5];

        track(scope, "state", 12, "state", hits, counts, 0);
        track(scope, "state.value", 17, "value", hits, counts, 1);
        track(scope, "state.value.inner", 22, "inner", hits, counts, 2);
        track(scope, "state.other", 27, "other", hits, counts, 3);
        track(scope, "namespace.value", 33, "namespace", hits, counts, 4);
        hits.clear();
        Arrays.fill(counts, 0);

        state.update("value.inner", 45, old -> new State(new Value("B"), old.other()));
        report(hits, counts);
        hits.clear();
        state.update("value", 54, old -> new State(new Value("C"), old.other()));
        report(hits, counts);
        hits.clear();
        state.update("other", 63, old -> new State(old.value(), "P"));
        report(hits, counts);
        hits.clear();
        state.set(72, new State(new Value("D"), "Q"));
        report(hits, counts);
        hits.clear();
        state.set(84, new State(new Value("D"), "Q"));
        report(hits, counts);

        state.update("items", 95, old -> new State(old.value(), old.other(), List.of("x")));
        var itemRuns = scope.cell("item_runs", 0L);
        scope.watch(97, () -> itemRuns.set(98, itemRuns.get() + 1), "state.items");
        itemRuns.set(100, 0L);
        state.update("items", 101, old -> {
            var items = new ArrayList<>(old.items());
            items.add("y");
            return new State(old.value(), old.other(), List.copyOf(items));
        });
        GbPrint.print(itemRuns.get());
    }

    private static void track(GbWatchers scope, String path, int line, String label,
                              List<String> hits, int[] counts, int index) {
        scope.watch(line, () -> {
            counts[index]++;
            hits.add(label);
        }, path);
    }

    private static void report(List<String> hits, int[] counts) {
        GbPrint.print(String.join(",", hits));
        for (int count : counts) {
            GbPrint.print(count);
        }
    }
}
