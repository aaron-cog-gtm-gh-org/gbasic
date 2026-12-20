package org.gbasic.migration.examples;

import java.util.List;
import static org.gbasic.migration.runtime.GbArrays.*;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class ArrayInsertRemoveTest {
    private ArrayInsertRemoveTest() {}

    static List<String> withoutFirst(List<String> values) {
        return remove(copy(values), 0);
    }

    public static void main(String[] args) {
        var items = copy(List.of("a", "c"));
        insert(items, 1, "b");
        print(join(items, ","));

        items = copy(List.of("a", "b", "c"));
        remove(items, 1);
        print(join(items, ","));

        items = copy(List.of("a", "c"));
        items = insert(items, 1, "b");
        items = remove(items, 0);
        print(join(items, ","));

        items = copy(List.of("a", "b"));
        insert(items, items.size(), "c");
        print(join(items, ","));

        var base = List.of("x", "y");
        var changed = withoutFirst(base);
        print(join(base, ","));
        print(join(changed, ","));
    }
}
