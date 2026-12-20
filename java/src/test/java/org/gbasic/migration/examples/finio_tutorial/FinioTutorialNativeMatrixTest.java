package org.gbasic.migration.examples.finio_tutorial;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Finio;
import org.gbasic.migration.stdlib.FinioAll;
import org.gbasic.migration.stdlib.FinioNacha;
import org.gbasic.migration.stdlib.FinioRegistry;
import org.gbasic.migration.stdlib.FinioWatch;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Generated native-vs-Java matrix test for Wave 4-04 finio_tutorial.
 *
 * <p>Executes all cases captured by {@code tools/gen_wave4_04_finio_tutorial_matrix.py} in
 * {@code wave-4-04-finio-tutorial-native-matrix.tsv}, comparing exit status, structured
 * diagnostic (code, source, line, column, message), stdout, and full stderr (including trace
 * lines), asserting 0 mismatches and 0 raw Java exceptions.
 */
class FinioTutorialNativeMatrixTest {

    private static final Path REPO_ROOT = Path.of(System.getProperty("gbasic.repo.root", "..")).toAbsolutePath().normalize();
    private static final Path PAYROLL = REPO_ROOT.resolve("tests/finio/nacha/payroll.ach");
    private static final Path FOREIGN = REPO_ROOT.resolve("tests/finio/foreign");

    private static final Finio.Registry REG = FinioAll.registry();
    private static final List<Finio.Adapter> ADAPTERS = FinioAll.adapters();
    private static final List<Map<String, Object>> ENTRIES = FinioRegistry.all(ADAPTERS);
    private static final Map<String, Object> VALID_OBS = orderedMap(
            "adapter", "aba.nacha",
            "revision", "unresolved",
            "kind", "unknown_code",
            "detail", "99",
            "where", "drop",
            "seen", "2026-10-01");
    private static final Map<String, Map<String, Object>> VALID_LOG = FinioWatch.observe(Map.of(), VALID_OBS);

    @TempDir
    Path tempDir;

    @Test
    void fullGeneratedNativeMatrixHasZeroMismatchesAndZeroRawExceptions() throws Exception {
        List<String[]> rows = loadMatrix();
        Finio.Document baseDoc = Finio.readFile(REG, PAYROLL, Map.of());
        List<String> mismatches = new ArrayList<>();
        int rawExceptions = 0;

        for (String[] expected : rows) {
            String id = expected[0];
            String method = expected[1];
            int expExit = Integer.parseInt(expected[2]);
            int expCode = Integer.parseInt(expected[3]);
            String expSource = expected[4];
            int expLine = Integer.parseInt(expected[5]);
            int expCol = Integer.parseInt(expected[6]);
            String expMessage = expected[7];
            String expStdout = new String(decode(expected[8]), StandardCharsets.UTF_8);
            String expStderr = new String(decode(expected[9]), StandardCharsets.UTF_8);
            String argToken = new String(decode(expected[10]), StandardCharsets.UTF_8);

            int actExit = 0;
            int actCode = 0;
            String actSource = "";
            int actLine = 0;
            int actCol = 0;
            String actMessage = "";
            String actStdout = "";
            String actStderr = "";

            Path fixture = null;
            var emittedErr = new ByteArrayOutputStream();
            PrintStream originalErr = System.err;
            try (var capture = new PrintStream(emittedErr, true, StandardCharsets.UTF_8)) {
                System.setErr(capture);
                if (id.startsWith("malformed.")) {
                    fixture = createMalformedFixture(id, argToken);
                } else if (method.equals("document")) {
                    fixture = tempDir.resolve(id);
                }
                actStdout = invoke(method, argToken, baseDoc, fixture) + "\n";
            } catch (GbRuntimeException ex) {
                actExit = 1;
                actCode = ex.code();
                actSource = ex.source() == null ? "" : ex.source();
                actLine = ex.line();
                actCol = ex.column();
                actMessage = normalize(ex.getMessage(), fixture);
                GbRuntimeException diagEx = ex.addCallerFrame(
                        new GbRuntimeException.Frame("main", null, "<matrix caller>",
                                method.equals("review") ? 13 : method.equals("document") ? documentCallerLine(argToken) : 15, 1));
                actStderr = normalize(diagEx.diagnostic(), fixture) + "\n";
            } catch (GbError ex) {
                actExit = 1;
                actCode = (int) ex.code();
                actSource = ex.source() == null ? "" : ex.source();
                actLine = (int) ex.line();
                actCol = (int) ex.column();
                actMessage = normalize(ex.getMessage(), fixture);
                actStderr = normalize(
                        new GbRuntimeException(actCode, ex.getMessage(), actSource, actLine, actCol).diagnostic(),
                        fixture) + "\n";
            } catch (Finio.FileException ex) {
                actExit = 1;
                actCode = ex.code();
                actSource = ex.source();
                actLine = ex.line();
                actCol = ex.column();
                actMessage = normalize(ex.getMessage(), fixture);
                actStderr = normalize(ex.diagnostic(), fixture) + "\n";
            } catch (Throwable raw) {
                rawExceptions++;
                actExit = 99;
                actMessage = "RAW " + raw.getClass().getSimpleName() + ": " + raw.getMessage();
            } finally {
                System.setErr(originalErr);
            }
            actStderr = normalize(emittedErr.toString(StandardCharsets.UTF_8), fixture) + actStderr;

            boolean match = expExit == actExit
                    && expCode == actCode
                    && expSource.equals(actSource)
                    && expLine == actLine
                    && expCol == actCol
                    && expMessage.equals(actMessage)
                    && expStdout.equals(actStdout)
                    && expStderr.equals(actStderr);

            if (!match) {
                mismatches.add(String.format(
                        "%s | EXP(exit=%d,code=%d,%s:%d:%d,msg=%s,out=%s,err=%s) | ACT(exit=%d,code=%d,%s:%d:%d,msg=%s,out=%s,err=%s)",
                        id,
                        expExit, expCode, expSource, expLine, expCol, expMessage,
                        expStdout.replace("\n", "\\n"), expStderr.replace("\n", "\\n"),
                        actExit, actCode, actSource, actLine, actCol, actMessage,
                        actStdout.replace("\n", "\\n"), actStderr.replace("\n", "\\n")));
            }
        }

        if (!mismatches.isEmpty() || rawExceptions > 0) {
            StringBuilder sb = new StringBuilder();
            sb.append("Matrix mismatches: ").append(mismatches.size()).append("/").append(rows.size())
                    .append(" (rawExceptions=").append(rawExceptions).append(")\n");
            for (int i = 0; i < Math.min(25, mismatches.size()); i++) {
                sb.append("  ").append(mismatches.get(i)).append('\n');
            }
            throw new AssertionError(sb.toString());
        }
        assertEquals(0, rawExceptions);
        assertEquals(866, rows.size());
    }

