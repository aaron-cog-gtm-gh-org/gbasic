package org.gbasic.migration.examples.nlq_cookbook;

import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.stdlib.Nlq;

import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.catalog;
import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.column;
import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.join;
import static org.gbasic.migration.examples.nlq_cookbook.NlqCookbookData.table;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class Example06ReadingTheAnswerBack {
    private Example06ReadingTheAnswerBack() {}

    private static final String QUESTION = "total gross volume of active deals";
    static final String SQL = "select sum(gross_vol_mmbtu) from trading.deal where deal_status = 'ACTIVE'";

    public static void main(String[] args) {
        var p = plan();
        print("planned: " + join(p.get("tables")));

        var r = Nlq.interpret(p, "```sql\n" + SQL + "\n```", Map.of());
        print("ok:  " + r.get("ok"));
        print("sql: " + r.get("sql"));

        var bad = Nlq.interpret(p, "select sum(gross_vol_mmbtu) from archive.deal_2015", Map.of());
        printProblems("off-plan", bad);

        var writes = Nlq.interpret(p, "delete from trading.deal where deal_status = 'ACTIVE'", Map.of());
        printProblems("a write", writes);

        var answer = Nlq.settle(r, List.of(Map.of("total", GbNumber.parse("41250.5"))));
        print("");
        print("answer: " + format(answer.get("value")) + " (" + answer.get("column") + "), from "
                + answer.get("row_count") + " row");
        print("asked:  " + answer.get("question"));
        print("by:     " + answer.get("sql"));
    }

    static Map<String, Object> plan() {
        var cat = catalog(List.of(table("trading", "deal"), table("archive", "deal_2015")),
                List.of(column("trading", "deal", "deal_status"), column("trading", "deal", "gross_vol_mmbtu"),
                        column("archive", "deal_2015", "gross_vol_mmbtu")));
        return Nlq.plan(cat, Map.of(), QUESTION, Map.of("limit", 1, "dialect", "SQLite SQL"));
    }

    private static void printProblems(String label, Map<String, Object> reading) {
        print("");
        print(label + " -- ok: " + reading.get("ok"));
        for (Object problem : (List<?>) reading.get("problems")) {
            var pr = (Map<?, ?>) problem;
            print("  " + pr.get("kind") + " (" + pr.get("detail") + "): " + pr.get("why"));
        }
    }
}
