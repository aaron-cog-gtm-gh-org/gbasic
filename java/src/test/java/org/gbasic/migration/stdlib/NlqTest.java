package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NlqTest {
    @Test
    void termsAreDeduplicatedAfterSingularization() {
        assertEquals(List.of("account", "client"), Nlq.terms("accounts account client clients accounts"));
    }

    private static final String ACCOUNT_QUESTION = "How many accounts are active?";
    private static final String SQL = "SELECT COUNT(*) FROM retail_banking.account";

    @Test
    void v1TermsAndDirectSynonyms() {
        assertEquals("how", Nlq.stopwords().get(0));
        assertEquals("number", Nlq.stopwords().get(Nlq.stopwords().size() - 1));
        assertEquals(List.of("category", "class", "address", "grass", "gas", "as", "total", "net", "nchen",
                        "bc", "a1", "123", "tat"),
                Nlq.terms("CATEGORIES Classes addresses grass gas as as TOTAL Net MÜNCHEN ÅBC A1 A1 123 _ État"));
        assertEquals(List.of(), Nlq.terms("How many are there? A é 4."));
        assertEquals(List.of("i̇stanbul", "kelvin", "harp"), Nlq.terms("İstanbul Kelvin ẞharp"));
        var g = Nlq.ground(cat(List.of(table("", "accounts")), List.of()), "clients futures", Map.of(
                "synonyms", Map.of("client", List.of("Accounts", "Accounts", "by"), "account", List.of("indirect"))));
        assertEquals(List.of("client", "account", "by", "future"), g.get("terms"));
        assertEquals(List.of("future"), g.get("unresolved"));
        assertEquals(List.of("accounts"), g.get("tables"));
    }

    @Test
    void v1RankEvidenceCollapseAndTies() {
        var catalog = cat(List.of(table("sales", "balance_002"), table("other", "balance"),
                        table("sales", "balance"), table("sales", "balance_003"), table("sales", "balance_daily"),
                        table("else", "unused")),
                List.of(col("sales", "balance", "balance"), col("sales", "balance", "gross_balance")));
        var g = Nlq.ground(catalog, "sales balances gross unresolved", Map.of("limit", 1, "near_misses", 1));
        assertEquals(List.of("tables", "ambiguous", "alternatives", "detail", "near_misses", "siblings",
                "near_detail", "unresolved", "terms", "search"), List.copyOf(g.keySet()));
        assertEquals(List.of("sales.balance"), g.get("tables"));
        assertEquals(List.of("sales.balance_daily"), g.get("near_misses"));
        assertEquals(Map.of("sales.balance", List.of("sales.balance_002", "sales.balance_003")), g.get("siblings"));
        assertEquals(List.of("unresolved"), g.get("unresolved"));
        assertEquals(Map.of("width", 6, "matched", 5, "limit", 1, "cut", 8, "cut_tied", false), g.get("search"));
        var detail = map(list(g.get("detail")).get(0));
        assertEquals(List.of("id", "score", "why", "columns"), List.copyOf(detail.keySet()));
        assertEquals(List.of(
                hit("sale", "schema", "sales"), hit("balance", "table", "sales.balance"),
                hit("balance", "column", "sales.balance.balance"), hit("balance", "column", "sales.balance.gross_balance"),
                hit("gross", "column", "sales.balance.gross_balance")), detail.get("why"));
        assertEquals(List.of("balance", "gross_balance"), detail.get("columns"));
        var open = Nlq.ground(catalog, "sales balances", Map.of("limit", 2, "near_misses", 2, "collapse_siblings", false));
        assertEquals(List.of("sales.balance", "sales.balance_002"), open.get("tables"));
        assertEquals(List.of("sales.balance_003", "sales.balance_daily"), open.get("near_misses"));
        assertEquals(Map.of(), open.get("siblings"));
        assertEquals(true, map(open.get("search")).get("cut_tied"));
        assertEquals(List.of("sales.balance"), Nlq.ground(catalog, "sales balances", Map.of("limit", .5)).get("tables"));
        assertEquals(List.of("sales.balance", "sales.balance_daily"), Nlq.ground(catalog, "sales balances",
                Map.of("limit", GbNumber.parse("1.0000000000000001"))).get("tables"));
        refusal("array index out of range", () -> Nlq.ground(catalog, "balances", Map.of("limit", 0)));
    }

    @Test
    void v2ValueVocabularyExemplarsAndLiterals() {
        List<?> samples = List.of(
                row("schema", "", "table", "account", "column", "status", "values", List.of("OPEN", "Closed", "OPEN")),
                row("schema", "", "table", "account", "column", "status", "value", "Open"),
                row("schema", "", "table", "account", "column", "format", "values", List.of(12, "0005", "0006")),
                row("schema", "", "table", "account", "column", "single", "values", List.of(UNKNOWN, UNKNOWN)),
                row("schema", "", "table", "account", "column", "empty", "values", List.of()));
        var vocab = Nlq.vocabulary(samples, NOTHING);
        assertEquals(List.of("account.status", "account.format", "account.single", "account.empty"), List.copyOf(vocab.keySet()));
        assertEquals(List.of("OPEN", "Closed", "Open"), vocab.get("account.status"));
        assertEquals(List.of("12", "0005", "0006"), vocab.get("account.format"));
        assertEquals(List.of("unknown"), vocab.get("account.single"));
        assertFalse(Nlq.vocabulary(samples, Map.of("max_values", 2)).containsKey("account.status"));
        assertEquals(Map.of("account.empty", List.of()), Nlq.vocabulary(samples, Map.of("max_values", 0)));
        assertEquals(Map.of("account.status", "Closed", "account.format", "0005"), Nlq.exemplars(samples, UNKNOWN));
        assertEquals(Map.of(), Nlq.exemplars(samples, Map.of("min_distinct", 4)));
        Object g = Map.of("tables", List.of("account"));
        assertEquals(List.of(Map.of("column", "account.status", "said", "open", "means", "OPEN",
                        "why", "the question's wording differs in case from the stored value")),
                Nlq.checkLiterals(g, vocab, "Which accounts are open?"));
        assertEquals(List.of(), Nlq.checkLiterals(g, Map.of("account.status", List.of("OPEN", "open"),
                "other.status", List.of("OPEN")), "open"));
        assertEquals(Map.of(), Nlq.vocabulary(List.of(), Map.of()));
        assertEquals(Map.of(), Nlq.exemplars(List.of(), Map.of()));
    }

    @Test
    void v3SourcePipelineStdout() throws IOException {
        // tests/run_nlq.sh:54-71 -> tests/nlq/nlq_test.bas:219-237
        GoldenTestSupport.assertStdoutAgainst(repo().resolve("java/src/test/resources/nlq-pipeline.stdout"), args -> {
            var p = accountPlan();
            var r = Nlq.interpret(p, "```sql\n" + SQL + "\n```", Map.of());
            var a = Nlq.settle(r, List.of(Map.of("n", 42)));
            GbPrint.print(p);
            GbPrint.print(r);
            GbPrint.print(a);
        });
    }

    @Test
    void v3PromptSectionsBudgetAndKey() {
        var g = Nlq.ground(accountCatalog(), ACCOUNT_QUESTION, Map.of("limit", 4));
        Map<String, Object> opts = row("dialect", "SQLite SQL", "exemplars", row("retail_banking.account.balance", "00042"),
                "notes", row("retail_banking.account", "live ledger", "retail_banking.account.balance", "unit: cents",
                        "else.balance", "not visible"));
        var prompt = Nlq.prompt(g, accountCatalog(), accountVocab(), ACCOUNT_QUESTION, opts);
        assertTrue(((String) prompt.get("system")).startsWith("You write one SQLite SQL SELECT"));
        assertEquals("Tables:\nretail_banking.account(status, balance)"
                        + "\nColumn values:\nretail_banking.account.status in (ACTIVE, CLOSED)"
                        + "\nColumn formats:\nretail_banking.account.balance looks like 00042"
                        + "\nWhat the columns mean:\nretail_banking.account: live ledger\nretail_banking.account.balance: unit: cents"
                        + "\n\nQuestion: " + ACCOUNT_QUESTION, prompt.get("user"));
        assertEquals(List.of("system", "user", "estimated_tokens", "budget", "tables"), List.copyOf(prompt.keySet()));
        refusal("nlq.prompt: this prompt is about 144 tokens against a budget of 20 -- narrow the grounding "
                        + "(limit is 4, 1 tables selected). Sending it would be truncated silently, "
                        + "and it is the SCHEMA that would be dropped, not the question",
                () -> Nlq.prompt(g, accountCatalog(), accountVocab(), ACCOUNT_QUESTION, Map.of("budget_tokens", 20)));
        assertEquals(144L, Nlq.prompt(g, accountCatalog(), accountVocab(), ACCOUNT_QUESTION, Map.of("budget_tokens", 144)).get("estimated_tokens"));
        refusal("nlq.prompt: this prompt is about 144 tokens against a budget of 143.99999999999999 -- narrow the grounding "
                        + "(limit is 4, 1 tables selected). Sending it would be truncated silently, "
                        + "and it is the SCHEMA that would be dropped, not the question",
                () -> Nlq.prompt(g, accountCatalog(), accountVocab(), ACCOUNT_QUESTION,
                        Map.of("budget_tokens", GbNumber.parse("143.99999999999999"))));
        refusal("division by zero", () -> Nlq.prompt(g, accountCatalog(), accountVocab(), ACCOUNT_QUESTION, Map.of("chars_per_token", 0)));
        refusal("join's element 0 is nothing, which has no text; give a missing value one first, as in default(x, \"\")",
                () -> Nlq.prompt(g, accountCatalog(), Map.of("retail_banking.account.status", List.of(NOTHING)),
                        ACCOUNT_QUESTION, Map.of()));
        assertEquals("Tables:\nother()\n\nQuestion: x", Nlq.prompt(Map.of("tables", List.of("other")), accountCatalog(),
                Map.of(), "x", Map.of()).get("user"));
        assertEquals("4310a459", accountPlan().get("key"));
        assertEquals(accountPlan().get("key"), Nlq.plan(accountCatalog(), accountVocab(), ACCOUNT_QUESTION, opts).get("key"));
        var reversed = cat(List.of(table("retail_banking", "account")), List.of(col("retail_banking", "account", "balance"),
                col("retail_banking", "account", "status")));
        assertEquals(accountPlan().get("key"), Nlq.plan(reversed, accountVocab(), ACCOUNT_QUESTION, Map.of()).get("key"));
        assertNotEquals(accountPlan().get("key"), Nlq.plan(cat(List.of(table("retail_banking", "account")), List.of()),
                accountVocab(), ACCOUNT_QUESTION, Map.of()).get("key"));
        assertNotEquals(accountPlan().get("key"), Nlq.plan(accountCatalog(), Map.of(), ACCOUNT_QUESTION, Map.of()).get("key"));
        assertNotEquals(accountPlan().get("key"), Nlq.plan(accountCatalog(), accountVocab(), ACCOUNT_QUESTION,
                Map.of("synonyms", Map.of("active", List.of("open")))).get("key"));
        assertEquals("8ff6a893", Nlq.plan(cat(List.of(table("café", "account")), List.of(col("café", "account", "état"))),
                Map.of(), "account", Map.of()).get("key"));
    }

    @Test
    void v3InterpretAndSettleDataEdges() {
        var p = accountPlan();
        var reading = Nlq.interpret(p, " \r\n" + SQL + "  \n", NOTHING);
        assertEquals(SQL, reading.get("sql"));
        assertEquals(true, reading.get("ok"));
        assertEquals(false, Nlq.interpret(p, "```sql", Map.of()).get("ok"));
        assertEquals(SQL, Nlq.interpret(p, "```sql\n" + SQL, Map.of()).get("sql"));
        var empty = Nlq.settle(reading, List.of());
        assertSame(UNKNOWN, empty.get("value"));
        assertEquals("", empty.get("column"));
        assertEquals(0, empty.get("row_count"));
        assertSame(UNKNOWN, Nlq.settle(reading, List.of(Map.of())).get("value"));
        assertSame(NOTHING, Nlq.settle(reading, List.of(row("n", NOTHING, "z", 9), Map.of("n", 6))).get("value"));
        GbNumber original = GbNumber.parse("900719925474099.3");
        var result = Nlq.settle(reading, List.of(row("", 7, "n", original, "z", 9)));
        assertSame(original, result.get("value"));
        assertEquals("n", result.get("column"));
        assertEquals(SQL, result.get("sql"));
        refusal("nlq.settle: this reading was refused; there is no answer to settle",
                () -> Nlq.settle(Nlq.interpret(p, "SELECT * FROM other", Map.of()), List.of()));
    }

    @Test
    void v4LexicalSqlDiagnostics() {
        Object g = Map.of("tables", List.of("Trading.Deal", "warehouse.stg_deal"));
        assertEquals(List.of(), Nlq.checkSql("SELECT COUNT(*) FROM WAREHOUSE.STG_DEAL", g, Map.of()));
        assertEquals(List.of(), Nlq.checkSql("SELECT 1", g, Map.of()));
        var unnamed = Nlq.checkSql("SELECT * FROM archive.deal_2015 JOIN trading.deal d ON d.id = 1", g, Map.of());
        assertEquals(List.of(Map.of("kind", "ungrounded_table", "detail", "archive.deal_2015",
                "why", "the grounding never surfaced it; the query names a table nobody offered, which runs if the name happens to exist")), unnamed);
        assertEquals(List.of(), Nlq.checkSql("SELECT 1 FROM archive.deal_2015", g, Map.of("allow", List.of("ARCHIVE.DEAL_2015"))));
        var bad = Nlq.checkSql("DELETE FROM trading.deal; UPDATE archive.deal_2015 SET n = 0", g, Map.of());
        assertEquals(List.of("not_read_only", "not_read_only", "not_a_query"), bad.stream().map(x -> x.get("kind")).toList());
        assertEquals(List.of("update", "delete", ""), bad.stream().map(x -> x.get("detail")).toList());
        assertEquals(List.of("kind", "detail", "why"), List.copyOf(bad.get(0).keySet()));
        assertEquals(List.of("a", "b"), Nlq.checkSql("SELECT * FROM a JOIN b ON b.id = a.id JOIN b b2 ON b.id = b2.id",
                Map.of("tables", List.of()), Map.of()).stream().map(x -> x.get("detail")).toList());
    }

    @Test
    void v5DiscoveryConversionAndDeclaredOptions() {
        var notes = row("db.dbo.orders", row("synonyms", List.of("Purchases", "PURCHASES"), "means", "paid orders"),
                "db.dbo.orders.amount", row("unit", "cents"),
                "orders_archive", row("derived_from", "db.dbo.orders", "synonyms", List.of("Purchases")),
                "", row("not_modelled", List.of("job")));
        var raw = row("tables", row("db.dbo.orders", 10, "orders_archive", false),
                "columns", row("db.dbo.orders.amount", Map.of(), "orders_archive.amount", 5, "bare", NOTHING), "notes", notes);
        var catalog = Nlq.fromDiscovery(raw);
        assertEquals(List.of("tables", "columns", "notes"), List.copyOf(catalog.keySet()));
        assertEquals(List.of(table("db.dbo", "orders"), table("", "orders_archive")), catalog.get("tables"));
        assertEquals(List.of(col("db.dbo", "orders", "amount"), col("", "orders_archive", "amount"), col("", "", "bare")), catalog.get("columns"));
        var lifted = Nlq.optionsFrom(catalog, Map.of("limit", 4));
        assertEquals(List.of("limit", "synonyms", "notes", "derived_from", "not_modelled"), List.copyOf(lifted.keySet()));
        assertEquals(Map.of("purchas", List.of("order", "archive")), lifted.get("synonyms"));
        assertEquals(Map.of("db.dbo.orders", "paid orders", "db.dbo.orders.amount", "unit: cents"), lifted.get("notes"));
        assertEquals(Map.of("orders_archive", "db.dbo.orders"), lifted.get("derived_from"));
        assertEquals(List.of("job"), lifted.get("not_modelled"));
        assertEquals(List.of("sla"), Nlq.optionsFrom(catalog, Map.of("not_modelled", List.of("sla"))).get("not_modelled"));
        assertEquals(Map.of(), Nlq.optionsFrom(catalog, Map.of("synonyms", Map.of())).get("synonyms"));
        assertEquals(Map.of("limit", 2), Nlq.optionsFrom(accountCatalog(), Map.of("limit", 2)));
        assertEquals(Map.of(), Nlq.optionsFrom(Map.of("notes", Map.of()), Map.of()));
        notes.clear();
        assertFalse(map(catalog.get("notes")).isEmpty());
        assertTrue(Nlq.checkCatalog(catalog));
    }

    @Test
    void v6AmbiguitiesLineagesAndRefusals() {
        var twin = cat(List.of(table("load_2", "notes"), table("load_1", "notes"), table("load_3", "notes")), List.of());
        var g = Nlq.ground(twin, "notes jobs", Map.of("not_modelled", List.of("JOBS", "job")));
        var ambiguous = list(g.get("ambiguous")).stream().map(NlqTest::map).toList();
        assertEquals(List.of("same_name_different_schema", "not_in_the_catalog"), ambiguous.stream().map(x -> x.get("kind")).toList());
        assertEquals(List.of("load_1.notes", "load_2.notes", "load_3.notes"), ambiguous.get(0).get("candidates"));
        assertEquals(List.of("job"), ambiguous.get(1).get("candidates"));
        assertTrue(Nlq.checkAnswerable(Nlq.ground(twin, "load_1 notes", Map.of())));
        var p = Nlq.plan(twin, Map.of(), "notes", Map.of());
        assertEquals(List.of("ok", "refused_because", "grounding", "question", "key", "estimated_tokens", "tables"), List.copyOf(p.keySet()));
        assertEquals(false, p.get("ok"));
        assertEquals("", p.get("key"));
        refusal("nlq.interpret: this plan was refused; there is nothing to interpret", () -> Nlq.interpret(p, SQL, Map.of()));
        refusal("nlq: this question cannot be answered from the catalog alone -- same_name_different_schema: "
                        + "load_1.notes, load_2.notes, load_3.notes (these schemas differ only by a number, "
                        + "so the catalog does not say which is live; ranking one would be a guess)",
                () -> Nlq.checkAnswerable(g));
        var missing = Nlq.plan(twin, Map.of(), "job", Map.of());
        assertEquals("nothing_grounded", map(list(missing.get("refused_because")).get(0)).get("kind"));
        assertEquals(List.of("job"), map(list(missing.get("refused_because")).get(0)).get("candidates"));
        refusal("nlq: nothing in this catalog matches the question", () -> Nlq.checkAnswerable(missing.get("grounding")));
        var lineage = cat(List.of(table("trading", "deal"), table("warehouse", "fact_volume"), table("emea", "deal")),
                List.of(col("trading", "deal", "gross_vol_mmbtu"), col("warehouse", "fact_volume", "gross_vol_mmbtu"),
                        col("emea", "deal", "gross_vol_mmbtu")));
        String question = "total gross_vol_mmbtu";
        var connected = Nlq.ground(lineage, question, Map.of("derived_from",
                Map.of("warehouse.fact_volume", List.of("staging.one", "dead"),
                        "staging.one", List.of("warehouse.fact_volume", "trading.deal"))));
        var alts = list(connected.get("alternatives"));
        assertEquals(1, alts.size());
        assertEquals(List.of("warehouse.fact_volume", "trading.deal"), map(alts.get(0)).get("candidates"));
        assertEquals("gross, vol, mmbtu", map(alts.get(0)).get("measure"));
        assertEquals(List.of(), Nlq.ground(lineage, question, Map.of()).get("alternatives"));
        assertTrue(Nlq.checkAnswerable(connected));
        assertEquals(List.of(), Nlq.ground(cat(List.of(table("", "job")), List.of()), "jobs",
                Map.of("not_modelled", List.of("job"))).get("ambiguous"));
        Map<String, Object> chain = row("warehouse.fact_volume", "n0");
        for (int i = 0; i < 11; i++) chain.put("n" + i, "n" + (i + 1));
        chain.put("n11", "trading.deal");
        assertEquals(List.of(), Nlq.ground(lineage, question, Map.of("derived_from", chain)).get("alternatives"));
        chain.put("n10", "trading.deal");
        assertEquals(1, list(Nlq.ground(lineage, question, Map.of("derived_from", chain)).get("alternatives")).size());
    }

    @Test
    void v6ValidationOrderAndRuntimeErrors() {
        var catalog = accountCatalog();
        refusal("nlq: a catalog is a record of { tables, columns }", () -> Nlq.checkCatalog(List.of()));
        refusal("nlq: this catalog has no 'columns' -- `nlq.from_discovery` converts one from `discovery.scan`",
                () -> Nlq.ground(Map.of("tables", List.of()), "account", Map.of("bad", 1)));
        refusal("nlq: a catalog's 'tables' must be an array of rows; a catalog from `discovery.scan` "
                        + "keys its objects by id, and `nlq.from_discovery` converts it",
                () -> Nlq.checkCatalog(Map.of("tables", Map.of(), "columns", List.of())));
        refusal("nlq.from_discovery expects a catalog from discovery.scan or discovery.estate", () -> Nlq.fromDiscovery(Map.of("tables", Map.of())));
        refusal("keys: argument must be a record", () -> Nlq.fromDiscovery(Map.of("tables", List.of(), "columns", Map.of())));
        refusal("nlq.ground: unknown option 'limti' (known: limit, near_misses, synonyms, derived_from, collapse_siblings, not_modelled, notes)",
                () -> Nlq.ground(catalog, "accounts", Map.of("limti", 4)));
        refusal("nlq.plan expects an options record", () -> Nlq.plan(NOTHING, Map.of(), "account", ""));
        refusal("nlq.ground: this question has no term a schema could match", () -> Nlq.ground(catalog, "how many", Map.of()));
        refusal("nlq.ground: `synonyms` is a record of term -> array of terms",
                () -> Nlq.ground(catalog, "accounts", Map.of("synonyms", NOTHING)));
        refusal("nlq.ground: synonyms['account'] must be an array of terms",
                () -> Nlq.ground(catalog, "accounts", Map.of("synonyms", Map.of("account", "deals"))));
        refusal("nlq: `derived_from` is a record of object -> the object it is built from",
                () -> Nlq.ground(catalog, "accounts", Map.of("derived_from", List.of())));
        refusal("nlq: `not_modelled` is an array of terms the catalog does not hold",
                () -> Nlq.ground(catalog, "accounts", Map.of("not_modelled", Map.of())));
        refusal("unknown record field: schema", () -> Nlq.ground(cat(List.of(Map.of()), List.of()), "accounts", Map.of()));
        refusal("indexing a record expected string but got number", () -> Nlq.ground(
                cat(List.of(), List.of(Map.of("schema", "", "table", 3, "column", "status"))), "accounts", Map.of()));
        refusal("unknown cannot be used as a condition", () -> Nlq.ground(catalog, "accounts", Map.of("limit", UNKNOWN)));
        refusal("unknown and nothing support only = and !=", () -> Nlq.ground(catalog, "accounts", Map.of("limit", NOTHING)));
        refusal("nlq.check_answerable expects a grounding from nlq.ground", () -> Nlq.checkAnswerable(Map.of()));
        refusal("lower expects a string", () -> Nlq.checkSql(42, Map.of("tables", List.of()), NOTHING));
        refusal("arithmetic operator '/' expected number but got boolean",
                () -> Nlq.prompt(Map.of("tables", List.of()), catalog, Map.of(), "x", Map.of("chars_per_token", true)));
    }

    @Test
    void v7EstateRecallSynonymsAndCrowdingMatchNativeSuite() throws Exception {
        var demo = map(estate("demo"));
        Object catalog = cat(list(demo.get("tables")), list(demo.get("columns")));
        var syn = Map.of("report", List.of("rpt"), "general", List.of("gl"), "ledger", List.of("gl"),
                "staged", List.of("stg"), "net", List.of("net"), "counterparty", List.of("ctp"));
        assertEquals(List.of(13, 124), recall(catalog, list(demo.get("questions")), Map.of(), false));
        assertEquals(List.of(14, 128), recall(catalog, list(demo.get("questions")), Map.of("synonyms", syn), false));
        var bank = map(estate("bank"));
        assertEquals(List.of(7, 40), recall(cat(list(bank.get("tables")), list(bank.get("columns"))),
                list(bank.get("questions")), Map.of(), false));
        var enterprise = map(estate("enterprise"));
        Object large = cat(list(enterprise.get("objects")), list(enterprise.get("columns")));
        assertEquals(10, recall(large, list(enterprise.get("questions")), Map.of("collapse_siblings", false), true).get(0));
        assertEquals(12, recall(large, list(enterprise.get("questions")), Map.of(), true).get(0));
    }

    private static Object estate(String name) throws Exception {
        return PersistJson.decode(Files.readAllBytes(repo().resolve("tests/nlq/estate_" + name + ".json")));
    }

    private static List<Integer> recall(Object catalog, List<?> questions, Object options, boolean answerableOnly) {
        int hits = 0, total = 0;
        for (Object item : questions) {
            var q = map(item);
            if (answerableOnly && List.of("unanswerable", "ambiguous").contains(q.get("answer_kind"))) continue;
            var selected = list(Nlq.ground(catalog, q.get("text"), options).get("tables"));
            if (selected.containsAll(list(q.get("touches")))) hits++;
            total += selected.size();
        }
        return List.of(hits, total);
    }

    private static Map<String, Object> accountPlan() {
        return Nlq.plan(accountCatalog(), accountVocab(), ACCOUNT_QUESTION, Map.of("limit", 4));
    }

    private static Map<String, Object> accountCatalog() {
        return cat(List.of(table("retail_banking", "account")),
                List.of(col("retail_banking", "account", "status"), col("retail_banking", "account", "balance")));
    }

    private static Map<String, Object> accountVocab() {
        return Map.of("retail_banking.account.status", List.of("ACTIVE", "CLOSED"));
    }

    private static Map<String, Object> cat(List<?> tables, List<?> columns) {
        return row("tables", tables, "columns", columns);
    }

    private static Map<String, Object> table(String schema, String name) {
        return row("schema", schema, "table", name);
    }

    private static Map<String, Object> col(String schema, String table, String column) {
        return row("schema", schema, "table", table, "column", column);
    }

    private static Map<String, Object> hit(String term, String on, String what) {
        return row("term", term, "on", on, "what", what);
    }

    private static Map<String, Object> row(Object... pairs) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) result.put((String) pairs[i], pairs[i + 1]);
        return result;
    }

    private static List<?> list(Object value) {
        return (List<?>) value;
    }

    private static Map<?, ?> map(Object value) {
        return (Map<?, ?>) value;
    }

    private static Path repo() {
        return Path.of(System.getProperty("gbasic.repo.root"));
    }

    private static void refusal(String expected, Supplier<?> operation) {
        assertEquals(expected, assertThrows(IllegalArgumentException.class, operation::get).getMessage());
    }
}
