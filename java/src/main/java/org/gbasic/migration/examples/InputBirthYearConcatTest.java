package org.gbasic.migration.examples;

import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.gbasic.migration.runtime.GbInput;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

public final class InputBirthYearConcatTest {
    private static final String SOURCE = "examples/input_birth_year_concat_test.bas";

    private InputBirthYearConcatTest() {}

    public static void main(String[] args) {
        int status = run(System.in, System.out, System.err);
        if (status != 0) {
            System.exit(status);
        }
    }

    static int run(InputStream input, PrintStream out, PrintStream err) {
        GbPrint.print(out, "Hello world!");
        byte[] name = GbInput.readLine(input, out, "What is your Name? ")
                .orElseGet(() -> "nothing".getBytes(StandardCharsets.UTF_8));
        InputProgramSupport.printText(out, "Hello then, ", name, "");
        GbNumber age;
        try {
            age = GbInput.numberModifier(GbInput.readLine(input, out, "How old are you? "));
        } catch (NumberFormatException invalid) {
            return InputProgramSupport.refuse(err, SOURCE + ":4:1", invalid.getMessage());
        }
        GbNumber birthYear = GbNumber.integer(2026).calculate(GbNumber.Operator.SUBTRACT, age,
                InputProgramSupport.exactnessWarning(err, SOURCE + ":5:19", "difference", age));
        GbPrint.print(out, "You were born in " + GbPrint.format(birthYear) + ".");
        return 0;
    }
}
