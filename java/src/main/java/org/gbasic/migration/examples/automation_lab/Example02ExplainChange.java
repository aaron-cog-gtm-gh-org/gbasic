package org.gbasic.migration.examples.automation_lab;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.stdlib.Fake;
import org.gbasic.migration.stdlib.Frame;
import org.gbasic.migration.stdlib.Insight;

import static org.gbasic.migration.runtime.GbNumber.Operator.MULTIPLY;
import static org.gbasic.migration.runtime.GbNumber.integer;
import static org.gbasic.migration.runtime.GbNumber.parse;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.record;

public final class Example02ExplainChange {
    static final List<String> REGIONS = List.of("Northeast", "Southeast", "Midwest", "West");
    static final List<String> STORE_CATEGORIES = List.of("Outdoor", "Apparel", "Home", "Grocery", "Electronics");
    static final List<String> STORE_DIMENSIONS = List.of("region", "store", "category");
    static final List<String> REGION_CATEGORY = List.of("region", "category");

    private Example02ExplainChange() {}

    public static void main(String[] args) {
        print("RUN A - a real 45% collapse planted in Northeast-2 / Outdoor");
        report(look(4242, true));
        print("");
        print("RUN B - nothing planted anywhere");
        report(look(77, false));
    }

    static Map<String, Object> look(long seed, boolean plant) {
        return Insight.explainChange(build(seed, plant), spec(integer(0), integer(1), STORE_DIMENSIONS,
                "period_over_period", "siblings"));
    }

    private static void report(Map<String, Object> finding) {
        var observation = section(finding, "observation");
        var search = section(finding, "search");
        var strength = section(finding, "strength");
        print("  change            " + rounded(observation.get("change"), 0)
                + "  (" + rounded(percent(observation.get("change_pct")), 1) + "%)");
        print("  cells searched    " + format(search.get("cells")));
        print("  threshold         z " + rounded(search.get("width"), 2)
                + "  (requested alpha " + format(search.get("alpha_requested")) + ")");
        print("  threshold from    " + section(section(finding, "null"), "calibration").get("method"));
        print("  leading cell      " + joined(strength.get("leader"), " -> "));
        print("  its z             " + rounded(strength.get("z"), 2));
        if (clears(strength)) {
            print("  VERDICT           beyond ordinary variation. Worth explaining.");
        } else {
            print("  VERDICT           within ordinary variation for this many cells.");
        }
        print("  shares reportable " + format(finding.get("shares_reportable")));
        if (!Boolean.TRUE.equals(finding.get("shares_reportable"))) {
            print("    because " + finding.get("shares_withheld_because"));
        }
    }

    static Frame build(long seed, boolean plant) {
        List<Map<String, Object>> rows = new ArrayList<>();
        long index = 0;
        for (String region : REGIONS) {
            for (int s = 1; s <= 3; s++) {
                String store = region + "-" + s;
                for (String category : STORE_CATEGORIES) {
                    for (int day = 1; day <= 30; day++) {
                        index++;
                        for (int period = 0; period <= 1; period++) {
                            GbNumber revenue = Fake.lognormal(seed, ++index, 1000, parse("0.5"));
                            if (plant && period == 1 && store.equals("Northeast-2") && category.equals("Outdoor")) {
                                revenue = multiply(revenue, parse("0.55"));
                            }
                            rows.add(record("region", region, "store", store, "category", category,
                                    "period", integer(period), "revenue", revenue));
                        }
                    }
                }
            }
        }
        return Frame.fromRows(rows);
    }

    static Map<String, Object> spec(Object baseline, Object current, List<String> dimensions,
                                    String comparison, String nullKind) {
        return record("measure", "revenue", "period", "period", "baseline", baseline, "current", current,
                "dimensions", dimensions, "comparison", comparison, "null", nullKind);
    }

    static Map<?, ?> section(Map<?, ?> record, String key) {
        return (Map<?, ?>) record.get(key);
    }

    static List<Map<?, ?>> records(Map<?, ?> record, String key) {
        return ((List<?>) record.get(key)).stream().<Map<?, ?>>map(value -> (Map<?, ?>) value).toList();
    }

    static List<?> path(Map<?, ?> contributor) {
        return (List<?>) contributor.get("path");
    }

    static boolean clears(Map<?, ?> result) {
        return Boolean.TRUE.equals(result.get("clears"));
    }

    static String joined(Object values, String separator) {
        return String.join(separator, ((List<?>) values).stream().map(v -> (String) v).toList());
    }

    static String rounded(Object value, int places) {
        return format(value instanceof GbNumber number ? number.round(places) : value);
    }

    static GbNumber multiply(GbNumber left, GbNumber right) {
        // Lab generators multiply bounded exact literals or inexact revenues.
        return left.calculate(MULTIPLY, right, ignored -> {});
    }

    static GbNumber percent(Object value) {
        return multiply((GbNumber) value, integer(100));
    }

    static String pad(String text, int width) {
        return text + " ".repeat(Math.max(0, width - text.length()));
    }
}