    @SuppressWarnings("unchecked")
    private String invoke(String method, String argToken, Finio.Document baseDoc, Path fixture) throws Exception {
        Object val = value(argToken);
        return switch (method) {
            case "document" -> invokeDocument(argToken, fixture);
            case "review" -> GbPrint.format(review(argToken, baseDoc));
            case "set_field_pos0" -> {
                Object r = FinioNacha.setField(val, GbNumber.integer(2), "individual_name", "ALICE MERCER          ");
                yield String.valueOf(docAdapter(r));
            }
            case "set_field_pos1" -> {
                Object r = FinioNacha.setField(baseDoc, val, "individual_name", "ALICE MERCER          ");
                yield String.valueOf(docAdapter(r));
            }
            case "set_field_pos2" -> {
                Object r = FinioNacha.setField(baseDoc, GbNumber.integer(2), val, "ALICE MERCER          ");
                yield String.valueOf(docAdapter(r));
            }
            case "set_field_pos3" -> {
                Object r = FinioNacha.setField(baseDoc, GbNumber.integer(2), "individual_name", val);
                yield String.valueOf(docAdapter(r));
            }
            case "set_field_nested_records" -> {
                Map<String, Object> d = mutableDoc(baseDoc);
                d.put("records", val);
                Object r = FinioNacha.setField(d, GbNumber.integer(2), "individual_name", "ALICE MERCER          ");
                yield String.valueOf(docAdapter(r));
            }
            case "set_field_nested_rec2" -> {
                Map<String, Object> d = mutableDoc(baseDoc);
                List<Object> recs = new ArrayList<>((List<?>) d.get("records"));
                recs.set(2, val);
                d.put("records", recs);
                Object r = FinioNacha.setField(d, GbNumber.integer(2), "individual_name", "ALICE MERCER          ");
                yield String.valueOf(docAdapter(r));
            }
            case "set_field_nested_rec2_kind" -> {
                Map<String, Object> d = mutableDocWithRec2Field(baseDoc, "kind", val);
                Object r = FinioNacha.setField(d, GbNumber.integer(2), "individual_name", "ALICE MERCER          ");
                yield String.valueOf(docAdapter(r));
            }
            case "set_field_nested_rec2_raw" -> {
                Map<String, Object> d = mutableDocWithRec2Field(baseDoc, "raw", val);
                Object r = FinioNacha.setField(d, GbNumber.integer(2), "individual_name", "ALICE MERCER          ");
                yield String.valueOf(docAdapter(r));
            }
            case "set_field_nested_rec2_fields" -> {
                Map<String, Object> d = mutableDocWithRec2Field(baseDoc, "fields", val);
                Object r = FinioNacha.setField(d, GbNumber.integer(2), "individual_name", "ALICE MERCER          ");
                yield String.valueOf(docAdapter(r));
            }
            case "set_field_combo" -> invokeSetFieldCombo(argToken, baseDoc);
            case "write_doc_pos0" -> {
                Map<String, Object> w = FinioNacha.writeDoc(val);
                yield String.valueOf(((Finio.Raw) w.get("text")).bytes().length);
            }
            case "write_doc_nested_source" -> {
                Map<String, Object> d = mutableDoc(baseDoc);
                d.put("source", val);
                Map<String, Object> w = FinioNacha.writeDoc(d);
                yield String.valueOf(((Finio.Raw) w.get("text")).bytes().length);
            }
            case "write_doc_nested_records" -> {
                Map<String, Object> d = mutableDoc(baseDoc);
                d.put("records", val);
                Map<String, Object> w = FinioNacha.writeDoc(d);
                yield String.valueOf(((Finio.Raw) w.get("text")).bytes().length);
            }
            case "write_doc_nested_terminators" -> {
                Map<String, Object> d = mutableDoc(baseDoc);
                Map<String, Object> src = new LinkedHashMap<>((Map<String, Object>) d.get("source"));
                src.put("terminators", val);
                d.put("source", src);
                Map<String, Object> w = FinioNacha.writeDoc(d);
                yield String.valueOf(((Finio.Raw) w.get("text")).bytes().length);
            }
            case "write_doc_nested_rec0" -> {
                Map<String, Object> d = mutableDoc(baseDoc);
                List<Object> recs = new ArrayList<>((List<?>) d.get("records"));
                recs.set(0, val);
                d.put("records", recs);
                Map<String, Object> w = FinioNacha.writeDoc(d);
                yield String.valueOf(((Finio.Raw) w.get("text")).bytes().length);
            }
            case "write_doc_nested_rec0_raw" -> {
                Map<String, Object> d = mutableDoc(baseDoc);
                List<Object> recs = new ArrayList<>((List<?>) d.get("records"));
                Map<String, Object> r0 = new LinkedHashMap<>((Map<String, Object>) recs.get(0));
                r0.put("raw", val);
                recs.set(0, r0);
                d.put("records", recs);
                Map<String, Object> w = FinioNacha.writeDoc(d);
                yield String.valueOf(((Finio.Raw) w.get("text")).bytes().length);
            }
            case "write_doc_combo" -> invokeWriteDocCombo(argToken, baseDoc);
            case "scan_pos0" -> String.valueOf(Finio.scan(val, FOREIGN).examined());
            case "scan_pos1" -> String.valueOf(Finio.scan(REG, val).examined());
            case "read_file_pos0" -> Finio.readFile(val, PAYROLL, Map.of()).adapter();
            case "read_file_pos1" -> Finio.readFile(REG, val, Map.of()).adapter();
            case "read_file_pos2" -> Finio.readFile(REG, PAYROLL, val).adapter();
            case "read_file_opt_adapter" -> Finio.readFile(REG, PAYROLL, orderedMap("adapter", val)).adapter();
            case "read_file_opt_revision" -> Finio.readFile(REG, PAYROLL, orderedMap("revision", val)).adapter();
            case "read_file_combo" -> invokeReadFileCombo(argToken);
            case "validate_pos0" -> String.valueOf(Finio.validate(val, baseDoc).size());
            case "validate_pos1" -> String.valueOf(Finio.validate(REG, val).size());
            case "validate_nested_adapter" -> {
                Map<String, Object> d = mutableDoc(baseDoc);
                d.put("adapter", val);
                yield String.valueOf(Finio.validate(REG, d).size());
            }
            case "validate_nested_records" -> {
                Map<String, Object> d = mutableDoc(baseDoc);
                d.put("records", val);
                yield String.valueOf(Finio.validate(REG, d).size());
            }
            case "validate_nested_entities" -> {
                Map<String, Object> d = mutableDoc(baseDoc);
                d.put("entities", val);
                yield String.valueOf(Finio.validate(REG, d).size());
            }
            case "validate_combo" -> invokeValidateCombo(argToken);
            case "watch_observe_pos0" -> String.valueOf(FinioWatch.observe(val, VALID_OBS).size());
            case "watch_observe_pos1" -> String.valueOf(FinioWatch.observe(Map.of(), val).size());
            case "watch_obs_for_pos0" -> String.valueOf(FinioWatch.observationsFor(val, "aba.nacha").size());
            case "watch_obs_for_pos1" -> String.valueOf(FinioWatch.observationsFor(VALID_LOG, val).size());
            case "watch_review_queue_pos0" -> String.valueOf(FinioWatch.reviewQueue(val, VALID_LOG, "2027-10-01").size());
            case "watch_review_queue_pos1" -> String.valueOf(FinioWatch.reviewQueue(ENTRIES, val, "2027-10-01").size());
            case "watch_review_queue_pos2" -> String.valueOf(FinioWatch.reviewQueue(ENTRIES, VALID_LOG, val).size());
            case "registry_all_pos0" -> String.valueOf(FinioRegistry.all(val).size());
            case "watch_observe_nested_adapter", "watch_observe_nested_revision",
                    "watch_observe_nested_kind", "watch_observe_nested_detail",
                    "watch_observe_nested_where", "watch_observe_nested_seen" -> {
                String field = method.substring("watch_observe_nested_".length());
                Map<String, Object> obs = new LinkedHashMap<>(VALID_OBS);
                obs.put(field, val);
                yield String.valueOf(FinioWatch.observe(Map.of(), obs).size());
            }
            case "watch_observe_combo" -> {
                Map<String, Object> obs = new LinkedHashMap<>(VALID_OBS);
                obs.put("detail", "01234567890123456789012345678901234567890123456789012345678901234");
                yield String.valueOf(FinioWatch.observe(Map.of(), obs).size());
            }
            case "malformed_read_file" -> {
                Map<String, Object> opts = "wrong_format_pinned_nacha".equals(argToken)
                        ? orderedMap("adapter", "aba.nacha")
                        : Map.of();
                Finio.Document d = Finio.readFile(REG, fixture, opts);
                List<?> recs = (List<?>) d.records();
                yield d.adapter() + "|" + recs.size() + "|" + Finio.validate(REG, d).size();
            }
            case "malformed_scan" -> {
                Finio.Scan s = Finio.scan(REG, fixture);
                yield s.examined() + "|" + s.unknown().size() + "|" + s.ambiguous().size() + "|" + s.unreadable().size();
            }
            default -> throw new IllegalStateException("Unhandled method: " + method);
        };
    }

