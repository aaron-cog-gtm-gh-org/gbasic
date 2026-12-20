package org.gbasic.migration.examples;

import java.io.IOException;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MethodAttachTestTest {
    // examples/method_attach_test.bas:6-40
    @Test
    void maV01_matchesGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/method_attach_test.bas", MethodAttachTest::main);
    }

    // examples/method_attach_test.bas:10-24,35-40
    @Test
    void maV02_attachesInOrderAndUpdatesTheSameReceiver() {
        var account = MethodAttachTest.account();
        assertNull(account.get("deposit"));
        MethodAttachTest.attach(account, MethodAttachTest.deposit());
        MethodAttachTest.attach(account, MethodAttachTest.tip());
        assertInteger(200, account.call("deposit", GbNumber.integer(200)));
        assertInteger(200, account.get("balance"));
        GbNumber tip = assertInstanceOf(GbNumber.class, account.call("tip"));
        assertEquals(GbNumber.Kind.INEXACT, tip.kind());
        assertEquals(20.0, tip.doubleValue());
        assertInteger(200, account.get("balance"));

        MethodAttachTest.attach(account, MethodAttachTest.replacementDeposit());
        assertInteger(200, account.get("balance"));
        assertInteger(220, account.call("deposit", GbNumber.integer(10)));
        assertInteger(220, account.get("balance"));
    }

    // examples/method_attach_test.bas:26-33
    @Test
    void maV03_copiedMethodReadsItsCallSiteReceiver() {
        var proto = MethodAttachTest.prototype();
        MethodAttachTest.attach(proto, MethodAttachTest.who());
        var inst = proto.derive();
        assertNotSame(proto, inst);
        inst.put("tag", "I");
        assertEquals("I", inst.call("who"));
        assertEquals("P", proto.call("who"));
    }

    // examples/method_attach_test.bas:12; src/eval.c:54265-54282
    @Test
    void maV04_cannotAttachToANonRecord() {
        GbRuntimeException error = assertThrows(GbRuntimeException.class,
                () -> MethodAttachTest.attach(GbNumber.integer(0), MethodAttachTest.deposit()));
        assertEquals(1003, error.code());
        assertEquals("field assignment target expects a record", error.getMessage());
    }

    // examples/method_attach_test.bas:29-31; src/eval.c:8215-8225
    @Test
    void maV05_detachedMethodHasNoReceiver() {
        var proto = MethodAttachTest.prototype();
        MethodAttachTest.attach(proto, MethodAttachTest.who());
        var detached = assertInstanceOf(MethodAttachTest.Method.class, proto.get("who"));
        GbRuntimeException error = assertThrows(GbRuntimeException.class, () -> detached.invoke(null));
        assertEquals(1003, error.code());
        assertEquals("this is only bound inside a method call", error.getMessage());
    }

    private static void assertInteger(long expected, Object actual) {
        GbNumber number = assertInstanceOf(GbNumber.class, actual);
        assertEquals(GbNumber.Kind.INTEGER, number.kind());
        assertEquals(expected, number.exactValue().longValueExact());
    }
}
