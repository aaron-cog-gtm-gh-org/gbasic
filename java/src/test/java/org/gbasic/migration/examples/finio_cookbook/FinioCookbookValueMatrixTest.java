package org.gbasic.migration.examples.finio_cookbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.gbasic.migration.runtime.GbCodec;
import org.gbasic.migration.runtime.GbFunction;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRecord;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbWarnings;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Finio;
import org.gbasic.migration.stdlib.FinioAll;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ResourceLock(Resources.SYSTEM_ERR)
class FinioCookbookValueMatrixTest {
    private static final Path REPO = Path.of(System.getProperty("gbasic.repo.root")).toAbsolutePath().normalize();

    @TestFactory
    Stream<DynamicTest> nativeValues() throws IOException {
        List<String> rows;
        try (var oracle = getClass().getResourceAsStream("/wave-4-02-finio-value-matrix.tsv")) {
            assertNotNull(oracle);
            rows = new String(oracle.readAllBytes(), StandardCharsets.UTF_8).lines().skip(1).toList();
        }
        assertTrue(rows.size() > 500);
        var reg = FinioAll.registry();
        var payload = new Finio.Raw(Files.readAllBytes(REPO.resolve("tests/finio/nacha/payroll.ach")));
        var doc = Finio.readText(reg, payload, Map.of());
        return rows.stream().map(line -> line.split("\t", -1)).map(row ->
                DynamicTest.dynamicTest(row[0], () -> compare(row, reg, payload, doc)));
    }

    private static void compare(String[] row, Finio.Registry reg, Finio.Raw payload, Finio.Document doc) {
        var json = GbCodec.decodeJson(text(row[2]));
        assertTrue(json.ok(), json.why());
        var args = (List<?>) materialize(json.value(), reg, payload, doc);
        compareArguments(row, args);
        if ("validate".equals(row[1]) && args.get(1) instanceof Map<?, ?> document
                && document.get("adapter") instanceof String adapter
                && List.of("bai2", "iso20022.camt053", "ofx", "iso20022.pain001").contains(adapter)) {
            compareArguments(row, List.of(args.get(0), asGbRecords(document)));
        }
    }

    private static Object asGbRecords(Object value) {
        if (value instanceof List<?> list) return list.stream().map(FinioCookbookValueMatrixTest::asGbRecords).toList();
        if (value instanceof Map<?, ?> map) {
            return GbRecord.of(map.entrySet().stream()
                    .map(entry -> new GbRecord.Field((String) entry.getKey(), asGbRecords(entry.getValue())))
                    .toArray(GbRecord.Field[]::new));
        }
        return value;
    }