    @SuppressWarnings("unchecked")
    private Object review(String name, Finio.Document baseDoc) throws Exception {
        return switch (name) {
            case "read-corrupt-registry-and-options" -> Finio.readFile((Object) orderedMap("adapters", List.of()), PAYROLL, orderedMap("adapter", "bad", "framing", "bad"));
            case "read-empty-registry-with-ids" -> Finio.readFile((Object) orderedMap("adapters", List.of(), "ids", List.of("other")), PAYROLL, Map.of());
            case "read-path-precedes-options" -> Finio.readFile((Object) GbNumber.integer(42), "tests/finio/nacha/definitely-missing.ach", NOTHING);
            case "read-option-unknown-origin" -> Finio.readFile(REG, PAYROLL, orderedMap("origin", UNKNOWN)).source().origin();
            case "scan-empty-record-registry" -> Finio.scan((Object) orderedMap("adapters", List.of(), "ids", List.of()), FOREIGN).examined();
            case "scan-bad-adapters" -> Finio.scan((Object) orderedMap("adapters", NOTHING), FOREIGN).examined();
            case "validate-map-record-and-header" -> Finio.validate(REG, (Object) orderedMap("adapter", "aba.nacha", "records", List.of(false), "entities", orderedMap("header", Map.of())));
            case "validate-typed-and-malformed-record" -> Finio.validate(REG, malformed(baseDoc, List.of(false), orderedMap("header", Map.of())));
            case "validate-typed-empty-records" -> Finio.validate(REG, malformed(baseDoc, List.of(), orderedMap("header", Map.of())));
            case "validate-boolean-batch-entries" -> Finio.validate(REG, malformed(baseDoc, List.of(),
                    orderedMap("header", UNKNOWN, "control", UNKNOWN, "batches",
                            List.of(orderedMap("control", GbNumber.integer(0), "entries", false)))));
            case "write-typed-string-raw" -> GbOps.type(FinioNacha.writeDoc(malformed(baseDoc, List.of(orderedMap("raw", "A")), Map.of())));
            case "write-typed-missing-raw" -> FinioNacha.writeDoc(malformed(baseDoc, List.of(Map.of()), Map.of()));
            case "set-typed-negative-and-bad-concept" -> FinioNacha.setField(baseDoc, -2, "bad", "x");
            case "watch-bad-log-row-and-adapter" -> FinioWatch.observationsFor((Object) orderedMap("key", GbNumber.integer(1)), NOTHING);
            case "watch-unrelated-scalar-log-entry" -> FinioWatch.observe((Object) orderedMap("unrelated", GbNumber.integer(1)), VALID_OBS).size();
            case "watch-colliding-scalar-log-entry" -> FinioWatch.observe((Object) orderedMap("aba.nacha/unresolved/unknown_code/99", GbNumber.integer(1)), VALID_OBS).size();
            case "queue-bad-entry-and-bad-log" -> FinioWatch.reviewQueue((Object) List.of(NOTHING), List.of(), NOTHING);
            case "queue-no-due-and-bad-log" -> FinioWatch.reviewQueue((Object) List.of(), List.of(), NOTHING);
            case "queue-bad-log-typed-null" -> FinioWatch.reviewQueue(List.of(), null, NOTHING);
            case "registry-typed-null" -> FinioRegistry.all((List<?>) null);
            case "framing-record" -> readSourceLength("framing", Map.of(), "record_length", NOTHING);
            case "framing-money" -> readSourceLength("framing", value("money_usd"));
            case "fixed-string-length" -> readSourceLength("framing", "fixed", "record_length", "bad");
            case "fixed-fractional-length" -> readSourceLength("framing", "fixed", "record_length", value("exact_dec"));
            case "fixed-wide-length" -> readSourceLength("framing", "fixed", "record_length", value("wide_31"));
            case "terminated-boolean-terminator" -> readSourceLength("framing", "terminated", "record_terminator", false);
            case "lines-ignore-length-and-terminator" -> readSourceLength("framing", "lines", "record_length", List.of(),
                    "record_terminator", NOTHING);
            default -> throw new AssertionError(name);
        };
    }

