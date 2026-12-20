package org.gbasic.migration.examples;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.Consumer;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbWatchers;

public final class WatcherMutatorNotificationTest {
    private WatcherMutatorNotificationTest() {}

    public static void main(String[] args) {
        var scope = new GbWatchers();
        var items = new Items(scope, "state.items", List.of("b", "c"));
        var events = new ArrayList<String>();
        scope.watch(4, () -> events.add(String.join(",", items.get())), "state.items");
        events.clear();

        var appendResult = items.insert(10, items.get().size(), "d");
        var prependResult = items.insert(11, 0, "a");
        var insertResult = items.insert(12, 2, "x");
        var removeResult = items.remove(13, 2);
        var firstResult = items.take(14, 0);
        var lastResult = items.take(15, items.get().size() - 1);
        var reverseResult = items.reverse(16);
        var sortResult = items.sort(17);
        items.insert(18, items.get().size(), "b");
        var uniqueResult = items.unique(19);
        var removeValueResult = items.removeValue(20, "b");

        GbPrint.print(String.join("|", events));
        GbPrint.print(events.size());
        GbPrint.print(String.join(",", appendResult));
        GbPrint.print(String.join(",", prependResult));
        GbPrint.print(String.join(",", insertResult));
        GbPrint.print(String.join(",", removeResult));
        GbPrint.print(firstResult);
        GbPrint.print(lastResult);
        GbPrint.print(String.join(",", reverseResult));
        GbPrint.print(String.join(",", sortResult));
        GbPrint.print(String.join(",", uniqueResult));
        GbPrint.print(String.join(",", removeValueResult));

        int beforeNoops = events.size();
        items.reverse(36);
        items.sort(37);
        items.unique(38);
        items.removeValue(39, "missing");
        GbPrint.print(events.size() == beforeNoops);

        var rootItems = new Items(scope, "root_items", List.of("m"));
        var rootHits = scope.cell("root_hits", 0L);
        scope.watch(44, () -> rootHits.set(45, rootHits.get() + 1), "root_items");
        rootHits.set(47, 0L);
        rootItems.insert(48, 1, "n");
        GbPrint.print(rootHits.get());
    }

    static final class Items {
        private final GbWatchers.Cell<List<String>> items;

        Items(GbWatchers scope, String path, List<String> initial) {
            items = scope.cell(path, List.copyOf(initial));
        }

        List<String> get() {
            return items.get();
        }

        List<String> insert(int line, int index, String value) {
            return edit(line, copy -> copy.add(index, value));
        }

        List<String> remove(int line, int index) {
            return edit(line, copy -> copy.remove(index));
        }

        String take(int line, int index) {
            String value = get().get(index);
            remove(line, index);
            return value;
        }

        List<String> reverse(int line) {
            return edit(line, Collections::reverse);
        }

        List<String> sort(int line) {
            return edit(line, Collections::sort);
        }

        List<String> unique(int line) {
            return edit(line, copy -> {
                var unique = new LinkedHashSet<>(copy);
                copy.clear();
                copy.addAll(unique);
            });
        }

        List<String> removeValue(int line, String value) {
            return edit(line, copy -> copy.remove(value));
        }

        private List<String> edit(int line, Consumer<List<String>> operation) {
            var copy = new ArrayList<>(get());
            operation.accept(copy);
            var next = List.copyOf(copy);
            items.set(line, next);
            return next;
        }
    }
}
