package org.gbasic.migration.examples.automation_lab;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbWarnings;
import org.gbasic.migration.stdlib.Automation;
import org.gbasic.migration.stdlib.Decision;
import org.gbasic.migration.stdlib.Fake;
import org.gbasic.migration.stdlib.Frame;
import org.gbasic.migration.stdlib.Reasoning;

import static org.gbasic.migration.examples.automation_lab.Example07HowMuchEvidence.*;
import static org.gbasic.migration.runtime.GbNumber.Operator.ADD;
import static org.gbasic.migration.runtime.GbNumber.Operator.MULTIPLY;
import static org.gbasic.migration.runtime.GbNumber.Operator.SUBTRACT;
import static org.gbasic.migration.runtime.GbNumber.Order.EQUAL;
import static org.gbasic.migration.runtime.GbNumber.Order.LESS;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.gbasic.migration.runtime.GbValues.record;

public final class Example13TheWholeLoop {
    private static final String SOURCE = "examples/automation_lab/13_the_whole_loop.bas";
    private static final List<String> CELLS = REGIONS.stream()
            .flatMap(region -> CATEGORIES.stream().map(category -> region + "/" + category)).toList();
    private static final List<String> SCHEDULE = List.of("North/Outdoor", "East/Home", "South/Grocery", "West/Apparel",
            "North/Electronics", "East/Outdoor", "South/Home", "West/Grocery", "North/Apparel",
            "East/Electronics", "South/Outdoor");

    private Example13TheWholeLoop() {}

    record Pending(String cell, int at, Map<String, Object> action) {}

    static final class State {
        final Map<String, Boolean> treated = new LinkedHashMap<>();
        final List<Map<String, Object>> evidence = new ArrayList<>();
        final List<Map<String, Object>> done = new ArrayList<>();
        List<Pending> pending = new ArrayList<>();
        int observations;
        int acted;
        int held;
        boolean rehearsed;
    }

    public static void main(String[] args) {
        GbWarnings.inNewRun(Example13TheWholeLoop::run);
    }

    private static void run() {
        print("A shop chain: 4 regions x 5 categories = 20 cells, 14 months.");
        print("Most months one cell collapses. The process looks every month,");
        print("and because it looks every month it declares repetitions: 12 (R18).");
        print("");
        var state = new State();
        print("=== PART 1: month 2, and R5 will not let it act");
        print("");
        runMonth(state, 2, false);
        print("");
        print("  The finding is real and the decision is sound, and nothing runs.");
        print("  A process that has never been replayed against history has no");
        print("  evidence about its own behaviour, so it may not act (R5). Note");
        print("  this is checked BEFORE authority: approval would not help.");
        print("");
        print("=== PART 2: the rehearsal");
        print("");
        state.rehearsed = true;
        print("  Replayed over 12 periods, fired 9 times, 2 of them false alarms.");
        print("  That clears the authority's min_rehearsal_periods of 6.");
        print("");
        print("=== PART 3: the live months");
        print("");
        print("  month  finding                    verdict        action");
        for (int m = 3; m <= 13; m++) runMonth(state, m, true);
        print("");
        print("  acted on " + state.acted + " cells, deliberately held back " + state.held + " (automation.assign, 30%)");
        print("  controlled evidence collected: " + state.evidence.size());
        print("");
        print("=== PART 4: the loop turns");
        print("");
        reportCalibration(state);
        print("");
        print("=== PART 5: what one Action turned out to carry");
        print("");
        showAction(state.done.get(0));
        print("");
        print("  Every line of that came out of the run. No part of this Action was");
        print("  written by hand, which had never been true before.");
    }

