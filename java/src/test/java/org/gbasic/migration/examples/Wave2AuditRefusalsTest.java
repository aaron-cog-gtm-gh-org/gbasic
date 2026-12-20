package org.gbasic.migration.examples;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.gbasic.migration.examples.acctexport.WorksplicerMonth;
import org.gbasic.migration.examples.edgar.MonitorAlerts;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbFs;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.stdlib.Acctexport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

class Wave2AuditRefusalsTest {
    private static final Path ROOT = GbFs.defaultBase().toAbsolutePath();
    private static final String FIXTURES = "examples/fixtures/ari_discover/";
    private static final String REPORT = FIXTURES + "01_branch_activity.rpt";
    private static final String INFER = "examples/ari_discover_infer.bas";
    private static final String PROFILE = "examples/ari_discover_profile.bas";
    private static final String REVIEW = "examples/ari_discover_review.bas";
    private static final String MONITOR = "examples/edgar/monitor_alerts.bas";
    private static final String ACCTEXPORT = "stdlib/acctexport.bas";
    private static final String SAVE_STDOUT = """
            valid: true
            general: batch worksplicer-2027-02, 13 files
              customers.csv  rows 1  sha256 f0cbc5e20b17
              invoices.csv  rows 1  sha256 ade7cc7e0b10
              invoice_lines.csv  rows 1  sha256 5642bfcd5df3
              credit_notes.csv  rows 0  sha256 8f2bfec82041
              credit_note_lines.csv  rows 0  sha256 64957b6fd8fc
              payments.csv  rows 1  sha256 b9457dce4f0a
              payment_allocations.csv  rows 1  sha256 f7b20ef36a03
              refunds.csv  rows 0  sha256 d73dba6e5e25
              fees.csv  rows 1  sha256 aa2e6da9ebb9
              payouts.csv  rows 1  sha256 7435b7f2757b
              payout_items.csv  rows 2  sha256 035863e4e2c4
              external_references.csv  rows 1  sha256 9b2b18fd9fcc
              README.txt  rows 0  sha256 1a404b8e6ead
              total invoices USD 147.00
              total payments USD 147.00
              total fees USD 4.56
              total payouts USD 142.44
            xero without mappings: acctexport.render: the profile 'xero.invoices' needs what the bundle cannot supply: mappings.ac...
            xero: xero_sales_invoices_001.csv, accepted losses: 1
            bank statement:
            Date,Amount,Payee,Description,Reference\r
            05/02/2027,142.44,Stripe,Payout from Stripe po_1Q,po_501\r

            """;
    private static final String PROFILE_STDOUT = """
            source: source
              physical lines   61   (%d bytes)
              blank            15
              content          40
              furniture        9   pages 2 (form feeds)
              row families     8
                   22  <IDENTIFIER> <TEXT> <TEXT> <DATE> <MONEY>
                    3  ACCT MEMBER NAME POSTED AMOUNT
                    3  <RULE>
                    3  BRANCH TOTAL <MONEY>
                    3  REMARKS
                    3  <TEXT> <TEXT> <TEXT> <TEXT> <TEXT>
                    2  BRANCH <NUMBER> <TEXT>
                    1  BRANCH <NUMBER> OLD MILL

            furniture: 9 lines over 2 pages, by form feeds
              offset 0  <WORD> <WORD> <WORD> <WORD> <NUMBER>
              offset 1  <WORD> <WORD> <WORD> <WORD> <WORD> <DATE> <NUMBER> <NUMBER>
              offset 2  <RULE>
              offset 3  <BLANK>
            """;

    @TempDir Path cwd;

