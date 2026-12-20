package org.gbasic.migration.examples.nlq_cookbook;

import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbPrint;

final class NlqCookbookData {
    private NlqCookbookData() {}

    static Map<String, List<Map<String, String>>> catalog(List<Map<String, String>> tables,
                                                         List<Map<String, String>> columns) {
        return Map.of("tables", tables, "columns", columns);
    }

    static Map<String, String> table(String schema, String table) {
        return Map.of("schema", schema, "table", table);
    }

    static Map<String, String> column(String schema, String table, String column) {
        return Map.of("schema", schema, "table", table, "column", column);
    }

    static Map<String, Object> sample(String schema, String table, String column, List<String> values) {
        return Map.of("schema", schema, "table", table, "column", column, "values", values);
    }

    static String join(Object values) {
        return String.join(", ", ((List<?>) values).stream().map(GbPrint::format).toList());
    }
}