    private static Finio.Document malformed(Finio.Document doc, Object records, Object entities) {
        return new Finio.Document(doc.adapter(), doc.revision(), doc.classification(), doc.reasons(),
                doc.source(), records, entities, doc.loss(), doc.byteFidelity());
    }

    private static Object readSourceLength(Object... options) throws Finio.ReadException {
        return Finio.readFile(REG, PAYROLL, orderedMap(options)).source().recordLength();
    }

    private String invokeSetFieldCombo(String combo, Finio.Document baseDoc) {
        return switch (combo) {
            case "valid_edit" -> {
                Finio.Document r = (Finio.Document) FinioNacha.setField(
                        baseDoc, GbNumber.integer(2), "individual_name", "ALICE MERCER          ");
                Map<String, Object> r2 = ((List<Map<String, Object>>) r.records()).get(2);
                Map<String, Object> d2 = ((List<Map<String, Object>>) baseDoc.records()).get(2);
                String rv = String.valueOf(((Map<String, Object>) ((Map<String, Object>) r2.get("fields")).get("individual_name")).get("value"));
                String dv = String.valueOf(((Map<String, Object>) ((Map<String, Object>) d2.get("fields")).get("individual_name")).get("value"));
                yield rv + "|" + dv;
            }
            case "short_text" -> String.valueOf(docAdapter(
                    FinioNacha.setField(baseDoc, GbNumber.integer(2), "individual_name", "ALICE MERCER")));
            case "long_text" -> String.valueOf(docAdapter(
                    FinioNacha.setField(baseDoc, GbNumber.integer(2), "individual_name", "ALICE MERCER EXTRA LONG")));
            case "oob_and_bad_concept_and_text" -> String.valueOf(docAdapter(
                    FinioNacha.setField(baseDoc, GbNumber.integer(999), "no_such", "x")));
            case "padding_kind_and_bad_concept" -> {
                Map<String, Object> d = mutableDocWithRec2Field(baseDoc, "kind", "padding");
                yield String.valueOf(docAdapter(FinioNacha.setField(d, GbNumber.integer(2), "no_such", "x")));
            }
            case "unknown_kind_and_bad_concept" -> {
                Map<String, Object> d = mutableDocWithRec2Field(baseDoc, "kind", "unknown");
                yield String.valueOf(docAdapter(FinioNacha.setField(d, GbNumber.integer(2), "no_such", "x")));
            }
            case "missing_records_and_bad_index" -> String.valueOf(docAdapter(
                    FinioNacha.setField(Map.of(), GbNumber.integer(-5), "no_such", "x")));
            case "bad_concept_and_bad_text" -> String.valueOf(docAdapter(
                    FinioNacha.setField(baseDoc, GbNumber.integer(2), "no_such_concept", GbNumber.integer(123))));
            default -> throw new IllegalStateException("Unhandled set_field combo: " + combo);
        };
    }

