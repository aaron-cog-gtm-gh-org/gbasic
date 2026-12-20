package org.gbasic.migration.examples.automation_lab;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbWarnings;
import org.gbasic.migration.stdlib.Automation;
import org.gbasic.migration.stdlib.Decision;
import org.gbasic.migration.stdlib.Fake;
import org.gbasic.migration.stdlib.Reasoning;
import org.gbasic.migration.stdlib.Stats;

import static org.gbasic.migration.examples.automation_lab.Example07HowMuchEvidence.*;
import static org.gbasic.migration.runtime.GbNumber.Operator.ADD;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.gbasic.migration.runtime.GbValues.record;

public final class Example12WhatWasThisAbout {
    private static final String SOURCE = "examples/automation_lab/12_what_was_this_about.bas";
    private static final String MANAGER = "send a manager";
    private static final String PRICE_CUT = "cut the price";

    private Example12WhatWasThisAbout() {}

    public static void main(String[] args) {
        GbWarnings.inNewRun(Example12WhatWasThisAbout::run);
    }

    private static void run() {
        print(System.err, "note: local function 'concat' has the same name as a built-in; "
                + "unqualified calls in this file use this function at " + SOURCE + ":224:1 [2102]");
        print("A year of automation. Two campaigns, both gated, both measured");
        print("against a holdout, both read back through reasoning.as_evidence --");
        print("so R10 is satisfied and every observation here is controlled.");
        print("");
        print("  send a manager   costs 2000, and truly recovers 0.35");
        print("  cut the price    costs 2000, and truly recovers 0.05");
        print("");
        print("Against a loss of 16835 an action of cost 2000 pays for itself at a");
        print("recovery of 0.119. So the first is worth doing and the second is not,");
        print("and the whole job of a calibration is to say so.");
        print("");
        var manager = managerCampaign(12, 101);
        var priceCut = priceCampaign(12);
        print("=== PART A: each campaign calibrated from its own evidence");
        print("");
        judge(MANAGER, Decision.calibrate(manager));
        judge(PRICE_CUT, Decision.calibrate(priceCut));
        print("  Both right. This is what the library does when it is asked one");
        print("  question at a time.");
        print("");
        print("=== PART B: one pool -- \"how well do our interventions work?\"");
        print("");
        print("  Nothing in the shape of the data objects. Twenty-four controlled");
        print("  outcomes, all revenue, all from gated actions, all measured the");
        print("  same way. A loop that stores every measured action and calibrates");
        print("  from the store produces exactly this.");
        print("");
        var pooled = pool(concat(manager, priceCut));
        judge(MANAGER, pooled);
        judge(PRICE_CUT, pooled);
        print("  THE PRICE CUT IS NOW RECOMMENDED, and it recovers 0.05 against a");
        print("  break-even of 0.119. The estimate is not a compromise between two");
        print("  answers -- it is the answer to a question nobody asked, and it is");
        print("  wrong in opposite directions for the two campaigns that made it.");
        print("");
        print("=== PART C: and more evidence does not help");
        print("");
        print("     n     estimate    95% interval          width");
        for (int k : new int[]{6, 12, 24, 60}) {
            var p = pool(concat(managerCampaign(k, 101), priceCampaign(k)));
            print("  " + pad(text(p.get("n")), 6) + rounded(p.get("estimate"), 3) + "       "
                    + rounded(p.get("low"), 3) + " to " + rounded(p.get("high"), 3) + "     "
                    + rounded(GbNumber.inexact(number(p.get("high")).doubleValue()
                            - number(p.get("low")).doubleValue()), 3));
        }
        print("");
        print("  The interval collapses towards the midpoint of two truths, which is");
        print("  the effect of nothing. THE STANDARD ERROR FALLS WITH THE SIZE OF THE");
        print("  POOL, so the more incommensurable evidence is gathered the more");
        print("  confident the wrong number becomes -- and by n=120 the interval no");
        print("  longer contains either truth at all:");
        print("");
        judge(PRICE_CUT, pool(concat(managerCampaign(60, 101), priceCampaign(60))));
        print("  DECISIVE, from 120 controlled observations, about an intervention");
        print("  that loses money every time it is taken. That is the shape recipe 9");
        print("  taught us to trust -- a narrow interval well clear of the break-even");
        print("  -- and here it is being produced by a defect.");
        print("");
        print("=== PART D: what the evidence can be made to say");
        print("");

        try {
            Decision.calibrate(concat(manager, priceCut));
        } catch (GbRuntimeException error) {
            print("  pooling two interventions:");
            print("    " + caughtError(error).getMessage());
        }
        try {
            Decision.calibrate(concat(manager, campaign(MANAGER, "days_to_pay", 12, dec("0.35"), 303)));
        } catch (GbRuntimeException error) {
            print("");
            print("  pooling two measures:");
            print("    " + caughtError(error).getMessage());
        }
        print("");
        print("  AND THE CONTROL, because a rule that refuses everything is not a");
        print("  rule. The same intervention on the same measure in DIFFERENT PLACES");
        print("  is exactly what a calibration is for, and it still pools:");
        var both = Decision.calibrate(concat(managerCampaign(6, 101), managerCampaign(6, 999)));
        print("    " + text(both.get("n")) + " outcomes from two regions, estimate "
                + rounded(both.get("estimate"), 3) + ", about " + field(both, "about", "intervention")
                + " on " + field(both, "about", "measure"));
        print("");
        print("  WHAT MADE THE REFUSAL POSSIBLE WAS NOT A NEW MEASUREMENT. It was");
        print("  the chain: a Decision now names the Finding it came from, an Action");
        print("  carries the Decision and the policy that permitted it, and evidence");
        print("  read back off an Action can therefore say what it was about. §9");
        print("  had asked for that from the start and called it \"not a logging");
        print("  feature\" -- this is what it was for.");
    }

