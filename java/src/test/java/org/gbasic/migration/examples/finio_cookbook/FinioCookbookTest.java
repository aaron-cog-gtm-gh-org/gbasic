package org.gbasic.migration.examples.finio_cookbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.stdlib.Finio;
import org.gbasic.migration.stdlib.FinioAll;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.io.TempDir;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FinioCookbookTest {
    private static final Path REPO = Path.of(System.getProperty("gbasic.repo.root")).toAbsolutePath().normalize();
    private static final String RECIPES = "examples/finio_cookbook/";
    private static final String PAYROLL = "tests/finio/nacha/payroll.ach";
    private static final String NOT_ACH = "tests/finio/nacha/not_ach.txt";
    private static final String BAD_TOTAL = "tests/finio/nacha/bad_total.ach";
    private static final String BLOCKED = "tests/finio/nacha/blocked.ach";
    private static final String CRLF = "tests/finio/nacha/crlf.ach";
    private static final String CAMT = "tests/finio/camt/statement.xml";
    private static final List<String> FORMATS = List.of(PAYROLL, "tests/finio/bai2/statement.bai",
            CAMT, "tests/finio/ofx/statement_v1.ofx", "tests/finio/pain/payments.xml");
    private static final String UNRECOGNIZED = "finio.read_text: no registered adapter recognised this source"
            + " -- the registry holds aba.nacha, iso20022.camt053, bai2, ofx, iso20022.pain001."
            + " Pin one with { adapter: ... } if you know what it is.";

    @TempDir Path cwd;

    @Test
    void recipe01Golden() throws IOException {
        golden("01_reading_a_file", Example01ReadingAFile::run);
    }

    @Test
    void recipe03Golden() throws IOException {
        golden("03_unknown_is_not_invalid", Example03UnknownIsNotInvalid::run);
    }

    @Test
    void recipe04Golden() throws IOException {
        golden("04_reading_is_not_validating", Example04ReadingIsNotValidating::run);
    }

    @Test
    void recipe05Golden() throws IOException {
        golden("05_framing_is_not_an_assumption", Example05FramingIsNotAnAssumption::run);
    }

    @Test
    void recipe06Golden() throws IOException {
        golden("06_one_call_five_formats", Example06OneCallFiveFormats::run);
    }

    @Test
    void recipe01RecognizesPayrollAndCatchesUnknownFormat() throws IOException {
        var registry = FinioAll.registry();
        assertEquals(List.of("aba.nacha", "iso20022.camt053", "bai2", "ofx", "iso20022.pain001"),
                FinioAll.ids());
        var id = Finio.identify(registry, raw(PAYROLL));
        assertEquals("exact", id.classification());
        assertEquals(1, id.candidates().size());
        var candidate = id.candidates().get(0);
        assertEquals("aba.nacha", candidate.adapter());
        assertEquals(List.of("140 records, every one 94 bytes", "the record-type sequence is well formed",
                "the file header carries record size 094, blocking factor 10, format code 1"), candidate.reasons());
        var unknown = Finio.identify(registry, raw(NOT_ACH));
        assertEquals("unknown", unknown.classification());
        assertTrue(unknown.candidates().isEmpty());
        checkError(assertThrows(GbRuntimeException.class, () -> Finio.readText(registry, raw(NOT_ACH), Map.of())),
                2000, "stdlib/finio.bas", 827, 13, UNRECOGNIZED);

        copy(PAYROLL, NOT_ACH);
        var result = cli(Example01ReadingAFile.class);
        assertEquals(0, result.status());
        assertEquals("", result.err());
        assertEquals(prefix("01_reading_a_file", 16) + "not_ach.txt:\n  " + UNRECOGNIZED + "\n", result.out());
    }

    @Test
    void recipe01HandlesRecognizedSubstitutionAndMissingCaughtFile() throws Exception {
        copy(PAYROLL);
        var missing = cli(Example01ReadingAFile.class);
        assertEquals(0, missing.status());
        assertEquals("", missing.err());
        assertEquals(prefix("01_reading_a_file", 17) + "  " + missing(NOT_ACH) + "\n", missing.out());

        Files.copy(cwd.resolve(PAYROLL), cwd.resolve(NOT_ACH));
        var substitute = cli(Example01ReadingAFile.class);
        assertEquals(0, substitute.status());
        assertEquals("", substitute.err());
        assertEquals(prefix("01_reading_a_file", 16)
                + "not_ach.txt was read as something (this would be a bug)\n", substitute.out());
    }

    @Test
    void recipe01MissingPayrollStopsBeforeIdentification() throws IOException {
        expectFailure(cli(Example01ReadingAFile.class), prefix("01_reading_a_file", 2),
                RECIPES + "01_reading_a_file.bas", 22, 5, missing(PAYROLL));

        copy(NOT_ACH);
        Files.copy(cwd.resolve(NOT_ACH), cwd.resolve(PAYROLL));
        expectFailure(cli(Example01ReadingAFile.class),
                prefix("01_reading_a_file", 2) + "classification: unknown\n\n",
                "stdlib/finio.bas", 827, 13, UNRECOGNIZED);
    }

    @Test
    void recipe01TranslatesRawReadFailuresBeforeIdentification() throws IOException {
        assertRawReadFailure(".", "Is a directory");
        Files.createFile(cwd.resolve("ordinary"));
        assertRawReadFailure("ordinary/child", "Not a directory");
        if (Files.getFileStore(cwd).supportsFileAttributeView("posix")) {
            Files.createSymbolicLink(cwd.resolve("loop"), Path.of("loop"));
            assertRawReadFailure("loop", "Too many levels of symbolic links");
            Path unreadable = cwd.resolve("ordinary");
            var originalPermissions = Files.getPosixFilePermissions(unreadable);
            try {
                Files.setPosixFilePermissions(unreadable, PosixFilePermissions.fromString("---------"));
                if (!Files.isReadable(unreadable)) assertRawReadFailure("ordinary", "Permission denied");
            } finally {
                Files.setPosixFilePermissions(unreadable, originalPermissions);
            }
        }
    }

    private void assertRawReadFailure(String name, String reason) {
        String source = RECIPES + "01_reading_a_file.bas";
        var site = new GbOps.Site(source, 22, 5);
        var error = assertThrows(GbRuntimeException.class, () -> Example01ReadingAFile.readRaw(cwd, name, site));
        checkError(error, 1004, source, 22, 5, "could not read file: " + name + " (" + reason + ")");
    }

    @Test
    void recipe03InvalidAmountIsUnknownAndValidationReportsBothCreditTotals() throws IOException {
        var registry = FinioAll.registry();
        var doc = Finio.readText(registry, raw(PAYROLL), Map.of());
        var blank = field(doc, 0, "reference_code");
        assertEquals("unknown", blank.get("status"));
        assertSame(UNKNOWN, blank.get("value"));
        assertEquals("        ", blank.get("raw"));
        var proper = field(doc, 2, "individual_name");
        assertEquals("ALICE MERCER", proper.get("value"));
        assertEquals("ALICE MERCER          ", proper.get("raw"));
        var damaged = new Finio.Raw(raw(PAYROLL).toString().replace("0000125000EMP0001", "00001X5000EMP0001"));
        var parsed = Finio.readText(registry, damaged, Map.of());
        var invalid = field(parsed, 2, "amount");
        assertEquals("invalid", invalid.get("status"));
        assertSame(UNKNOWN, invalid.get("value"));
        assertEquals("00001X5000", invalid.get("raw"));
        assertEquals("an amount field must be digits", invalid.get("why"));
        assertFalse(invalid.containsKey("cents"));
        var equality = new GbOps.Site(RECIPES + "03_unknown_is_not_invalid.bas", 45, 57);
        assertEquals("unknown", GbPrint.format(GbOps.compare(GbOps.Comparison.EQ, invalid.get("value"),
                GbNumber.integer(0), equality)));
        assertEquals("unknown", GbPrint.format(GbOps.compare(GbOps.Comparison.GT, invalid.get("value"),
                GbNumber.integer(0), equality)));
        assertEquals(List.of("batch_credit_total", "file_credit_total"),
                Finio.validate(registry, parsed).stream().map(issue -> issue.get("code")).toList());
    }

    @Test
    void recipe03MoneyVersusZeroStopsBeforeReadingWhy() throws IOException {
        copy(PAYROLL);
        Path file = cwd.resolve(PAYROLL);
        var contents = Files.readString(file).replace("EMP0001", "EMP0009");
        Files.writeString(file, contents);
        String source = RECIPES + "03_unknown_is_not_invalid.bas";
        String message = "money comparison requires money values";
        checkError(assertThrows(GbRuntimeException.class,
                () -> capture(() -> Example03UnknownIsNotInvalid.run(cwd))),
                1003, source, 45, 57, message);
        expectFailure(cli(Example03UnknownIsNotInvalid.class),
                prefix("03_unknown_is_not_invalid", 5) + "  amount           status ok\n", source, 45, 57, message);
        assertEquals(contents, Files.readString(file));
    }

    @Test
    void recipe03DistinguishesEmptyAndMissingPayroll() throws IOException {
        expectFailure(cli(Example03UnknownIsNotInvalid.class), "", RECIPES + "03_unknown_is_not_invalid.bas",
                21, 5, missing(PAYROLL));
        copy(PAYROLL);
        Files.write(cwd.resolve(PAYROLL), new byte[0]);
        expectFailure(cli(Example03UnknownIsNotInvalid.class), "", "stdlib/finio.bas", 827, 13, UNRECOGNIZED);
    }

    @Test
    void recipe03MainReturnsOnTrackedInput() throws IOException {
        copy(PAYROLL);
        var result = cli(Example03UnknownIsNotInvalid.class);
        assertEquals(0, result.status());
        assertArrayEquals(Files.readAllBytes(REPO.resolve(RECIPES + "03_unknown_is_not_invalid.out")), result.stdout());
        assertArrayEquals(new byte[0], result.stderr());
    }

    @Test
    void recipe04ReadThenValidateAndReportOptionalRecord() throws IOException {
        var registry = FinioAll.registry();
        assertNotNull(Finio.findAdapter(registry, "aba.nacha").validate());
        assertEquals(List.of(), Finio.validate(registry, Finio.readText(registry, raw(PAYROLL), Map.of())));
        var issues = Finio.validate(registry, Finio.readText(registry, raw(BAD_TOTAL), Map.of()));
        assertEquals(1, issues.size());
        assertEquals("batch_credit_total", issues.get(0).get("code"));
        assertEquals(6L, ((Number) issues.get(0).get("record")).longValue());

        copy(PAYROLL, BAD_TOTAL);
        var padded = raw(PAYROLL).toString() + "9".repeat(94) + "\n";
        Files.writeString(cwd.resolve(BAD_TOTAL), padded);
        var result = cli(Example04ReadingIsNotValidating.class);
        assertEquals(0, result.status());
        assertEquals("", result.err());
        assertTrue(result.out().contains("    error blocking\n"
                + "      the file holds 141 records, which is not a multiple of the blocking factor 10\n"
                + "    error block_count (record 133)\n"
                + "      the file control counts 14; the entries give 15\n"));
        assertEquals(padded, Files.readString(cwd.resolve(BAD_TOTAL)));
    }

    @Test
    void recipe04LateMissingFilePreservesEarlierBlock() throws IOException {
        copy(PAYROLL);
        expectFailure(cli(Example04ReadingIsNotValidating.class), prefix("04_reading_is_not_validating", 4),
                "stdlib/finio.bas", 896, 5, missing(BAD_TOTAL));
    }

    @Test
    void recipe05FramingAndCreditTotalsAreIndependentOfPhysicalSeparators() throws IOException {
        var registry = FinioAll.registry();
        var files = List.of(PAYROLL, BLOCKED, CRLF);
        var framings = List.of("lines", "fixed", "lines");
        var terminators = List.of("\n", "", "\r\n");
        for (int i = 0; i < files.size(); i++) {
            var content = raw(files.get(i));
            var doc = Finio.readText(registry, content, Map.of());
            assertEquals(i == 1 ? 0L : 140L, content.toString().chars().filter(c -> c == '\n').count());
            assertEquals(framings.get(i), doc.source().framing());
            assertEquals(List.of(new Finio.Raw(terminators.get(i))),
                    doc.source().terminators().stream().distinct().toList());
            assertEquals(140, ((List<?>) doc.records()).size());
            assertExactCents("452890", Example05FramingIsNotAnAssumption.creditCents(doc.records()));
        }
        assertExactCents("0", Example05FramingIsNotAnAssumption.creditCents(List.of()));
    }

    @Test
    void recipe05SkipsInvalidCreditInsteadOfReadingItsMissingCents() throws IOException {
        copy(PAYROLL, BLOCKED, CRLF);
        var damaged = raw(PAYROLL).toString().replace("0000125000EMP0001", "00001X5000EMP0001");
        Files.writeString(cwd.resolve(PAYROLL), damaged);
        var result = cli(Example05FramingIsNotAnAssumption.class);
        assertEquals(0, result.status());
        assertEquals("", result.err());
        var expected = Files.readString(REPO.resolve(RECIPES + "05_framing_is_not_an_assumption.out"));
        assertEquals(expected.replaceFirst("452890", "327890"), result.out());
        assertEquals(damaged, Files.readString(cwd.resolve(PAYROLL)));
    }

    @Test
    void recipe05MissingAndTruncatedBlockedFilesFailAtDifferentSites() throws IOException {
        copy(PAYROLL);
        String partial = prefix("05_framing_is_not_an_assumption", 6);
        expectFailure(cli(Example05FramingIsNotAnAssumption.class), partial,
                RECIPES + "05_framing_is_not_an_assumption.bas", 31, 9, missing(BLOCKED));
        copy(BLOCKED);
        var blocked = Files.readAllBytes(cwd.resolve(BLOCKED));
        Files.write(cwd.resolve(BLOCKED), Arrays.copyOf(blocked, blocked.length - 1));
        expectFailure(cli(Example05FramingIsNotAnAssumption.class), partial, "stdlib/finio.bas", 827, 13, UNRECOGNIZED);
    }

    @Test
    void recipe06RegistryExercisesFiveAdaptersAndPreservesRecordAndEntityOrder() throws IOException {
        var registry = FinioAll.registry();
        var golden = Files.readAllLines(REPO.resolve(RECIPES + "06_one_call_five_formats.out"));
        for (int i = 0; i < FORMATS.size(); i++) {
            var doc = Finio.readFile(registry, REPO.resolve(FORMATS.get(i)), Map.of());
            assertEquals("exact", doc.classification());
            assertEquals(golden.get(i * 8 + 1), "  adapter        " + doc.adapter() + " (" + doc.classification() + ")");
            assertEquals(golden.get(i * 8 + 2), "  revision       " + doc.revision());
            assertEquals(golden.get(i * 8 + 3), "  records        " + ((List<?>) doc.records()).size());
            var kinds = ((List<?>) doc.records()).stream().map(row -> ((Map<?, ?>) row).get("kind")).distinct().toList();
            assertEquals(golden.get(i * 8 + 4), "  record kinds   " + GbText.join(kinds, ", "));
            assertEquals(golden.get(i * 8 + 5), "  entities       "
                    + GbText.join(new ArrayList<>(((Map<?, ?>) doc.entities()).keySet()), ", "));
            assertEquals(!"iso20022.camt053".equals(doc.adapter()), doc.byteFidelity());
        }
    }

    @Test
    void recipe06MissingOrEmptyXmlPreservesFirstTwoAdaptersOnly() throws IOException {
        copy(FORMATS.get(0), FORMATS.get(1));
        String partial = prefix("06_one_call_five_formats", 16);
        expectFailure(cli(Example06OneCallFiveFormats.class), partial, "stdlib/finio.bas", 896, 5, missing(CAMT));
        copy(CAMT);
        Files.write(cwd.resolve(CAMT), new byte[0]);
        expectFailure(cli(Example06OneCallFiveFormats.class), partial, "stdlib/finio.bas", 827, 13, UNRECOGNIZED);
    }

    @TestFactory
    Stream<DynamicTest> generatedFileMatrix() throws IOException {
        List<String> rows;
        try (var matrix = FinioCookbookTest.class.getResourceAsStream("/wave-4-02-finio-file-matrix.tsv")) {
            assertNotNull(matrix);
            rows = new String(matrix.readAllBytes(), StandardCharsets.UTF_8).lines().skip(1).toList();
        }
        assertEquals(1 + FORMATS.size() * 6, rows.size());
        return rows.stream().map(row -> row.split("\t", -1)).map(fields ->
                DynamicTest.dynamicTest(fields[0] + ":" + fields[1], () -> checkFileCase(fields)));
    }

    private void checkFileCase(String[] fields) throws IOException {
        Path work = Files.createTempDirectory(cwd, "file-case-");
        for (String file : FORMATS) {
            Path target = work.resolve(file);
            Files.createDirectories(target.getParent());
            Files.copy(REPO.resolve(file), target);
        }
        if (!fields[0].isEmpty()) mutate(work.resolve("tests/finio").resolve(fields[0]), fields[1]);
        var result = cli(Example06OneCallFiveFormats.class, work);
        assertArrayEquals(Base64.getDecoder().decode(fields[3]), result.stdout());
        assertArrayEquals(Base64.getDecoder().decode(fields[4]), result.stderr());
        assertEquals(Integer.parseInt(fields[2]), result.status());
        if (result.status() != 0) {
            var error = assertThrows(GbRuntimeException.class, () -> capture(() -> Example06OneCallFiveFormats.run(work)));
            var message = decode(fields[9]);
            if (fields[1].equals("missing") || fields[1].equals("directory")) {
                message = message.replace("could not read file: tests/", "could not read file: " + work + "/tests/");
            }
            checkError(error, Integer.parseInt(fields[5]), fields[6], Integer.parseInt(fields[7]),
                    Integer.parseInt(fields[8]), message);
        }
    }

    private static String decode(String text) {
        return new String(Base64.getDecoder().decode(text), StandardCharsets.UTF_8);
    }

    private static void mutate(Path file, String mutation) throws IOException {
        byte[] bytes = Files.readAllBytes(file);
        switch (mutation) {
            case "directory" -> {
                Files.delete(file);
                Files.createDirectory(file);
            }
            case "missing" -> Files.delete(file);
            case "truncated" -> Files.write(file, Arrays.copyOf(bytes, bytes.length / 2));
            case "wrong_format" -> Files.writeString(file, "not a financial file\n");
            case "bom" -> {
                byte[] prefixed = new byte[bytes.length + 3];
                prefixed[0] = (byte) 0xef;
                prefixed[1] = (byte) 0xbb;
                prefixed[2] = (byte) 0xbf;
                System.arraycopy(bytes, 0, prefixed, 3, bytes.length);
                Files.write(file, prefixed);
            }
            case "invalid_utf8" -> {
                int offset = bytes.length / 2;
                if (file.toString().endsWith(".xml")) {
                    var marker = "<MsgId>";
                    int index = new String(bytes, StandardCharsets.ISO_8859_1).indexOf(marker);
                    assertTrue(index >= 0, "missing XML mutation marker");
                    offset = index + marker.length();
                }
                bytes[offset] = (byte) 0xff;
                Files.write(file, bytes);
            }
            default -> throw new IllegalArgumentException(mutation);
        }
    }

    private static void golden(String stem, Consumer<Path> run) throws IOException {
        var errors = new ByteArrayOutputStream();
        PrintStream stderr = System.err;
        try (var capture = new PrintStream(errors, true, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            GoldenTestSupport.assertStdout(RECIPES + stem + ".bas", args -> run.accept(REPO));
        } finally {
            System.setErr(stderr);
        }
        assertArrayEquals(new byte[0], errors.toByteArray());
    }

    private static void capture(Runnable run) {
        PrintStream stdout = System.out;
        try (var sink = new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8)) {
            System.setOut(sink);
            run.run();
        } finally {
            System.setOut(stdout);
        }
    }

    private static Map<?, ?> field(Finio.Document doc, int index, String name) {
        var row = (Map<?, ?>) ((List<?>) doc.records()).get(index);
        return (Map<?, ?>) ((Map<?, ?>) row.get("fields")).get(name);
    }

    private static Finio.Raw raw(String file) throws IOException {
        return new Finio.Raw(Files.readAllBytes(REPO.resolve(file)));
    }

    private void copy(String... files) throws IOException {
        for (String name : files) {
            Path target = cwd.resolve(name);
            Files.createDirectories(target.getParent());
            Files.copy(REPO.resolve(name), target);
        }
    }

    private record Result(byte[] stdout, byte[] stderr, int status) {
        String out() { return new String(stdout, StandardCharsets.UTF_8); }
        String err() { return new String(stderr, StandardCharsets.UTF_8); }
    }

    private Result cli(Class<?> recipe) throws IOException {
        return cli(recipe, cwd);
    }

    private static Result cli(Class<?> recipe, Path work) throws IOException {
        String binary = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        var command = new ArrayList<>(List.of(binary));
        ManagementFactory.getRuntimeMXBean().getInputArguments().stream()
                .filter(arg -> arg.startsWith("-javaagent:") && arg.contains("jacoco"))
                .forEach(command::add);
        command.addAll(List.of("-cp", REPO.resolve("java/target/classes").toString(), recipe.getName()));
        var cmd = new ProcessBuilder(command);
        cmd.directory(work.toFile());
        cmd.environment().remove("JDK_JAVA_OPTIONS");
        var process = cmd.start();
        byte[] out = process.getInputStream().readAllBytes();
        byte[] err = process.getErrorStream().readAllBytes();
        try {
            return new Result(out, err, process.waitFor());
        } catch (InterruptedException error) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new IOException(error);
        }
    }

    private static String prefix(String stem, int lines) throws IOException {
        return Files.readAllLines(REPO.resolve(RECIPES + stem + ".out")).stream().limit(lines)
                .reduce("", (a, b) -> a + b + "\n");
    }

    private static String missing(String path) {
        return "could not read file: " + path + " (No such file or directory)";
    }

    private static void checkError(GbRuntimeException error, int code, String source, int line, int col,
                                   String message) {
        assertEquals(code, error.code());
        assertEquals(source, error.source());
        assertEquals(line, error.line());
        assertEquals(col, error.column());
        assertEquals(message, error.getMessage());
    }

    private static void assertExactCents(String expected, Object value) {
        GbNumber cents = assertInstanceOf(GbNumber.class, value);
        assertEquals(GbNumber.Kind.INTEGER, cents.kind());
        assertEquals(expected, GbPrint.format(cents));
    }

    private static void expectFailure(Result result, String out, String source, int line, int col, String message) {
        assertEquals(out, result.out());
        assertEquals("runtime error at " + source + ":" + line + ":" + col + ": " + message + "\n", result.err());
        assertEquals(1, result.status());
    }
}