    private String invokeWriteDocCombo(String combo, Finio.Document baseDoc) {
        return switch (combo) {
            case "valid" -> {
                Map<String, Object> w = FinioNacha.writeDoc((Object) baseDoc);
                yield ((Finio.Raw) w.get("text")).bytes().length + "|" + ((List<?>) w.get("loss")).size();
            }
            case "missing_source_and_bad_records" -> {
                Map<String, Object> w = FinioNacha.writeDoc(orderedMap("records", GbNumber.integer(123)));
                yield String.valueOf(((Finio.Raw) w.get("text")).bytes().length);
            }
            case "bad_source_and_missing_records" -> {
                Map<String, Object> w = FinioNacha.writeDoc(orderedMap("source", GbNumber.integer(123)));
                yield String.valueOf(((Finio.Raw) w.get("text")).bytes().length);
            }
            default -> throw new IllegalStateException("Unhandled write_doc combo: " + combo);
        };
    }

    private String invokeReadFileCombo(String combo) throws Exception {
        return switch (combo) {
            case "unknown_option_key" -> Finio.readFile(REG, PAYROLL, orderedMap("bogus_opt", GbNumber.integer(1))).adapter();
            case "pinned_adapter_and_bad_revision" -> Finio.readFile(
                    REG, PAYROLL, orderedMap("adapter", "aba.nacha", "revision", "2099")).adapter();
            case "bad_adapter_and_bad_revision" -> Finio.readFile(
                    REG, PAYROLL, orderedMap("adapter", "no.such", "revision", "2099")).adapter();
            default -> throw new IllegalStateException("Unhandled read_file combo: " + combo);
        };
    }

