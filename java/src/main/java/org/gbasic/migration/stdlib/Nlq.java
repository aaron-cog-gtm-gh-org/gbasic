package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbNumber.Order;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.stdlib.NlqValues.*;

public final class Nlq {
    private static final List<String> STOPWORDS = List.of("how", "many", "much", "what", "which", "who", "when", "where",
            "is", "are", "was", "were", "be", "been", "has", "have", "had", "do", "does", "did", "the", "a", "an", "of",
            "in", "on", "at", "to", "for", "from", "by", "with", "and", "or", "that", "this", "there", "their", "its",
            "it", "we", "our", "us", "you", "all", "any", "each", "per", "across", "whole", "show", "me", "list",
            "give", "get", "find", "tell", "count", "number");
    private static final List<String> PLAN_OPTIONS = List.of("limit", "near_misses", "synonyms", "budget_tokens",
            "chars_per_token", "dialect", "exemplars", "derived_from", "not_modelled", "collapse_siblings", "notes");
    private static final List<String> CATALOG_OPTIONS = List.of("limit", "near_misses", "budget_tokens",
            "chars_per_token", "dialect", "collapse_siblings", "synonyms", "derived_from", "not_modelled", "exemplars", "notes");
    private static final List<String> PROMPT_OPTIONS = List.of("budget_tokens", "chars_per_token", "dialect", "exemplars", "notes");
    private static final List<String> ALLOW_OPTIONS = List.of("allow");
    private static final List<String> MUTATIONS = List.of("insert", "update", "delete", "drop", "alter", "create",
            "truncate", "grant", "revoke", "merge");

    private Nlq() {}

    public static List<String> stopwords() {
        return STOPWORDS;
    }

    static String singular(String word) {
        int size = length(word);
        if (size > 3 && word.endsWith("ies")) return word.substring(0, word.length() - 3) + "y";
        if (size > 3 && word.endsWith("ses")) return word.substring(0, word.length() - 2);
        if (size > 3 && word.endsWith("s") && !word.endsWith("ss")) return word.substring(0, word.length() - 1);
        return word;
    }

    public static List<String> terms(Object input) {
        if (input instanceof List<?> list) {
            if (list.isEmpty()) return List.of();
            throw error("mid expects string, number, number");
        }
        if (!(input instanceof String text)) throw error("len expects string or array");
        StringBuilder cleaned = new StringBuilder(text.length());
        text.codePoints().forEach(cp -> {
            String letter = lower(new String(Character.toChars(cp)));
            cleaned.append((letter.compareTo("a") >= 0 && letter.compareTo("z") <= 0)
                    || (letter.compareTo("0") >= 0 && letter.compareTo("9") <= 0) ? letter : " ");
        });
        List<String> result = new ArrayList<>();
        for (String word : cleaned.toString().split(" ")) {
            if (word.length() > 1 && !STOPWORDS.contains(word)) appendUnique(result, singular(word));
        }
        return List.copyOf(result);
    }

    private static boolean asciiWord(char c) {
        return c >= 'a' && c <= 'z' || c >= '0' && c <= '9';
    }

    public static Map<String, Object> vocabulary(Object rows, Object inputOptions) {
        var opts = options(inputOptions, List.of("max_values"), "nlq.vocabulary");
        Object cap = fallback(opts, "max_values", 25);
        Map<String, List<String>> groups = new LinkedHashMap<>();
        for (Object row : array(rows)) {
            String key = id(row) + "." + string(field(row, "column"));
            List<String> values = groups.computeIfAbsent(key, unused -> new ArrayList<>());
            for (Object raw : samples(row)) {
                String value = string(raw);
                if (!values.contains(value) && atMost(values.size(), cap)) values.add(value);
            }
        }
        Map<String, Object> result = rec();
        groups.forEach((key, values) -> {
            if (atMost(values.size(), cap)) result.put(key, values);
        });
        return output(result);
    }

