package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbNumber.Order;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.stdlib.NlqValues.*;

final class NlqGrounding {
    private static final List<String> OPTIONS = List.of("limit", "near_misses", "synonyms", "derived_from",
            "collapse_siblings", "not_modelled", "notes");
    private static final Pattern FAMILY_SUFFIX = Pattern.compile("_[0-9]+\\z");

    private NlqGrounding() {}

    private record Hit(String term, String on, String what) {
        Map<String, Object> data() {
            return rec("term", term, "on", on, "what", what);
        }
    }

    private record Score(String id, int score, List<Hit> why, List<Object> columns) {
        Map<String, Object> data() {
            return rec("id", id, "score", score, "why", why.stream().map(Hit::data).toList(), "columns", columns);
        }
    }

    static Map<String, Object> ground(Object catalog, Object question, Object inputOptions) {
        Nlq.checkCatalog(catalog);
        var options = options(inputOptions, OPTIONS, "nlq.ground");
        Object limit = fallback(options, "limit", 8), nearCount = fallback(options, "near_misses", 3);
        Object synonymInput = fallback(options, "synonyms", Map.of());
        List<String> asked = Nlq.terms(question);
        Map<?, ?> synonyms = record(synonymInput, "nlq.ground: `synonyms` is a record of term -> array of terms");
        List<String> terms = expand(asked, synonyms);
        if (terms.isEmpty()) throw error("nlq.ground: this question has no term a schema could match");

        Map<String, List<Object>> byTable = new HashMap<>();
        for (Object col : array(field(catalog, "columns"))) {
            byTable.computeIfAbsent(recordKey(tableId(col)), unused -> new ArrayList<>()).add(col);
        }
        List<?> tables = array(field(catalog, "tables"));
        List<Score> scored = score(tables, byTable, terms);
        List<Score> ranked = scored.stream().sorted(Comparator.comparingInt(Score::score).reversed()
                .thenComparing(Score::id, TEXT_ORDER)).toList();
        Map<String, List<String>> families = new LinkedHashMap<>();
        if (truth(fallback(options, "collapse_siblings", true))) {
            List<Score> deduped = new ArrayList<>();
            for (Score row : ranked) {
                String family = family(row.id());
                if (families.containsKey(family)) families.get(family).add(row.id());
                else {
                    families.put(family, new ArrayList<>());
                    deduped.add(row);
                }
            }
            ranked = deduped;
        }

        List<Score> selected = new ArrayList<>(), near = new ArrayList<>();
        for (int i = 0; i < ranked.size(); i++) {
            if (compareCount(i, limit) == Order.LESS) selected.add(ranked.get(i));
            else if (compareCount(near.size(), nearCount) == Order.LESS) near.add(ranked.get(i));
        }
        Set<String> reached = new HashSet<>();
        for (Score row : scored) for (Hit hit : row.why()) reached.add(hit.term());
        List<String> unresolved = new ArrayList<>();
        for (String term : terms) {
            if (!reached.contains(term) && asked.contains(term) && !resolvedVia(term, synonyms, reached)) {
                unresolved.add(term);
            }
        }
        var ambiguous = ambiguities(selected, terms);
        var alternatives = derivationConflicts(selected, terms, byTable, fallback(options, "derived_from", Map.of()));
        outOfCatalog(ambiguous, terms, reached, fallback(options, "not_modelled", List.of()));
        Map<String, Object> siblings = rec();
        for (Score row : selected) {
            List<String> kin = families.get(family(row.id()));
            if (kin != null && !kin.isEmpty()) siblings.put(row.id(), kin);
        }

        return output(rec("tables", ids(selected), "ambiguous", ambiguous, "alternatives", alternatives,
                "detail", data(selected), "near_misses", ids(near), "siblings", siblings, "near_detail", data(near),
                "unresolved", unresolved, "terms", terms, "search",
                rec("width", tables.size(), "matched", scored.size(), "limit", limit,
                        "cut", cutScore(ranked, limit), "cut_tied", cutTied(ranked, limit))));
    }

