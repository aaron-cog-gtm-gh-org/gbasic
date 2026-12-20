package org.gbasic.migration.examples;

import java.util.List;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbArrays.*;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class ArrayTakeTest {
    private ArrayTakeTest() {}

    static String takeCopy(List<String> values) {
        return takeLast(copy(values));
    }

    public static void main(String[] args) {
        var items = copy(List.of("a", "b", "c"));
        var first = takeFirst(items);
        print(first);
        print(join(items, ","));

        items = copy(List.of("a", "b", "c"));
        var last = takeLast(items);
        print(last);
        print(join(items, ","));

        var values = copy(List.of(NOTHING, "x"));
        if (takeFirst(values) == NOTHING) {
            print("nothing taken");
        }
        print(join(values, ","));

        var base = List.of("a", "b");
        var taken = takeCopy(base);
        print(taken);
        print(join(base, ","));
    }
}