    public static Map<String, Object> exemplars(Object rows, Object inputOptions) {
        var opts = options(inputOptions, List.of("min_distinct"), "nlq.exemplars");
        Object floor = fallback(opts, "min_distinct", 2);
        Map<String, List<String>> seen = new LinkedHashMap<>();
        Map<String, String> best = new LinkedHashMap<>();
        for (Object row : array(rows)) {
            String key = id(row) + "." + string(field(row, "column"));
            for (Object raw : samples(row)) {
                String value = string(raw);
                appendUnique(seen.computeIfAbsent(key, unused -> new ArrayList<>()), value);
                if (!best.containsKey(key) || length(value) > length(best.get(key))) best.put(key, value);
            }
        }
        Map<String, Object> result = rec();
        best.forEach((key, value) -> {
            Order order = compareCount(seen.get(key).size(), floor);
            if (order == Order.GREATER || order == Order.EQUAL) result.put(key, value);
        });
        return output(result);
    }

    private static List<?> samples(Object row) {
        return has(row, "values") ? array(field(row, "values")) : List.of(field(row, "value"));
    }

    private static boolean atMost(int count, Object cap) {
        Order order = compareCount(count, cap);
        return order == Order.LESS || order == Order.EQUAL;
    }

    public static List<Map<String, Object>> checkLiterals(Object grounding, Object vocab, Object question) {
        List<Map<String, Object>> result = new ArrayList<>();
        List<String> terms = terms(question);
        for (Object table : array(field(grounding, "tables"))) {
            for (String key : keys(vocab)) {
                if (!key.startsWith(string(table) + ".")) continue;
                var known = array(bracket(vocab, key));
                List<String> lowered = known.stream().map(NlqValues::lower).toList();
                for (String term : terms) {
                    int match = lowered.indexOf(term);
                    if (match >= 0 && !known.contains(term)) {
                        result.add(output(rec("column", key, "said", term, "means", known.get(match),
                                "why", "the question's wording differs in case from the stored value")));
                    }
                }
            }
        }
        return List.copyOf(result);
    }

    public static Map<String, Object> prompt(Object grounding, Object catalog, Object vocab, Object question, Object inputOptions) {
        var opts = options(inputOptions, PROMPT_OPTIONS, "nlq.prompt");
        Object examples = fallback(opts, "exemplars", Map.of()), notes = fallback(opts, "notes", Map.of());
        Object budget = fallback(opts, "budget_tokens", 3000), cpt = fallback(opts, "chars_per_token", 2.5);
        Object dialect = fallback(opts, "dialect", "standard SQL");
        Map<String, List<Object>> byTable = new LinkedHashMap<>();
        for (Object col : array(field(catalog, "columns"))) {
            byTable.computeIfAbsent(recordKey(tableId(col)), unused -> new ArrayList<>()).add(field(col, "column"));
        }
        List<?> tables = array(field(grounding, "tables"));
        List<String> lines = new ArrayList<>(), values = new ArrayList<>(), formats = new ArrayList<>(), meanings = new ArrayList<>();
        for (Object table : tables) {
            String id = recordKey(table);
            lines.add(id + "(" + join(byTable.getOrDefault(id, List.of()), ", ") + ")");
        }
        for (Object table : tables) {
            for (String key : keys(vocab)) if (key.startsWith(string(table) + ".")) {
                values.add(key + " in (" + join(bracket(vocab, key), ", ") + ")");
            }
        }
        for (Object table : tables) {
            for (String key : keys(examples)) if (key.startsWith(string(table) + ".")) {
                formats.add(key + " looks like " + string(bracket(examples, key)));
            }
        }
        for (Object table : tables) {
            for (String key : keys(notes)) if (key.equals(table) || key.startsWith(string(table) + ".")) {
                meanings.add(key + ": " + string(bracket(notes, key)));
            }
        }
        String system = "You write one " + string(dialect) + " SELECT statement that answers the question. "
                + "Use ONLY the tables and columns listed. Use the exact column values given. "
                + "Reply with SQL only: no markdown, no fence, no explanation.";
        String user = "Tables:\n" + String.join("\n", lines) + section("Column values", values)
                + section("Column formats", formats) + section("What the columns mean", meanings)
                + "\n\nQuestion: " + string(question);
        double ratio = arithmeticNumber(cpt, "/");
        if (ratio == 0) throw error("division by zero");
        double needed = (length(system) + (long) length(user)) / ratio;
        if (needed == Double.POSITIVE_INFINITY || needed >= 0x1p63) throw error("nlq.prompt: token estimate is out of range");
        long estimate = needed > 0 ? (long) Math.ceil(needed) : 0;
        if (compareCount(estimate, budget) == Order.GREATER) {
            throw error("nlq.prompt: this prompt is about " + estimate + " tokens against a budget of " + string(budget)
                    + " -- narrow the grounding (limit is " + string(field(field(grounding, "search"), "limit"))
                    + ", " + tables.size() + " tables selected). Sending it would be truncated silently, "
                    + "and it is the SCHEMA that would be dropped, not the question");
        }
        return output(rec("system", system, "user", user, "estimated_tokens", estimate, "budget", budget, "tables", tables));
    }