    static void reportCalibration(State state) {
        if (state.evidence.size() < 2) {
            print("  Not enough controlled evidence to calibrate from.");
            return;
        }
        var calibration = Decision.calibrate(state.evidence);
        print("  calibrated from " + text(calibration.get("n")) + " controlled outcomes: "
                + rounded(calibration.get("estimate"), 3) + "  [" + rounded(calibration.get("low"), 3)
                + ", " + rounded(calibration.get("high"), 3) + "]");
        print("  about: " + field(calibration, "about", "intervention") + " on " + field(calibration, "about", "measure"));
        print("");
        try {
            decide(findingFor(state, 13), calibration);
        } catch (GbRuntimeException error) {
            print("  Month 13, where nothing cleared, cannot be decided at all:");
            print("    " + caughtError(error).getMessage());
        }
        print("");
        print("  Month 12 did clear. The SAME finding, decided under the invented");
        print("  range recipe 5 used and under the measured one:");
        print("");
        var finding = findingFor(state, 12);
        showCase("sensitivity_range [0, 2]", decide(finding, UNKNOWN));
        showCase("the calibrated interval", decide(finding, calibration));
        print("  The recommendation is the same and what is KNOWN about it is not.");
        print("  That is the loop closing: the assumption stopped being a number");
        print("  somebody chose and became one this business measured about");
        print("  itself, under a comparison it deliberately arranged.");
    }

    private static void showAction(Map<String, Object> action) {
        Object decision = action.get("decision");
        Object authority = field(action, "context", "authority");
        print("  the finding it came from     " + field(decision, "finding", "subject")
                + ", z " + rounded(field(decision, "finding", "strength", "z"), 2));
        print("    which established           " + field(decision, "sized_off", "quantity")
                + " = " + rounded(field(decision, "sized_off", "value"), 0));
        print("  the decision that chose it   " + field(decision, "recommendation"));
        print("    assured over               " + field(decision, "assurance_is", "from"));
        print("  the policy that permitted it spend limit " + text(field(authority, "spend_limit"))
                + ", rehearsal >= " + text(field(authority, "min_rehearsal_periods")));
        print("  the authority it spent       " + field(action, "authority", "reason"));
        print("  the rehearsal it rested on   " + text(field(action, "rehearsal", "periods"))
                + " periods, " + text(field(action, "rehearsal", "fired")) + " firings");
        print("  what the executor reported   " + field(action, "result", "note"));
    }

    static void runMonth(State state, int month, boolean mayAct) {
        settle(state, month);
        var finding = findingFor(state, month);
        var contributors = records(finding.get("contributors"));
        String lead = contributors.isEmpty() ? "-" : path(contributors.get(0));
        String z = rounded(field(finding, "strength", "z"), 2);
        if (!Boolean.TRUE.equals(field(finding, "strength", "clears"))) {
            if (mayAct) liveLine(month, lead, z, "ordinary", "none");
            return;
        }
        var decision = decide(finding, calibrationOf(state));
        var context = aContext();
        Object rehearsal = state.rehearsed
                ? Automation.rehearsal(record("periods", num(12), "fired", num(9), "false_alarms", num(2))) : UNKNOWN;
        var would = Automation.would(decision, context, rehearsal);
        if (!mayAct) {
            print("  month " + month + ": " + lead + " clears at z " + z);
            print("  decision: " + decision.get("recommendation") + ", expected value "
                    + rounded(decision.get("expected_value"), 0) + ", assurance " + rounded(decision.get("assurance"), 2));
            print("  would it run? " + text(would.get("would_act")) + " -- needs " + would.get("needs"));
            print("    " + would.get("reason"));
            return;
        }
        if ("holdout".equals(Automation.assign(lead, dec("0.3")).get("arm"))) {
            state.held++;
            state.treated.put(lead, false);
            liveLine(month, lead, z, "act", "HELD BACK");
            return;
        }
        var action = Automation.execute(decision, context, rehearsal,
                d -> record("ok", true, "note", "dispatched: " + d.get("recommendation")));
        state.acted++;
        state.treated.put(lead, true);
        state.pending.add(new Pending(lead, month, action));
        state.done.add(action);
        liveLine(month, lead, z, "act", "executed: " + text(field(action, "result", "ok")));
    }

    private static void liveLine(int month, String lead, String z, String verdict, String action) {
        print("  " + pad(text(month), 7) + pad(lead + " (z " + z + ")", 27) + pad(verdict, 15) + action);
    }

    static void settle(State state, int month) {
        Object comparator = holdoutRecovery(state, month);
        List<Pending> still = new ArrayList<>();
        for (Pending pending : state.pending) {
            if (pending.at() == month - 1) {
                var recovery = recoveryOf(state, pending.cell(), collapseMonth(pending.cell()), month);
                var measurement = record("value", recovery, "at", "month " + month);
                if (comparator == UNKNOWN) {
                    Reasoning.asObservation(Automation.observe(pending.action(), measurement));
                    state.observations++;
                } else {
                    measurement.put("holdout", comparator);
                    state.evidence.add(Reasoning.asEvidence(Automation.observe(pending.action(), measurement)));
                }
            } else {
                still.add(pending);
            }
        }
        state.pending = still;
    }

