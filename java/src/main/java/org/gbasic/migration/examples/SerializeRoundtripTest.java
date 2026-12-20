package org.gbasic.migration.examples;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.Money;

import static org.gbasic.migration.runtime.GbArrays.structurallyEqual;
import static org.gbasic.migration.runtime.GbNumber.Operator.ADD;
import static org.gbasic.migration.runtime.GbNumber.integer;
import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbSerialization.*;

public final class SerializeRoundtripTest {
    private SerializeRoundtripTest() {}

    private static Object roundtrip(Object value) {
        return deserialize(serialize(value));
    }

    private static void warn(int code) {
        System.err.println("warning " + code);
    }

    public static void main(String[] args) {
        print(structurallyEqual(roundtrip(integer(42)), integer(42)));
        print("hello".equals(roundtrip("hello")));
        print(Boolean.TRUE.equals(roundtrip(true)));
        print(roundtrip(NOTHING) == NOTHING);
        print(roundtrip(UNKNOWN) == UNKNOWN);

        var s = "a" + (char) 0 + "b";
        print(s.equals(roundtrip(s)));
        print(((String) roundtrip(s)).getBytes(StandardCharsets.UTF_8).length);

        var a = deserializeArray(serialize(List.of(integer(10), integer(20), integer(30))));
        var sum = ((GbNumber) a.get(0)).calculate(ADD, (GbNumber) a.get(1), SerializeRoundtripTest::warn)
                .calculate(ADD, (GbNumber) a.get(2), SerializeRoundtripTest::warn);
        print(sum);
        var record = new LinkedHashMap<String, Object>();
        record.put("name", "Ada");
        record.put("age", integer(36));
        var r = (Map<?, ?>) roundtrip(record);
        print(r.get("name"));
        print(r.get("age"));

        var nested = new LinkedHashMap<String, Object>();
        nested.put("tags", List.of("x", "y"));
        nested.put("inner", Map.of("k", integer(7)));
        var n = (Map<?, ?>) roundtrip(nested);
        print(((List<?>) n.get("tags")).get(1));
        print(((Map<?, ?>) n.get("inner")).get("k"));

        var d = GbDateTime.date(LocalDate.parse("2026-06-25"), GbDateTime.Precision.DAY);
        print(d.equals(roundtrip(d)));
        var m = Money.of(Money.Unit.iso("USD"), GbNumber.parse("19.95"));
        print(m.equals(roundtrip(m)));

        Object binary = serialize(Map.of("a", integer(1)));
        print(binary instanceof String);
    }
}