    private static String section(String label, List<String> lines) {
        return lines.isEmpty() ? "" : "\n" + label + ":\n" + String.join("\n", lines);
    }

    /** Reports the source's lexical checks; this is not a SQL execution or authorization boundary. */
    public static List<Map<String, Object>> checkSql(Object sql, Object grounding, Object inputOptions) {
        var opts = options(inputOptions, ALLOW_OPTIONS, "nlq.check_sql");
        Object extra = fallback(opts, "allow", List.of());
        String low = lower(sql);
        List<Map<String, Object>> problems = new ArrayList<>();
        for (String verb : MUTATIONS) {
            if (low.contains(verb + " ")) problems.add(problem("not_read_only", verb, "this statement would change the database"));
        }
        if (!low.contains("select")) problems.add(problem("not_a_query", "", "no select at all"));
        List<String> allowed = new ArrayList<>();
        for (Object item : array(field(grounding, "tables"))) allowed.add(lower(item));
        for (Object item : array(extra)) allowed.add(lower(item));
        for (String name : tablesNamed(low)) {
            if (!allowed.contains(name)) {
                problems.add(problem("ungrounded_table", name,
                        "the grounding never surfaced it; the query names a table nobody offered, which runs if the name happens to exist"));
            }
        }
        return List.copyOf(problems);
    }

    private static Map<String, Object> problem(String kind, String detail, String why) {
        return output(rec("kind", kind, "detail", detail, "why", why));
    }

    private static List<String> tablesNamed(String sql) {
        List<String> result = new ArrayList<>();
        for (String kw : List.of("from ", "join ")) {
            int from = 0;
            for (int guard = 0; guard < 64; guard++) {
                int match = sql.indexOf(kw, from);
                if (match < 0) break;
                from = match + kw.length();
                int end = from;
                while (end < sql.length()) {
                    char ch = sql.charAt(end);
                    if (!asciiWord(ch) && ch != '_' && ch != '.') break;
                    end++;
                }
                if (end > from) appendUnique(result, sql.substring(from, end));
            }
        }
        return result;
    }

    public static Map<String, Object> plan(Object catalog, Object vocab, Object question, Object inputOptions) {
        var opts = options(inputOptions, PLAN_OPTIONS, "nlq.plan");
        Object synonyms = fallback(opts, "synonyms", Map.of());
        var grounding = ground(catalog, question, rec("limit", fallback(opts, "limit", 8),
                "near_misses", fallback(opts, "near_misses", 3), "synonyms", synonyms,
                "derived_from", fallback(opts, "derived_from", Map.of()), "not_modelled", fallback(opts, "not_modelled", List.of()),
                "collapse_siblings", fallback(opts, "collapse_siblings", true)));
        List<?> ambiguous = array(field(grounding, "ambiguous")), tables = array(field(grounding, "tables"));
        if (!ambiguous.isEmpty()) return refused(grounding, question, ambiguous);
        if (tables.isEmpty()) {
            return refused(grounding, question, List.of(rec("kind", "nothing_grounded", "candidates", field(grounding, "unresolved"),
                    "why", "nothing in this catalog matches the question, so there is no schema to ask a model about; "
                            + "the words that reached nothing are named here")));
        }
        var p = prompt(grounding, catalog, vocab, question, rec("budget_tokens", fallback(opts, "budget_tokens", 3000),
                "chars_per_token", fallback(opts, "chars_per_token", 2.5), "dialect", fallback(opts, "dialect", "standard SQL"),
                "exemplars", fallback(opts, "exemplars", Map.of()), "notes", fallback(opts, "notes", Map.of())));
        return output(rec("ok", true, "refused_because", List.of(), "grounding", grounding, "question", question,
                "system", field(p, "system"), "user", field(p, "user"), "estimated_tokens", field(p, "estimated_tokens"),
                "tables", tables, "key", planKey(tables, catalog, vocab, question, synonyms)));
    }

