package org.gbasic.migration.examples.automation_lab;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.stdlib.Fake;
import org.gbasic.migration.stdlib.Frame;
import org.gbasic.migration.stdlib.Insight;

import static org.gbasic.migration.examples.automation_lab.Example02ExplainChange.*;
import static org.gbasic.migration.runtime.GbNumber.integer;
import static org.gbasic.migration.runtime.GbNumber.parse;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.record;

public final class Example09ASeasonalMeasure {
    private static final List<String> CATEGORIES = List.of("Toys", "Electronics", "Apparel", "Grocery", "Home", "Outdoor");
    private static final List<String> PERIODS = List.of("prior_dec", "prior_jan", "dec", "jan");

    private Example09ASeasonalMeasure() {}

    public static void main(String[] args) {
        banner("RUN A", "December -> January.  Nothing is wrong.");
        report(look(false, "dec", "jan", "period_over_period", "siblings"));
        banner("RUN B", "December -> January.  West / Grocery really collapsed 45%.");
        report(look(true, "dec", "jan", "period_over_period", "siblings"));
        banner("RUN C", "January -> January.  The SAME collapsed population.");
        report(look(true, "prior_jan", "jan", "versus_last_year", "siblings"));
        banner("RUN D", "January -> January.  Nothing planted.  The control.");
        report(look(false, "prior_jan", "jan", "versus_last_year", "siblings"));
        banner("RUN E", "Run C again, with null: siblings_permuted.");
        report(look(true, "prior_jan", "jan", "versus_last_year", "siblings_permuted"));
        banner("RUN F", "Run D again, with null: siblings_permuted.");
        report(look(false, "prior_jan", "jan", "versus_last_year", "siblings_permuted"));
        print("");
        print("==================================================================");
        print(" WHAT THIS MEASURED");
        print("==================================================================");
        print("");
        print("  1. SEASONALITY DOES NOT PRODUCE FALSE ALARMS HERE. IT PRODUCES");
        print("     BLINDNESS. Runs A and B agree on every number that matters:");
        print("     the same leader, the same z to two decimals, nothing clearing");
        print("     either time. One of them has a cell that lost 45% of its");
        print("     revenue. That cell's z went from +0.52 to -0.09 -- the");
        print("     collapse made it look MORE ordinary, because the seasonal");
        print("     spread it is judged against is so wide that a real failure");
        print("     lands in the middle of it.");
        print("");
        print("  2. WITHOUT R13 THE HEADLINE IS WORSE THAN THE SILENCE. The net");
        print("     test establishes a 50.1% decline at t = -4.49 and shares were");
        print("     duly reported: a confident attribution of an ordinary January");
        print("     to whichever cell sells the most toys. The signature is in");
        print("     the data and costs nothing to look for -- 22 of 24 cells moved");
        print("     the same way, which is a one-in-thirty-thousand event if a");
        print("     cell is as likely to rise as to fall. A movement common to");
        print("     every cell is not explained by any of them.");
        print("");
        print("  3. THE FIX IS THE COMPARISON, NOT THE NULL. Run C is the same");
        print("     data, the same library and the same threshold, asked January");
        print("     against January: West / Grocery, z -4.91, rank 1, clears.");
        print("     Design §7 had declared `versus_last_year` for two months and");
        print("     `reasoning.comparisons()` returned one value, so the remedy");
        print("     for seasonality could not be spelled. That is fixed here.");
        print("");
        print("  4. AND THE NULL STILL MATTERS, FOR THE OTHER FAULT. Run D plants");
        print("     nothing and Southeast / Home clears anyway at z 3.59 -- the");
        print("     miscalibration already measured for the t threshold, seen");
        print("     live. Runs E and F repeat C and D under siblings_permuted:");
        print("     the false one goes away and the true one survives. That is a");
        print("     confirmation on a population the permuted null was never");
        print("     tuned against.");
    }

    static Map<String, Object> look(boolean plant, String base, String current, String comparison, String nullKind) {
        return Insight.explainChange(build(plant), spec(base, current, REGION_CATEGORY, comparison, nullKind));
    }

