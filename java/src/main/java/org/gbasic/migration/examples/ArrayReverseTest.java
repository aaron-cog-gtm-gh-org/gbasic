package org.gbasic.migration.examples;

import java.util.List;
import static org.gbasic.migration.runtime.GbArrays.*;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class ArrayReverseTest {
    private ArrayReverseTest() {}

    static List<String> reversedCopy(List<String> values) {
        return reverse(copy(values));
    }

    public static void main(String[] args) {
        var items = copy(List.of("a", "b", "c"));
        reverse(items);
        print(join(items, ","));

        items = copy(List.of("a", "b", "c"));
        items = reverse(items);
        print(join(items, ","));

        print(join(reverse(copy(List.of("a", "b", "c"))), ","));

        var empty = copy(List.of());
        reverse(empty);
        print(empty.size());

        var one = copy(List.of("solo"));
        reverse(one);
        print(join(one, ","));

        var base = List.of("x", "y");
        var changed = reversedCopy(base);
        print(join(base, ","));
        print(join(changed, ","));
    }
}