    private static Map<String, Object> refused(Map<String, Object> grounding, Object question, Object reasons) {
        return output(rec("ok", false, "refused_because", reasons, "grounding", grounding, "question", question,
                "key", "", "estimated_tokens", 0, "tables", field(grounding, "tables")));
    }

    private static String planKey(List<?> tables, Object catalog, Object vocab, Object question, Object synonyms) {
        List<String> parts = new ArrayList<>();
        parts.add("q:" + String.join(" ", terms(question)));
        for (String table : sorted(tables.stream().map(NlqValues::string).toList())) {
            List<String> cols = new ArrayList<>();
            for (Object column : array(field(catalog, "columns"))) {
                if (id(column).equals(table)) cols.add(string(field(column, "column")));
            }
            parts.add("t:" + table + "(" + String.join(",", sorted(cols)) + ")");
            for (String key : sorted(keys(vocab))) {
                if (key.startsWith(table + ".")) parts.add("v:" + key + "=" + join(bracket(vocab, key), ","));
            }
        }
        for (String key : sorted(keys(synonyms))) parts.add("s:" + key + "=" + join(bracket(synonyms, key), ","));
        String text = String.join("|", parts);
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        int hash = 0x811c9dc5;
        int n = length(text);
        for (int i = 0; i < n; i++) hash = (hash ^ (bytes[i] & 0xff)) * 0x01000193;
        return String.format(Locale.ROOT, "%08x", hash);
    }

    public static Map<String, Object> interpret(Object plan, Object modelText, Object inputOptions) {
        var opts = options(inputOptions, ALLOW_OPTIONS, "nlq.interpret");
        if (!truth(field(plan, "ok"))) throw error("nlq.interpret: this plan was refused; there is nothing to interpret");
        String sql = stripFence(string(modelText));
        var problems = checkSql(sql, field(plan, "grounding"), rec("allow", fallback(opts, "allow", List.of())));
        return output(rec("ok", problems.isEmpty(), "sql", sql, "problems", problems, "tables", field(plan, "tables"),
                "question", field(plan, "question"), "key", field(plan, "key")));
    }

    private static String stripFence(String text) {
        String result = trim(text);
        if (result.startsWith("```")) {
            int line = result.indexOf('\n');
            if (line >= 0) result = result.substring(line + 1);
            int close = result.indexOf("```");
            if (close >= 0) result = result.substring(0, close);
        }
        return trim(result);
    }

    private static String trim(String value) {
        int from = 0, to = value.length();
        while (from < to && whitespace(value.charAt(from))) from++;
        while (to > from && whitespace(value.charAt(to - 1))) to--;
        return value.substring(from, to);
    }

    private static boolean whitespace(char ch) {
        return ch == ' ' || ch >= '\t' && ch <= '\r';
    }

    public static Map<String, Object> settle(Object reading, Object rows) {
        if (!truth(field(reading, "ok"))) throw error("nlq.settle: this reading was refused; there is no answer to settle");
        Object value = UNKNOWN;
        String column = "";
        int count = count(rows);
        if (count > 0) {
            Object first = index(rows, 0);
            for (String key : keys(first)) {
                if (column.isEmpty()) {
                    column = key;
                    value = bracket(first, key);
                }
            }
        }
        return output(rec("value", value, "column", column, "row_count", count, "sql", field(reading, "sql"),
                "tables", field(reading, "tables"), "question", field(reading, "question"), "key", field(reading, "key")));
    }

