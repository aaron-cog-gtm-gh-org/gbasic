package org.gbasic.migration.examples;

import java.io.InputStream;
import java.io.PrintStream;
import java.util.Optional;
import org.gbasic.migration.runtime.GbInput;

public final class InputTrimmedIntegrationTest {
    private InputTrimmedIntegrationTest() {}

    public static void main(String[] args) {
        int status = run(System.in, System.out, System.err);
        if (status != 0) {
            System.exit(status);
        }
    }

    static int run(InputStream input, PrintStream out, PrintStream err) {
        Optional<byte[]> name = GbInput.readLine(input, out, "Name: ");
        if (name.isEmpty()) {
            return InputProgramSupport.refuse(err, "examples/input_trimmed_integration_test.bas:1:1",
                    "trim expects a string");
        }
        InputProgramSupport.printText(out, "[", GbInput.trim(name.get()), "]");
        return 0;
    }
}
