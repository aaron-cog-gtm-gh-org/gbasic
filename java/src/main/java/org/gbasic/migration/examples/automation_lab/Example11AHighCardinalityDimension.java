package org.gbasic.migration.examples.automation_lab;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.stdlib.Fake;
import org.gbasic.migration.stdlib.Frame;
import org.gbasic.migration.stdlib.Insight;

import static org.gbasic.migration.examples.automation_lab.Example02ExplainChange.*;
import static org.gbasic.migration.runtime.GbNumber.integer;
import static org.gbasic.migration.runtime.GbNumber.parse;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.record;

public final class Example11AHighCardinalityDimension {
    private record Cut(int cells, GbNumber perCell, Map<String, Object> quiet, Map<String, Object> planted) {}

    private Example11AHighCardinalityDimension() {}

    public static void main(String[] args) {
        print("==================================================================");
        print(" THE SAME BUSINESS, CUT THREE WAYS");
        print("==================================================================");
        print("");
        print("  cells   per cell   threshold   quiet run   planted z   found?");
        print("  -----   --------   ---------   ---------   ---------   ------");
        List<Cut> cuts = new ArrayList<>();
        for (int cells : List.of(24, 240, 1200)) {
            GbNumber perCell = integer(12000).divide(integer(cells));
            cuts.add(new Cut(cells, perCell, look(cells, perCell, -1, integer(1)),
                    look(cells, perCell, 0, parse("0.25"))));
        }
        cuts.forEach(Example11AHighCardinalityDimension::survey);
        print("");
        print("  Fifty times the search width buys an 18% higher bar. The");
        print("  Bonferroni correction is the CHEAP part -- it grows like the");
        print("  square root of a logarithm and it was never going to dominate");
        print("  anything. What collapses is the planted cell's z, and it");
        print("  collapses because the cell it lives in has almost nothing in it.");
        print("");
        print("==================================================================");
        print(" WHAT A CHANGE WOULD HAVE HAD TO BE, TO BE FOUND");
        print("==================================================================");
        print("");
        print("  cells   a typical cell bills   smallest detectable change");
        print("  -----   --------------------   --------------------------");
        cuts.forEach(Example11AHighCardinalityDimension::power);
        print("");
        print("  Read the last row twice. At twelve hundred cells the smallest");
        print("  change that could clear the bar is larger than a typical cell's");
        print("  entire revenue, so NO DECLINE IN SUCH A CELL, HOWEVER COMPLETE,");
        print("  COULD EVER BE REPORTED. The cell could go to zero and the answer");
        print("  would still be `within ordinary variation` -- in exactly the");
        print("  words the library uses when a business is healthy.");
        print("");
        print("==================================================================");
        print(" WHAT THIS MEASURED");
        print("==================================================================");
        print("");
        print("  1. THE PREDICTION WAS WRONG, AND IN A USEFUL DIRECTION. Search");
        print("     width does not dominate. Widening the search fifty-fold moves");
        print("     the threshold from 3.49 to 4.11, because sqrt(2 ln n) grows");
        print("     about as slowly as anything in statistics. Paying for the");
        print("     multiplicity of a wide search is nearly free.");
        print("");
        print("  2. WHAT DOMINATES IS SUPPORT. Cut the same business finer and");
        print("     each cell holds less of it, so each cell's ordinary variation");
        print("     grows relative to its size. The planted cell loses 75% of its");
        print("     revenue in all three runs and its z falls from -14.6 to -3.3.");
        print("     Nothing about that cell changed between the runs; only how");
        print("     much of the business was left in it.");
        print("");
        print("  3. AND THE LIBRARY HAD NO WAY TO SAY SO. `within ordinary");
        print("     variation` is returned identically by a search that examined a");
        print("     healthy business and by one that could not have found a cell");
        print("     going to zero. That silence is what R15 fixes: a Finding now");
        print("     states the smallest change it could have found, in the units");
        print("     of the business and as a share of a typical cell. It is");
        print("     reported whether or not anything cleared, because `nothing");
        print("     cleared` is precisely when a reader needs it.");
    }

    private static void survey(Cut cut) {
        long quietClears = records(cut.quiet(), "contributors").stream().filter(Example02ExplainChange::clears).count();
        Object z = integer(0);
        String hit = "no", other = "";
        for (var contributor : records(cut.planted(), "contributors")) {
            var sku = path(contributor).get(0);
            if ("S0".equals(sku)) {
                z = contributor.get("z");
                if (clears(contributor)) hit = "YES";
            } else if (clears(contributor)) {
                other = "  (" + sku + " cleared instead)";
            }
        }
        print("  " + pad(Integer.toString(cut.cells()), 5) + "   " + pad(format(cut.perCell()), 8)
                + "   " + pad(rounded(section(cut.quiet(), "search").get("width"), 2), 9)
                + "   " + pad(quietClears + " cleared", 9)
                + "   " + pad(rounded(z, 2), 9) + "   " + hit + other);
    }

    private static void power(Cut cut) {
        var detectable = section(section(cut.quiet(), "search"), "detectable");
        print("  " + pad(Integer.toString(cut.cells()), 5) + "   "
                + pad(rounded(detectable.get("typical_cell"), 0), 20) + "   "
                + pad(rounded(detectable.get("change"), 0), 12)
                + "  (" + rounded(percent(detectable.get("share")), 0) + "% of a cell)");
    }

    private static Map<String, Object> look(int cells, GbNumber perCell, int collapseCell, GbNumber fraction) {
        return Insight.explainChange(build(cells, perCell, collapseCell, fraction),
                spec(integer(0), integer(1), List.of("sku"), "period_over_period", "siblings"));
    }

    static Frame build(int cells, GbNumber perCell, int collapseCell, GbNumber fraction) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (int cell = 0; cell < cells; cell++) {
            String sku = "S" + cell;
            for (long day = 1; integer(day).compare(perCell) != GbNumber.Order.GREATER; day++) {
                for (int period = 0; period <= 1; period++) {
                    GbNumber revenue = Fake.lognormal(4242, cell * 100000L + day * 10 + period, 1000, parse("0.7"));
                    if (period == 1 && cell == collapseCell) revenue = multiply(revenue, fraction);
                    rows.add(record("sku", sku, "period", integer(period), "revenue", revenue));
                }
            }
        }
        return Frame.fromRows(rows);
    }
}
