package org.gbasic.migration.examples;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbKinds;
import org.gbasic.migration.runtime.GbKinds.Kind;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class TypeBuiltinTest {
    private TypeBuiltinTest() {}

    public static void main(String[] args) {
        GbNumber number = GbNumber.integer(55);
        List<GbNumber> array = List.of(GbNumber.integer(1), GbNumber.integer(2));
        Map<String, GbNumber> record = Map.of("x", GbNumber.integer(1));
        for (Object value : List.of(number, "hello", true, array, record, NOTHING, UNKNOWN)) {
            GbPrint.print(GbKinds.type(value));
        }

        GbPrint.print(GbKinds.is("hello", Kind.STRING));
        GbPrint.print(GbKinds.is(number, Kind.STRING));
        GbPrint.print(GbKinds.is(number, Kind.NUMBER));
        GbPrint.print(GbKinds.is("55", Kind.NUMBER));
        GbPrint.print(GbKinds.is(true, Kind.BOOLEAN));
        GbPrint.print(GbKinds.is(false, Kind.BOOLEAN));
        GbPrint.print(GbKinds.is(array, Kind.ARRAY));
        GbPrint.print(GbKinds.is(record, Kind.ARRAY));
        GbPrint.print(GbKinds.is(record, Kind.RECORD));
        GbPrint.print(GbKinds.is(array, Kind.RECORD));
        GbPrint.print(GbKinds.is(NOTHING, Kind.NOTHING));
        GbPrint.print(GbKinds.is(GbNumber.integer(0), Kind.NOTHING));
        GbPrint.print(GbKinds.is(UNKNOWN, Kind.UNKNOWN));
        GbPrint.print(GbKinds.is(NOTHING, Kind.UNKNOWN));
    }
}
