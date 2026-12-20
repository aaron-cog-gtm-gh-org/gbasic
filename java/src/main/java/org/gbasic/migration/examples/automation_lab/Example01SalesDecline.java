package org.gbasic.migration.examples.automation_lab;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.TreeSet;
import java.util.function.Function;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Fake;

public final class Example01SalesDecline {
    private Example01SalesDecline() {}

    private record Sale(String region, String store, String category, int period, double revenue) {}
    private record Cell(String store, String category) {}

    public static void main(String[] args) {
        String rule = "=".repeat(66);
        GbPrint.print(rule);
        GbPrint.print(" RUN A — one cell really did decline");
        GbPrint.print(rule);
        investigate(build(4242, true));
        GbPrint.print("");
        GbPrint.print(rule);
        GbPrint.print(" RUN B — nothing declined. Same code, same thresholds.");
        GbPrint.print(rule);
        investigate(build(77, false));
    }

    private static List<Sale> build(long seed, boolean plant) {
        List<Sale> rows = new ArrayList<>();
        int i = 0;
        for (String region : List.of("Northeast", "Southeast", "Midwest", "West")) {
            for (int s = 1; s <= 3; s++) {
                String store = region + "-" + s;
                for (String category : List.of("Outdoor", "Apparel", "Home", "Grocery", "Electronics")) {
                    for (int d = 1; d <= 30; d++) {
                        i++;
                        for (int period = 0; period <= 1; period++) {
                            double revenue = Fake.lognormal(seed, ++i, 1000, GbNumber.parse("0.5")).doubleValue();
                            if (plant && period == 1 && region.equals("Northeast")
                                    && store.equals("Northeast-2") && category.equals("Outdoor")) {
                                revenue *= 0.55;
                            }
                            rows.add(new Sale(region, store, category, period, revenue));
                        }
                    }
                }
            }
        }
        return rows;
    }

    private static void investigate(List<Sale> rows) {
        double baseline = total(rows, 0, null, "", null, "");
        double current = total(rows, 1, null, "", null, "");
        double change = current - baseline;
        GbPrint.print("");
        GbPrint.print("revenue  baseline " + rounded(baseline, 0) + "   current " + rounded(current, 0));
        GbPrint.print("change   " + rounded(change, 0) + "  (" + rounded(change / baseline * 100, 1) + "%)");
        GbPrint.print("");
        String region = drill(rows, Sale::region, change, null, "", "by region");
        String store = drill(rows, Sale::store, change, Sale::region, region, "within " + region);
        String category = drill(rows, Sale::category, change, Sale::store, store, "within " + store);
        GbPrint.print("");
        GbPrint.print("  CONCLUSION: " + region + " -> " + store + " -> " + category);
        againstNull(rows, new Cell(store, category));
    }

    private static void againstNull(List<Sale> rows, Cell selected) {
        var cells = new LinkedHashSet<Cell>();
        for (Sale row : rows) cells.add(new Cell(row.store(), row.category()));
        List<Double> changes = new ArrayList<>();
        double winner = 0;
        double sum = 0;
        double minimum = Double.POSITIVE_INFINITY;
        for (Cell cell : cells) {
            double baseline = total(rows, 0, Sale::store, cell.store(), Sale::category, cell.category());
            double current = total(rows, 1, Sale::store, cell.store(), Sale::category, cell.category());
            double delta = current - baseline;
            changes.add(delta);
            sum += delta;
            minimum = Math.min(minimum, delta);
            if (cell.equals(selected)) winner = delta;
        }
        int n = changes.size();
        double mean = sum / n;
        double ss = 0;
        for (double delta : changes) ss += (delta - mean) * (delta - mean);
        double sd = Math.sqrt(ss / (n - 1));
        double z = (winner - mean) / sd;
        double threshold = Math.sqrt(2 * Math.log(n));
        GbPrint.print("");
        GbPrint.print("  against the null (" + n + " leaf cells searched):");
        GbPrint.print("    ordinary cell change: mean " + rounded(mean, 0) + ", sd " + rounded(sd, 0));
        GbPrint.print("    the winning cell:     " + rounded(winner, 0) + "  (z = " + rounded(z, 2) + ")");
        GbPrint.print("    most extreme decline of any cell: " + rounded(minimum, 0));
        GbPrint.print("    searching " + n + " cells, the worst of them lands near z = -"
                + rounded(threshold, 2) + " when NOTHING is happening");
        if (-z > threshold) {
            GbPrint.print("    -> z " + rounded(z, 2) + " is beyond that. The cell is worth explaining.");
        } else {
            GbPrint.print("    -> z " + rounded(z, 2) + " does not clear it. A search over " + n + " cells");
            GbPrint.print("       returns a winner whether or not anything happened. This is that winner.");
        }
    }

    private static String drill(List<Sale> rows, Function<Sale, String> axis, double change,
                                Function<Sale, String> filter, String filterValue, String label) {
        var values = new TreeSet<String>();
        for (Sale row : rows) {
            if (matches(row, filter, filterValue)) values.add(axis.apply(row));
        }
        GbPrint.print("  " + label + ":");
        String best = "";
        double bestShare = -999999;
        for (String value : values) {
            double baseline = total(rows, 0, axis, value, filter, filterValue);
            double current = total(rows, 1, axis, value, filter, filterValue);
            double share = (current - baseline) / change * 100;
            GbPrint.print("    " + pad(value, 16) + " change " + pad(rounded(current - baseline, 0), 12)
                    + "  = " + rounded(share, 1) + "% of the total change");
            if (share > bestShare) {
                best = value;
                bestShare = share;
            }
        }
        GbPrint.print("    -> largest contributor: " + best + " (" + rounded(bestShare, 1) + "%)");
        return best;
    }

    private static double total(List<Sale> rows, int period, Function<Sale, String> axis, String value,
                                Function<Sale, String> filter, String filterValue) {
        double total = 0;
        for (Sale row : rows) {
            if (row.period() == period && matches(row, axis, value) && matches(row, filter, filterValue)) {
                total += row.revenue();
            }
        }
        return total;
    }

    private static boolean matches(Sale row, Function<Sale, String> axis, String value) {
        return axis == null || axis.apply(row).equals(value);
    }

    private static String rounded(double value, int places) {
        return GbPrint.format(GbNumber.inexact(value).round(places));
    }

    private static String pad(String value, int width) {
        return value + " ".repeat(Math.max(0, width - value.length()));
    }
}