    private String invokeValidateCombo(String combo) {
        return switch (combo) {
            case "missing_adapter_and_bad_records" -> String.valueOf(
                    Finio.validate(REG, orderedMap("records", GbNumber.integer(123))).size());
            case "unknown_adapter_and_bad_records" -> String.valueOf(
                    Finio.validate(REG, orderedMap("adapter", "no.such", "records", GbNumber.integer(123))).size());
            default -> throw new IllegalStateException("Unhandled validate combo: " + combo);
        };
    }

    private Path createMalformedFixture(String id, String kind) throws IOException {
        Path caseDir = Files.createTempDirectory(tempDir, id.replace('.', '_') + "_");
        Path fixture = caseDir.resolve("fixture");
        byte[] payroll = Files.readAllBytes(PAYROLL);
        switch (kind) {
            case "bom" -> {
                byte[] bom = new byte[3 + payroll.length];
                bom[0] = (byte) 0xEF;
                bom[1] = (byte) 0xBB;
                bom[2] = (byte) 0xBF;
                System.arraycopy(payroll, 0, bom, 3, payroll.length);
                Files.write(fixture, bom);
            }
            case "invalid_utf8" -> {
                byte[] mut = payroll.clone();
                int off = 95 * 2 + 54;
                mut[off] = (byte) 0xFF;
                mut[off + 1] = (byte) 0xFE;
                mut[off + 2] = (byte) 0x80;
                mut[off + 3] = (byte) 0x81;
                Files.write(fixture, mut);
            }
            case "truncated" -> {
                byte[] trunc = new byte[40];
                System.arraycopy(payroll, 0, trunc, 0, 40);
                Files.write(fixture, trunc);
            }
            case "wrong_format", "wrong_format_pinned_nacha" ->
                    Files.write(fixture, "not a financial file at all\njust plain text\n".getBytes(StandardCharsets.UTF_8));
            case "missing_file", "missing_dir" -> { /* do not create */ }
            case "directory" -> Files.createDirectories(fixture);
            case "file_as_dir" -> Files.write(fixture, "hello\n".getBytes(StandardCharsets.UTF_8));
            case "mixed_malformed_dir" -> {
                Files.createDirectories(fixture);
                byte[] bom = new byte[3 + payroll.length];
                bom[0] = (byte) 0xEF;
                bom[1] = (byte) 0xBB;
                bom[2] = (byte) 0xBF;
                System.arraycopy(payroll, 0, bom, 3, payroll.length);
                Files.write(fixture.resolve("01_bom.ach"), bom);
                byte[] mut = payroll.clone();
                int off = 95 * 2 + 54;
                mut[off] = (byte) 0xFF;
                mut[off + 1] = (byte) 0xFE;
                mut[off + 2] = (byte) 0x80;
                mut[off + 3] = (byte) 0x81;
                Files.write(fixture.resolve("02_bad_utf8.ach"), mut);
                byte[] trunc = new byte[40];
                System.arraycopy(payroll, 0, trunc, 0, 40);
                Files.write(fixture.resolve("03_truncated.ach"), trunc);
                Files.write(fixture.resolve("04_wrong.txt"), "not a financial file at all\n".getBytes(StandardCharsets.UTF_8));
            }
            default -> throw new IllegalStateException("Unknown malformed kind: " + kind);
        }
        return fixture;
    }

