package org.gbasic.migration.runtime;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

public final class GoldenTestSupport {
    private GoldenTestSupport() {}

    public static void assertStdout(String sourcePath, Consumer<String[]> main, String... args) throws IOException {
        if (!sourcePath.matches(".+\\.(?:bas|gbas|gb)")) {
            throw new IllegalArgumentException("Expected a gBASIC source path: " + sourcePath);
        }
        String sibling = sourcePath.substring(0, sourcePath.lastIndexOf('.')) + ".out";
        Path repo = Path.of(System.getProperty("gbasic.repo.root"));
        assertStdoutAgainst(repo.resolve(sibling), main, args);
    }

    public static synchronized void assertStdoutAgainst(Path golden, Consumer<String[]> main, String... args)
            throws IOException {
        byte[] expected = Files.readAllBytes(golden);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream previous = System.out;
        try (PrintStream capture = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            main.accept(args);
        } finally {
            System.setOut(previous);
        }
        assertArrayEquals(expected, bytes.toByteArray(), () -> "stdout differs from " + golden);
    }
}
