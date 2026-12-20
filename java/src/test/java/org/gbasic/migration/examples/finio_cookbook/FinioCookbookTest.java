package org.gbasic.migration.examples.finio_cookbook;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Finio;
import org.gbasic.migration.stdlib.FinioAll;
import org.gbasic.migration.stdlib.FinioWatch;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.io.TempDir;

class FinioCookbookTest {
    private static final Path REPO = Path.of(System.getProperty("gbasic.repo.root")).toAbsolutePath().normalize();
    private static final Path PAYROLL = Path.of("tests/finio/nacha/payroll.ach");
    private static final Path PAIN = Path.of("tests/finio/pain");
    private static final List<String> WATCH_KEYS = List.of("adapter", "revision", "kind", "detail", "seen", "where");
    private static final Map<String, Class<?>> PROGRAMS = Map.of(
            "02_where_a_value_came_from", Example02WhereAValueCameFrom.class,
            "07_what_was_not_claimed", Example07WhatWasNotClaimed.class,
            "08_writing_and_refusing", Example08WritingAndRefusing.class,
            "09_the_acquisition_queue", Example09TheAcquisitionQueue.class,
            "10_keeping_them_current", Example10KeepingThemCurrent.class);

    @TempDir
    Path scratch;

    @TestFactory
    List<DynamicTest> nativeMatrix() throws IOException {
        return Files.readAllLines(REPO.resolve("java/src/test/resources/wave-4-03-native.tsv")).stream()
                .map(line -> line.split("\t", -1))
                .map(row -> DynamicTest.dynamicTest(row[0] + "/" + row[2] + "/" + row[1],
                        () -> check(row))).toList();
    }

    private void check(String[] row) throws Exception {
        Path cwd = Files.createTempDirectory(scratch, row[0]);
        switch (row[0]) {
            case "cli" -> cli(cwd, row);
            case "watch" -> watch(row);
            case "write" -> write(cwd, row);
            default -> throw new AssertionError(row[0]);
        }
    }

    private static void cli(Path cwd, String[] row) throws Exception {
        String mode = row[1];
        String name = row[2];
        Path payroll = cwd.resolve(PAYROLL);
        if (!"missing-payroll".equals(mode)) {
            Files.createDirectories(payroll.getParent());
            if ("directory-payroll".equals(mode)) {
                Files.createDirectory(payroll);
            } else if ("other-adapter".equals(mode)) {
                Files.copy(REPO.resolve(PAIN.resolve("payments.xml")), payroll);
            } else if ("malformed-name".equals(mode)) {
                byte[] data = Files.readAllBytes(REPO.resolve(PAYROLL));
                data[244] = (byte) 0xff;
                Files.write(payroll, data);
            } else {
                String text = Files.readString(REPO.resolve(PAYROLL));
                text = switch (mode) {
                    case "unrecognised-payroll" -> "not-ach";
                    case "changed-amount" -> text.substring(0, 219) + "0000125001" + text.substring(229);
                    case "invalid-amount" -> text.substring(0, 219) + "bad0000000" + text.substring(229);
                    case "already-uninterpreted" -> text.replace("705PAYROLL", "405PAYROLL");
                    default -> text;
                };
                Files.writeString(payroll, text);
            }
        }
        for (String fixture : List.of("payments.xml", "long_name.xml", "mixed_currency.xml")) {
            if ("missing-payment".equals(mode) && "payments.xml".equals(fixture)) continue;
            String source = "representable-mixed".equals(mode) && "mixed_currency.xml".equals(fixture)
                    ? "payments.xml" : fixture;
            copy(cwd, PAIN.resolve(source), PAIN.resolve(fixture));
        }
        Path out = cwd.resolve("stdout");
        Path err = cwd.resolve("stderr");
        var args = new ArrayList<String>();
        args.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
        ManagementFactory.getRuntimeMXBean().getInputArguments().stream()
                .filter(arg -> arg.startsWith("-javaagent:") && arg.contains("org.jacoco.agent"))
                .forEach(args::add);
        args.addAll(List.of("-cp", REPO.resolve("java/target/classes").toString(), PROGRAMS.get(name).getName()));
        var command = new ProcessBuilder(args).directory(cwd.toFile())
                .redirectOutput(out.toFile()).redirectError(err.toFile());
        command.environment().remove("JDK_JAVA_OPTIONS");
        Process process = command.start();
        try {
            assertTrue(process.waitFor(20, TimeUnit.SECONDS));
            assertStreams(row, Files.readAllBytes(out), Files.readAllBytes(err), process.exitValue());
            if ("tracked".equals(mode)) {
                assertArrayEquals(Files.readAllBytes(REPO.resolve("examples/finio_cookbook/" + name + ".out")),
                        Files.readAllBytes(out));
            }
            assertFalse(Files.exists(cwd.resolve("artifact.xml")));
        } finally {
            if (process.isAlive()) process.destroyForcibly();
        }
    }

