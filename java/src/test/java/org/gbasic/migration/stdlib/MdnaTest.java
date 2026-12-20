package org.gbasic.migration.stdlib;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbCodec;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.gbasic.migration.runtime.GbValues.record;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MdnaTest {
    @Test
    void mdnV01UppercaseStartsNearestEndAndHeaderlessFallback() {
        String html = "<html><body>Item 7. TOC ITEM 7. Actual&nbsp;MD&amp;A ITEM 7A. extras ITEM 8."
                + " ITEM 1A. Risk until end</body></html>";
        var sections = Mdna.sections(html);
        assertEquals("ITEM 7. Actual MD&A", sections.get("mdna"));
        assertEquals("ITEM 1A. Risk until end", sections.get("risk_factors"));
        assertEquals(record("mdna", UNKNOWN, "risk_factors", UNKNOWN),
                Mdna.sections("<p>Item 7. and Item 1A. are not uppercase.</p>"));
        assertEquals("Item 7. and Item 1A. are not uppercase.",
                Mdna.text("<p>Item 7. and Item 1A. are not uppercase.</p>"));
    }

    @Test
    void mdnV02OrderedRiskDifferenceAndMissing() {
        String prior = "We depend on key suppliers for materials. Currency fluctuations may hurt our reported results. "
                + "Our brand remains concentrated in clogs footwear. Cybersecurity incidents could disrupt operations.";
        String current = "We depend on\tkey suppliers for materials. Currency fluctuations may hurt our reported results. "
                + "New import tariffs may materially increase our costs. Cybersecurity incidents could disrupt operations. "
                + "New import tariffs may materially increase our costs. Short. Ongoing litigation risk has increased this year.";
        var diff = Mdna.riskDiff(prior, current);
        assertEquals(List.of("New import tariffs may materially increase our costs",
                "Ongoing litigation risk has increased this year"), diff.get("added"));
        assertEquals(List.of("Our brand remains concentrated in clogs footwear"), diff.get("removed"));
        assertEquals("3", GbPrint.format(diff.get("common_count")));
        assertTrue(Mdna.riskDiff(prior, UNKNOWN).values().stream().allMatch(value -> value == UNKNOWN));
    }

    @Test
    void mdnV03WholeWordHedgesAndEvidence() {
        String hedgy = "We believe results may possibly improve and could likely expand.";
        String plain = "Revenue was four billion dollars for the year ended.";
        assertEquals("{\"hedge\":5,\"total\":10,\"rate\":0.5}", GbPrint.format(Mdna.hedgeStats(hedgy)));
        assertEquals("0", GbPrint.format(Mdna.hedgeRate(plain)));
        assertEquals("{\"hedge\":0,\"total\":0,\"rate\":unknown}", GbPrint.format(Mdna.hedgeStats(" ,?\t")));
        assertEquals("{\"hedge\":unknown,\"total\":unknown,\"rate\":unknown}",
                GbPrint.format(Mdna.hedgeStats(UNKNOWN)));
        var scorecard = record("m_score", GbNumber.parse("-1.78"));
        var evidence = Mdna.evidence(record("mdna", plain), record("mdna", hedgy), scorecard);
        assertEquals("0.5", GbPrint.format(evidence.get("hedge_shift")));
        assertSame(scorecard, evidence.get("scorecard"));
        assertSame(UNKNOWN, Mdna.evidence(Map.of(), record("mdna", hedgy), scorecard).get("hedge_shift"));
    }

    @Test
    void mdnV04MockPanelKeepsMalformedAndIncompleteReplies() {
        List<Map<String, Object>> requests = new ArrayList<>();
        var verdicts = Mdna.panel(List.of(
                panelist("bull", Mdna.stanceBull(), "{\"candor\":80,\"evasions\":[]}", requests),
                panelist("bear", Mdna.stanceBear(), "{\"candor\":35,\"evasions\":[\"vague\"]}", requests),
                panelist("forensic", Mdna.stanceForensic(), "{\"candor\":50}", requests),
                panelist("muddled", Mdna.stanceForensic(), "Here is prose.", requests)
        ), record("mdna", "🟢".repeat(6000) + "CUT"), record("risk_added_count", num(137), "scorecard", Map.of()));
        assertEquals(List.of("bull", "bear", "forensic", "muddled"), verdicts.get("name"));
        assertEquals(List.of(true, true, true, false), verdicts.get("ok"));
        assertEquals("[80,35,50,unknown]", GbPrint.format(verdicts.get("candor")));
        assertEquals(List.of(UNKNOWN, UNKNOWN, UNKNOWN, UNKNOWN), verdicts.get("citations"));
        assertEquals("350", GbPrint.format(Mdna.disagreement(verdicts)));
        assertEquals(5, requests.size());
        String first = (String) requests.get(0).get("body");
        assertFalse(first.contains("CUT"));
        assertTrue(first.contains("🟢".repeat(6000)));
        assertTrue(first.contains("risk_added_count: 137"));
        assertTrue(first.contains(Mdna.stanceBull()));
    }

    @Test
    void mdnV05RefereeOnlySeesVerdictsAndHandlesBadReply() {
        List<Map<String, Object>> requests = new ArrayList<>();
        var verdicts = record("name", List.of("bear"), "candor", List.of(num(35)), "stance_read",
                List.of("tariffs"), "evasions", List.of(List.of("vague")));
        var model = mock("{\"verdict\":\"lean negative\",\"candor\":45,\"rationale\":\"flags\","
                + "\"dissent\":\"spread\"}", requests);
        assertEquals("{\"verdict\":\"lean negative\",\"candor\":45,\"rationale\":\"flags\","
                + "\"dissent\":\"spread\",\"ok\":true}", GbPrint.format(Mdna.referee(model, verdicts)));
        String request = (String) requests.get(0).get("body");
        assertTrue(request.contains(Mdna.stanceReferee()));
        assertTrue(request.contains("- bear: candor=35, read=tariffs, evasions="));
        assertEquals(record("verdict", UNKNOWN, "candor", UNKNOWN, "rationale", UNKNOWN, "dissent", UNKNOWN,
                "ok", false), Mdna.referee(mock("not JSON", requests), verdicts));
        assertSame(UNKNOWN, Mdna.disagreement(record("candor", List.of(num(35), UNKNOWN, "n/a"))));
    }

    @Test
    void realCrocsFilingsMatchNativeSectionLengthsAndPrepassCounts() throws Exception {
        var prior = Mdna.sections(filing("2024"));
        var current = Mdna.sections(filing("2025"));
        assertEquals(66879, codePoints(prior.get("mdna")));
        assertEquals(66675, codePoints(current.get("mdna")));
        assertEquals(111011, codePoints(prior.get("risk_factors")));
        assertEquals(118498, codePoints(current.get("risk_factors")));
        var risk = Mdna.riskDiff(prior.get("risk_factors"), current.get("risk_factors"));
        assertEquals("137", GbPrint.format(risk.get("added_count")));
        assertEquals("119", GbPrint.format(risk.get("removed_count")));
        assertEquals("297", GbPrint.format(risk.get("common_count")));
        assertEquals("149", GbPrint.format(Mdna.hedgeStats(prior.get("mdna")).get("hedge")));
        assertEquals("170", GbPrint.format(Mdna.hedgeStats(current.get("mdna")).get("hedge")));
    }

    @Test
    void crocsSectionsGolden() throws Exception {
        String prior = filing("2024");
        String current = filing("2025");
        GoldenTestSupport.assertStdout("examples/mdna_sections_test.bas", args -> {
            printSections("2025", current);
            printSections("2024", prior);
            String html = "<html><body><p>Quarterly musings with no Item headings whatsoever.</p></body></html>";
            var sections = Mdna.sections(html);
            GbPrint.print("== headerless synthetic ==");
            GbPrint.print("mdna unknown? " + (sections.get("mdna") == UNKNOWN));
            GbPrint.print("risk unknown? " + (sections.get("risk_factors") == UNKNOWN));
            GbPrint.print("whole-doc fallback text len=" + codePoints(Mdna.text(html)));
        });
    }

    private static void printSections(String year, String html) {
        var sections = Mdna.sections(html);
        GbPrint.print("== tenk_crox_" + year + "_sample.htm ==");
        printSection("mdna", (String) sections.get("mdna"));
        printSection("risk", (String) sections.get("risk_factors"));
    }

    private static void printSection(String label, String text) {
        var opening = List.of(text.replace('\n', ' ').split(" ")).stream().filter(word -> !word.isEmpty())
                .limit(12).toList();
        GbPrint.print(label + " [" + codePoints(text) + " chars]: " + String.join(" ", opening));
    }

    private static String filing(String year) throws Exception {
        return String.join("\n", Files.readAllLines(Path.of(System.getProperty("gbasic.repo.root"))
                .resolve("examples/fixtures/edgar/tenk_crox_" + year + "_sample.htm")));
    }

    private static int codePoints(Object value) {
        var text = (String) value;
        return text.codePointCount(0, text.length());
    }

    private static Map<String, Object> panelist(String name, String stance, String reply, List<Map<String, Object>> requests) {
        return record("name", name, "stance", stance, "model", mock(reply, requests));
    }

    private static Map<String, Object> mock(String reply, List<Map<String, Object>> requests) {
        return Llm.withTransport(Llm.anthropic("fixture", "fixture"), (model, request) -> {
            requests.add(request);
            return record("status", 200, "headers", Map.of(), "body", GbCodec.encode(record("model", "fixture",
                    "content", List.of(record("type", "text", "text", reply)), "usage",
                    record("input_tokens", 1, "output_tokens", 1), "stop_reason", "end_turn")));
        });
    }
}
