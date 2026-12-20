package org.gbasic.migration.examples.edgar;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbPrint;

/** Converted from examples/edgar/monitor_harness_test.bas. */
public final class MonitorHarnessTest {
    private MonitorHarnessTest() {}

    public static void main(String[] args) {
        MonitorAlerts.load();

        Board board = new Board();
        GbPrint.print("== EDGAR monitor: synthetic filing stream ==");
        board.appendInbox(filing("10-K", "2024-02-28", "0000000000-24-000003", "2023-12-31", ""));
        board.appendInbox(filing("8-K", "2024-04-20", "0000000000-24-000007", "", "4.02,9.01"));
        board.appendInbox(filing("NT 10-K", "2024-05-10", "0000000000-24-000001", "2024-03-31", ""));
        board.appendInbox(filing("8-K", "2024-05-01", "0000000000-24-000011", "", "5.02"));
        board.appendInbox(filing("8-K", "2024-05-20", "0000000000-24-000012", "", "5.02,9.01"));

        GbPrint.print("== totals ==");
        GbPrint.print("critical: " + board.criticalCount() + " warning: " + board.warningCount());
    }

    static Map<String, Object> filing(String form, String filed, String accession, String period, String items) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("form", form);
        row.put("filed", filed);
        row.put("accession", accession);
        row.put("period", period);
        row.put("items", items);
        return row;
    }

    static final class Board {
        private final List<Map<String, Object>> inbox = new ArrayList<>();
        private final List<String> critical = new ArrayList<>();
        private final List<String> warning = new ArrayList<>();
        private final Map<String, Boolean> alerted = new LinkedHashMap<>();
        private int critSeen;
        private int warnSeen;

        void appendInbox(Map<String, Object> row) {
            inbox.add(row);
            onInboxChanged();
        }

        void onInboxChanged() {
            if (!inbox.isEmpty()) {
                Map<String, List<Object>> ev = MonitorAlerts.classify(inbox);
                List<Object> kinds = ev.get("kind");
                int n = kinds == null ? 0 : kinds.size();
                for (int i = 0; i < n; i++) {
                    String k = MonitorAlerts.key(ev, i);
                    if (!alerted.containsKey(k)) {
                        alerted.put(k, Boolean.TRUE);
                        String sev = MonitorAlerts.severity(GbPrint.format(kinds.get(i)));
                        String ln = MonitorAlerts.line(ev, i);
                        if ("critical".equals(sev)) {
                            critical.add(ln);
                            drainCritical();
                        } else {
                            warning.add(ln);
                            drainWarning();
                        }
                    }
                }
            }
        }

        private void drainCritical() {
            while (critSeen < critical.size()) {
                GbPrint.print("[CRITICAL] " + critical.get(critSeen));
                critSeen++;
            }
        }

        private void drainWarning() {
            while (warnSeen < warning.size()) {
                GbPrint.print("[WARNING]  " + warning.get(warnSeen));
                warnSeen++;
            }
        }

        int criticalCount() {
            return critical.size();
        }

        int warningCount() {
            return warning.size();
        }
    }
}
