package org.gbasic.migration.examples;

import java.io.IOException;
import org.gbasic.migration.examples.OnErrorGotoNextTest.ArmedFrame;
import org.gbasic.migration.examples.OnErrorGotoNextTest.InvalidConversion;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OnErrorGotoNextTestParityTest {
    @Test
    void v01Golden() throws IOException {
        // examples/on_error_goto_next_test.bas:14–63
        GoldenTestSupport.assertStdout("examples/on_error_goto_next_test.bas", OnErrorGotoNextTest::main);
    }

    @Test
    void v02OnlyTheFirstArmedFrameHandlesTheRaise() {
        // examples/on_error_goto_next_test.bas:14–27, 49–63
        InvalidConversion raised = assertThrows(InvalidConversion.class, OnErrorGotoNextTest::unarmed);
        assertEquals(1003, raised.code());
        assertEquals("invalid conversion", raised.source());
        assertEquals("fallback", OnErrorGotoNextTest.armed());

        ArmedFrame caller = new ArmedFrame();
        assertEquals("initial", caller.evaluate(OnErrorGotoNextTest::unarmed, "initial"));
        assertTrue(caller.acknowledge());
        assertEquals("fallback", caller.evaluate(OnErrorGotoNextTest::armed, "initial"));
        assertFalse(caller.acknowledge());
    }

    @Test
    void v03AssignmentIsAbandonedAndInspectionDoesNotAcknowledge() {
        // examples/on_error_goto_next_test.bas:29–47
        ArmedFrame frame = new ArmedFrame();
        GbNumber prior = GbNumber.integer(5);
        assertSame(prior, frame.evaluate(() -> OnErrorGotoNextTest.number("abc"), prior));
        assertEquals("invalid conversion", frame.errorSource());
        assertThrows(InvalidConversion.class, () -> frame.evaluate(() -> OnErrorGotoNextTest.number("abc"), prior));
        assertTrue(frame.acknowledge());
        assertEquals("invalid conversion", frame.errorSource());
        assertFalse(frame.acknowledge());

        assertSame(prior, frame.evaluate(() -> OnErrorGotoNextTest.number("abc"), prior));
        assertTrue(frame.acknowledge());
        assertFalse(frame.acknowledge());
    }
}
