package org.gbasic.migration.examples.automation_lab;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.stdlib.Fake;
import org.gbasic.migration.stdlib.Frame;
import org.gbasic.migration.stdlib.Insight;
import org.gbasic.migration.stdlib.Reasoning;

import static org.gbasic.migration.examples.automation_lab.Example02ExplainChange.*;
import static org.gbasic.migration.runtime.GbNumber.integer;
import static org.gbasic.migration.runtime.GbNumber.parse;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.record;

public final class Example06WhyMightItBe {
    private Example06WhyMightItBe() {}

    public static void main(String[] args) {
        var finding = investigate();
        print("THE FINDING");
        print("  leading cell   " + joined(section(finding, "strength").get("leader"), " -> "));
        print("  cells that cleared their threshold: " + records(finding, "contributors").stream()
                .filter(Example02ExplainChange::clears).count());
        print("");
        var weighed = weigh(finding);
        var hypotheses = records(weighed, "hypotheses");
        print("WEIGHED AGAINST THE PATTERN");
        print("  hypothesis                                       predicts hit over agree");
        for (var h : hypotheses) {
            print("  " + pad(left(h.get("name"), 46), 48) + pad(format(h.get("predicted")), 9)
                    + pad(format(h.get("hit")), 4) + pad(format(h.get("over_predicted")), 5)
                    + rounded(h.get("agreement"), 2));
        }
        print("");
        print("  " + weighed.get("agreement_is"));
        print("");
        print("  Note what ranks and why. The narrowest hypothesis consistent with");
        print("  the data wins, because a hypothesis that predicts fifteen cells and");
        print("  explains one has OVER-PREDICTED fourteen. Parsimony is not imposed");
        print("  here; it falls out of comparing predicted cells with affected ones.");
        print("");
        print("WHAT THIS DATA CANNOT DECIDE");
        for (var tie : records(weighed, "indistinguishable")) {
            print("  '" + left(tie.get("a"), 44) + "'");
            print("  '" + left(tie.get("b"), 44) + "'");
            print("  predict exactly the same cells. Ranking them would invent a");
            print("  preference the evidence does not support.");
        }
        print("");
        print("  leader                " + left(weighed.get("leader"), 50));
        print("  separable from rivals " + format(weighed.get("leader_is_separable")));
        print("");
        print("  NEXT TEST");
        print("    " + weighed.get("next_test"));
        print("");
        print("  That is the output. Not a cause -- a question, and the observation");
        print("  that would answer it. Every hypothesis above still says");
        print("  explains: " + format(hypotheses.get(0).get("explains")) + ".");
    }

    static Map<String, Object> weigh(Map<String, Object> finding) {
        return Insight.weigh(finding, List.of(
                hypothesis("supply constraint across store Northeast-2", record("store", "Northeast-2"),
                        "inventory availability in that store's OTHER categories"),
                hypothesis("an Outdoor category problem everywhere", record("category", "Outdoor"),
                        "Outdoor performance in the other eleven stores"),
                hypothesis("a Northeast regional demand shock", record("region", "Northeast"),
                        "the other two Northeast stores"),
                hypothesis("a stock-out of Outdoor goods at Northeast-2", record("store", "Northeast-2", "category", "Outdoor"),
                        "on-hand inventory for that line at that store"),
                hypothesis("a competitor opened near Northeast-2 selling outdoor goods", record("store", "Northeast-2", "category", "Outdoor"),
                        "footfall and competitor pricing near that store")));
    }

    private static Map<String, Object> hypothesis(String name, Map<String, Object> predicts, String discriminator) {
        return Reasoning.hypothesis(record("name", name, "predicts", predicts, "discriminator", discriminator));
    }

    static Map<String, Object> investigate() {
        List<Map<String, Object>> rows = new ArrayList<>();
        long cell = 0;
        for (String region : REGIONS) {
            for (int s = 1; s <= 3; s++) {
                String store = region + "-" + s;
                for (String category : STORE_CATEGORIES) {
                    for (int day = 1; day <= 60; day++) {
                        for (int period = 0; period <= 1; period++) {
                            GbNumber revenue = Fake.lognormal(4242, period * 100000 + cell * 100 + day, 1000, parse("0.5"));
                            if (period == 1 && store.equals("Northeast-2") && category.equals("Outdoor")) {
                                revenue = multiply(revenue, parse("0.4"));
                            }
                            rows.add(record("region", region, "store", store, "category", category,
                                    "period", integer(period), "revenue", revenue));
                        }
                    }
                    cell++;
                }
            }
        }
        return Insight.explainChange(Frame.fromRows(rows),
                spec(integer(0), integer(1), STORE_DIMENSIONS, "period_over_period", "siblings"));
    }

    private static String left(Object value, int width) {
        String text = (String) value;
        return text.substring(0, Math.min(width, text.length()));
    }
}
