package org.gbasic.migration.stdlib;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.runtime.GbWarnings;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

class Wave4AuditMatrixTest {
    @TestFactory
    Stream<DynamicTest> nativeCases() throws Exception {
        try (var reader = new BufferedReader(new InputStreamReader(
                getClass().getResourceAsStream("/wave-4-audit-native.tsv"), StandardCharsets.UTF_8))) {
            return reader.lines().map(line -> line.split("\t", -1))
                    .map(row -> DynamicTest.dynamicTest(row[0] + "/" + row[1], () -> compare(row))).toList().stream();
        }
    }

    private static void compare(String[] row) {
        var warnings = new ByteArrayOutputStream();
        var previous = System.err;
        try (var output = new PrintStream(warnings, true, StandardCharsets.UTF_8)) {
            System.setErr(output);
            GbWarnings.inNewRun(() -> compareInRun(row, output, warnings));
        } finally {
            System.setErr(previous);
        }
    }

    private static void compareInRun(String[] row, PrintStream stderr, ByteArrayOutputStream captured) {
        String out = "";
        int exit = 0;
        try {
            out = GbPrint.format(invoke(row[0], row[1])) + "\n";
        } catch (GbRuntimeException ex) {
            exit = 1;
            assertDiagnostic(row, ex);
            ex.addCallerFrame(new GbRuntimeException.Frame("(top level)", null, "<audit probe>", 6, 1));
            stderr.println(ex.diagnostic());
        } catch (GbError ex) {
            exit = 1;
            var error = new GbRuntimeException((int) ex.code(), ex.getMessage(), ex.source(), (int) ex.line(), (int) ex.column());
            assertDiagnostic(row, error);
            stderr.println(error.diagnostic());
        }
        assertEquals(row[2], Integer.toString(exit), captured.toString(StandardCharsets.UTF_8));
        if (row[0].equals("accrue")) {
            assertEquals("17650551237.528869\n", decoded(row[3]));
            assertEquals("17650551237.528871\n", out);
        } else {
            assertEquals(decoded(row[3]), out);
        }
        assertArrayEquals(Base64.getDecoder().decode(row[4]), captured.toByteArray());
    }

    private static void assertDiagnostic(String[] row, GbRuntimeException ex) {
        assertEquals(row[5], Integer.toString(ex.code()), ex.diagnostic());
        assertEquals(row[6], ex.source());
        assertEquals(row[7], Integer.toString(ex.line()));
        assertEquals(row[8], Integer.toString(ex.column()));
        assertEquals(decoded(row[9]), ex.getMessage());
    }

    private static String decoded(String value) {
        return GbText.decodeUtf8(Base64.getDecoder().decode(value));
    }

    private static Object invoke(String category, String key) {
        if (category.startsWith("type-")) return typeSite(category.substring(5), key);
        if (category.equals("warning-width")) return warnWidth(key);
        if (category.equals("warning-field")) return warnField(key);
        if (category.startsWith("boundary-")) return boundary(category.substring(9), key);
        Object value = value(key);
        if (category.startsWith("source-")) {
            var src = Finio.record("records", List.of("abc"), "offsets",
                    List.of(category.equals("source-base") ? value : 0), "format", "test", "revision", "v");
            var field = Finio.record("concept", "x", "offset", category.equals("source-offset") ? value : 0,
                    "length", category.equals("source-length") ? value : 2);
            var result = Finio.sourceValue(src, List.of(field), category.equals("source-index") ? value : 0, "x");
            return Finio.record("raw", raw(result.raw()), "location", result.location(), "format", result.format(),
                    "revision", result.revision());
        }
        if (category.equals("registry-input")) return Finio.checkRegistryEntry(value);
        if (category.equals("registry-implementable")) {
            return FinioRegistry.implementable(List.of(Finio.record("id", "demo", "acquisition_class", "OPEN",
                    "implementation_allowed", value)));
        }
        if (category.startsWith("registry-")) {
            var entry = Finio.record("id", "demo", "state", category.substring(9), "acquisition_class", "OPEN",
                    "specification_sources", List.of(Finio.record("source_type", "specification",
                            "source_url_or_reference", "local", "date_retrieved", "2025-01-01")));
            if (!key.equals("empty")) entry.put("implementation_allowed", value);
            return Finio.checkRegistryEntry(entry);
        }
        return switch (category) {
            case "open-width" -> Finio.openText(new Finio.Raw("abcdef"), Map.of("format", "test", "revision", "v",
                    "framing", "fixed", "record_length", value)).records().stream().map(Wave4AuditMatrixTest::raw).toList();
            case "read-width" -> Finio.readText(FinioAll.registry(), new Finio.Raw("6" + " ".repeat(93)),
                    Map.of("adapter", "aba.nacha", "framing", "fixed", "record_length", value,
                            "revision", "unresolved")).source().records().size();
            case "layout-offset" -> Finio.layout((Object) List.of(Finio.record("concept", "x", "offset", value, "length", 2)));
            case "layout-length" -> Finio.layout((Object) List.of(Finio.record("concept", "x", "offset", 0, "length", value)));
            case "coverage-offset" -> coverage(value, 2, 4);
            case "coverage-length" -> coverage(-1, value, 4);
            case "coverage-width" -> coverage(0, 2, value);
            case "set-index" -> FinioNacha.setField(Map.of("records", List.of()), value, "x", "");
            case "classify" -> Finio.classifyWrite(FinioAll.registry(), Map.of("adapter", "aba.nacha"));
            case "accrue" -> Finance.accrue(Money.of("USD", "25.000001"), GbNumber.integer(2147483648L),
                    GbDateTime.parseCivil("2025-02-01"), GbDateTime.parseCivil("2025-06-01"), "actual/365").text();
            case "warn" -> warn(key);
            default -> throw new AssertionError(category);
        };
    }

