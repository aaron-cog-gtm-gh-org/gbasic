package org.gbasic.migration.examples;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbConversions;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

public final class ConversionBuiltinTest {
    private ConversionBuiltinTest() {}

    public static void main(String[] args) {
        GbPrint.print(GbConversions.number("55"));
        GbPrint.print(GbConversions.number("55.5"));
        GbPrint.print(GbConversions.number(GbNumber.integer(42)));
        GbPrint.print(GbConversions.bool("true"));
        GbPrint.print(GbConversions.bool("false"));
        GbPrint.print(GbConversions.bool(true));
        GbPrint.print(GbConversions.bool(false));
        GbPrint.print(GbConversions.array("[1, 2, 3]"));
        GbPrint.print(GbConversions.array(List.of("a", "b")));
        GbPrint.print(GbConversions.record("{\"x\":1, \"y\":2}"));
        Map<String, Object> record = new LinkedHashMap<>();
        record.put("name", "test");
        record.put("value", GbNumber.integer(42));
        GbPrint.print(GbConversions.record(record));
    }
}
