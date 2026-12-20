package org.gbasic.migration.examples;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

final class XmlExampleTestSupport {
    private XmlExampleTestSupport() {}

    static Path repoPath(String path) {
        return Path.of(System.getProperty("gbasic.repo.root")).resolve(path);
    }

    static String readFixture(String path) throws IOException {
        return Files.readString(repoPath(path), StandardCharsets.UTF_8);
    }

    static String capture(Program program) throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (var out = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            program.run(out);
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }

    @FunctionalInterface
    interface Program {
        void run(PrintStream out) throws IOException;
    }
}