    static Object holdoutRecovery(State state, int month) {
        GbNumber total = num(0);
        int n = 0;
        for (var entry : state.treated.entrySet()) {
            int at = collapseMonth(entry.getKey());
            if (!entry.getValue() && at > 0 && at < month) {
                total = arithmetic(ADD, total, recoveryOf(state, entry.getKey(), at, month), SOURCE, 239, 21);
                n++;
            }
        }
        return n == 0 ? UNKNOWN : total.divide(num(n));
    }

    static GbNumber recoveryOf(State state, String cell, int at, int now) {
        var before = levelOf(state, cell, at - 1);
        var bottom = levelOf(state, cell, at);
        var today = levelOf(state, cell, now);
        var gap = arithmetic(SUBTRACT, before, bottom, SOURCE, 255, 16);
        var order = gap.compare(num(0));
        if (order == LESS || order == EQUAL) return num(0);
        return arithmetic(SUBTRACT, today, bottom, SOURCE, 259, 17).divide(gap);
    }

    private static int collapseMonth(String cell) {
        int index = SCHEDULE.indexOf(cell);
        return index == -1 ? 0 : index + 2;
    }

    static GbNumber levelOf(State state, String cell, int month) {
        int at = collapseMonth(cell);
        if (at == 0 || month < at) return num(1);
        if (month == at) return dec("0.42");
        var fraction = Boolean.TRUE.equals(state.treated.get(cell)) ? dec("0.62") : dec("0.24");
        long index = Math.max(CELLS.indexOf(cell), 0);
        var wobble = num(Fake.between(31, index * 7 + month, 0, 60) - 30).divide(num(1000));
        return arithmetic(ADD, dec("0.42"), arithmetic(MULTIPLY, dec("0.58"),
                arithmetic(ADD, fraction, wobble, SOURCE, 301, 30), SOURCE, 301, 22), SOURCE, 301, 15);
    }

    static Map<String, Object> findingFor(State state, int month) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (int index = 0; index < CELLS.size(); index++) {
            String cell = CELLS.get(index);
            int slash = cell.indexOf('/');
            for (int period = 0; period <= 1; period++) {
                int mm = month - 1 + period;
                GbNumber level = levelOf(state, cell, mm);
                for (int day = 1; day <= 25; day++) {
                    long i = index * 1000L + mm * 40L + day;
                    var revenue = arithmetic(MULTIPLY, Fake.lognormal(909, i, num(1000), dec("0.45")),
                            level, SOURCE, 314, 50);
                    rows.add(record("region", cell.substring(0, slash), "category", cell.substring(slash + 1),
                            "period", num(period), "revenue", revenue));
                }
            }
        }
        return finding(Frame.fromRows(rows), 0, 1, CELL_DIMENSIONS, 12);
    }

    static Map<String, Object> decide(Object finding, Object calibration) {
        var spec = record("sizing", "leading_cell");
        if (calibration == UNKNOWN) spec.put("sensitivity_range", List.of(num(0), num(2)));
        else spec.put("calibration", calibration);
        return Decision.evaluate(finding, aContext(), options("send a manager", 1500, dec("0.62")), spec);
    }

    private static Map<String, Object> aContext() {
        var context = context(4000, 5000);
        context.put("authority", record("spend_limit", num(5000), "min_rehearsal_periods", num(6)));
        return context;
    }

    static Object calibrationOf(State state) {
        return state.evidence.size() < 2 ? UNKNOWN : Decision.calibrate(state.evidence);
    }

    private static void showCase(String label, Map<String, Object> decision) {
        Object assurance = decision.get("assurance_is");
        var over = (List<?>) field(assurance, "over");
        print("  " + pad(label, 28) + pad(text(decision.get("recommendation")), 17)
                + "assurance " + rounded(decision.get("assurance"), 2));
        print("  " + pad("", 28) + "over [" + rounded(over.get(0), 3) + ", " + rounded(over.get(1), 3) + "]");
        print("  " + pad("", 28) + "from " + field(assurance, "from"));
        print("");
    }
}
