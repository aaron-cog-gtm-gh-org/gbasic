package org.gbasic.migration.stdlib;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import org.gbasic.migration.runtime.GbConsole;
import org.gbasic.migration.runtime.GbKinds;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbUnicodeCase;
import org.gbasic.migration.runtime.GbXml;

import static org.gbasic.migration.runtime.GbNumber.Operator.ADD;
import static org.gbasic.migration.runtime.GbNumber.Operator.MULTIPLY;
import static org.gbasic.migration.runtime.GbNumber.Operator.SUBTRACT;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.gbasic.migration.runtime.GbValues.record;

public final class Mdna {
    private static final List<String> LEXICON = List.of(
            "may", "might", "could", "would", "should", "can", "cannot",
            "possibly", "potentially", "approximately", "generally", "substantially",
            "believe", "believes", "believed", "expect", "expects", "expected",
            "anticipate", "anticipates", "anticipated", "estimate", "estimates", "estimated",
            "intend", "intends", "intended", "project", "projects", "projected",
            "assume", "assumes", "assumed", "likely", "unlikely", "uncertain", "uncertainty",
            "tend", "tends", "seek", "seeks", "plan", "plans", "perhaps", "presumably",
            "roughly", "somewhat", "appear", "appears", "seem", "seems", "predict", "predicts");
    private static final String SEPARATORS = "\n\t\r\u00a0.,;:()\"'!?/%$&-_[]{}*|<>=+@#\u00e2";

    private Mdna() {}

    public static String text(String htmlText) {
        return plainText(GbXml.parseHtml(htmlText));
    }

    public static Map<String, Object> sections(String htmlText) {
        return sectionsFromText(text(htmlText));
    }

    public static Map<String, Object> sectionsFromHtmlBytes(byte[] html) {
        return sectionsFromText(plainText(GbXml.parseHtmlBytes(html)));
    }

    public static Map<String, Object> sectionsFromHtmlBytes(byte[] html, GbXml.HtmlSession parser) {
        return sectionsFromText(plainText(parser.parseBytes(html)));
    }

    public static Map<String, Object> sections(String htmlText, GbXml.HtmlSession parser) {
        return sectionsFromText(plainText(parser.parse(htmlText)));
    }

    private static String plainText(Map<String, Object> html) {
        return GbXml.text(html).replace('\u00a0', ' ');
    }

    private static Map<String, Object> sectionsFromText(String full) {
        return record("mdna", section(full, "ITEM 7.", "ITEM 7A.", "ITEM 8."),
                "risk_factors", section(full, "ITEM 1A.", "ITEM 1B.", "ITEM 2."));
    }

    private static Object section(String full, String startMarker, String... endMarkers) {
        int start = full.indexOf(startMarker);
        if (start == -1) return UNKNOWN;
        int after = start + startMarker.length();
        int best = full.length();
        for (String marker : endMarkers) {
            int candidate = full.indexOf(marker, after);
            if (candidate != -1 && candidate < best) best = candidate;
        }
        return GbConsole.trim(full.substring(start, best));
    }

    private static LinkedHashSet<String> sentences(String text) {
        var out = new LinkedHashSet<String>();
        String flat = text.replace('\n', ' ').replace('\t', ' ');
        for (String raw : flat.split("\\. ", -1)) {
            String normalized = String.join(" ", List.of(raw.split(" ", -1)).stream()
                    .filter(part -> !part.isEmpty()).toList());
            if (normalized.endsWith(".")) normalized = GbConsole.trim(normalized.substring(0, normalized.length() - 1));
            if (normalized.codePointCount(0, normalized.length()) >= 25) out.add(normalized);
        }
        return out;
    }

    public static Map<String, Object> riskDiff(Object priorRisk, Object currentRisk) {
        if (!(priorRisk instanceof String prior) || !(currentRisk instanceof String current)) {
            return record("added", UNKNOWN, "removed", UNKNOWN, "added_count", UNKNOWN, "removed_count", UNKNOWN,
                    "common_count", UNKNOWN, "prior_count", UNKNOWN, "current_count", UNKNOWN);
        }
        var ps = sentences(prior);
        var cs = sentences(current);
        var added = cs.stream().filter(sentence -> !ps.contains(sentence)).toList();
        var removed = ps.stream().filter(sentence -> !cs.contains(sentence)).toList();
        return record("added", added, "removed", removed, "added_count", num(added.size()),
                "removed_count", num(removed.size()), "common_count", num(cs.size() - added.size()),
                "prior_count", num(ps.size()), "current_count", num(cs.size()));
    }

