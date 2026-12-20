package org.gbasic.migration.examples.automation_lab;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbWarnings;
import org.gbasic.migration.stdlib.Automation;
import org.gbasic.migration.stdlib.Fake;
import org.gbasic.migration.stdlib.Frame;

import static org.gbasic.migration.examples.automation_lab.Example07HowMuchEvidence.*;
import static org.gbasic.migration.runtime.GbNumber.Operator.ADD;
import static org.gbasic.migration.runtime.GbNumber.Operator.MULTIPLY;
import static org.gbasic.migration.runtime.GbNumber.Operator.SUBTRACT;
import static org.gbasic.migration.runtime.GbNumber.Order.LESS;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.gbasic.migration.runtime.GbValues.record;

public final class Example05DidItWork {
    private static final String SOURCE = "examples/automation_lab/05_did_it_work.bas";

    private Example05DidItWork() {}

    private static final class Group {
        private GbNumber fall = num(0);
        private GbNumber bounce = num(0);
        private int count;

        void add(GbNumber change, GbNumber next, int fallLine, int bounceLine) {
            fall = arithmetic(ADD, fall, change, SOURCE, fallLine, 35);
            bounce = arithmetic(ADD, bounce, next, SOURCE, bounceLine, 39);
            count++;
        }

        GbNumber recovery() {
            return bounce.divide(fall).negate();
        }
    }

    public static void main(String[] args) {
        GbWarnings.inNewRun(Example05DidItWork::run);
    }

    private static void run() {
        print("Eighteen months. Each month the process finds the worst cell and");
        print("'intervenes' -- an intervention with a TRUE EFFECT OF ZERO.");
        print("");
        print("Cells are split by automation.assign -- deterministic in the cell's");
        print("own key, so a replay makes the same assignments as the live run.");
        print("");
        Group treated = new Group(), held = new Group();
        for (int month = 2; month <= 18; month++) {
            var worst = worstCell(month);
            String path = path(worst);
            GbNumber bounce = changeOf(month + 1, path);
            boolean treat = "treat".equals(Automation.assign(path, dec("0.5")).get("arm"));
            (treat ? treated : held).add(number(worst.get("change")), bounce, treat ? 35 : 39, treat ? 36 : 40);
        }
        var treatedRecovery = treated.recovery();
        var heldRecovery = held.recovery();
        print("  group     n   mean fall     mean bounce    apparent recovery");
        show("treated", treated, treatedRecovery);
        show("holdout", held, heldRecovery);
        print("");
        print("  WHAT WE LEARNED, measured the obvious way:");
        print("    the intervention recovers " + pct(treatedRecovery) + " of the loss.");
        print("");
        print("  That is the number a learning loop would store, and it is FALSE.");
        print("  The intervention does nothing. What it measures is REGRESSION TO");
        print("  THE MEAN: a cell is picked BECAUSE it was extreme, and extreme");
        print("  observations contain noise, which does not repeat.");
        print("");
        print("  WHAT WE LEARNED, against the holdout:");
        print("    treated recovered  " + pct(treatedRecovery));
        print("    holdout recovered  " + pct(heldRecovery));
        print("    effect of acting   " + pct(arithmetic(SUBTRACT, treatedRecovery, heldRecovery, SOURCE, 70, 62)));
        print("");
        print("  The cells nobody touched recovered just as well. THAT is the");
        print("  measurement, and it needs something the system had no concept of:");
        print("  occasions on which it deliberately did NOT act.");
        print("");
        print("  And note what the honest conclusion is NOT. The difference is");
        print("  small on a handful of observations either way, which is not a");
        print("  measurement of anything -- it is noise, and a holdout this");
        print("  small cannot resolve a small effect either. The defensible");
        print("  statement is that there is no evidence the intervention does");
        print("  anything, which happens to be exactly right: it does nothing.");
        print("");
        print("  Recipe 5 ASSUMED a recovery of 60% and warned that its");
        print("  recommendation was sensitive to it. This is where that number was");
        print("  going to come from, and uncontrolled it would have come back 52%.");
    }

    private static void show(String label, Group group, GbNumber recovery) {
        var n = num(group.count);
        print("  " + label + "   " + pad(text(n), 4) + pad(rounded(group.fall.divide(n), 0), 14)
                + pad(rounded(group.bounce.divide(n), 0), 15) + pct(recovery));
    }

    private static String pct(GbNumber value) {
        return rounded(arithmetic(MULTIPLY, value, num(100), SOURCE, 156, 25), 1) + "%";
    }

    static Map<String, Object> worstCell(int month) {
        var contributors = records(look(month).get("contributors"));
        var worst = contributors.get(0);
        for (var contribution : contributors) {
            if (number(contribution.get("change")).compare(number(worst.get("change"))) == LESS) worst = contribution;
        }
        return worst;
    }

    static GbNumber changeOf(int month, String path) {
        for (var contribution : records(look(month).get("contributors"))) {
            if (path(contribution).equals(path)) return number(contribution.get("change"));
        }
        return num(0);
    }

    private static Map<String, Object> look(int month) {
        return finding(build(month), month - 1, month, STORE_DIMENSIONS, 1);
    }

    static Frame build(int month) {
        List<Map<String, Object>> rows = new ArrayList<>();
        int cell = 0;
        for (String region : REGIONS) {
            for (int s = 1; s <= 3; s++) {
                String store = region + "-" + s;
                for (String category : CATEGORIES.subList(0, 3)) {
                    for (int day = 1; day <= 20; day++) {
                        for (int period = month - 1; period <= month; period++) {
                            rows.add(record("region", region, "store", store, "category", category, "period", num(period),
                                    "revenue", Fake.lognormal(7, period * 100_000L + cell * 100L + day,
                                            num(1000), dec("0.5"))));
                        }
                    }
                    cell++;
                }
            }
        }
        return Frame.fromRows(rows);
    }
}
