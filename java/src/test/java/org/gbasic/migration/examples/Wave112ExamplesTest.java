package org.gbasic.migration.examples;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Wave112ExamplesTest {
    @TempDir Path temp;

    @Test
    void mxtV01MatrixGoldenIncludingSingularCase() throws Exception {
        GoldenTestSupport.assertStdout("examples/matrix_test.bas", MatrixTest::main);
    }

    @Test
    void sftV01FrameGolden() throws Exception {
        GoldenTestSupport.assertStdout("examples/stats_frame_test.bas", args -> {
            try {
                Files.createDirectory(temp.resolve("examples"));
                StatsFrameTest.run(temp, System.out, new PrintStream(new ByteArrayOutputStream()));
            } catch (IOException failure) {
                throw new AssertionError(failure);
            }
        });
    }

    @Test
    void sftV02BothTemporaryFilesAreRemoved() throws Exception {
        Path examples = Files.createDirectory(temp.resolve("examples"));
        try (PrintStream output = new PrintStream(new ByteArrayOutputStream())) {
            StatsFrameTest.run(temp, output, output);
        }
        assertFalse(Files.exists(examples.resolve("tmp_frame_in.csv")));
        assertFalse(Files.exists(examples.resolve("tmp_frame_out.csv")));
    }

    @Test
    void o13V01OwnershipGolden() throws Exception {
        Path repo = Path.of(System.getProperty("gbasic.repo.root"));
        GoldenTestSupport.assertStdout("examples/ownership_13f_test.bas", args -> {
            try {
                Ownership13FTest.run(repo, System.out);
            } catch (IOException failure) {
                throw new AssertionError(failure);
            }
        });
    }

    @Test
    void o13V02FirstMatchOrMinusOne() {
        var keys = List.of("ABC", "ABC", "DEF");
        assertEquals(0, Ownership13FTest.ownershipIndex(keys, "ABC"));
        assertEquals(-1, Ownership13FTest.ownershipIndex(keys, "XYZ"));
    }

    @Test
    void sftV01CliReportsBothDiscardedResults() throws Exception {
        Files.createDirectory(temp.resolve("examples"));
        Run result = invoke(StatsFrameTest.class);
        assertEquals(0, result.status());
        assertEquals(discardWarning("write_csv", 79) + discardWarning("show", 88), result.stderr());
    }

    @Test
    void sftV03MissingExamplesParentFailsWhenWritingCsv() throws Exception {
        Run result = invoke(StatsFrameTest.class);
        assertEquals(1, result.status());
        assertTrue(result.stdout().endsWith("join {\"id\":[2,3,3],\"name\":[\"Bob\",\"Cy\",\"Cy\"],"
                + "\"score\":[88,90,91]}\n"));
        assertEquals("runtime error at examples/stats_frame_test.bas:71:5: could not write file: "
                + "examples/tmp_frame_in.csv (No such file or directory)\n", result.stderr());
    }

    @Test
    void o13V03MissingFirstFixtureFailsBeforeOutput() throws Exception {
        Run result = invoke(Ownership13FTest.class);
        assertEquals(1, result.status());
        assertEquals("", result.stdout());
        assertEquals("runtime error at examples/../stdlib/ownership.bas:59:9: xml.reader: could not open "
                + "'examples/fixtures/edgar/f13_infotable_2026q1_sample.xml' as XML\n", result.stderr());
    }

    private Run invoke(Class<?> main) throws IOException, InterruptedException {
        var classpath = Path.of(System.getProperty("gbasic.repo.root")).resolve("java/target/classes").toAbsolutePath();
        var java = Path.of(System.getProperty("java.home")).resolve("bin/java");
        var stdout = temp.resolve("stdout");
        var stderr = temp.resolve("stderr");
        var builder = new ProcessBuilder(java.toString(), "-cp", classpath.toString(), main.getName())
                .directory(temp.toFile()).redirectOutput(stdout.toFile()).redirectError(stderr.toFile());
        builder.environment().remove("JDK_JAVA_OPTIONS");
        int status = builder.start().waitFor();
        return new Run(status, Files.readString(stdout, StandardCharsets.UTF_8),
                Files.readString(stderr, StandardCharsets.UTF_8));
    }

    private static String discardWarning(String name, int line) {
        return "warning: the result of '" + name + "' is discarded; a function that updates "
                + "a value it was given changes its own copy and returns it, so dropping the result loses the update"
                + " (assign it, or end a function called for its effects with `return nothing`) at "
                + "examples/stats_frame_test.bas:" + line + ":5 [2101]\n";
    }

    private record Run(int status, String stdout, String stderr) {}
}