    @Test
    void inferRejectsInvalidCountsAndStopsBeforePrintingForEmptyCorpus() throws Exception {
        for (String input : List.of("nonsense", "", "2 ")) {
            var fault = new Fault(1003, INFER, 20, 9, "number conversion failed: invalid numeric string");
            fault.check(() -> AriDiscoverInfer.run(cwd, new String[] {input}));
            assertCli(AriDiscoverInfer.class, 1, "", fault.stderr(), input);
        }
        copy(FIXTURES + "truth.json");
        for (String input : List.of("0", "-1", "NaN")) {
            var fault = new Fault(2000, "stdlib/ari_discover.bas", 951, 9, "ari_discover.profile_corpus: no sources");
            fault.check(() -> AriDiscoverInfer.run(cwd, new String[] {input}));
            assertCli(AriDiscoverInfer.class, 1, "", fault.stderr(), input);
        }
    }

    @Test
    void inferLocatesBothReadsAndMalformedTruth() throws Exception {
        var missingTruth = missing(INFER, 24, 5, FIXTURES + "truth.json");
        missingTruth.check(() -> AriDiscoverInfer.run(cwd, new String[0]));
        assertCli(AriDiscoverInfer.class, 1, "", missingTruth.stderr());
        copy(FIXTURES + "truth.json");
        var missingReport = missing(INFER, 30, 13, REPORT);
        missingReport.check(() -> AriDiscoverInfer.run(cwd, new String[0]));
        assertCli(AriDiscoverInfer.class, 1, "", missingReport.stderr());

        assertTruth("not JSON", new Fault(1003, INFER, 24, 5, "decode error: expected value at byte 0"));
        assertTruth("null", new Fault(1003, INFER, 28, 14, "field access expects a record"));
        assertTruth("{}", new Fault(1003, INFER, 28, 27, "unknown record field: sources"));
        assertTruth("{\"sources\":[3]}", new Fault(1003, INFER, 29, 27, "field access expects a record"));
        assertTruth("{\"sources\":[{\"id\":\"x\"}]}", new Fault(1003, INFER, 29, 45, "unknown record field: file"));
        assertTruth("{\"sources\":[{\"file\":\"none\"}]}", new Fault(1003, INFER, 30, 51, "unknown record field: id"));
        assertTruth("{\"sources\":[{\"file\":\"a\\u0000b\",\"id\":\"x\"}]}",
                new Fault(1004, INFER, 29, 13, "file modifier: a path cannot contain an interior NUL byte"));
        Files.writeString(cwd.resolve(FIXTURES + "truth.json"), "\ufeff{}");
        assertCli(AriDiscoverInfer.class, 1, "",
                "warning: decode: the text begins with a UTF-8 byte-order mark "
                        + "(EF BB BF, written by Windows tools before the first character); it was skipped at "
                        + INFER + ":24:5 [2132]\n"
                        + new Fault(1003, INFER, 28, 27, "unknown record field: sources").stderr());
    }

    @Test
    void inferUsesNativeFieldProjectionForArrayRootsAndRows() throws Exception {
        Files.createDirectories(cwd.resolve(FIXTURES));
        var empty = new Fault(2000, "stdlib/ari_discover.bas", 951, 9, "ari_discover.profile_corpus: no sources");
        for (String text : List.of("[]", "{\"sources\":[]}", "{\"sources\":{}}", "{\"sources\":\"\"}")) {
            assertTruth(text, empty, "1");
        }
        for (String text : List.of("true", "20", "\"str\"", "unknown")) {
            assertTruth(text, new Fault(1003, INFER, 28, 14, "field access expects a record"), "1");
        }
        assertTruth("[{}]", new Fault(1003, INFER, 29, 27, "field access expects a record"), "1");
        assertTruth("[{},null]", new Fault(1003, INFER, 28, 14,
                "projection `.sources` expects every element to be a record; element 1 is nothing"), "1");
        assertTruth("[[]]", new Fault(1003, INFER, 28, 14,
                "projection `.sources` expects every element to be a record; element 0 is an array"), "1");
        assertTruth("[{\"sources\":[3]}]", new Fault(1003, INFER, 29, 27,
                "projection `.file` expects every element to be a record; element 0 is a number"), "1");
        assertTruth("[{\"sources\":{\"id\":\"x\",\"file\":\"missing.rpt\"}}]",
                missing(INFER, 30, 13, FIXTURES + "missing.rpt"), "1");
        assertTruth("{\"sources\":[[{\"id\":\"x\",\"file\":\"missing.rpt\"}]]}",
                missing(INFER, 30, 13, FIXTURES + "[\"missing.rpt\"]"), "1");
    }

