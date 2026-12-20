package org.gbasic.migration.examples;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.function.IntConsumer;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

final class InputProgramSupport {
    private InputProgramSupport() {}

    static void printText(PrintStream out, String prefix, byte[] text, String suffix) {
        out.writeBytes(prefix.getBytes(StandardCharsets.UTF_8));
        out.writeBytes(text);
        GbPrint.print(out, suffix);
    }

    static int refuse(PrintStream err, String location, String message) {
        GbPrint.print(err, "runtime error at " + location + ": " + message);
        return 1;
    }

    static IntConsumer exactnessWarning(PrintStream err, String location, String operation, GbNumber age) {
        String kind = age.kind() == GbNumber.Kind.INTEGER ? "integers" : "numbers";
        return code -> GbPrint.print(err, "warning: this " + operation + " of two exact " + kind
                + " does not fit a whole number the runtime can hold, so the answer is approximate from here on at "
                + location + " [" + code + "]");
    }
}
