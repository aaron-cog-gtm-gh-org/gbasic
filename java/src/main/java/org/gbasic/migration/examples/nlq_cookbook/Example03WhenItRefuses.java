package org.gbasic.migration.examples.nlq_cookbook;

import java.util.List;
import java.util.Map;
import org.gbasic.migration.stdlib.Nlq;

import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.catalog;
import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.column;
import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.join;
import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.table;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class Example03WhenItRefuses {
    private Example03WhenItRefuses() {}

    public static void main(String[] args) {
        var staged = dealCatalog("deal_load", List.of("staging", "staging_2", "staging_3"));
        var p = Nlq.plan(staged, Map.of(), "how many rows are in the deal load?", Map.of());
        print("ok: " + p.get("ok"));
        for (Object refusal : (List<?>) p.get("refused_because")) {
            var r = (Map<?, ?>) refusal;
            print("  " + r.get("kind") + ": " + join(r.get("candidates")));
            print("  why: " + r.get("why"));
        }

        var regional = dealCatalog("deal", List.of("trading", "trading_emea", "trading_apac"));
        var p2 = Nlq.plan(regional, Map.of(), "how many deals are there?", Map.of());
        print("");
        print("regional partitions -- ok: " + p2.get("ok"));
        print("tables: " + join(p2.get("tables")));
    }

    private static Map<String, List<Map<String, String>>> dealCatalog(String tableName, List<String> schemas) {
        return catalog(schemas.stream().map(schema -> table(schema, tableName)).toList(),
                schemas.stream().map(schema -> column(schema, tableName, "deal_id")).toList());
    }
}
