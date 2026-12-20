package org.gbasic.migration.examples.nlq_cookbook;

import java.io.PrintStream;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.stdlib.Nlq;

import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.catalog;
import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.column;
import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.sample;
import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.table;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class Example05ThePromptItBuilds {
    private Example05ThePromptItBuilds() {}

    private static final String QUESTION = "gross volume by counterparty for active deals";
    private static final String DIALECT = "SQLite SQL";

    public static void main(String[] args) {
        var inputs = inputs();
        var p = Nlq.prompt(inputs.grounding(), inputs.catalog(), inputs.vocabulary(), QUESTION,
                Map.of("dialect", DIALECT));

        print(p.get("system"));
        print("");
        print(p.get("user"));
        print("");
        print("about " + p.get("estimated_tokens") + " tokens, budget " + p.get("budget"));

        printBudgetRefusal(inputs, 20, System.out);
    }

    static void printBudgetRefusal(PromptInputs inputs, int budget, PrintStream out) {
        // examples/nlq_cookbook/05_the_prompt_it_builds.bas:31–36 resumes only this call.
        try {
            Nlq.prompt(inputs.grounding(), inputs.catalog(), inputs.vocabulary(), QUESTION,
                    Map.of("dialect", DIALECT, "budget_tokens", budget));
        } catch (IllegalArgumentException error) {
            print(out, "");
            print(out, "refused: " + error.getMessage());
        }
    }

    static PromptInputs inputs() {
        var cat = catalog(
                List.of(table("trading", "deal"), table("trading", "counterparty"), table("finance", "gl_entry")),
                List.of(column("trading", "deal", "deal_status"), column("trading", "deal", "ctp_id"),
                        column("trading", "deal", "gross_vol_mmbtu"), column("trading", "counterparty", "ctp_id"),
                        column("trading", "counterparty", "name"), column("finance", "gl_entry", "amount")));
        var vocab = Nlq.vocabulary(
                List.of(sample("trading", "deal", "deal_status", List.of("ACTIVE", "SETTLED"))), Map.of());
        return new PromptInputs(cat, vocab, Nlq.ground(cat, QUESTION, Map.of("limit", 2)));
    }

    record PromptInputs(Map<String, List<Map<String, String>>> catalog, Map<String, Object> vocabulary,
                        Map<String, Object> grounding) {}
}
