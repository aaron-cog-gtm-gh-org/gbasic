package org.gbasic.migration.examples.automation_lab;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.stdlib.Automation;
import org.gbasic.migration.stdlib.Decision;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import static org.gbasic.migration.examples.automation_lab.Example07HowMuchEvidence.*;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.gbasic.migration.runtime.GbValues.record;
import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.*;

class Wave301AutomationLabTest {
    private static final String DIR = "examples/automation_lab/";
    private static final String SHOW_WARNING = "warning: local function 'show' shadows 'show' from library 'frame'"
            + " (stdlib/frame.bas:860); unqualified calls use the local, and 'frame.show' reaches the library one at "
            + DIR + "04_should_we_act.bas:141:1 [2102]\n";
    private static final String CONCAT_NOTE = "note: local function 'concat' has the same name as a built-in; "
            + "unqualified calls in this file use this function at " + DIR + "12_what_was_this_about.bas:224:1 [2102]\n";
    private static final String WRONG_INTERVENTION = "decision.calibrate: item 13 is about cut the price and item 1"
            + " about send a manager -- calibrating one intervention from another's outcomes answers a question nobody"
            + " asked, confidently (design R16)";
    private static final String WRONG_MEASURE = "decision.calibrate: item 13 measures days_to_pay and item 1"
            + " measures revenue -- these are not observations of one quantity, and their average is not an estimate"
            + " of anything (design R16)";
    private static final String UNSIZED = "decision.evaluate: sized off the leading_cell, which this finding did not establish"
            + " -- the leading cell does not clear the threshold for a search of 20 cells. Size off something the evidence"
            + " supports, or gather more evidence (design R9)";

    record Example(String source, java.util.function.Consumer<String[]> run, String stderr) {
        @Override public String toString() { return source; }
    }

