package org.gbasic.migration.examples.edgar;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Golden, stderr [2102] warning, and watcher-board tests for
 * {@code examples/edgar/monitor_harness_test.bas}.
 */
class MonitorHarnessTestTest {

    private static final String EXPECTED_WARNING =
            "note: function 'key' from library 'monitor_alerts' has the same name as a built-in; "
                    + "inside 'monitor_alerts' unqualified calls use this function, outside it they use the built-in, "
                    + "and 'monitor_alerts.key' is explicit either way at examples/edgar/monitor_alerts.bas:51:5 [2102]\n";

    @Test
    void monitorHarnessMatchesTrackedGoldenAndLocated2102Warning() throws IOException {
        ByteArrayOutputStream errBytes = new ByteArrayOutputStream();
        PrintStream prevErr = System.err;
        try (PrintStream capture = new PrintStream(errBytes, true, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            GoldenTestSupport.assertStdout(
                    "examples/edgar/monitor_harness_test.bas",
                    MonitorHarnessTest::main);
        } finally {
            System.setErr(prevErr);
        }
        assertEquals(EXPECTED_WARNING, errBytes.toString(StandardCharsets.UTF_8));
    }

    @Test
    void boardHandlesEmptyInboxAndDeduplicatesRepeatedAlerts() {
        ByteArrayOutputStream outBytes = new ByteArrayOutputStream();
        PrintStream prevOut = System.out;
        MonitorHarnessTest.Board board = new MonitorHarnessTest.Board();
        try (PrintStream capture = new PrintStream(outBytes, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            board.onInboxChanged();
            assertEquals(0, board.criticalCount());
            assertEquals(0, board.warningCount());

            var row = MonitorHarnessTest.filing("8-K", "2024-04-20", "0000000000-24-000007", "", "4.02");
            board.appendInbox(row);
            board.appendInbox(row);
        } finally {
            System.setOut(prevOut);
        }
        assertEquals(1, board.criticalCount());
        assertEquals(0, board.warningCount());
        assertEquals(
                "[CRITICAL] non_reliance 2024-04-20 acc=0000000000-24-000007 :: 8-K 4.02 non-reliance on prior financials\n",
                outBytes.toString(StandardCharsets.UTF_8));
    }
}
