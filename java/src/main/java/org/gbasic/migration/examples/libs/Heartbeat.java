package org.gbasic.migration.examples.libs;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;

public final class Heartbeat {
    private Heartbeat() {}

    public static String tick(Object... arguments) {
        GbRuntimeException.requireArity("tick", 1, arguments.length);
        return "tick " + GbPrint.format(arguments[0]);
    }

    public static String label(Object... arguments) {
        GbRuntimeException.requireArity("label", 0, arguments.length);
        return "heartbeat";
    }
}