    public static Map<String, Object> optionsFrom(Object catalog, Object inputOptions) {
        var result = options(inputOptions, CATALOG_OPTIONS, "nlq.options_from");
        if (!has(catalog, "notes")) return output(result);
        Object notes = field(catalog, "notes");
        if (!result.containsKey("synonyms")) {
            Map<String, List<String>> synonyms = new LinkedHashMap<>();
            for (String id : keys(notes)) {
                Object note = bracket(notes, id);
                if (!has(note, "synonyms")) continue;
                for (Object raw : array(field(note, "synonyms"))) {
                    List<String> values = synonyms.computeIfAbsent(singular(lower(raw)), unused -> new ArrayList<>());
                    for (String term : NlqGrounding.identTerms(bare(id))) appendUnique(values, term);
                }
            }
            if (!synonyms.isEmpty()) result.put("synonyms", synonyms);
        }
        if (!result.containsKey("notes")) {
            Map<String, Object> meanings = rec();
            for (String id : keys(notes)) {
                Object note = bracket(notes, id);
                List<String> parts = new ArrayList<>();
                if (has(note, "means")) parts.add(string(field(note, "means")));
                if (has(note, "unit")) parts.add("unit: " + string(field(note, "unit")));
                if (!parts.isEmpty()) meanings.put(id, String.join("; ", parts));
            }
            if (!meanings.isEmpty()) result.put("notes", meanings);
        }
        if (!result.containsKey("derived_from")) {
            Map<String, Object> derived = rec();
            for (String id : keys(notes)) {
                Object note = bracket(notes, id);
                if (has(note, "derived_from")) derived.put(id, field(note, "derived_from"));
            }
            if (!derived.isEmpty()) result.put("derived_from", derived);
        }
        if (!result.containsKey("not_modelled") && has(notes, "")) {
            Object estate = bracket(notes, "");
            if (has(estate, "not_modelled")) result.put("not_modelled", field(estate, "not_modelled"));
        }
        return output(result);
    }

    public static boolean checkCatalog(Object catalog) {
        record(catalog, "nlq: a catalog is a record of { tables, columns }");
        for (String field : List.of("tables", "columns")) {
            if (!has(catalog, field)) {
                throw error("nlq: this catalog has no '" + field + "' -- `nlq.from_discovery` converts one from `discovery.scan`");
            }
            if (!(field(catalog, field) instanceof List<?>)) {
                throw error("nlq: a catalog's '" + field + "' must be an array of rows; a catalog from `discovery.scan` "
                        + "keys its objects by id, and `nlq.from_discovery` converts it");
            }
        }
        return true;
    }

    public static Map<String, Object> fromDiscovery(Object catalog) {
        if (!(catalog instanceof Map<?, ?>) || !has(catalog, "tables") || !has(catalog, "columns")) {
            throw error("nlq.from_discovery expects a catalog from discovery.scan or discovery.estate");
        }
        List<Map<String, Object>> tables = new ArrayList<>(), columns = new ArrayList<>();
        for (String id : keys(field(catalog, "tables"))) tables.add(rec("schema", prefix(splitId(id)), "table", bare(id)));
        for (String id : keys(field(catalog, "columns"))) {
            String owner = prefix(splitId(id));
            columns.add(rec("schema", prefix(splitId(owner)), "table", bare(owner), "column", bare(id)));
        }
        var result = rec("tables", tables, "columns", columns);
        if (has(catalog, "notes")) result.put("notes", field(catalog, "notes"));
        return output(result);
    }

    public static Map<String, Object> ground(Object catalog, Object question, Object inputOptions) {
        return NlqGrounding.ground(catalog, question, inputOptions);
    }

    public static boolean checkAnswerable(Object grounding) {
        if (!(grounding instanceof Map<?, ?>) || !has(grounding, "ambiguous")) {
            throw error("nlq.check_answerable expects a grounding from nlq.ground");
        }
        Object ambiguous = field(grounding, "ambiguous");
        if (count(ambiguous) > 0) {
            Object first = index(ambiguous, 0);
            throw error("nlq: this question cannot be answered from the catalog alone -- " + string(field(first, "kind"))
                    + ": " + join(field(first, "candidates"), ", ") + " (" + string(field(first, "why")) + ")");
        }
        if (count(field(grounding, "tables")) == 0) throw error("nlq: nothing in this catalog matches the question");
        return true;
    }
}
