package org.gbasic.migration.examples;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.gbasic.migration.runtime.GbCodec;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Llm;
import org.gbasic.migration.stdlib.Mdna;

public final class MdnaPanelTest {
    private MdnaPanelTest() {}

    public static void main(String[] args) {
        run(ignored -> {});
    }

    static void run(Consumer<String> transportCalled) {
        var bull = fixture("bull-model", """
                {"candor": 80, "stance_read": "Brand momentum looks genuine", "evasions": [], "citations": ["risk_added_count"]}""", transportCalled);
        var bear = fixture("bear-model", """
                {"candor": 35, "stance_read": "Downplays tariff and margin pressure", "evasions": ["vague on tariffs", "no FCF detail"], "citations": ["hedge_shift"]}""", transportCalled);
        var forensic = fixture("forensic-model", """
                {"candor": 50, "stance_read": "Numbers and narrative mostly agree", "evasions": ["hedging rose"], "citations": ["risk_removed_count"]}""", transportCalled);
        var muddled = fixture("muddled-model", "I decline to answer in JSON. Here is some prose instead.", transportCalled);
        var referee = fixture("frontier", """
                {"verdict": "lean negative", "candor": 45, "rationale": "Forensic flags unaddressed; bear case credible", "dissent": "candor spread 35 to 80"}""", transportCalled);
        var panelists = List.of(panelist("bull", bull, Mdna.stanceBull()),
                panelist("bear", bear, Mdna.stanceBear()),
                panelist("forensic", forensic, Mdna.stanceForensic()),
                panelist("muddled", muddled, Mdna.stanceForensic()));
        var sections = Map.of("mdna", "Management discussion of results and outlook.",
                "risk_factors", "ITEM 1A. Risk Factors ...");
        var evidence = Map.of("risk_added_count", GbNumber.integer(137), "risk_removed_count", GbNumber.integer(119),
                "hedge_shift", GbNumber.parse("0.0021"), "scorecard", Map.of("m_score", GbNumber.parse("-1.78")));
        var verdicts = Mdna.panel(panelists, sections, evidence);

        List<?> names = (List<?>) verdicts.get("name");
        GbPrint.print("== panel verdict frame ==");
        GbPrint.print("rows=" + names.size());
        for (int i = 0; i < names.size(); i++) {
            Object ok = at(verdicts, "ok", i);
            String line = names.get(i) + ": ok=" + ok + " candor=" + GbPrint.format(at(verdicts, "candor", i));
            if (Boolean.TRUE.equals(ok)) {
                line += " evasions=" + ((List<?>) at(verdicts, "evasions", i)).size()
                        + " read=" + at(verdicts, "stance_read", i);
            }
            GbPrint.print(line);
        }
        GbPrint.print("== disagreement (candor variance, unknowns skipped) ==");
        GbPrint.print("variance=" + GbPrint.format(Mdna.disagreement(verdicts)));
        GbPrint.print("== referee ==");
        var result = Mdna.referee(referee, verdicts);
        GbPrint.print("ok=" + result.get("ok") + " verdict=" + result.get("verdict")
                + " candor=" + GbPrint.format(result.get("candor")));
        GbPrint.print("rationale=" + result.get("rationale"));
        GbPrint.print("dissent=" + result.get("dissent"));
    }

    private static Map<String, Object> panelist(String name, Object model, String stance) {
        return Map.of("name", name, "model", model, "stance", stance);
    }

    private static Object at(Map<String, ?> verdicts, String field, int i) {
        return ((List<?>) verdicts.get(field)).get(i);
    }

    private static Map<String, Object> fixture(String model, String reply, Consumer<String> called) {
        return Llm.withTransport(Llm.anthropic(model, "k"), (handle, request) -> {
            called.accept(model);
            return Map.of("status", 200, "headers", Map.of(), "body", GbCodec.encode(Map.of(
                    "model", "fixture", "content", List.of(Map.of("type", "text", "text", reply)),
                    "usage", Map.of("input_tokens", 1, "output_tokens", 1), "stop_reason", "end_turn")));
        });
    }
}
