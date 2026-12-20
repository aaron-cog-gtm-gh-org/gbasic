package org.gbasic.migration.stdlib;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.io.TempDir;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.record;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class AutomationLabLibraryTest {
    private static final Path ROOT = Path.of(System.getProperty("gbasic.repo.root")).normalize();
    private static final Path PAIN = ROOT.resolve("tests/finio/pain");

    @TempDir Path scratch;

    @TestFactory Stream<DynamicTest> painReadEncoding() {
        return Stream.of("bom", "invalid", "bom+invalid", "interior-invalid").map(mode ->
                DynamicTest.dynamicTest(mode, () -> comparePainReadEncoding(mode)));
    }

    private void comparePainReadEncoding(String mode) throws Exception {
        Path input = scratch.resolve(mode + "-input.xml");
        Path output = scratch.resolve(mode + "-output.xml");
        var bytes = new ByteArrayOutputStream();
        if (mode.startsWith("bom")) bytes.writeBytes(new byte[]{(byte) 0xef, (byte) 0xbb, (byte) 0xbf});
        boolean invalid = mode.endsWith("invalid");
        boolean interior = mode.equals("interior-invalid");
        byte[] payments = Files.readAllBytes(PAIN.resolve("payments.xml"));
        if (interior) {
            int offset = new String(payments, StandardCharsets.ISO_8859_1).indexOf("</Nm>");
            bytes.write(payments, 0, offset);
            bytes.write(0xff);
            bytes.write(payments, offset, payments.length - offset);
        } else {
            if (invalid) bytes.write(0xff);
            bytes.writeBytes(payments);
        }
        Files.write(input, bytes.toByteArray());
        var stdout = new ByteArrayOutputStream();
        var stderr = new ByteArrayOutputStream();
        capture(stdout, stderr, () -> assertEquals(invalid ? 1 : 0,
                AutomationLabLibraryWitness.run(new String[]{"write", input.toString(), output.toString()})));
        assertEquals("", stdout.toString(StandardCharsets.UTF_8));
        if (invalid) {
            String error = interior ? "xml: Input is not proper UTF-8, indicate encoding !\n"
                    + "Bytes: 0xFF 0x3C 0x2F 0x4E (line 9, column 37)"
                    : "xml: Start tag expected, '<' not found (line 1, column 1)";
            assertEquals("runtime error at stdlib/finio_pain001.bas:82:5: " + error + "\n  in library finio\n"
                    + "  in main  java/src/test/resources/wave-2-08-pain-write.bas:6:5\n",
                    stderr.toString(StandardCharsets.UTF_8));
            assertFalse(Files.exists(output));
        } else {
            assertEquals("", stderr.toString(StandardCharsets.UTF_8));
            assertArrayEquals(bytes.toByteArray(), Files.readAllBytes(output));
        }
    }

    @TestFactory Stream<DynamicTest> painReadFailures() {
        return Stream.of("missing", "directory", "denied", "empty").map(mode ->
                DynamicTest.dynamicTest(mode, () -> comparePainReadFailure(mode)));
    }

    private void comparePainReadFailure(String mode) throws Exception {
        Path input = scratch.resolve(mode);
        Path output = scratch.resolve(mode + ".xml");
        String reason = switch (mode) {
            case "missing" -> "No such file or directory";
            case "directory" -> {
                Files.createDirectory(input);
                yield "Is a directory";
            }
            case "denied" -> {
                assumeTrue(Files.getFileStore(scratch).supportsFileAttributeView("posix"));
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
        String expected = reason.isEmpty()
                ? "runtime error at stdlib/finio.bas:827:13: finio.read_text: no registered adapter recognised this source -- "
                    + "the registry holds iso20022.pain001. Pin one with { adapter: ... } if you know what it is.\n"
                : "runtime error at stdlib/finio.bas:896:5: could not read file: " + input + " (" + reason + ")\n";
        var stdout = new ByteArrayOutputStream();
        var stderr = new ByteArrayOutputStream();
        var previousOut = System.out;
        var previousErr = System.err;
        try (var out = new PrintStream(stdout, true, StandardCharsets.UTF_8);
                var err = new PrintStream(stderr, true, StandardCharsets.UTF_8)) {
            System.setOut(out);
            System.setErr(err);
            assertEquals(1, AutomationLabLibraryWitness.run(new String[]{"write", input.toString(), output.toString()}));
        } finally {
            System.setOut(previousOut);
            System.setErr(previousErr);
        }
        assertEquals("", stdout.toString(StandardCharsets.UTF_8));
        assertEquals(expected, stderr.toString(StandardCharsets.UTF_8));
        assertFalse(Files.exists(output));
    }

    @Test void monitorRoutesBothSeveritiesAndDeduplicates() throws Exception {
        var out = new ByteArrayOutputStream();
        var err = new ByteArrayOutputStream();
        capture(out, err, () -> AutomationLabLibraryWitness.main(new String[]{"monitor"}));
        assertArrayEquals(Files.readAllBytes(ROOT.resolve("examples/edgar/monitor_harness_test.out")), out.toByteArray());
        assertEquals("note: function 'key' from library 'monitor_alerts' has the same name as a built-in; "
                + "inside 'monitor_alerts' unqualified calls use this function, outside it they use the built-in, "
                + "and 'monitor_alerts.key' is explicit either way at examples/edgar/monitor_alerts.bas:51:5 [2102]\n",
                err.toString(StandardCharsets.UTF_8));
    }

    @Test void painTotalsAndControlSumValidation() throws Exception {
        var out = new ByteArrayOutputStream();
        var err = new ByteArrayOutputStream();
        capture(out, err, () -> AutomationLabLibraryWitness.main(new String[]{"pain", PAIN.resolve("payments.xml").toString()}));
        assertEquals("B0 1337.45 2\nB1 6300.10 2\nM7637.55 4\n", out.toString(StandardCharsets.UTF_8));
        assertEquals(0, err.size());
        for (String kind : List.of("block", "group")) {
            var doc = AutomationLabLibraryWitness.read(PAIN.resolve("bad_" + kind + "_sum.xml"));
            assertEquals(List.of((kind.equals("group") ? "message" : kind) + "_control_sum"),
                    FinioPain001.validateDoc(doc).stream().map(p -> p.get("code")).toList());
        }
    }

    @Test void painWriteRefusesBeforeCreatingArtifactAndPreservesSourceBytesOnOverride() throws Exception {
        var reg = AutomationLabLibraryWitness.registry();
        var impossible = AutomationLabLibraryWitness.read(PAIN.resolve("wrong_currency.xml"));
        var lossyPath = PAIN.resolve("long_name.xml");
        var lossy = AutomationLabLibraryWitness.read(lossyPath);
        var target = scratch.resolve("transfers.xml");
        assertTrue(assertThrows(IllegalArgumentException.class, () -> Finio.writeFile(reg, impossible, target, true))
                .getMessage().contains("There is no override"));
        assertFalse(Files.exists(target));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> Finio.writeFile(reg, lossy, target))
                .getMessage().contains("would truncate 3"));
        assertFalse(Files.exists(target));
        var written = Finio.writeFile(reg, lossy, target, true);
        assertEquals("lossy", written.classification());
        assertEquals(1, ((List<?>) written.loss()).size());
        assertArrayEquals(Files.readAllBytes(lossyPath), Files.readAllBytes(target));
    }

    @Test void scoringRetainsNearIntegerBoundariesAndOverflowWarnings() throws Exception {
        assertEquals("[{\"label\":\"< 1\",\"goods\":0,\"bads\":1,\"n\":1},"
                + "{\"label\":\">= 1\",\"goods\":1,\"bads\":0,\"n\":1}]",
                GbPrint.format(AutomationLabLibraryWitness.decimalBins()));
        var inexact = Scoring.binNumeric(List.of(GbNumber.parse("0.99999999999999999e0"), 2), List.of(1, 0), List.of(1));
        assertEquals("2", GbPrint.format(inexact.get(0).get("n")));
        var out = new ByteArrayOutputStream();
        var err = new ByteArrayOutputStream();
        capture(out, err, () -> {
            var wide = Scoring.psi(List.of(Long.MAX_VALUE, 1), List.of(Long.MAX_VALUE, 1));
            assertEquals(GbNumber.Kind.INEXACT, ((GbNumber) wide.get("psi")).kind());
            assertEquals("0", GbPrint.format(wide.get("psi")));
        });
        String warning = "warning: this sum of two exact integers does not fit a whole number the runtime can hold, "
                + "so the answer is approximate from here on at stdlib/scoring.bas:";
        assertEquals(warning + "446:21 [2112]\n" + warning + "447:21 [2112]\n", err.toString(StandardCharsets.UTF_8));
        assertEquals("scoring.psi: a population is empty",
                assertThrows(GbError.class, () -> Scoring.psi(List.of(0, 0), List.of(1, 2))).getMessage());
        assertEquals("scoring.scaling: base_odds must be above zero",
                assertThrows(GbError.class, () -> Scoring.scaling(Map.of("base_score", 500, "base_odds", 0, "pdo", 0))).getMessage());
    }

    @Test void decisionWithholdsQuantityWhenIntervalTouchesUndefinedModel() {
        var good = AutomationLabLibraryWitness.quantity(GbNumber.parse("-1.5"));
        assertEquals(true, good.get("defined"));
        assertEquals("20", GbPrint.format(good.get("recommended")));
        assertEquals("15", GbPrint.format(good.get("low")));
        assertEquals("30", GbPrint.format(good.get("high")));
        var bad = AutomationLabLibraryWitness.quantity(-1);
        assertEquals(false, bad.get("defined"));
        assertEquals(UNKNOWN, bad.get("recommended"));
        assertEquals("-1", GbPrint.format(bad.get("broke_at")));
        assertEquals("20", GbPrint.format(bad.get("point_estimate_would_say")));
    }

    @Test void scoringRanksAndExplainsCategoricalRisk() {
        var groups = List.of(record("label", "low", "values", List.of("A")),
                record("label", "high", "values", List.of("B")));
        var outcomes = List.of(0, 0, 1, 1);
        var bins = Scoring.binCategorical(List.of("A", "A", "B", "B"), outcomes, groups);
        assertThrows(GbError.class, () -> Scoring.binCategorical(List.of("A", "A", "B", "C"), outcomes, groups));
        assertThrows(GbError.class, () -> Scoring.woeTable(bins, Map.of()));
        assertThrows(GbError.class, () -> Scoring.woeTable(bins, Map.of("orientation", "good_bad")));
        var positive = Scoring.woeTable(bins, Map.of("orientation", "good_bad", "smoothing", 1));
        var negative = Scoring.woeTable(bins, Map.of("orientation", "bad_good", "smoothing", 1));
        assertEquals("1.0986122886681098", GbPrint.format(Scoring.woeOf(positive, "low")));
        assertEquals("-1.0986122886681098", GbPrint.format(Scoring.woeOf(negative, "low")));
        assertThrows(GbError.class, () -> Scoring.woeOf(negative, "unseen"));
        assertEquals("1", GbPrint.format(Scoring.ks(List.of(10, 10, 1, 1), outcomes).get("ks")));
        assertEquals(true, Scoring.auc(List.of(1, 1, 10, 10), outcomes).get("reversed"));
        var scale = Scoring.scaling(Map.of("base_score", 600, "base_odds", 1, "pdo", 20));
        assertEquals("600", GbPrint.format(Scoring.pointsOf(scale, 0)));
        assertEquals("0", GbPrint.format(Scoring.logOddsOf(scale, 600)));
        assertThrows(GbError.class, () -> Scoring.psi(List.of(0, 3), List.of(1, 2)));
    }

    @Test void decisionScopesCalibrationAndReportsAuthorityWithoutFiltering() {
        var finding = Insight.explainChange(AutomationLabLibraryWitness.frame(),
                AutomationLabLibraryWitness.insightSpec("siblings"));
        var ctx = Map.of("objectives", List.of(record("measure", "v", "direction", "maximize")),
                "thresholds", Map.of("v", 20), "authority", Map.of("spend_limit", 5));
        var options = List.of(record("name", "nothing", "cost", 0, "benefit", 0),
                record("name", "restore", "cost", 8, "recovers", GbNumber.parse("0.5")));
        assertTrue(assertThrows(GbRuntimeException.class, () -> Decision.evaluate(finding, ctx, options,
                record("sizing", "aggregate", "sensitivity_range", List.of(0, 2))))
                .getMessage().contains("this finding did not establish"));
        assertThrows(GbRuntimeException.class, () -> Decision.evaluate(finding, ctx, options, Map.of()));
        assertThrows(GbRuntimeException.class, () -> Decision.evaluate(finding, ctx, options, Map.of("sizing", "leading_cell")));
        var d = Decision.evaluate(finding, ctx, options, record("sizing", "leading_cell", "sensitivity_range", List.of(0, 2)));
        assertEquals("restore", d.get("recommendation"));
        assertEquals(true, d.get("authority_required"));
        assertEquals("12", GbPrint.format(d.get("expected_value")));
        assertEquals(true, ((Map<?, ?>) d.get("materiality")).get("is_material"));
        assertEquals(1, ((List<?>) d.get("sensitivities")).size());
        assertEquals("nothing", Decision.evaluate(finding, ctx, options.subList(0, 1), Map.of()).get("recommendation"));
        var e1 = evidence("v", "restore", "0.25");
        var e2 = evidence("v", "restore", "0.75");
        var c = Decision.calibrate(List.of(e1, e2));
        assertEquals("0.5", GbPrint.format(c.get("estimate")));
        assertThrows(GbRuntimeException.class, () -> Decision.calibrate(List.of(e1)));
        assertThrows(GbRuntimeException.class, () -> Decision.calibrate(List.of(e1, evidence("other", "restore", "0.5"))));
        assertThrows(GbRuntimeException.class, () -> Decision.calibrate(List.of(e1, evidence("v", "replace", "0.5"))));
        assertEquals("restore", Decision.evaluate(finding, ctx, options,
                record("sizing", "leading_cell", "calibration", c)).get("recommendation"));
    }

    private static Map<String, Object> evidence(String measure, String intervention, String effect) {
        return record("kind", "prior_action", "controlled", true, "effect", GbNumber.parse(effect),
                "about", record("measure", measure, "intervention", intervention));
    }

    @Test void insightWeighsEquivalentHypothesesWithoutInventingAProbability() {
        var finding = Insight.explainChange(AutomationLabLibraryWitness.frame(),
                AutomationLabLibraryWitness.insightSpec("siblings"));
        var h1 = Reasoning.hypothesis(record("name", "first", "predicts", record("cell", "0"), "discriminator", "test one"));
        var h2 = Reasoning.hypothesis(record("name", "second", "predicts", record("cell", "0"), "discriminator", "test two"));
        var result = Insight.weigh(finding, List.of(h1, h2));
        assertEquals("first", result.get("leader"));
        assertEquals(false, result.get("leader_is_separable"));
        assertEquals("the leading hypotheses predict the same cells and this data cannot separate them. Observe: test one  OR  test two",
                result.get("next_test"));
    }

    @Test void insightTrimmingChangesThresholdAndNoClearingRefusesWeighing() {
        var frame = AutomationLabLibraryWitness.frame();
        var spec = AutomationLabLibraryWitness.insightSpec("siblings");
        var finding = Insight.explainChange(frame, spec);
        assertEquals("{\"baseline\":500,\"current\":470,\"change\":-30,\"change_pct\":-0.06}",
                GbPrint.format(finding.get("observation")));
        assertEquals(false, finding.get("shares_reportable"));
        assertEquals(true, ((Map<?, ?>) finding.get("strength")).get("clears"));
        spec.put("max_causes", 2);
        assertTrue(assertThrows(GbRuntimeException.class, () -> Insight.explainChange(frame, spec)).getMessage()
                .startsWith("insight.explain_change: max_causes above 1 needs"));
        spec.put("null", "siblings_permuted");
        var trimmed = Insight.explainChange(frame, spec);
        assertEquals("{\"z\":-43,\"clears\":false,\"leader\":[\"0\"],\"clearing\":[]}", GbPrint.format(trimmed.get("strength")));
        assertTrue(assertThrows(GbRuntimeException.class, () -> Insight.weigh(trimmed, List.of(Map.of()))).getMessage()
                .contains("no cell that cleared its threshold"));
    }

    private static void capture(ByteArrayOutputStream out, ByteArrayOutputStream err, Witness run) throws Exception {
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
    }

    @FunctionalInterface
    private interface Witness { void run() throws Exception; }
}
