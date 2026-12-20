package org.gbasic.migration.examples.nlq_cookbook;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.stdlib.Nlq;

import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.catalog;
import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.column;
import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.table;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class Example07TheCacheKey {
    private Example07TheCacheKey() {}

    private static final String QUESTION = "total gross volume of active deals";

    public static void main(String[] args) {
        var cat = baseCatalog();
        Object base = key(cat, Map.of());
        print("key: " + base);
        print("same question again:        " + base.equals(key(cat, Map.of())));

        var more = withUnrelatedTable(cat);
        print("an unrelated table arrives: " + base.equals(key(more, Map.of())));

        var thin = catalog(cat.get("tables"), List.of(column("trading", "deal", "deal_status")));
        print("its own column is dropped:  " + base.equals(key(thin, Map.of())));

        var synonym = Map.of("synonyms", Map.of("volume", List.of("mmbtu")));
        print("a synonym is declared:      " + base.equals(key(cat, synonym)));
    }

    static Map<String, List<Map<String, String>>> baseCatalog() {
        return catalog(List.of(table("trading", "deal")),
                List.of(column("trading", "deal", "deal_status"), column("trading", "deal", "gross_vol_mmbtu")));
    }

    static Map<String, List<Map<String, String>>> withUnrelatedTable(Map<String, List<Map<String, String>>> cat) {
        var tables = new ArrayList<>(cat.get("tables"));
        var columns = new ArrayList<>(cat.get("columns"));
        tables.add(table("finance", "gl_entry"));
        columns.add(column("finance", "gl_entry", "amount"));
        return catalog(tables, columns);
    }

    private static Object key(Map<String, List<Map<String, String>>> cat, Map<String, ?> options) {
        return Nlq.plan(cat, Map.of(), QUESTION, options).get("key");
    }
}