    private static Object typeValue(String key) {
        return switch (key) {
            case "numeric-text" -> "1";
            case "text-type" -> "abc";
            case "boolean-type" -> true;
            case "array-type" -> List.of();
            case "record-type" -> Map.of();
            default -> value(key);
        };
    }

    private static Object typeSite(String site, String key) {
        Object v = typeValue(key);
        var layout = List.of(new Finio.Field("x", 0, 1));
        var reg = FinioAll.registry();
        return switch (site) {
            case "render-layout" -> raw(Finio.render(v, Map.of("x", "A")));
            case "render-values" -> raw(Finio.render(layout, v));
            case "render-row" -> raw(Finio.render(List.of(v), Map.of()));
            case "render-concept" -> raw(Finio.render(List.of(Finio.record("concept", v, "offset", 0, "length", 1)), Map.of()));
            case "render-offset" -> raw(Finio.render(List.of(Finio.record("concept", "x", "offset", v, "length", 1)), Map.of("x", "A")));
            case "render-length" -> raw(Finio.render(List.of(Finio.record("concept", "x", "offset", 0, "length", v)), Map.of("x", "A")));
            case "render-value" -> raw(Finio.render(layout, Map.of("x", v)));
            case "layout" -> Finio.layout(v);
            case "layout-row" -> Finio.layout((Object) List.of(v));
            case "concepts-row" -> Finio.concepts((Object) List.of(v));
            case "source-text" -> Finio.sourceText(v);
            case "describe-location" -> Finio.describeLocation(v);
            case "coverage-layout" -> coverageResult(Finio.coverage(v, 1));
            case "coverage-width" -> coverage(0, 1, v);
            case "adapter" -> Finio.adapter(v);
            case "find-adapter" -> Finio.findAdapter(v, "aba.nacha");
            case "identify" -> Finio.identify(reg, v);
            case "read-options" -> Finio.readText(reg, "ABC", v);
            case "validate" -> Finio.validate(reg, v);
            case "classify" -> Finio.classifyWrite(reg, v);
            case "write" -> Finio.writeText(reg, v);
            default -> throw new AssertionError(site);
        };
    }

    private static Object warnWidth(String key) {
        var value = switch (key) {
            case "space-number" -> " +.1e+3 ";
            case "hex-text" -> "0x1";
            case "long-number" -> "1".repeat(48);
            default -> typeValue(key);
        };
        return FinioNacha.validateDoc(Finio.record("records", List.of(
                        Finio.record("kind", "file_header", "raw", "A", "byte_length", value)),
                "entities", Finio.record("header", value("unknown"), "control", value("unknown"), "batches", List.of())));
    }

