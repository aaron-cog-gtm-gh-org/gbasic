package org.gbasic.migration.stdlib;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.junit.jupiter.api.Test;

class AriAdvisorTest {
    private static Path repoRoot() {
        String root = System.getProperty("gbasic.repo.root");
        return root != null && !root.isEmpty() ? Path.of(root) : Path.of(".");
    }

    private static Map<String, Object> inferBranchCorpus() throws IOException {
        Path fixtures = repoRoot().resolve("examples/fixtures/ari_discover");
        List<Map<String, Object>> srcs = new ArrayList<>();
        for (int i = 1; i <= 8; i++) {
            Path f = fixtures.resolve("0" + i + "_branch_activity.rpt");
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", String.valueOf(i));
            item.put("text", Files.readString(f, StandardCharsets.UTF_8));
            srcs.add(item);
        }
        return AriDiscover.infer(srcs);
    }

    private static GbRuntimeException assertLocatedRefusal(int line, int column, Runnable action) {
        GbRuntimeException ex = assertThrows(GbRuntimeException.class, action::run);
        assertEquals(2000, ex.code());
        assertEquals("stdlib/ari_advisor.bas", ex.source());
        assertEquals(line, ex.line());
        assertEquals(column, ex.column());
        return ex;
    }

    @Test
    void nativeAdvisorSuiteEndToEndWithReplay() throws IOException {
        Map<String, Object> p = inferBranchCorpus();
        assertEquals(Boolean.TRUE, p.get("ok"));

        // Evidence package
        Map<String, Object> pkg = AriAdvisor.evidence(p);
        assertEquals("redacted", pkg.get("mode"));
        assertEquals("<IDENTIFIER> <TEXT> <TEXT> <DATE> <MONEY>", pkg.get("row_signature"));
        assertFalse(pkg.containsKey("lines"));
        assertFalse(pkg.containsKey("text"));

        // Masking
        assertEquals("9,999.99", AriAdvisor.mask("1,250.00"));
        assertEquals("Xxxxx, X", AriAdvisor.mask("Smith, J"));
        assertEquals("9999-99-99", AriAdvisor.mask("2026-09-20"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> pkgFields = (List<Map<String, Object>>) pkg.get("fields");
        assertEquals("99-XXX-9999", pkgFields.get(0).get("example"));

        // Replay model call (cryptographic fingerprint match against tests/ari_advisor/replay)
        String replayDir = repoRoot().resolve("tests/ari_advisor/replay").toString();
        Map<String, Object> m = Llm.replay(Llm.openai("gpt-4o-mini", "not-used-in-replay"), replayDir);
        Map<String, Object> r = AriAdvisor.adviseNames(p, m);
        @SuppressWarnings("unchecked")
        Map<String, Object> advisor = (Map<String, Object>) r.get("advisor");
        assertEquals(Boolean.TRUE, advisor.get("answered"));
        assertEquals("ari-advisor-2", advisor.get("prompt_version"));

        // Proposed, never adopted
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rFields = (List<Map<String, Object>>) r.get("fields");
        Map<String, Object> f0 = rFields.get(0);
        assertEquals("posted", f0.get("name"));
        @SuppressWarnings("unchecked")
        Map<String, Object> advice0 = (Map<String, Object>) f0.get("advice");
        assertEquals("posted_date", advice0.get("proposed"));
        assertEquals(Boolean.FALSE, advice0.get("adopted"));
        assertEquals("llm", advice0.get("source"));

        // Adoption is a person's act, one field at a time
        Map<String, Object> a = AriAdvisor.adopt(r, "posted");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> aFields = (List<Map<String, Object>>) a.get("fields");
        assertEquals("posted_date", aFields.get(0).get("name"));
        assertEquals("posted", aFields.get(0).get("name_was"));
        @SuppressWarnings("unchecked")
        Map<String, Object> aAdvice0 = (Map<String, Object>) aFields.get(0).get("advice");
        assertEquals(Boolean.TRUE, aAdvice0.get("adopted"));
        assertEquals("amount", aFields.get(1).get("name"));
        @SuppressWarnings("unchecked")
        Map<String, Object> aAdvice1 = (Map<String, Object>) aFields.get(1).get("advice");
        assertEquals(Boolean.FALSE, aAdvice1.get("adopted"));

        if (r.containsKey("spec")) {
            String spec = String.valueOf(a.get("spec"));
            assertTrue(spec.contains("field posted_date:"));
            assertFalse(spec.contains("field posted:"));
        }

        // Prompt neutrality & domain forwarding
        String plain = AriAdvisor.nameSystem(AriAdvisor.defaultOptions());
        assertFalse(plain.contains("banking"));
        Map<String, Object> o2 = AriAdvisor.defaultOptions();
        o2.put("domain", "a field-service company's monthly call register");
        assertTrue(AriAdvisor.nameSystem(o2).contains("The report: a field-service company's monthly call register."));

        // Refusals
        assertTrue(assertLocatedRefusal(101, 9,
                () -> AriAdvisor.evidence(p, Map.of("mode", "sideways")))
                .getMessage().contains("unknown mode 'sideways'"));

        assertTrue(assertLocatedRefusal(95, 13,
                () -> AriAdvisor.evidence(p, Map.of("redact", Boolean.TRUE)))
                .getMessage().contains("unknown option 'redact'"));

        assertTrue(assertLocatedRefusal(233, 9,
                () -> AriAdvisor.adviseNames(p, m, Map.of("mode", "off")))
                .getMessage().contains("mode is off"));

        // Null corpus refusal
        Path nullDir = repoRoot().resolve("examples/fixtures/ari_discover/null");
        List<Map<String, Object>> nulls = new ArrayList<>();
        try (var stream = Files.list(nullDir)) {
            for (Path nf : stream.sorted().toList()) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", nf.getFileName().toString());
                item.put("text", Files.readString(nf, StandardCharsets.UTF_8));
                nulls.add(item);
            }
        }
        Map<String, Object> np = AriDiscover.infer(nulls);
        assertEquals(Boolean.FALSE, np.get("ok"));
        assertTrue(assertLocatedRefusal(249, 9, () -> AriAdvisor.adviseNames(np, m))
                .getMessage().contains("nothing established to name"));

        // Control: established proposal is still advised
        Map<String, Object> ok2 = AriAdvisor.adviseNames(p, m);
        @SuppressWarnings("unchecked")
        Map<String, Object> ok2Advisor = (Map<String, Object>) ok2.get("advisor");
        assertEquals(Boolean.TRUE, ok2Advisor.get("answered"));
    }

    @Test
    void modesFullAndAdoptRefusals() throws IOException {
        assertEquals(List.of("off", "local", "redacted", "full"), AriAdvisor.modes());

        Map<String, Object> p = inferBranchCorpus();
        Map<String, Object> full = AriAdvisor.evidence(p, Map.of("mode", "full"));
        assertEquals("full", full.get("mode"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> sFields = (List<Map<String, Object>>) full.get("fields");
        assertFalse("99-XXX-9999".equals(sFields.get(0).get("example")));

        Map<String, Object> offPkg = AriAdvisor.evidence(p, Map.of("mode", "off"));
        assertEquals("off", offPkg.get("mode"));

        assertEquals("ari_advisor: options must be a record",
                assertLocatedRefusal(90, 9, () -> AriAdvisor.resolveOptions("bad")).getMessage());

        Map<String, Object> badDomain = AriAdvisor.defaultOptions();
        badDomain.put("domain", 123);
        assertEquals("ari_advisor: domain is a sentence saying what the report is, as text",
                assertLocatedRefusal(207, 13, () -> AriAdvisor.nameSystem(badDomain)).getMessage());

        assertTrue(assertLocatedRefusal(316, 17, () -> AriAdvisor.adopt(p, "posted"))
                .getMessage().contains("no advice"));

        assertEquals("ari_advisor.adopt: no field named 'missing'",
                assertLocatedRefusal(331, 9, () -> AriAdvisor.adopt(p, "missing")).getMessage());
    }

    private static GbRuntimeException assertLocatedRuntimeError(
            int code, int line, int column, Runnable action) {
        GbRuntimeException ex = assertThrows(GbRuntimeException.class, action::run);
        assertEquals(code, ex.code());
        assertEquals("stdlib/ari_advisor.bas", ex.source());
        assertEquals(line, ex.line());
        assertEquals(column, ex.column());
        return ex;
    }

    @Test
    void malformedProposalsAndFieldsMatchNativeDiagnostics() {
        assertEquals("field access expects a record",
                assertLocatedRuntimeError(1003, 139, 5, () -> AriAdvisor.evidence("bad")).getMessage());
        assertEquals("for in expects an array, a file, an sql block or a csv source",
                assertLocatedRuntimeError(1003, 139, 5,
                        () -> AriAdvisor.evidence(Map.of("fields", "bad"))).getMessage());
        assertEquals("has: first argument must be a record",
                assertLocatedRuntimeError(1003, 144, 30,
                        () -> AriAdvisor.evidence(Map.of("fields", List.of("bad")))).getMessage());

        assertEquals("field access expects a record",
                assertLocatedRuntimeError(1003, 310, 5, () -> AriAdvisor.adopt("bad", "x")).getMessage());
        assertEquals("indexing expected array or record but got string; use mid for part of a string",
                assertLocatedRuntimeError(1003, 314, 18,
                        () -> AriAdvisor.adopt(Map.of("fields", "bad"), "x")).getMessage());
        assertEquals("field access expects a record",
                assertLocatedRuntimeError(1003, 314, 27,
                        () -> AriAdvisor.adopt(Map.of("fields", List.of("bad")), "x")).getMessage());
        assertEquals("has: first argument must be a record",
                assertLocatedRuntimeError(1003, 205, 16, () -> AriAdvisor.nameSystem(null)).getMessage());
        assertEquals("has: first argument must be a record",
                assertLocatedRuntimeError(1003, 248, 28,
                        () -> AriAdvisor.adviseNames(null, Map.of(), Map.of("mode", "redacted"))).getMessage());
    }

    private static void assertOnlyGbRuntimeOrSuccess(Runnable action) {
        try {
            action.run();
        } catch (GbRuntimeException | org.gbasic.migration.runtime.GbError expected) {
            assertTrue(expected.getMessage() != null);
        }
    }

    @Test
    void everyPublicEntryPointNeverLeaksRawJavaExceptions() {
        Object[] badValues = {
            "bad",
            org.gbasic.migration.runtime.GbNumber.integer(42),
            org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN,
            Map.of(),
            null
        };
        for (Object bad : badValues) {
            assertOnlyGbRuntimeOrSuccess(() -> AriAdvisor.resolveOptions(bad));
            assertOnlyGbRuntimeOrSuccess(() -> AriAdvisor.evidence(bad));
            assertOnlyGbRuntimeOrSuccess(() -> AriAdvisor.evidence(Map.of("fields", List.of()), bad));
            assertOnlyGbRuntimeOrSuccess(() -> AriAdvisor.adopt(bad, "x"));
            Map<String, Object> badFieldsProp = new LinkedHashMap<>();
            if (bad != null) {
                badFieldsProp.put("fields", bad);
            }
            assertOnlyGbRuntimeOrSuccess(() -> AriAdvisor.evidence(badFieldsProp));
            assertOnlyGbRuntimeOrSuccess(() -> AriAdvisor.adopt(badFieldsProp, "x"));
            Map<String, Object> badDomainOpt = new LinkedHashMap<>();
            if (bad != null) {
                badDomainOpt.put("domain", bad);
            }
            assertOnlyGbRuntimeOrSuccess(() -> AriAdvisor.nameSystem(badDomainOpt));
        }
        assertOnlyGbRuntimeOrSuccess(() -> AriAdvisor.mask(null));
        assertOnlyGbRuntimeOrSuccess(() -> AriAdvisor.nameSystem(null));
        assertOnlyGbRuntimeOrSuccess(() -> AriAdvisor.adviseNames(null, Map.of(), Map.of("mode", "redacted")));
        assertOnlyGbRuntimeOrSuccess(() -> AriAdvisor.adopt(Map.of("fields", List.of()), null));
    }
}
