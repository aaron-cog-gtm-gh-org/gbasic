package org.gbasic.migration.examples;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Disabled;
import org.gbasic.migration.examples.automation_lab.Example01SalesDecline;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class AutomationLabMigrationTest {
    private static final Path ROOT = Path.of(System.getProperty("gbasic.repo.root")).normalize();

    @TempDir Path scratch;

    @Test void salesDecline() throws Exception {
        golden("examples/automation_lab/01_sales_decline.out", () -> Example01SalesDecline.main(new String[]{"ignored"}));
    }

    @Test void mdnaPanel() throws Exception {
        golden("examples/mdna_panel_test.out", () -> MdnaPanelTest.main(new String[]{"ignored"}));
    }

    @Test void mdnaPrepass() throws Exception {
        golden("examples/mdna_prepass_test.out", () -> MdnaPrepassTest.run(ROOT));
    }

    @Disabled("Pending PR #56: native read_lines emits [2132] after skipping each initial BOM")
    @Test void mdnaReadBom() throws Exception {
        mdnaReadEncoding(true, false);
    }

    @Disabled("Pending PR #56: native read_lines preserves invalid bytes for the HTML parser")
    @Test void mdnaReadInvalidUtf8() throws Exception {
        mdnaReadEncoding(false, true);
    }

    @Disabled("Pending PR #56: preserve invalid bytes after skipping BOM and emitting [2132]")
    @Test void mdnaReadBomAndInvalidUtf8() throws Exception {
        mdnaReadEncoding(true, true);
    }

    private void mdnaReadEncoding(boolean bom, boolean invalid) throws Exception {
        var filings = Path.of("examples/fixtures/edgar");
        var golden = Files.readAllBytes(ROOT.resolve("examples/mdna_prepass_test.out"));
        for (var years : List.of(List.of(2024), List.of(2025), List.of(2024, 2025))) {
            Files.createDirectories(scratch.resolve(filings));
            var warnings = new StringBuilder();
            for (int year : List.of(2024, 2025)) {
                Path filing = filings.resolve("tenk_crox_" + year + "_sample.htm");
                var data = new ByteArrayOutputStream();
                if (years.contains(year)) {
                    if (bom) {
                        data.writeBytes(new byte[]{(byte) 0xef, (byte) 0xbb, (byte) 0xbf});
                        warnings.append("warning: read_lines: the text begins with a UTF-8 byte-order mark "
                                + "(EF BB BF, written by Windows tools before the first character); it was skipped at "
                                + "examples/mdna_prepass_test.bas:").append(year == 2024 ? 10 : 11).append(":5 [2132]\n");
                    }
                    if (invalid) data.write(0xff);
                }
                data.writeBytes(Files.readAllBytes(ROOT.resolve(filing)));
                Files.write(scratch.resolve(filing), data.toByteArray());
            }
            assertEquals(0, run(MdnaPrepassTest.class, scratch), years.toString());
            assertArrayEquals(golden, Files.readAllBytes(scratch.resolve("stdout")), years.toString());
            assertEquals(warnings.toString(), Files.readString(scratch.resolve("stderr")), years.toString());
        }
    }

    @Test void missingFirstMdnaFixtureRefusesBeforePrinting() throws Exception {
        assertEquals(1, run(MdnaPrepassTest.class, scratch));
        assertEquals(0, Files.size(scratch.resolve("stdout")));
        assertEquals("runtime error at examples/mdna_prepass_test.bas:10:5: could not read file: "
                + "examples/fixtures/edgar/tenk_crox_2024_sample.htm (No such file or directory)\n",
                Files.readString(scratch.resolve("stderr")));
        PrintStream prior = System.err;
        try (var capture = new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            assertFalse(MdnaPrepassTest.run(scratch));
        } finally {
            System.setErr(prior);
        }
    }

    @TestFactory Stream<DynamicTest> mdnaReadDiagnostics() {
        return Stream.of(2024, 2025).flatMap(year -> Stream.of("missing", "directory", "denied", "empty")
                .map(mode -> DynamicTest.dynamicTest(year + " " + mode, () -> compareReadFailure(year, mode))));
    }

    @Test void emptyCurrentFilingAfterTrackedPriorReportsLastHtmlError() throws Exception {
        Path fixtures = Files.createDirectories(scratch.resolve("examples/fixtures/edgar"));
        String prior = "tenk_crox_2024_sample.htm";
        Files.copy(ROOT.resolve("examples/fixtures/edgar").resolve(prior), fixtures.resolve(prior));
        Files.createFile(fixtures.resolve("tenk_crox_2025_sample.htm"));
        assertEquals(1, run(MdnaPrepassTest.class, scratch));
        assertEquals(0, Files.size(scratch.resolve("stdout")));
        assertEquals("runtime error at examples/../stdlib/mdna.bas:33:9: "
                        + "xml: Tag ix:nonfraction invalid (line 8, column 2279194)\n",
                Files.readString(scratch.resolve("stderr")));
    }

    @TestFactory Stream<DynamicTest> mdnaHtmlDiagnostics() {
        return Stream.of("no root", "nesting limit").map(mode -> DynamicTest.dynamicTest(mode, () -> {
            Path fixtures = Files.createDirectories(scratch.resolve("examples/fixtures/edgar"));
            boolean noRoot = mode.equals("no root");
            Files.writeString(fixtures.resolve("tenk_crox_2024_sample.htm"),
                    noRoot ? "<!--probe-->" : "<div>".repeat(300) + "x" + "</div>".repeat(300));
            assertEquals(1, run(MdnaPrepassTest.class, scratch));
            assertEquals(0, Files.size(scratch.resolve("stdout")));
            assertEquals("runtime error at examples/../stdlib/mdna.bas:33:9: xml: "
                            + (noRoot ? "HTML document has no root element" : "maximum nesting depth (256) exceeded") + "\n",
                    Files.readString(scratch.resolve("stderr")));
        }));
    }

    private void compareReadFailure(int year, String mode) throws Exception {
        Path work = Files.createDirectory(scratch.resolve(year + "-" + mode));
        Path fixtures = Files.createDirectories(work.resolve("examples/fixtures/edgar"));
        Path input = fixtures.resolve("tenk_crox_" + year + "_sample.htm");
        if (year == 2025) Files.writeString(fixtures.resolve("tenk_crox_2024_sample.htm"),
                "<html><body>test filing</body></html>\n");
        String expected = switch (mode) {
            case "missing" -> "No such file or directory";
            case "directory" -> {
                Files.createDirectory(input);
                yield "Is a directory";
            }
            case "denied" -> {
                assumeTrue(Files.getFileStore(fixtures).supportsFileAttributeView("posix"));
                Files.createFile(input, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("---------")));
                assumeFalse(Files.isReadable(input), "process can bypass POSIX permissions");
                yield "Permission denied";
            }
            case "empty" -> {
                Files.createFile(input);
                yield "";
            }
            default -> throw new IllegalArgumentException(mode);
        };
        assertEquals(1, run(MdnaPrepassTest.class, work));
        assertEquals(0, Files.size(scratch.resolve("stdout")));
        String diagnostic = mode.equals("empty")
                ? "runtime error at examples/../stdlib/mdna.bas:33:9: xml: could not parse HTML\n"
                : "runtime error at examples/mdna_prepass_test.bas:" + (year == 2024 ? 10 : 11)
                    + ":5: could not read file: examples/fixtures/edgar/" + input.getFileName() + " (" + expected + ")\n";
        assertEquals(diagnostic, Files.readString(scratch.resolve("stderr")));
    }

    private void golden(String golden, Runnable run) throws Exception {
        var out = new ByteArrayOutputStream();
        var err = new ByteArrayOutputStream();
        PrintStream stdout = System.out, stderr = System.err;
        try (var output = new PrintStream(out, true, StandardCharsets.UTF_8);
             var errors = new PrintStream(err, true, StandardCharsets.UTF_8)) {
            System.setOut(output);
            System.setErr(errors);
            run.run();
        } finally {
            System.setOut(stdout);
            System.setErr(stderr);
        }
        assertEquals(0, err.size());
        assertArrayEquals(Files.readAllBytes(ROOT.resolve(golden)), out.toByteArray());
    }

    private int run(Class<?> entry, Path dir) throws IOException, InterruptedException {
        var builder = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", ROOT.resolve("java/target/classes").toString(), entry.getName(), "ignored")
                .directory(dir.toFile())
                .redirectOutput(scratch.resolve("stdout").toFile())
                .redirectError(scratch.resolve("stderr").toFile());
        builder.environment().remove("JDK_JAVA_OPTIONS");
        return builder.start().waitFor();
    }
}
