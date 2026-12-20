package org.gbasic.migration.stdlib;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbCodec;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ForensicsTest {
    @Test
    void submissionsRefusalsCarryNativeCodeAndCoordinates() {
        assertRefusal(738, 37, "array index out of range",
                () -> Forensics.events(Map.of("form", List.of("NT 10-K"), "filed", List.of())));
        assertRefusal(661, 9, "number conversion failed: invalid numeric string",
                () -> Forensics.events(Map.of("form", List.of("8-K"), "items", List.of("5.02"),
                        "filed", List.of("not-a-date"))));
        assertRefusal(729, 9, "count: argument must be a string, array, or record",
                () -> Forensics.events(Map.of("form", false)));
        assertRefusal(923, 23, "indexing a record expected string but got number",
                () -> Forensics.events(Map.of("form", List.of("8-K"), "items", Map.of("bad", "4.01"))));
    }

    @Test
    void classicPriceFrameRefusalsFollowNativeIndexOrder() throws IOException {
        var facts = fixture("companyfacts_CIK0000320193");
        var date = List.of("2025-09-27");
        assertRefusal(485, 31, "indexing an array expected number but got string",
                () -> Forensics.altmanClassic(facts, List.of()));
        assertRefusal(485, 17, "count: argument must be a string, array, or record",
                () -> Forensics.altmanClassic(facts, Map.of()));
        assertRefusal(486, 30, "indexing a record expected string but got number",
                () -> Forensics.altmanClassic(facts, Map.of("date", Map.of("bad", "bad"))));
        assertRefusal(487, 39, "indexing expected array or record but got unknown",
                () -> Forensics.altmanClassic(facts, Map.of("date", date)));
        assertRefusal(487, 39, "array index out of range",
                () -> Forensics.altmanClassic(facts, Map.of("date", date, "close", List.of())));
        assertSame(UNKNOWN, last(Forensics.altmanClassic(facts, Map.of("date", List.of("1900-01-01"))), "x4_market_equity"));
    }

    @Test
    void nestedFactRefusalKeepsFundamentalsCoordinatesForCallers() {
        var facts = Map.of("facts", Map.of("us-gaap", Map.of("Assets", Map.of("units", Map.of()))));
        GbError error = assertThrows(GbError.class, () -> Forensics.altman(facts));
        assertEquals(1003, error.code());
        assertEquals("stdlib/fundamentals.bas", error.source());
        assertEquals(89, error.line());
        assertEquals(20, error.column());
        assertEquals("array index out of range", error.getMessage());
    }

    private static void assertRefusal(int line, int column, String message, Runnable call) {
        GbError error = assertThrows(GbError.class, call::run);
        assertEquals(1003, error.code());
        assertEquals("stdlib/forensics.bas", error.source());
        assertEquals(line, error.line());
        assertEquals(column, error.column());
        assertEquals("runtime error at stdlib/forensics.bas:" + line + ":" + column + ": " + message, error.getMessage());
    }

    @Test
    void mscoreOverflowReportsTheNativeProductWarning() {
        var stderr = new ByteArrayOutputStream();
        var original = System.err;
        Object result;
        try (var capture = new PrintStream(stderr, true, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            result = Forensics.mscore(Map.of("dsri", Long.MAX_VALUE, "gmi", 0, "aqi", 0, "sgi", 0,
                    "depi", 0, "sgai", 0, "lvgi", 0, "tata", 0));
        } finally {
            System.setErr(original);
        }
        assertEquals("8.485502273906394e+18", GbPrint.format(result));
        assertEquals("warning: this product of two exact numbers does not fit a whole number the runtime can hold, "
                        + "so the answer is approximate from here on at stdlib/forensics.bas:459:39 [2112]\n",
                stderr.toString(StandardCharsets.UTF_8));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> fixture(String file) throws IOException {
        return (Map<String, Object>) GbCodec.decode(Files.readString(
                Path.of(System.getProperty("gbasic.repo.root"), "examples/fixtures/edgar", file + ".json")));
    }

    private static Object last(Map<String, List<Object>> frame, String key) {
        var col = frame.get(key);
        return col.get(col.size() - 1);
    }

    private static String rounded(Object value, int places) {
        return ((GbNumber) value).round(places).toString();
    }

    @Test
    void forV01ScoreModelsAndMissingConcepts() throws IOException {
        var aapl = fixture("companyfacts_CIK0000320193");
        assertEquals("0.001458", rounded(last(Forensics.accruals(aapl), "accrual_ratio"), 6));
        assertEquals("8", last(Forensics.piotroski(aapl), "f_score").toString());
        assertSame(UNKNOWN, last(Forensics.piotroski(fixture("companyfacts_CIK0000019617")), "f_score"));

        var boeing = fixture("beneish_boeing_fixture");
        var frame = Forensics.beneish(boeing);
        assertEquals("-2.95", rounded(last(frame, "mscore"), 2));
        assertEquals(Boolean.FALSE, last(frame, "flag"));
        var facts = new LinkedHashMap<Object, Object>((Map<?, ?>) boeing.get("facts"));
        var gaap = new LinkedHashMap<>((Map<?, ?>) facts.get("us-gaap"));
        gaap.remove("PropertyPlantAndEquipmentNet");
        facts.put("us-gaap", gaap);
        var withoutPpe = Forensics.beneish(Map.of("facts", facts));
        assertNotSame(UNKNOWN, last(withoutPpe, "dsri"));
        for (String column : List.of("aqi", "depi", "mscore", "flag")) assertSame(UNKNOWN, last(withoutPpe, column));
    }

    @Test
    void forV02DistressAndDilution() throws IOException {
        var aapl = fixture("companyfacts_CIK0000320193");
        var nonclassic = Forensics.altman(aapl);
        assertEquals("2.3078", rounded(last(nonclassic, "zscore"), 4));
        assertEquals("grey", last(nonclassic, "zone"));
        var classic = Forensics.altmanClassic(aapl, Map.of("date", List.of("2025-09-27"), "close", List.of(250)));
        assertEquals("10.0276", rounded(last(classic, "zscore"), 4));
        assertEquals("safe", last(classic, "zone"));
        var withoutPrices = Forensics.altmanClassic(aapl, UNKNOWN);
        assertSame(UNKNOWN, last(withoutPrices, "x4_market_equity"));
        assertSame(UNKNOWN, last(withoutPrices, "zone"));
        assertEquals("1.1584", rounded(last(withoutPrices, "x5_sales"), 4));
        assertEquals("77848000000", last(Forensics.dilution(aapl), "net").toString());
    }

    @Test
    void forV03EventOrderWindowAndModelFlags() throws IOException {
        var subs = fixture("flags_synthetic_subs");
        var facts = fixture("flags_synthetic_facts");
        var events = Forensics.events(subs);
        assertEquals(List.of("nt_filing", "amendment", "auditor_change", "non_reliance",
                "officer_exodus", "officer_exodus", "officer_exodus"), events.get("kind"));
        assertEquals(events.get("kind").subList(0, 4), Forensics.eventsWindow(subs, 10).get("kind"));
        assertEquals(events, Forensics.flags(Map.of(), subs));
        var flags = Forensics.flags(facts, subs);
        assertEquals(List.of("rising_accruals", "mscore_flag", "positive_ni_negative_fcf"), flags.get("kind").subList(7, 10));
        assertEquals(List.of("accrual ratio 0.027 -> 0.156", "M-Score -0.38 > -1.78",
                "positive net income, negative free cash flow"), flags.get("detail").subList(7, 10));
        assertEquals(List.of(UNKNOWN, UNKNOWN, UNKNOWN), flags.get("accession").subList(7, 10));

        var boundary = Map.of("form", List.of("8-K", "8-K/A"), "filed", List.of("2024-02-28", "2024-03-01"),
                "items", List.of(" 5.02 suffix", "8.01, 5.02"), "accession", List.of("a", "b"));
        assertEquals(List.of("a", "b"), Forensics.eventsWindow(boundary, 2).get("accession"));
        assertEquals(List.of(UNKNOWN, UNKNOWN), Forensics.eventsWindow(boundary, 2).get("period"));
        assertEquals(List.of(), Forensics.eventsWindow(boundary, 1).get("kind"));
    }
}