    private static void banner(String tag, String what) {
        print("");
        print("==================================================================");
        print(" " + tag + " — " + what);
        print("==================================================================");
    }

    private static void report(Map<String, Object> finding) {
        var observation = section(finding, "observation");
        var search = section(finding, "search");
        var nullModel = section(finding, "null");
        var commonMovement = section(nullModel, "common_movement");
        var strength = section(finding, "strength");
        print("  change              " + rounded(observation.get("change"), 0)
                + "   (" + rounded(percent(observation.get("change_pct")), 1) + "%)");
        print("  net t               " + rounded(nullModel.get("net_t"), 2)
                + "   over " + format(search.get("cells")) + " cells");
        print("  moved together      " + format(commonMovement.get("down")) + " down / "
                + format(commonMovement.get("up")) + " up   sign p " + rounded(commonMovement.get("p"), 5));
        if (Boolean.TRUE.equals(finding.get("shares_reportable"))) {
            print("  shares              REPORTED");
        } else {
            print("  shares              WITHHELD");
            print("    because " + finding.get("shares_withheld_because"));
        }
        print("  threshold           z " + rounded(search.get("width"), 2));
        print("  strength.leader     " + joined(strength.get("leader"), " / ")
                + "   z " + rounded(strength.get("z"), 2));
        print(clears(strength) ? "  strength.clears     YES — beyond ordinary variation" : "  strength.clears     no");

        var contributors = records(finding, "contributors");
        var best = contributors.get(0);
        int fired = 0, rank = 0;
        Object plantedZ = org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
        for (int index = 0; index < contributors.size(); index++) {
            var contributor = contributors.get(index);
            if (absZ(contributor) > absZ(best)) best = contributor;
            if (clears(contributor)) fired++;
            if (path(contributor).equals(List.of("West", "Grocery"))) {
                rank = index + 1;
                plantedZ = contributor.get("z");
            }
        }
        print("  most anomalous      " + joined(best.get("path"), " / ") + "   z " + rounded(best.get("z"), 2));
        print("  cells clearing      " + fired);
        print("  West / Grocery      rank " + rank + " by size, z " + rounded(plantedZ, 2));
    }

    private static double absZ(Map<?, ?> contributor) {
        return Math.abs(((GbNumber) contributor.get("z")).doubleValue());
    }

    static Frame build(boolean plant) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (int ri = 0; ri < REGIONS.size(); ri++) {
            String region = REGIONS.get(ri);
            for (int ci = 0; ci < CATEGORIES.size(); ci++) {
                String category = CATEGORIES.get(ci);
                GbNumber level = integer(900 + ri * 120 + ci * 40);
                for (int pi = 0; pi < PERIODS.size(); pi++) {
                    String period = PERIODS.get(pi);
                    GbNumber growth = period.equals("dec") || period.equals("jan") ? parse("1.03") : integer(1);
                    GbNumber median = multiply(multiply(level, seasonalIndex(category, period)), growth);
                    for (int day = 1; day <= 20; day++) {
                        GbNumber revenue = Fake.lognormal(83, ri * 100000L + ci * 10000L + pi * 100L + day,
                                median, parse("0.35"));
                        if (plant && period.equals("jan") && region.equals("West") && category.equals("Grocery")) {
                            revenue = multiply(revenue, parse("0.55"));
                        }
                        rows.add(record("region", region, "category", category, "period", period, "revenue", revenue));
                    }
                }
            }
        }
        return Frame.fromRows(rows);
    }

    static GbNumber seasonalIndex(String category, String period) {
        boolean december = period.equals("dec") || period.equals("prior_dec");
        return switch (category) {
            case "Toys" -> december ? integer(3) : parse("0.5");
            case "Electronics" -> december ? integer(2) : parse("0.7");
            case "Apparel" -> parse(december ? "1.4" : "0.9");
            case "Grocery" -> december ? parse("1.15") : integer(1);
            case "Home" -> december ? parse("1.1") : integer(1);
            default -> parse(december ? "0.6" : "0.5");
        };
    }
}