    private static List<Map<String, Object>> managerCampaign(int n, long seed) {
        return campaign(MANAGER, "revenue", n, dec("0.35"), seed);
    }

    private static List<Map<String, Object>> priceCampaign(int n) {
        return campaign(PRICE_CUT, "revenue", n, dec("0.05"), 202);
    }

    static List<Map<String, Object>> campaign(String intervention, String measure, int n, GbNumber effect, long seed) {
        var decision = campaignDecision(intervention, measure, campaignFinding("Northeast/Outdoor", measure), "recipe 11");
        var rehearsal = rehearsal(n);
        var context = record("objectives", List.of(objective(measure)), "thresholds", record(),
                "authority", record("spend_limit", num(5000), "min_rehearsal_periods", num(12)));
        List<Map<String, Object>> evidence = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            var action = Automation.execute(decision, context, rehearsal, ignored -> record("ok", true));
            var holdout = arithmetic(ADD, dec("0.30"), num(Fake.between(seed, i * 2L, 0, 20)).divide(num(100)),
                    SOURCE, 139, 20);
            var treated = arithmetic(ADD, arithmetic(ADD, holdout, effect, SOURCE, 140, 23),
                    num(Fake.between(seed + 1, i, 0, 40) - 20).divide(num(100)), SOURCE, 140, 37);
            evidence.add(Reasoning.asEvidence(Automation.observe(action, record(
                    "value", treated, "holdout", holdout, "at", outcomeDate(i)))));
        }
        return evidence;
    }

    private static Map<String, Object> pool(List<Map<String, Object>> evidence) {
        double[] effects = new double[evidence.size()];
        double sum = 0;
        for (int i = 0; i < effects.length; i++) {
            effects[i] = number(evidence.get(i).get("effect")).doubleValue();
            sum += effects[i];
        }
        int n = effects.length;
        double mean = sum / n;
        double squared = 0;
        for (double effect : effects) {
            double d = effect - mean;
            squared += d * d;
        }
        double se = Math.sqrt(squared / (n - 1)) / Math.sqrt(n);
        double critical = number(Stats.tQuantile(dec("0.975"), num(n - 1))).doubleValue();
        return record("n", num(n), "estimate", GbNumber.inexact(mean), "low", GbNumber.inexact(mean - critical * se),
                "high", GbNumber.inexact(mean + critical * se), "level", dec("0.95"));
    }

    private static void judge(String intervention, Map<String, Object> calibration) {
        var result = evaluateCalibration(intervention, "Northeast/Outdoor", calibration);
        print("  " + pad(intervention, 18) + "estimate " + rounded(calibration.get("estimate"), 3)
                + "   interval " + rounded(calibration.get("low"), 3) + " to " + rounded(calibration.get("high"), 3));
        String recommendation = text(result.get("recommendation"));
        String verdict = recommendation.equals("do nothing") ? "DO NOT ACT" : "ACT";
        print("  " + pad("", 18) + "recommendation " + pad(recommendation, 16)
                + verdict + "   assurance " + rounded(result.get("assurance"), 2));
        print("");
    }

    static List<Map<String, Object>> concat(List<Map<String, Object>> a, List<Map<String, Object>> b) {
        var out = new ArrayList<>(a);
        out.addAll(b);
        return out;
    }
}