    @Test
    void inferDoesNotReplaceMalformedBytesInAProjectedFileName() throws Exception {
        Path truth = cwd.resolve(FIXTURES + "truth.json");
        Files.createDirectories(truth.getParent());
        byte[] raw = "{\"sources\":[{\"id\":\"x\",\"file\":\"missing~.rpt\"}]}".getBytes(StandardCharsets.UTF_8);
        raw[new String(raw, StandardCharsets.UTF_8).indexOf('~')] = (byte) 0xff;
        Files.write(truth, raw);
        byte[] stderr = missing(INFER, 30, 13, FIXTURES + "missing~.rpt").stderr().getBytes(StandardCharsets.UTF_8);
        stderr[new String(stderr, StandardCharsets.UTF_8).indexOf('~')] = (byte) 0xff;
        assertCliBytes(AriDiscoverInfer.class, 1, new byte[0], stderr, "1");
    }

    @Test
    void profileReadsRawTextIncludingBomAndMalformedUtf8() throws Exception {
        byte[] original = Files.readAllBytes(ROOT.resolve(REPORT));
        Path file = cwd.resolve(REPORT);
        Files.createDirectories(file.getParent());
        for (byte[] prefix : List.of(new byte[0], new byte[] {(byte) 0xff},
                new byte[] {(byte) 0xef, (byte) 0xbb, (byte) 0xbf, (byte) 0xff},
                new byte[] {(byte) 0xe2, (byte) 0x82})) {
            byte[] bytes = Arrays.copyOf(prefix, prefix.length + original.length);
            System.arraycopy(original, 0, bytes, prefix.length, original.length);
            Files.write(file, bytes);
            assertCli(AriDiscoverProfile.class, 0, PROFILE_STDOUT.formatted(2683 + prefix.length), "");
        }
    }

    @Test
    void profileLocatesMissingAndNonFilePaths() throws Exception {
        Files.createDirectory(cwd.resolve("somedir"));
        Files.writeString(cwd.resolve("parent"), "not a directory");
        for (var entry : Map.of("w2-missing.rpt", "No such file or directory", "", "No such file or directory",
                "somedir", "Is a directory", "parent/child", "Not a directory", "parent/", "Not a directory").entrySet()) {
            String file = entry.getKey();
            var fault = new Fault(1004, PROFILE, 16, 5, "could not read file: " + file + " (" + entry.getValue() + ")");
            fault.check(() -> AriDiscoverProfile.run(cwd, new String[] {file}));
            assertCli(AriDiscoverProfile.class, 1, "", fault.stderr(), file);
        }
    }

    @Test
    void reviewLocatesBothCorpusLoadsWithTheirCallerFrames() throws Exception {
        assertReview(REPORT, 63);
        try (var files = Files.list(ROOT.resolve(FIXTURES))) {
            for (Path path : files.filter(p -> p.getFileName().toString().endsWith("_branch_activity.rpt")).toList()) {
                copy(FIXTURES + path.getFileName());
            }
        }
        assertReview(FIXTURES + "variants/t01_teller_session.rpt", 71);
    }

