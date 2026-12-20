package org.gbasic.migration.examples;

import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.gbasic.migration.runtime.GbInput;

public final class InputTest {
    private InputTest() {}

    public static void main(String[] args) {
        run(System.in, System.out, System.err);
    }

    static int run(InputStream input, PrintStream out, PrintStream err) {
        byte[] name = GbInput.readLine(input, out, "Name: ")
                .orElseGet(() -> "nothing".getBytes(StandardCharsets.UTF_8));
        InputProgramSupport.printText(out, "Hello ", name, "");
        return 0;
    }
}