    private static int documentCallerLine(String token) {
        String shape = token.split(":")[1];
        return switch (shape) {
            case "typical", "missing_revision", "wrong_records", "wrong_entities", "empty_entities",
                    "wrong_nested_collection", "wrong_nested_item", "wrong_nested_detail", "wrong_source",
                    "empty_source", "non_string_text" -> 15;
            default -> 14;
        };
    }

    private static String invokeDocument(String token, Path fixture) throws Exception {
        String[] parts = token.split(":");
        String format = parts[0], shape = parts[1], op = parts[2];
        String adapter = switch (format) {
            case "nacha" -> "aba.nacha";
            case "camt" -> "iso20022.camt053";
            case "pain" -> "iso20022.pain001";
            default -> format;
        };
        String collection = switch (format) {
            case "nacha" -> "batches";
            case "pain" -> "blocks";
            case "bai2" -> "groups";
            default -> "statements";
        };
        var entities = new LinkedHashMap<String, Object>();
        entities.put(collection, List.of());
        if (List.of("nacha", "pain", "bai2").contains(format)) entities.put("header", UNKNOWN);
        if (format.equals("nacha")) entities.put("control", UNKNOWN);
        if (format.equals("bai2")) entities.put("trailer", UNKNOWN);
        var doc = new LinkedHashMap<String, Object>();
        doc.put("adapter", adapter);
        doc.put("revision", "probe");
        doc.put("records", List.of());
        doc.put("entities", entities);
        doc.put("source", Map.of("text", "<Document/>", "terminators", List.of()));
        switch (shape) {
            case "empty" -> doc.clear();
            case "adapter_only" -> doc.keySet().retainAll(List.of("adapter", "revision"));
            case "wrong_records" -> doc.put("records", false);
            case "wrong_entities" -> doc.put("entities", false);
            case "empty_entities" -> doc.put("entities", Map.of());
            case "wrong_nested_collection" -> entities.put(collection, false);
            case "wrong_nested_item" -> entities.put(collection, List.of(false));
            case "wrong_nested_detail" -> entities.put(collection, List.of(switch (format) {
                case "nacha" -> Map.of("header", 0, "control", UNKNOWN, "entries", false);
                case "camt" -> Map.of("statement", 0);
                case "pain" -> Map.of("payment_info", 0);
                case "bai2" -> Map.of("trailer", UNKNOWN);
                case "ofx" -> Map.of("transactions", List.of(0), "period", UNKNOWN);
                default -> throw new IllegalArgumentException(format);
            }));
            case "wrong_source" -> doc.put("source", false);
            case "empty_source" -> doc.put("source", Map.of());
            case "non_string_text" -> doc.put("source", Map.of("text", false, "terminators", List.of()));
            case "missing_revision" -> doc.remove("revision");
            case "typical" -> {
                String path = switch (format) {
                    case "nacha" -> "nacha/bad_total.ach";
                    case "camt" -> "camt/bad_balance.xml";
                    case "pain" -> "pain/bad_block_sum.xml";
                    case "bai2" -> "bai2/bad_total.bai";
                    case "ofx" -> "ofx/duplicate_fitid.ofx";
                    default -> throw new IllegalArgumentException(format);
                };
                var typed = Finio.readFile(REG, REPO_ROOT.resolve("tests/finio/" + path), Map.of());
                doc.put("revision", typed.revision());
                doc.put("records", typed.records());
                doc.put("entities", typed.entities());
                doc.put("source", Map.of("text", typed.source().text(), "terminators", typed.source().terminators(),
                        "framing", typed.source().framing(), "record_terminator", typed.source().recordTerminator()));
            }
            case "minimal" -> { }
            default -> throw new IllegalArgumentException(shape);
        }
        return switch (op) {
            case "validate" -> String.join(",", Finio.validate(REG, doc).stream().map(i -> (String) i.get("code")).toList());
            case "classify" -> (String) Finio.classifyWrite(REG, doc).get("classification");
            case "write_text" -> Finio.writeText(REG, doc, true).get("text").toString();
            case "write_file" -> {
                var actual = Finio.writeFile(REG, doc, fixture, true).get("text").toString();
                assertEquals(actual, Files.readString(fixture));
                yield actual;
            }
            default -> throw new IllegalArgumentException(op);
        };
    }

