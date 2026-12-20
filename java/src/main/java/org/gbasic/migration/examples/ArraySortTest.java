package org.gbasic.migration.examples;

import java.util.List;

import static org.gbasic.migration.runtime.GbNumber.integer;
import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbArrays.*;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class ArraySortTest {
    private ArraySortTest() {}

    static List<String> sortedCopy(List<String> values) {
        return sort(copy(values));
    }

    public static void main(String[] args) {
        var nums = copy(List.of(integer(3), integer(1), integer(2)));
        sort(nums);
        print(nums.get(0));
        print(nums.get(1));
        print(nums.get(2));

        var words = copy(List.of("banana", "apple", "orange"));
        words = sort(words);
        print(join(words, ","));

        var flags = copy(List.of(true, false, true));
        flags = sort(flags);
        print(flags.get(0));
        print(flags.get(1));
        print(flags.get(2));

        var vals = copy(List.of(UNKNOWN, NOTHING, UNKNOWN));
        vals = sort(vals);
        print(vals.size());
        if (vals.get(0) == UNKNOWN) {
            print("entry order kept");
        }
        if (vals.get(1) == NOTHING) {
            print("and nothing stayed second");
        }

        var mixed = sort(copy(List.of(integer(3), UNKNOWN, integer(1), NOTHING)));
        print(join(mixed, ","));
        print(join(sort(copy(List.of("b", "a", "c"))), ","));

        var empty = copy(List.of());
        sort(empty);
        print(empty.size());

        var one = copy(List.of("solo"));
        sort(one);
        print(join(one, ","));

        var base = List.of("b", "a");
        var changed = sortedCopy(base);
        print(join(base, ","));
        print(join(changed, ","));
    }
}
