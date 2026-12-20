package org.gbasic.migration.examples;

import java.util.List;
import static org.gbasic.migration.runtime.GbArrays.*;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class ArrayAppendPrependTest {
    private ArrayAppendPrependTest() {}

    static List<String> addTail(List<String> values) {
        return append(copy(values), "c");
    }

    public static void main(String[] args) {
        var items = copy(List.of("banana"));
        append(items, "orange");
        print(items.size());
        print(items.get(1));

        items = copy(List.of("banana"));
        prepend(items, "apple");
        print(items.get(0));

        items = copy(List.of("b"));
        items = append(items, "c");
        items = prepend(items, "a");
        print(join(items, ","));

        var base = List.of("a", "b");
        var grown = addTail(base);
        print(join(base, ","));
        print(join(grown, ","));
    }
}
