package org.gbasic.migration.examples;

import java.util.List;

import static org.gbasic.migration.runtime.GbNumber.integer;
import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbArrays.*;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class ArrayUniqueTest {
    private ArrayUniqueTest() {}

    static List<String> uniqueCopy(List<String> values) {
        return unique(copy(values));
    }

    public static void main(String[] args) {
        var items = copy(List.of("a", "b", "a", "c", "b"));
        unique(items);
        print(join(items, ","));

        var nums = copy(List.of(integer(1), integer(2), integer(1), integer(3), integer(2)));
        nums = unique(nums);
        print(nums.size());
        print(nums.get(0));
        print(nums.get(1));
        print(nums.get(2));

        var vals = copy(List.of(NOTHING, UNKNOWN, NOTHING, UNKNOWN));
        vals = unique(vals);
        print(vals.size());
        if (vals.get(0) == NOTHING) {
            print("nothing");
        }
        if (vals.get(1) == UNKNOWN) {
            print("unknown");
        }

        print(join(unique(copy(List.of("x", "y", "x"))), ","));

        var base = List.of("a", "a", "b");
        var changed = uniqueCopy(base);
        print(join(base, ","));
        print(join(changed, ","));
    }
}
