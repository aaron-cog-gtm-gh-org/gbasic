package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReasoningTest {
    @Test
    void emptyContextIsAcceptedWithoutInventingThresholds() {
        assertEquals(org.gbasic.migration.runtime.GbPrint.Missing.NOTHING,
                Reasoning.checkContext(Map.of(), "audit"));
    }

    @Test
    void sourceStdout() throws IOException {
        var repo = Path.of(System.getProperty("gbasic.repo.root"));
        GoldenTestSupport.assertStdoutAgainst(repo.resolve("java/src/test/resources/reasoning.stdout"), args -> {
            GbPrint.print(Reasoning.nulls());
            GbPrint.print(Reasoning.comparisons());
            GbPrint.print(Reasoning.confidenceKinds());
            GbPrint.print(Reasoning.contextFields());
            GbPrint.print(Reasoning.hypothesis(rec("name", "traffic", "predicts", rec("region", "west"),
                    "discriminator", "count visits")));
            GbPrint.print(Reasoning.outcome(rec("expected", GbNumber.parse("0.5"), "observed", GbNumber.parse("0.49"),
                    "measured_at", "now", "holdout", GbNumber.parse("0.2"))));
            GbPrint.print(Reasoning.provenance(rec("method", "count", "rows", 42, "parameters", Map.of())));
        });
    }

    @Test
    void rA_compareKindsAndValues() {
        assertEquals(-1, Reasoning.compareConfidence("confidence", GbNumber.parse("0.100000000000000001"),
                "confidence", GbNumber.parse("0.100000000000000002")));
        assertEquals(0, Reasoning.compareConfidence("support", 3, "support", GbNumber.parse("3.0")));
        assertEquals(0, Reasoning.compareConfidence("support", Double.NaN, "support", 3));
        assertEquals(1, Reasoning.compareConfidence("assurance", 2, "assurance", 1));
        assertEquals(0, Reasoning.compareConfidence("support", 1, "support", true));
        assertEquals(1, Reasoning.compareConfidence("support", "😀", "support", "\uE000"));
        assertEquals(1, Reasoning.compareConfidence("support", Money.of("USD", "0.0045"),
                "support", Money.of("USD", "0.0044")));
        refused("reasoning: C is not a confidence kind -- confidence, support, assurance",
                () -> Reasoning.compareConfidence("C", 1, "S", 2));
        refused("reasoning: S is not a confidence kind -- confidence, support, assurance",
                () -> Reasoning.compareConfidence("confidence", 1, "S", 2));
        refused("reasoning: cannot compare confidence with support",
                () -> Reasoning.compareConfidence("confidence", 1, "support", 2));
        refused("unknown cannot be used as a condition",
                () -> Reasoning.compareConfidence("support", UNKNOWN, "support", 2));
        refused("unknown and nothing support only = and !=",
                () -> Reasoning.compareConfidence("support", NOTHING, "support", 2));
        refused("a string and a number have no order",
                () -> Reasoning.compareConfidence("support", "1", "support", 2));
    }

    @Test
    void rB_findingRequiredFieldsForbiddenAndDefaults() {
        refused("reasoning.finding expects a record", () -> Reasoning.finding(List.of()));
        required("finding", goodFinding(), Reasoning::finding,
                "subject", "measure", "observation", "search", "null", "strength", "contributors", "provenance");
        for (String field : List.of("materiality", "cause", "causes", "assurance")) {
            String prefix = switch (field) {
                case "materiality" -> "reasoning.finding: materiality is not a property";
                case "cause", "causes" -> "reasoning.finding: a Finding carries ";
                default -> "reasoning.finding: \u0060assurance\u0060 is the decision layer";
            };
            refused(prefix, () -> Reasoning.finding(rec(field, UNKNOWN)));
        }
        var f = goodFinding();
        for (Object value : List.of(UNKNOWN, 0, -1)) {
            f.put("search", rec("cells", value, "width", 2));
            refused("reasoning.finding: \u0060search.cells\u0060 is required", () -> Reasoning.finding(f));
        }
        f.put("search", rec("cells", 1));
        refused("reasoning.finding: \u0060search.width\u0060 is required", () -> Reasoning.finding(f));
        f.put("search", rec("cells", 1, "width", NOTHING));
        for (Object value : List.of(UNKNOWN, NOTHING, "forecast")) {
            f.put("null", rec("kind", value));
            refused("reasoning.finding: the null must be declared", () -> Reasoning.finding(f));
        }
        f.put("null", rec("kind", "siblings_permuted"));
        f.put("unused", "dropped");
        f.put("hypotheses", List.of("alternative"));
        f.put("shares_reportable", false);
        f.put("confidence", UNKNOWN);
        f.put("period", NOTHING);
        var valid = Reasoning.finding(f);
        assertEquals(List.of("subject", "measure", "observation", "search", "null", "strength", "contributors",
                "provenance", "period", "hypotheses", "shares_reportable", "associations"),
                new ArrayList<>(valid.keySet()));
        assertEquals(List.of(), valid.get("associations"));
        assertSame(NOTHING, valid.get("period"));
        assertEquals(List.of(), Reasoning.finding(goodFinding()).get("hypotheses"));
        assertFalse(valid.containsKey("unused"));
    }

    @Test
    void rC_contextAndDecision() {
        assertSame(NOTHING, Reasoning.checkContext(Map.of(), "decide"));
        assertSame(NOTHING, Reasoning.checkContext(rec("objectives", UNKNOWN, "thresholds", NOTHING,
                "authority", 1, "approval", false), "decide"));
        refused("decide expects a context record", () -> Reasoning.checkContext(NOTHING, "decide"));
        refused("decide: a context has no field \u0060threshold\u0060", () -> Reasoning.checkContext(rec("threshold", 1), "decide"));
        refused("reasoning.decision expects a record", () -> Reasoning.decision(NOTHING));
        required("decision", goodDecision(), Reasoning::decision, "objective", "alternatives", "recommendation",
                "expected_value", "authority_required", "sized_off", "finding", "provenance");
        for (String field : List.of("confidence", "authorized", "permitted")) {
            String prefix = field.equals("confidence") ? "reasoning.decision: \u0060confidence\u0060 is the insight layer"
                    : "reasoning.decision: a Decision does not decide whether it is allowed.";
            refused(prefix, () -> Reasoning.decision(rec(field, NOTHING)));
        }
        var d = goodDecision();
        for (Object f : List.of(NOTHING, Map.of(), rec("subject", "west"))) {
            d.put("finding", f);
            refused("reasoning.decision: \u0060finding\u0060 must name", () -> Reasoning.decision(d));
        }
        d.put("finding", rec("subject", "west", "measure", "margin"));
        for (Object sized : List.of(rec("quantity", "lost"), rec("established", true))) {
            d.put("sized_off", sized);
            refused("reasoning.decision: \u0060sized_off\u0060 must name", () -> Reasoning.decision(d));
        }
        d.put("sized_off", rec("quantity", "lost", "established", false));
        refused("reasoning.decision: sized off lost, which the finding did NOT establish", () -> Reasoning.decision(d));
        d.put("sized_off", rec("quantity", "lost", "established", 1));
        var extra = new ArrayList<>(List.of("first"));
        d.put("extra", extra);
        var copy = Reasoning.decision(d);
        assertEquals(new ArrayList<>(d.keySet()), new ArrayList<>(copy.keySet()));
        extra.add("later");
        assertEquals(List.of("first"), copy.get("extra"));
    }

    @Test
    void rD_hypothesisAndAction() {
        refused("reasoning.hypothesis expects a record", () -> Reasoning.hypothesis(NOTHING));
        var h = rec("name", "traffic", "predicts", rec("region", "west"), "discriminator", "count visits");
        required("hypothesis", h, Reasoning::hypothesis, "name", "predicts", "discriminator");
        h.put("predicts", "");
        refused("reasoning.hypothesis: \u0060predicts\u0060 must be a record", () -> Reasoning.hypothesis(h));
        h.put("predicts", Map.of());
        h.put("explains", true);
        assertEquals(rec("name", "traffic", "predicts", Map.of(), "discriminator", "count visits",
                "rationale", UNKNOWN, "explains", false), Reasoning.hypothesis(h));

        refused("reasoning.action expects a record", () -> Reasoning.action(NOTHING));
        var a = rec("decision", goodDecision(), "context", NOTHING, "rehearsal", true,
                "authority", false, "result", "ok", "provenance", Map.of(), "extra", UNKNOWN);
        required("action", a, Reasoning::action, "decision", "context", "rehearsal", "authority", "result", "provenance");
        assertEquals(a, Reasoning.action(a));
        for (Object d : List.of(NOTHING, Map.of())) {
            a.put("decision", d);
            refused("reasoning.action: this decision does not name the finding", () -> Reasoning.action(a));
        }
    }

    @Test
    void rE_outcomeEvidenceAndObservation() {
        var spec = rec("expected", 1, "observed", GbNumber.parse("0.49"), "measured_at", "now");
        refused("reasoning.outcome expects a record", () -> Reasoning.outcome(NOTHING));
        required("outcome", spec, Reasoning::outcome, "expected", "observed", "measured_at");
        var uncontrolled = Reasoning.outcome(spec);
        assertEquals(false, uncontrolled.get("controlled"));
        assertSame(UNKNOWN, uncontrolled.get("effect"));
        assertFalse(uncontrolled.containsKey("holdout"));
        spec.put("holdout", GbNumber.parse("0.20"));
        var controlled = Reasoning.outcome(spec);
        assertEquals(true, controlled.get("controlled"));
        assertEquals("0.29", controlled.get("effect").toString());
        spec.put("observed", Money.of("USD", "1.000001"));
        spec.put("holdout", Money.of("USD", "0.999999"));
        assertEquals(Money.of("USD", "0.000002"), Reasoning.outcome(spec).get("effect"));
        spec.put("holdout", Money.of("EUR", "1"));
        refused("cannot subtract money in different currencies (USD and EUR)", () -> Reasoning.outcome(spec));
        spec.put("holdout", 0);
        refused("cannot use '-' between money and a plain number", () -> Reasoning.outcome(spec));
        spec.put("observed", Long.MAX_VALUE);
        spec.put("holdout", -1);
        var warnings = new ArrayList<Integer>();
        assertEquals(GbNumber.Kind.INEXACT, ((GbNumber) Reasoning.outcome(spec, warnings::add).get("effect")).kind());
        assertEquals(List.of(2112), warnings);

        spec.put("observed", GbDateTime.date(LocalDate.of(2026, 4, 2), GbDateTime.Precision.DAY));
        spec.put("holdout", GbDateTime.date(LocalDate.of(2026, 3, 31), GbDateTime.Precision.DAY));
        assertEquals(new GbDuration(0, 0, 0, 2, 0, 0, 0), Reasoning.outcome(spec).get("effect"));
        spec.put("holdout", NOTHING);
        refused("arithmetic operator '-' expected number but got datetime", () -> Reasoning.outcome(spec));

        var a = rec("decision", goodDecision());
        refused("reasoning.as_evidence expects an Action", () -> Reasoning.asEvidence(Map.of()));
        refused("reasoning.as_observation expects an Action", () -> Reasoning.asObservation(NOTHING));
        refused("reasoning.as_evidence: this action has no measured outcome", () -> Reasoning.asEvidence(a));
        refused("reasoning.as_observation: this action has no measured outcome", () -> Reasoning.asObservation(a));
        a.put("outcome", uncontrolled);
        refused("reasoning.as_evidence: this outcome has no comparison", () -> Reasoning.asEvidence(a));
        var obs = Reasoning.asObservation(a);
        assertEquals("prior_observation", obs.get("kind"));
        assertEquals(true, obs.get("uncontrolled"));
        assertEquals("no comparison, so this is what happened next and not the effect of acting", obs.get("caveat"));
        a.put("outcome", controlled);
        var evidence = Reasoning.asEvidence(a);
        assertEquals(List.of("kind", "decision", "about", "expected", "observed", "holdout", "effect", "met", "controlled"),
                new ArrayList<>(evidence.keySet()));
        assertEquals("prior_action", evidence.get("kind"));
        assertEquals(rec("measure", "margin", "intervention", "review"), evidence.get("about"));
        assertEquals("0.29", evidence.get("effect").toString());
        assertEquals(true, Reasoning.asObservation(a).get("uncontrolled"));
        a.put("outcome", Map.of());
        refused("unknown cannot be used as a condition", () -> Reasoning.asEvidence(a));
    }

    @Test
    void rF_provenanceAndCompleteness() {
        assertEquals(List.of("provenance"), Reasoning.provenanceComplete(Map.of()));
        assertEquals(List.of("provenance.method", "provenance.rows", "provenance.parameters",
                "search", "null", "observation", "measure"), Reasoning.provenanceComplete(rec("provenance", Map.of())));
        var p = rec("method", "count", "rows", 42, "parameters", Map.of());
        refused("reasoning.provenance expects a record", () -> Reasoning.provenance(NOTHING));
        required("provenance", p, Reasoning::provenance, "method", "rows", "parameters");
        assertEquals(List.of(), Reasoning.provenance(p).get("assumptions"));
        assertFalse(Reasoning.provenance(p).containsKey("as_of"));
        p.put("assumptions", NOTHING);
        p.put("as_of", "2026-01-01");
        var valid = Reasoning.provenance(p);
        assertEquals(List.of("method", "rows", "parameters", "assumptions", "as_of"), new ArrayList<>(valid.keySet()));
        assertSame(NOTHING, valid.get("assumptions"));
        assertEquals("2026-01-01", valid.get("as_of"));
        var f = goodFinding();
        f.put("provenance", valid);
        assertEquals(List.of(), Reasoning.provenanceComplete(f));
        refused("indexing expected array or record but got nothing",
                () -> Reasoning.provenanceComplete(rec("provenance", NOTHING)));
    }

    private static void refused(String messagePrefix, Runnable run) {
        var failure = assertThrows(IllegalArgumentException.class, run::run);
        assertTrue(failure.getMessage().startsWith(messagePrefix), failure::getMessage);
    }

    private static void required(String name, Map<String, Object> valid,
                                 java.util.function.Consumer<Object> constructor, String... fields) {
        for (String field : fields) {
            var absent = new LinkedHashMap<>(valid);
            absent.remove(field);
            refused("reasoning." + name + " needs a " + field, () -> constructor.accept(absent));
            absent.put(field, UNKNOWN);
            refused("reasoning." + name + " needs a " + field, () -> constructor.accept(absent));
        }
    }

    private static LinkedHashMap<String, Object> rec(Object... fields) {
        var record = new LinkedHashMap<String, Object>();
        for (int i = 0; i < fields.length; i += 2) record.put((String) fields[i], fields[i + 1]);
        return record;
    }

    private static LinkedHashMap<String, Object> goodFinding() {
        return rec("subject", "west", "measure", "margin", "observation", 1, "search", rec("cells", 2, "width", 1),
                "null", rec("kind", "siblings"), "strength", 2, "contributors", List.of(), "provenance", Map.of());
    }

    private static LinkedHashMap<String, Object> goodDecision() {
        return rec("objective", "margin", "alternatives", List.of(), "recommendation", "review", "expected_value", 1,
                "authority_required", "manager", "sized_off", rec("quantity", "loss", "established", true),
                "finding", rec("subject", "west", "measure", "margin"), "provenance", Map.of());
    }
}