    @SuppressWarnings("unchecked")
    private static Object warnField(String target) {
        var doc = Finio.readFile(FinioAll.registry(), "tests/finio/nacha/payroll.ach", Map.of(), Path.of(".."));
        var records = (List<Map<String, Object>>) doc.get("records");
        var entities = (Map<String, Object>) doc.get("entities");
        var batch = ((List<Map<String, Object>>) entities.get("batches")).get(0);
        String[] parts = target.split("-", 2);
        Object index;
        String name;
        Object newValue;
        if (parts.length == 1) {
            index = entities.get("header");
            name = target;
            newValue = 1;
        } else if (target.endsWith("-class")) {
            index = batch.get(parts[1].startsWith("header") ? "header" : "control");
            name = "service_class_code";
            newValue = 1;
        } else {
            index = (parts[0].equals("batch") ? batch : entities).get("control");
            name = switch (parts[1]) {
                case "count", "entry-count" -> "entry_addenda_count";
                case "batch-count" -> "batch_count";
                case "hash" -> "entry_hash";
                case "debit" -> "total_debit_amount";
                case "credit" -> "total_credit_amount";
                default -> throw new AssertionError(target);
            };
            newValue = "1";
        }
        int i = org.gbasic.migration.runtime.GbOps.number(index).exactValue().intValueExact();
        var row = new LinkedHashMap<>(records.get(i));
        var fields = new LinkedHashMap<>((Map<String, Object>) row.get("fields"));
        var field = new LinkedHashMap<>((Map<String, Object>) fields.get(name));
        field.put(name.startsWith("total_") ? "cents" : "value", newValue);
        fields.put(name, field);
        row.put("fields", fields);
        var updated = new java.util.ArrayList<>(records);
        updated.set(i, row);
        doc.put("records", updated);
        return FinioNacha.validateDoc(doc).size();
    }

    private static Object boundary(String kind, String key) {
        Object number = switch (key) {
            case "i64-min", "nan", "inf", "neg-inf" -> value(key);
            default -> GbNumber.parse(key);
        };
        if (kind.startsWith("source-")) {
            var src = Finio.record("records", List.of("αbcdef", "uvwxyz"), "offsets",
                    List.of(kind.equals("source-base") ? number : 13, 21), "format", "test", "revision", "v");
            var field = Finio.record("concept", "x", "offset", kind.equals("source-offset") ? number : 1,
                    "length", kind.equals("source-length") ? number : 3);
            var result = Finio.sourceValue(src, List.of(field), kind.equals("source-index") ? number : 0, "x");
            return Finio.record("raw", raw(result.raw()), "location", result.location(), "format", result.format(),
                    "revision", result.revision());
        }
        var options = Map.of("adapter", "aba.nacha", "framing", "fixed", "record_length", number,
                "revision", "unresolved");
        return switch (kind) {
            case "open" -> {
                var src = Finio.openText(new Finio.Raw("αbcdef"), Map.of("format", "test", "revision", "v",
                        "framing", "fixed", "record_length", number));
                yield List.of(src.records().stream().map(Wave4AuditMatrixTest::raw).toList(), src.offsets());
            }
            case "read" -> {
                var src = Finio.readText(FinioAll.registry(), new Finio.Raw("6" + " ".repeat(93)), options).source();
                yield List.of(src.records().size(), src.offsets());
            }
            case "file" -> {
                var doc = Finio.readFile(FinioAll.registry(), "tests/finio/nacha/payroll.ach", options, Path.of(".."));
                var src = (Map<?, ?>) doc.get("source");
                yield List.of(((List<?>) src.get("records")).size(), src.get("offsets"));
            }
            case "set" -> {
                var first = Finio.record("kind", "file_header", "raw", "1a", "fields", Map.of());
                var second = Finio.record("kind", "batch_header", "raw", "5b", "fields", Map.of());
                var doc = (Map<?, ?>) FinioNacha.setField(Map.of("records", List.of(first, second)),
                        number, "record_type", "9");
                yield ((List<?>) doc.get("records")).stream().map(r -> ((Map<?, ?>) r).get("raw"))
                        .map(r -> r instanceof Finio.Raw bytes ? raw(bytes) : r).toList();
            }
            case "batch" -> {
                var records = List.of("1", "2").stream().map(id -> Finio.record("fields",
                        Finio.record("receiving_dfi_identification", Map.of("status", "ok", "value", id),
                                "amount", Map.of("status", "missing"), "transaction_code", Map.of()))).toList();
                yield FinioNacha.batchTotals(records,
                        Map.of("entries", List.of(Map.of("entry", number, "addenda", List.of()))));
            }
            case "read-field" -> {
                var src = Finio.record("records", List.of("abc", "xyz"), "offsets", List.of(0, 10),
                        "format", "test", "revision", "v");
                var result = Finio.readField(src, List.of(new Finio.Field("x", 0, 1)), number, "x", "text");
                yield List.of(result.status(), raw((Finio.Raw) result.value()), raw(result.raw()), result.source().location());
            }
            case "render-offset" -> raw(Finio.render(List.of(Finio.record("concept", "x", "offset", number, "length", 1)),
                    Map.of("x", "A")));
            case "render-length" -> raw(Finio.render(List.of(Finio.record("concept", "x", "offset", 0, "length", number)),
                    Map.of("x", "A")));
            case "layout-offset" -> Finio.layout((Object) List.of(Finio.record("concept", "x", "offset", number, "length", 1)));
            case "layout-length" -> Finio.layout((Object) List.of(Finio.record("concept", "x", "offset", 0, "length", number)));
            case "location" -> Finio.describeLocation(Finio.record("kind", "fixed_width", "record", 0,
                    "byte_offset", number, "byte_length", 1));
            case "coverage-offset" -> coverage(number, 1, 4);
            case "coverage-length" -> coverage(0, number, 4);
            case "coverage-width" -> coverage(0, 1, number);
            default -> throw new AssertionError(kind);
        };
    }

