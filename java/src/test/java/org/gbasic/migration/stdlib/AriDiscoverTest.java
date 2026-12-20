package org.gbasic.migration.stdlib;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AriDiscoverTest {
    @Test
    void adV01SpansAndGridKeepSeparateIndexSpaces() {
        var spans = AriDiscover.spans("€  $6,000.25-   03/04/2026");
        var money = spans.stream().filter(s -> s.kind().equals("money")).findFirst().orElseThrow();
        assertEquals("$6,000.25-", money.text());
        assertEquals(3, money.cpStart());
        assertEquals(5, money.byteStart());
        assertTrue(money.alternatives().contains("number"));
        var date = spans.stream().filter(s -> s.kind().equals("date")).findFirst().orElseThrow();
        assertTrue(date.needsDialect());
        assertEquals("<RULE>", AriDiscover.signature("----   ===="));
        assertEquals("<BLANK>", AriDiscover.shape(""));
        assertEquals("<OTHER>", AriDiscover.signature("???"));
        assertEquals("RUN <DATE>", AriDiscover.signature("RUN 03/04/2026"));
        assertEquals("<WORD> <DATE>", AriDiscover.shape("RUN 03/04/2026"));
        var grid = AriDiscover.grid("one", "é\f\n  TEST\n");
        assertEquals(2, grid.size());
        assertEquals(3, grid.get(0).byteLength());
        assertEquals(4, grid.get(1).byteStart());
        assertEquals(2, grid.get(1).pageGuess());
        assertEquals(2, grid.get(1).indent());
    }

    @Test
    void adV02FurnitureFamiliesAndCorpusSupport() {
        String report = "RUN PAGE 1\nHEADING\n100001  10.00\n\f\nRUN PAGE 2\nHEADING\n100001  15.00\n";
        var p = AriDiscover.profile(report);
        assertEquals(List.of(1, 5), AriDiscover.pageStarts(p.grid()).starts());
        assertEquals(List.of(4, 1, 5, 2, 6, 3, 7), p.furniture().lines());
        assertEquals(List.of("page:", "    break: /^RUN[ ]+PAGE/", "    drop: 3", ""), AriDiscover.furnitureDirective(p.furniture()));
        var c = AriDiscover.profileCorpus(List.of(Map.of("id", "A", "text", "Alice  123\n\r\nBob  456\n"),
                Map.of("id", "B", "text", "Tia  1\nEve  2\n")));
        assertEquals("<TEXT> <NUMBER>", c.sharedSignatures().get(0).signature());
        assertEquals(2, c.sharedSignatures().get(0).sources());
        assertTrue(c.supportWarning().contains("at least 10 sources"));
        assertTrue(AriDiscover.explain(p).startsWith("source: source\n"));
        assertThrows(GbError.class, () -> AriDiscover.profile("x", Map.of("minimum_suport", 1)));
        var empty = assertThrows(GbError.class, () -> AriDiscover.profileCorpus(List.of()));
        assertEquals("stdlib/ari_discover.bas:951:9: ari_discover.profile_corpus: no sources",
                empty.source() + ":" + empty.line() + ":" + empty.column() + ": " + empty.getMessage());
    }

    @Test
    void adV03GuttersLabelsAndRefusals() {
        var rows = AriDiscover.grid("source", "A B  C\nX Y  Z\n");
        assertEquals(List.of(new AriDiscover.Gutter(0, 2), new AriDiscover.Gutter(5, 5)),
                AriDiscover.gutters(rows, List.of(1, 2)));
        assertEquals("/TOTAL[ ]+HERE|TOTAL/", AriDiscover.labelToken(List.of("TOTAL", "TOTAL HERE", "BAD!")));
        assertEquals("\"BAD!\"", AriDiscover.labelToken(List.of("BAD!")));
        var sources = List.of(Map.of("id", "A", "text", "A\n"), Map.of("id", "B", "text", "B\n"));
        var refused = AriDiscover.infer(sources);
        assertEquals(false, refused.get("ok"));
        assertTrue(AriDiscover.explain(refused).startsWith("NO SPECIFICATION WAS PROPOSED\n"));
        assertThrows(GbError.class, () -> AriDiscover.infer(sources, Map.of("holdout", 2)));
        assertThrows(GbError.class, () -> AriDiscover.checkDecisions(List.of(Map.of("decision", "variant", "sources", List.of("A")))));
        assertThrows(GbError.class, () -> AriDiscover.checkDecisions(List.of(Map.of("decision", "drop_field", "field", "a", "extra", 1))));
        assertEquals(0, AriDiscover.validate(sources, "not an ARI specification").get("parsed"));
        var invalidRegex = AriDiscover.validate(sources, "section report starts(/[a-/):\n    field data: line");
        String why = "regex: missing terminating ] for character class, at character 4 of the pattern";
        assertEquals(0, invalidRegex.get("parsed"));
        assertEquals(List.of(Map.of("id", "A", "why", why), Map.of("id", "B", "why", why)), invalidRegex.get("failures"));
    }

    @Test
    void invalidPatternsReportNativeMessagesAndCodePointPositions() {
        var sources = List.of(Map.of("id", "A", "text", "A"), Map.of("id", "B", "text", "B"));
        var cases = Map.ofEntries(
                Map.entry("(", "missing closing parenthesis, at character 2"),
                Map.entry("😀(", "missing closing parenthesis, at character 3"),
                Map.entry("[ab", "missing terminating ] for character class, at character 4"),
                Map.entry("*abc", "quantifier does not follow a repeatable item, at character 1"),
                Map.entry("a**", "quantifier does not follow a repeatable item, at character 3"),
                Map.entry("\\q", "unrecognized character follows \\, at character 2"),
                Map.entry("a\\", "\\ at end of pattern, at character 3"),
                Map.entry("\\k", "\\k is not followed by a braced, angle-bracketed, or quoted name, at character 3"),
                Map.entry("\\x{ZZ}", "non-hex character in \\x{} (closing brace missing?), at character 4"),
                Map.entry("\\p{bogus}", "unknown property name after \\P or \\p, at character 10"),
                Map.entry(")a", "unmatched closing parenthesis, at character 1"),
                Map.entry("😀)", "unmatched closing parenthesis, at character 2"),
                Map.entry("[z-a]", "range out of order in character class, at character 4"),
                Map.entry("😀[z-a]", "range out of order in character class, at character 5"),
                Map.entry("[a-\\d]", "invalid range in character class, at character 6"),
                Map.entry("a{3,2}", "numbers out of order in {} quantifier, at character 6"));
        cases.forEach((pattern, message) -> {
            String spec = "page:\n    break: /" + pattern + "/\nsection report:\n    field data: line";
            assertInvalidRegex(sources, spec, message);
        });
        assertInvalidRegex(sources, "section report starts(/(/):\n    field data: line",
                cases.get("("));
    }

    private static void assertInvalidRegex(List<?> sources, String spec, String message) {
        String why = "regex: " + message + " of the pattern";
        var validation = AriDiscover.validate(sources, spec);
        assertEquals(0, validation.get("parsed"), spec);
        assertEquals(List.of(Map.of("id", "A", "why", why), Map.of("id", "B", "why", why)),
                validation.get("failures"), spec);
    }

    @Test
    void fractionalHoldoutJustBelowSourceCountKeepsOneTrainingSource() {
        var sources = List.of(Map.of("id", "A", "text", "A"), Map.of("id", "B", "text", "B"));
        var proposal = AriDiscover.infer(sources, Map.of("holdout", GbNumber.parse("1.99999999999999999")));
        assertEquals(true, proposal.get("ok"));
        assertEquals(1, proposal.get("trained_on"));
        assertEquals(1, ((Map<?, ?>) proposal.get("holdout")).get("sources"));
        assertEquals("ari_discover.infer: holdout of 2 leaves nothing to infer from (2 sources)",
                assertThrows(GbError.class, () -> AriDiscover.infer(sources, Map.of("holdout", 2))).getMessage());
    }

    @Test
    void exactThresholdsDoNotRoundBeforeDisplayingOrComparing() {
        var sources = List.of(Map.of("id", "A", "text", "A"), Map.of("id", "B", "text", "B"));
        var proposal = AriDiscover.infer(sources, Map.of("minimum_support", GbNumber.parse("0.69999999999999999"),
                "minimum_family_share", GbNumber.parse("0.14999999999999999")));
        assertEquals(false, proposal.get("ok"));
        assertEquals("no row family is both DOMINANT within a source (at least 14% of its content lines)"
                        + " and present in at least 69% of the 2 sources, so there is no repeating structure to write"
                        + " a specification against",
                proposal.get("message"));
        assertEquals(2, AriDiscover.profileCorpus(sources, Map.of("minimum_support", new BigDecimal("0.5")),
                null).sharedSignatures().size());
        assertTrue(AriDiscover.profileCorpus(sources, Map.of("minimum_support",
                new BigDecimal("0.50000000000000000001")), null).sharedSignatures().isEmpty());
    }

    @Test
    void adV04NativeDiscoveryCorpusAndRefinement() throws IOException {
        var sources = loadBranches(8);
        var proposal = AriDiscover.infer(sources);
        assertEquals(true, proposal.get("ok"));
        assertEquals(true, proposal.get("nested"));
        assertTrue(proposal.get("spec").toString().contains("field amount: first money as money"));
        var score = (Map<?, ?>) proposal.get("scorecard");
        assertEquals(230, score.get("rows"));
        assertEquals("1", score.get("region_coverage").toString());
        var reviewed = AriDiscover.refine(sources, proposal,
                List.of(Map.of("decision", "rename_field", "field", "amount", "to", "balance")));
        assertTrue(reviewed.get("spec").toString().contains("field balance: first money as money"));
        var unexplained = AriDiscover.unexplained(sources, (String) proposal.get("spec"));
        assertTrue((int) unexplained.get("content_chars") > (int) unexplained.get("claimed_chars"));
        assertTrue(AriDiscover.explain(unexplained).contains("UNREAD, most text first"));
        assertTrue(AriDiscover.explain(proposal).contains("rows extracted      230"));
        assertEquals("one", AriDiscover.variants(sources).get("recommendation"));
        assertNotEquals(UNKNOWN, AriDiscover.infer(sources, Map.of("holdout", 1)).get("holdout"));
        var mixed = new ArrayList<>(sources);
        Path fixtures = Path.of(System.getProperty("gbasic.repo.root"), "examples/fixtures/ari_discover/variants");
        for (int i = 1; i <= 5; i++) {
            String id = String.format(Locale.ROOT, "t%02d_teller_session.rpt", i);
            mixed.add(Map.of("id", id, "text", Files.readString(fixtures.resolve(id))));
        }
        var variants = AriDiscover.variants(mixed);
        assertEquals("split", variants.get("recommendation"));
        assertEquals(13, ((Map<?, ?>) variants.get("split")).get("served"));
    }

    private static List<Map<String, String>> loadBranches(int count) throws IOException {
        Path fixtures = Path.of(System.getProperty("gbasic.repo.root"), "examples/fixtures/ari_discover");
        var result = new ArrayList<Map<String, String>>();
        for (int i = 1; i <= count; i++) {
            String id = String.format(Locale.ROOT, "%02d_branch_activity.rpt", i);
            result.add(Map.of("id", id, "text", Files.readString(fixtures.resolve(id))));
        }
        return result;
    }
}
