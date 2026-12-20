package org.gbasic.migration.examples;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbWatchers;

public final class WatcherValueChangeGuardTest {
    private record Nested(Map<String, Object> info, List<Map<String, Object>> items) {}

    private WatcherValueChangeGuardTest() {}

    public static void main(String[] args) {
        var scope = new GbWatchers();
        scalarWrites(scope, "number", 3, 5L, 6L);
        scalarWrites(scope, "text", 13, "Ada", "Grace");
        scalarWrites(scope, "flag", 23, true, false);

        var array = scope.cell("array_value", List.<Object>of(1L, "two", true));
        var arrayHits = count(scope, "array_value", "array_hits", 33);
        array.set(36, List.of(1L, "two", true));
        array.set(37, List.of(1L, "two", false));
        array.set(38, List.of(1L, "two", false));
        GbPrint.print(arrayHits.get());

        var record = scope.cell("record_value", record("name", "Ada", "age", 36L));
        var recordHits = count(scope, "record_value", "record_hits", 43);
        record.set(46, record("age", 36L, "name", "Ada"));
        record.update("name", 47, old -> replace(old, "name", "Ada"));
        record.update("age", 48, old -> replace(old, "age", 37L));
        record.update("age", 49, old -> replace(old, "age", 37L));
        GbPrint.print(recordHits.get());

        var info = record("city", "London", "active", true);
        var lamp = record("name", "lamp", "scores", List.of(1L, 2L));
        var nested = scope.cell("nested", new Nested(info, List.of(lamp)));
        var nestedHits = count(scope, "nested", "nested_hits", 57);
        nested.update("info", 60, old -> new Nested(record("active", true, "city", "London"), old.items()));
        nested.update("info.city", 61, old -> new Nested(replace(old.info(), "city", "London"), old.items()));
        // examples/watcher_value_change_guard_test.bas:62–64: path matching elides indices.
        nested.update("items", 62, old -> new Nested(old.info(),
                List.of(record("scores", List.of(1L, 2L), "name", "lamp"))));
        nested.update("items.scores", 63, WatcherValueChangeGuardTest::changeScore);
        nested.update("items.scores", 64, WatcherValueChangeGuardTest::changeScore);
        GbPrint.print(nestedHits.get());
    }

    private static <T> void scalarWrites(GbWatchers scope, String prefix, int line, T before, T after) {
        var value = scope.cell(prefix + "_value", before);
        var hits = count(scope, prefix + "_value", prefix + "_hits", line);
        value.set(line + 3, before);
        value.set(line + 4, after);
        value.set(line + 5, after);
        GbPrint.print(hits.get());
    }

    private static GbWatchers.Cell<Long> count(GbWatchers scope, String target, String name, int line) {
        var hits = scope.cell(name, 0L);
        scope.watch(line, () -> hits.set(line + 1, hits.get() + 1), target);
        return hits;
    }

    private static Map<String, Object> record(String key1, Object value1, String key2, Object value2) {
        var result = new LinkedHashMap<String, Object>();
        result.put(key1, value1);
        result.put(key2, value2);
        return Collections.unmodifiableMap(result);
    }

    private static Map<String, Object> replace(Map<String, Object> source, String field, Object value) {
        var result = new LinkedHashMap<>(source);
        result.put(field, value);
        return Collections.unmodifiableMap(result);
    }

    private static Nested changeScore(Nested old) {
        return new Nested(old.info(), List.of(replace(old.items().get(0), "scores", List.of(1L, 3L))));
    }
}
