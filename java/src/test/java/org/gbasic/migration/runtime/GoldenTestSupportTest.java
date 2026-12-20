package org.gbasic.migration.runtime;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class GoldenTestSupportTest {
    @TempDir Path tmp;

    @Test
    void comparesEveryByteAndRestoresStdout() throws IOException {
        Path golden = tmp.resolve("fixture.out");
        Files.writeString(golden, "é\0\n");
        PrintStream stdout = System.out;

        GoldenTestSupport.assertStdoutAgainst(golden, GoldenTestSupportTest::fixtureMain, "é\0");
        assertThrows(AssertionError.class,
                () -> GoldenTestSupport.assertStdoutAgainst(golden, GoldenTestSupportTest::fixtureMain, "é"));
        assertSame(stdout, System.out);
        assertThrows(IllegalStateException.class,
                () -> GoldenTestSupport.assertStdoutAgainst(golden, args -> { throw new IllegalStateException(); }));
        assertSame(stdout, System.out);
    }

    @Test
    void usesOriginalSiblingAndDoesNotSilentlyAcceptMissingOracle() throws IOException {
        GoldenTestSupport.assertStdout("examples/print_parens_test.gbas", args -> {
            try {
                System.out.write(Files.readAllBytes(Path.of(System.getProperty("gbasic.repo.root"),
                        "examples", "print_parens_test.out")));
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        });
        assertThrows(IOException.class, () -> GoldenTestSupport.assertStdout("missing/example.gb", args -> {}));
        assertThrows(IllegalArgumentException.class, () -> GoldenTestSupport.assertStdout("sample.txt", args -> {}));
    }

    private static void fixtureMain(String[] args) {
        GbPrint.print(args[0]);
    }
}
