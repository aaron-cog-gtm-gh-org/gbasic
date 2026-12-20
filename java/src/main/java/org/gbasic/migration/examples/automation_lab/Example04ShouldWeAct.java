package org.gbasic.migration.examples.automation_lab;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbWarnings;
import org.gbasic.migration.stdlib.Automation;
import org.gbasic.migration.stdlib.Fake;
import org.gbasic.migration.stdlib.Frame;
import org.gbasic.migration.stdlib.Reasoning;

import static org.gbasic.migration.examples.automation_lab.Example07HowMuchEvidence.*;
import static org.gbasic.migration.runtime.GbNumber.Operator.MULTIPLY;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.gbasic.migration.runtime.GbValues.record;

public final class Example04ShouldWeAct {
    private Example04ShouldWeAct() {}

    record Replay(int cells, int fires, boolean caught, int falseAlarms) {}

    public static void main(String[] args) {
        GbWarnings.inNewRun(Example04ShouldWeAct::run);
    }

    private static void run() {
        print(System.err, "warning: local function 'show' shadows 'show' from library 'frame' (stdlib/frame.bas:860); "
                + "unqualified calls use the local, and 'frame.show' reaches the library one at "
                + "examples/automation_lab/04_should_we_act.bas:141:1 [2102]");
        print("=== §19's questions, asked of two configurations of the SAME process");
        print("");
        var coarse = replay(1, CATEGORIES.subList(0, 3));
        var fine = replay(3, CATEGORIES);
        print("");
        print("                        cells  fires  caught the real one  false alarms");
        show("by region x category", coarse);
        show("plus store", fine);
        print("");
        print("  The coarse configuration MISSES the collapse it exists to find,");
        print("  and the one time it does fire, it is wrong. Every alarm it raises");
        print("  in a year is a false one. The fine configuration catches the real");
        print("  event and raises nothing else.");
        print("");
        print("  Same code, same data, same year. Nothing in the source says which");
        print("  of the two you have -- only the replay does, which is why R5 makes");
        print("  it a precondition rather than a feature to add later.");
        print("");
        print("=== the gates, with the fine configuration's rehearsal");
        print("");
        var rehearsal = Automation.rehearsal(record("periods", num(12), "fired", num(fine.fires()),
                "false_alarms", num(fine.falseAlarms()), "missed", num(0)));
        var authority = record("spend_limit", num(5000), "min_rehearsal_periods", num(12));
        var context = record("authority", authority);
        var approved = record("authority", authority, "approval",
                record("by", "regional director", "at", "2026-09-02"));
        var within = aDecision(false);
        var beyond = aDecision(true);
        print(gate("within authority, never rehearsed", within, context, UNKNOWN));
        print(gate("within authority, rehearsed", within, context, rehearsal));
        print(gate("beyond authority, rehearsed, unapproved", beyond, context, rehearsal));
        print(gate("beyond authority, rehearsed, approved", beyond, approved, rehearsal));
        print("");
        print("  Note the first line. An unrehearsed process is refused BEFORE");
        print("  authority is even considered, and approval does not substitute:");
        print("  a human asked to approve it has nothing to approve on, because");
        print("  nobody knows how often it fires or how often it is wrong.");
    }

    static String gate(String label, Object decision, Object context, Object rehearsal) {
        var result = Automation.would(decision, context, rehearsal);
        String verdict = flag(result, "would_act") ? "acts" : "REFUSED";
        return "  " + pad(label, 42) + pad(verdict, 9) + result.get("reason");
    }

    static Map<String, Object> aDecision(boolean needsAuthority) {
        return Reasoning.decision(record("objective", objective("revenue"), "alternatives", List.of(),
                "recommendation", "restock and promote", "expected_value", num(7497),
                "authority_required", needsAuthority, "authority_reason", "cost 15000 exceeds the spend limit of 5000",
                "sized_off", record("quantity", "leading_cell", "established", true, "value", num(-16835)),
                "finding", record("subject", "Northeast/Outdoor", "measure", "revenue"),
                "provenance", provenance("recipe 5", 1)));
    }

    static Replay replay(int stores, List<String> categories) {
        int fires = 0, falseAlarms = 0, cells = 0;
        boolean caught = false;
        for (int month = 1; month <= 12; month++) {
            var finding = oneMonth(month, stores, categories);
            cells = (int) number(field(finding, "search", "cells")).doubleValue();
            if (Boolean.TRUE.equals(field(finding, "strength", "clears"))) {
                fires++;
                if (month == 7) caught = true;
                else falseAlarms++;
            }
        }
        return new Replay(cells, fires, caught, falseAlarms);
    }

    private static Map<String, Object> oneMonth(int month, int stores, List<String> categories) {
        List<Map<String, Object>> rows = new ArrayList<>();
        long index = 0;
        for (String region : REGIONS) {
            for (int s = 1; s <= stores; s++) {
                String store = region + "-" + s;
                for (String category : categories) {
                    for (int day = 1; day <= 30; day++) {
                        for (int period = month - 1; period <= month; period++) {
                            var amount = Fake.lognormal(2026, period * 1_000_000L + ++index, num(1000), dec("0.5"));
                            if (period == 7 && store.equals("North-1") && category.equals("Outdoor")) {
                                amount = arithmetic(MULTIPLY, amount, dec("0.45"),
                                        "examples/automation_lab/04_should_we_act.bas", 123, 25);
                            }
                            rows.add(record("region", region, "store", store, "category", category,
                                    "period", num(period), "revenue", amount));
                        }
                    }
                }
            }
        }
        return finding(Frame.fromRows(rows), month - 1, month, stores == 1 ? CELL_DIMENSIONS : STORE_DIMENSIONS, 1);
    }

    private static void show(String label, Replay result) {
        print("  " + pad(label, 22) + pad(text(result.cells()), 7) + pad(text(result.fires()), 7)
                + pad(text(result.caught()), 21) + text(result.falseAlarms()));
    }
}