    static List<Example> examples() {
        return List.of(new Example("04_should_we_act", Example04ShouldWeAct::main, SHOW_WARNING),
                new Example("05_did_it_work", Example05DidItWork::main, ""),
                new Example("07_how_much_evidence", Example07HowMuchEvidence::main, ""),
                new Example("08_what_price", Example08WhatPrice::main, ""),
                new Example("12_what_was_this_about", Example12WhatWasThisAbout::main, CONCAT_NOTE),
                new Example("13_the_whole_loop", Example13TheWholeLoop::main, ""));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("examples")
    void matchesTrackedStdoutAndLocatedStderr(Example example) throws Exception {
        var previous = System.err;
        var bytes = new ByteArrayOutputStream();
        try (var capture = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            assertStdout(DIR + example.source() + ".bas", example.run(), "unused");
        } finally {
            System.setErr(previous);
        }
        assertArrayEquals(example.stderr().getBytes(StandardCharsets.UTF_8), bytes.toByteArray());
    }

    @Test
    void rehearsalPrecedesApprovalAndPreviewDoesNotExecute() {
        // 04_should_we_act.bas:42-72; the golden asserts the same site warns once despite repeated lookups.
        var context = record("authority", record("spend_limit", num(5000), "min_rehearsal_periods", num(12)),
                "approval", record("by", "regional director", "at", "2026-09-02"));
        var decision = Example04ShouldWeAct.aDecision(true);
        assertEquals("  " + "preview" + " ".repeat(35)
                        + "REFUSED  this process has never been replayed against history, so nothing is known"
                        + " about how often it fires or how often it is wrong (design R5)",
                Example04ShouldWeAct.gate("preview", decision, context, UNKNOWN));
        var rehearsal = Automation.rehearsal(record("periods", num(12), "fired", num(1)));
        assertEquals("  " + "preview" + " ".repeat(35) + "acts     approved by regional director",
                Example04ShouldWeAct.gate("preview", decision, context, rehearsal));
    }

    @Test
    void sameCellDayMonthIsIndependentOfWindow() {
        // 05_did_it_work.bas:101-110,128-149.
        var current = Example05DidItWork.build(2).toRows();
        var baseline = Example05DidItWork.build(3).toRows();
        assertEquals(1440, current.size());
        for (int i = 0; i < current.size(); i += 2) {
            var left = current.get(i + 1);
            var right = baseline.get(i);
            assertEquals(left.keySet(), right.keySet());
            for (String key : left.keySet()) assertEquals(text(left.get(key)), text(right.get(key)));
        }
        var absent = Example05DidItWork.changeOf(3, "not/a/cell");
        assertEquals(GbNumber.Kind.INTEGER, absent.kind());
        assertEquals("0", text(absent));
    }

    @Test
    void seedsProduceOrderedControlledEvidence() {
        // 07_how_much_evidence.bas:95-115; the printed numbers come from the native probe.
        var evidence = Example07HowMuchEvidence.evidenceFor(2, dec("0.35"));
        assertEquals(2, evidence.size());
        assertSample(evidence.get(0), "0.4", "0.9", "0.5");
        assertSample(evidence.get(1), "0.32", "0.7799999999999999", "0.4599999999999999");
        assertEquals("2026-09-01", outcomeDate(8));
        assertEquals("2026-01-01", outcomeDate(9));
    }

    private static void assertSample(Map<String, Object> sample, String holdout, String observed, String effect) {
        assertEquals("prior_action", sample.get("kind"));
        assertEquals(true, sample.get("controlled"));
        assertEquals(holdout, text(sample.get("holdout")));
        assertEquals(observed, text(sample.get("observed")));
        assertEquals(effect, text(sample.get("effect")));
        assertEquals(GbNumber.Kind.INEXACT, number(sample.get("effect")).kind());
    }

    @Test
    void priceDomainRetainsExactComparison() {
        // 08_what_price.bas:73-78; native print of each boundary is pinned without rounding.
        assertSame(UNKNOWN, Example08WhatPrice.priceStar(num(-1)));
        assertSame(UNKNOWN, Example08WhatPrice.priceStar(dec("-1e0")));
        assertSame(UNKNOWN, Example08WhatPrice.priceStar(dec("-0.999999999999999999")));
        var justBelow = number(Example08WhatPrice.priceStar(dec("-1.00000000000000001")));
        assertEquals("9.999999999999999e+17", text(justBelow));
        assertEquals(GbNumber.Kind.INEXACT, justBelow.kind());
        var ordinary = number(Example08WhatPrice.priceStar(num(-2)));
        assertEquals("20", text(ordinary));
        assertEquals(GbNumber.Kind.INEXACT, ordinary.kind());
    }

    @Test
    void priceSweepRefusesIntervalDespiteDefinedEstimate() {
        // 08_what_price.bas:38-64.
        var result = Example08WhatPrice.estimate(dec("-1.15"));
        assertEquals(false, result.get("defined"));
        assertSame(UNKNOWN, result.get("recommended"));
        assertEquals("60.700222053018145", text(result.get("point_estimate_would_say")));
        assertEquals("the parameter interval reaches -0.9977, where this model is undefined, so there is no quantity"
                + " to recommend. A point estimate would have answered 60.7 with a straight face", result.get("why"));
    }

    @Test
    void poolingRefusalsPreserveMeasureBeforeIntervention() {
        // 12_what_was_this_about.bas:84-110. All diagnostics are from native caught-error fields.
        assertLocated(assertThrows(GbRuntimeException.class, () -> refusePool("cut the price", "revenue")), 103,
                WRONG_INTERVENTION);
        assertLocated(assertThrows(GbRuntimeException.class, () -> refusePool("send a manager", "days_to_pay")), 96,
                WRONG_MEASURE);
        assertLocated(assertThrows(GbRuntimeException.class, () -> refusePool("cut the price", "days_to_pay")), 96,
                WRONG_MEASURE);
    }

    static void refusePool(String intervention, String measure) {
        var manager = Example12WhatWasThisAbout.campaign("send a manager", "revenue", 12, dec("0.35"), 101);
        var other = Example12WhatWasThisAbout.campaign(intervention, measure, 12, dec("0.35"), 303);
        Decision.calibrate(Example12WhatWasThisAbout.concat(manager, other));
    }

    @Test
    void wholeLoopPreviewHoldoutDispatchAndSettlement() {
        // 13_the_whole_loop.bas:124-247. Test the state mutations as well as the report.
        var state = new Example13TheWholeLoop.State();
        var previous = System.out;
        var bytes = new ByteArrayOutputStream();
        try (var capture = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            Example13TheWholeLoop.runMonth(state, 2, false);
            assertTrue(state.treated.isEmpty());
            assertTrue(state.done.isEmpty());
            assertTrue(state.pending.isEmpty());
            assertEquals(0, state.acted);
            assertSame(UNKNOWN, Example13TheWholeLoop.calibrationOf(state));
            Example13TheWholeLoop.reportCalibration(state);
            state.rehearsed = true;
            Example13TheWholeLoop.runMonth(state, 6, true);
            assertEquals(Map.of("North/Electronics", false), state.treated);
            assertEquals(1, state.held);
            assertTrue(state.done.isEmpty());
            assertSame(UNKNOWN, Example13TheWholeLoop.holdoutRecovery(state, 6));
            Example13TheWholeLoop.runMonth(state, 8, true);
        } finally {
            System.setOut(previous);
        }
        String report = bytes.toString(StandardCharsets.UTF_8);
        assertTrue(report.contains("would it run? false -- needs rehearsal\n"));
        assertTrue(report.contains("  Not enough controlled evidence to calibrate from.\n"));
        assertEquals(1, state.acted);
        assertEquals(true, state.treated.get("South/Home"));
        assertEquals(1, state.done.size());
        var pending = state.pending.get(0);
        assertEquals("South/Home", pending.cell());
        assertEquals(8, pending.at());
        assertEquals("dispatched: send a manager", field(pending.action(), "result", "note"));
        assertEquals("within delegated authority", field(pending.action(), "authority", "reason"));
        Example13TheWholeLoop.settle(state, 8);
        assertEquals(List.of(pending), state.pending);
        Example13TheWholeLoop.settle(state, 9);
        assertTrue(state.pending.isEmpty());
        assertEquals(1, state.evidence.size());
        assertEquals(true, state.evidence.get(0).get("controlled"));

        var uncontrolled = new Example13TheWholeLoop.State();
        uncontrolled.treated.put("South/Home", true);
        uncontrolled.pending.add(pending);
        Example13TheWholeLoop.settle(uncontrolled, 9);
        assertEquals(1, uncontrolled.observations);
        assertTrue(uncontrolled.pending.isEmpty());
        assertTrue(uncontrolled.evidence.isEmpty());
    }

    @Test
    void wholeLoopUsesDeclaredScheduleAndCannotSizeOrdinaryMonth() {
        // 13_the_whole_loop.bas:269-352.
        var state = new Example13TheWholeLoop.State();
        assertEquals("1", text(Example13TheWholeLoop.levelOf(state, "North/Outdoor", 1)));
        assertEquals("0.42", text(Example13TheWholeLoop.levelOf(state, "North/Outdoor", 2)));
        assertEquals(GbNumber.Kind.DECIMAL, Example13TheWholeLoop.levelOf(state, "North/Outdoor", 2).kind());
        assertEquals("0", text(Example13TheWholeLoop.recoveryOf(state, "North/Home", 2, 3)));
        assertLocated(assertThrows(GbRuntimeException.class, () -> ordinaryMonth(state)), 170, UNSIZED);
    }

    static void ordinaryMonth(Example13TheWholeLoop.State state) {
        state.treated.put("North/Electronics", false);
        state.treated.put("East/Outdoor", false);
        state.treated.put("South/Home", true);
        state.treated.put("North/Apparel", true);
        state.treated.put("South/Outdoor", true);
        Example13TheWholeLoop.decide(Example13TheWholeLoop.findingFor(state, 13), UNKNOWN);
    }

    private static void assertLocated(GbRuntimeException error, int line, String message) {
        assertEquals("stdlib/decision.bas", error.source());
        var caught = caughtError(error);
        assertEquals(2000, caught.code());
        assertEquals("explicit error", caught.source());
        assertEquals(line, caught.line());
        assertEquals(17, caught.column());
        assertEquals(message, caught.getMessage());
    }

    public static void main(String[] args) {
        switch (args[0]) {
            case "07" -> Example07HowMuchEvidence.evidenceFor(2, dec("0.35")).forEach(e ->
                    List.of("holdout", "observed", "effect").forEach(k -> System.out.println(text(e.get(k)))));
            case "08" -> Arrays.stream(new String[]{"-1", "-1.00000000000000001", "-2", "-1e0"})
                    .forEach(b -> System.out.println(text(Example08WhatPrice.priceStar(dec(b)))));
            case "12" -> {
                printCaught(() -> refusePool("cut the price", "revenue"));
                printCaught(() -> refusePool("send a manager", "days_to_pay"));
                printCaught(() -> refusePool("cut the price", "days_to_pay"));
            }
            case "13" -> printCaught(() -> ordinaryMonth(new Example13TheWholeLoop.State()));
            default -> throw new IllegalArgumentException("Unknown witness: " + args[0]);
        }
    }

    private static void printCaught(Runnable action) {
        try {
            action.run();
        } catch (GbRuntimeException error) {
            var caught = caughtError(error);
            System.out.println(caught.code() + "|" + caught.source() + "|" + caught.line() + "|" + caught.column()
                    + "|" + caught.getMessage());
        }
    }
}
