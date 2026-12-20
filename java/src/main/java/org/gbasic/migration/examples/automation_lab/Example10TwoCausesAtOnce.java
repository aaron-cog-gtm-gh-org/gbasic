package org.gbasic.migration.examples.automation_lab;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.stdlib.Fake;
import org.gbasic.migration.stdlib.Frame;
import org.gbasic.migration.stdlib.Insight;

import static org.gbasic.migration.examples.automation_lab.Example02ExplainChange.*;
import static org.gbasic.migration.runtime.GbNumber.integer;
import static org.gbasic.migration.runtime.GbNumber.parse;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.record;

public final class Example10TwoCausesAtOnce {
    private static final List<String> CATEGORIES = List.of("Outdoor", "Apparel", "Home", "Grocery", "Electronics", "Toys");
    private static final List<String> SPARE = List.of("Southeast/Apparel", "Midwest/Home", "West/Grocery",
            "Southeast/Toys", "Midwest/Electronics");

    private Example10TwoCausesAtOnce() {}

    public static void main(String[] args) {
        print(System.err, "note: local function 'compare' has the same name as a built-in; "
                + "unqualified calls in this file use this function at examples/automation_lab/10_two_causes_at_once.bas:141:1 [2102]");
        print("==================================================================");
        print(" PART 1 — the default: one cause is assumed, silently");
        print("==================================================================");
        print("");
        print("  The watched cell is Northeast / Outdoor and it is broken in all");
        print("  four runs, identically. `others` counts how many UNRELATED cells");
        print("  are broken at the same time.");
        print("");
        print("  others  watched change   pop. mean   pop. sd      z   verdict");
        print("  ------  --------------   ---------   -------   ----   -------");
        for (int others : List.of(0, 1, 2, 4)) {
            row(look(others, 1, "siblings", 200), others);
        }
        print("");
        print("  The watched cell never changed. The population around it did, and");
        print("  that is enough to take it from a finding to nothing at all.");
        print("");
        print("==================================================================");
        print(" PART 2 — allowing for more than one");
        print("==================================================================");
        print("");
        print("  `max_causes` excludes the other candidates from the REFERENCE. It");
        print("  does not bless them as findings; it declines to let them define");
        print("  what ordinary looks like. The permuted null is required, because");
        print("  trimming changes the statistic and the t formula is a formula for");
        print("  the untrimmed one.");
        print("");
        print("  others  max_causes   watched z   threshold   verdict");
        print("  ------  ----------   ---------   ---------   -------");
        compare(1, 2);
        compare(2, 3);
        compare(4, 5);
        print("");
        print("  The bar rises with what you allow for. That is the trade and it");
        print("  cannot be avoided: a population that may contain five broken cells");
        print("  is a population in which any one of them is less surprising.");
        print("");
        print("==================================================================");
        print(" PART 3 — the refusal");
        print("==================================================================");
        print("");
        try {
            look(2, 3, "siblings", 200);
        } catch (GbRuntimeException refusal) {
            print("  " + refusal.getMessage());
        }
        print("");
        print("==================================================================");
        print(" WHAT THIS MEASURED");
        print("==================================================================");
        print("");
        print("  1. THE TEST FINDS A PROBLEM ONLY WHILE IT IS NEARLY THE ONLY");
        print("     PROBLEM. Four unrelated cells collapsing beside the watched one");
        print("     halve its z and take it below the bar, without one number in");
        print("     that cell changing. Both terms of the standardisation move at");
        print("     once: the reference mean slides towards the anomaly and the");
        print("     reference spread inflates.");
        print("");
        print("  2. TWO OBVIOUS REPAIRS WERE MEASURED AND BOTH FAILED. Sequential");
        print("     peeling -- test the most extreme, remove it, test the next --");
        print("     does not help, because the FIRST test is the most contaminated");
        print("     and it is the one that decides whether anything is reported.");
        print("     A robust median/MAD scale does not help either: at 24 cells the");
        print("     MAD itself rose 28% between one cause and two, and once its own");
        print("     null threshold is measured honestly (4.18, against the t");
        print("     formula's 3.49) the robust statistic is FURTHER from clearing.");
        print("");
        print("  3. WHAT WORKS IS A DECLARED CHOICE, NOT A BETTER DEFAULT.");
        print("     Excluding the other candidates from the reference restores the");
        print("     statistic to a property of the cell: the trimmed z sits at");
        print("     -5.5 in all three runs, where the default fell from -3.65 to");
        print("     -1.86. But the bar rises with what is allowed for -- 4.35,");
        print("     4.84, 6.46 -- and by five causes in twenty-four cells it has");
        print("     outrun the evidence. That third row is the honest half: this");
        print("     is a trade with a limit, not a repair.");
        print("");
        print("  4. SO THE NUMBER OF THINGS THAT MAY BE WRONG AT ONCE IS THE");
        print("     CALLER'S TO STATE, like the null and the comparison. Its");
        print("     default of 1 is not a new assumption -- it is the one that was");
        print("     always being made, now written down where it can be argued");
        print("     with, and recorded in the Finding as `search.max_causes`.");
    }

    static Map<String, Object> look(int others, long maxCauses, String nullKind, long draws) {
        var options = spec(integer(0), integer(1), REGION_CATEGORY, "period_over_period", nullKind);
        options.put("max_causes", integer(maxCauses));
        options.put("draws", integer(draws));
        return Insight.explainChange(build(others), options);
    }

    static Map<?, ?> watched(Map<?, ?> finding) {
        return records(finding, "contributors").stream()
                .filter(c -> path(c).equals(List.of("Northeast", "Outdoor"))).findFirst().orElse(null);
    }

    private static void row(Map<?, ?> finding, int others) {
        var cell = watched(finding);
        var nullModel = section(finding, "null");
        print("  " + pad(Integer.toString(others), 6) + "  " + pad(rounded(cell.get("change"), 0), 14)
                + "   " + pad(rounded(nullModel.get("mean"), 0), 9)
                + "   " + pad(rounded(nullModel.get("sd"), 0), 7)
                + "   " + pad(rounded(cell.get("z"), 2), 4) + "   " + verdict(cell));
    }

    private static void compare(int others, int maxCauses) {
        var finding = look(others, maxCauses, "siblings_permuted", 200);
        var cell = watched(finding);
        print("  " + pad(Integer.toString(others), 6) + "  " + pad(Integer.toString(maxCauses), 10)
                + "   " + pad(rounded(cell.get("z"), 2), 9)
                + "   " + pad(rounded(section(finding, "search").get("width"), 2), 9)
                + "   " + verdict(cell));
    }

    private static String verdict(Map<?, ?> cell) {
        return clears(cell) ? "FOUND" : "nothing";
    }

    static Frame build(int others) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (int ri = 0; ri < REGIONS.size(); ri++) {
            String region = REGIONS.get(ri);
            for (int ci = 0; ci < CATEGORIES.size(); ci++) {
                String category = CATEGORIES.get(ci);
                String key = region + "/" + category;
                boolean hit = key.equals("Northeast/Outdoor") || SPARE.subList(0, others).contains(key);
                for (int day = 1; day <= 30; day++) {
                    for (int period = 0; period <= 1; period++) {
                        GbNumber revenue = Fake.lognormal(4242, ri * 100000L + ci * 10000L + day * 10L + period,
                                1000, parse("0.5"));
                        if (period == 1 && hit) revenue = multiply(revenue, parse("0.25"));
                        rows.add(record("region", region, "category", category, "period", integer(period), "revenue", revenue));
                    }
                }
            }
        }
        return Frame.fromRows(rows);
    }
}
