package org.gbasic.migration.examples.nlq_cookbook;

import java.util.List;
import java.util.Map;
import org.gbasic.migration.stdlib.Nlq;

import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.catalog;
import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.column;
import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.join;
import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.table;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class Example01AFirstGrounding {
    private Example01AFirstGrounding() {}

    public static void main(String[] args) {
        var cat = catalog(
                List.of(table("trading", "deal"), table("trading", "counterparty"),
                        table("finance", "gl_entry"), table("warehouse", "rpt_volume_gross")),
                List.of(column("trading", "deal", "deal_status"), column("trading", "deal", "gross_vol_mmbtu"),
                        column("trading", "counterparty", "name"), column("finance", "gl_entry", "amount"),
                        column("warehouse", "rpt_volume_gross", "total_volume")));
        var g = Nlq.ground(cat, "What is the gross volume by counterparty?", Map.of("limit", 2));

        print("terms:     " + join(g.get("terms")));
        print("selected:  " + join(g.get("tables")));
        print("near miss: " + join(g.get("near_misses")));
        print("");
        var search = (Map<?, ?>) g.get("search");
        print("searched " + search.get("width") + " tables, " + search.get("matched")
                + " matched, kept " + search.get("limit") + ", cut at score " + search.get("cut"));
        print("");
        for (Object detail : (List<?>) g.get("detail")) {
            var row = (Map<?, ?>) detail;
            print("  " + row.get("id") + "  score " + row.get("score"));
        }
    }
}
