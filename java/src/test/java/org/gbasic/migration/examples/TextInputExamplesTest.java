package org.gbasic.migration.examples;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import org.gbasic.migration.runtime.GbPrint.Missing;
import org.gbasic.migration.runtime.GbText;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextInputExamplesTest {
    // examples/chr_code_test.bas:1-9
    @Test
    void chrCodeV01Golden() throws Exception {
        assertStdout("examples/chr_code_test.bas", ChrCodeTest::main);
    }

    // src/eval.c:43839-43899
    @Test
    void chrCodeV02ScalarBoundaries() {
        for (int scalar : new int[] {0, 0x1f600, 0x10ffff}) {
            assertEquals(scalar, GbText.code(GbText.chr(scalar)));
        }
        for (int invalid : new int[] {-1, 0xd800, 0xdfff, 0x110000}) {
            assertThrows(IllegalArgumentException.class, () -> GbText.chr(invalid));
        }
        assertThrows(IllegalArgumentException.class, () -> GbText.code(""));
    }

    // examples/find_test.bas:1-14
    @Test
    void findV01Golden() throws Exception {
        assertStdout("examples/find_test.bas", FindTest::main);
    }

    // examples/find_test.bas:1-14; src/eval.c:45921-45964
    @Test
    void findV02SearchBoundaries() {
        assertEquals(OptionalInt.of(2), GbText.find("😀éx", "x"));
        assertEquals(OptionalInt.of(0), GbText.find("", ""));
        assertEquals(OptionalInt.of(0), GbText.find(List.of("a", "a"), "a"));
        assertEquals(OptionalInt.empty(), GbText.find(List.of(), "a"));
        assertEquals(OptionalInt.empty(), GbText.find("banana", "zz"));
    }

    // examples/input_test.bas:1-2; tests/run_examples.sh:424-426
    @Test
    void inputV01Golden() throws Exception {
        goldenInput("examples/input_test.bas", "Ada\n", InputTest::run);
    }

    // examples/input_test.bas:1-2; tests/run_core.sh:396-421
    @Test
    void inputV02LineBoundaries() {
        assertRun(InputTest::run, "\n", 0, "Name: Hello \n", "");
        assertRun(InputTest::run, "Zoë", 0, "Name: Hello Zoë\n", "");
        assertRun(InputTest::run, "A\rB\0C\r\n", 0, "Name: Hello A\rB\0C\n", "");
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        assertEquals(0, InputTest.run(new ByteArrayInputStream(new byte[] {(byte) 0xff, '\n'}),
                new PrintStream(output, false, StandardCharsets.UTF_8), System.err));
        byte[] expected = utf8("Name: Hello ?\n");
        expected[expected.length - 2] = (byte) 0xff;
        assertArrayEquals(expected, output.toByteArray());
    }

    // examples/input_test.bas:1-2; src/eval.c:20072-20096
    @Test
    void inputV03EofRendersNothing() {
        assertRun(InputTest::run, "", 0, "Name: Hello nothing\n", "");
    }

    // examples/input_trimmed_integration_test.bas:1-2; tests/run_examples.sh:452-454
    @Test
    void trimmedV01Golden() throws Exception {
        goldenInput("examples/input_trimmed_integration_test.bas", "  Joe Jones  \n",
                InputTrimmedIntegrationTest::run);
    }

    // examples/input_trimmed_integration_test.bas:1-2; src/eval.c:18605-18628
    @Test
    void trimmedV02OnlyAsciiEdges() {
        assertRun(InputTrimmedIntegrationTest::run, " \t\r\n", 0, "Name: []\n", "");
        assertRun(InputTrimmedIntegrationTest::run, "\t A\0B  \n", 0, "Name: [ A\0B ]\n", "");
    }

    // examples/input_trimmed_integration_test.bas:1-2; src/eval.c:53878-53885
    @Test
    void trimmedV03EofRefuses() {
        assertRun(InputTrimmedIntegrationTest::run, "", 1, "Name: ",
                "runtime error at examples/input_trimmed_integration_test.bas:1:1: trim expects a string\n");
    }

    // examples/input_number_integration_test.bas:1-2; tests/run_examples.sh:480-482
    @Test
    void numberV01Golden() throws Exception {
        goldenInput("examples/input_number_integration_test.bas", "41\n", InputNumberIntegrationTest::run);
    }

    // examples/input_number_integration_test.bas:1-2; src/eval.c:19904-19958
    @Test
    void numberV02NumericRepresentations() {
        assertRun(InputNumberIntegrationTest::run, " -2.5 \n", 0, "Age: -1.5\n", "");
        assertRun(InputNumberIntegrationTest::run, "4e1", 0, "Age: 41\n", "");
        assertRun(InputNumberIntegrationTest::run, "41\0extra\n", 0, "Age: 42\n", "");
        assertRun(InputNumberIntegrationTest::run, "0x1p-1074\n", 0, "Age: 1\n", "");
        assertRun(InputNumberIntegrationTest::run, "0x2\n", 0, "Age: 3\n", "");
        assertRun(InputNumberIntegrationTest::run, "0e99999999999\n", 0, "Age: 1\n", "");
        assertRun(InputNumberIntegrationTest::run, "INFINITY\n", 0, "Age: inf\n", "");
        assertRun(InputNumberIntegrationTest::run, "-nan\n", 0, "Age: -nan\n", "");
    }

    // examples/input_number_integration_test.bas:1; src/eval.c:19904-19958
    @Test
    void numberV03RefusesEofOrInvalidText() {
        String location = "runtime error at examples/input_number_integration_test.bas:1:1: ";
        assertRun(InputNumberIntegrationTest::run, "", 1, "Age: ",
                location + "number modifier expects a number or numeric string\n");
        for (String text : List.of("\n", "bad\n", "1e400\n", "1e-400\n", "5e-324\n",
                "0x1.3p-1074\n", "0x1p1024\n")) {
            assertRun(InputNumberIntegrationTest::run, text, 1, "Age: ",
                    location + "number modifier expects a valid number string\n");
        }
    }

    // examples/input_number_integration_test.bas:2; src/eval.c:49698-49727
    @Test
    void numberV04OverflowWarnsAndPrints() {
        assertRun(InputNumberIntegrationTest::run, "9223372036854775807\n", 0,
                "Age: 9.223372036854776e+18\n",
                "warning: this sum of two exact integers does not fit a whole number the runtime can hold,"
                        + " so the answer is approximate from here on at examples/input_number_integration_test.bas:2:11 [2112]\n");
    }

    // examples/input_birth_year_concat_test.bas:1-6; tests/run_examples.sh:508-510
    @Test
    void birthYearV01Golden() throws Exception {
        goldenInput("examples/input_birth_year_concat_test.bas", "Ada\n41\n", InputBirthYearConcatTest::run);
    }

    // examples/input_birth_year_concat_test.bas:2-6
    @Test
    void birthYearV02EmptyNameAndFractionalAge() {
        assertRun(InputBirthYearConcatTest::run, "\n-0.5", 0,
                "Hello world!\nWhat is your Name? Hello then, \nHow old are you? You were born in 2026.5.\n", "");
    }

    // examples/input_birth_year_concat_test.bas:1-6; src/eval.c:19904-19958
    @Test
    void birthYearV03RefusalPreservesEarlierOutput() {
        String location = "runtime error at examples/input_birth_year_concat_test.bas:4:1: ";
        assertRun(InputBirthYearConcatTest::run, "", 1,
                "Hello world!\nWhat is your Name? Hello then, nothing\nHow old are you? ",
                location + "number modifier expects a number or numeric string\n");
        assertRun(InputBirthYearConcatTest::run, "Ada\nno\n", 1,
                "Hello world!\nWhat is your Name? Hello then, Ada\nHow old are you? ",
                location + "number modifier expects a valid number string\n");
    }

    // examples/input_birth_year_concat_test.bas:5-6; src/eval.c:49698-49727
    @Test
    void birthYearV04OverflowWarnsAndPrints() {
        assertRun(InputBirthYearConcatTest::run, "Ada\n-9223372036854775808\n", 0,
                "Hello world!\nWhat is your Name? Hello then, Ada\nHow old are you? You were born in 9.223372036854778e+18.\n",
                "warning: this difference of two exact integers does not fit a whole number the runtime can hold,"
                        + " so the answer is approximate from here on at examples/input_birth_year_concat_test.bas:5:19 [2112]\n");
    }

    // examples/join_convert_test.bas:3-13
    @Test
    void joinV01Golden() throws Exception {
        assertStdout("examples/join_convert_test.bas", JoinConvertTest::main);
    }

    // examples/join_convert_test.bas:5-8; src/eval.c:46599-46610
    @Test
    void joinV02SeparatorAndBinarySafeText() {
        assertEquals("", GbText.join(List.of(), ","));
        assertEquals("3", GbText.join(List.of(3), ","));
        assertEquals("1 2", GbText.join(List.of(1, 2)));
        assertEquals("a\0b-3", GbText.join(List.of("a\0b", 3), "-"));
    }

    // examples/join_convert_test.bas:1-2; src/eval.c:18767-18809
    @Test
    void joinV03RejectsAbsentOrCompoundElement() {
        for (Object invalid : List.of(Missing.NOTHING, Missing.UNKNOWN, Map.of("a", 2))) {
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                    () -> GbText.join(List.of(1, invalid), ","));
            assertTrue(error.getMessage().contains("element 1"));
        }
    }

    private static void goldenInput(String source, String input, Program program) throws Exception {
        assertStdout(source, args -> {
            ByteArrayOutputStream diagnostics = new ByteArrayOutputStream();
            assertEquals(0, program.run(new ByteArrayInputStream(utf8(input)), System.out,
                    new PrintStream(diagnostics, false, StandardCharsets.UTF_8)));
            assertEquals("", diagnostics.toString(StandardCharsets.UTF_8));
        });
    }

    private static void assertRun(Program program, String input, int status, String stdout, String stderr) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ByteArrayOutputStream diagnostics = new ByteArrayOutputStream();
        assertEquals(status, program.run(new ByteArrayInputStream(utf8(input)),
                new PrintStream(output, false, StandardCharsets.UTF_8),
                new PrintStream(diagnostics, false, StandardCharsets.UTF_8)));
        assertArrayEquals(utf8(stdout), output.toByteArray());
        assertArrayEquals(utf8(stderr), diagnostics.toByteArray());
    }

    private static byte[] utf8(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    private interface Program {
        int run(InputStream input, PrintStream out, PrintStream err);
    }
}