    public static List<String> hedgeLexicon() {
        return LEXICON;
    }

    public static Map<String, Object> hedgeStats(Object value) {
        if (!(value instanceof String text)) return record("hedge", UNKNOWN, "total", UNKNOWN, "rate", UNKNOWN);
        String cleaned = GbUnicodeCase.lower(text);
        for (int i = 0; i < SEPARATORS.length(); i++) cleaned = cleaned.replace(SEPARATORS.charAt(i), ' ');
        long total = 0, hedge = 0;
        for (String word : cleaned.split(" ", -1)) {
            if (!word.isEmpty()) {
                total++;
                if (LEXICON.contains(word)) hedge++;
            }
        }
        Object rate = total == 0 ? UNKNOWN : num(hedge).divide(num(total));
        return record("hedge", num(hedge), "total", num(total), "rate", rate);
    }

    public static Object hedgeRate(Object text) {
        return hedgeStats(text).get("rate");
    }

    public static Map<String, Object> evidence(Map<String, ?> prior, Map<String, ?> current, Object scorecard) {
        var risk = riskDiff(field(prior, "risk_factors"), field(current, "risk_factors"));
        var hp = hedgeStats(field(prior, "mdna"));
        var hc = hedgeStats(field(current, "mdna"));
        Object shift = UNKNOWN;
        if (hp.get("rate") instanceof GbNumber before && hc.get("rate") instanceof GbNumber after) {
            shift = after.calculate(SUBTRACT, before, code -> { });
        }
        return record("risk_added", risk.get("added"), "risk_removed", risk.get("removed"),
                "risk_added_count", risk.get("added_count"), "risk_removed_count", risk.get("removed_count"),
                "hedge_prior", hp, "hedge_current", hc, "hedge_shift", shift, "scorecard", scorecard);
    }

    public static String stanceBull() {
        return "You are a bullish equity analyst. Read the filing for genuine strengths and give management a fair"
                + " hearing, but do not excuse clear evasions. Judge how candidly management discusses its business.";
    }

    public static String stanceBear() {
        return "You are a skeptical short-seller. Hunt for what management is downplaying, omitting, or spinning."
                + " Judge how candidly management discusses the risks and weaknesses in its business.";
    }

    public static String stanceForensic() {
        return "You are a forensic accountant. Focus on whether the narrative and the numbers agree, on hedging"
                + " language, and on risks that appeared or vanished. Judge how candidly management discusses its business.";
    }

    public static String stanceReferee() {
        return "You are the chief investment officer refereeing a panel of analysts. You see only their verdicts and"
                + " the deterministic evidence. Adjudicate the disagreement, weigh candor against the forensic"
                + " scorecard, and issue a single decision. Do not invent facts the analysts did not raise.";
    }

    private static String analystPrompt(Map<String, ?> sections, Map<String, ?> evidence) {
        String snippet = field(sections, "mdna") instanceof String text ? text : "";
        int length = snippet.codePointCount(0, snippet.length());
        if (length > 6000) snippet = snippet.substring(0, snippet.offsetByCodePoints(0, 6000));
        var p = new StringBuilder("Analyze this 10-K MD&A excerpt together with the deterministic evidence, then"
                + " return your verdict.\n\n=== MD&A EXCERPT ===\n")
                .append(snippet).append("\n\n=== DETERMINISTIC EVIDENCE ===\n");
        for (String key : List.of("risk_added_count", "risk_removed_count", "hedge_shift", "scorecard")) {
            p.append(key).append(": ").append(GbPrint.format(field(evidence, key))).append('\n');
        }
        return p.append("\nRespond with ONLY a JSON object of the form: {\"candor\": <integer 0-100>,"
                + " \"stance_read\": <one-sentence string>, \"evasions\": [<strings>],"
                + " \"citations\": [<evidence keys or MD&A quotes>]}").toString();
    }