    private static Object value(String token) {
        return switch (token) {
            case "unknown" -> UNKNOWN;
            case "nothing" -> NOTHING;
            case "array" -> List.of();
            case "record" -> Map.of();
            case "string" -> "bad";
            case "money_usd" -> Money.of("USD", "5.00");
            case "money_eur" -> Money.of("EUR", "5.00");
            case "exact_int" -> GbNumber.integer(1);
            case "exact_dec" -> GbNumber.parse("1.5");
            case "binary64" -> GbNumber.parse("1.5e0");
            case "wide_31" -> GbNumber.parse("2147483648");
            case "wide_53" -> GbNumber.parse("9007199254740993");
            case "wide_63" -> GbNumber.parse("9223372036854775808");
            case "neg_int" -> GbNumber.integer(-1);
            default -> token;
        };
    }

    private static Object docAdapter(Object doc) {
        if (doc instanceof Finio.Document d) return d.adapter();
        if (doc instanceof Map<?, ?> m) return m.get("adapter");
        return doc;
    }

    private static Map<String, Object> mutableDoc(Finio.Document doc) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("adapter", doc.adapter());
        m.put("revision", doc.revision());
        m.put("classification", doc.classification());
        m.put("reasons", doc.reasons());
        Map<String, Object> src = new LinkedHashMap<>();
        src.put("text", doc.source().text());
        src.put("terminators", doc.source().terminators());
        src.put("format", doc.source().format());
        src.put("revision", doc.source().revision());
        src.put("framing", doc.source().framing());
        src.put("record_length", doc.source().recordLength());
        src.put("record_terminator", doc.source().recordTerminator());
        src.put("origin", doc.source().origin());
        m.put("source", src);
        m.put("records", new ArrayList<>((List<?>) doc.records()));
        m.put("entities", doc.entities());
        m.put("loss", doc.loss());
        m.put("byte_fidelity", doc.byteFidelity());
        return m;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> mutableDocWithRec2Field(Finio.Document baseDoc, String field, Object val) {
        Map<String, Object> d = mutableDoc(baseDoc);
        List<Object> recs = new ArrayList<>((List<?>) d.get("records"));
        Map<String, Object> r2 = new LinkedHashMap<>((Map<String, Object>) recs.get(2));
        r2.put(field, val);
        recs.set(2, r2);
        d.put("records", recs);
        return d;
    }

    private static Map<String, Object> orderedMap(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    private static String normalize(String text, Path fixture) {
        if (text == null) return "";
        if (fixture != null) {
            return text.replace(fixture.toString(), "<fixture>");
        }
        return text;
    }

    private static byte[] decode(String b64) {
        return Base64.getDecoder().decode(b64);
    }

    private List<String[]> loadMatrix() throws IOException {
        try (var reader = new BufferedReader(new InputStreamReader(
                getClass().getResourceAsStream("/wave-4-04-finio-tutorial-native-matrix.tsv"),
                StandardCharsets.UTF_8))) {
            return reader.lines().skip(1).map(l -> l.split("\t", -1)).toList();
        }
    }
}
