package org.gbasic.migration.examples;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbCodec;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.stdlib.AriDiscover;

/**
 * Port of {@code examples/ari_discover_review.bas}.
 */
public final class AriDiscoverReview {
    private static final String SOURCE = "examples/ari_discover_review.bas";

    private AriDiscoverReview() {}

    private static final class CorpusError extends GbError {
        private static final long serialVersionUID = 1L;
        private final int callerLine;

        private CorpusError(GbError error, int callerLine) {
            super(error.getMessage(), error.code(), error.source(), error.line(), error.column());
            this.callerLine = callerLine;
        }
    }

    private static List<Map<String, Object>> loadCorpus(
            Path cwd, String dirpath, String prefix, String suffix, int n, int callerLine) {
        List<Map<String, Object>> out = new ArrayList<>(n);
        for (int i = 1; i <= n; i++) {
            String id = prefix + GbText.mid(String.valueOf(100 + i), 1, 2).replace(" ", "0");
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", id);
            try {
                item.put("text", AriDiscoverInput.read(cwd, dirpath + id + suffix, SOURCE, 20, 5));
            } catch (GbError error) {
                throw new CorpusError(error, callerLine);
            }
            out.add(item);
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    static void report(String label, Map<String, Object> v) {
        GbPrint.print("  " + label);
        List<Map<String, Object>> groups = (List<Map<String, Object>>) v.get("groups");
        GbPrint.print("     grammars        " + groups.size());
        for (Map<String, Object> g : groups) {
            GbPrint.print("       " + padn(GbPrint.format(g.get("n")), 3) + "  " + g.get("grammar"));
        }
        Map<String, Object> one = (Map<String, Object>) v.get("one");
        GbPrint.print("     one spec serves " + GbPrint.format(one.get("served"))
                + " / " + GbPrint.format(one.get("sources")));
        Object splitObj = v.get("split");
        if (splitObj != null && splitObj != GbPrint.Missing.UNKNOWN) {
            Map<String, Object> split = (Map<String, Object>) splitObj;
            GbPrint.print("     split serves    " + GbPrint.format(split.get("served"))
                    + " / " + GbPrint.format(split.get("sources")));
        }
        GbPrint.print("     ANSWER          " + v.get("recommendation"));
        GbPrint.print("     " + v.get("message"));
        GbPrint.print("");
    }

    static String padn(String s, int w) {
        int n = w - GbText.len(s);
        if (n <= 0) {
            return s;
        }
        return GbText.repeat(" ", n) + s;
    }

    public static void main(String[] args) {
        try {
            run(AriDiscoverInput.CWD);
        } catch (CorpusError error) {
            AriDiscoverInput.fail(error, "slurp  " + SOURCE + ":20:5", "load_corpus  " + SOURCE + ":28:9",
                    "main  " + SOURCE + ":" + error.callerLine + ":5");
        } catch (GbError error) {
            AriDiscoverInput.fail(error);
        }
    }

    @SuppressWarnings("unchecked")
    static void run(Path cwd) {
        String dir = "examples/fixtures/ari_discover/";

        List<Map<String, Object>> branches = loadCorpus(cwd, dir, "", "_branch_activity.rpt", 24, 63);
        for (Map<String, Object> branch : branches) {
            branch.put("id", branch.get("id") + "_branch");
        }

        List<Map<String, Object>> tellers = loadCorpus(cwd, dir + "variants/", "t", "_teller_session.rpt", 5, 71);

        GbPrint.print("==========================================================");
        GbPrint.print(" \u00a713  IS THIS ONE REPORT OR SEVERAL?");
        GbPrint.print("==========================================================");
        GbPrint.print("");

        report("24 branch-activity registers, nine drift axes:",
                AriDiscover.variants(branches));

        List<Map<String, Object>> mixed = new ArrayList<>();
        for (int mi = 0; mi < 8; mi++) {
            mixed.add(branches.get(mi));
        }
        mixed.addAll(tellers);
        report("8 of those plus 5 teller session journals:",
                AriDiscover.variants(mixed));

        Map<String, Object> minOpts = new LinkedHashMap<>();
        minOpts.put("minimum_variant_sources", 6);
        report("the same corpus, if a variant needs 6 sources:",
                AriDiscover.variants(mixed, minOpts));

        GbPrint.print("==========================================================");
        GbPrint.print(" \u00a710  WHAT WOULD I CHANGE?");
        GbPrint.print("==========================================================");
        GbPrint.print("");

        List<Map<String, Object>> eight = new ArrayList<>();
        for (int ei = 0; ei < 8; ei++) {
            eight.add(branches.get(ei));
        }

        Map<String, Object> p = AriDiscover.infer(eight);
        List<AriDiscover.Field> pFields = (List<AriDiscover.Field>) p.get("fields");
        List<?> pQuestions = (List<?>) p.get("questions");
        GbPrint.print("proposed specification, " + pFields.size()
                + " detail field(s), " + pQuestions.size() + " open question(s)");
        GbPrint.print("");

        Map<String, Object> d1 = new LinkedHashMap<>();
        d1.put("decision", "rename_field");
        d1.put("field", pFields.get(0).name());
        d1.put("to", "posted_on");
        Map<String, Object> d2 = new LinkedHashMap<>();
        d2.put("decision", "field_type");
        d2.put("field", pFields.get(1).name());
        d2.put("as", "text");
        List<Map<String, Object>> review = List.of(d1, d2);

        String onTheWire = GbCodec.encode(review);
        GbPrint.print("the review, written down (" + GbText.len(onTheWire) + " bytes):");
        GbPrint.print("  " + onTheWire);
        GbPrint.print("");

        Map<String, Object> revised = AriDiscover.refine(eight, p, GbCodec.decode(onTheWire));
        GbPrint.print("the specification it produces:");
        GbPrint.print("");
        for (String ln : GbText.split(String.valueOf(revised.get("spec")), "\n")) {
            GbPrint.print("  " + ln);
        }
        GbPrint.print("");

        try {
            Map<String, Object> badDecision = new LinkedHashMap<>();
            badDecision.put("decision", "rename_field");
            badDecision.put("field", "acct_no");
            badDecision.put("to", "account");
            AriDiscover.refine(eight, p, List.of(badDecision));
        } catch (RuntimeException ex) {
            GbPrint.print("a decision that matches nothing is refused, not ignored:");
            GbPrint.print("  " + ex.getMessage());
        }
        GbPrint.print("");

        GbPrint.print("==========================================================");
        GbPrint.print(" \u00a712  WHY DOES EACH RULE SAY WHAT IT SAYS?");
        GbPrint.print("==========================================================");
        GbPrint.print("");
        GbPrint.print(AriDiscover.explain(p));
        GbPrint.print("");

        GbPrint.print("==========================================================");
        GbPrint.print(" AND THE INVERSE: WHAT DID IT NEVER SEE?");
        GbPrint.print("==========================================================");
        GbPrint.print("");
        GbPrint.print(AriDiscover.explain(AriDiscover.unexplained(eight, String.valueOf(p.get("spec")))));
    }
}