    private static List<String> expand(List<String> asked, Map<?, ?> synonyms) {
        List<String> result = new ArrayList<>();
        for (String term : asked) {
            appendUnique(result, term);
            Object alternative = bracket(synonyms, term);
            if (alternative == UNKNOWN) continue;
            if (!(alternative instanceof List<?> entries)) {
                throw error("nlq.ground: synonyms['" + term + "'] must be an array of terms");
            }
            for (Object value : entries) appendUnique(result, Nlq.singular(lower(value)));
        }
        return result;
    }

    private static List<Score> score(List<?> tables, Map<String, List<Object>> byTable, List<String> terms) {
        List<Score> result = new ArrayList<>();
        for (Object table : tables) {
            String id = id(table);
            var tableTerms = identTerms(field(table, "table"));
            String schema = string(field(table, "schema"));
            var schemaTerms = identTerms(schema);
            List<Hit> hits = new ArrayList<>();
            List<Object> columns = new ArrayList<>();
            int score = 0;
            for (String term : terms) {
                if (tableTerms.contains(term)) {
                    score += 3;
                    hits.add(new Hit(term, "table", id));
                }
                if (schemaTerms.contains(term)) {
                    score += 2;
                    hits.add(new Hit(term, "schema", schema));
                }
            }
            for (Object row : byTable.getOrDefault(id, List.of())) {
                Object column = field(row, "column");
                var columnTerms = identTerms(column);
                for (String term : terms) if (columnTerms.contains(term)) {
                    score++;
                    hits.add(new Hit(term, "column", id + "." + string(column)));
                    appendUnique(columns, column);
                }
            }
            if (score > 0) result.add(new Score(id, score, hits, columns));
        }
        return result;
    }

    static List<String> identTerms(Object name) {
        if (!(name instanceof String text)) throw error("replace: first argument must be a string");
        return Nlq.terms(text.replace('_', ' '));
    }

    private static boolean resolvedVia(String term, Map<?, ?> synonyms, Set<String> reached) {
        Object alternatives = bracket(synonyms, term);
        if (alternatives == UNKNOWN) return false;
        for (Object alternative : array(alternatives)) {
            if (reached.contains(Nlq.singular(lower(alternative)))) return true;
        }
        return false;
    }

    private static List<Map<String, Object>> ambiguities(List<Score> selected, List<String> terms) {
        Map<String, List<String>> groups = new LinkedHashMap<>();
        for (Score row : selected) groups.computeIfAbsent(bare(row.id()), unused -> new ArrayList<>()).add(row.id());
        List<Map<String, Object>> result = new ArrayList<>();
        for (List<String> group : groups.values()) {
            if (group.size() > 1 && indistinguishable(group) && !namedByQuestion(group, terms)) {
                result.add(rec("kind", "same_name_different_schema", "candidates", group,
                        "why", "these schemas differ only by a number, so the catalog does not say which is live; ranking one would be a guess"));
            }
        }
        return result;
    }

    private static boolean indistinguishable(List<String> group) {
        String base = "";
        for (String id : group) {
            String stripped = splitId(id).get(0).replaceAll("[0-9]", "");
            while (stripped.length() > 1 && stripped.endsWith("_")) stripped = stripped.substring(0, stripped.length() - 1);
            if (base.isEmpty()) base = stripped;
            else if (!base.equals(stripped)) return false;
        }
        return true;
    }

    private static boolean namedByQuestion(List<String> group, List<String> terms) {
        for (String id : group) {
            var parts = splitId(id);
            if (parts.size() > 1) for (String term : identTerms(parts.get(0))) {
                if (terms.contains(term)) return true;
            }
        }
        return false;
    }

    private static List<Map<String, Object>> derivationConflicts(List<Score> selected, List<String> terms,
                                                                  Map<String, List<Object>> byTable, Object input) {
        var derived = record(input, "nlq: `derived_from` is a record of object -> the object it is built from");
        List<Map<String, Object>> result = new ArrayList<>();
        if (derived.isEmpty()) return result;
        Map<String, List<String>> pairs = new LinkedHashMap<>();
        for (String term : terms) for (Score a : selected) for (Score b : selected) {
            if (!a.id().equals(b.id()) && derivesFrom(derived, a.id(), b.id())
                    && holds(byTable, a, term) && holds(byTable, b, term)) {
                appendUnique(pairs.computeIfAbsent(a.id() + " <- " + b.id(), unused -> new ArrayList<>()), term);
            }
        }
        pairs.forEach((pair, measures) -> {
            var bits = pair.split(" <- ", -1);
            result.add(rec("kind", "derived_alternatives", "candidates", List.of(bits[0], bits[1]),
                    "measure", String.join(", ", measures), "why", bits[0] + " is built from " + bits[1]
                            + ", so it can hold fewer rows and their totals can differ; the query cannot say which was meant"));
        });
        return result;
    }

