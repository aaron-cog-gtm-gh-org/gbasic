package org.gbasic.migration.stdlib;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.gbasic.migration.runtime.GbValues.record;
import static org.junit.jupiter.api.Assertions.*;

class AutomationTest {
    private static final Map<String, Object> CHEAP = record("recommendation", "restock", "authority_required", false,
            "expected_value", num(7497), "finding", Map.of());
    private static final Map<String, Object> DEAR = record("recommendation", "restock", "authority_required", true,
            "authority_reason", "cost", "expected_value", num(7497), "finding", Map.of());
    private static final Map<String, Object> CTX = record("authority", record("min_rehearsal_periods", num(12)));
    private static final Map<String, Object> APPROVED = record("authority", CTX.get("authority"),
            "approval", record("by", "regional director"));
    private static final Map<String, Object> FULL = Automation.rehearsal(record("periods", num(12), "fired", num(1),
            "false_alarms", num(0)));
    private static final Map<String, Object> SHORT = Automation.rehearsal(record("periods", num(3), "fired", num(1),
            "false_alarms", num(0)));

    @Test
    void autV01SharedGatePreventsSideEffects(@TempDir Path temp) throws Exception {
        Path marker = temp.resolve("action");
        Function<Map<String, Object>, ?> executor = d -> {
            try {
                Files.writeString(marker, (String) d.get("recommendation"));
            } catch (java.io.IOException failure) {
                throw new AssertionError(failure);
            }
            return record("ok", true);
        };
        for (var sample : List.of(
                new GateCase(CHEAP, CTX, UNKNOWN, false, "rehearsal",
                        "this process has never been replayed against history, so nothing is known about how often"
                                + " it fires or how often it is wrong (design R5)"),
                new GateCase(DEAR, APPROVED, SHORT, false, "rehearsal",
                        "rehearsed over 3 periods, which is short of the 12 this authority requires"),
                new GateCase(DEAR, CTX, FULL, false, "approval",
                        "this recommendation exceeds the delegated authority and no approval is on file: cost"),
                new GateCase(DEAR, APPROVED, FULL, true, "approval", "approved by regional director"),
                new GateCase(CHEAP, CTX, FULL, true, "none", "within delegated authority"))) {
            Files.deleteIfExists(marker);
            assertEquals(record("would_act", sample.allowed(), "needs", sample.needs(), "reason", sample.reason(),
                    "recommendation", "restock"), Automation.would(sample.decision(), sample.context(), sample.replay()));
            assertFalse(Files.exists(marker));
            if (sample.allowed()) {
                Automation.execute(sample.decision(), sample.context(), sample.replay(), executor);
                assertEquals("restock", Files.readString(marker));
            } else {
                assertFailure("automation.execute refused: " + sample.reason(),
                        () -> Automation.execute(sample.decision(), sample.context(), sample.replay(), executor));
                assertFalse(Files.exists(marker));
            }
        }
    }

