package org.gbasic.migration.examples;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

import static org.gbasic.migration.runtime.GbNumber.Operator.ADD;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class StringConcatTest {
    private StringConcatTest() {}

    public static void main(String[] args) {
        print(add("Age: ", GbNumber.integer(55)));
        print(add(GbNumber.integer(55), " years old"));
        GbNumber birthYear = GbNumber.integer(1984);
        print(add(add("You were born in ", birthYear), "."));
        print(add("nothing = ", GbPrint.Missing.NOTHING));
        print(add("unknown = ", GbPrint.Missing.UNKNOWN));

        List<GbNumber> numbers = List.of(GbNumber.integer(1), GbNumber.integer(2), GbNumber.integer(3));
        Map<String, Object> person = new LinkedHashMap<>();
        person.put("name", "Grace");
        person.put("age", GbNumber.integer(35));
        print(add("array = ", numbers));
        print(add("record = ", person));

        String arr = format(numbers);
        print(arr);
        String rec = format(person);
        print(rec);

        print(format("hello"));
        print(format(List.of(GbNumber.integer(1), GbNumber.integer(2))));
        print(format(Map.of("name", "Grace")));
        print(add(GbNumber.integer(1), GbNumber.integer(2)));
    }

    static Object add(Object left, Object right) {
        if (left instanceof String || right instanceof String) {
            return format(left) + format(right);
        }
        return ((GbNumber) left).calculate(ADD, (GbNumber) right,
                code -> System.err.println("examples/string_concat_test.bas:18: warning " + code));
    }
}
