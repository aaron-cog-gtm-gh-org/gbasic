package org.gbasic.migration.examples;

import java.io.InputStream;
import java.io.PrintStream;
import org.gbasic.migration.runtime.GbInput;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

public final class InputNumberIntegrationTest {
    private static final String SOURCE = "examples/input_number_integration_test.bas";

    private InputNumberIntegrationTest() {}

    public static void main(String[] args) {
        int status = run(System.in, System.out, System.err);
        if (status != 0) {
            System.exit(status);
        }
    }

    static int run(InputStream input, PrintStream out, PrintStream err) {
        GbNumber age;
        try {
            age = GbInput.numberModifier(GbInput.readLine(input, out, "Age: "));
        } catch (NumberFormatException invalid) {
            return InputProgramSupport.refuse(err, SOURCE + ":1:1", invalid.getMessage());
        }
        GbPrint.print(out, age.calculate(GbNumber.Operator.ADD, GbNumber.integer(1),
                InputProgramSupport.exactnessWarning(err, SOURCE + ":2:11", "sum", age)));
        return 0;
    }
}
