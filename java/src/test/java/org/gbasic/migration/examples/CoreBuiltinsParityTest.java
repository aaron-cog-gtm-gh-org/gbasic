package org.gbasic.migration.examples;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.gbasic.migration.runtime.GbNumber;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.gbasic.migration.examples.StatsTest.integers;
import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdoutAgainst;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class CoreBuiltinsParityTest {
    @TempDir
    Path directory;

    @Test
    void argsV01Golden() throws IOException {
        assertStdout("examples/args_test.bas", ArgsTest::main);
    }

    @Test
    void argsV02PreservesEmptyFirstArgumentAndOrder() throws IOException {
        // examples/args_test.bas:4–12
        assertBranchStdout("argc: 2\nfirst: \narg: \narg: two words\n", ArgsTest::main, "", "two words");
    }

    @Test
    void builtinV01Golden() throws IOException {
        assertStdout("examples/builtin_test.bas", BuiltinTest::main);
    }

    @Test
    void builtinV02DoesNotUseArguments() throws IOException {
        assertStdout("examples/builtin_test.bas", BuiltinTest::main, "ignored");
    }

    @Test
    void envV01Golden() throws IOException, InterruptedException {
        // tests/run_examples.sh:30–31 controls the native golden's environment.
        assertStdout("examples/env_builtin_test.bas",
                args -> EnvBuiltinTest.run(Map.of("GBASIC_ENV_TEST_VALUE", "configured")::get));

        Path java = Path.of(System.getProperty("java.home"), "bin", "java");
        Path classpath = Path.of("target", "classes").toAbsolutePath();
        ProcessBuilder builder = new ProcessBuilder(java.toString(), "-cp", classpath.toString(),
                EnvBuiltinTest.class.getName());
        builder.environment().remove("JDK_JAVA_OPTIONS");
        builder.environment().remove("JAVA_TOOL_OPTIONS");
        builder.environment().remove("_JAVA_OPTIONS");
        builder.environment().put("GBASIC_ENV_TEST_VALUE", "configured");
        builder.environment().remove("GBASIC_ENV_TEST_MISSING");
        Process process = builder.start();
        byte[] stdout = process.getInputStream().readAllBytes();
        byte[] stderr = process.getErrorStream().readAllBytes();
        assertEquals(0, process.waitFor());
        Path golden = Path.of(System.getProperty("gbasic.repo.root"), "examples", "env_builtin_test.out");
        assertArrayEquals(Files.readAllBytes(golden), stdout);
        assertArrayEquals(new byte[0], stderr);
    }

    @Test
    void envV02DistinguishesUnsetValueAndPresentEmptyProbe() throws IOException {
        // examples/env_builtin_test.bas:2–3
        assertBranchStdout("unknown\nfalse\n",
                args -> EnvBuiltinTest.run(Map.of("GBASIC_ENV_TEST_MISSING", "")::get));
    }

    @Test
    void envV03PrintsSetEmptyValue() throws IOException {
        // examples/env_builtin_test.bas:2–3
        assertBranchStdout("\ntrue\n",
                args -> EnvBuiltinTest.run(Map.of("GBASIC_ENV_TEST_VALUE", "")::get));
    }

    @Test
    void modConcatMergeV01Golden() throws IOException {
        assertStdout("examples/mod_concat_merge_test.bas", ModConcatMergeTest::main);
    }

    @Test
    void modConcatMergeV02UsesExactRemainderForLargeIntegers() {
        // examples/mod_concat_merge_test.bas:9–13; src/eval.c:44959–45023
        GbNumber remainder = ModConcatMergeTest.mod(GbNumber.integer(9007199254740993L), GbNumber.integer(2));
        assertEquals(GbNumber.Kind.INTEGER, remainder.kind());
        assertEquals(1L, remainder.exactValue().longValueExact());
    }

    @Test
    void modConcatMergeV03CopiesOuterContainersAndReplacesNestedField() {
        // examples/mod_concat_merge_test.bas:15–38; src/eval.c:45213–45283
        List<Integer> empty = List.of();
        List<Integer> copy = ModConcatMergeTest.concat(empty);
        assertEquals(empty, copy);
        assertNotSame(empty, copy);

        Map<String, Object> original = new LinkedHashMap<>();
        original.put("a", Map.of("x", 1));
        original.put("b", 2);
        Map<String, Object> merged = ModConcatMergeTest.merge(original, Map.of("a", Map.of("y", 3), "c", 4));
        assertEquals(List.of("a", "b", "c"), List.copyOf(merged.keySet()));
        assertEquals(Map.of("a", Map.of("y", 3), "b", 2, "c", 4), merged);
        assertEquals(Map.of("a", Map.of("x", 1), "b", 2), original);
    }

    @Test
    void reflectV01Golden() throws IOException {
        assertStdout("examples/reflect_test.bas", ReflectTest::main);
    }

    @Test
    void reflectV02SortsNamesAndUsesCaseSensitiveLookup() {
        // examples/reflect_test.bas:13–18, 28–31, 73–78
        Map<String, Object> scope = Map.of("z", 1, "A", 2);
        assertEquals(List.of("A", "z"), ReflectTest.variables(scope));
        assertEquals(2, ReflectTest.get(scope, "A"));
        ReflectTest.ReflectionError error =
                assertThrows(ReflectTest.ReflectionError.class, () -> ReflectTest.get(scope, "a"));
        assertEquals("reflect.get: unknown variable: a", error.getMessage());
    }

    @Test
    void reflectV03TraversesPreAssignmentValueAndCountsUtf8Bytes() {
        // examples/reflect_test.bas:35–50, 60–69; src/eval.c:38248–38329
        Map<String, Object> initial = Map.of();
        Map<String, Object> replacement = Map.of("self", initial);
        assertEquals(0, ReflectTest.count(ReflectTest.field(replacement, "self")));
        assertEquals(2, ReflectTest.count("é"));
        assertThrows(ReflectTest.ReflectionError.class, () -> ReflectTest.element(List.of(true, false), -1));
        assertTrue(ReflectTest.serializable(replacement));
    }

    @Test
    void statsV01Golden() throws IOException {
        assertStdout("examples/stats_test.bas", StatsTest::main);
    }

    @Test
    void statsV02QuantilePreservesExactPicksButNotInterpolations() {
        // examples/stats_test.bas:27–30; src/eval.c:45607–45674
        GbNumber[] values = integers(9007199254740993L, 9007199254740992L);
        assertEquals(9007199254740992L, StatsTest.quantile(values, 0).exactValue().longValueExact());
        assertEquals(GbNumber.Kind.INEXACT, StatsTest.quantile(values, 0.5).kind());
        assertEquals(9007199254740993L, StatsTest.quantile(values, 1).exactValue().longValueExact());
    }

    @Test
    void statsV03RefusesUndefinedStatistics() {
        // examples/stats_test.bas:8–11, 27–32; src/eval.c:45607–45731,47764–47869
        GbNumber[] singleton = integers(1);
        GbNumber[] constant = integers(1, 1);
        GbNumber[] varying = integers(1, 2);
        assertThrows(IllegalArgumentException.class, () -> StatsTest.mean(integers()));
        assertThrows(IllegalArgumentException.class, () -> StatsTest.moments(singleton).variance(true));
        assertEquals(0.0, StatsTest.moments(singleton).variance(false));
        assertThrows(IllegalArgumentException.class, () -> StatsTest.moments(constant).skewness());
        assertThrows(IllegalArgumentException.class, () -> StatsTest.quantile(varying, 1.1));
        assertThrows(IllegalArgumentException.class, () -> StatsTest.pairs(singleton, varying));
        assertThrows(IllegalArgumentException.class, () -> StatsTest.pairs(constant, varying).correlation());
    }

    private void assertBranchStdout(String expected, Consumer<String[]> main, String... args) throws IOException {
        Path golden = Files.writeString(directory.resolve("stdout.out"), expected, StandardCharsets.UTF_8);
        assertStdoutAgainst(golden, main, args);
    }
}
