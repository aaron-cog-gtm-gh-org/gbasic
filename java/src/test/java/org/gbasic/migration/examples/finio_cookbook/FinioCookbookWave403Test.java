package org.gbasic.migration.examples.finio_cookbook;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbFunction;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbRecord;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.runtime.GbWarnings;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Finio;
import org.gbasic.migration.stdlib.FinioAll;
import org.gbasic.migration.stdlib.FinioNacha;
import org.gbasic.migration.stdlib.FinioRegistry;
import org.gbasic.migration.stdlib.FinioWatch;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.io.TempDir;

class FinioCookbookWave403Test {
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
            case "io" -> io(cwd, row);
            case "dispatch" -> dispatch(cwd, row);
            case "custom" -> custom(cwd, row);
            case "registry" -> registry(row);
            case "registry-audit" -> assertStreams(row, GbText.encodeUtf8(FinioRegistryAudit.run()), new byte[0], 0);
            case "call" -> call(row);
            case "review" -> review(row);
            default -> throw new AssertionError(row[0]);
        }
    }

    private static void review(String[] row) {
        var x = new Finio.Field("x", 0, 1);
        var field = record("concept", "x", "offset", 0, "length", 1);
        Object unknown = GbPrint.Missing.UNKNOWN;
        try {
            Object result = switch (row[1]) {
                case "duplicate-numeric-concept" -> Finio.layout((Object) List.of(
                        record("concept", 1, "offset", 0, "length", 1),
                        record("concept", GbNumber.inexact(1), "offset", -1, "length", 0)));
                case "duplicate-typed-concept" -> Finio.layout(List.of(x, new Finio.Field("x", -1, 0)));
                case "negative-offset-zero-length" -> Finio.layout(List.of(new Finio.Field("x", -1, 0)));
                case "missing-length-negative-offset" -> Finio.layout((Object) List.of(record("concept", "x", "offset", -1)));
                case "record-layout" -> Finio.layout((Object) List.of(gbRecord(field)));
                case "xml-record-location" -> Finio.describeLocation(gbRecord(
                        record("kind", "xml", "path", "/a", "occurrence", 2, "line", 9)));
                case "location-offset-before-length" -> Finio.describeLocation(
                        record("kind", "fixed_width", "record", 0, "byte_offset", List.of(), "byte_length", "bad"));
                case "unknown-index-empty-source" -> Finio.sourceValue(record("records", List.of()), List.of(field), unknown, "x");
                case "unknown-index-bad-source" -> Finio.sourceValue(record("records", false), List.of(field), unknown, "x");
                case "watch-log-record" -> FinioWatch.reviewQueue(List.of(), gbRecord(record("x",
                        gbRecord(record("adapter", "x", "occurrences", 2)))), "2026-12-20");
                case "watch-log-adapter-before-occurrences" -> FinioWatch.reviewQueue(List.of(),
                        record("x", record("occurrences", false)), "2026-12-20");
                default -> throw new AssertionError(row[1]);
            };
            assertStreams(row, GbText.encodeUtf8(GbPrint.format(result) + "\n"), new byte[0], 0);
        } catch (GbRuntimeException error) {
            assertDiagnostic(row, error.code(), error.source(), error.line(), error.column(), error.getMessage());
            assertStreams(row, new byte[0], GbText.encodeUtf8(error.diagnostic() + "\n"), 1);
        } catch (GbError error) {
            assertDiagnostic(row, error.code(), error.source(), error.line(), error.column(), error.getMessage());
            var diagnostic = new GbRuntimeException((int) error.code(), error.getMessage(), error.source(),
                    (int) error.line(), (int) error.column());
            assertStreams(row, new byte[0], GbText.encodeUtf8(diagnostic.diagnostic() + "\n"), 1);
        }
    }

    private static GbRecord gbRecord(Map<String, Object> fields) {
        return GbRecord.of(fields.entrySet().stream().map(e -> new GbRecord.Field(e.getKey(), e.getValue()))
                .toArray(GbRecord.Field[]::new));
    }

    private static void call(String[] row) {
        var stderr = new ByteArrayOutputStream();
        PrintStream previous = System.err;
        try (var capture = new PrintStream(stderr, true, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            GbWarnings.inNewRun(() -> call(row, stderr));
        } finally {
            System.setErr(previous);
        }
    }

    private static void call(String[] row, ByteArrayOutputStream stderr) {
        String[] target = row[2].split("/", 2);
        String position = target[1];
        Object value = "missing".equals(row[1]) ? null : value(row[1]);
        try {
            Object result = switch (target[0]) {
                case "layout_for" -> FinioNacha.layoutFor(value).stream().map(field ->
                        record("concept", field.concept(), "offset", field.offset(), "length", field.length())).toList();
                case "source_text" -> Finio.sourceText(position.equals("source") ? value : record("text", value));
                case "source_value" -> sourceValue(position, value);
                case "layout" -> Finio.layout(switch (position) {
                    case "fields" -> value;
                    case "row" -> List.of(value);
                    default -> {
                        var field = record("concept", "sample", "offset", 0, "length", 2);
                        mutate(field, position.split("\\+")[0], value);
                        if (position.equals("offset+length")) field.put("length", List.of());
                        yield List.of(field);
                    }
                });
                case "describe_location" -> Finio.describeLocation(location(position, value));
                case "watch_source" -> {
                    var detail = record("reference", "source", "watching", "change");
                    if (position.equals("reference+watching")) {
                        mutate(detail, "reference", value);
                        detail.remove("watching");
                    } else if (!position.equals("kind") && !position.equals("detail")) {
                        mutate(detail, position, value);
                    }
                    yield FinioWatch.source(position.equals("kind") ? value : "document",
                            position.equals("detail") ? value : detail);
                }
                case "watch_check" -> {
                    var source = record("reference", "source", "watching", "change");
                    var observed = record("ok", !position.equals("message"), "content", "payload");
                    switch (position) {
                        case "reference", "watching", "last_seen" -> mutate(source, position, value);
                        case "ok", "content", "message" -> mutate(observed, position, value);
                        case "ok+content" -> {
                            mutate(observed, "ok", value);
                            observed.remove("content");
                        }
                        default -> { }
                    }
                    yield FinioWatch.check(position.equals("src") ? value : source,
                            position.equals("observed") ? value : observed,
                            position.equals("today") ? value : "2026-09-16");
                }
                case "watch_observations_for" -> {
                    var item = record("adapter", "sample");
                    if (position.equals("log.adapter")) mutate(item, "adapter", value);
                    var log = record();
                    mutate(log, "sample", position.equals("log.row") ? value : item);
                    yield FinioWatch.observationsFor(position.equals("log") ? value : log,
                            position.equals("adapter") ? value : "sample");
                }
                case "watch_observe" -> {
                    var obs = record("adapter", "sample", "revision", "1", "kind", "unknown_field",
                            "detail", "token", "seen", "2026-09-16", "where", "row 1");
                    if (position.startsWith("input.")) mutate(obs, position.substring(6), value);
                    var item = record("first_seen", "2026-09-15", "last_seen", "2026-09-17",
                            "occurrences", 1, "where", List.of("row 0"));
                    if (position.equals("log.occurrences+log.last_seen")) {
                        mutate(item, "occurrences", value);
                        item.remove("last_seen");
                    } else if (position.equals("log.where.row")) {
                        item.put("where", value == null ? List.of() : List.of(value));
                    } else if (position.startsWith("log.") && !position.equals("log.row")) {
                        mutate(item, position.substring(4), value);
                    }
                    var log = record();
                    mutate(log, "sample/1/unknown_field/token", position.equals("log.row") ? value : item);
                    yield FinioWatch.observe(position.equals("log") ? value : log,
                            position.equals("input") ? value : obs, warning -> stderr.writeBytes(GbText.encodeUtf8(warning + "\n")));
                }
                case "watch_review_queue" -> {
                    var entry = record("id", "sample", "maintenance_priority", "periodic",
                            "next_review_due", "2026-09-15");
                    var item = record("adapter", "sample", "occurrences", 1);
                    if (position.equals("entries.id+log.occurrences")) {
                        mutate(entry, "id", value);
                        item.remove("occurrences");
                    } else if (position.startsWith("entries.") && !position.equals("entries.row")) {
                        mutate(entry, position.substring(8), value);
                    } else if (position.startsWith("log.") && !position.equals("log.row")) {
                        mutate(item, position.substring(4), value);
                    }
                    var log = record();
                    mutate(log, "sample", position.equals("log.row") ? value : item);
                    yield FinioWatch.reviewQueue(position.equals("entries") ? value :
                                    position.equals("entries.row") ? value == null ? List.of() : List.of(value) : List.of(entry),
                            position.equals("log") ? value : log, position.equals("today") ? value : "2026-09-16",
                            warning -> stderr.writeBytes(GbText.encodeUtf8(warning + "\n")));
                }
                case "registry_all" -> FinioRegistry.all(registryInput(target[0], position, value));
                case "coverage" -> {
                    var field = record("offset", 0, "length", 2);
                    if (position.equals("layout.offset+layout.length")) {
                        mutate(field, "offset", value);
                        field.remove("length");
                    } else if (position.equals("layout.offset") || position.equals("layout.length")) {
                        mutate(field, position.substring(7), value);
                    } else if (position.equals("wide_span_refusal")) {
                        field.put("offset", -1);
                        field.put("length", value);
                    }
                    var layout = position.equals("layout") ? value : position.equals("layout.row")
                            ? value == null ? List.of() : List.of(value) : List.of(field);
                    var coverage = Finio.coverage(layout, position.equals("record_length") ? value : 4);
                    yield record("gaps", coverage.gaps().stream().map(s -> record("offset", s.offset(), "length", s.length())).toList(),
                            "overlaps", coverage.overlaps().stream().map(s -> record("offset", s.offset(), "length", s.length())).toList(),
                            "complete", coverage.complete());
                }
                case "registry_coverage" -> FinioRegistry.coverage(registryInput(target[0], position, value));
                case "registry_group" -> FinioRegistry.byAcquisitionClass(registryInput(target[0], position, value));
                case "registry_implementable" -> FinioRegistry.implementable(registryInput(target[0], position, value));
                case "registry_blocked" -> FinioRegistry.blocked(registryInput(target[0], position, value));
                default -> throw new AssertionError(target[0]);
            };
            assertStreams(row, GbText.encodeUtf8(GbPrint.format(result) + "\n"), stderr.toByteArray(), 0);
        } catch (GbRuntimeException error) {
            assertDiagnostic(row, error.code(), error.source(), error.line(), error.column(), error.getMessage());
            stderr.writeBytes(GbText.encodeUtf8(error.diagnostic() + "\n"));
            assertStreams(row, new byte[0], stderr.toByteArray(), 1);
        } catch (GbError error) {
            assertDiagnostic(row, error.code(), error.source(), error.line(), error.column(), error.getMessage());
            var diagnostic = new GbRuntimeException((int) error.code(), error.getMessage(), error.source(),
                    (int) error.line(), (int) error.column());
            stderr.writeBytes(GbText.encodeUtf8(diagnostic.diagnostic() + "\n"));
            assertStreams(row, new byte[0], stderr.toByteArray(), 1);
        }
    }

    private static Object sourceValue(String position, Object value) {
        var src = record("records", List.of("abcdef", "ghijkl"), "offsets", List.of(0, 7),
                "format", "sample", "revision", "1");
        var field = record("concept", "sample", "offset", 0, "length", 2);
        if (position.startsWith("src.")) {
            var path = position.split("\\.");
            mutate(src, path[1], path.length == 2 ? value : value == null ? List.of() : List.of(value));
        } else if (position.equals("lay.offset+lay.length")) {
            mutate(field, "offset", value);
            field.remove("length");
        } else if (position.startsWith("lay.") && !position.equals("lay.row")) {
            mutate(field, position.substring(4), value);
        }
        var result = Finio.sourceValue(position.equals("src") ? value : src,
                position.equals("lay") ? value : List.of(position.equals("lay.row") ? value : field),
                position.equals("record_index") ? value : 0, position.equals("concept") ? value : "sample");
        return record("raw", GbText.decodeUtf8(result.raw().bytes()), "location", result.location(),
                "format", result.format(), "revision", result.revision());
    }

    private static Object registryInput(String function, String position, Object value) {
        if (position.equals("entries")) return value;
        if (position.equals("row")) return List.of(value);
        if (function.equals("registry_all")) {
            return List.of(record("registry_entry", position.equals("registry_entry") ? value : record("id", value)));
        }
        var entry = record("id", "sample", "family", "sample family", "acquisition_class",
                function.equals("registry_blocked") ? "CONTROLLED" : "OPEN",
                "implementation_allowed", true, "blocked_by", "blocked");
        mutate(entry, position.split("\\+")[0], value);
        if (position.equals("acquisition_class+id")) entry.remove("id");
        return List.of(entry);
    }

    private static Object location(String position, Object value) {
        if (position.equals("location")) return value;
        String[] parts = position.split("\\.", 2);
        String kind = parts.length == 1 ? "fixed_width" : parts[0];
        String field = parts[parts.length - 1];
        var loc = switch (kind) {
            case "fixed_width" -> record("kind", kind, "record", 2, "byte_offset", 10, "byte_length", 3);
            case "delimited" -> record("kind", kind, "row", 2, "column", 3);
            case "spreadsheet" -> record("kind", kind, "sheet", "sheet", "row", 2, "column", 3);
            case "xml" -> record("kind", kind, "path", "/sample", "occurrence", 1, "line", 2);
            case "json" -> record("kind", kind, "json_pointer", "/sample");
            default -> throw new AssertionError(kind);
        };
        mutate(loc, field.split("\\+")[0], value);
        if (field.equals("byte_offset+byte_length")) loc.put("byte_length", List.of());
        return loc;
    }

    private static LinkedHashMap<String, Object> record(Object... pairs) {
        var result = new LinkedHashMap<String, Object>();
        for (int i = 0; i < pairs.length; i += 2) mutate(result, (String) pairs[i], pairs[i + 1]);
        return result;
    }

    private static void mutate(Map<String, Object> record, String field, Object value) {
        if (value == null) record.remove(field);
        else record.put(field, value);
    }

    private static void registry(String[] row) {
        var builtin = FinioAll.adapters();
        var adapters = new ArrayList<Object>();
        switch (row[1]) {
            case "queue-only" -> { }
            case "nacha-only" -> adapters.add(builtin.get(0));
            case "evidence-only" -> adapters.addAll(List.of(builtin.get(2), builtin.get(0)));
            case "custom" -> {
                adapters.addAll(builtin);
                adapters.add(Map.of("registry_entry", Map.of("id", "sample.format", "family", "sample",
                        "acquisition_class", "PUBLIC_VENDOR", "implementation_allowed", true)));
            }
            case "queue-clash" -> {
                adapters.addAll(builtin);
                adapters.add(Map.of("registry_entry", Map.of("id", "fix")));
            }
            case "adapter-clash" -> {
                adapters.addAll(builtin);
                adapters.add(builtin.get(0));
            }
            default -> throw new AssertionError(row[1]);
        }
        var out = new ByteArrayOutputStream();
        PrintStream previous = System.out;
        try (var capture = new PrintStream(out, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            Example09TheAcquisitionQueue.run(adapters);
            assertStreams(row, out.toByteArray(), new byte[0], 0);
        } catch (GbRuntimeException error) {
            assertDiagnostic(row, error.code(), error.source(), error.line(), error.column(), error.getMessage());
            assertStreams(row, out.toByteArray(), GbText.encodeUtf8(error.diagnostic() + "\n"), 1);
        } finally {
            System.setOut(previous);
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
            } else if ("malformed-name".equals(mode) || mode.startsWith("ach-")) {
                damage(cwd, PAYROLL, "malformed-name".equals(mode) ? "invalid-utf8" : mode.substring(4), 244);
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
        if (mode.startsWith("xml-")) {
            var path = PAIN.resolve("payments.xml");
            int offset = Files.readString(cwd.resolve(path)).indexOf("<Nm>") + 4;
            damage(cwd, path, mode.substring(4), offset);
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
            if (process.exitValue() != 0) assertCliDiagnostic(cwd, row);
            if ("tracked".equals(mode)) {
                assertArrayEquals(Files.readAllBytes(REPO.resolve("examples/finio_cookbook/" + name + ".out")),
                        Files.readAllBytes(out));
            }
            assertFalse(Files.exists(cwd.resolve("artifact.xml")));
        } finally {
            if (process.isAlive()) process.destroyForcibly();
        }
    }

    private static void assertCliDiagnostic(Path cwd, String[] row) throws Exception {
        Path report = cwd.resolve("diagnostic");
        String classes = REPO.resolve("java/target/classes") + java.io.File.pathSeparator
                + REPO.resolve("java/target/test-classes");
        var command = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", classes, DiagnosticProbe.class.getName(), row[2], report.toString())
                .directory(cwd.toFile())
                .redirectOutput(cwd.resolve("probe.stdout").toFile())
                .redirectError(cwd.resolve("probe.stderr").toFile());
        command.environment().remove("JDK_JAVA_OPTIONS");
        Process probe = command.start();
        try {
            assertTrue(probe.waitFor(20, TimeUnit.SECONDS));
            assertEquals(0, probe.exitValue(), () -> {
                try {
                    return Files.readString(cwd.resolve("probe.stderr"));
                } catch (IOException error) {
                    throw new java.io.UncheckedIOException(error);
                }
            });
            try (var diagnostic = new DataInputStream(Files.newInputStream(report))) {
                assertDiagnostic(row, diagnostic.readInt(), diagnostic.readUTF(), diagnostic.readInt(),
                        diagnostic.readInt(), diagnostic.readUTF());
            }
        } finally {
            if (probe.isAlive()) probe.destroyForcibly();
        }
    }

    public static final class DiagnosticProbe {
        public static void main(String[] args) throws IOException {
            try {
                switch (args[0]) {
                    case "02_where_a_value_came_from" -> Example02WhereAValueCameFrom.run();
                    case "07_what_was_not_claimed" -> Example07WhatWasNotClaimed.run();
                    case "08_writing_and_refusing" -> Example08WritingAndRefusing.run();
                    case "09_the_acquisition_queue" -> Example09TheAcquisitionQueue.run(FinioAll.adapters());
                    case "10_keeping_them_current" -> Example10KeepingThemCurrent.main(new String[0]);
                    default -> throw new AssertionError(args[0]);
                }
            } catch (GbRuntimeException error) {
                try (var diagnostic = new DataOutputStream(Files.newOutputStream(Path.of(args[1])))) {
                    diagnostic.writeInt(error.code());
                    diagnostic.writeUTF(error.source());
                    diagnostic.writeInt(error.line());
                    diagnostic.writeInt(error.column());
                    diagnostic.writeUTF(error.getMessage());
                }
                return;
            }
            throw new AssertionError("Expected a CLI refusal");
        }
    }

    private static void damage(Path cwd, Path relative, String damage, int offset) throws IOException {
        Path path = cwd.resolve(relative);
        byte[] data = Files.readAllBytes(Files.exists(path) ? path : REPO.resolve(relative));
        switch (damage) {
            case "bom" -> {
                byte[] withBom = new byte[data.length + 3];
                withBom[0] = (byte) 0xef;
                withBom[1] = (byte) 0xbb;
                withBom[2] = (byte) 0xbf;
                System.arraycopy(data, 0, withBom, 3, data.length);
                data = withBom;
            }
            case "invalid-utf8" -> data[offset] = (byte) 0xff;
            case "truncated" -> data = Arrays.copyOf(data, data.length / 2);
            case "wrong-format" -> data = GbText.encodeUtf8("not a financial document\n");
            default -> throw new AssertionError(damage);
        }
        Files.write(path, data);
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

    @SuppressWarnings("unchecked")
    private static void io(Path cwd, String[] row) throws IOException {
        String[] target = row[2].split("/");
        String function = target[0], position = target[1];
        Object value = "missing".equals(row[1]) || position.equals("fixture") ? null : value(row[1]);
        var registry = FinioAll.registry();
        var reg = record("adapters", List.of(), "ids", List.of());
        if (position.equals("reg.adapters.row")) reg.put("adapters", value == null ? List.of() : List.of(value));
        else if (position.equals("reg.adapters.id")) {
            var adapter = record();
            mutate(adapter, "id", value);
            reg.put("adapters", List.of(adapter));
        }
        else if (position.startsWith("reg.")) mutate(reg, position.substring(4), value);
        Object registryArg = position.equals("reg") ? value : position.startsWith("reg.") ? reg : registry;
        boolean ach = target.length > 2 && target[2].equals("ach");
        String mode = target.length > 2 ? target[3] : "explicit";
        Path fixture = ach ? PAYROLL : PAIN.resolve("payments.xml");
        Path artifact = cwd.resolve("artifact.xml");
        try {
            switch (function) {
                case "read_text", "read_file" -> {
                    var options = record();
                    if (!mode.equals("automatic")) options.put("adapter", ach ? "aba.nacha" : "iso20022.pain001");
                    if (mode.equals("explicit")) options.put("framing", "lines");
                    if (position.equals("options.record_length")) options.put("framing", "fixed");
                    if (position.equals("options.record_terminator")) options.put("framing", "terminated");
                    if (position.equals("options.framing+options.revision")) {
                        mutate(options, "framing", value);
                        options.put("revision", "does-not-exist");
                    } else if (position.startsWith("options.")) mutate(options, position.substring(8), value);
                    Object opts = position.equals("options") ? value : options;
                    Path input = REPO.resolve(fixture);
                    if (position.equals("fixture")) {
                        Files.createDirectories(cwd.resolve(fixture).getParent());
                        int offset = ach ? 244 : Files.readString(input).indexOf("<Nm>") + 4;
                        damage(cwd, fixture, row[1], offset);
                        input = cwd.resolve(fixture);
                    }
                    var doc = function.equals("read_text")
                            ? Finio.readText(registryArg, position.equals("text") ? value :
                                    new Finio.Raw(Files.readAllBytes(input)), opts)
                            : Finio.readFile(registryArg, position.equals("path") ? value : input, opts, cwd);
                    assertStreams(row, GbText.encodeUtf8(doc.get("adapter") + "\n" + GbPrint.format(doc.get("revision")) + "\n"), new byte[0], 0);
                }
                case "classify_write", "write_text" -> {
                    if (position.equals("allow_lossy")) fixture = PAIN.resolve("long_name.xml");
                    var doc = Finio.readFile(registry, REPO.resolve(fixture), Map.of());
                    var input = (Map<String, Object>) mutable(record("adapter", doc.adapter(), "revision", doc.revision(),
                            "records", doc.records(), "entities", doc.entities(), "source", record("text", doc.source().text())));
                    if (position.equals("doc.records+doc.entities")) {
                        input.remove("records");
                        input.put("entities", value == null ? record() : value);
                    } else if (position.startsWith("doc.")) {
                        var path = new ArrayList<>(List.of(position.substring(4).split("\\.")));
                        if (path.size() > 1 && path.get(0).equals("records")) {
                            String concept = path.size() > 2 ? path.get(2) : "";
                            path.add(1, switch (concept) {
                                case "message_id" -> "0";
                                case "payment_info_id", "debtor" -> "1";
                                default -> "2";
                            });
                        }
                        if (path.size() > 2 && path.get(1).equals("blocks")) path.add(2, "0");
                        if (path.get(path.size() - 1).equals("row")) {
                            path.remove(path.size() - 1);
                            if (!(path.get(path.size() - 1).equals("2") || path.get(path.size() - 1).equals("0"))) path.add("0");
                        }
                        Object parent = input;
                        for (String segment : path.subList(0, path.size() - 1))
                            parent = parent instanceof List<?> list ? list.get(Integer.parseInt(segment)) : ((Map<?, ?>) parent).get(segment);
                        String leaf = path.get(path.size() - 1);
                        if (parent instanceof List<?> list) {
                            if (value == null) list.clear();
                            else ((List<Object>) list).set(Integer.parseInt(leaf), value);
                        } else mutate((Map<String, Object>) parent, leaf, value);
                    }
                    Object arg = position.equals("doc") ? value : input;
                    if (function.equals("classify_write")) {
                        assertStreams(row, GbText.encodeUtf8(GbPrint.format(Finio.classifyWrite(registryArg, arg)) + "\n"), new byte[0], 0);
                    } else {
                        var written = Finio.writeText(registryArg, arg, position.equals("allow_lossy") ?
                                value == null ? false : value : true);
                        byte[] bytes;
                        if (written.get("text") instanceof Finio.Raw raw) bytes = raw.bytes();
                        else if (written.get("text") instanceof String text) bytes = GbText.encodeUtf8(text);
                        else throw new GbOps.Site("probe.bas", 9, 1).error(1004,
                                "write expects a path string or file reference, and the text to write");
                        Files.write(artifact, bytes);
                        assertStreams(row, new byte[0], new byte[0], 0);
                        assertArrayEquals(decode(row[11]), Files.readAllBytes(artifact), "artifact");
                    }
                }
                default -> throw new AssertionError(function);
            }
        } catch (GbRuntimeException error) {
            assertDiagnostic(row, error.code(), error.source(), error.line(), error.column(), error.getMessage());
            error.addCallerFrame(new GbRuntimeException.Frame("(top level)", null, "probe.bas",
                    function.startsWith("read_") ? 6 : position.startsWith("doc.") || position.equals("allow_lossy") ? 7 : 6, 1));
            assertStreams(row, new byte[0], GbText.encodeUtf8(error.diagnostic() + "\n"), 1);
            assertFalse(Files.exists(artifact));
        } catch (Finio.ReadException error) {
            assertDiagnostic(row, error.code(), error.source(), error.line(), error.column(), error.getMessage());
            assertStreams(row, new byte[0], GbText.encodeUtf8(error.diagnostic() + "\n"), 1);
        }
    }

    private static GbFunction callback(String name, int arity, Object result) {
        return new GbFunction(new GbFunction.Name(name, null), arity, args -> result);
    }

    private static void custom(Path cwd, String[] row) throws IOException {
        String[] target = row[2].split("/");
        String function = target[0], position = target[1];
        Object value = switch (row[1]) {
            case "missing" -> null;
            case "true" -> true;
            default -> value(row[1]);
        };
        var fields = record("id", "sample.format", "revisions", List.of("1"),
                "recognise", callback("recogniser", 1, record("classification", "exact", "framing", "lines")),
                "read", callback("reader", 2, record()), "validate", callback("validator", 1, List.of()),
                "write", callback("writer", 1, record("text", "custom payload")),
                "classify_write", callback("classifier", 1, record("classification", "representable")),
                "registry_entry", record("id", "sample.format", "state", "discovered", "acquisition_class", "OPEN"),
                "byte_fidelity", false, "semantic_fidelity", true);
        if (position.equals("revisions.row")) {
            fields.put("revisions", value == null ? List.of() : List.of(value));
        } else if (position.startsWith("registry_entry.")) {
            var entry = record("id", "sample.format", "state", "discovered", "acquisition_class", "OPEN");
            String[] path = position.substring("registry_entry.".length()).split("\\.");
            if (path.length == 2) {
                var child = record("source_url_or_reference", "https://example.invalid/spec",
                        "date_retrieved", "2026-09-15", "note", "synthetic");
                if (path[0].equals("specification_sources")) child.put("source_type", "standards_body");
                else child.putAll(record("name", "sample", "licence", "synthetic",
                        "usage", "permitted", "redistribution", "permitted"));
                if (!path[1].equals("row")) mutate(child, path[1], value);
                Object item = path[1].equals("row") ? value : child;
                entry.put(path[0], item == null ? List.of() : List.of(item));
            } else {
                String[] keys = path[0].split("\\+");
                mutate(entry, keys[0], value);
                if (keys.length > 1) entry.remove(keys[1]);
            }
            fields.put("registry_entry", entry);
        } else if (!position.equals("spec")) {
            String[] keys = position.split("\\+");
            mutate(fields, keys[0], value);
            if (keys.length > 1) fields.remove(keys[1]);
        }
        Object spec = position.equals("spec") ? value : fields;
        var reg = record("adapters", List.of(spec), "ids", List.of("sample.format"));
        var doc = record("adapter", "sample.format", "revision", "1");
        Path artifact = cwd.resolve("artifact.xml");
        try {
            Object result = switch (function) {
                case "adapter" -> GbOps.type(Finio.adapter(spec));
                case "read_text" -> Finio.readText(reg, "custom payload", record("adapter", "sample.format")).get("byte_fidelity");
                case "validate" -> Finio.validate(reg, doc).size();
                case "classify_write" -> Finio.classifyWrite(reg, doc).get("classification");
                case "write_text" -> Finio.writeText(reg, doc).get("byte_fidelity");
                case "write_file" -> Finio.writeFile(reg, doc, artifact).get("byte_fidelity");
                default -> throw new AssertionError(function);
            };
            assertStreams(row, GbText.encodeUtf8(GbPrint.format(result) + "\n"), new byte[0], 0);
            if (function.equals("write_file")) assertArrayEquals(decode(row[11]), Files.readAllBytes(artifact));
        } catch (GbRuntimeException error) {
            assertDiagnostic(row, error.code(), error.source(), error.line(), error.column(), error.getMessage());
            error.addCallerFrame(new GbRuntimeException.Frame("(top level)", null, "probe.bas", 22, 1));
            assertStreams(row, new byte[0], GbText.encodeUtf8(error.diagnostic() + "\n"), 1);
            assertFalse(Files.exists(artifact));
        }
    }

    private static void dispatch(Path cwd, String[] row) throws Exception {
        var registry = FinioAll.registry();
        Path fixture = row[1].equals("nacha") ? PAYROLL : PAIN.resolve("payments.xml");
        var doc = Finio.readFile(registry, REPO.resolve(fixture), Map.of());
        var source = doc.source();
        var input = record("adapter", doc.adapter(), "revision", doc.revision(),
                "records", doc.records(), "entities", doc.entities(), "source",
                record("text", source.text(), "terminators", source.terminators(),
                        "framing", source.framing(), "record_terminator", source.recordTerminator()));
        Path artifact = cwd.resolve("artifact.xml");
        String stdout = switch (row[2]) {
            case "validate" -> Finio.validate(registry, input).size() + "\n";
            case "classify_write" -> Finio.classifyWrite(registry, input).get("classification") + "\n";
            case "write_text" -> {
                Object text = Finio.writeText(registry, input, true).get("text");
                Files.write(artifact, text instanceof Finio.Raw raw ? raw.bytes() : GbText.encodeUtf8((String) text));
                yield "";
            }
            case "write_file" -> {
                Finio.writeFile(registry, input, artifact, true);
                yield "";
            }
            default -> throw new AssertionError(row[2]);
        };
        assertStreams(row, GbText.encodeUtf8(stdout), new byte[0], 0);
        if (row[2].startsWith("write_")) {
            assertArrayEquals(decode(row[11]), Files.readAllBytes(artifact), "artifact");
        }
    }

    private static Object mutable(Object value) {
        if (value instanceof Map<?, ?> map) {
            var out = record();
            map.forEach((k, v) -> out.put((String) k, mutable(v)));
            return out;
        }
        if (value instanceof List<?> list) return new ArrayList<>(list.stream().map(FinioCookbookWave403Test::mutable).toList());
        return value;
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
            case "i32_below" -> GbNumber.integer(2147483647L);
            case "i64_below" -> GbNumber.integer(Long.MAX_VALUE);
            case "u64" -> GbNumber.parse("18446744073709551616");
            case "u64_above" -> GbNumber.parse("18446744073709551617");
            case "negative_i32" -> GbNumber.parse("-2147483648");
            case "negative_i64" -> GbNumber.parse("9223372036854775808").negate();
            case "negative_u64" -> GbNumber.parse("-18446744073709551616");
            case "negative_decimal" -> GbNumber.parse("-2147483648.000000001");
            case "negative_binary64" -> GbNumber.inexact(-2147483648d);
            case "positive_decimal" -> GbNumber.parse("2147483648.000000001");
            case "positive_binary64" -> GbNumber.inexact(2147483648d);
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
        assertFalse(row[6].isEmpty(), () -> "unexpected diagnostic: " + source + ":" + line + ":" + column + ": " + message);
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
