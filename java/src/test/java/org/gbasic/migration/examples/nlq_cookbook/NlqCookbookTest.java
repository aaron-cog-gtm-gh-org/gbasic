package org.gbasic.migration.examples.nlq_cookbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.stdlib.Nlq;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;

class NlqCookbookTest {
    private static final String SOURCE = "examples/nlq_cookbook/";

    @Test
    void example01V01() throws IOException {
        GoldenTestSupport.assertStdout(SOURCE + "01_a_first_grounding.bas", Example01AFirstGrounding::main);
    }

    @Test
    void example02V01() throws IOException {
        GoldenTestSupport.assertStdout(SOURCE + "02_a_word_the_schema_never_heard.bas", Example02AWordTheSchemaNeverHeard::main);
    }

    @Test
    void example03V01() throws IOException {
        GoldenTestSupport.assertStdout(SOURCE + "03_when_it_refuses.bas", Example03WhenItRefuses::main);
    }

    @Test
    void example04V01() throws IOException {
        GoldenTestSupport.assertStdout(SOURCE + "04_the_values_a_column_holds.bas", Example04TheValuesAColumnHolds::main);
    }

    @Test
    void example05V01() throws IOException {
        GoldenTestSupport.assertStdout(SOURCE + "05_the_prompt_it_builds.bas", Example05ThePromptItBuilds::main);
    }

    @Test
    void example06V01() throws IOException {
        GoldenTestSupport.assertStdout(SOURCE + "06_reading_the_answer_back.bas", Example06ReadingTheAnswerBack::main);
    }

    @Test
    void example07V01() throws IOException {
        GoldenTestSupport.assertStdout(SOURCE + "07_the_cache_key.bas", Example07TheCacheKey::main);
    }

    @Test
    void example05V02BudgetBoundary() {
        // 05_the_prompt_it_builds.bas:31–36; stdlib/nlq.bas:374–380.
        var inputs = Example05ThePromptItBuilds.inputs();
        assertEquals("", budgetOutput(inputs, 166));
        assertEquals("\nrefused: nlq.prompt: this prompt is about 166 tokens against a budget of 165"
                + " -- narrow the grounding (limit is 2, 2 tables selected). Sending it would be truncated silently,"
                + " and it is the SCHEMA that would be dropped, not the question\n", budgetOutput(inputs, 165));
    }

    private static String budgetOutput(Example05ThePromptItBuilds.PromptInputs inputs, int limit) {
        var out = new ByteArrayOutputStream();
        try (var capture = new PrintStream(out, true, StandardCharsets.UTF_8)) {
            Example05ThePromptItBuilds.printBudgetRefusal(inputs, limit, capture);
        }
        return out.toString(StandardCharsets.UTF_8);
    }

    @Test
    void example06V02NoRowsKeepProvenance() {
        // 06_reading_the_answer_back.bas:43–47; stdlib/nlq.bas:698–713.
        String sql = Example06ReadingTheAnswerBack.SQL;
        var reading = Nlq.interpret(Example06ReadingTheAnswerBack.plan(), sql, Map.of());
        assertEquals(Map.of("value", UNKNOWN, "column", "", "row_count", 0, "sql", sql,
                "tables", List.of("trading.deal"), "question", "total gross volume of active deals",
                "key", "bd7806f7"), Nlq.settle(reading, List.of()));
    }

    @Test
    void example07V02UnrelatedImportPreservesBaseCatalog() {
        // 07_the_cache_key.bas:19–22; changing the copy does not change the original.
        var cat = Example07TheCacheKey.baseCatalog();
        var more = Example07TheCacheKey.withUnrelatedTable(cat);
        assertEquals(List.of(Map.of("schema", "trading", "table", "deal")), cat.get("tables"));
        assertEquals(List.of(
                Map.of("schema", "trading", "table", "deal", "column", "deal_status"),
                Map.of("schema", "trading", "table", "deal", "column", "gross_vol_mmbtu")), cat.get("columns"));
        assertEquals(Map.of("schema", "finance", "table", "gl_entry"), more.get("tables").get(1));
        assertEquals(Map.of("schema", "finance", "table", "gl_entry", "column", "amount"),
                more.get("columns").get(2));
    }
}
