package org.gbasic.migration.runtime;

import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.*;

final class GbSerializationTest {
    @Test
    void serializeRoundtrip_v02_scalarAndNulFrames() {
        assertFrame("6742530304012a00000000000000", GbNumber.integer(42));
        assertFrame("67425303050568656c6c6f", "hello");
        assertFrame("674253030503610062", "a\0b");
        assertFrame("674253030301", true);
        assertFrame("6742530301", NOTHING);
        assertFrame("6742530302", UNKNOWN);
    }

    @Test
    void serializeRoundtrip_v02_nestedAndTypedFrames() {
        assertFrame("674253030602070101610301060101", List.of(Map.of("a", true), List.of(NOTHING)));
        assertFrame("6742530308ea07000006000000190000000000000000000000000000000003",
                GbDateTime.date(LocalDate.of(2026, 6, 25), GbDateTime.Precision.DAY));
        assertFrame("674253030ab06930010000000002480303555344", Money.of("USD", "19.95"));
    }

    @Test
    void serializeRoundtrip_v02_binaryOwnershipAndInvalidFrames() {
        var source = new java.util.ArrayList<>(List.of("original"));
        String binary = GbSerialization.serialize(source);
        source.set(0, "changed");
        var result = GbSerialization.deserializeArray(binary);
        result.set(0, "also changed");
        assertEquals(List.of("original"), GbSerialization.deserializeArray(binary));
        for (String invalid : List.of("", "not a frame", "gBS\3\1\1", "gBS\3\7\2", "gBS\3\6\177",
                "gBS\3\3\2", "gBS\3\0")) {
            assertThrows(IllegalArgumentException.class, () -> GbSerialization.deserialize(invalid));
        }
    }

    private static void assertFrame(String hex, Object input) {
        String binary = new String(HexFormat.of().parseHex(hex), java.nio.charset.StandardCharsets.ISO_8859_1);
        assertEquals(binary, GbSerialization.serialize(input));
        assertTrue(GbArrays.structurallyEqual(input, GbSerialization.deserialize(binary)));
    }
}