    @Test
    void reviewPreservesMalformedBytesAndNativeCharacterCounts() throws Exception {
        try (var files = Files.walk(ROOT.resolve(FIXTURES))) {
            for (Path report : files.filter(f -> f.toString().endsWith(".rpt")).toList()) {
                copy(ROOT.relativize(report).toString());
            }
        }
        Path report = cwd.resolve(REPORT);
        byte[] original = Files.readAllBytes(report);
        for (String hex : List.of("ff", "ed-a0-80")) {
            byte[] prefix = HexFormat.ofDelimiter("-").parseHex(hex);
            byte[] bytes = Arrays.copyOf(prefix, prefix.length + original.length);
            System.arraycopy(original, 0, bytes, prefix.length, original.length);
            Files.write(report, bytes);
            try (var golden = getClass().getResourceAsStream("/ari-review-invalid-" + hex + ".stdout")) {
                assertCliBytes(AriDiscoverReview.class, 0, golden.readAllBytes(), new byte[0]);
            }
        }
    }

    @Test
    void worksplicerRejectsRegularFileAndOtherSavePathRefusals() throws Exception {
        Files.writeString(cwd.resolve("blocked"), "not a directory");
        Files.createDirectory(cwd.resolve("save"));
        Files.writeString(cwd.resolve("save/customers.csv"), "keep");
        var blocked = new Fault(1004, ACCTEXPORT, 1725, 5,
                "temp_file: 'in' names blocked, which is not a directory. For a temp file beside it, use directory_name(...)");
        String absolute = cwd.resolve("blocked").toString();
        assertSaveFields(new Fault(1004, ACCTEXPORT, 1725, 5, blocked.message().replace("names blocked", "names " + absolute)),
                () -> Acctexport.save(Map.of("files", List.of()), absolute));
        assertCli(WorksplicerMonth.class, 1, SAVE_STDOUT, blocked.stderr(), "blocked");
        for (String file : List.of("absent", "", "blocked/")) {
            var fault = new Fault(2000, ACCTEXPORT, 52, 5, "acctexport.save: the folder '" + file + "' does not exist");
            assertCli(WorksplicerMonth.class, 1, SAVE_STDOUT, fault.stderr(), file);
        }
        assertSaveFields(new Fault(2000, ACCTEXPORT, 52, 5, "acctexport.save: the folder '' does not exist"),
                () -> Acctexport.save(Map.of("files", List.of()), ""));
        var duplicate = new Fault(2000, ACCTEXPORT, 52, 5,
                "acctexport.save: 'customers.csv' already exists in save; give `overwrite: true` to replace it, or write the batch elsewhere");
        assertCli(WorksplicerMonth.class, 1, SAVE_STDOUT, duplicate.stderr(), "save");
        assertEquals("keep", Files.readString(cwd.resolve("save/customers.csv")));
        assertEquals("not a directory", Files.readString(cwd.resolve("blocked")));
    }

    @Test
    void monitorReportsTheActualFailedIndex() throws Exception {
        var first = new Fault(1003, MONITOR, 52, 31, "array index out of range");
        first.check(() -> MonitorAlerts.key(MonitorAlerts.frame(List.of()), 0));
        assertCli(MonitorProbe.class, 1, "", first.stderr());
        new Fault(1003, MONITOR, 52, 53, "array index out of range")
                .check(() -> MonitorAlerts.key(Map.of("accession", List.of("a"), "kind", List.of()), 0));
        new Fault(1003, MONITOR, 52, 31, "indexing expected array or record but got unknown")
                .check(() -> MonitorAlerts.key(Map.of(), 0));
        new Fault(1003, MONITOR, 18, 32, "indexing expected array or record but got number")
                .check(() -> MonitorAlerts.frame(List.of(3)));
        Map<String, List<String>> valid = Map.of("kind", List.of("k"), "date", List.of("d"),
                "accession", List.of("a"), "detail", List.of("t"));
        int[] columns = {26, 48, 79, 106};
        var fields = List.of("kind", "date", "accession", "detail");
        for (int i = 0; i < fields.size(); i++) {
            var corrupt = new HashMap<>(valid);
            corrupt.put(fields.get(i), List.of());
            new Fault(1003, MONITOR, 47, columns[i], "array index out of range")
                    .check(() -> MonitorAlerts.line(corrupt, 0));
        }
    }

