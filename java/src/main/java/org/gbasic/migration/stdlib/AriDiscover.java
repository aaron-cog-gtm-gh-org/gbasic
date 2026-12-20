package org.gbasic.migration.stdlib;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbKinds;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbValues;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class AriDiscover {
    private record Recognizer(String kind, Pattern pattern, boolean needsDialect) {}
    private static final List<Recognizer> RECOGNIZERS = recognizers();
    private static final Pattern RULE = Pattern.compile("[-=_*. ]+");
    private static final Pattern LABEL_WORD = Pattern.compile("[A-Za-z0-9]+");

    private AriDiscover() {}

    private static GbError error(int line, int column, String message) {
        return new GbError(message, 2000, "stdlib/ari_discover.bas", line, column);
    }

    public static Map<String, Object> defaultOptions() {
        return rec("minimum_support", GbNumber.parse("0.80"), "minimum_confidence", GbNumber.parse("0.70"),
                "minimum_family_share", GbNumber.parse("0.15"), "minimum_variant_sources", 3, "holdout", 0,
                "maximum_section_depth", 4, "allow_fixed_columns", false, "redact_examples", false, "llm", NOTHING);
    }

    public static List<String> optionNames() { return List.copyOf(defaultOptions().keySet()); }
    public static List<String> tokenKinds() { return List.of("money", "date", "number", "identifier", "word"); }

    private static Map<String, Object> rec(Object... fields) { return GbValues.record(fields); }

    private static Map<String, Object> options(Object supplied) {
        Map<String, Object> result = defaultOptions();
        if (supplied == NOTHING) return result;
        if (!(supplied instanceof Map<?, ?> provided)) {
            throw error(75, 9, "ari_discover: options must be a record, not a " + GbKinds.type(supplied));
        }
        for (Object name : provided.keySet()) {
            if (!result.containsKey(name)) throw error(80, 13, "ari_discover: '" + GbPrint.format(name)
                    + "' is not an option -- the options are " + String.join(", ", optionNames()));
        }
        provided.forEach((k, v) -> result.put((String) k, v));
        return result;
    }

    private static GbNumber number(Object value) {
        return value instanceof GbNumber n ? n : GbNumber.parse(value.toString());
    }

    private static BigDecimal exactDecimal(Object value) {
        if (value instanceof BigDecimal decimal) return decimal;
        GbNumber n = number(value);
        return n.kind() == GbNumber.Kind.INEXACT ? null : n.exactValue();
    }

    private static GbNumber fraction(int numerator, int denominator) {
        return GbNumber.integer(numerator).divide(GbNumber.integer(denominator));
    }

    private static GbNumber.Order compareShare(int numerator, int denominator, Object threshold) {
        BigDecimal exact = exactDecimal(threshold);
        if (exact != null && denominator > 0) {
            int cmp = BigDecimal.valueOf(numerator).compareTo(exact.multiply(BigDecimal.valueOf(denominator)));
            return cmp < 0 ? GbNumber.Order.LESS : cmp > 0 ? GbNumber.Order.GREATER : GbNumber.Order.EQUAL;
        }
        return fraction(numerator, denominator).compare(number(threshold));
    }

    private static boolean supported(int numerator, int denominator, Map<String, ?> options, String key) {
        var order = compareShare(numerator, denominator, options.get(key));
        return order == GbNumber.Order.EQUAL || order == GbNumber.Order.GREATER;
    }

    private static List<Recognizer> recognizers() {
        List<Recognizer> result = new ArrayList<>();
        Ari.moneyPatterns().forEach(p -> result.add(new Recognizer("money", Pattern.compile(p.re()), false)));
        Ari.datePatterns().forEach(p -> result.add(new Recognizer("date", Pattern.compile(p.re()), p.needsDialect())));
        result.add(new Recognizer("identifier", Pattern.compile("[0-9]{5,}"), false));
        result.add(new Recognizer("number", Pattern.compile("-?[0-9]+"), false));
        result.add(new Recognizer("word", Pattern.compile("[A-Za-z][A-Za-z'.#/-]*"), false));
        return result;
    }

    public record Span(String kind, String text, int cpStart, int cpLength, int byteStart, int byteLength,
            List<String> alternatives, boolean needsDialect) {}
    private record Claim(Recognizer recognizer, int start, int end, Set<String> alternatives) {}

    public static List<Span> spans(String text) {
        List<Claim> chosen = new ArrayList<>();
        for (Recognizer recognizer : RECOGNIZERS) {
            var matcher = recognizer.pattern.matcher(text);
            while (matcher.find()) {
                int start = matcher.start(), end = matcher.end();
                boolean overlaps = false;
                for (Claim c : chosen) {
                    if (start < c.end && end > c.start) {
                        c.alternatives.add(recognizer.kind);
                        overlaps = true;
                    }
                }
                if (!overlaps) chosen.add(new Claim(recognizer, start, end, new LinkedHashSet<>()));
            }
        }
        chosen.sort(Comparator.comparingInt(Claim::start));
        return chosen.stream().map(c -> {
            String value = text.substring(c.start, c.end);
            return new Span(c.recognizer.kind, value, text.codePointCount(0, c.start), length(value),
                    bytes(text.substring(0, c.start)), bytes(value), List.copyOf(c.alternatives), c.recognizer.needsDialect);
        }).toList();
    }

    private static int length(String s) { return s.codePointCount(0, s.length()); }
    private static int bytes(String s) { return s.getBytes(StandardCharsets.UTF_8).length; }
    private static String upper(String s) { return s.toUpperCase(Locale.ROOT); }
    private static String marker(Span span) { return "<" + upper(span.kind) + ">"; }
    private static String words(String line) {
        return String.join(" ", spans(line).stream().filter(s -> s.kind.equals("word")).map(s -> upper(s.text)).toList());
    }

    public static String signature(String line) { return signature(line, false); }
    public static String shape(String line) { return signature(line, true); }
    private static String signature(String line, boolean shape) {
        String trimmed = line.trim();
        if (trimmed.isEmpty()) return "<BLANK>";
        if (RULE.matcher(trimmed).matches() && trimmed.chars().filter(cp -> cp != ' ').count() >= 4) return "<RULE>";
        List<Span> spans = spans(line);
        if (spans.isEmpty()) return "<OTHER>";
        return String.join(" ", spans.stream().map(s -> !shape && s.kind.equals("word") ? upper(s.text) : marker(s)).toList());
    }

    public record GridRow(Object sourceId, int physicalLine, int pageGuess, String text, boolean formFeed,
            int byteStart, int byteLength, int cpLength, int indent, int trimmedLength, boolean blank) {}

    public static List<GridRow> grid(Object sourceId, String text) {
        List<GridRow> result = new ArrayList<>();
        String[] raw = text.split("\\n", -1);
        int end = raw.length - (raw[raw.length - 1].isEmpty() ? 1 : 0), page = 1, offset = 0;
        for (int i = 0; i < end; i++) {
            boolean feed = raw[i].contains("\f");
            String body = raw[i].replace("\f", "");
            int indent = 0, rawBytes = bytes(raw[i]), trimmed = length(body.trim());
            while (indent < body.length() && body.charAt(indent) == ' ') indent++;
            result.add(new GridRow(sourceId, i + 1, page, body, feed, offset, rawBytes, length(body), indent, trimmed, trimmed == 0));
            if (feed) page++;
            offset += rawBytes + 1;
        }
        return result;
    }

    public record PageStarts(List<Integer> starts, String evidence, int height) {}
    public record Offset(int offset, String shape, String words, int seen, int pages) {}
    public record Furniture(List<Integer> lines, int pages, String evidence, List<Offset> offsets, String why) {}

    private static List<Integer> periodicStarts(int n, int period) {
        List<Integer> starts = new ArrayList<>();
        for (int row = 1; row <= n; row += period) starts.add(row);
        return starts;
    }

    private record Agreement(String shape, int seen, int agree) {
        boolean valid(int offset, Map<String, ?> o) {
            return seen >= 2 && (offset != 0 || !shape.equals("<BLANK>")) && supported(agree, seen, o, "minimum_support");
        }
    }

    private static Agreement agreement(List<String> shapes, List<Integer> starts, int offset) {
        String want = shapes.get(starts.get(0) - 1 + offset);
        int seen = 0, agree = 0;
        for (int start : starts) {
            int i = start - 1 + offset;
            if (i < shapes.size()) {
                seen++;
                if (shapes.get(i).equals(want)) agree++;
            }
        }
        return new Agreement(want, seen, agree);
    }

    public static PageStarts pageStarts(List<GridRow> rows) { return pageStarts(rows, NOTHING); }
    public static PageStarts pageStarts(List<GridRow> rows, Object supplied) {
        var o = options(supplied);
        List<Integer> starts = new ArrayList<>(List.of(1));
        boolean foundFeed = false;
        for (GridRow row : rows) {
            if (row.formFeed) {
                foundFeed = true;
                if (row.physicalLine < rows.size()) starts.add(row.physicalLine + 1);
            }
        }
        if (foundFeed) return new PageStarts(starts, "form feeds", 0);
        var shapes = rows.stream().map(row -> shape(row.text)).toList();
        int bestHeight = 0, bestPeriod = 0;
        for (int period = 10; period <= rows.size() - 2; period++) {
            var candidate = periodicStarts(rows.size(), period);
            int height = 0;
            while (height < Math.min(8, shapes.size()) && agreement(shapes, candidate, height).valid(height, o)) height++;
            if (height >= 2 && height > bestHeight) {
                bestHeight = height;
                bestPeriod = period;
            }
        }
        if (bestHeight == 0) return new PageStarts(List.of(1), "none", 0);
        return new PageStarts(periodicStarts(rows.size(), bestPeriod),
                "a " + bestHeight + "-line block repeating every " + bestPeriod + " lines", bestHeight);
    }

    public static Furniture furniture(List<GridRow> rows) { return furniture(rows, NOTHING); }
    public static Furniture furniture(List<GridRow> rows, Object supplied) {
        var o = options(supplied);
        var page = pageStarts(rows, o);
        var lines = new LinkedHashSet<Integer>();
        for (GridRow row : rows) if (row.formFeed) lines.add(row.physicalLine);
        int pages = page.starts.size();
        if (pages < 2) {
            return new Furniture(List.copyOf(lines), pages, page.evidence, List.of(),
                    "only one page could be identified, so a header cannot be distinguished from a first heading; furniture needs at least two pages to compare");
        }
        var shapes = rows.stream().map(row -> shape(row.text)).toList();
        List<Offset> offsets = new ArrayList<>();
        for (int off = 0; off < Math.min(8, rows.size()); off++) {
            var a = agreement(shapes, page.starts, off);
            if (!a.valid(off, o)) break;
            String want = words(rows.get(off).text);
            int sameWords = 0;
            for (int start : page.starts) {
                int i = start - 1 + off;
                if (i < rows.size() && words(rows.get(i).text).equals(want)) sameWords++;
            }
            if (!supported(sameWords, a.seen, o, "minimum_support")) break;
            offsets.add(new Offset(off, a.shape, want, a.agree, a.seen));
            for (int start : page.starts) {
                int i = start - 1 + off;
                if (i < rows.size() && shapes.get(i).equals(a.shape)) lines.add(i + 1);
            }
        }
        return new Furniture(List.copyOf(lines), pages, page.evidence, offsets, "");
    }

    public record Family(String signature, String shape, int count, List<Integer> examples, List<Integer> lines) {}

    public static List<Family> families(List<GridRow> rows, List<Integer> excluded) { return families(rows, excluded, NOTHING); }
    public static List<Family> families(List<GridRow> rows, List<Integer> excluded, Object supplied) {
        var o = options(supplied);
        var byShape = new LinkedHashMap<String, List<Integer>>();
        for (GridRow row : rows) {
            if (!row.blank && !excluded.contains(row.physicalLine)) {
                byShape.computeIfAbsent(row.indent + "|" + shape(row.text), ignored -> new ArrayList<>()).add(row.physicalLine);
            }
        }
        List<Family> result = new ArrayList<>();
        byShape.forEach((shape, lines) -> result.add(new Family(familySignature(rows, lines, o), shape, lines.size(),
                List.copyOf(lines.subList(0, Math.min(3, lines.size()))), List.copyOf(lines))));
        return result;
    }

    private static String familySignature(List<GridRow> rows, List<Integer> lines, Map<String, ?> o) {
        List<Span> first = spans(rows.get(lines.get(0) - 1).text);
        if (first.isEmpty()) return shape(rows.get(lines.get(0) - 1).text);
        List<List<Span>> all = lines.stream().map(i -> spans(rows.get(i - 1).text)).toList();
        List<String> parts = new ArrayList<>();
        for (int index = 0; index < first.size(); index++) {
            Span span = first.get(index);
            if (!span.kind.equals("word")) parts.add(marker(span));
            else if (lines.size() == 1) parts.add(upper(span.text));
            else {
                Map<String, Integer> tally = new LinkedHashMap<>();
                for (var row : all) {
                    if (index < row.size() && row.get(index).kind.equals("word")) tally.merge(upper(row.get(index).text), 1, Integer::sum);
                }
                String dominant = "";
                int count = 0;
                for (var entry : tally.entrySet()) {
                    if (entry.getValue() > count) {
                        dominant = entry.getKey();
                        count = entry.getValue();
                    }
                }
                parts.add(supported(count, lines.size(), o, "minimum_support") ? dominant : "<TEXT>");
            }
        }
        return String.join(" ", parts);
    }

    public record Profile(Object id, int physicalLines, int bytes, int blankLines, int contentLines, Furniture furniture,
            List<Family> families, List<GridRow> grid) {}
    public record SharedSignature(String signature, int sources, GbNumber support) {}
    public record Corpus(int sources, List<Profile> profiles, List<SharedSignature> sharedSignatures,
            List<SharedSignature> singleSourceSignatures, String supportWarning) {}

    public static Profile profile(String text) { return profile(text, NOTHING); }
    public static Profile profile(String text, Object supplied) { return profileSource(rec("id", "source", "text", text), supplied); }
    public static Profile profileSource(Map<String, ?> source) { return profileSource(source, NOTHING); }
    public static Profile profileSource(Map<String, ?> source, Object supplied) {
        var o = options(supplied);
        if (!source.containsKey("text")) throw error(903, 9, "ari_discover.profile_source: a source needs `text`");
        Object id = source.containsKey("id") ? source.get("id") : "source";
        String text = (String) source.get("text");
        var grid = grid(id, text);
        var furniture = furniture(grid, o);
        int blank = 0, content = 0;
        for (GridRow row : grid) {
            if (row.blank) blank++;
            else if (!furniture.lines.contains(row.physicalLine)) content++;
        }
        return new Profile(id, grid.size(), bytes(text), blank, content, furniture, families(grid, furniture.lines, o), grid);
    }

    public static Corpus profileCorpus(Object sources) { return profileCorpus(sources, NOTHING, null); }
    public static Corpus profileCorpus(Object sources, Object supplied, List<Profile> priorProfiles) {
        var o = options(supplied);
        if (!(sources instanceof List<?> sourceList)) throw error(948, 9, "ari_discover.profile_corpus expects an array of sources");
        if (sourceList.isEmpty()) throw error(951, 9, "ari_discover.profile_corpus: no sources");
        List<Profile> profiles = new ArrayList<>();
        Map<String, Integer> across = new LinkedHashMap<>();
        for (int i = 0; i < sourceList.size(); i++) {
            Profile p = priorProfiles == null ? profileSource(source(sourceList.get(i)), o) : priorProfiles.get(i);
            profiles.add(p);
            var signatures = new LinkedHashSet<String>();
            p.families.forEach(f -> signatures.add(f.signature));
            signatures.forEach(sig -> across.merge(sig, 1, Integer::sum));
        }
        int n = profiles.size();
        List<SharedSignature> shared = new ArrayList<>(), singles = new ArrayList<>();
        across.forEach((sig, count) -> {
            var entry = new SharedSignature(sig, count, fraction(count, n));
            if (supported(count, n, o, "minimum_support")) shared.add(entry);
            if (count == 1) singles.add(entry);
        });
        String warning = n >= 10 ? "" : "support over " + n + " sources can only take " + n
                + " distinct values, so `minimum_support` cannot be calibrated here; at least 10 sources are needed for the threshold to mean what it says";
        return new Corpus(n, profiles, shared, singles, warning);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, ?> source(Object value) { return (Map<String, ?>) value; }

    public record Gutter(int cpStart, int cpEnd) {}

    public static List<Gutter> gutters(List<GridRow> rows, List<Integer> lines) {
        int width = 0;
        for (int line : lines) width = Math.max(width, rows.get(line - 1).cpLength);
        boolean[] gaps = new boolean[width];
        Arrays.fill(gaps, true);
        for (int line : lines) {
            int[] points = rows.get(line - 1).text.codePoints().toArray();
            for (int i = 0; i < points.length; i++) if (points[i] != ' ') gaps[i] = false;
        }
        List<Gutter> result = new ArrayList<>();
        int start = -1;
        for (int i = 0; i < width;) {
            int after = i;
            while (after < width && gaps[after]) after++;
            if (after - i >= 2) {
                if (start >= 0) result.add(new Gutter(start, i - 1));
                start = -1;
                i = after;
            } else {
                if (start < 0) start = i;
                i++;
            }
        }
        if (start >= 0) result.add(new Gutter(start, width - 1));
        return result;
    }

    public static String labelToken(List<String> literals) {
        if (literals.isEmpty()) return "";
        if (literals.size() == 1) return "\"" + literals.get(0) + "\"";
        List<String> alternatives = new ArrayList<>();
        for (String literal : literals) {
            var words = List.of(literal.split(" ", -1));
            if (words.stream().allMatch(w -> LABEL_WORD.matcher(w).matches())) alternatives.add(String.join("[ ]+", words));
        }
        if (alternatives.isEmpty()) return "";
        alternatives.sort(Comparator.comparingInt(String::length).reversed());
        return "/" + String.join("|", alternatives) + "/";
    }

    public static List<String> furnitureDirective(Furniture f) { return pageBlock(f, true); }
    private static List<String> pageBlock(Furniture f, boolean allowFormfeed) {
        if (f.offsets.isEmpty()) return List.of();
        List<String> words = new ArrayList<>();
        for (String word : f.offsets.get(0).words.split(" ", -1)) {
            if (!LABEL_WORD.matcher(word).matches()) break;
            words.add(word);
        }
        String rule = words.isEmpty()
                ? allowFormfeed && f.evidence.equals("form feeds") ? "formfeed" : ""
                : "/^" + String.join("[ ]+", words) + "/";
        return rule.isEmpty() ? List.of() : List.of("page:", "    break: " + rule, "    drop: " + f.offsets.size(), "");
    }

    public static String grammarKey(Profile profile) {
        Family best = null;
        for (Family family : profile.families) if (best == null || family.count > best.count) best = family;
        if (best == null) return "<NONE>";
        String[] parts = best.shape.split("\\|", -1);
        return parts.length < 2 ? best.shape : parts[1];
    }

    public static List<String> decisionKinds() { return List.of("variant", "row_family", "rename_field", "drop_field", "field_type"); }
    public static List<String> conversionNames() { return Ari.builtinTypes(); }

    public static List<String> decisionFields(Object kind) {
        return switch (kind instanceof String s ? s : "") {
            case "variant" -> List.of("decision", "sources");
            case "row_family" -> List.of("decision", "signature");
            case "rename_field" -> List.of("decision", "field", "to");
            case "drop_field" -> List.of("decision", "field");
            case "field_type" -> List.of("decision", "field", "as");
            default -> List.of("decision");
        };
    }

    public static List<?> checkDecisions(Object decisions) {
        if (decisions == NOTHING) return List.of();
        if (!(decisions instanceof List<?> list)) {
            throw error(2526, 9, "ari_discover: decisions must be an array of records, not a " + GbKinds.type(decisions));
        }
        String kinds = String.join(", ", decisionKinds());
        for (Object item : list) {
            if (!(item instanceof Map<?, ?> d)) throw error(2532, 13, "ari_discover: a decision must be a record, not a " + GbKinds.type(item));
            if (!d.containsKey("decision")) throw error(2535, 13, "ari_discover: a decision must carry a `decision` field -- the kinds are " + kinds);
            Object kind = d.get("decision");
            if (!decisionKinds().contains(kind)) throw error(2539, 13, "ari_discover: '" + GbPrint.format(kind)
                    + "' is not a decision -- the kinds are " + kinds);
            var fields = decisionFields(kind);
            String names = String.join(", ", fields);
            for (Object key : d.keySet()) if (!fields.contains(key)) throw error(2545, 17, "ari_discover: '" + GbPrint.format(key)
                    + "' is not a field of a " + kind + " decision -- its fields are " + names);
            for (String key : fields) if (!d.containsKey(key)) throw error(2552, 17, "ari_discover: a " + kind
                    + " decision needs `" + key + "` -- its fields are " + names);
            if ("variant".equals(kind)) {
                Object sources = d.get("sources");
                if (!(sources instanceof List<?> ids)) throw error(2558, 17, "ari_discover: a variant decision names the SOURCES that form it, as an array of ids, not a "
                        + GbKinds.type(sources));
                if (ids.size() < 2) throw error(2562, 17, "ari_discover: a variant of " + ids.size() + " source(s) is not a form,"
                        + " it is a sample -- §5.1: variation across files is what separates a true constant from an accidental one,"
                        + " so a specification from one source is a specification fitted to it");
            }
            if ("field_type".equals(kind) && !conversionNames().contains(d.get("as"))) throw error(2572, 17, "ari_discover: '"
                    + GbPrint.format(d.get("as")) + "' is not a conversion -- they are " + String.join(", ", conversionNames()));
        }
        return list;
    }

    public record Field(String name, String locator, String type, String asType, boolean positional, int cpStart,
            int cpLength, String example, GbNumber consistency, String why) {}
    public record Inferred(List<Field> fields, List<Map<String, Object>> questions, String heading, List<Gutter> columns) {}

    private static String heading(List<GridRow> rows, Family family, List<Integer> furniture) {
        int first = family.lines.get(0);
        for (int line = first - 1; line >= 1 && line >= first - 4; line--) {
            GridRow row = rows.get(line - 1);
            if (!row.blank && !furniture.contains(line) && !shape(row.text).equals(family.shape)
                    && !shape(row.text).equals("<RULE>")) {
                return spans(row.text).stream().allMatch(s -> s.kind.equals("word")) ? row.text : "";
            }
        }
        return "";
    }

    private static List<Gutter> wideColumns(List<GridRow> rows, Family family) {
        var columns = gutters(rows, family.lines);
        int first = family.lines.get(0);
        List<Gutter> runs = new ArrayList<>();
        for (int line = first - 1; line >= 1 && line >= first - 4; line--) {
            String text = rows.get(line - 1).text;
            if (text.matches("[ ]*[-=]{3,}([ ]+[-=]{3,})*[ ]*")) {
                var matcher = Pattern.compile("[-=]+").matcher(text);
                while (matcher.find()) runs.add(new Gutter(matcher.start(), matcher.end() - 1));
                break;
            }
        }
        return columns.stream().map(c -> {
            var covering = runs.stream().filter(r -> r.cpStart <= c.cpEnd && r.cpEnd >= c.cpStart).toList();
            return covering.size() != 1 ? c : new Gutter(Math.min(c.cpStart, covering.get(0).cpStart),
                    Math.max(c.cpEnd, covering.get(0).cpEnd));
        }).toList();
    }

    private static int columnOf(List<Gutter> columns, int cp) {
        for (int i = 0; i < columns.size(); i++) if (cp >= columns.get(i).cpStart && cp <= columns.get(i).cpEnd) return i;
        return -1;
    }

    private static String slice(String text, int start, int count) {
        int size = length(text);
        int from = Math.min(size, start);
        return text.substring(text.offsetByCodePoints(0, from), text.offsetByCodePoints(0, Math.min(size, from + count)));
    }

    public static Inferred inferFields(List<GridRow> rows, Family family, List<Integer> furniture) {
        return inferFields(rows, family, furniture, NOTHING);
    }

    public static Inferred inferFields(List<GridRow> rows, Family family, List<Integer> furniture, Object supplied) {
        var o = options(supplied);
        String heading = heading(rows, family, furniture);
        var columns = wideColumns(rows, family);
        var all = family.lines.stream().map(ln -> spans(rows.get(ln - 1).text)).toList();
        List<String> kinds = new ArrayList<>();
        List<GbNumber> confidence = new ArrayList<>();
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (int i = 0; i < columns.size(); i++) {
            int col = i;
            Map<String, Integer> tally = new LinkedHashMap<>();
            for (var spans : all) {
                var entries = spans.stream().filter(s -> columnOf(columns, s.cpStart) == col).toList();
                tally.merge(entries.size() == 1 ? entries.get(0).kind : "text", 1, Integer::sum);
            }
            var top = tally.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow();
            kinds.add(top.getKey());
            counts.merge(top.getKey(), 1, Integer::sum);
            confidence.add(fraction(top.getValue(), all.size()));
        }
        Set<String> used = new LinkedHashSet<>();
        Map<String, Integer> seen = new LinkedHashMap<>();
        List<Field> fields = new ArrayList<>();
        List<Map<String, Object>> questions = new ArrayList<>();
        for (int i = 0; i < columns.size(); i++) {
            Gutter c = columns.get(i);
            String k = kinds.get(i);
            int nth = seen.merge(k, 1, Integer::sum), total = counts.get(k), len = c.cpEnd - c.cpStart + 1;
            var names = spans(heading).stream().filter(s -> s.cpStart < c.cpEnd + 1 && c.cpStart < s.cpStart + s.cpLength)
                    .map(s -> s.text.toLowerCase(Locale.ROOT)).toList();
            String name = names.isEmpty() ? "field_" + (i + 1) : String.join("_", names).replace(' ', '_');
            if (used.contains(name)) name += "_" + (i + 1);
            used.add(name);
            String sample = slice(rows.get(family.lines.get(0) - 1).text, c.cpStart, len).trim();
            String loc = "", why = "";
            boolean typed = "money".equals(k) || "date".equals(k), positional = false;
            if (typed) {
                if (nth == 1) {
                    loc = "first " + k;
                    why = total == 1 ? "the only " + k + " column on the row" : "the first of " + total + " " + k + " columns";
                } else if (nth == total) {
                    loc = "last " + k;
                    why = "the last of " + total + " " + k + " columns";
                }
            }
            if (loc.isEmpty() && Boolean.TRUE.equals(o.get("allow_fixed_columns"))) {
                loc = "columns " + c.cpStart + "-" + c.cpEnd;
                why = "no anchor-relative locator reaches a " + k + " column, so this is POSITIONAL and breaks if the report drifts";
                positional = true;
            }
            if (loc.isEmpty()) {
                questions.add(rec("field", name, "kind", k, "cp_start", c.cpStart, "cp_length", len, "example", sample,
                        "why", "a " + k + " column at " + c.cpStart + "-" + c.cpEnd + " that no anchor-relative rule can reach:"
                                + " the row carries no literal to anchor to, and `first`/`last` reaches only money and date.",
                        "options", List.of("enable allow_fixed_columns and accept a positional rule",
                                "supply an anchor this adapter cannot see", "leave the field out")));
            } else {
                fields.add(new Field(name, loc, k, typed ? " as " + k : "", positional, c.cpStart, len, sample, confidence.get(i), why));
            }
        }
        return new Inferred(fields, questions, heading, columns);
    }

    private record Run(int lo, int hi) {}
    private static List<Run> runs(List<Integer> lines, List<Integer> furniture, List<GridRow> rows) {
        List<Run> result = new ArrayList<>();
        for (int index = 0; index < lines.size();) {
            int lo = lines.get(index), hi = lo;
            index++;
            while (index < lines.size()) {
                int next = lines.get(index);
                boolean joined = true;
                for (int ln = hi + 1; ln < next; ln++) if (!furniture.contains(ln) && !rows.get(ln - 1).blank) joined = false;
                if (!joined) break;
                hi = next;
                index++;
            }
            result.add(new Run(lo, hi));
        }
        return result;
    }

    private static String prefix(String sig) {
        List<String> words = new ArrayList<>();
        for (String word : sig.split(" ")) {
            if (word.startsWith("<")) break;
            words.add(word);
        }
        return String.join(" ", words);
    }

    public record Label(String literal, int seen, int indent, List<Integer> lines) {}
    public record Sections(int runs, Label heading, Label total) {}

    private static class LabelGroup {
        final List<Integer> lines = new ArrayList<>();
        int indent = Integer.MAX_VALUE;
        boolean varies;
        boolean money;
    }

    public static Sections sections(List<GridRow> rows, List<Family> families, Family detail, List<Integer> furniture, Object supplied) {
        var o = options(supplied);
        var runs = runs(detail.lines, furniture, rows);
        Map<String, LabelGroup> groups = new LinkedHashMap<>();
        for (Family f : families) {
            if (f.signature.equals(detail.signature)) continue;
            String lit = prefix(f.signature);
            if (lit.isEmpty()) continue;
            var g = groups.computeIfAbsent(lit, ignored -> new LabelGroup());
            g.lines.addAll(f.lines);
            g.indent = Math.min(g.indent, rows.get(f.lines.get(0) - 1).indent);
            g.varies |= f.signature.contains("<");
            g.money |= f.signature.contains("<MONEY>");
        }
        Label heading = null, total = null;
        for (var entry : groups.entrySet()) {
            var g = entry.getValue();
            int above = 0, below = 0;
            for (var r : runs) {
                for (int line : g.lines) {
                    if (line < r.lo && r.lo - line <= 4) above++;
                    if (line > r.hi && line - r.hi <= 4) below++;
                }
            }
            if (!g.money && g.varies && supported(above, runs.size(), o, "minimum_support")
                    && (heading == null || g.indent < heading.indent)) heading = new Label(entry.getKey(), above, g.indent, g.lines);
            if (g.money && total == null && supported(below, runs.size(), o, "minimum_support")) {
                total = new Label(entry.getKey(), below, g.indent, g.lines);
            }
        }
        return new Sections(runs.size(), heading, total);
    }

    public record CorpusLabels(List<String> headings, List<String> totals, int sources) {}
    public static CorpusLabels corpusLabels(List<Profile> profiles, String signature, Object supplied) {
        var o = options(supplied);
        Set<String> headings = new LinkedHashSet<>(), totals = new LinkedHashSet<>();
        int sourceCount = 0;
        for (Profile p : profiles) {
            Family f = findFamily(p, signature);
            if (f == null) continue;
            sourceCount++;
            var s = sections(p.grid, p.families, f, p.furniture.lines, o);
            if (s.heading != null) headings.add(s.heading.literal);
            if (s.total != null) totals.add(s.total.literal);
        }
        return new CorpusLabels(List.copyOf(headings), List.copyOf(totals), sourceCount);
    }

    private static Family findFamily(Profile p, String signature) {
        Family result = null;
        for (Family f : p.families) if (f.signature.equals(signature)) result = f;
        return result;
    }

    private static String startRegex(Family f) {
        String first = f.signature.split(" ", 2)[0];
        return "^[ ]*" + switch (first) {
            case "<IDENTIFIER>" -> "[0-9]{5,}";
            case "<MONEY>" -> "[0-9,]+\\.[0-9]{2}";
            case "<DATE>", "<NUMBER>" -> "[0-9]";
            case "<TEXT>" -> "[A-Za-z]";
            default -> first;
        };
    }

    private static String checkedStart(Family f, Profile profile) {
        String base = startRegex(f);
        for (String suffix : List.of("", "[0-9]", "[A-Za-z]", "[ ]+[0-9]", "[ ]+[A-Za-z]")) {
            String candidate = base + suffix;
            var pattern = Pattern.compile(candidate);
            boolean valid = true;
            for (GridRow r : profile.grid) {
                if (!r.blank && !profile.furniture.lines.contains(r.physicalLine)
                        && f.lines.contains(r.physicalLine) != pattern.matcher(r.text).find()) {
                    valid = false;
                    break;
                }
            }
            if (valid) return candidate;
        }
        return base;
    }

    public record SectionSpec(String literal, String pattern, List<Field> fields) {}

    public static String specText(Family family, Inferred inferred) {
        return specTextNested(family, inferred, null, List.of(), NOTHING);
    }

    public static String specTextNested(Family family, Inferred inferred, SectionSpec section, List<String> page, Object supplied) {
        options(supplied);
        return writeSpec(family, inferred, section, page, startRegex(family));
    }

    private static String writeSpec(Family f, Inferred in, SectionSpec sect, List<String> page, String startRegex) {
        List<String> lines = new ArrayList<>();
        lines.add("' Generated by ari_discover.");
        lines.add("' Detail family: " + f.signature);
        lines.add("'   " + f.count + " lines, examples at " + String.join(", ", f.examples.stream().map(Object::toString).toList()));
        lines.add(in.heading.isEmpty() ? "' NO column heading was found: field names are positional."
                : "' Field names taken from the column heading above it.");
        lines.addAll(page);
        lines.add("section report:");
        String indent = "    ";
        if (sect != null) {
            lines.add(indent + "' one section per run of detail rows, headed by \"" + sect.literal + "\"");
            lines.add(indent + "section groups repeats starts(/^" + sect.pattern + " /):");
            indent += "    ";
            emitFields(lines, sect.fields, indent);
        }
        lines.add(indent + "section rows repeats starts(/" + startRegex + "/):");
        emitFields(lines, in.fields, indent + "    ");
        return String.join("\n", lines);
    }

    private static void emitFields(List<String> lines, List<Field> fields, String indent) {
        for (Field field : fields) {
            lines.add(indent + "' " + field.why);
            lines.add(indent + "field " + field.name + ": " + field.locator + field.asType);
        }
    }

    private static final String CONTENT_MEASURE = "non-blank characters on non-furniture lines claimed by a field rule or a section heading, pooled over every source that parsed, over all non-blank characters on those lines";
    private static final String COLLISION_MEASURE = "value claims whose character extent overlaps another rule's claim, over all value claims, pooled over every source that parsed";

    private record Counts(int rows, int cells, int unknown) {
        Counts plus(Counts other) { return new Counts(rows + other.rows, cells + other.cells, unknown + other.unknown); }
    }

    private static Counts countRows(Object candidate) {
        Counts counts = new Counts(0, 0, 0);
        if (candidate instanceof Map<?, ?> map) {
            if (map.get("rows") instanceof List<?> rows) {
                for (Object item : rows) {
                    var row = (Map<?, ?>) item;
                    counts = counts.plus(new Counts(1, row.size(), (int) row.values().stream().filter(x -> x == UNKNOWN).count()));
                }
            }
            if (map.get("groups") instanceof List<?> groups) {
                for (Object item : groups) {
                    var group = (Map<?, ?>) item;
                    for (var e : group.entrySet()) {
                        if (!e.getKey().equals("rows") && !e.getKey().equals("groups")) {
                            counts = counts.plus(new Counts(0, 1, e.getValue() == UNKNOWN ? 1 : 0));
                        }
                    }
                    counts = counts.plus(countRows(item));
                }
            }
        }
        return counts;
    }

    private static Object measure(int numerator, int denominator) {
        return denominator == 0 ? UNKNOWN : fraction(numerator, denominator);
    }

    private static String diagnostic(RuntimeException error) {
        if (!(error instanceof PatternSyntaxException regex)) return error.getMessage();
        String pattern = regex.getPattern();
        int size = length(pattern);
        int at = regex.getIndex();
        String reason = regex.getDescription();
        switch (reason) {
            case "Unclosed group" -> {
                reason = "missing closing parenthesis";
                at = size;
            }
            case "Unclosed character class" -> {
                reason = "missing terminating ] for character class";
                at = size;
            }
            case "Unmatched closing ')'" -> {
                reason = "unmatched closing parenthesis";
                at++;
            }
            case "Illegal character range" -> {
                if (at == size && pattern.endsWith("-")) {
                    reason = "missing terminating ] for character class";
                } else if (at > 0 && at < size && pattern.codePointAt(pattern.offsetByCodePoints(0, at - 1)) == '\\') {
                    reason = "invalid range in character class";
                    at++;
                } else {
                    reason = "range out of order in character class";
                }
            }
            case "Illegal/unsupported escape sequence" -> reason = "unrecognized character follows \\";
            case "\\k is not followed by '<' for named capturing group" ->
                reason = "\\k is not followed by a braced, angle-bracketed, or quoted name";
            case "Illegal hexadecimal escape sequence" -> {
                if (at >= 0 && at < size && pattern.codePointAt(pattern.offsetByCodePoints(0, at)) == '{') {
                    reason = "non-hex character in \\x{} (closing brace missing?)";
                    at++;
                }
            }
            case "Illegal repetition range" -> reason = "numbers out of order in {} quantifier";
            case "Unexpected internal error" -> {
                if (at == size && pattern.endsWith("\\")) reason = "\\ at end of pattern";
            }
            default -> {
                if (reason.startsWith("Dangling meta character ")) {
                    reason = "quantifier does not follow a repeatable item";
                } else if (reason.startsWith("Unknown character property name ")) {
                    reason = "unknown property name after \\P or \\p";
                    at++;
                }
            }
        }
        return "regex: " + reason + ", at character " + (Math.max(0, Math.min(at, size)) + 1) + " of the pattern";
    }

    public static Map<String, Object> validate(Object sources, String spec) { return validate(sources, spec, NOTHING); }
    public static Map<String, Object> validate(Object suppliedSources, String spec, Object supplied) {
        options(supplied);
        if (!(suppliedSources instanceof List<?> sources)) throw error(1799, 9, "ari_discover.validate expects an array of sources");
        int parsed = 0, content = 0, claimed = 0, claims = 0, collisions = 0;
        var counts = new Counts(0, 0, 0);
        List<Map<String, Object>> failures = new ArrayList<>();
        for (Object value : sources) {
            var s = source(value);
            Ari.Result result;
            try {
                result = Ari.parse((String) s.get("text"), spec);
            } catch (GbError | IllegalArgumentException e) {
                failures.add(rec("id", s.get("id"), "why", diagnostic(e)));
                continue;
            }
            if (!result.ok()) {
                failures.add(rec("id", s.get("id"), "why", result.message()));
                continue;
            }
            parsed++;
            counts = counts.plus(countRows(result.value()));
            var trace = Ari.trace((String) s.get("text"), spec);
            if (trace.result().ok()) {
                content += trace.contentChars();
                claimed += trace.claimedChars();
                claims += (int) trace.claims().stream().filter(c -> c.kind().equals("field")).count();
                collisions += trace.collisionsInvolved();
            }
        }
        return rec("source_coverage", measure(parsed, sources.size()), "sources", sources.size(), "parsed", parsed,
                "rows", counts.rows, "cells", counts.cells, "unknown_rate", counts.cells == 0 ? 0 : fraction(counts.unknown, counts.cells),
                "failures", failures, "content_chars", content, "claimed_chars", claimed, "content_coverage", measure(claimed, content),
                "content_coverage_is", CONTENT_MEASURE, "claims", claims, "collisions_involved", collisions,
                "collision_rate", measure(collisions, claims), "collision_rate_is", COLLISION_MEASURE,
                "not_computable", List.of(), "not_computable_why", "");
    }

    public static Map<String, Object> regionCoverage(List<?> sources, String spec, String signature, Object supplied, List<Profile> profiles) {
        var o = options(supplied);
        int agreeing = 0;
        List<Map<String, Object>> per = new ArrayList<>();
        for (int i = 0; i < sources.size(); i++) {
            var s = source(sources.get(i));
            var p = profiles == null ? profileSource(s, o) : profiles.get(i);
            Family f = findFamily(p, signature);
            int wanted = f == null ? 0 : runs(f.lines, p.furniture.lines, p.grid).size(), found = 0;
            try {
                var result = Ari.parse((String) s.get("text"), spec);
                if (result.ok() && result.value() instanceof Map<?, ?> map) {
                    if (map.get("groups") instanceof List<?> groups) found = groups.size();
                    else if (map.containsKey("rows")) {
                        found = 1;
                        wanted = 1;
                    }
                }
            } catch (GbError | IllegalArgumentException e) {
                per.add(rec("id", s.get("id"), "wanted", wanted, "found", 0, "agrees", false));
                continue;
            }
            boolean agrees = wanted == found;
            if (agrees) agreeing++;
            per.add(rec("id", s.get("id"), "wanted", wanted, "found", found, "agrees", agrees));
        }
        return rec("coverage", measure(agreeing, sources.size()), "sources", sources.size(), "agreeing", agreeing, "per_source", per);
    }

    public static Map<String, Object> anchorStability(List<?> sources, String signature, Object supplied, List<Profile> profiles) {
        var o = options(supplied);
        Map<String, Integer> layouts = new LinkedHashMap<>();
        List<Map<String, Object>> per = new ArrayList<>();
        for (int i = 0; i < sources.size(); i++) {
            var s = source(sources.get(i));
            var p = profiles == null ? profileSource(s, o) : profiles.get(i);
            Family f = findFamily(p, signature);
            String layout = f == null ? "(family absent)" : String.join(",", gutters(p.grid, f.lines)
                    .stream().map(g -> g.cpStart + "-" + g.cpEnd).toList());
            if (f != null) layouts.merge(layout, 1, Integer::sum);
            per.add(rec("id", s.get("id"), "layout", layout));
        }
        var top = layouts.entrySet().stream().max(Map.Entry.comparingByValue()).orElse(Map.entry("", 0));
        return rec("stability", measure(top.getValue(), sources.size()), "layouts", layouts.size(), "dominant", top.getKey(),
                "dominant_sources", top.getValue(), "sources", sources.size(), "per_source", per);
    }

    public static Map<String, Object> corpusFurniture(List<Profile> profiles) {
        Map<String, Integer> styles = new LinkedHashMap<>();
        Set<String> heights = new LinkedHashSet<>();
        Furniture pick = null;
        for (Profile p : profiles) {
            Furniture f = p.furniture;
            if (!f.offsets.isEmpty()) {
                styles.merge(f.evidence, 1, Integer::sum);
                heights.add(Integer.toString(f.offsets.size()));
                if (pick == null) pick = f;
            }
        }
        if (pick == null) return rec("directive", List.of(), "styles", 0, "heights", 0, "alternatives", List.of(),
                "why", "no source has identifiable page furniture");
        var directive = pageBlock(pick, styles.size() == 1);
        boolean ff = directive.contains("    break: formfeed");
        String note = ff ? "no page carries a stable literal to break on, so the break is a FORM FEED -- which separates page n from page n+1 and does not precede page one, so the first page's furniture is NOT stripped"
                : "the break is matched on the header LINE rather than on a form feed: a form feed does not precede page one, so a form-feed break leaves the first page's furniture in the document";
        if (!ff && styles.size() != 1) note += ", and this corpus paginates two ways (" + String.join(", ", styles.keySet()) + ") in any case";
        if (heights.size() > 1) note += ". The furniture block is not the same height in every source (" + String.join(", ", heights)
                + " lines), and `drop:` takes one value";
        List<Map<String, Object>> alternatives = ff || !styles.containsKey("form feeds") ? List.of() : List.of(rec(
                "kind", "page_break", "candidate", "break: formfeed", "supported_by", styles.get("form feeds"), "why_not",
                "a form feed separates page n from page n+1 and does not precede page ONE, so the first page's furniture would not be stripped and every source would report one section too many"));
        return rec("directive", directive, "styles", styles.size(), "heights", heights.size(), "why", note, "alternatives", alternatives);
    }

    private static final class Gap {
        final String example;
        final Object source;
        final int line;
        int runs;
        int chars;
        int wholeLines;
        Gap(String example, Object source, int line) { this.example = example; this.source = source; this.line = line; }
    }

    public static Map<String, Object> unexplained(Object sources, String spec) { return unexplained(sources, spec, NOTHING); }
    public static Map<String, Object> unexplained(Object suppliedSources, String spec, Object supplied) {
        options(supplied);
        if (!(suppliedSources instanceof List<?> sources)) throw error(3433, 9, "ari_discover.unexplained expects an array of sources");
        Map<String, Gap> groups = new LinkedHashMap<>();
        List<Map<String, Object>> failures = new ArrayList<>();
        int parsed = 0, content = 0, claimed = 0;
        for (Object value : sources) {
            var s = source(value);
            Ari.Trace tr;
            try {
                tr = Ari.trace((String) s.get("text"), spec);
            } catch (GbError | IllegalArgumentException e) {
                failures.add(rec("id", s.get("id"), "why", diagnostic(e)));
                continue;
            }
            if (!tr.result().ok()) {
                failures.add(rec("id", s.get("id"), "why", tr.result().message()));
                continue;
            }
            parsed++;
            content += tr.contentChars();
            claimed += tr.claimedChars();
            for (var u : tr.unclaimed()) {
                var gap = groups.computeIfAbsent(signature(u.text()), ignored -> new Gap(u.text().trim(), s.get("id"), u.line()));
                gap.runs++;
                gap.chars += u.chars();
                if (u.chars() == u.lineChars()) gap.wholeLines++;
            }
        }
        var ordered = groups.entrySet().stream().sorted((a, b) -> Integer.compare(b.getValue().chars, a.getValue().chars))
                .map(e -> {
                    var g = e.getValue();
                    return rec("signature", e.getKey(), "runs", g.runs, "chars", g.chars, "whole_lines", g.wholeLines, "example",
                            g.example, "source", g.source, "line", g.line);
                }).toList();
        return rec("report", "unexplained", "ok", parsed > 0, "sources", sources.size(), "parsed", parsed,
                "content_chars", content, "claimed_chars", claimed, "coverage", measure(claimed, content),
                "coverage_is", CONTENT_MEASURE, "groups", ordered, "failures", failures);
    }

    private record Candidate(Family family, Profile profile, int shared, GbNumber share) {}

    public static Map<String, Object> infer(List<?> sources) { return infer(sources, NOTHING); }
    public static Map<String, Object> infer(List<?> sources, Object supplied) {
        var o = options(supplied);
        Object holdout = o.get("holdout");
        BigDecimal exact = exactDecimal(holdout);
        int cut = sources.size();
        if (exact != null) {
            if (exact.signum() > 0) {
                if (exact.compareTo(BigDecimal.valueOf(cut)) >= 0) {
                    throw holdoutRefusal(exact.stripTrailingZeros().toPlainString(), cut);
                }
                cut -= exact.setScale(0, RoundingMode.FLOOR).intValueExact();
            }
        } else {
            GbNumber value = number(holdout);
            double inexact = value.doubleValue();
            if (inexact > 0 && inexact >= cut) throw holdoutRefusal(value.toString(), cut);
            if (inexact > 0) cut = (int) Math.ceil(cut - inexact);
        }
        return inferFrom(sources.subList(0, cut), sources.subList(cut, sources.size()), o, null, List.of());
    }

    private static GbError holdoutRefusal(String holdout, int sources) {
        return error(2953, 13, "ari_discover.infer: holdout of " + holdout
                + " leaves nothing to infer from (" + sources + " sources)");
    }

    private static String percent(Object n) { return scaled(n, 100, 1); }

    private static String nearMiss(Corpus c) {
        Set<String> signatures = new LinkedHashSet<>();
        for (Profile p : c.profiles) for (Family f : p.families) signatures.add(f.signature);
        var list = List.copyOf(signatures);
        List<String> notes = new ArrayList<>();
        for (int i = 0; i < list.size() && notes.size() < 3; i++) {
            String[] a = list.get(i).split(" ");
            for (int j = i + 1; j < list.size() && notes.size() < 3; j++) {
                String[] b = list.get(j).split(" ");
                if (a.length != b.length || a.length <= 2) continue;
                int index = -1, count = 0;
                for (int k = 0; k < a.length; k++) if (!a[k].equals(b[k])) { index = k; count++; }
                if (count == 1) notes.add(String.format("%c%s%c and %c%s%c differ only at token %d (%c%s%c against %c%s%c)",
                        96, list.get(i), 96, 96, list.get(j), 96, index + 1, 96, a[index], 96, 96, b[index], 96));
            }
        }
        return notes.isEmpty() ? "" : ". Near misses, which may be one family whose column is constant in some files: "
                + String.join("; ", notes) + ". If that column is a column, lowering minimum_support with the reason written down lets the files that agree decide";
    }

    private static List<Field> totalFields(Inferred in, String token, String example) {
        var money = in.fields.stream().filter(f -> f.type.equals("money")).toList();
        GbNumber one = GbNumber.integer(1);
        if (money.size() < 2) return List.of(new Field("group_total", "right of " + token, "money", " as money", false, 0, 0,
                example, one, "the closing amount of the run, by its own label"));
        return money.stream().map(f -> {
            int lo = in.columns.stream().mapToInt(c -> c.cpEnd + 1).filter(x -> x <= f.cpStart).max().orElse(0);
            int hi = f.cpStart + f.cpLength + 1;
            return new Field("group_total_" + f.name, "down 0 of " + token + " first money within columns " + lo + "-" + hi,
                    "money", " as money", true, 0, 0, example, one,
                    "the run's total of " + f.name + ", on its label's line under that column");
        }).toList();
    }

    private static Inferred applyFields(Inferred original, List<?> decisions) {
        List<Field> fields = original.fields;
        for (Object item : decisions) {
            var d = source(item);
            String kind = (String) d.get("decision");
            if (kind.equals("row_family") || kind.equals("variant")) continue;
            List<Field> next = new ArrayList<>();
            boolean hit = false;
            for (Field f : fields) {
                if (!f.name.equals(d.get("field"))) next.add(f);
                else {
                    hit = true;
                    if (!kind.equals("drop_field")) {
                        String name = kind.equals("rename_field") ? (String) d.get("to") : f.name;
                        String as = kind.equals("field_type") ? ("text".equals(d.get("as")) ? "" : " as " + d.get("as")) : f.asType;
                        next.add(new Field(name, f.locator, f.type, as, f.positional, f.cpStart, f.cpLength, f.example, f.consistency, f.why));
                    }
                }
            }
            if (!hit) {
                String verb = kind.equals("rename_field") ? "rename" : kind.equals("drop_field") ? "drop" : "convert";
                throw error(3182, 17, "ari_discover.refine: this specification has no field '" + d.get("field") + "' to " + verb
                        + " -- its fields are " + String.join(", ", fields.stream().map(Field::name).toList()));
            }
            fields = next;
        }
        return new Inferred(fields, original.questions, original.heading, original.columns);
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> records(Map<String, ?> data, String name) {
        return (List<Map<String, Object>>) data.get(name);
    }

    private static Map<String, Object> inferFrom(List<?> sources, List<?> held, Map<String, ?> o, Corpus prepared, List<?> decisions) {
        Corpus c = prepared == null ? profileCorpus(sources, o, null) : prepared;
        List<Candidate> candidates = new ArrayList<>();
        Candidate best = null;
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Profile p : c.profiles) for (Family f : p.families) counts.merge(f.signature, 1, Integer::sum);
        for (Profile p : c.profiles) {
            for (Family f : p.families) {
                int hits = counts.get(f.signature);
                if (supported(f.count, p.contentLines, o, "minimum_family_share") && supported(hits, c.sources, o, "minimum_support")) {
                    var next = new Candidate(f, p, hits, fraction(f.count, p.contentLines));
                    candidates.add(next);
                    if (best == null || f.count > best.family.count) best = next;
                }
            }
        }
        if (best == null) return rec("ok", false, "message", "no row family is both DOMINANT within a source (at least "
                + percent(o.get("minimum_family_share")) + "% of its content lines) and present in at least " + percent(o.get("minimum_support"))
                + "% of the " + c.sources + " sources, so there is no repeating structure to write a specification against" + nearMiss(c),
                "spec", "", "fields", List.of(), "questions", List.of(), "alternatives", List.of(), "decisions", decisions,
                "section_fields", List.of(), "section_pattern", "", "trained_on", sources.size(), "holdout", UNKNOWN, "corpus", c);
        String chosenBy = "dominance";
        for (Object item : decisions) {
            var d = source(item);
            if (!"row_family".equals(d.get("decision"))) continue;
            String signature = (String) d.get("signature");
            Candidate alternate = null;
            for (Profile p : c.profiles) {
                for (Family f : p.families) {
                    if (f.signature.equals(signature)) {
                        alternate = new Candidate(f, p, counts.get(signature), fraction(f.count, p.contentLines));
                        break;
                    }
                }
                if (alternate != null) break;
            }
            if (alternate == null) throw error(3098, 17, "ari_discover.refine: no row family with signature '" + signature
                    + "' appears anywhere in this corpus -- the families are: " + String.join(" | ", counts.keySet()));
            best = alternate;
            chosenBy = "decision";
        }
        Family family = best.family;
        Profile p = best.profile;
        Set<String> altSeen = new LinkedHashSet<>();
        List<Map<String, Object>> alternatives = new ArrayList<>();
        for (Candidate candidate : candidates) {
            var f = candidate.family;
            if (!f.signature.equals(family.signature) && altSeen.add(f.signature)) {
                alternatives.add(rec("kind", "row_family", "signature", f.signature, "lines", f.count, "share", candidate.share,
                        "sources", candidate.shared, "why_not", "it clears both thresholds but holds " + f.count
                                + " lines against the chosen family's " + family.count));
            }
        }
        var in = applyFields(inferFields(p.grid, family, p.furniture.lines, o), decisions);
        var sections = sections(p.grid, p.families, family, p.furniture.lines, o);
        var labels = corpusLabels(c.profiles, family.signature, o);
        var furniture = corpusFurniture(c.profiles);
        @SuppressWarnings("unchecked")
        var page = (List<String>) furniture.get("directive");
        alternatives.addAll(records(furniture, "alternatives"));
        if (labels.totals.size() > 1) {
            alternatives.add(rec("kind", "section_total_label", "candidate", "\"" + labels.totals.get(0) + "\"", "supported_by", 1,
                    "why_not", "the corpus uses " + labels.totals.size()
                            + " wordings for this label, so a single literal describes only some sources; the locator is an alternation of all of them"));
        }
        SectionSpec sect = null;
        List<Field> sectionFields = new ArrayList<>();
        if (sections.heading != null) {
            String lit = sections.heading.literal, pattern = lit;
            if (labels.headings.size() > 1) {
                String token = labelToken(labels.headings);
                pattern = token.isEmpty() ? "" : token.substring(1, token.length() - 1);
            }
            if (spans(p.grid.get(sections.heading.lines.get(0) - 1).text).stream().anyMatch(s -> s.kind.equals("number"))) {
                sectionFields.add(new Field(lit.toLowerCase(Locale.ROOT).replace(' ', '_') + "_no", "right of \"" + lit + "\"",
                        "integer", " as integer", false, 0, 0, lit, GbNumber.integer(1),
                        "the number following \"" + lit + "\", which names the section"));
            }
            if (sections.total != null) {
                String token = labelToken(labels.totals);
                if (token.isEmpty()) token = "\"" + sections.total.literal + "\"";
                sectionFields.addAll(totalFields(in, token, sections.total.literal));
            }
            sect = new SectionSpec(lit, pattern, sectionFields);
        }
        String spec = writeSpec(family, in, sect, page, checkedStart(family, p));
        var sc = validate(sources, spec, o);
        var st = anchorStability(sources, family.signature, o, c.profiles);
        var rc = regionCoverage(sources, spec, family.signature, o, c.profiles);
        int positional = (int) in.fields.stream().filter(Field::positional).count();
        var questions = new ArrayList<>(in.questions);
        if ((int) rc.get("agreeing") < sources.size()) {
            questions.add(rec("field", "(the whole specification)", "kind", "regions", "example", rc.get("agreeing") + "/" + sources.size(),
                    "why", "this specification finds the right number of sections in only " + rc.get("agreeing") + " of " + sources.size()
                            + " sources, while parsing all of them without error. It was built from one source (" + p.id
                            + ") and the corpus is not uniform: pagination style, the total's label and the column layout each differ between sources, and none of those differences makes a parse FAIL.",
                    "options", List.of("split the corpus into variants and generate one specification each (design §13)",
                            "keep only the fields and directives that hold across every source",
                            "supply the variations so one specification can carry alternates")));
        }
        if (positional > 0 && (int) st.get("dominant_sources") < sources.size()) {
            questions.add(rec("field", "(all positional fields)", "kind", "layout", "example", st.get("dominant"),
                    "why", "this specification uses " + positional + " positional field(s), and the corpus does NOT have one layout: "
                            + st.get("layouts") + " distinct column structures across " + sources.size() + " sources, the commonest covering only "
                            + st.get("dominant_sources") + ". A `columns`"
                            + " rule built from one of them reads the WRONG COLUMNS on the others, and does so silently -- the values are still plausible and nothing is unknown.",
                    "options", List.of("keep only the anchor-relative fields, and accept fewer",
                            "split the corpus into variants and generate one specification each (design §13)",
                            "supply an anchor so the field stops needing a column")));
        }
        Object holdout = UNKNOWN;
        if (!held.isEmpty()) {
            var hv = validate(held, spec, o);
            var hr = regionCoverage(held, spec, family.signature, o, null);
            holdout = rec("sources", held.size(), "source_coverage", hv.get("source_coverage"), "region_coverage", hr.get("coverage"),
                    "rows", hv.get("rows"), "unknown_rate", hv.get("unknown_rate"), "regions_per_source", hr.get("per_source"));
        }
        sc.putAll(rec("positional_dependence", in.fields.isEmpty() ? 0 : fraction(positional, in.fields.size()),
                "anchor_stability", st.get("stability"), "layouts", st.get("layouts"), "region_coverage", rc.get("coverage"),
                "regions_per_source", rc.get("per_source"), "fields_located", in.fields.size(), "fields_unlocatable", in.questions.size()));
        return rec("ok", true, "spec", spec, "trained_on", sources.size(), "holdout", holdout, "built_from", p.id,
                "family_chosen_by", chosenBy, "decisions", decisions, "alternatives", alternatives, "family_share", best.share,
                "nested", sect != null, "sections", sections, "section_fields", sectionFields, "section_pattern", sect == null ? "" : sect.pattern,
                "page_directive", page, "furniture_note", furniture.get("why"), "labels", labels, "family", family, "shared_by", best.shared,
                "fields", in.fields, "questions", questions, "heading", in.heading, "scorecard", sc, "corpus", c);
    }

    public static Map<String, Object> refine(List<?> sources, Object proposal, Object decisions) {
        return refine(sources, proposal, decisions, NOTHING);
    }

    public static Map<String, Object> refine(List<?> sources, Object proposal, Object decisions, Object supplied) {
        var o = options(supplied);
        String prefix = "ari_discover.refine: the second argument is the proposal being revised";
        String signature = " -- refine(sources, proposal, decisions [, options])";
        if (proposal != NOTHING) {
            if (!(proposal instanceof Map<?, ?> p)) throw error(2598, 13, prefix + ", not a " + GbKinds.type(proposal) + signature);
            if (!p.containsKey("spec")) throw error(2603, 13, prefix + " (a record from `infer`), and this one carries no `spec`" + signature);
        }
        var ds = checkDecisions(decisions);
        List<?> train = sources;
        for (Object item : ds) {
            var d = source(item);
            if (!"variant".equals(d.get("decision"))) continue;
            List<?> ids = (List<?>) d.get("sources");
            var kept = train.stream().filter(s -> ids.contains(source(s).get("id"))).toList();
            if (kept.size() != ids.size()) {
                var have = train.stream().map(s -> GbPrint.format(source(s).get("id"))).toList();
                var missed = ids.stream().map(GbPrint::format).filter(s -> !have.contains(s)).toList();
                throw error(2637, 17, "ari_discover.refine: the variant names source(s) this corpus does not contain: "
                        + String.join(", ", missed) + " -- it holds " + String.join(", ", have));
            }
            train = kept;
        }
        return inferFrom(train, List.of(), o, null, ds);
    }

    private static int served(List<?> sources, Map<String, Object> proposal, Object options, List<Profile> profiles) {
        if (!Boolean.TRUE.equals(proposal.get("ok"))) return 0;
        var family = (Family) proposal.get("family");
        return (int) regionCoverage(sources, (String) proposal.get("spec"), family.signature, options, profiles).get("agreeing");
    }

    public static Map<String, Object> variants(Object sources) { return variants(sources, NOTHING); }
    public static Map<String, Object> variants(Object suppliedSources, Object supplied) {
        var o = options(supplied);
        if (!(suppliedSources instanceof List<?> sources)) throw error(2733, 9, "ari_discover.variants expects an array of sources");
        if (sources.isEmpty()) throw error(2736, 9, "ari_discover.variants: the corpus is empty");
        var c = profileCorpus(sources, o, null);
        Map<String, List<Integer>> keyed = new LinkedHashMap<>();
        for (int i = 0; i < sources.size(); i++) keyed.computeIfAbsent(grammarKey(c.profiles.get(i)), ignored -> new ArrayList<>()).add(i);
        List<Map<String, Object>> groups = new ArrayList<>(), per = new ArrayList<>();
        var one = inferFrom(sources, List.of(), o, c, List.of());
        int oneServed = served(sources, one, o, c.profiles), n = sources.size(), splitServed = 0;
        var single = rec("served", oneServed, "sources", n, "ok", one.get("ok"), "spec", one.get("spec"));
        if (keyed.size() == 1) {
            String grammar = keyed.keySet().iterator().next();
            groups.add(rec("grammar", grammar, "n", n, "sources", sources.stream().map(s -> source(s).get("id")).toList()));
            return rec("ok", true, "recommendation", "one", "groups", groups, "one", single, "split", UNKNOWN,
                    "message", "every source in this corpus has the same detail row grammar (" + grammar
                            + "), so there is only one report form here. The differences between sources -- notation, layout, label wording, pagination -- are carried by one specification, which serves "
                            + oneServed + " of " + n + " sources.");
        }
        List<String> small = new ArrayList<>();
        Object min = o.get("minimum_variant_sources");
        for (var entry : keyed.entrySet()) {
            var indices = entry.getValue();
            var members = indices.stream().map(sources::get).toList();
            String grammar = entry.getKey();
            groups.add(rec("grammar", grammar, "n", indices.size(), "sources", members.stream().map(s -> source(s).get("id")).toList()));
            if (compareShare(indices.size(), 1, min) == GbNumber.Order.LESS) small.add(grammar);
            if (indices.size() < 2) {
                per.add(rec("grammar", grammar, "sources", indices.size(), "served", 0, "ok", false, "spec", ""));
            } else {
                var profiles = indices.stream().map(c.profiles::get).toList();
                var proposal = inferFrom(members, List.of(), o, profileCorpus(members, o, profiles), List.of());
                int served = served(members, proposal, o, profiles);
                splitServed += served;
                per.add(rec("grammar", grammar, "sources", indices.size(), "served", served, "ok", proposal.get("ok"), "spec", proposal.get("spec")));
            }
        }
        var split = rec("served", splitServed, "sources", n, "per_group", per);
        String why, recommendation;
        if (oneServed == 0 && splitServed == 0) {
            recommendation = "none";
            why = "there is nothing here to split. " + groups.size() + " distinct detail grammars across " + n
                    + " sources, and NO arrangement serves a single source -- neither one specification for the corpus nor one per grammar. "
                    + GbPrint.format(one.getOrDefault("message", UNKNOWN));
        } else if (!small.isEmpty()) {
            recommendation = "more_samples";
            why = "this corpus holds " + groups.size() + " distinct detail row grammars, but " + small.size() + " of them "
                    + (small.size() == 1 ? "is" : "are") + " carried by fewer than " + min + " sources (" + String.join("; ", small)
                    + "). Splitting would serve " + splitServed + " of " + n + " sources against " + oneServed
                    + ", so the split may well be right -- but a specification generated from one or two samples cannot be distinguished from one fitted to them, so what is needed is more samples of those forms rather than a decision (design §13).";
        } else if (splitServed > oneServed) {
            recommendation = "split";
            why = "one specification serves " + oneServed + " of " + n + " sources; one specification per grammar serves "
                    + splitServed + ". These are materially different report forms, not one form with variation in it, and the detail rows are where they differ: "
                    + String.join("  vs  ", keyed.keySet());
        } else {
            recommendation = "one";
            why = "one specification serves " + oneServed + " of " + n + " sources and " + groups.size() + " separate ones serve "
                    + splitServed + ", so the difference between these grammars is one a single specification already carries. §13's first remedy -- one specification with alternate sections -- applies.";
        }
        return rec("ok", !recommendation.equals("none"), "recommendation", recommendation, "groups", groups, "one", single,
                "split", split, "message", why);
    }

    public static String explain(Object value) { return explain(value, NOTHING); }
    public static String explain(Object value, Object supplied) {
        var o = options(supplied);
        if (value instanceof Profile p) return explainProfile(p);
        if (value instanceof Map<?, ?> map) {
            var data = source(map);
            if (data.containsKey("spec")) return explainProposal(data, o);
            if ("unexplained".equals(data.get("report"))) return explainUnexplained(data);
        }
        throw error(3563, 9, "ari_discover.explain takes a PROPOSAL (from `infer` or `refine`), a PROFILE (from `profile`, "
                + "`profile_source`, or one of `profile_corpus`'s), or an UNEXPLAINED report (from `unexplained`), and this record is none of them. A "
                + "`variants` result explains itself: read its `why`.");
    }

    private static String explainProfile(Profile p) {
        var lines = new ArrayList<>(List.of("source: " + p.id, "  physical lines   " + p.physicalLines + "   (" + p.bytes + " bytes)",
                "  blank            " + p.blankLines, "  content          " + p.contentLines, "  furniture        " + p.furniture.lines.size()
                        + "   pages " + p.furniture.pages + " (" + p.furniture.evidence + ")"));
        if (!p.furniture.why.isEmpty()) lines.add("                   " + p.furniture.why);
        lines.add("  row families     " + p.families.size());
        p.families.stream().sorted(Comparator.comparingInt(Family::count).reversed()).limit(8)
                .forEach(f -> lines.add(String.format(Locale.ROOT, "    %5d  %s", f.count, f.signature)));
        if (p.families.size() > 8) lines.add("    ...   " + (p.families.size() - 8) + " more");
        return String.join("\n", lines);
    }

    private static String scaled(Object v, int scale, int divide) {
        if (v == UNKNOWN) return GbPrint.format(UNKNOWN);
        BigDecimal exact = exactDecimal(v);
        if (exact != null) {
            return exact.multiply(BigDecimal.valueOf(scale)).setScale(0, RoundingMode.FLOOR)
                    .divide(BigDecimal.valueOf(divide)).stripTrailingZeros().toPlainString();
        }
        return GbPrint.formatDouble(Math.floor(number(v).doubleValue() * scale) / divide);
    }

    private static String explainUnexplained(Map<String, ?> p) {
        List<String> lines = new ArrayList<>();
        var failures = records(p, "failures");
        if (Boolean.FALSE.equals(p.get("ok"))) {
            lines.add("NOTHING WAS READ");
            failures.forEach(f -> lines.add("  " + f.get("id") + ": " + f.get("why")));
            return String.join("\n", lines);
        }
        var groups = records(p, "groups");
        lines.add("what the specification never saw -- " + p.get("parsed") + " of " + p.get("sources") + " source(s)");
        lines.add("  explained     " + scaled(p.get("coverage"), 1000, 10) + "%   (" + p.get("claimed_chars") + " of "
                + p.get("content_chars") + " non-blank characters)");
        lines.add("  unread shapes " + groups.size());
        if (!failures.isEmpty()) {
            lines.add("  UNPARSED      " + failures.size() + " source(s)");
            failures.forEach(f -> lines.add("                " + f.get("id") + ": " + f.get("why")));
        }
        lines.add("");
        lines.add("UNREAD, most text first");
        if (groups.isEmpty()) lines.add("  nothing: every non-blank character is claimed by a rule");
        for (var g : groups) {
            lines.add("");
            lines.add("  " + g.get("signature"));
            lines.add("      " + g.get("chars") + " characters over " + g.get("runs") + " run(s), "
                    + g.get("whole_lines") + " of them a whole unread line");
            lines.add("      e.g. " + g.get("source") + ":" + g.get("line") + "  " + GbPrint.quote((String) g.get("example")));
        }
        lines.add("");
        lines.add("NOTHING HERE IS A PROPOSAL. These are spans no rule claimed; whether any of them SHOULD be read is the reviewer's call.");
        return String.join("\n", lines);
    }

    private static String decisionText(Map<String, ?> d) {
        return switch ((String) d.get("decision")) {
            case "row_family" -> "use the row family " + d.get("signature");
            case "rename_field" -> "rename " + d.get("field") + " to " + d.get("to");
            case "drop_field" -> "drop the field " + d.get("field");
            default -> "convert " + (d.containsKey("field") ? d.get("field") : "unknown") + " as "
                    + (d.containsKey("as") ? d.get("as") : "unknown");
        };
    }

    private static String explainProposal(Map<String, ?> p, Map<String, ?> options) {
        if (Boolean.FALSE.equals(p.get("ok"))) return "NO SPECIFICATION WAS PROPOSED\n  " + p.get("message");
        var family = (Family) p.get("family");
        var corpus = (Corpus) p.get("corpus");
        var sc = source(p.get("scorecard"));
        var labels = (CorpusLabels) p.get("labels");
        var sections = (Sections) p.get("sections");
        var decisions = records(p, "decisions");
        var questions = records(p, "questions");
        var alt = records(p, "alternatives");
        var page = (List<?>) p.get("page_directive");
        List<String> lines = new ArrayList<>();
        lines.add("specification inferred from " + p.get("trained_on") + " source(s)");
        lines.add("  built from    " + p.get("built_from") + "   (the column boundaries and the section heading are read from this one source; the family and the label patterns come from the corpus)");
        lines.add("  row family    " + family.signature);
        lines.add("                " + family.count + " lines there, " + p.get("shared_by") + " of " + corpus.sources
                + " sources carry it, " + percent(p.get("family_share")) + "% of its source's content lines");
        lines.add("  chosen by     " + p.get("family_chosen_by"));
        lines.add(options.get("llm") == NOTHING ? "  llm           not used; every rule below is deterministic" : "  llm           an advisor was supplied");
        if (!decisions.isEmpty()) {
            lines.add("  decisions     " + decisions.size() + " applied");
            decisions.forEach(d -> lines.add("                " + decisionText(d)));
        }
        lines.add("");
        lines.add("RULES");
        if (!page.isEmpty()) {
            lines.add("");
            lines.add("  " + page.get(1).toString().trim());
            lines.add("      what      page furniture, stripped before anything else is located");
            lines.add("      evidence  " + corpus.sources + " source(s) profiled; " + p.get("furniture_note"));
        }
        String right = number(sc.get("region_coverage"))
                .calculate(GbNumber.Operator.MULTIPLY, number(sc.get("sources")), code -> {}).toString();
        if (Boolean.TRUE.equals(p.get("nested"))) {
            lines.add("");
            lines.add("  section groups repeats starts(/^" + p.get("section_pattern") + " /)");
            lines.add("      what      one section per run of detail rows");
            lines.add("      anchor    the literal \"" + sections.heading.literal + "\", found by POSITION (what consistently precedes a run), never by vocabulary");
            lines.add("      evidence  " + sections.runs + " run(s) in the source it was built from; the heading literal was read from "
                    + labels.sources + " source(s) carrying this family");
            lines.add("      succeeded " + right + " of " + sc.get("sources")
                    + " sources report the number of sections their own detail rows say are there");
        }
        for (String name : List.of("section_fields", "fields")) {
            for (Object item : (List<?>) p.get(name)) {
                Field f = (Field) item;
                lines.add("");
                lines.add("  field " + f.name + ": " + f.locator + f.asType);
                lines.add("      what      " + f.why);
                lines.add("      anchor    " + (f.positional ? "none -- this field is located by COLUMN " + f.cpStart + "-" + (f.cpStart + f.cpLength - 1)
                        : "the " + f.type + " span itself; the row carries no literal to anchor to, so the locator counts spans of a type"));
                lines.add("      evidence  every row of the family agrees on the type (" + percent(f.consistency) + "% consistent); example " + f.example);
                lines.add("      columns   " + (f.positional ? "YES -- it breaks silently if the report drifts, which is why allow_fixed_columns defaults to false"
                        : "no -- it survives a change of indent or column width"));
            }
        }
        if (!questions.isEmpty()) {
            lines.add("");
            lines.add("OPEN QUESTIONS (§10) -- " + questions.size());
            for (var q : questions) {
                lines.add("");
                lines.add("  " + q.get("field") + "   [" + q.get("kind") + "]");
                lines.add("      " + q.get("why"));
                for (Object opt : (List<?>) q.get("options")) lines.add("      - " + opt);
            }
        }
        lines.add("");
        lines.add("ALTERNATIVES CONSIDERED (§12) -- " + alt.size());
        if (alt.isEmpty()) lines.add("  none: no other candidate cleared the thresholds");
        for (var a : alt) {
            lines.add("");
            lines.add("  [" + a.get("kind") + "] " + (a.containsKey("signature")
                    ? a.get("signature") + "   " + a.get("lines") + " lines, " + a.get("sources") + " source(s)" : a.get("candidate")));
            lines.add("      rejected: " + a.get("why_not"));
        }
        lines.add("");
        lines.add("SCORED BY `ari` ITSELF, never by the model that proposed it");
        lines.add("  sources parsed      " + sc.get("parsed") + " / " + sc.get("sources"));
        lines.add("  sections right in   " + right + " / " + sc.get("sources"));
        lines.add("  rows extracted      " + sc.get("rows"));
        lines.add("  unknown cells       " + scaled(sc.get("unknown_rate"), 1000, 10) + "%");
        lines.add("  anchor stability    " + scaled(sc.get("anchor_stability"), 100, 100) + "   (" + sc.get("layouts") + " distinct column layouts)");
        lines.add("  positional fields   " + percent(sc.get("positional_dependence")) + "%");
        lines.add("  content coverage    " + scaled(sc.get("content_coverage"), 1000, 10) + "%   (" + sc.get("claimed_chars")
                + " of " + sc.get("content_chars") + " non-blank characters on non-furniture lines)");
        lines.add("  rule collisions     " + scaled(sc.get("collision_rate"), 1000, 10) + "%   of " + sc.get("claims") + " value claims");
        lines.add("                      coverage is not a grade: a report carries text no specification should read. Run "
                + "`ari_discover.unexplained` to see WHAT is unread.");
        for (Object metric : (List<?>) sc.get("not_computable")) lines.add(String.format(Locale.ROOT, "  %-20snot computable", metric));
        return String.join("\n", lines);
    }
}
