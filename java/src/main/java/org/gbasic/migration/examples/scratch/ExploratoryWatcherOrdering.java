package org.gbasic.migration.examples.scratch;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbText;

/**
 * examples/scratch/exploratory_watcher_ordering.bas: a watch body runs once
 * when declared, then after each assignment that changes its variable; a
 * change made inside a watch body runs that variable's watchers after the
 * running round, in declaration order; `without watchers` runs none.
 */
public final class ExploratoryWatcherOrdering {
    private static final IntConsumer WARNINGS = code -> System.err.println("warning " + code);

    /** The watched globals and their watchers. */
    static final class Watched {
        private final Map<String, GbNumber> values = new HashMap<>();
        private final Map<String, List<Runnable>> watchers = new HashMap<>();
        private final ArrayDeque<Runnable> pending = new ArrayDeque<>();
        private boolean draining;
        private int suppressed;

        GbNumber get(String name) {
            return values.get(name);
        }

        void set(String name, GbNumber value) {
            GbNumber old = values.put(name, value);
            boolean changed = old == null || old.compare(value) != GbNumber.Order.EQUAL;
            if (suppressed > 0 || !changed) {
                return;
            }
            pending.addAll(watchers.getOrDefault(name, List.of()));
            drain();
        }

        void watch(String name, Runnable body) {
            watchers.computeIfAbsent(name, k -> new ArrayList<>()).add(body);
            pending.add(body);
            drain();
        }

        void without(Runnable body) {
            suppressed++;
            try {
                body.run();
            } finally {
                suppressed--;
            }
        }

        /** Runs queued watchers in order, unless a round is already running them. */
        private void drain() {
            if (draining) {
                return;
            }
            draining = true;
            try {
                while (!pending.isEmpty()) {
                    pending.poll().run();
                }
            } finally {
                draining = false;
            }
        }
    }

    private ExploratoryWatcherOrdering() {}

    public static void main(String[] args) {
        Watched v = new Watched();
        v.set("a", GbNumber.integer(0));
        v.set("b", GbNumber.integer(0));
        v.watch("a", () -> {
            GbPrint.print(GbText.concat("A1 a=", v.get("a"), " b=", v.get("b")));
            v.set("b", v.get("a").calculate(GbNumber.Operator.MULTIPLY, GbNumber.integer(10), WARNINGS));
        });
        v.watch("a", () -> GbPrint.print(GbText.concat("A2 a=", v.get("a"), " b=", v.get("b"))));
        v.watch("b", () -> GbPrint.print(GbText.concat("B b=", v.get("b"))));
        GbPrint.print("mutate a");
        v.set("a", GbNumber.integer(1));
        v.without(() -> {
            v.set("a", GbNumber.integer(2));
            v.set("b", GbNumber.integer(20));
        });
        GbPrint.print(GbText.concat("after suppression a=", v.get("a"), " b=", v.get("b")));
        v.set("a", GbNumber.integer(3));
    }
}
