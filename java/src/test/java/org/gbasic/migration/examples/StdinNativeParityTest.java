package org.gbasic.migration.examples;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StdinNativeParityTest {
    @TempDir
    Path scratch;

    static Stream<Arguments> captures() throws Exception {
        try (var reader = new BufferedReader(new InputStreamReader(
                StdinNativeParityTest.class.getResourceAsStream("/stdin-native.tsv"), StandardCharsets.US_ASCII))) {
            return reader.lines().skip(1).map(line -> {
                var fields = line.split("\t", -1);
                var decoder = Base64.getDecoder();
                return Arguments.of(fields[0], fields[1], decoder.decode(fields[2]), Integer.parseInt(fields[5]),
                        decoder.decode(fields[3]), decoder.decode(fields[4]));
            }).toList().stream();
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("captures")
    void matchesNative(String name, String program, byte[] stdin, int status, byte[] stdout, byte[] stderr)
            throws Exception {
        var executable = Path.of(System.getProperty("java.home"), "bin", "java");
        var classes = Path.of(System.getProperty("gbasic.repo.root"), "java", "target", "classes").toAbsolutePath();
        var output = scratch.resolve("stdout");
        var errors = scratch.resolve("stderr");
        var builder = new ProcessBuilder(executable.toString(), "-cp", classes.toString(), program)
                .directory(scratch.toFile())
                .redirectInput(Files.write(scratch.resolve("stdin"), stdin).toFile())
                .redirectOutput(output.toFile())
                .redirectError(errors.toFile());
        for (String key : List.of("JDK_JAVA_OPTIONS", "JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS")) {
            builder.environment().remove(key);
        }
        var process = builder.start();
        try {
            assertTrue(process.waitFor(5, TimeUnit.SECONDS), name);
            assertArrayEquals(stdout, Files.readAllBytes(output), "stdout");
            assertArrayEquals(stderr, Files.readAllBytes(errors), "stderr");
            assertEquals(status, process.exitValue());
        } finally {
            process.destroyForcibly();
        }
    }
}
