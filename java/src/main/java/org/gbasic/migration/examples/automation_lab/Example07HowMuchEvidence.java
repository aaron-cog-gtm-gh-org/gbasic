package org.gbasic.migration.examples.automation_lab;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbWarnings;
import org.gbasic.migration.stdlib.Automation;
import org.gbasic.migration.stdlib.Decision;
import org.gbasic.migration.stdlib.Fake;
import org.gbasic.migration.stdlib.Frame;
import org.gbasic.migration.stdlib.Insight;
import org.gbasic.migration.stdlib.Reasoning;

import static org.gbasic.migration.runtime.GbNumber.Operator.ADD;
import static org.gbasic.migration.runtime.GbNumber.Order.EQUAL;
import static org.gbasic.migration.runtime.GbNumber.Order.GREATER;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.gbasic.migration.runtime.GbValues.record;

public final class Example07HowMuchEvidence {
    static final List<String> REGIONS = List.of("North", "South", "East", "West");
    static final List<String> CATEGORIES = List.of("Outdoor", "Apparel", "Home", "Grocery", "Electronics");
    static final List<String> CELL_DIMENSIONS = List.of("region", "category");
    static final List<String> STORE_DIMENSIONS = List.of("region", "store", "category");
    private static final String SOURCE = "examples/automation_lab/07_how_much_evidence.bas";

    private Example07HowMuchEvidence() {}

    public static void main(String[] args) {
        GbWarnings.inNewRun(Example07HowMuchEvidence::run);
    }

    private static void run() {
        print("Sending a manager costs 2000 against a loss of 16835, so the action");
        print("pays for itself at a recovery of 0.119. That is the BREAK-EVEN, and");
        print("the whole question is whether the evidence can put the truth on one");
        print("side of it.");
        print("");
        print("=== CASE A: the true incremental effect is 0.35, well clear of it");
        print("");
        for (int n : new int[]{2, 5, 12}) weighWith(n, dec("0.35"));
        print("=== CASE B: the true incremental effect is 0.15, just above it");
        print("");
        for (int n : new int[]{2, 5, 12, 30}) weighWith(n, dec("0.15"));
        print("");
        print("  ENOUGH EVIDENCE IS NOT A NUMBER OF OBSERVATIONS. In case A even TWO");
        print("  observations settle it, because the truth is nowhere near the");
        print("  break-even. In case B thirty do not, because it sits a hair above.");
        print("  Sufficiency is a fact about the DISTANCE from the decision boundary,");
        print("  not about the sample size, and any rule of thumb -- \"at least");
        print("  thirty\" -- is wrong in both directions at once.");
        print("");
        print("  AND NOTE CASE B AT n=5. It reports DECISIVE and case B at n=12 does");
        print("  not. That is not a bug and it is not progress reversing: it is what");
        print("  happens when you re-ask a marginal question as evidence arrives.");
        print("  An interval that straddles a boundary will sometimes clear it by");
        print("  chance, and a system that acts the first time it does is choosing");
        print("  the moment the noise flattered it.");
        print("");
        print("  THE WAY OUT OF AN UNDECIDABLE DECISION IS NOT MORE DATA. In case B");
        print("  the decision is marginal because the action costs nearly what it");
        print("  recovers. A cheaper action moves the break-even and settles the");
        print("  question that no amount of measurement was going to settle.");
    }

    private static void weighWith(int n, GbNumber effect) {
        var calibration = Decision.calibrate(evidenceFor(n, effect));
        var decision = evaluateCalibration("send a manager", "revenue", calibration);
        print("  n = " + pad(text(n), 4) + "estimate " + rounded(calibration.get("estimate"), 3)
                + "   95% interval " + rounded(calibration.get("low"), 3) + " to " + rounded(calibration.get("high"), 3));
        print("         recommendation " + pad(text(decision.get("recommendation")), 16)
                + "assurance " + rounded(decision.get("assurance"), 2));
        var order = number(decision.get("assurance")).compare(num(1));
        if (order == EQUAL || order == GREATER) {
            print("         DECISIVE: the recommendation holds across the whole");
            print("         interval the evidence supports.");
        } else {
            print("         NOT DECISIVE: inside the interval the evidence supports,");
            print("         the recommendation changes. More evidence, or a human.");
            for (var sensitivity : records(decision.get("sensitivities"))) {
                print("           flips at scale " + rounded(sensitivity.get("at"), 2)
                        + ": " + sensitivity.get("from") + " -> " + sensitivity.get("to"));
            }
        }
        print("");
    }

