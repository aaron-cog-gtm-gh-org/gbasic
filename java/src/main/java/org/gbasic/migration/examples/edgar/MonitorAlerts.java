package org.gbasic.migration.examples.edgar;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbKinds;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Forensics;

public final class MonitorAlerts {
    private static final String SOURCE = "examples/edgar/monitor_alerts.bas";

    private MonitorAlerts() {}

    public static void load() {
        System.err.println("note: function 'key' from library 'monitor_alerts' has the same name as a built-in; "
                + "inside 'monitor_alerts' unqualified calls use this function, outside it they use the built-in, "
                + "and 'monitor_alerts.key' is explicit either way at examples/edgar/monitor_alerts.bas:51:5 [2102]");
    }

    public static Map<String, List<Object>> frame(List<?> rows) {
        Map<String, List<Object>> result = new LinkedHashMap<>();
        for (String name : List.of("form", "filed", "accession", "period", "items")) {
            List<Object> column = new ArrayList<>();
            for (Object row : rows) {
                if (!(row instanceof Map<?, ?> record)) {
                    throw indexError(18, 32, row instanceof List<?>
                            ? "indexing an array expected number but got string" : wrongIndexType(row));
                }
                column.add(record.containsKey(name) ? record.get(name) : GbPrint.Missing.UNKNOWN);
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

    public static String line(Map<String, ?> events, int i) {
        return value(events, "kind", i, 47, 26) + " " + value(events, "date", i, 47, 48)
                + " acc=" + value(events, "accession", i, 47, 79) + " :: " + value(events, "detail", i, 47, 106);
    }

    public static String key(Map<String, ?> events, int i) {
        return value(events, "accession", i, 52, 31) + "|" + value(events, "kind", i, 52, 53);
    }

    private static String value(Map<String, ?> events, String field, int i, int line, int column) {
        Object values = events.containsKey(field) ? events.get(field) : GbPrint.Missing.UNKNOWN;
        if (!(values instanceof List<?> list)) {
            throw indexError(line, column, values instanceof Map<?, ?>
                    ? "indexing a record expected string but got number" : wrongIndexType(values));
        }
        if (i < 0 || i >= list.size()) throw indexError(line, column, "array index out of range");
        return GbPrint.format(list.get(i));
    }

    private static String wrongIndexType(Object value) {
        String type = value instanceof Number ? "number" : value == null ? "nothing" : GbKinds.type(value);
        return "indexing expected array or record but got " + type
                + (value instanceof String ? "; use mid for part of a string" : "");
    }

    private static GbError indexError(int line, int column, String message) {
        return new GbError(message, 1003, SOURCE, line, column);
    }
}