    private static void watch(String[] row) {
        var input = new LinkedHashMap<String, Object>();
        input.put("adapter", "bai2");
        input.put("revision", "2");
        input.put("kind", "unknown_field");
        input.put("detail", "token");
        input.put("seen", "2026-09-16");
        input.put("where", "row 1");
        String key = row[2];
        if ("kind+detail".equals(key)) {
            key = "kind";
            input.put("detail", "x".repeat(65));
        }
        if ("missing".equals(row[1])) input.remove(key);
        else input.put(key, value(row[1]));

        try {
            var result = FinioWatch.observation(input);
            var out = new StringBuilder();
            for (String field : WATCH_KEYS) {
                out.append(GbPrint.format(result.getOrDefault(field, GbPrint.Missing.UNKNOWN))).append('\n');
            }
            assertStreams(row, GbText.encodeUtf8(out.toString()), new byte[0], 0);
        } catch (GbError error) {
            assertDiagnostic(row, error.code(), error.source(), error.line(), error.column(), error.getMessage());
            var diagnostic = new GbRuntimeException((int) error.code(), error.getMessage(), error.source(),
                    (int) error.line(), (int) error.column());
            assertStreams(row, new byte[0], GbText.encodeUtf8(diagnostic.diagnostic() + "\n"), 1);
        }
    }

    private static void write(Path cwd, String[] row) throws IOException {
        Path fixture = PAIN.resolve(row[2]);
        copy(cwd, fixture, fixture);
        var registry = FinioAll.registry();
        var doc = Finio.readFile(registry, cwd.resolve(fixture), Map.of());
        Path artifact = cwd.resolve("artifact.xml");
        try {
            var written = Finio.writeText(registry, doc, Boolean.parseBoolean(row[1]));
            assertStreams(row, new byte[0], new byte[0], 0);
            boolean representable = "payments.xml".equals(row[2]);
            assertEquals(representable ? "representable" : "lossy", written.classification());
            assertEquals(representable ? 0 : 1, assertInstanceOf(List.class, written.loss()).size());
            Files.write(artifact, written.text().bytes());
            assertArrayEquals(decode(row[11]), Files.readAllBytes(artifact));
        } catch (GbRuntimeException error) {
            assertDiagnostic(row, error.code(), error.source(), error.line(), error.column(), error.getMessage());
            assertStreams(row, new byte[0], GbText.encodeUtf8(error.diagnostic() + "\n"), 1);
            assertFalse(Files.exists(artifact));
        }
    }

    private static void copy(Path cwd, Path source, Path destination) throws IOException {
        Path dest = cwd.resolve(destination);
        Files.createDirectories(dest.getParent());
        Files.copy(REPO.resolve(source), dest);
    }

    private static Object value(String name) {
        return switch (name) {
            case "unknown" -> GbPrint.Missing.UNKNOWN;
            case "nothing" -> GbPrint.Missing.NOTHING;
            case "array" -> List.of();
            case "record" -> Map.of();
            case "string" -> "token";
            case "money_usd" -> Money.of("USD", "1");
            case "money_eur" -> Money.of("EUR", "1");
            case "integer" -> GbNumber.integer(1);
            case "decimal" -> GbNumber.parse("1.00000000000000001");
            case "binary64" -> GbNumber.inexact(1.5);
            case "wide_i32" -> GbNumber.integer(2147483648L);
            case "wide_i64" -> GbNumber.parse("9223372036854775808");
            case "false" -> false;
            case "limit_64" -> "x".repeat(64);
            case "limit_65" -> "x".repeat(65);
            case "multi_64" -> "é".repeat(32);
            case "multi_66" -> "é".repeat(33);
            default -> throw new AssertionError(name);
        };
    }

    private static void assertStreams(String[] row, byte[] out, byte[] err, int status) {
        assertArrayEquals(decode(row[4]), out, "stdout");
        assertFalse(GbText.decodeUtf8(err).contains("Exception in thread"), "raw Java exception");
        assertArrayEquals(decode(row[5]), err, "stderr");
        assertEquals(Integer.parseInt(row[3]), status, "exit status");
    }

    private static void assertDiagnostic(String[] row, long code, String source, long line, long column, String message) {
        assertEquals(Long.parseLong(row[6]), code, "code");
        assertEquals(row[7], source, "source");
        assertEquals(Long.parseLong(row[8]), line, "line");
        assertEquals(Long.parseLong(row[9]), column, "column");
        assertEquals(GbText.decodeUtf8(decode(row[10])), message, "message");
    }

    private static byte[] decode(String cell) {
        return Base64.getDecoder().decode(cell);
    }
}
