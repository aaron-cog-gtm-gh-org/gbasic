package org.gbasic.migration.examples.nlq_cookbook;

import java.util.List;
import java.util.Map;
import org.gbasic.migration.stdlib.Nlq;

import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.catalog;
import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.column;
import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.join;
import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.table;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class Example02AWordTheSchemaNeverHeard {
    private Example02AWordTheSchemaNeverHeard() {}

    public static void main(String[] args) {
        var cat = catalog(
                List.of(table("warehouse", "rpt_volume_gross"), table("trading", "ctp")),
                List.of(column("warehouse", "rpt_volume_gross", "total_volume"),
                        column("warehouse", "rpt_volume_gross", "ctp_code"),
                        column("trading", "ctp", "code"), column("trading", "ctp", "name")));
        String question = "gross volume by counterparty";

        var g = Nlq.ground(cat, question, Map.of());
        print("unresolved: " + join(g.get("unresolved")));
        print("selected:   " + join(g.get("tables")));

        var synonyms = Map.of("counterparty", List.of("ctp"));
        var g2 = Nlq.ground(cat, question, Map.of("synonyms", synonyms));
        print("");
        print("with the synonym declared --");
        print("unresolved: " + ((List<?>) g2.get("unresolved")).size());
        print("selected:   " + join(g2.get("tables")));
    }
}
