package org.gbasic.migration.examples.automation_lab;

import java.util.List;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbWarnings;

import static org.gbasic.migration.examples.automation_lab.Example02ExplainChange.*;
import static org.gbasic.migration.runtime.GbNumber.Operator.MULTIPLY;
import static org.gbasic.migration.runtime.GbNumber.Operator.SUBTRACT;
import static org.gbasic.migration.runtime.GbNumber.integer;
import static org.gbasic.migration.runtime.GbNumber.parse;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class Example03WhatToDo {
    private static final String SOURCE = "examples/automation_lab/03_what_to_do.bas";
    private record Option(String name, long cost, long benefit) {}

    private Example03WhatToDo() {}

    public static void main(String[] args) {
        print(System.err, "warning: local function 'weigh' shadows 'weigh' from library 'insight' "
                + "(stdlib/insight.bas:560); unqualified calls use the local, and 'insight.weigh' "
                + "reaches the library one at " + SOURCE + ":92:1 [2102]");
        GbWarnings.inNewRun(Example03WhatToDo::run);
    }

    private static void run() {
        var finding = look(4242, true);
        var strength = section(finding, "strength");
        GbNumber aggregate = (GbNumber) section(finding, "observation").get("change");
        GbNumber top = (GbNumber) records(finding, "contributors").get(0).get("change");
        print("THE FINDING");
        print("  aggregate change   " + usd(aggregate));
        print("  established?       " + format(finding.get("shares_reportable")));
        print("  leading cell       " + joined(strength.get("leader"), " -> "));
        print("  its change         " + usd(top));
        print("  established?       " + format(clears(strength)));
        print("");
        print("  So ONE cell is real and the aggregate is not. That is not a corner");
        print("  case -- it is what the data said, and the decision has to survive it.");
        GbNumber cost = integer(15000), recovery = parse("0.6");
        print("");
        print("THE DECISION: spend " + usd(cost) + " to recover " + format(percent(recovery)) + "% of the loss?");
        print("");
        weigh("sized off the aggregate decline", aggregate, cost, recovery);
        weigh("sized off the cell that cleared", top, cost, recovery);
        print("");
        print("  THE SAME INTERVENTION, THE SAME DATA, OPPOSITE ANSWERS. The only");
        print("  difference is which number was taken as the loss -- and the Finding");
        print("  already said the aggregate was not established.");
        authority();
    }

    private static void authority() {
        print("");
        long limit = 5000;
        print("AUTHORITY: this process may spend up to " + limit + " unattended.");
        print("");
        var options = List.of(new Option("do nothing", 0, 0),
                new Option("send a regional manager", 2000, 3000),
                new Option("restock and promote", 15000, 22497));
        String bestOverall = "", bestAllowed = "";
        long bestEv = -999999999, bestAllowedEv = -999999999;
        for (Option option : options) {
            long ev = option.benefit() - option.cost();
            boolean within = option.cost() <= limit;
            print("  " + pad(option.name(), 26) + " EV " + pad(Long.toString(ev), 8)
                    + (within ? "  within authority" : "  needs approval"));
            if (ev > bestEv) {
                bestEv = ev;
                bestOverall = option.name();
            }
            if (within && ev > bestAllowedEv) {
                bestAllowedEv = ev;
                bestAllowed = option.name();
            }
        }
        print("");
        print("  best option overall:            " + bestOverall + " (EV " + bestEv + ")");
        print("  best option within authority:   " + bestAllowed + " (EV " + bestAllowedEv + ")");
        print("");
        print("  A decision layer that quietly returned the second one would be");
        print("  hiding the only choice a human actually needs to make. The");
        print("  recommendation is the FIRST; authority is a separate field, and it");
        print("  is enforced later, at the action (design R6).");
    }

    static void weigh(String label, GbNumber loss, GbNumber cost, GbNumber recovery) {
        GbNumber zero = integer(0);
        GbNumber benefit = calculate(zero, SUBTRACT, calculate(loss, MULTIPLY, recovery, 93, 22), 93, 15);
        GbNumber ev = calculate(benefit, SUBTRACT, cost, 94, 16);
        print("  " + label + ":");
        print("    loss taken as    " + usd(loss));
        print("    expected benefit " + usd(benefit));
        print("    cost             " + usd(calculate(zero, SUBTRACT, cost, 98, 41)));
        print("    expected value   " + usd(ev));
        print(ev.compare(zero) == GbNumber.Order.GREATER ? "    -> ACT" : "    -> DO NOT ACT");
    }

    private static GbNumber calculate(GbNumber left, GbNumber.Operator op, GbNumber right, int line, int column) {
        return left.calculate(op, right, code -> GbWarnings.exactnessOverflow(SOURCE, line, column, code, op, left, right));
    }

    private static String usd(GbNumber value) {
        if (value.kind() == GbNumber.Kind.INEXACT) {
            double amount = value.doubleValue();
            // The native Linux/x86-64 signed cast in round yields INT64_MIN out of range.
            if (!(amount >= -0x1.0p63 && amount < 0x1.0p63)) return format(GbNumber.inexact(-0x1.0p63));
        }
        return rounded(value, 0);
    }
}
