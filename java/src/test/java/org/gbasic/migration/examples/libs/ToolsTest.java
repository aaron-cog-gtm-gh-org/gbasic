package org.gbasic.migration.examples.libs;

import java.util.ArrayList;
import java.util.List;

import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ToolsTest {
    @Test
    void doubleKeepsAnExactIntegerPastBinary64Precision() {
        assertNumber("9007199254740994", GbNumber.Kind.INTEGER, Tools.doubleValue(GbNumber.integer(4503599627370497L)));
    }

    // examples/libs/tools.bas:1-9; examples/load_from_test.out:1-2; examples/use_from_test.out:1-2
    @Test
    void toV01_exportsMatchTheirCallerFixtures() {
        assertNumber("42", GbNumber.Kind.INTEGER, Tools.doubleValue(GbNumber.integer(21)));
        assertEquals("HELLO", Tools.loud("hello"));
    }

    // examples/libs/tools.bas:2-4; src/eval.c:49655-49749
    @Test
    void toV02_preservesNumericKinds() {
        assertNumber("0", GbNumber.Kind.INTEGER, Tools.doubleValue(GbNumber.integer(0)));
        assertNumber("-2.5", GbNumber.Kind.DECIMAL, Tools.doubleValue(GbNumber.parse("-1.25")));
        assertNumber("2", GbNumber.Kind.INEXACT, Tools.doubleValue(GbNumber.parse("1e0")));
    }

    // examples/libs/tools.bas:3; src/eval.c:49698-49732
    @Test
    void toV03_integerOverflowWarnsAndFallsBackToBinary() {
        List<Integer> warnings = new ArrayList<>();
        GbNumber product = assertInstanceOf(GbNumber.class,
                Tools.doubleWithWarnings(warnings::add, GbNumber.integer(Long.MAX_VALUE)));
        assertEquals(GbNumber.Kind.INEXACT, product.kind());
        assertEquals(0x1.0p64, product.doubleValue());
        assertEquals(List.of(2112), warnings);
    }

    // examples/libs/tools.bas:3; src/eval.c:49535-49557
    @Test
    void toV04_doublesMoneyAndRefusesOverflow() {
        assertEquals(Money.of("USD", "2.50"), Tools.doubleValue(Money.of("USD", "1.25")));
        GbRuntimeException error = assertThrows(GbRuntimeException.class,
                () -> Tools.doubleValue(Money.of("USD", "5000000000000.00")));
        assertEquals(1003, error.code());
        assertEquals("money value is out of range", error.getMessage());
    }

    // examples/libs/tools.bas:3; src/eval.c:49402-49444
    @Test
    void toV05_doublesCalendarAndFixedDurationIndependently() {
        assertEquals(new GbDuration(0, 4, 0, 0, 0, 0, 0),
                Tools.doubleValue(new GbDuration(0, 2, 0, 0, 0, 0, 0)));
        assertEquals(new GbDuration(0, 0, 0, 0, 0, 0, 6),
                Tools.doubleValue(new GbDuration(0, 0, 0, 0, 0, 0, 3)));
    }

    // examples/libs/tools.bas:2-3; src/eval.c:7199-7213,49611-49628
    @Test
    void toV06_refusesWrongArityAndUnsupportedOperands() {
        assertEquals(1003, assertThrows(GbRuntimeException.class, Tools::doubleValue).code());
        GbRuntimeException text = assertThrows(GbRuntimeException.class, () -> Tools.doubleValue("21"));
        assertEquals(1003, text.code());
        assertEquals("arithmetic operator '*' expected number but got string", text.getMessage());
        GbRuntimeException unknown = assertThrows(GbRuntimeException.class,
                () -> Tools.doubleValue(GbPrint.Missing.UNKNOWN));
        assertEquals(1003, unknown.code());
        assertEquals("unknown cannot be used in arithmetic", unknown.getMessage());
    }

    // examples/libs/tools.bas:6-8
    @Test
    void toV07_loudAcceptsTextOnlyAndPreservesEmbeddedBytes() {
        assertEquals("", Tools.loud(""));
        assertEquals("STRASSE", Tools.loud("straße"));
        assertArrayEquals(new byte[] {'A', 0}, Tools.loudUtf8(new byte[] {'a', 0}));
        GbRuntimeException error = assertThrows(GbRuntimeException.class, () -> Tools.loud(GbNumber.integer(42)));
        assertEquals(1003, error.code());
        assertEquals("upper expects a string", error.getMessage());
    }

    private static void assertNumber(String expected, GbNumber.Kind kind, Object actual) {
        GbNumber number = assertInstanceOf(GbNumber.class, actual);
        assertEquals(kind, number.kind());
        assertEquals(expected, number.toString());
    }
}
