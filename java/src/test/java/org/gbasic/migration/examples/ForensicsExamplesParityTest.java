package org.gbasic.migration.examples;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbCodec;
import org.gbasic.migration.runtime.GbValues;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ForensicsExamplesParityTest {
    private static final String FIXTURES = "examples/fixtures/edgar/";
    private static final String APPLE = "companyfacts_CIK0000320193.json";
    private static final String JPM = "companyfacts_CIK0000019617.json";
    private static final String BOEING = "beneish_boeing_fixture.json";
    private static final String SUBS = "flags_synthetic_subs.json";
    private static final String FACTS = "flags_synthetic_facts.json";
    private static final String APPLE_SUBS = "submissions_CIK0000320193.json";
    private static final String EMPTY_FACTS = "{\"facts\":{\"us-gaap\":{}}}";
    private static final String BOM_WARNING = "warning: read_lines: the text begins with a UTF-8 byte-order mark "
            + "(EF BB BF, written by Windows tools before the first character); it was skipped at ";
    private static final Path REPO = Path.of(System.getProperty("gbasic.repo.root"));

    @TempDir
    Path root;

    @Test
    void benV01BoeingReferenceCompositeAndFreshReadWithoutPpe() throws Exception {
        assertStdout(source("beneish"), ForensicsBeneishTest::main, "ignored");
        byte[] original = Files.readAllBytes(REPO.resolve(FIXTURES + BOEING));
        copy(BOEING);
        assertRun(ForensicsBeneishTest.class, 0, golden("beneish"), "");
        assertArrayEquals(original, Files.readAllBytes(root.resolve(FIXTURES + BOEING)));
        try (var files = Files.walk(root)) {
            assertEquals(List.of(root.resolve(FIXTURES + BOEING)), files.filter(Files::isRegularFile).toList());
        }
    }

    @Test
    void evtV01GroupedRowsWindowAndSingleFiling() throws IOException {
        assertStdout(source("events"), ForensicsEventsTest::main);
    }

    @Test
    void flgV01SyntheticAndAppleCounts() throws IOException {
        assertStdout(source("flags"), ForensicsFlagsTest::main);
    }

    @Test
    void dstV01BookClassicAndDilution() throws IOException {
        assertStdout(source("distress"), ForensicsDistressTest::main);
    }

    @Test
    void scrV01AppleAndJpmScores() throws IOException {
        assertStdout(source("scores"), ForensicsScoresTest::main);
    }

    @Test
    void benV02MissingEmptyAndUnknownRatioRefuseAtFirstFailingStatement() throws Exception {
        assertRun(ForensicsBeneishTest.class, 1, "", missing("beneish", "11:5", BOEING));
        write(BOEING, "{}");
        assertRun(ForensicsBeneishTest.class, 1, "",
                "runtime error at examples/../stdlib/fundamentals.bas:63:21: unknown record field: facts\n"
                + "  in library forensics\n  in main  " + source("beneish") + ":12:5\n");
        write(BOEING, EMPTY_FACTS);
        assertRun(ForensicsBeneishTest.class, 1, firstLines("beneish", 1),
                error("beneish", "14:37", "array index out of range"));
        var facts = fixture(BOEING);
        gaap(facts).remove("PropertyPlantAndEquipmentNet");
        write(BOEING, GbCodec.encode(facts));
        assertRun(ForensicsBeneishTest.class, 1, firstLines("beneish", 2),
                error("beneish", "15:104", "round expects a number"));
    }

    @Test
    void benV03BomWarnsAtEachReadWithoutChangingOutput() throws Exception {
        write(BOEING, "\ufeff" + Files.readString(REPO.resolve(FIXTURES + BOEING)));
        assertRun(ForensicsBeneishTest.class, 0, golden("beneish"),
                BOM_WARNING + source("beneish") + ":11:5 [2132]\n"
                + BOM_WARNING + source("beneish") + ":25:5 [2132]\n");
    }

    @Test
    void evtV02EmptyFrameStillRunsMonitor() throws Exception {
        write(SUBS, "{\"form\":[],\"filed\":[],\"accession\":[],\"period\":[],\"items\":[]}");
        assertRun(ForensicsEventsTest.class, 0, """
                == events(subs) — submissions-side only, no companyfacts ==
                rows: 0
                == events_window(subs, 10) ==
                rows: 0 (cluster dissolved)
                == monitor: classify one incoming 8-K (the fire alarm) ==
                kind: non_reliance | detail: 8-K 4.02 non-reliance on prior financials
                """, "");
    }

    @Test
    void evtV03MissingMalformedAndShortSubmissionsDiagnostics() throws Exception {
        assertRun(ForensicsEventsTest.class, 1, "", missing("events", "10:5", SUBS));
        write(SUBS, "{\n");
        assertRun(ForensicsEventsTest.class, 1, "", error("events", "10:5", "decode error: expected string at byte 1"));
        write(SUBS, "{\"form\":[\"NT 10-K\"],\"filed\":[],\"accession\":[]}");
        assertRun(ForensicsEventsTest.class, 1, "",
                "runtime error at examples/../stdlib/forensics.bas:738:37: array index out of range\n");
    }

    @Test
    void evtV04BadOfficerDatesRefuseAtFirstConversionOrIndex() throws Exception {
        for (var vector : List.of(
                List.of("not-a-date", "661:9", "number conversion failed: invalid numeric string"),
                List.of("2024", "662:25", "array index out of range"),
                List.of("2024-01", "663:25", "array index out of range"),
                List.of("2024--01", "662:9", "number conversion failed: invalid numeric string"),
                List.of("2024-01-x", "663:9", "number conversion failed: invalid numeric string"),
                List.of("2024-01-1 ", "663:9", "number conversion failed: invalid numeric string"))) {
            write(SUBS, GbCodec.encode(Map.of("form", List.of("8-K"), "items", List.of("5.02"),
                    "filed", List.of(vector.get(0)))));
            assertRun(ForensicsEventsTest.class, 1, "", libraryError("forensics", vector.get(1), vector.get(2)));
        }
    }

    @Test
    void evtV05MistypedColumnsRefuseOnlyWhenRead() throws Exception {
        for (var vector : List.of(
                List.of("form", "null", "729:9", "count: argument must be a string, array, or record"),
                List.of("form", "\"NT 10-K\"", "735:25", "indexing expected array or record but got string; use mid for part of a string"),
                List.of("filed", "null", "738:37", "indexing expected array or record but got nothing"),
                List.of("accession", "3", "739:35", "indexing expected array or record but got number"),
                List.of("period", "false", "922:14", "count: argument must be a string, array, or record"),
                List.of("items", "{\"a\":\"5.02\"}", "923:23", "indexing a record expected string but got number"))) {
            String form = vector.get(0).equals("items") ? "8-K" : "NT 10-K";
            var columns = GbValues.record("form", List.of(form), "filed", List.of("2024-01-01"),
                    "accession", List.of("a"), "period", List.of(), "items", List.of());
            columns.put(vector.get(0), GbCodec.decode(vector.get(1)));
            write(SUBS, GbCodec.encode(columns));
            assertRun(ForensicsEventsTest.class, 1, "", libraryError("forensics", vector.get(2), vector.get(3)));
        }
        write(SUBS, "{\"form\":{},\"filed\":null,\"accession\":3,\"items\":false}");
        assertRun(ForensicsEventsTest.class, 0, """
                == events(subs) — submissions-side only, no companyfacts ==
                rows: 0
                == events_window(subs, 10) ==
                rows: 0 (cluster dissolved)
                == monitor: classify one incoming 8-K (the fire alarm) ==
                kind: non_reliance | detail: 8-K 4.02 non-reliance on prior financials
                """, "");
    }

    @Test
    void dstV05MalformedFactContainersAndOperandsReportNativeFailures() throws Exception {
        for (var vector : List.of(
                List.of("3", "81:9", "field access expects a record"),
                List.of("{}", "81:17", "unknown record field: units"),
                List.of("{\"units\":3}", "82:9", "has: first argument must be a record"),
                List.of("{\"units\":{}}", "89:20", "array index out of range"),
                List.of("{\"units\":{\"USD\":null}}", "106:9", "for in expects an array, a file, an sql block or a csv source"),
                List.of("{\"units\":{\"USD\":[3]}}", "108:13", "has: first argument must be a record"))) {
            write(APPLE, "{\"facts\":{\"us-gaap\":{\"Assets\":" + vector.get(0) + "}}}");
            assertRun(ForensicsDistressTest.class, 1, "", libraryError("fundamentals", vector.get(1), vector.get(2))
                    + "  in library forensics\n  in main  " + source("distress") + ":46:5\n");
        }
        write(APPLE, "{\"facts\":{\"us-gaap\":{},\"dei\":3}}");
        assertRun(ForensicsDistressTest.class, 1, "", libraryError("fundamentals", "71:17", "has: first argument must be a record")
                + "  in library forensics\n  in main  " + source("distress") + ":46:5\n");
        for (var vector : List.of(List.of("\"bad\"", "string"), List.of("\"123\"", "string"), List.of("true", "boolean"),
                List.of("{}", "record"), List.of("null", "nothing"))) {
            String fact = "{\"units\":{\"USD\":[{\"end\":\"2024-12-31\",\"fp\":\"FY\",\"val\":%s}]}}";
            write(APPLE, "{\"facts\":{\"us-gaap\":{\"Assets\":" + fact.formatted(vector.get(0))
                    + ",\"AssetsCurrent\":" + fact.formatted("10") + ",\"LiabilitiesCurrent\":" + fact.formatted("10") + "}}}");
            String warning = vector.get(0).equals("\"123\"")
                    ? "warning: the number 0 and the text \"123\" are not equal, since text is never a number; "
                    + "convert one side with number() or {number} to compare them as numbers at "
                    + "examples/../stdlib/forensics.bas:56:14 [2122]\n" : "";
            assertRun(ForensicsDistressTest.class, 1, "", warning +
                    libraryError("forensics", "59:18", "arithmetic operator '/' expected number but got " + vector.get(1)));
        }
    }

    @Test
    void dstV06LateSeriesRefusalPreservesCompletedReports() throws Exception {
        var facts = fixture(APPLE);
        gaap(facts).put("ShareBasedCompensation", Map.of("units", Map.of()));
        write(APPLE, GbCodec.encode(facts));
        assertRun(ForensicsDistressTest.class, 1, firstLines("distress", 7),
                libraryError("fundamentals", "89:20", "array index out of range")
                + "  in library forensics\n  in main  " + source("distress") + ":65:5\n");
    }

    @Test
    void flgV02AdditionalFilingAtInclusiveTenDayBoundary() throws Exception {
        var subs = fixture(SUBS);
        for (var entry : Map.of("form", "8-K", "filed", "2024-05-11", "accession", "synthetic-pair",
                "period", "", "items", "5.02").entrySet()) {
            array(subs.get(entry.getKey())).add(entry.getValue());
        }
        write(SUBS, GbCodec.encode(subs));
        copy(FACTS);
        copy(APPLE);
        copy(APPLE_SUBS);
        String expected = golden("flags").replace("3 within 90d", "4 within 90d")
                .replace("rising_accruals |", "officer_exodus | 2024-05-11 | acc=synthetic-pair | period= | "
                        + "5.02 officer change clustered (4 within 90d)\nrising_accruals |")
                .replace("rows: 10\n== 10-day", "rows: 11\n== 10-day")
                .replace("officer_exodus rows: 0", "officer_exodus rows: 3");
        assertRun(ForensicsFlagsTest.class, 0, expected, "");
    }

    @Test
    void flgV03LateRefusalPreservesEarlierStdout() throws Exception {
        assertRun(ForensicsFlagsTest.class, 1, "", missing("flags", "16:5", FACTS));
        write(FACTS, "{}");
        write(SUBS, "{\"form\":[\"NT 10-K\"],\"filed\":[],\"accession\":[]}");
        assertRun(ForensicsFlagsTest.class, 1, "",
                "runtime error at examples/../stdlib/forensics.bas:738:37: array index out of range\n");
        Files.delete(root.resolve(FIXTURES + FACTS));
        Files.delete(root.resolve(FIXTURES + SUBS));
        copy(FACTS);
        copy(SUBS);
        assertRun(ForensicsFlagsTest.class, 1, firstLines("flags", 14), missing("flags", "46:5", APPLE));
        copy(APPLE);
        write(APPLE_SUBS, "{}");
        assertRun(ForensicsFlagsTest.class, 1, firstLines("flags", 14),
                error("flags", "48:12", "unknown record field: filings"));
    }

    @Test
    void flgV04EmptyAppleFormRecordHasZeroRowsWithoutIndexing() throws Exception {
        copy(FACTS);
        copy(SUBS);
        copy(APPLE);
        var data = fixture(APPLE_SUBS);
        var recent = record(record(data.get("filings")).get("recent"));
        recent.put("form", Map.of());
        write(APPLE_SUBS, GbCodec.encode(data));
        assertRun(ForensicsFlagsTest.class, 0, firstLines("flags", 14) + """
                == real filer (AAPL) over real submissions ==
                submissions rows scanned: 0
                total flag rows: 3
                  nt_filing: 0
                  amendment: 0
                  auditor_change: 0
                  non_reliance: 0
                  officer_exodus: 0
                  rising_accruals: 1
                  mscore_flag: 2
                  positive_ni_negative_fcf: 0
                """, "");
    }

    @Test
    void dstV02MissingEarningsLeavesRatiosAndIngredientsUnknown() throws Exception {
        var facts = fixture(APPLE);
        gaap(facts).remove("RetainedEarningsAccumulatedDeficit");
        write(APPLE, GbCodec.encode(facts));
        assertRun(ForensicsDistressTest.class, 0, golden("distress").replace("x2_re=-0.0397", "x2_re=unknown")
                .replace("zscore=2.3078 zone=grey", "zscore=unknown zone=unknown")
                .replace("re=-14264000000", "re=unknown")
                .replace("zscore=10.0276 zone=safe", "zscore=unknown zone=unknown"), "");
    }

    @Test
    void dstV03MissingMalformedAndEmptyFacts() throws Exception {
        String stack = stack("distress", 8, 43);
        assertRun(ForensicsDistressTest.class, 1, "", missing("distress", "8:5", APPLE) + stack);
        write(APPLE, "{\n");
        assertRun(ForensicsDistressTest.class, 1, "",
                error("distress", "8:5", "decode error: expected string at byte 1") + stack);
        write(APPLE, EMPTY_FACTS);
        assertRun(ForensicsDistressTest.class, 1, "", error("distress", "48:17", "array index out of range"));
        write(APPLE, """
                {"facts":{"us-gaap":{"Assets":{"units":{"USD":[
                {"end":"2024-12-31","fp":"FY","val":2147483648}]}}}}}
                """);
        assertRun(ForensicsDistressTest.class, 1, """
                altman Z" AAPL 2024-12-31
                  x1_wc=unknown x2_re=unknown x3_ebit=unknown x4_bookeq=unknown
                  zscore=unknown zone=unknown
                  ingredients 2024-12-31: ca=unknown cl=unknown ta=2147483648
                    re=unknown ebit=unknown book_equity=unknown total_liabilities=unknown
                altman classic Z AAPL 2024-12-31 (synthetic close=250)
                  x4_mkt=unknown x5_sales=unknown zscore=unknown zone=unknown
                """, error("distress", "67:38", "array index out of range"));
    }

    @Test
    void scrV02MissingObservationInKnownSeriesDoesNotEraseOtherIngredients() throws Exception {
        var facts = fixture(APPLE);
        var units = record(record(gaap(facts).get("GrossProfit")).get("units"));
        array(units.get("USD")).removeIf(row -> "FY".equals(record(row).get("fp"))
                && "2025-09-27".equals(record(row).get("end")));
        write(APPLE, GbCodec.encode(facts));
        copy(JPM);
        assertRun(ForensicsScoresTest.class, 0, golden("scores").replace("f_dmargin=1", "f_dmargin=unknown")
                .replace("f_score=8", "f_score=unknown").replace("gp=195201000000", "gp=unknown"), "");
    }

    @Test
    void scrV03SecondReadFailsBeforeFirstOutput() throws Exception {
        assertRun(ForensicsScoresTest.class, 1, "", missing("scores", "7:5", APPLE) + stack("scores", 7, 43));
        copy(APPLE);
        assertRun(ForensicsScoresTest.class, 1, "", missing("scores", "7:5", JPM) + stack("scores", 7, 44));
        write(JPM, EMPTY_FACTS);
        assertRun(ForensicsScoresTest.class, 1, firstLines("scores", 12),
                error("scores", "74:39", "array index out of range"));
    }

    @Test
    void scrV04ExactOverflowAndUnknownRoundPreserveWarningAndPartialOutput() throws Exception {
        String large = """
                {"facts":{"us-gaap":{"Assets":{"units":{"USD":[
                {"end":"2023-12-31","fp":"FY","val":9223372036854775807},
                {"end":"2024-12-31","fp":"FY","val":9223372036854775807}]}}}}}
                """;
        write(APPLE, large);
        write(JPM, large);
        assertRun(ForensicsScoresTest.class, 1, """
                accruals AAPL 2024-12-31 prior=2023-12-31
                  net_income=unknown operating_cash_flow=unknown avg_total_assets=9.223372036854776e+18
                """, "warning: this sum of two exact integers does not fit a whole number the runtime can hold, "
                + "so the answer is approximate from here on at examples/../stdlib/forensics.bas:46:19 [2112]\n"
                + error("scores", "51:30", "round expects a number"));
    }

    private static String source(String name) {
        return "examples/forensics_" + name + "_test.bas";
    }

    private static String golden(String name) throws IOException {
        return Files.readString(REPO.resolve("examples/forensics_" + name + "_test.out"));
    }

    private static String firstLines(String name, int n) throws IOException {
        return String.join("\n", golden(name).lines().limit(n).toList()) + "\n";
    }

    private static String error(String name, String location, String text) {
        return "runtime error at " + source(name) + ":" + location + ": " + text + "\n";
    }

    private static String libraryError(String name, String location, String text) {
        return "runtime error at examples/../stdlib/" + name + ".bas:" + location + ": " + text + "\n";
    }

    private static String stack(String name, int read, int call) {
        return "  in load_facts  " + source(name) + ":" + read + ":5\n  in main  " + source(name) + ":" + call + ":5\n";
    }

    private static String missing(String name, String location, String fixture) {
        return error(name, location, "could not read file: " + FIXTURES + fixture + " (No such file or directory)");
    }

    private static Map<String, Object> fixture(String name) throws IOException {
        return record(GbCodec.decode(Files.readString(REPO.resolve(FIXTURES + name))));
    }

    private static Map<String, Object> gaap(Map<String, Object> facts) {
        return record(record(facts.get("facts")).get("us-gaap"));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> record(Object value) {
        return (Map<String, Object>) value;
    }

    @SuppressWarnings("unchecked")
    private static List<Object> array(Object value) {
        return (List<Object>) value;
    }

    private Path target(String name) throws IOException {
        return Files.createDirectories(root.resolve(FIXTURES)).resolve(name);
    }

    private void copy(String name) throws IOException {
        Files.copy(REPO.resolve(FIXTURES + name), target(name));
    }

    private void write(String name, String text) throws IOException {
        Files.writeString(target(name), text);
    }

    private void assertRun(Class<?> program, int status, String expectedOut, String expectedErr) throws Exception {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        String classes = Path.of(program.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
        Path out = Files.createTempFile(root, "stdout", ".log"), err = Files.createTempFile(root, "stderr", ".log");
        try {
            var builder = new ProcessBuilder(java, "-cp", classes, program.getName()).directory(root.toFile())
                    .redirectOutput(out.toFile()).redirectError(err.toFile());
            builder.environment().remove("JDK_JAVA_OPTIONS");
            var process = builder.start();
            assertEquals(status, process.waitFor(), () -> program.getSimpleName() + " exit status");
            assertEquals(expectedOut, Files.readString(out));
            assertEquals(expectedErr, Files.readString(err));
        } finally {
            Files.deleteIfExists(out);
            Files.deleteIfExists(err);
        }
    }
}
