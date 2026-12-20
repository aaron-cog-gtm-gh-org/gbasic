package org.gbasic.migration.examples;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.gbasic.migration.runtime.GbNumber;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GbNumber.integer;
import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

class ScopeFunctionsTest {
    @Test
    void mtV01MethodGolden() throws IOException {
        assertStdout("examples/method_test.bas", MethodTest::main);
    }

    @Test
    void mtV02DepositWritesToReceiver() {
        // examples/method_test.bas:6–20
        var account = new MethodTest.Account("checking", integer(0));
        assertEquals("100", account.deposit(integer(100), this::unexpectedWarning).toString());
        assertEquals("150", account.deposit(integer(50), this::unexpectedWarning).toString());
        assertEquals("checking: 150", account.describe());
        assertEquals("150", account.balance().toString());
    }

    @Test
    void mtV03FieldValuesSelectDifferentMethods() {
        // examples/method_test.bas:23–32
        var a = new MethodTest.Speaker("Hello", MethodTest::loud);
        var b = new MethodTest.Speaker("Hello", MethodTest::soft);
        assertEquals("HELLO", a.say());
        assertEquals("hello", b.say());
    }

    @Test
    void mtV04NestedCallUsesItsOwnReceiver() {
        // examples/method_test.bas:35–43
        var x = new MethodTest.Outer("X");
        assertEquals("X/Y", x.outer(new MethodTest.Inner("Y")));
    }

    @Test
    void mtV05MethodAssignmentsHonorLinkAndCopy() {
        // examples/method_test.bas:47–65
        var shared = new MethodTest.LinkedBox("old");
        var s1 = shared.instantiate();
        var s2 = shared.instantiate();
        s1.setbox("new");
        assertEquals("new", s1.box());
        assertEquals("new", s2.box());

        var proto = new MethodTest.CopiedName("orig");
        var p1 = proto.instantiate();
        var p2 = proto.instantiate();
        p1.setname("changed");
        assertEquals("changed", p1.name());
        assertEquals("orig", p2.name());
    }

    @Test
    void pgV01ProgramGolden() throws IOException {
        assertStdout("examples/program_test.bas", ProgramTest::main);
    }

    @Test
    void pgV02ProgramDoesNotReadCliArguments() throws IOException {
        // examples/program_test.bas:1–3
        assertStdout("examples/program_test.bas", ProgramTest::main, "ignored", "");
    }

    @Test
    void qfV01QualifiedFunctionGolden() throws IOException {
        assertStdout("examples/qualified_function_test.bas", QualifiedFunctionTest::main);
    }

    @Test
    void qfV02NamespacesRetainDistinctAddFunctions() {
        // examples/qualified_function_test.bas:1–11,17–18
        assertEquals("-2", QualifiedFunctionTest.MathLibrary.add(
                integer(-2), integer(0), this::unexpectedWarning).toString());
        assertEquals("98", QualifiedFunctionTest.WeirdMathLibrary.add(
                integer(-2), integer(0), this::unexpectedWarning).toString());
    }

    @Test
    void qmV01QualifiedModifierGolden() throws IOException {
        assertStdout("examples/qualified_modifier_test.bas", QualifiedModifierTest::main);
    }

    @Test
    void qmV02BothModifiersMatchExactText() {
        // examples/qualified_modifier_test.bas:2–10,19–25
        assertEquals("text match\nstrict match\n", modifierOutput("joe", "joe"));
    }

    @Test
    void qmV03NeitherModifierMatchesDifferentText() {
        // examples/qualified_modifier_test.bas:2–10,19–25
        assertEquals("", modifierOutput("Jo", "joe"));
    }

    @Test
    void rlV01OwnLinesGolden() throws IOException {
        assertStdout("examples/renamed_own_lines_test.bas", RenamedOwnLinesTest::main);
    }

    @Test
    void rlV02OwnLinesPreservesEmptySegmentsAndCarriageReturns() {
        // examples/renamed_own_lines_test.bas:2–4; src/eval.c:18713–18728
        assertEquals(List.of("", "a\r", "", ""), RenamedOwnLinesTest.lines("\na\r\n\n"));
        assertEquals(List.of(""), RenamedOwnLinesTest.lines(""));
    }

    @Test
    void usV01UseGolden() throws IOException {
        assertStdout("examples/use_test.bas", UseTest::main);
    }

    @Test
    void usV02UseResolvesTheSumAndAssignmentTransform() {
        // examples/use_test.bas:1–11,14–20
        GbNumber sum = UseTest.MathLibrary.add(integer(-2), integer(0), this::unexpectedWarning);
        assertEquals("-2", sum.toString());
        assertEquals("ABC 1!", UseTest.shout("aBc 1!"));
    }

    private static String modifierOutput(String left, String right) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            QualifiedModifierTest.printMatches(out, left, right);
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }

    private void unexpectedWarning(int code) {
        fail("Unexpected gBASIC warning " + code);
    }
}
