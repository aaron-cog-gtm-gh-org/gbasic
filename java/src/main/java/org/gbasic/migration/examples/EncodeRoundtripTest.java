package org.gbasic.migration.examples;

import static org.gbasic.migration.runtime.GbCodec.decode;
import static org.gbasic.migration.runtime.GbCodec.encode;
import static org.gbasic.migration.runtime.GbCodec.jsonEncodable;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbValues.array;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.gbasic.migration.runtime.GbValues.number;
import static org.gbasic.migration.runtime.GbValues.record;

import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbValues;

/** examples/encode_roundtrip_test.bas: the encode dialect round-trips inf, -inf, nan and -nan. */
public final class EncodeRoundtripTest {
    private static final IntConsumer WARNINGS = code -> System.err.println("warning " + code);

    private EncodeRoundtripTest() {}

    public static void main(String[] args) {
        GbNumber inf = number("inf");
        GbNumber ninf = number("-inf");
        GbNumber nan = number("nan");
        GbNumber overflow = number("1e308").calculate(GbNumber.Operator.MULTIPLY, num(10), WARNINGS);

        print("-- what encode writes --");
        print(encode(record("a", inf)));
        print(encode(record("a", ninf)));
        print(encode(record("a", nan)));
        print(encode(record("a", overflow)));

        print("-- what decode reads back --");
        Map<?, ?> back = (Map<?, ?>) decode(encode(record("i", inf, "n", ninf, "q", nan)));
        print(format(back.get("i")));
        print(format(back.get("n")));
        print(format(back.get("q")));

        print("-- nested, and beside the other dialect values --");
        Map<?, ?> deep = (Map<?, ?>) decode(encode(record(
                "xs", array(inf, ninf, nan),
                "empty", GbPrint.Missing.NOTHING,
                "unset", GbPrint.Missing.UNKNOWN,
                "finite", GbNumber.parse("0.1"))));
        List<?> xs = (List<?>) deep.get("xs");
        print(format(xs.get(0)));
        print(format(xs.get(1)));
        print(format(xs.get(2)));
        print(format(deep.get("empty")));
        print(format(deep.get("unset")));
        print(format(deep.get("finite")));

        print("-- all four spellings, because the formatter emits all four --");
        GbNumber negnan = number("-nan");
        print(encode(record("a", negnan)));
        print(format(field(decode(encode(record("a", negnan))), "a")));

        print("-- the property, stated --");
        print(format(GbValues.numEquals((GbNumber) field(decode(encode(record("v", inf))), "v"), inf)));
        print(format(GbValues.numEquals((GbNumber) field(decode(encode(record("v", ninf))), "v"), ninf)));
        print(format(format(field(decode(encode(record("v", nan))), "v")).equals(format(nan))));

        print("-- the strict path is UNCHANGED --");
        print(format(jsonEncodable(inf)));
        print(format(jsonEncodable(nan)));
        print(format(jsonEncodable(record("a", num(1), "b", "two"))));
    }

    private static Object field(Object record, String name) {
        return ((Map<?, ?>) record).get(name);
    }

    private static void print(Object value) {
        GbPrint.print(value);
    }
}