    private static boolean holds(Map<String, List<Object>> byTable, Score row, String term) {
        if (row.columns().contains(term)) return true;
        for (Object column : byTable.getOrDefault(row.id(), List.of())) {
            if (identTerms(field(column, "column")).contains(term)) return true;
        }
        return false;
    }

    private static boolean derivesFrom(Map<?, ?> derived, String a, String b) {
        Set<Object> seen = new HashSet<>();
        seen.add(a);
        List<Object> frontier = List.of(a);
        for (int hops = 0; hops < 12 && !frontier.isEmpty(); hops++) {
            List<Object> next = new ArrayList<>();
            for (Object id : frontier) {
                Object item = bracket(derived, recordKey(id));
                List<?> sources = item == UNKNOWN ? List.of() : item instanceof List<?> list ? list : List.of(string(item));
                for (Object entry : sources) {
                    if (entry == UNKNOWN) throw error("unknown cannot be used as a condition");
                    if (entry.equals(b)) return true;
                    if (seen.add(entry)) next.add(entry);
                }
            }
            frontier = next;
        }
        return false;
    }

    private static void outOfCatalog(List<Map<String, Object>> ambiguous, List<String> terms,
                                     Set<String> reached, Object input) {
        if (!(input instanceof List<?> notModelled)) {
            throw error("nlq: `not_modelled` is an array of terms the catalog does not hold");
        }
        List<String> absent = new ArrayList<>();
        for (Object raw : notModelled) {
            String term = Nlq.singular(lower(raw));
            if (terms.contains(term) && !reached.contains(term)) appendUnique(absent, term);
        }
        if (!absent.isEmpty()) {
            ambiguous.add(rec("kind", "not_in_the_catalog", "candidates", absent,
                    "why", "this estate holds nothing about " + String.join(", ", absent)
                            + "; the question asks for a fact that is not in the database, which no query can supply"));
        }
    }

    private static String family(String id) {
        int lastDot = id.lastIndexOf('.');
        return id.substring(0, lastDot + 1) + FAMILY_SUFFIX.matcher(id.substring(lastDot + 1)).replaceFirst("");
    }

    private static List<String> ids(List<Score> rows) {
        return rows.stream().map(Score::id).toList();
    }

    private static List<Map<String, Object>> data(List<Score> rows) {
        return rows.stream().map(Score::data).toList();
    }

    private static int cutScore(List<Score> ranked, Object limit) {
        if (ranked.isEmpty()) return 0;
        GbNumber last = before(checkedNumber(limit, "-"));
        Order order = compareCount(ranked.size(), last);
        if (order == Order.LESS || order == Order.EQUAL) return ranked.get(ranked.size() - 1).score();
        return cutAt(ranked, last);
    }

    private static boolean cutTied(List<Score> ranked, Object limit) {
        Order sizeOrder = compareCount(ranked.size(), limit);
        if (sizeOrder == Order.LESS || sizeOrder == Order.EQUAL) return false;
        Order zeroOrder = compareCount(0, limit);
        if (zeroOrder == Order.GREATER || zeroOrder == Order.EQUAL) return false;
        GbNumber bound = checkedNumber(limit, "-");
        return cutAt(ranked, before(bound)) == cutAt(ranked, bound);
    }

    private static GbNumber before(GbNumber number) {
        return number.calculate(GbNumber.Operator.SUBTRACT, GbNumber.integer(1), ignored -> {});
    }

    private static int cutAt(List<Score> ranked, GbNumber at) {
        double position = at.doubleValue();
        if (!Double.isFinite(position)) throw error("array index out of range");
        return ((Score) index(ranked, (int) position)).score();
    }
}
