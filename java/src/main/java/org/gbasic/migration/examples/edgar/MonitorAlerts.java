package org.gbasic.migration.examples.edgar;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Forensics;

public final class MonitorAlerts {
    private MonitorAlerts() {}

    public static void load() {
        System.err.println("note: function 'key' from library 'monitor_alerts' has the same name as a built-in; "
                + "inside 'monitor_alerts' unqualified calls use this function, outside it they use the built-in, "
                + "and 'monitor_alerts.key' is explicit either way at examples/edgar/monitor_alerts.bas:51:5 [2102]");
    }

    public static Map<String, List<Object>> frame(List<? extends Map<String, ?>> rows) {
        Map<String, List<Object>> result = new LinkedHashMap<>();
        for (String name : List.of("form", "filed", "accession", "period", "items")) {
            List<Object> column = new ArrayList<>();
            for (Map<String, ?> row : rows) {
                column.add(row.containsKey(name) ? row.get(name) : GbPrint.Missing.UNKNOWN);
            }
            result.put(name, column);
        }
        return result;
    }

    public static Map<String, List<Object>> classify(List<? extends Map<String, ?>> rows) {
        return Forensics.events(frame(rows));
    }

    public static String severity(String kind) {
        return "non_reliance".equals(kind) || "nt_filing".equals(kind) ? "critical" : "warning";
    }

    public static String line(Map<String, ? extends List<?>> events, int i) {
        return value(events, "kind", i) + " " + value(events, "date", i)
                + " acc=" + value(events, "accession", i) + " :: " + value(events, "detail", i);
    }

    public static String key(Map<String, ? extends List<?>> events, int i) {
        return value(events, "accession", i) + "|" + value(events, "kind", i);
    }

    private static String value(Map<String, ? extends List<?>> events, String field, int i) {
        return GbPrint.format(events.get(field).get(i));
    }
}
