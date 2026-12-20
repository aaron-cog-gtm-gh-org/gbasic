package org.gbasic.migration.examples.libs;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint.Missing;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HeartbeatTest {
    @Test
    void tickPreservesNegativeDecimalText() {
        assertEquals("tick -0.125", Heartbeat.tick(GbNumber.parse("-0.125")));
    }

    // examples/libs/heartbeat.bas:4-7; examples/qualified_function_value_test.bas:25-36
    @Test
    void hbV01_tickIsCallableDirectlyAndAsAValue() {
        assertEquals("tick 1", Heartbeat.tick(GbNumber.integer(1)));
        Function<GbNumber, String> callback = Heartbeat::tick;
        assertEquals("tick 10", callback.apply(GbNumber.integer(10)));
        assertEquals("tick 20", callback.apply(GbNumber.integer(20)));
    }

    // examples/libs/heartbeat.bas:5-7
    @Test
    void hbV02_tickUsesCanonicalScalarText() {
        assertEquals("tick ", Heartbeat.tick(""));
        assertEquals("tick a b", Heartbeat.tick("a b"));
        assertEquals("tick 1.25", Heartbeat.tick(GbNumber.parse("1.25")));
        assertEquals("tick nothing", Heartbeat.tick(Missing.NOTHING));
        assertEquals("tick unknown", Heartbeat.tick(Missing.UNKNOWN));
    }

    // examples/libs/heartbeat.bas:5-7
    @Test
    void hbV03_tickUsesCanonicalArrayText() {
        assertEquals("tick [1,\"x\"]", Heartbeat.tick(List.of(GbNumber.integer(1), "x")));
    }

    // examples/libs/heartbeat.bas:9-11; examples/qualified_function_value_test.bas:37-39
    @Test
    void hbV04_labelIsAZeroArgumentFunctionValue() {
        Supplier<String> label = Heartbeat::label;
        assertEquals("heartbeat", label.get());
    }

    // examples/libs/heartbeat.bas:5,9
    @Test
    void hbV05_rejectsWrongArityThroughAFunctionValue() {
        Supplier<String> callback = Heartbeat::tick;
        assertEquals(1003, assertThrows(GbRuntimeException.class, callback::get).code());
        assertEquals(1003, assertThrows(GbRuntimeException.class, () -> Heartbeat.label("extra")).code());
    }
}