    @Test
    void autV02ValidationOrderAndRehearsalRate() {
        assertFailure("automation: expected a Decision", () -> Automation.would(Map.of(), UNKNOWN, UNKNOWN));
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> Automation.would(CHEAP, record("authorities", CTX), FULL))
                .getMessage().startsWith("automation: a context has no field `authorities`."));
        assertFailure("automation: the context needs an authority -- unset means NOTHING may execute, and leaving it"
                + " out must not quietly mean the opposite", () -> Automation.would(CHEAP, Map.of(), FULL));
        assertFailure("automation: authority must declare min_rehearsal_periods -- how much history this process"
                + " must be replayed against before it may act (design R5)",
                () -> Automation.would(CHEAP, record("authority", Map.of()), FULL));
        assertFailure("indexing expected array or record but got number",
                () -> Automation.would(CHEAP, record("authority", num(1)), FULL));
        assertFailure("unknown cannot be used as a condition", () -> Automation.would(CHEAP, CTX, Map.of()));
        assertFailure("automation.rehearsal expects a record", () -> Automation.rehearsal(num(0)));
        assertFailure("automation.rehearsal needs a periods", () -> Automation.rehearsal(Map.of()));
        assertFailure("automation.rehearsal needs a fired", () -> Automation.rehearsal(record("periods", num(0))));
        assertFailure("automation.rehearsal: periods must be at least 1",
                () -> Automation.rehearsal(record("periods", num(0), "fired", num(1))));
        assertFailure("automation.rehearsal: fired on 5 of 3 periods -- a process cannot fire more often than it ran",
                () -> Automation.rehearsal(record("periods", num(3), "fired", num(5))));
        assertFailure("automation.rehearsal: 5 false alarms out of 2 firings",
                () -> Automation.rehearsal(record("periods", num(12), "fired", num(2), "false_alarms", num(5))));
        assertFailure("a string and a number have no order; = and != answer, the ordering operators do not",
                () -> Automation.rehearsal(record("periods", "2", "fired", num(1))));
        assertSame(UNKNOWN, Automation.rehearsal(record("periods", num(12), "fired", num(1))).get("false_alarm_rate"));
        var rate = (GbNumber) Automation.rehearsal(record("periods", num(2), "fired", num(-1),
                "false_alarms", num(-1))).get("false_alarm_rate");
        assertEquals(GbNumber.Kind.INEXACT, rate.kind());
        assertEquals("-0.5", GbPrint.format(rate));
    }

    @Test
    void autV03ActionKeepsContextAndRecordsCallbackOnce() {
        var called = new AtomicInteger();
        Function<Map<String, Object>, ?> executor = d -> {
            called.incrementAndGet();
            return record("ok", true);
        };
        assertEquals("{\"decision\":{\"recommendation\":\"restock\",\"authority_required\":false,"
                + "\"expected_value\":7497,\"finding\":{}},\"context\":{\"authority\":{\"min_rehearsal_periods\":12}},"
                + "\"rehearsal\":{\"periods\":12,\"fired\":1,\"false_alarms\":0,\"missed\":unknown,"
                + "\"needed_approval\":unknown,\"false_alarm_rate\":0},\"authority\":{\"needed\":false,"
                + "\"granted_by\":\"delegated authority\",\"reason\":\"within delegated authority\"},"
                + "\"result\":{\"ok\":true},\"provenance\":{\"method\":\"execute/gated\",\"rows\":1,"
                + "\"parameters\":{\"recommendation\":\"restock\",\"expected_value\":7497,\"rehearsed_periods\":12},"
                + "\"assumptions\":[\"the executor reports its own success honestly\"]}}",
                GbPrint.format(Automation.execute(CHEAP, CTX, FULL, executor)));
        assertEquals(1, called.get());
        var missingFinding = record("recommendation", "restock", "authority_required", false,
                "expected_value", num(7497));
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> Automation.execute(missingFinding, CTX, FULL, executor)).getMessage()
                .startsWith("reasoning.action: this decision does not name the finding"));
        assertEquals(2, called.get());
        var callbackFailure = new IllegalStateException("callback failure");
        assertSame(callbackFailure, assertThrows(IllegalStateException.class,
                () -> Automation.execute(CHEAP, CTX, FULL, d -> { throw callbackFailure; })));
    }

    @Test
    void autV04HoldoutUsesStableBucketAndStrictRateBounds() {
        String noHoldout = "no holdout declared; nothing can be learned about whether acting helps";
        String held = "held back deliberately, so the effect of acting is measurable";
        var quarter = GbNumber.parse("0.25");
        assertEquals(record("arm", "treat", "key", "x", "why", noHoldout), Automation.assign("x", num(0)));
        assertEquals(record("arm", "holdout", "key", "", "why", held), Automation.assign("", quarter));
        assertEquals(record("arm", "holdout", "key", "é", "why", held),
                Automation.assign("é", GbNumber.parse("0.4")));
        for (String key : List.of("c1", "é")) {
            assertEquals(record("arm", "treat", "key", key, "why", "assigned to act"), Automation.assign(key, quarter));
        }
        for (Object invalid : List.of(num(1), num(-1), "0.25")) {
            assertFailure("automation.assign: holdout_rate must be at least 0 and below 1 -- holding everything back"
                    + " means never acting", () -> Automation.assign("x", invalid));
        }
        var error = assertThrows(GbRuntimeException.class,
                () -> Automation.assign("x", GbNumber.parse("1.00000000000000001")));
        assertEquals("stdlib/automation.bas:176:13: automation.assign: holdout_rate must be at least 0 and below 1"
                        + " -- holding everything back means never acting",
                error.source() + ":" + error.line() + ":" + error.column() + ": " + error.getMessage());
    }

    @Test
    void autV05MeasurementDoesNotChangeOriginal() {
        var action = Automation.execute(CHEAP, CTX, FULL, d -> record("ok", true));
        assertEquals("{\"expected\":7497,\"observed\":9000,\"measured_at\":\"now\",\"met\":true,"
                        + "\"controlled\":false,\"effect\":unknown}",
                GbPrint.format(Automation.observe(action, record("value", num(9000), "at", "now")).get("outcome")));
        assertEquals("{\"expected\":7497,\"observed\":100,\"measured_at\":\"now\",\"met\":false,"
                        + "\"controlled\":true,\"effect\":50,\"holdout\":50}",
                GbPrint.format(Automation.observe(action, record("value", num(100), "at", "now", "holdout", num(50)))
                        .get("outcome")));
        assertFalse(action.containsKey("outcome"));
        assertFailure("automation.observe expects an Action", () -> Automation.observe(Map.of(), Map.of()));
        assertFailure("automation.observe expects a measurement record", () -> Automation.observe(action, num(9)));
        assertFailure("automation.observe: the measurement needs a `value` -- an outcome without a measurement is a"
                + " memory (design R7)", () -> Automation.observe(action, Map.of()));
        assertFailure("reasoning.outcome needs a measured_at -- an outcome without a measurement is a memory",
                () -> Automation.observe(action, record("value", num(100))));
    }

    private static void assertFailure(String message, Runnable call) {
        assertEquals(message, assertThrows(IllegalArgumentException.class, call::run).getMessage());
    }

    private record GateCase(Object decision, Object context, Object replay, boolean allowed, String needs, String reason) {}
}
