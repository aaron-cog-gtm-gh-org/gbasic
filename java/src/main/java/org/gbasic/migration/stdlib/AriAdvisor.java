package org.gbasic.migration.stdlib;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.gbasic.migration.runtime.GbCodec;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;

/**
 * Port of {@code stdlib/ari_advisor.bas} — optional LLM naming advisor for ARI discovery proposals.
 */
public final class AriAdvisor {
    private static final String SOURCE = "stdlib/ari_advisor.bas";
    private static final List<String> MODES = List.of("off", "local", "redacted", "full");

    private AriAdvisor() {}

    public static List<String> modes() {
        return new ArrayList<>(MODES);
    }

    public static Map<String, Object> defaultOptions() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("mode", "redacted");
        out.put("prompt_version", "ari-advisor-2");
        out.put("max_fields", GbNumber.integer(24));
        out.put("max_examples", GbNumber.integer(3));
        out.put("domain", GbPrint.Missing.NOTHING);
        return out;
    }

    public static Map<String, Object> resolveOptions(Object given) {
        Map<String, Object> o = defaultOptions();
        if (given == null || given == GbPrint.Missing.NOTHING) {
            return o;
        }
        if (!(given instanceof Map<?, ?> map)) {
            throw err(90, 9, "ari_advisor: options must be a record");
        }
        List<String> known = new ArrayList<>(o.keySet());
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            String k = String.valueOf(entry.getKey());
            if (!known.contains(k)) {
                throw err(95, 13,
                        "ari_advisor: unknown option '" + k + "' (known: " + String.join(", ", known) + ")");
            }
            o.put(k, entry.getValue());
        }
        String mode = GbPrint.format(o.get("mode"));
        if (!MODES.contains(mode)) {
            throw err(101, 9,
                    "ari_advisor: unknown mode '" + mode + "' (known: " + String.join(", ", MODES) + ")");
        }
        return o;
    }

    public static String mask(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= '0' && c <= '9') {
                out.append('9');
            } else if (c >= 'a' && c <= 'z') {
                out.append('x');
            } else if (c >= 'A' && c <= 'Z') {
                out.append('X');
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    public static Map<String, Object> evidence(Object proposalObj) {
        return evidence(proposalObj, GbPrint.Missing.NOTHING);
    }

    public static Map<String, Object> evidence(Object proposalObj, Object options) {
        Map<String, Object> o = resolveOptions(options);
        String mode = GbPrint.format(o.get("mode"));
        long maxFields = toLong(o.get("max_fields"));

        if (!(proposalObj instanceof Map<?, ?> proposal)) {
            throw runtimeErr(139, 5, "field access expects a record");
        }
        List<Map<String, Object>> flds = new ArrayList<>();
        Object rawFieldsObj = proposal.get("fields");
        if (!(rawFieldsObj instanceof List<?> rawFields)) {
            throw runtimeErr(139, 5, "for in expects an array, a file, an sql block or a csv source");
        }
        long n = 0;
        for (Object item : rawFields) {
            if (n >= maxFields) {
                break;
            }
            Map<String, Object> f = fieldAsMap(item, 144, 30, "has: first argument must be a record");
            String ex = "";
            if (f.containsKey("example") && f.get("example") != GbPrint.Missing.UNKNOWN && f.get("example") != null) {
                ex = GbPrint.format(f.get("example"));
            }
            if ("redacted".equals(mode)) {
                ex = mask(ex);
            }
            boolean positional = Boolean.TRUE.equals(f.get("positional"));
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("derived_name", f.get("name"));
            entry.put("type", GbPrint.format(f.get("type")));
            entry.put("anchored", !positional);
            entry.put("example", ex);
            flds.add(entry);
            n++;
        }

        List<Object> heads = new ArrayList<>();
        List<Object> tots = new ArrayList<>();
        Object labelsObj = proposal.get("labels");
        if (labelsObj instanceof AriDiscover.CorpusLabels cl) {
            if (cl.headings() != null) {
                heads.addAll(cl.headings());
            }
            if (cl.totals() != null) {
                tots.addAll(cl.totals());
            }
        } else if (labelsObj instanceof Map<?, ?> labels) {
            if (labels.get("headings") instanceof List<?> h) {
                heads.addAll(h);
            }
            if (labels.get("totals") instanceof List<?> t) {
                tots.addAll(t);
            }
        }

        String sig = "";
        Object cnt = GbNumber.integer(0);
        Object familyObj = proposal.get("family");
        if (familyObj instanceof AriDiscover.Family fam) {
            sig = fam.signature() == null ? "" : fam.signature();
            cnt = GbNumber.integer(fam.count());
        } else if (familyObj instanceof Map<?, ?> fam) {
            if (fam.containsKey("signature")) {
                sig = GbPrint.format(fam.get("signature"));
            }
            if (fam.containsKey("count")) {
                cnt = fam.get("count");
            }
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("mode", mode);
        out.put("prompt_version", o.get("prompt_version"));
        out.put("row_signature", sig);
        out.put("row_count", cnt);
        out.put("headings", heads);
        out.put("totals", tots);
        out.put("fields", flds);
        return out;
    }

    public static String nameSystem(Map<String, Object> o) {
        if (o == null) {
            throw runtimeErr(205, 16, "has: first argument must be a record");
        }
        String about = "";
        Object domain = o.get("domain");
        if (domain != null && domain != GbPrint.Missing.NOTHING) {
            if (!(domain instanceof String s)) {
                throw err(207, 13,
                        "ari_advisor: domain is a sentence saying what the report is, as text");
            }
            about = " The report: " + s + ".";
        }
        return "You are naming columns in a report whose structure has "
                + "already been determined by a deterministic parser." + about + " You are given "
                + "each column's derived name, its type, whether it was located by "
                + "an anchor, and a MASKED example where digits are 9 and letters "
                + "are X or x. Propose a better snake_case name for a column ONLY "
                + "where you are confident the derived name is wrong or "
                + "uninformative. It is correct and expected to propose nothing. "
                + "Never invent a meaning the evidence does not support. Reply with "
                + "JSON only: {\"names\":[{\"derived_name\":\"...\",\"proposed\":"
                + "\"...\",\"why\":\"...\"}]}";
    }

    public static Map<String, Object> adviseNames(Map<String, Object> proposal, Map<String, ?> model) {
        return adviseNames(proposal, model, GbPrint.Missing.NOTHING);
    }

    public static Map<String, Object> adviseNames(
            Map<String, Object> proposal, Map<String, ?> model, Object options) {
        Map<String, Object> o = resolveOptions(options);
        String mode = GbPrint.format(o.get("mode"));
        if ("off".equals(mode)) {
            throw err(233, 9, "ari_advisor.advise_names: mode is off; do not call the advisor");
        }
        if (proposal == null) {
            throw runtimeErr(248, 28, "has: first argument must be a record");
        }
        if (proposal.containsKey("ok") && !Boolean.TRUE.equals(proposal.get("ok"))) {
            throw err(249, 9,
                    "ari_advisor.advise_names: this proposal was refused (ok=false); there is nothing established to name");
        }

        Map<String, Object> pkg = evidence(proposal, o);
        Object replyObj = Llm.askJson(model, nameSystem(o), GbCodec.encode(pkg));

        Map<String, Object> prov = new LinkedHashMap<>();
        prov.put("prompt_version", o.get("prompt_version"));
        prov.put("mode", mode);
        prov.put("fields_sent", GbNumber.integer(((List<?>) pkg.get("fields")).size()));
        prov.put("answered", false);
        prov.put("suggestions", GbNumber.integer(0));

        Map<String, Object> out = copyProposal(proposal);
        if (replyObj == null || replyObj == GbPrint.Missing.UNKNOWN) {
            prov.put("why", "the advisor did not return usable JSON");
            out.put("advisor", prov);
            return out;
        }
        if (!(replyObj instanceof Map<?, ?> reply) || !reply.containsKey("names")) {
            prov.put("why", "the advisor's reply carried no `names`");
            out.put("advisor", prov);
            return out;
        }

        prov.put("answered", true);
        long suggestions = 0;
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> fields = (List<Map<String, Object>>) out.get("fields");
        Object namesObj = reply.get("names");
        if (namesObj instanceof List<?> names) {
            for (Object item : names) {
                if (!(item instanceof Map<?, ?> s)) {
                    continue;
                }
                if (!s.containsKey("derived_name") || !s.containsKey("proposed")) {
                    continue;
                }
                String targetName = GbPrint.format(s.get("derived_name"));
                for (int i = 0; i < fields.size(); i++) {
                    Map<String, Object> f = fields.get(i);
                    if (targetName.equals(f.get("name"))) {
                        String why = s.containsKey("why") ? GbPrint.format(s.get("why")) : "";
                        Map<String, Object> fCopy = new LinkedHashMap<>(f);
                        Map<String, Object> advice = new LinkedHashMap<>();
                        advice.put("proposed", GbPrint.format(s.get("proposed")));
                        advice.put("why", why);
                        advice.put("adopted", false);
                        advice.put("source", "llm");
                        fCopy.put("advice", advice);
                        fields.set(i, fCopy);
                        suggestions++;
                    }
                }
            }
        }
        prov.put("suggestions", GbNumber.integer(suggestions));
        out.put("fields", fields);
        out.put("advisor", prov);
        return out;
    }

    public static Map<String, Object> adopt(Object proposalObj, String derivedName) {
        if (!(proposalObj instanceof Map<?, ?> rawProposal)) {
            throw runtimeErr(310, 5, "field access expects a record");
        }
        Object rawFieldsObj = rawProposal.get("fields");
        if (!(rawFieldsObj instanceof List<?>)) {
            if (rawFieldsObj instanceof String) {
                throw runtimeErr(314, 18,
                        "indexing expected array or record but got string; use mid for part of a string");
            }
            throw runtimeErr(314, 18, "indexing expected array or record but got " + typeName(rawFieldsObj));
        }
        Map<String, Object> out = copyProposal(rawProposal, 314, 27, "field access expects a record");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> fields = (List<Map<String, Object>>) out.get("fields");
        boolean found = false;
        for (int i = 0; i < fields.size(); i++) {
            Map<String, Object> f = fields.get(i);
            if (java.util.Objects.equals(derivedName, f.get("name"))) {
                if (!f.containsKey("advice") || !(f.get("advice") instanceof Map<?, ?> rawAdvice)) {
                    throw err(316, 17,
                            "ari_advisor.adopt: '" + derivedName + "' carries no advice to adopt");
                }
                Map<String, Object> fCopy = new LinkedHashMap<>(f);
                Map<String, Object> aCopy = new LinkedHashMap<>();
                for (Map.Entry<?, ?> entry : rawAdvice.entrySet()) {
                    aCopy.put(String.valueOf(entry.getKey()), entry.getValue());
                }
                aCopy.put("adopted", true);
                fCopy.put("advice", aCopy);
                fCopy.put("name_was", fCopy.get("name"));
                fCopy.put("name", aCopy.get("proposed"));
                fields.set(i, fCopy);
                found = true;
            }
        }
        if (!found) {
            throw err(331, 9, "ari_advisor.adopt: no field named '" + derivedName + "'");
        }
        out.put("fields", fields);
        if (out.containsKey("spec") && out.get("spec") instanceof String spec) {
            String newName = "";
            for (Map<String, Object> f : fields) {
                if (f.containsKey("name_was") && derivedName.equals(f.get("name_was"))) {
                    newName = GbPrint.format(f.get("name"));
                }
            }
            Pattern pat = Pattern.compile("(?m)^([ \\t]*field[ ]+)" + derivedName + "([ ]*:)");
            out.put("spec", pat.matcher(spec).replaceAll("$1" + Matcher.quoteReplacement(newName) + "$2"));
        }
        return out;
    }

    private static Map<String, Object> copyProposal(Map<?, ?> proposal) {
        return copyProposal(proposal, 144, 30, "has: first argument must be a record");
    }

    private static Map<String, Object> copyProposal(
            Map<?, ?> proposal, int fieldLine, int fieldCol, String fieldErrMsg) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : proposal.entrySet()) {
            out.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        List<Map<String, Object>> copiedFields = new ArrayList<>();
        Object rawFields = proposal.get("fields");
        if (rawFields instanceof List<?> list) {
            for (Object item : list) {
                copiedFields.add(fieldAsMap(item, fieldLine, fieldCol, fieldErrMsg));
            }
        }
        out.put("fields", copiedFields);
        return out;
    }

    private static Map<String, Object> fieldAsMap(Object item, int line, int col, String errMsg) {
        if (item instanceof AriDiscover.Field f) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", f.name());
            m.put("locator", f.locator());
            m.put("type", f.type());
            m.put("as_type", f.asType());
            m.put("positional", f.positional());
            m.put("cp_start", GbNumber.integer(f.cpStart()));
            m.put("cp_length", GbNumber.integer(f.cpLength()));
            m.put("example", f.example());
            m.put("consistency", f.consistency());
            m.put("why", f.why());
            return m;
        }
        if (!(item instanceof Map<?, ?> raw)) {
            throw runtimeErr(line, col, errMsg);
        }
        Map<String, Object> copy = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : raw.entrySet()) {
            Object val = entry.getValue();
            if ("advice".equals(entry.getKey()) && val instanceof Map<?, ?> adv) {
                Map<String, Object> advCopy = new LinkedHashMap<>();
                for (Map.Entry<?, ?> ae : adv.entrySet()) {
                    advCopy.put(String.valueOf(ae.getKey()), ae.getValue());
                }
                copy.put("advice", advCopy);
            } else {
                copy.put(String.valueOf(entry.getKey()), val);
            }
        }
        return copy;
    }

    private static long toLong(Object v) {
        if (v instanceof GbNumber n) {
            return (long) n.doubleValue();
        }
        if (v instanceof Number n) {
            return n.longValue();
        }
        return 0L;
    }

    private static GbRuntimeException err(int line, int column, String message) {
        return new GbRuntimeException(2000, message, SOURCE, line, column);
    }

    private static GbRuntimeException runtimeErr(int line, int column, String message) {
        return new GbRuntimeException(1003, message, SOURCE, line, column);
    }

    private static String typeName(Object value) {
        if (value == null || value == GbPrint.Missing.NOTHING) {
            return "nothing";
        }
        if (value == GbPrint.Missing.UNKNOWN) {
            return "unknown";
        }
        if (value instanceof GbNumber || value instanceof Number) {
            return "number";
        }
        if (value instanceof Boolean) {
            return "boolean";
        }
        if (value instanceof String) {
            return "string";
        }
        return value.getClass().getSimpleName().toLowerCase();
    }
}
