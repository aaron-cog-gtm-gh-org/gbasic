package org.gbasic.migration.examples.nlq_cookbook;

import java.util.List;
import java.util.Map;
import org.gbasic.migration.stdlib.Nlq;

import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.catalog;
import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.column;
import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.join;
import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.sample;
import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.table;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class Example04TheValuesAColumnHolds {
    private Example04TheValuesAColumnHolds() {}

    public static void main(String[] args) {
        var cat = catalog(List.of(table("trading", "deal")),
                List.of(column("trading", "deal", "deal_status"), column("trading", "deal", "deal_ref")));
        var samples = List.of(
                sample("trading", "deal", "deal_status", List.of("ACTIVE", "SETTLED", "CANCELLED")),
                sample("trading", "deal", "deal_ref", List.of("D-0001", "D-0002", "D-0000000917")));

        var vocab = Nlq.vocabulary(samples, Map.of("max_values", 5));
        for (var entry : vocab.entrySet()) {
            print(entry.getKey() + ": " + join(entry.getValue()));
        }

        var wide = Nlq.vocabulary(samples, Map.of("max_values", 2));
        print("");
        print("capped at 2 -- columns with a vocabulary: " + wide.size());

        var ex = Nlq.exemplars(samples, Map.of("min_distinct", 2));
        print("deal_ref looks like: " + ex.get("trading.deal.deal_ref"));

        String question = "how many deals are active?";
        var g = Nlq.ground(cat, question, Map.of());
        for (var c : Nlq.checkLiterals(g, vocab, question)) {
            print("");
            print("said '" + c.get("said") + "' but " + c.get("column") + " stores '" + c.get("means") + "'");
            print("why: " + c.get("why"));
        }
    }
}
