package org.gbasic.migration.examples.libs;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint.Missing;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ClauseProbeTest {
    @Test
    void onePreservesUnknown() {
        assertEquals(org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN,
                ClauseProbe.one(org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN));
    }

    // examples/libs/clause_probe.bas:7-10; examples/clause_recognition_test.bas:103-105,124-129
    @Test
    void cpV01_kindIgnoresTheValue() {
        assertEquals("record", ClauseProbe.kind(GbNumber.integer(1)));
        assertEquals("record", ClauseProbe.kind("q"));
    }

    // examples/libs/clause_probe.bas:8-14; examples/clause_recognition_test.bas:132-134
    @Test
    void cpV02_nestedQualifiedCall() {
        GbNumber inner = assertInstanceOf(GbNumber.class, ClauseProbe.one(GbNumber.integer(1)));
        assertEquals(GbNumber.Kind.INTEGER, inner.kind());
        assertEquals(1L, inner.exactValue().longValueExact());
        assertEquals("record", ClauseProbe.kind(inner));
    }

    // examples/libs/clause_probe.bas:12-14
    @Test
    void cpV03_onePreservesKindValueAndCopySemantics() {
        assertEquals("", ClauseProbe.one(""));
        assertSame(Missing.NOTHING, ClauseProbe.one(Missing.NOTHING));
        assertSame(Missing.UNKNOWN, ClauseProbe.one(Missing.UNKNOWN));
        GbNumber number = assertInstanceOf(GbNumber.class, ClauseProbe.one(GbNumber.parse("1.25")));
        assertEquals(GbNumber.Kind.DECIMAL, number.kind());
        assertEquals("1.25", number.toString());

        List<String> array = new ArrayList<>(List.of("original"));
        Map<String, List<String>> record = Map.of("array", array);
        Object copy = ClauseProbe.one(record);
        array.set(0, "changed");
        assertEquals(Map.of("array", List.of("original")), copy);
    }

    // examples/libs/clause_probe.bas:8,12
    @Test
    void cpV04_rejectsWrongArity() {
        assertEquals(1003, assertThrows(GbRuntimeException.class, ClauseProbe::one).code());
        assertEquals(1003, assertThrows(GbRuntimeException.class, ClauseProbe::kind).code());
    }
}
