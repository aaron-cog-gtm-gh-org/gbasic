package org.gbasic.migration.examples;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbWatchers;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WatcherExamplesTest {
    @Test
    void watchNamedV01Golden() throws IOException {
        assertStdout("examples/watch_named_test.bas", WatchNamedTest::main);
    }

    @Test
    void watchPathV01Golden() throws IOException {
        assertStdout("examples/watch_path_test.bas", WatchPathTest::main);
    }

    @Test
    void watchSymmetricPathV01Golden() throws IOException {
        assertStdout("examples/watch_symmetric_path_test.bas", WatchSymmetricPathTest::main);
    }

    @Test
    void watchV01Golden() throws IOException {
        assertStdout("examples/watch_test.gb", WatchTest::main);
    }

    @Test
    void cascadeV01Golden() throws IOException {
        assertStdout("examples/watcher_cascade_dedup_test.bas", WatcherCascadeDedupTest::main);
    }

    @Test
    void cycleV01Golden() throws IOException {
        assertStdout("examples/watcher_cycle_error_test.bas", WatcherCycleErrorTest::main);
    }

    @Test
    void mutatorsV01Golden() throws IOException {
        assertStdout("examples/watcher_mutator_notification_test.bas", WatcherMutatorNotificationTest::main);
    }

    @Test
    void changeGuardV01Golden() throws IOException {
        assertStdout("examples/watcher_value_change_guard_test.bas", WatcherValueChangeGuardTest::main);
    }

    @Test
    void watchNamedV02ReplacementAndHandleIdentity() {
        // examples/watch_named_test.bas:38–84
        var scope = new GbWatchers();
        var x = scope.cell("x", 1L);
        var hits = scope.cell("hits", 0L);
        var old = scope.watch("counter", 48, () -> hits.set(49, hits.get() + 1), "x");
        x.set(51, 2L);
        assertEquals(2L, hits.get());

        var replacement = scope.watch("counter", 55, () -> hits.set(56, hits.get() + 100), "x");
        assertEquals(102L, hits.get());
        assertEquals(List.of(replacement), scope.watchers());
        assertSame(replacement, Map.of("w", replacement).get("w"));
        assertNotEquals(old, replacement);
        assertNotEquals(5L, replacement);
        scope.unwatch(old);
        x.set(58, 3L);
        assertEquals(202L, hits.get());
        scope.withoutWatchers(() -> x.set(73, 9L));
        assertEquals(202L, hits.get());
        scope.unwatch(replacement);
        scope.unwatch(replacement);
        x.set(40, 50L);
        assertEquals(202L, hits.get());
        assertEquals(List.of(), scope.watchers());
    }

    @Test
    void watchPathV02SelectsChangedSiblingOnly() {
        // examples/watch_path_test.bas:6–21
        var scope = new GbWatchers();
        var state = scope.cell("state", Map.of("value", "Ready", "nested", "A"));
        var hits = new ArrayList<String>();
        scope.watch(6, () -> hits.add("root"), "state");
        scope.watch(10, () -> hits.add(state.get().get("value")), "state.value");
        scope.watch(15, () -> hits.add(state.get().get("nested")), "state.nested.text");
        assertEquals(List.of("root", "Ready", "A"), hits);
        hits.clear();
        state.update("value", 20, old -> Map.of("value", "Busy", "nested", old.get("nested")));
        assertEquals(List.of("root", "Busy"), hits);
        hits.clear();
        state.update("nested.text", 21, old -> Map.of("value", old.get("value"), "nested", "B"));
        assertEquals(List.of("root", "B"), hits);
    }

    @Test
    void watchSymmetricPathV02MatchesAncestorsAndDescendants() {
        // examples/watch_symmetric_path_test.bas:12–102
        var scope = new GbWatchers();
        var state = scope.cell("state", Map.of("value", Map.of("inner", "A"), "other", "O"));
        var hits = new ArrayList<String>();
        for (String target : List.of("state", "state.value", "state.value.inner", "state.other",
                "state.valueExtra", "namespace.value")) {
            scope.watch(12, () -> hits.add(target), target);
        }
        hits.clear();
        state.update("value.inner", 45, old -> Map.of("value", Map.of("inner", "B"), "other", "O"));
        assertEquals(List.of("state", "state.value", "state.value.inner"), hits);
        hits.clear();
        state.update("value", 54, old -> Map.of("value", Map.of("inner", "C"), "other", "O"));
        assertEquals(List.of("state", "state.value", "state.value.inner"), hits);
        hits.clear();
        state.update("other", 63, old -> Map.of("value", old.get("value"), "other", "P"));
        assertEquals(List.of("state", "state.other"), hits);
        hits.clear();
        state.set(72, Map.of("value", Map.of("inner", "D"), "other", "Q"));
        assertEquals(List.of("state", "state.value", "state.value.inner", "state.other", "state.valueExtra"), hits);
        hits.clear();
        state.set(84, Map.of("value", Map.of("inner", "D"), "other", "Q"));
        assertEquals(List.of(), hits);
        var items = new WatcherMutatorNotificationTest.Items(scope, "state.items", List.of("x"));
        scope.watch(97, () -> hits.add("state.items"), "state.items");
        hits.clear();
        items.insert(101, 1, "y");
        assertEquals(List.of("state", "state.items"), hits);
    }

    @Test
    void watchV02SuppressionCommitsWithoutReplaying() {
        // examples/watch_test.gb:4–20
        var scope = new GbWatchers();
        var a = scope.cell("a", 10L);
        var b = scope.cell("b", 20L);
        var sums = new ArrayList<Long>();
        scope.watch(4, () -> sums.add(a.get() + b.get()), "a", "b");
        a.set(10, 15L);
        scope.withoutWatchers(() -> a.set(14, 100L));
        assertEquals(100L, a.get());
        assertEquals(List.of(30L, 35L), sums);
        b.set(19, 5L);
        assertEquals(List.of(30L, 35L, 105L), sums);
    }

    @Test
    void cascadeV02PendingDedupeAndFifo() {
        // examples/watcher_cascade_dedup_test.bas:5–23,28–42
        var scope = new GbWatchers();
        var x = scope.cell("x", 0L);
        var y = scope.cell("y", 0L);
        var events = new ArrayList<String>();
        scope.watch(28, () -> {
            events.add("X1:" + x.get());
            y.set(7, y.get() + 1);
            y.set(8, y.get() + 1);
        }, "x");
        scope.watch(33, () -> events.add("X2:" + x.get()), "x");
        scope.watch(37, () -> events.add("Y:" + y.get()), "y");
        assertEquals(List.of("X1:0", "X2:0", "Y:2"), events);
        events.clear();
        x.set(42, 1L);
        assertEquals(List.of("X1:1", "X2:1", "Y:4"), events);
        events.clear();
        y.set(21, 5L);
        y.set(22, 6L);
        assertEquals(List.of("Y:5", "Y:6"), events);
    }

    @Test
    void cycleV02LocatedCapDiscardsQueueAndDoesNotRollBackWrites() {
        // examples/watcher_cycle_error_test.bas:3–31
        var scope = new GbWatchers();
        var x = scope.cell("x", 0L);
        var hits = scope.cell("hits", 0L);
        var loop = scope.watch(6, () -> {
            hits.set(7, hits.get() + 1);
            if (hits.get() > 1) {
                x.set(8, x.get() + 1);
            }
        }, "x");
        assertEquals(1L, hits.get());
        assertEquals(0L, x.get());
        var error = assertThrows(GbWatchers.CycleError.class, () -> x.set(11, 1L));
        assertEquals("watcher cycle exceeded 10000 executions in one drain cycle", error.getMessage());
        assertEquals(1005, error.code());
        assertEquals("watcher", error.source());
        assertEquals(11, error.line());
        assertEquals(10_001L, hits.get());
        assertEquals(10_001L, x.get());

        var y = scope.cell("y", 0L);
        var notices = new ArrayList<Long>();
        scope.watch(26, () -> notices.add(y.get()), "y");
        y.set(30, 1L);
        assertEquals(List.of(0L, 1L), notices);
        assertEquals(10_001L, hits.get());

        x.set(1, x.get());
        assertEquals(10_001L, hits.get());
        scope.unwatch(loop);
    }

    @Test
    void mutatorsV02ReturnsAndNotificationsUseSnapshots() {
        // examples/watcher_mutator_notification_test.bas:10–49
        var scope = new GbWatchers();
        var items = new WatcherMutatorNotificationTest.Items(scope, "state.items", List.of("b", "c"));
        var events = new ArrayList<List<String>>();
        scope.watch(4, () -> events.add(items.get()), "state.items");
        events.clear();
        var appended = items.insert(10, 2, "d");
        var prepended = items.insert(11, 0, "a");
        var inserted = items.insert(12, 2, "x");
        var removed = items.remove(13, 2);
        assertEquals("a", items.take(14, 0));
        assertEquals("d", items.take(15, 2));
        var reversed = items.reverse(16);
        var sorted = items.sort(17);
        items.insert(18, 2, "b");
        var unique = items.unique(19);
        var withoutB = items.removeValue(20, "b");

        assertEquals(List.of("b", "c", "d"), appended);
        assertEquals(List.of("a", "b", "c", "d"), prepended);
        assertEquals(List.of("a", "b", "x", "c", "d"), inserted);
        assertEquals(prepended, removed);
        assertEquals(List.of("c", "b"), reversed);
        assertEquals(List.of("b", "c"), sorted);
        assertEquals(sorted, unique);
        assertEquals(List.of("c"), withoutB);
        assertEquals(List.of(appended, prepended, inserted, removed, appended, sorted,
                reversed, sorted, List.of("b", "c", "b"), unique, withoutB), events);
        assertEquals(withoutB, items.reverse(36));
        assertEquals(withoutB, items.sort(37));
        assertEquals(withoutB, items.unique(38));
        assertEquals(withoutB, items.removeValue(39, "missing"));
        assertEquals(11, events.size());

        var root = new WatcherMutatorNotificationTest.Items(scope, "root_items", List.of("m"));
        var rootEvents = new ArrayList<List<String>>();
        scope.watch(44, () -> rootEvents.add(root.get()), "root_items");
        root.insert(48, 1, "n");
        assertEquals(List.of(List.of("m"), List.of("m", "n")), rootEvents);
    }

    @Test
    void changeGuardV02ComparesDeeplyButCommitsEqualWrites() {
        // examples/watcher_value_change_guard_test.bas:1–65
        assertOnlyActualChangeNotifies(5L, 5L, 6L);
        assertOnlyActualChangeNotifies("Ada", "Ada", "Grace");
        assertOnlyActualChangeNotifies(true, true, false);
        assertOnlyActualChangeNotifies(List.of(1L, "two", true), List.of(1L, "two", true),
                List.of(1L, "two", false));
        var first = new LinkedHashMap<String, Object>();
        first.put("name", "Ada");
        first.put("age", 36L);
        var reordered = new LinkedHashMap<String, Object>();
        reordered.put("age", 36L);
        reordered.put("name", "Ada");
        assertOnlyActualChangeNotifies(first, reordered, Map.of("name", "Ada", "age", 37L));
        assertOnlyActualChangeNotifies(Map.of("items", List.of(first)), Map.of("items", List.of(reordered)),
                Map.of("items", List.of(Map.of("name", "Ada", "age", 37L))));
    }

    private static <T> void assertOnlyActualChangeNotifies(T first, T equal, T changed) {
        var scope = new GbWatchers();
        var cell = scope.cell("value", first);
        var values = new ArrayList<T>();
        scope.watch(3, () -> values.add(cell.get()), "value");
        cell.set(6, equal);
        assertSame(equal, cell.get());
        assertEquals(List.of(first), values);
        cell.set(7, changed);
        cell.set(8, changed);
        assertEquals(List.of(first, changed), values);
    }
}