    public static class MonitorProbe {
        public static void main(String[] args) {
            try {
                GbPrint.print(MonitorAlerts.key(MonitorAlerts.frame(List.of()), 0));
            } catch (GbError error) {
                AriDiscoverInput.fail(error);
            }
        }
    }

    private void assertReview(String path, int mainLine) throws Exception {
        var fault = missing(REVIEW, 20, 5, path);
        fault.check(() -> AriDiscoverReview.run(cwd));
        assertCli(AriDiscoverReview.class, 1, "", fault.stderr() + "  in slurp  " + REVIEW + ":20:5\n"
                + "  in load_corpus  " + REVIEW + ":28:9\n  in main  " + REVIEW + ":" + mainLine + ":5\n");
    }

    private void assertTruth(String text, Fault fault, String... args) throws Exception {
        Files.writeString(cwd.resolve(FIXTURES + "truth.json"), text);
        fault.check(() -> AriDiscoverInfer.run(cwd, args));
        assertCli(AriDiscoverInfer.class, 1, "", fault.stderr(), args);
    }

    private void copy(String file) throws IOException {
        Path dest = cwd.resolve(file);
        Files.createDirectories(dest.getParent());
        Files.copy(ROOT.resolve(file), dest);
    }

    private void assertCli(Class<?> entry, int status, String stdout, String stderr, String... args) throws Exception {
        assertCliBytes(entry, status, stdout.getBytes(StandardCharsets.UTF_8), stderr.getBytes(StandardCharsets.UTF_8), args);
    }

    private void assertCliBytes(Class<?> entry, int status, byte[] stdout, byte[] stderr, String... args) throws Exception {
        String cp = ROOT.resolve("java/target/classes") + java.io.File.pathSeparator + ROOT.resolve("java/target/test-classes");
        var command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin/java").toString(),
                "-cp", cp, entry.getName()));
        command.addAll(List.of(args));
        Path out = cwd.resolve("stdout");
        Path err = cwd.resolve("stderr");
        var builder = new ProcessBuilder(command).directory(cwd.toFile()).redirectOutput(out.toFile())
                .redirectError(err.toFile());
        builder.environment().remove("JDK_JAVA_OPTIONS");
        Process process = builder.start();
        process.getOutputStream().close();
        boolean exited = process.waitFor(15, TimeUnit.SECONDS);
        if (!exited) process.destroyForcibly();
        assertTrue(exited, entry.getSimpleName() + " did not exit");
        assertEquals(status, process.exitValue(), () -> Files.exists(err) ? readUnchecked(err) : "");
        assertArrayEquals(stdout, Files.readAllBytes(out), "stdout");
        assertArrayEquals(stderr, Files.readAllBytes(err), "stderr");
    }

    private static String readUnchecked(Path path) {
        try {
            return Files.readString(path);
        } catch (IOException error) {
            return error.toString();
        }
    }

    private static Fault missing(String source, int line, int column, String path) {
        return new Fault(1004, source, line, column, "could not read file: " + path + " (No such file or directory)");
    }

    private static void assertSaveFields(Fault fault, Executable call) {
        var error = assertThrows(GbRuntimeException.class, call);
        assertEquals(fault.code(), error.code());
        assertEquals(fault.source(), error.source());
        assertEquals(fault.line(), error.line());
        assertEquals(fault.column(), error.column());
        assertEquals(fault.message(), error.getMessage());
    }

    private record Fault(long code, String source, long line, long column, String message) {
        void check(Executable call) {
            GbError error = assertThrows(GbError.class, call);
            assertEquals(code, error.code());
            assertEquals(source, error.source());
            assertEquals(line, error.line());
            assertEquals(column, error.column());
            assertEquals(message, error.getMessage());
        }

        String stderr() {
            return "runtime error at " + source + ":" + line + ":" + column + ": " + message + "\n";
        }
    }
}