    private static Map<String, Object> coverage(Object offset, Object length, Object width) {
        return coverageResult(Finio.coverage(List.of(Finio.record("offset", offset, "length", length)), width));
    }

    private static Map<String, Object> coverageResult(Finio.Coverage result) {
        return Finio.record("gaps", result.gaps().stream().map(Wave4AuditMatrixTest::span).toList(),
                "overlaps", result.overlaps().stream().map(Wave4AuditMatrixTest::span).toList(),
                "complete", result.complete());
    }

    private static Map<String, Object> span(Finio.Span span) {
        return Finio.record("offset", span.offset(), "length", span.length());
    }

    private static String raw(Finio.Raw raw) { return GbText.decodeUtf8(raw.bytes()); }

    private static Object value(String key) {
        return switch (key) {
            case "nan" -> GbNumber.inexact(Double.longBitsToDouble(0xfff8000000000000L));
            case "inf" -> GbNumber.inexact(Double.POSITIVE_INFINITY);
            case "neg-inf" -> GbNumber.inexact(Double.NEGATIVE_INFINITY);
            case "i32" -> GbNumber.parse("2147483648");
            case "i53" -> GbNumber.parse("9007199254740992");
            case "i53-next" -> GbNumber.parse("9007199254740993");
            case "i64-max" -> GbNumber.parse("9223372036854775807");
            case "neg-i64-literal" -> GbNumber.inexact(-0x1p63);
            case "i64-min" -> GbNumber.integer(Long.MIN_VALUE);
            case "u64" -> GbNumber.parse("18446744073709551616");
            case "fraction" -> GbNumber.parse("1.25");
            case "zero" -> 0;
            case "one" -> 1;
            case "two" -> 2;
            case "true" -> true;
            case "false" -> false;
            case "unknown" -> GbPrint.Missing.UNKNOWN;
            case "nothing" -> GbPrint.Missing.NOTHING;
            case "usd" -> Money.of("USD", "1");
            case "eur" -> Money.of("EUR", "1");
            case "text" -> "1";
            default -> null;
        };
    }

    private static Money warn(String function) {
        var rate = GbNumber.integer(9007199254740993L);
        var payment = Money.of("USD", "-25.000001");
        var zero = Money.of("USD", "0");
        return switch (function) {
            case "pv" -> Finance.pv(rate, 4, payment, zero);
            case "pmt" -> Finance.pmt(rate, 4, Money.of("USD", "25.000001"), zero);
            case "fv" -> Finance.fv(rate, 4, payment, zero);
            default -> throw new AssertionError(function);
        };
    }

    @Test
    void repeatedRefusalsWarnOnceWithinEachRun() {
        var buffer = new ByteArrayOutputStream();
        var previous = System.err;
        try (var output = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
            System.setErr(output);
            for (int run = 0; run < 2; run++) {
                GbWarnings.inNewRun(() -> {
                    assertThrows(GbError.class, () -> warn("pv"));
                    assertThrows(GbError.class, () -> warn("pmt"));
                    assertThrows(GbError.class, () -> warn("fv"));
                });
                assertEquals(run + 1, buffer.toString(StandardCharsets.UTF_8).lines().count());
            }
        } finally {
            System.setErr(previous);
        }
    }
}