    public static Map<String, Object> panel(List<? extends Map<String, ?>> panelists, Map<String, ?> sections,
                                            Map<String, ?> evidence) {
        String prompt = analystPrompt(sections, evidence);
        var names = new ArrayList<>();
        var candor = new ArrayList<>();
        var reads = new ArrayList<>();
        var evasions = new ArrayList<>();
        var citations = new ArrayList<>();
        var ok = new ArrayList<Boolean>();
        for (var panelist : panelists) {
            Object reply = Llm.askJson(model(field(panelist, "model")), field(panelist, "stance"), prompt);
            boolean parsed = reply != UNKNOWN;
            names.add(field(panelist, "name"));
            candor.add(parsed ? field(reply, "candor") : UNKNOWN);
            reads.add(parsed ? field(reply, "stance_read") : UNKNOWN);
            evasions.add(parsed ? field(reply, "evasions") : UNKNOWN);
            citations.add(parsed ? field(reply, "citations") : UNKNOWN);
            ok.add(parsed);
        }
        return record("name", names, "candor", candor, "stance_read", reads, "evasions", evasions,
                "citations", citations, "ok", ok);
    }

    public static Object disagreement(Map<String, ?> verdicts) {
        return disagreement(verdicts, code -> GbPrint.print(System.err,
                "warning: this sum of two exact numbers does not fit a whole number the runtime can hold,"
                        + " so the answer is approximate from here on at stdlib/mdna.bas:368:19 [" + code + "]"));
    }

    public static Object disagreement(Map<String, ?> verdicts, IntConsumer warnings) {
        var scores = array(field(verdicts, "candor")).stream().filter(GbNumber.class::isInstance)
                .map(GbNumber.class::cast).toList();
        if (scores.size() < 2) return UNKNOWN;
        var sum = num(0);
        for (var score : scores) sum = sum.calculate(ADD, score, warnings);
        var count = num(scores.size());
        var mean = sum.divide(count);
        var squares = num(0);
        for (var score : scores) {
            var delta = score.calculate(SUBTRACT, mean, warnings);
            squares = squares.calculate(ADD, delta.calculate(MULTIPLY, delta, warnings), warnings);
        }
        return squares.divide(count);
    }

    private static String refereePrompt(Map<String, ?> verdicts) {
        var p = new StringBuilder("The analyst panel returned these verdicts. Adjudicate them into one decision.\n\n");
        List<?> names = array(field(verdicts, "name"));
        for (int i = 0; i < names.size(); i++) {
            p.append("- ").append(GbPrint.format(names.get(i)))
                    .append(": candor=").append(GbPrint.format(array(field(verdicts, "candor")).get(i)))
                    .append(", read=").append(GbPrint.format(array(field(verdicts, "stance_read")).get(i)))
                    .append(", evasions=").append(GbPrint.format(array(field(verdicts, "evasions")).get(i))).append('\n');
        }
        return p.append("\nRespond with ONLY a JSON object: {\"verdict\": <string>, \"candor\": <integer 0-100>,"
                + " \"rationale\": <string>, \"dissent\": <string>}").toString();
    }

    public static Map<String, Object> referee(Map<String, ?> frontierModel, Map<String, ?> verdicts) {
        Object reply = Llm.askJson(frontierModel, stanceReferee(), refereePrompt(verdicts));
        if (reply == UNKNOWN) {
            return record("verdict", UNKNOWN, "candor", UNKNOWN, "rationale", UNKNOWN, "dissent", UNKNOWN, "ok", false);
        }
        return record("verdict", field(reply, "verdict"), "candor", field(reply, "candor"),
                "rationale", field(reply, "rationale"), "dissent", field(reply, "dissent"), "ok", true);
    }

    private static Object field(Object value, String key) {
        if (value instanceof Map<?, ?> fields) return fields.containsKey(key) ? fields.get(key) : UNKNOWN;
        if (value instanceof List<?>) throw new IllegalArgumentException("indexing an array expected number but got string");
        throw new IllegalArgumentException("indexing expected array or record but got " + GbKinds.type(value)
                + (value instanceof String ? "; use mid for part of a string" : ""));
    }

    private static List<?> array(Object value) {
        if (value instanceof List<?> list) return list;
        throw new IllegalArgumentException("expected an array");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, ?> model(Object value) {
        if (value instanceof Map<?, ?>) return (Map<String, ?>) value;
        throw new IllegalArgumentException("llm model handle must be a record");
    }
}
