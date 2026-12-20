package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint.Missing;
import org.gbasic.migration.runtime.GbPrototype;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.concurrent.atomic.AtomicInteger;

import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PrototypeArraysRecordsParityTest {
    @Test
    void countV01Golden() throws IOException {
        assertStdout("examples/count_builtin_test.bas", CountBuiltinTest::main);
    }

    @Test
    void countV02ByteCountAndUnsupportedType() {
        // examples/count_builtin_test.bas:1-6; src/eval.c:44362-44387
        assertEquals(6, CountBuiltinTest.count("é😀"));
        assertEquals(2, CountBuiltinTest.count("ab\0cd"));
        assertThrows(IllegalArgumentException.class, () -> CountBuiltinTest.count(1));
    }

    @Test
    void dynamicRecordV01Golden() throws IOException {
        assertStdout("examples/dynamic_record_access_test.bas", DynamicRecordAccessTest::main);
    }

    @Test
    void dynamicRecordV02CaseSensitiveInsertionInSelectedSlot() {
        // examples/dynamic_record_access_test.bas:11-27
        Map<String, Object> hall = new LinkedHashMap<>(Map.of("north", 2));
        Map<String, Object> cellar = new LinkedHashMap<>(Map.of("north", 0));
        List<Map<String, Object>> rooms = List.of(hall, cellar);
        assertEquals(Missing.UNKNOWN, DynamicRecordAccessTest.readKey(cellar, "North"));
        DynamicRecordAccessTest.writeRoomKey(rooms, 1, "North", 5);
        assertEquals(5, DynamicRecordAccessTest.readKey(cellar, "North"));
        assertEquals(0, DynamicRecordAccessTest.readKey(cellar, "north"));
        assertEquals(Missing.UNKNOWN, DynamicRecordAccessTest.readKey(hall, "North"));
    }

    @Test
    void builtinProbeV01Golden() throws IOException {
        assertStdout("examples/has_builtin_test.bas", HasBuiltinTest::main, "ignored");
    }

    @Test
    void builtinProbeV02MissingDispatchNamesAndFallback() {
        // examples/has_builtin_test.bas:6-11,17-23,38-44
        String transcript = stdout(out -> HasBuiltinTest.run(out,
                name -> HasBuiltinTest.sourceHasBuiltin(name)
                        && !List.of("file_type", "read", "folders").contains(name)));
        assertTrue(transcript.startsWith("-- names from the parser registry\nfalse\n"));
        assertTrue(transcript.contains("MISSING: read\nMISSING: folders\nall present\n"));
        assertTrue(transcript.endsWith("released interpreter: fallback path\n"));
        assertFalse(transcript.contains("new interpreter:"));
    }

    @Test
    void builtinProbeV03ExactNamesOnly() {
        // examples/has_builtin_test.bas:7,28,33; src/builtins.c:289-294,369-377
        assertTrue(HasBuiltinTest.sourceHasBuiltin("file_type"));
        assertFalse(HasBuiltinTest.sourceHasBuiltin("FILE_TYPE"));
        assertFalse(HasBuiltinTest.sourceHasBuiltin("bytes"));
        assertFalse(HasBuiltinTest.sourceHasBuiltin("listen"));
    }

    @Test
    void keywordFieldV01Golden() throws IOException {
        assertStdout("examples/keyword_field_test.bas", KeywordFieldTest::main, "ignored");
    }

    @Test
    void keywordFieldV02FalseConditionIsSilent() {
        // examples/keyword_field_test.bas:29-31
        assertEquals("", stdout(out -> KeywordFieldTest.printControlFlow(out, 1, 2)));
    }

    @Test
    void nestedArrayV01Golden() throws IOException {
        assertStdout("examples/nested_array_mutation_test.bas", NestedArrayMutationTest::main);
    }

    @Test
    void nestedArrayV02RegistrationAndEachMutationNotifyOnce() {
        // examples/nested_array_mutation_test.bas:1-17
        var state = new NestedArrayMutationTest.State("first");
        assertEquals(1, state.changes());
        state.append("second");
        assertEquals(2, state.changes());
        assertEquals("first", state.takeFirst());
        assertEquals(3, state.changes());
        assertEquals(1, state.size());
        assertEquals("second", state.itemAt(0));
    }

    @Test
    void nestedLvalueV01Golden() throws IOException {
        assertStdout("examples/nested_lvalue_test.bas", NestedLvalueTest::main);
    }

    @Test
    void nestedLvalueV02VisitBranchAndTrimLens() {
        // examples/nested_lvalue_test.bas:14-17,30-31
        assertEquals("", stdout(out -> NestedLvalueTest.printVisit(out, false)));
        assertEquals("visited\n", stdout(out -> NestedLvalueTest.printVisit(out, true)));
        assertEquals("gold \t key", NestedLvalueTest.trimmed("\t gold \t key \n"));
    }

    @Test
    void constructorDepthV01Golden() throws IOException {
        assertStdout("examples/pbi_constructor_depth_test.bas", PbiConstructorDepthTest::main);
    }

    @Test
    void constructorDepthV02LookupAndCheckBranches() {
        // examples/pbi_constructor_depth_test.bas:54-67
        var record = new GbPrototype().put("built", 1);
        assertEquals(1, PbiConstructorDepthTest.fieldOr(record, "built", -1));
        assertEquals(-1, PbiConstructorDepthTest.fieldOr(record, "assembled", -1));
        assertEquals("ok   applied\nMISMATCH repeated: got 2, want 1\n", stdout(out -> {
            PbiConstructorDepthTest.check(out, "applied", 1, 1);
            PbiConstructorDepthTest.check(out, "repeated", 2, 1);
        }));
    }

    @Test
    void cowV01Golden() throws IOException {
        assertStdout("examples/pbi_cow_test.bas", PbiCowTest::main);
    }

    @Test
    void cowV02IndependentCopiesAndBidirectionalLink() {
        // examples/pbi_cow_test.bas:5-43
        var original = new GbPrototype().put("inner", new GbPrototype().put("n", 1))
                .put("tags", new ArrayList<>(List.of("x"))).link("box", "old");
        var copy = original.copy();
        copy.get("inner", GbPrototype.class).put("n", 99);
        copy.append("tags", "y");
        assertEquals(1, original.get("inner", GbPrototype.class).get("n"));
        assertEquals(List.of("x"), original.get("tags"));
        var instance = original.derive();
        original.put("box", "first");
        assertEquals("first", instance.get("box"));
        instance.put("box", "second");
        assertEquals("second", original.get("box"));
    }

    @Test
    void deriveV01Golden() throws IOException {
        assertStdout("examples/pbi_derive_test.bas", PbiDeriveTest::main);
    }

    @Test
    void deriveV02ResetRunsBeforeFreshOverridesAndRecurs() {
        // examples/pbi_derive_test.bas:2-17,24-48; src/eval.c:50094-50157
        var resets = new AtomicInteger();
        var account = new GbPrototype().reset("id", 0, resets::incrementAndGet)
                .link("bank", "Shared Bank").exclude("scratch", "temp");
        var instance = account.derive(() -> {
            assertEquals(1, resets.get());
            return new GbPrototype().put("id", 42).put("bank", "Local Bank");
        });
        assertEquals(42, instance.get("id"));
        assertEquals(0, account.get("id"));
        assertFalse(instance.has("scratch"));
        assertTrue(account.has("scratch"));
        instance.put("bank", "Another Bank");
        assertEquals("Shared Bank", account.get("bank"));
        var container = new GbPrototype().put("account", account.derive());
        assertEquals(3, container.derive().get("account", GbPrototype.class).get("id"));
        assertEquals(2, container.get("account", GbPrototype.class).get("id"));
    }

    private static String stdout(Consumer<PrintStream> run) {
        var bytes = new ByteArrayOutputStream();
        try (var out = new PrintStream(bytes, false, StandardCharsets.UTF_8)) {
            run.accept(out);
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }
}