    private static void compareArguments(String[] row, List<?> args) {
        var stderr = new ByteArrayOutputStream();
        var previous = System.err;
        try (var capture = new PrintStream(stderr, true, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            GbWarnings.inNewRun(() -> compareOutput(row, args, stderr));
        } finally {
            System.setErr(previous);
        }
    }

    private static void compareOutput(String[] row, List<?> args, ByteArrayOutputStream stderr) {
        byte[] stdout = {};
        GbRuntimeException problem = null;
        int status = 0;
        try {
            stdout = (GbPrint.format(invoke(row[1], args)) + "\n").getBytes(StandardCharsets.UTF_8);
        } catch (GbRuntimeException error) {
            problem = error;
            status = 1;
            error.addCallerFrame(new GbRuntimeException.Frame("main", null, "probe.bas", Integer.parseInt(row[3]), 5));
            System.err.println(error.diagnostic());
        }
        assertEquals(Integer.parseInt(row[4]), status, problem == null ? "" : problem.diagnostic());
        assertArrayEquals(bytes(row[5]), stdout);
        byte[] diagnostic = stderr.toByteArray();
        if (problem != null) {
            GbRuntimeException error = problem;
            assertAll(
                    () -> assertArrayEquals(bytes(row[6]), diagnostic),
                    () -> assertEquals(Integer.parseInt(row[7]), error.code()),
                    () -> assertEquals(row[8], error.source()),
                    () -> assertEquals(Integer.parseInt(row[9]), error.line()),
                    () -> assertEquals(Integer.parseInt(row[10]), error.column()),
                    () -> assertEquals(text(row[11]), error.getMessage()));
        } else {
            assertArrayEquals(bytes(row[6]), diagnostic);
        }
    }

    private static Object invoke(String operation, List<?> args) {
        return switch (operation) {
            case "registry" -> FinioAll.registry().ids();
            case "ids" -> FinioAll.ids();
            case "find_adapter" -> {
                Object result = Finio.findAdapter(args.get(0), args.get(1));
                yield result instanceof Finio.Adapter a ? a.id() : field(result, "id");
            }
            case "identify" -> {
                Object result = Finio.identify(args.get(0), args.get(1));
                yield List.of(field(result, "classification"), count(field(result, "candidates")), field(result, "why"));
            }
            case "read_text" -> document(Finio.readText(args.get(0), args.get(1), args.get(2)));
            case "read_file" -> document(Finio.readFile(args.get(0), args.get(1), args.get(2), REPO));
            case "validate" -> Finio.validate(args.get(0), args.get(1));
            default -> throw new AssertionError(operation);
        };
    }

    private static Object document(Object result) {
        return List.of(field(result, "adapter"), field(result, "revision"), field(result, "classification"),
                count(field(result, "records")), field(field(result, "source"), "origin"), field(result, "byte_fidelity"));
    }

    private static Object field(Object value, String key) {
        return GbOps.field(value, key, new GbOps.Site("probe.bas", 18, 5));
    }

    private static int count(Object value) {
        return GbOps.count(value, new GbOps.Site("probe.bas", 18, 5));
    }

    private static Object materialize(Object value, Finio.Registry reg, Finio.Raw payload, Finio.Document doc) {
        if (value instanceof List<?> list) {
            var result = new ArrayList<>();
            for (Object item : list) result.add(materialize(item, reg, payload, doc));
            return result;
        }
        if (value instanceof Map<?, ?> map) {
            if (map.get("$file_document") instanceof String relative) {
                try {
                    var parsed = Finio.readFile(reg, REPO.resolve(relative), Map.of());
                    return Map.of("adapter", parsed.adapter(), "records", parsed.records(), "entities", parsed.entities());
                } catch (Finio.ReadException e) {
                    throw new AssertionError(relative, e);
                }
            }
            if (map.get("$callback") instanceof String callback) {
                Object result = materialize(map.get("return"), reg, payload, doc);
                return switch (callback) {
                    case "recognise" -> function("recogniser", 1, result);
                    case "read" -> function("reader", 2, result);
                    case "validate" -> function("validator", 1, result);
                    default -> throw new AssertionError(callback);
                };
            }
            if (map.containsKey("$")) return switch ((String) map.get("$")) {
                case "unknown" -> GbPrint.Missing.UNKNOWN;
                case "nothing" -> GbPrint.Missing.NOTHING;
                case "usd" -> Money.of("USD", "1.25");
                case "eur" -> Money.of("EUR", "1.25");
                case "decimal" -> GbNumber.parse("94.000000000000001");
                case "binary64" -> GbNumber.parse("9.4e1");
                case "wide31" -> GbNumber.parse("2147483648");
                case "wide53" -> GbNumber.parse("9007199254740993");
                case "wide63" -> GbNumber.parse("9223372036854775808");
                case "registry" -> reg;
                case "payload" -> payload;
                case "document" -> doc;
                case "recognise" -> function("recogniser", 1, Map.of("classification", "strong", "revision", "v1"));
                case "read" -> function("reader", 2, Map.of("records", List.of(), "entities", Map.of()));
                case "validate" -> function("validator", 1, List.of());
                default -> throw new AssertionError(map);
            };
            var result = new LinkedHashMap<String, Object>();
            map.forEach((key, item) -> result.put((String) key, materialize(item, reg, payload, doc)));
            return result;
        }
        return value;
    }

    private static GbFunction function(String name, int arity, Object result) {
        return new GbFunction(new GbFunction.Name(name, null), arity, args -> result);
    }

    private static String text(String b64) {
        return new String(bytes(b64), StandardCharsets.UTF_8);
    }

    private static byte[] bytes(String b64) {
        return Base64.getDecoder().decode(b64);
    }
}