    static List<Map<String, Object>> evidenceFor(int n, GbNumber effect) {
        var decision = campaignDecision("send a manager", "revenue",
                record("subject", "Northeast/Outdoor", "measure", "revenue"), "recipe 5");
        var rehearsal = rehearsal(n);
        var context = record("authority", record("spend_limit", num(5000), "min_rehearsal_periods", num(12)));
        List<Map<String, Object>> evidence = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            var action = Automation.execute(decision, context, rehearsal, ignored -> record("ok", true));
            var holdout = arithmetic(ADD, dec("0.30"), num(Fake.between(555, i * 2L, 0, 20)).divide(num(100)),
                    SOURCE, 108, 20);
            var treated = arithmetic(ADD, arithmetic(ADD, holdout, effect, SOURCE, 109, 23),
                    num(Fake.between(777, i * 3L, 0, 40) - 20).divide(num(100)), SOURCE, 109, 37);
            evidence.add(Reasoning.asEvidence(Automation.observe(action, record(
                    "value", treated, "holdout", holdout, "at", outcomeDate(i)))));
        }
        return evidence;
    }

    static String outcomeDate(int period) {
        return "2026-0" + (1 + period % 9) + "-01";
    }

    static Map<String, Object> rehearsal(int n) {
        return Automation.rehearsal(record("periods", num(60), "fired", num(n), "false_alarms", num(0)));
    }

    static Map<String, Object> campaignDecision(String intervention, String measure, Object finding, String method) {
        return Reasoning.decision(record("objective", objective(measure), "alternatives", List.of(),
                "recommendation", intervention, "expected_value", num(500), "authority_required", false,
                "sized_off", record("quantity", "leading_cell", "established", true, "value", num(-16835)),
                "finding", finding, "provenance", provenance(method, 1)));
    }

    static Map<String, Object> evaluateCalibration(String intervention, String subject, Map<String, Object> calibration) {
        return Decision.evaluate(campaignFinding(subject, "revenue"), context(5000, 5000),
                options(intervention, 2000, calibration.get("estimate")),
                record("sizing", "leading_cell", "calibration", calibration));
    }

    static Map<String, Object> campaignFinding(String subject, String measure) {
        var path = List.of("Northeast", "Northeast-2", "Outdoor");
        return Reasoning.finding(record("subject", subject, "measure", measure,
                "observation", record("baseline", num(2040764), "current", num(2003269), "change", num(-37495),
                        "change_pct", dec("-0.018")),
                "search", record("dimensions", STORE_DIMENSIONS, "cells", num(60), "width", dec("3.53"),
                        "alpha", dec("0.05"), "correction", "bonferroni"),
                "null", record("kind", "siblings", "mean", num(-625), "sd", num(4703), "threshold", dec("3.53"),
                        "standardized", "leave_one_out", "df", num(58)),
                "strength", record("z", dec("-3.9"), "clears", true, "leader", path),
                "contributors", List.of(record("path", path, "change", num(-16835), "share", UNKNOWN,
                        "z", dec("-3.9"), "clears", true)),
                "shares_reportable", false, "shares_withheld_because", "the net change is not distinguishable from zero",
                "provenance", provenance("recipe 1", 3600)));
    }

    static Map<String, Object> finding(Frame frame, int baseline, int current, List<String> dimensions, int repetitions) {
        var spec = record("measure", "revenue", "period", "period", "baseline", num(baseline),
                "current", num(current), "dimensions", dimensions, "comparison", "period_over_period", "null", "siblings");
        if (repetitions != 1) spec.put("repetitions", num(repetitions));
        return Insight.explainChange(frame, spec);
    }

    static Map<String, Object> context(int threshold, int spendLimit) {
        return record("objectives", List.of(objective("revenue")), "thresholds", record("revenue", num(threshold)),
                "authority", record("spend_limit", num(spendLimit)));
    }

    static Map<String, Object> objective(String measure) {
        return record("measure", measure, "direction", "maximize");
    }

    static List<Map<String, Object>> options(String intervention, int cost, Object recovers) {
        return List.of(record("name", "do nothing", "cost", num(0), "benefit", num(0)),
                record("name", intervention, "cost", num(cost), "recovers", recovers));
    }

    static Map<String, Object> provenance(String method, int rows) {
        return record("method", method, "rows", num(rows), "parameters", record(), "assumptions", List.of());
    }

    static GbError caughtError(GbRuntimeException error) {
        String source = error.code() == 2000 ? "explicit error" : error.source();
        return new GbError(error.getMessage(), error.code(), source, error.line(), error.column());
    }

    static GbNumber arithmetic(GbNumber.Operator operator, GbNumber left, GbNumber right,
                               String source, int line, int column) {
        return left.calculate(operator, right,
                code -> GbWarnings.exactnessOverflow(source, line, column, code, operator, left, right));
    }

    static GbNumber number(Object value) {
        return (GbNumber) value;
    }

    static GbNumber dec(String value) {
        return GbNumber.parse(value);
    }

    static Object field(Object value, String... keys) {
        for (String key : keys) {
            value = value instanceof Map<?, ?> map && map.containsKey(key) ? map.get(key) : UNKNOWN;
        }
        return value;
    }

    static boolean flag(Map<String, Object> value, String key) {
        return Boolean.TRUE.equals(value.get(key));
    }

    @SuppressWarnings("unchecked")
    static List<Map<String, Object>> records(Object value) {
        return (List<Map<String, Object>>) value;
    }

    static String path(Map<String, Object> contributor) {
        return String.join("/", ((List<?>) contributor.get("path")).stream().map(Example07HowMuchEvidence::text).toList());
    }

    static String rounded(Object value, int places) {
        return value == UNKNOWN ? "unknown" : text(number(value).round(places));
    }

    static String text(Object value) {
        return GbPrint.format(value);
    }

    static String pad(String value, int width) {
        return value + " ".repeat(Math.max(0, width - value.length()));
    }
}
