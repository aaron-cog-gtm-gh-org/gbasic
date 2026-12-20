package org.gbasic.migration.examples;

import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Fundamentals;

import static org.gbasic.migration.examples.FundamentalsSeriesTest.at;
import static org.gbasic.migration.examples.FundamentalsSeriesTest.frame;
import static org.gbasic.migration.examples.FundamentalsSeriesTest.latestFy;
import static org.gbasic.migration.examples.FundamentalsSeriesTest.loadFacts;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class FundamentalsDerivedTest {
    private static final String SOURCE = "examples/fundamentals_derived_test.bas";

    private FundamentalsDerivedTest() {}

    public static void main(String[] args) {
        try {
            run();
        } catch (GbError failure) {
            GbPrint.print(System.err, failure.getMessage());
            System.exit(1);
        }
    }

    private static void run() {
        var aapl = loadFacts("0000320193", SOURCE, 8, 59);
        var jpm = loadFacts("0000019617", SOURCE, 8, 60);
        var fundamentals = new Fundamentals();
        var ocf = frame(Fundamentals.series(aapl, "operating_cash_flow"));
        var cap = frame(Fundamentals.series(aapl, "capex"));
        var fcf = fundamentals.fcf(aapl);
        GbPrint.print("fcf AAPL " + end(fcf) + ": ocf=" + value(ocf, "value") + " capex=" + value(cap, "value")
                + " fcf=" + value(fcf, "value"));
        printMargins("AAPL", fundamentals.margins(aapl));

        var debt = fundamentals.debt(aapl);
        GbPrint.print("debt AAPL " + end(debt) + ": total=" + value(debt, "total")
                + " noncurrent=" + value(debt, "noncurrent") + " net=" + value(debt, "net"));
        var ratios = fundamentals.ratios(aapl);
        GbPrint.print("ratios AAPL " + end(ratios) + ": coverage=" + rounded(ratios, "interest_coverage")
                + " current_ratio=" + rounded(ratios, "current_ratio") + " nd_ebitda=" + rounded(ratios, "net_debt_ebitda")
                + " fcf_conv=" + rounded(ratios, "fcf_conversion"));

        var jpmFcf = fundamentals.fcf(jpm);
        GbPrint.print("fcf JPM " + end(jpmFcf) + ": " + value(jpmFcf, "value"));
        printMargins("JPM", fundamentals.margins(jpm));
    }

    private static void printMargins(String name, Map<String, List<Object>> margins) {
        GbPrint.print("margins " + name + " " + end(margins) + ": gross=" + rounded(margins, "gross")
                + " op=" + rounded(margins, "operating") + " net=" + rounded(margins, "net"));
    }

    private static String end(Map<String, List<Object>> frame) {
        return (String) at(frame, "end", latestFy(frame), "");
    }

    private static String value(Map<String, List<Object>> frame, String column) {
        return GbPrint.format(at(frame, column, latestFy(frame), UNKNOWN));
    }

    static String rounded(Map<String, List<Object>> frame, String column) {
        Object value = at(frame, column, latestFy(frame), UNKNOWN);
        return value == UNKNOWN ? "unknown" : GbPrint.format(((GbNumber) value).round(4));
    }
}
