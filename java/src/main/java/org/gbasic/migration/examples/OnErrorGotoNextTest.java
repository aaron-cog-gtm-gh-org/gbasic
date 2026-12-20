package org.gbasic.migration.examples;

import java.util.function.Supplier;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

public final class OnErrorGotoNextTest {
    private OnErrorGotoNextTest() {}

    public static void main(String[] args) {
        ArmedFrame topLevel = new ArmedFrame();
        topLevel.evaluate(() -> number("abc"), null);
        if (topLevel.acknowledge()) {
            GbPrint.print("1: fell through; source=" + topLevel.errorSource());
        }

        GbNumber n = GbNumber.integer(5);
        n = topLevel.evaluate(() -> number("abc"), n);
        if (topLevel.acknowledge()) {
            GbPrint.print("2: n still " + GbPrint.format(n));
        }

        String r = "initial";
        r = topLevel.evaluate(OnErrorGotoNextTest::unarmed, r);
        if (topLevel.acknowledge()) {
            GbPrint.print("3b: r still " + r);
        }

        String v = topLevel.evaluate(OnErrorGotoNextTest::armed, null);
        if (topLevel.acknowledge()) {
            GbPrint.print("4: NOT PRINTED -- the callee handled it");
        }
        GbPrint.print("4: armed() returned " + v);
    }

    static String unarmed() {
        number("abc");
        GbPrint.print("3a: NOT PRINTED");
        return "returned";
    }

    static String armed() {
        ArmedFrame callee = new ArmedFrame();
        callee.evaluate(() -> number("abc"), null);
        if (callee.acknowledge()) {
            return "fallback";
        }
        return "unreached";
    }

    static GbNumber number(String text) {
        try {
            return GbNumber.parse(text);
        } catch (NumberFormatException cause) {
            throw new InvalidConversion(cause);
        }
    }

    static final class InvalidConversion extends RuntimeException {
        InvalidConversion(NumberFormatException cause) {
            super("number conversion failed: invalid numeric string", cause);
        }

        int code() {
            return 1003;
        }

        String source() {
            return "invalid conversion";
        }
    }

    static final class ArmedFrame {
        private InvalidConversion lastError;
        private boolean pending;

        <T> T evaluate(Supplier<T> statement, T prior) {
            try {
                return statement.get();
            } catch (InvalidConversion raised) {
                if (pending) {
                    throw raised;
                }
                lastError = raised;
                pending = true;
                return prior;
            }
        }

        boolean acknowledge() {
            boolean wasPending = pending;
            pending = false;
            return wasPending;
        }

        // Inspection does not acknowledge the pending raise (on_error_goto_next_test.bas:31–39).
        String errorSource() {
            return lastError.source();
        }
    }
}
