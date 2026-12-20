package org.gbasic.migration.stdlib;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbText;

/**
 * Anchor-relative report extraction (stdlib/ari.bas).
 * Caller patterns and replacements use Java 17 regex syntax; PCRE2-only syntax
 * (such as branch-reset groups, recursion and \K) is not translated. Java
 * character classes, newline, Unicode, and zero-width matching semantics and
 * replacement escaping/group references apply. Malformed bytes read by GbFs
 * survive as escaped bytes; Java has no PCRE2 match-limit API.
 * Output positions and column locators count code points, not UTF-16 units.
 */
public final class Ari {
    private static final List<String> BUILTINS = List.of("date", "money", "integer", "decimal", "text");
    private static final Map<String, List<String>> DIALECTS = ordered(Map.of(
            "date", List.of("dmy", "mdy"), "money", List.of("ledger", "statement")), List.of("date", "money"));
    private static final String COVERAGE_IS = "non-blank characters on non-furniture lines claimed by a field rule or a section heading, over all non-blank characters on those lines; a value converted to `unknown` claims nothing";
    private static final String COLLISIONS_ARE = "value claims whose character extent overlaps another rule's claim, over all value claims; two structural markers naming the same literal do not count, since a section heading and a field anchored on it name it deliberately";

    public record Page(String kind, String pattern, int drop) {}
    public record MoneyPattern(String re, boolean neg, String sense) {}
    public record DatePattern(String re, String kind, boolean needsDialect) {}
    public record Field(String name, String locator, String type, boolean wraps) {}
    public record Rule(String re, boolean neg, String dialect, String repl) {}
    public record CustomType(List<Rule> rules, String base) {}
    public record Section(String name, boolean repeats, String starts, String ends, List<Field> fields,
                          List<Section> sections, List<Field> rows, boolean hasRows, String rowContinue,
                          Map<String, String> usings) {}
    public record Spec(Page page, Object root, Map<String, CustomType> types, List<String> strayUsings) {}
    public record Diagnostic(String path, String reason, Object line) {}
    public record Finding(String what, int count, String hint) {}
    public record Claim(String path, String field, String kind, String rule, String type, String text,
                        int line, int start, int length) {}
    public record Unclaimed(int line, int start, int length, String text, int chars, int lineChars) {}
    public record Collision(int line, int start, int length, String text, List<String> paths) {}
    public record Result(boolean ok, String message, Object value, int lines, List<Diagnostic> diagnostics) {}
    public record Inspection(Result result, List<Finding> findings) {}
    public record Trace(Result result, List<Claim> claims, List<Unclaimed> unclaimed, int contentChars,
                        int claimedChars, Object contentCoverage, String contentCoverageIs,
                        List<Collision> collisions, Integer collisionsInvolved, Object collisionRate,
                        String collisionRateIs) {}

    private record Grid(String text, int line) {}
    private record Extent(int start, int end) {}
    private record At(Grid row, Extent extent) {}
    private record Located(String span, int base, List<Extent> anchors) {}
    private record Vertical(int direction, int lo, int hi, String token, String inner) {}
    private record Resolved(Object value, String why, String type, List<At> values, List<At> anchors) {}
    private record Evaluation(Result result, List<Grid> grid, List<Claim> claims) {}

    private Ari() {}

    public static List<MoneyPattern> moneyPatterns() {
        return AriValues.MONEY;
    }

    public static List<DatePattern> datePatterns() {
        return AriValues.DATES;
    }

    public static Map<String, List<String>> typeDialects() {
        return DIALECTS;
    }

    public static List<String> builtinTypes() {
        return BUILTINS;
    }

    public static Result parse(String reportText, String specText) {
        return evaluate(reportText, specText, false).result;
    }

    public static Result importReport(Path path, String specText) throws IOException {
        return parse(String.join("\n", Files.readAllLines(path, StandardCharsets.UTF_8)), specText);
    }

    public static List<String> cleanGrid(String reportText, String specText) {
        return grid(reportText, ariParseSpec(specText).page).stream().map(Grid::text).toList();
    }

    public static Inspection inspect(String reportText, String specText) {
        Result result = parse(reportText, specText);
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Diagnostic d : result.diagnostics) {
            counts.merge(d.path.replaceAll("\\[[0-9]+\\]", "[]") + " :: " + d.reason, 1, Integer::sum);
        }
        return new Inspection(result, counts.entrySet().stream().map(e -> {
            String key = e.getKey();
            String hint = key.contains("two-digit-year")
                    ? "declare `using century: 20` (or 19) on the enclosing section"
                    : key.contains("ambiguous-date")
                    ? "declare `using date: dmy` (or mdy) on the enclosing section" : "";
            return new Finding(key, e.getValue(), hint);
        }).toList());
    }

    public static Spec ariParseSpec(String text) {
        String[] lines = lines(text);
        Page page = new Page("none", "", 0);
        Map<String, CustomType> types = new LinkedHashMap<>();
        Object root = UNKNOWN;
        List<String> stray = new ArrayList<>();
        for (int i = 0; i < lines.length;) {
            String t = lines[i].trim();
            if (t.isEmpty() || t.startsWith("'")) {
                i++;
                continue;
            }
            int end = blockEnd(lines, i, lines.length);
            if (t.startsWith("page:")) {
                String kind = page.kind;
                String pattern = page.pattern;
                int drop = page.drop;
                for (int j = i + 1; j < end; j++) {
                    String option = lines[j].trim();
                    Matcher marker = match("^break:[ ]*(.*)$", option);
                    Matcher count = match("^drop:[ ]*([0-9]+)", option);
                    if (marker != null) {
                        String token = marker.group(1).trim();
                        kind = token.equals("formfeed") ? "formfeed" : "regex";
                        if (kind.equals("regex")) {
                            pattern = unquote(token);
                        }
                    }
                    if (count != null) {
                        drop = index(count.group(1));
                    }
                }
                page = new Page(kind, pattern, drop);
            } else if (t.startsWith("section ")) {
                Section section = section(t, lines, i, end);
                if (section != null) {
                    root = section;
                }
            } else {
                Matcher type = match("^type[ ]+([A-Za-z_][A-Za-z0-9_]*)[ ]*:", t);
                if (type != null) {
                    types.put(type.group(1), type(lines, i + 1, end));
                } else {
                    if (t.startsWith("using ")) {
                        stray.add(t);
                    }
                    i++;
                    continue;
                }
            }
            i = end;
        }
        return new Spec(page, root, immutable(types), List.copyOf(stray));
    }

    private static Section section(String header, String[] lines, int start, int end) {
        Matcher name = match("^section[ ]+([A-Za-z_][A-Za-z0-9_]*)", header);
        if (name == null) {
            return null;
        }
        return sectionBody(name.group(1), match("[ ]repeats([ ]|:|$)", header) != null,
                group("starts\\(([^)]*)\\)", header), group("ends\\(([^)]*)\\)", header),
                lines, start + 1, end, indent(lines[start]) + 1);
    }

    private static Section sectionBody(String name, boolean repeats, String starts, String ends,
                                       String[] lines, int at, int end, int base) {
        List<Field> fields = new ArrayList<>();
        List<Section> children = new ArrayList<>();
        List<Field> rows = List.of();
        Map<String, String> usings = new LinkedHashMap<>();
        String continuation = "";
        boolean hasRows = false;
        for (int i = at; i < end;) {
            String t = lines[i].trim();
            if (t.isEmpty() || t.startsWith("'")) {
                i++;
                continue;
            }
            if (indent(lines[i]) < base) {
                break;
            }
            if (t.startsWith("section ")) {
                int childEnd = blockEnd(lines, i, end);
                Section child = section(t, lines, i, childEnd);
                if (child != null) {
                    children.add(child);
                }
                i = childEnd;
                continue;
            }
            Matcher row = match("^rows[ ]*(continue\\(([^)]*)\\))?[ ]*:", t);
            if (row != null) {
                int childEnd = blockEnd(lines, i, end);
                rows = sectionBody("rows", false, "", "", lines, i + 1, childEnd,
                        indent(lines[i]) + 1).fields;
                hasRows = true;
                if (row.group(2) != null) {
                    continuation = row.group(2).trim();
                }
                i = childEnd;
                continue;
            }
            if (t.startsWith("field ")) {
                Field field = field(t.substring(6).trim());
                if (field != null) {
                    fields.add(field);
                }
            } else if (t.startsWith("using ")) {
                Matcher using = match("^using[ ]+(century|no[ ]+date)[ ]*:[ ]*(.*?)[ ]*$", t);
                if (using != null) {
                    usings.put(using.group(1).equals("century") ? "century" : "no date", using.group(2));
                } else {
                    using = match("^using[ ]+([A-Za-z_]+)[ ]*:[ ]*([A-Za-z_][A-Za-z0-9_]*)", t);
                    if (using != null) {
                        usings.put(using.group(1), using.group(2));
                    }
                }
            }
            i++;
        }
        return new Section(name, repeats, starts, ends, List.copyOf(fields), List.copyOf(children),
                rows, hasRows, continuation, immutable(usings));
    }

    private static Field field(String body) {
        int colon = body.indexOf(':');
        if (colon < 0) {
            return null;
        }
        String locator = body.substring(colon + 1).trim();
        Matcher type = match("[ ]+as[ ]+([A-Za-z_][A-Za-z0-9_]*)[ ]*$", locator);
        if (type != null) {
            locator = locator.substring(0, type.start()).trim();
        }
        Matcher wraps = match("[ ]+wraps[ ]*$", locator);
        return new Field(body.substring(0, colon).trim(),
                wraps == null ? locator : locator.substring(0, wraps.start()).trim(),
                type == null ? "" : type.group(1), wraps != null);
    }

    private static CustomType type(String[] lines, int lo, int hi) {
        String base = "text";
        List<Rule> rules = new ArrayList<>();
        for (int i = lo; i < hi; i++) {
            String t = lines[i].trim();
            Matcher output = match("^output:[ ]*([A-Za-z_]+)", t);
            if (output != null) {
                base = output.group(1);
            } else if (t.startsWith("/")) {
                List<String> parts = new ArrayList<>();
                int from = 1;
                for (int j = from; j < t.length(); j++) {
                    char c = t.charAt(j);
                    if (c == '\\' && j + 1 < t.length()) {
                        j++;
                    } else if (c == '/') {
                        parts.add(t.substring(from, j));
                        from = j + 1;
                        String rest = t.substring(from).trim();
                        if (rest.startsWith("->")) {
                            String action = rest.substring(2).trim();
                            rules.add(new Rule(parts.get(0), action.contains("negate"),
                                    action.contains("mdy") ? "mdy" : action.contains("dmy") ? "dmy" : "",
                                    parts.size() > 1 ? parts.get(1) : ""));
                            break;
                        }
                    }
                }
            }
        }
        return new CustomType(List.copyOf(rules), base);
    }

    private static void checkUsings(Section section, Map<String, CustomType> types, String path, List<String> errors) {
        section.usings.forEach((key, value) -> {
            String prefix = "`using " + key + ": " + value + "` in section `" + path + "`";
            List<String> known = DIALECTS.getOrDefault(key, List.of());
            if (key.equals("century")) {
                if (!value.matches("[0-9]{2}")) {
                    errors.add(prefix + ": a century is two digits, the ones a two-digit year"
                            + " is written after: `using century: 20` reads 26 as 2026.");
                }
            } else if (key.equals("no date")) {
                if (value.isEmpty()) {
                    errors.add("`using no date:` in section `" + path + "` names no token: write the text the report prints"
                            + " for no date, `using no date: 00/00/00`.");
                }
            } else if (!BUILTINS.contains(key)) {
                errors.add(prefix + " rebinds `" + key + "`, which is not a built-in type."
                        + " The built-in types are " + String.join(", ", BUILTINS) + ".");
            } else if (!known.contains(value) && !types.containsKey(value)) {
                errors.add(prefix + ": no type named `" + value + "` is declared"
                        + (types.isEmpty() ? "" : " -- the spec declares " + String.join(", ", types.keySet()))
                        + (known.isEmpty() ? "" : ", and the dialects of `" + key + "` are " + String.join(", ", known))
                        + ".");
            }
        });
        section.sections.forEach(c -> checkUsings(c, types, path + "." + c.name, errors));
    }

    private static void checkFields(Section section, List<String> known, String path, List<String> errors) {
        for (List<Field> fields : List.of(section.fields, section.rows)) {
            for (Field f : fields) {
                if (!f.type.isEmpty() && !known.contains(f.type)) {
                    errors.add("field `" + f.name + "` in section `" + path + "` is `as " + f.type
                            + "`, which is not a type: the types are " + String.join(", ", known) + ".");
                }
            }
        }
        section.sections.forEach(c -> checkFields(c, known, path + "." + c.name, errors));
    }

    private static String[] lines(String text) {
        return text.split("\n", -1);
    }

    private static int indent(String line) {
        int i = 0;
        while (i < line.length() && line.charAt(i) == ' ') {
            i++;
        }
        return i;
    }

    private static int blockEnd(String[] lines, int start, int end) {
        int base = indent(lines[start]);
        int i = start + 1;
        while (i < end && (lines[i].trim().isEmpty() || indent(lines[i]) > base)) {
            i++;
        }
        return i;
    }

    static Matcher match(String regex, String text) {
        Matcher m = Pattern.compile(regex).matcher(text);
        return m.find() ? m : null;
    }

    private static String group(String regex, String text) {
        Matcher m = match(regex, text);
        return m == null ? "" : m.group(1).trim();
    }

    private static String unquote(String token) {
        if (token.length() >= 2 && ((token.startsWith("\"") && token.endsWith("\""))
                || (token.startsWith("/") && token.endsWith("/")))) {
            return token.substring(1, token.length() - 1);
        }
        return token;
    }

    private static Extent token(String text, String token) {
        String value = unquote(token);
        if (token.length() >= 2 && token.startsWith("/") && token.endsWith("/")) {
            Matcher m = match(value, text);
            return m == null ? null : new Extent(m.start(), m.end());
        }
        int i = text.indexOf(value);
        return i < 0 ? null : new Extent(i, i + value.length());
    }

    private static List<Grid> grid(String text, Page page) {
        List<Grid> out = new ArrayList<>();
        String[] lines = lines(text);
        Pattern breaker = page.kind.equals("regex") ? Pattern.compile(page.pattern) : null;
        int drop = 0;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            if (drop > 0) {
                drop--;
            } else if ((page.kind.equals("formfeed") && line.indexOf('\f') >= 0)
                    || (breaker != null && breaker.matcher(line).find())) {
                drop = page.drop - 1;
            } else {
                out.add(new Grid(line, i + 1));
            }
        }
        return out;
    }

    private static int index(String digits) {
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return Integer.MAX_VALUE;
        }
    }

    private static Evaluation evaluate(String report, String specText, boolean trace) {
        Spec spec = ariParseSpec(specText);
        if (!(spec.root instanceof Section root)) {
            return failed("spec has no root section", List.of());
        }
        List<String> errors = new ArrayList<>();
        for (String stray : spec.strayUsings) {
            errors.add("`" + stray + "` is outside any section. A `using` binding applies to the section that declares it and"
                    + " everything nested inside it, so it has to be written inside one.");
        }
        checkUsings(root, spec.types, root.name, errors);
        List<String> known = new ArrayList<>(BUILTINS);
        known.addAll(spec.types.keySet());
        checkFields(root, known, root.name, errors);
        if (!errors.isEmpty()) {
            return failed(String.join(" ", errors), List.of());
        }
        List<Grid> grid = grid(report, spec.page);
        List<Extent> spans = instances(grid, 0, grid.size(), root);
        if (spans.isEmpty()) {
            return failed("root section not found in report", grid);
        }
        List<Diagnostic> diagnostics = new ArrayList<>();
        List<Claim> claims = new ArrayList<>();
        Map<String, Object> value = build(grid, spans.get(0), root, root.name, spec.types,
                Map.of(), diagnostics, trace ? claims : null);
        return new Evaluation(new Result(true, "", value, grid.size(), List.copyOf(diagnostics)),
                grid, List.copyOf(claims));
    }

    private static Evaluation failed(String message, List<Grid> grid) {
        return new Evaluation(new Result(false, message, UNKNOWN, grid.size(), List.of()), grid, List.of());
    }

    private static boolean lineMatches(Grid row, String marker) {
        return !marker.isEmpty() && token(row.text, marker) != null;
    }

    private static List<Extent> instances(List<Grid> grid, int lo, int hi, Section section) {
        List<Extent> spans = new ArrayList<>();
        if (section.starts.isEmpty()) {
            if (section.ends.isEmpty()) {
                return List.of(new Extent(lo, hi));
            }
            int start = lo;
            for (int i = lo; i < hi; i++) {
                if (lineMatches(grid.get(i), section.ends)) {
                    spans.add(new Extent(start, i));
                    if (!section.repeats) {
                        return spans;
                    }
                    start = i + 1;
                }
            }
            for (int i = start; i < hi; i++) {
                if (!grid.get(i).text.trim().isEmpty()) {
                    spans.add(new Extent(start, hi));
                    break;
                }
            }
            return spans;
        }
        String endMarker = section.ends.isEmpty() ? section.starts : section.ends;
        for (int i = lo; i < hi;) {
            if (!lineMatches(grid.get(i), section.starts)) {
                i++;
                continue;
            }
            int j = i + 1;
            while (j < hi && !lineMatches(grid.get(j), endMarker)) {
                j++;
            }
            spans.add(new Extent(i, j));
            if (!section.repeats) {
                break;
            }
            i = j;
        }
        return spans;
    }

    private static Located columns(String text, int lo, int hi) {
        int length = GbText.length(text);
        int start = GbText.offsetByCodePoints(text, 0, Math.min(lo, length));
        int end = hi >= length ? text.length() : GbText.offsetByCodePoints(text, 0, hi + 1);
        return new Located(text.substring(start, Math.max(start, end)), start, List.of());
    }

    private static Located locate(String line, String loc) {
        int base = 0;
        String text = line;
        Matcher within = match("[ ]+within[ ]+columns[ ]+([0-9]+)-([0-9]+)[ ]*$", loc);
        if (within != null) {
            Located clipped = columns(line, index(within.group(1)), index(within.group(2)));
            base = clipped.base;
            text = clipped.span;
            loc = loc.substring(0, within.start()).trim();
        }
        Matcher direct = match("^columns[ ]+([0-9]+)-([0-9]+)[ ]*$", loc);
        if (direct != null) {
            Located part = columns(text, index(direct.group(1)), index(direct.group(2)));
            return new Located(part.span, base + part.base, List.of());
        }
        Matcher side = match("^(right|left)[ ]+of[ ]+(.*)$", loc);
        if (side != null) {
            Extent anchor = token(text, side.group(2).trim());
            if (anchor == null) {
                return null;
            }
            boolean right = side.group(1).equals("right");
            return new Located(right ? text.substring(anchor.end) : text.substring(0, anchor.start),
                    right ? base + anchor.end : base, List.of(shift(anchor, base)));
        }
        Matcher between = match("^between[ ]+(.*)[ ]+and[ ]+(.*)$", loc);
        if (between != null) {
            Extent first = token(text, between.group(1).trim());
            if (first == null) {
                return null;
            }
            String tail = text.substring(first.end);
            Extent second = token(tail, between.group(2).trim());
            return second == null ? null : new Located(tail.substring(0, second.start), base + first.end,
                    List.of(shift(first, base), shift(second, base + first.end)));
        }
        return match("^(first|last)[ ]+([A-Za-z_]+)[ ]*$", loc) == null
                ? null : new Located(text, base, List.of());
    }

    private static Extent shift(Extent e, int base) {
        return new Extent(base + e.start, base + e.end);
    }

    private static Vertical vertical(String loc) {
        Matcher m = match("^(down|up)[ ]+([0-9]+-[0-9]+|[0-9]+-|-[0-9]+|[0-9]+|flush)[ ]+of[ ]+(.*)$", loc);
        if (m == null) {
            return null;
        }
        String distance = m.group(2);
        int lo = 1;
        int hi = Integer.MAX_VALUE;
        int dash = distance.indexOf('-');
        if (dash >= 0) {
            if (dash != 0) {
                lo = index(distance.substring(0, dash));
            }
            if (dash != distance.length() - 1) {
                hi = index(distance.substring(dash + 1));
            }
        } else if (!distance.equals("flush")) {
            lo = hi = index(distance);
        }
        String rest = m.group(3).trim();
        Matcher split = match("^(\"[^\"]*\"|/[^/]*/)[ ]*(.*)$", rest);
        return new Vertical(m.group(1).equals("down") ? 1 : -1, lo, hi,
                split == null ? rest : split.group(1), split == null ? "" : split.group(2).trim());
    }

    private static Resolved resolve(List<Grid> block, Field field, Map<String, CustomType> types,
                                     Map<String, String> usings) {
        String locator = field.locator.replace("right flush of ", "right of ");
        Vertical vertical = vertical(locator);
        String core = vertical == null ? locator : vertical.inner;
        Matcher scan = match("^(first|last)[ ]+([A-Za-z_]+)([ ]+within[ ]+columns[ ]+[0-9]+-[0-9]+)?[ ]*$", core);
        boolean last = scan != null && scan.group(1).equals("last");
        String type = scan != null && field.type.isEmpty() ? scan.group(2) : field.type;

        if (vertical != null) {
            for (int i = 0; i < block.size(); i++) {
                Grid anchor = block.get(i);
                Extent hit = token(anchor.text, vertical.token);
                if (hit == null) {
                    continue;
                }
                int limit = vertical.direction > 0 ? block.size() - 1 - i : i;
                for (int d = vertical.lo; d <= Math.min(vertical.hi, limit); d++) {
                    Grid row = block.get(i + d * vertical.direction);
                    Located found = locate(row.text, vertical.inner);
                    if (found == null) {
                        found = new Located(row.text, 0, List.of());
                    }
                    if (!found.span.trim().isEmpty()) {
                        AriValues.Value value = AriValues.convert(found.span, type, last, types, usings);
                        if (value.value() != UNKNOWN) {
                            List<At> anchors = new ArrayList<>();
                            anchors.add(new At(anchor, hit));
                            anchors.addAll(anchors(row, found));
                            return resolved(row, found, value, type, anchors);
                        }
                    }
                }
            }
            return missing("anchor-not-found", type);
        }

        boolean wraps = field.wraps && (type.isEmpty() || type.equals("text"));
        List<String> pieces = new ArrayList<>();
        List<At> values = new ArrayList<>();
        List<At> firstAnchors = List.of();
        String why = "not-found";
        for (Grid row : block) {
            Located found = locate(row.text, locator);
            if (found == null) {
                continue;
            }
            if (wraps) {
                AriValues.Value value = AriValues.text(found.span);
                if (!value.value().equals("")) {
                    if (pieces.isEmpty()) {
                        firstAnchors = anchors(row, found);
                    }
                    pieces.add((String) value.value());
                    values.add(at(row, found, value));
                }
                continue;
            }
            AriValues.Value value = AriValues.convert(found.span, type, last, types, usings);
            if (value.value() != UNKNOWN) {
                return resolved(row, found, value, type, anchors(row, found));
            }
            if (!value.why().isEmpty()) {
                why = value.why();
            }
        }
        return pieces.isEmpty() ? missing(why, type)
                : new Resolved(String.join(" ", pieces), "", type, values, firstAnchors);
    }

    private static At at(Grid row, Located found, AriValues.Value value) {
        return new At(row, new Extent(found.base + value.start(), found.base + value.end()));
    }

    private static List<At> anchors(Grid row, Located found) {
        return found.anchors.stream().map(a -> new At(row, a)).toList();
    }

    private static Resolved resolved(Grid row, Located found, AriValues.Value value, String type, List<At> anchors) {
        return new Resolved(value.value(), value.why(), type, List.of(at(row, found, value)), anchors);
    }

    private static Resolved missing(String why, String type) {
        return new Resolved(UNKNOWN, why, type, List.of(), List.of());
    }

    private static Object lineAt(List<Grid> grid, int at) {
        return at < grid.size() ? grid.get(at).line : UNKNOWN;
    }

    private static Map<String, Object> build(List<Grid> grid, Extent span, Section section, String path,
                                             Map<String, CustomType> types, Map<String, String> inherited,
                                             List<Diagnostic> diagnostics, List<Claim> claims) {
        Map<String, Object> out = new LinkedHashMap<>();
        Map<String, String> usings = new LinkedHashMap<>(inherited);
        usings.putAll(section.usings);
        int lo = span.start;
        int hi = span.end;
        List<Grid> block = grid.subList(lo, hi);
        if (claims != null && !section.starts.isEmpty()) {
            Grid first = grid.get(lo);
            Extent anchor = token(first.text, section.starts);
            if (anchor != null) {
                claims.add(claim(path, "", "section", section.starts, "", new At(first, anchor)));
            }
        }
        for (Field f : section.fields) {
            Resolved result = resolve(block, f, types, usings);
            out.put(f.name, result.value);
            recordField(path + "." + f.name, f, result, lineAt(grid, lo), diagnostics, claims);
        }
        if (section.hasRows) {
            Map<String, List<Object>> columns = new LinkedHashMap<>();
            section.rows.forEach(f -> columns.put(f.name, new ArrayList<>()));
            int row = 0;
            for (int i = section.starts.isEmpty() ? lo : lo + 1; i < hi;) {
                int start = i++;
                Grid first = grid.get(start);
                if (first.text.trim().isEmpty()) {
                    continue;
                }
                while (i < hi && !grid.get(i).text.trim().isEmpty()
                        && lineMatches(grid.get(i), section.rowContinue)) {
                    i++;
                }
                List<Grid> lines = grid.subList(start, i);
                for (Field f : section.rows) {
                    Resolved result = resolve(lines, f, types, usings);
                    columns.get(f.name).add(result.value);
                    recordField(path + ".rows[" + row + "]." + f.name, f, result, first.line, diagnostics, claims);
                }
                row++;
            }
            columns.replaceAll((name, cells) -> List.copyOf(cells));
            out.put("rows", immutable(columns));
        }
        for (Section child : section.sections) {
            int childLo = !section.starts.isEmpty() && child.starts.isEmpty() && !child.ends.isEmpty()
                    ? lo + 1 : lo;
            List<Extent> spans = instances(grid, childLo, hi, child);
            String childPath = path + "." + child.name;
            if (child.repeats) {
                List<Map<String, Object>> items = new ArrayList<>();
                for (Extent extent : spans) {
                    items.add(build(grid, extent, child, childPath + "[" + items.size() + "]",
                            types, usings, diagnostics, claims));
                }
                out.put(child.name, List.copyOf(items));
            } else if (spans.isEmpty()) {
                out.put(child.name, UNKNOWN);
                diagnostics.add(new Diagnostic(childPath, "section-not-found", lineAt(grid, lo)));
            } else {
                out.put(child.name, build(grid, spans.get(0), child, childPath, types, usings, diagnostics, claims));
            }
        }
        return immutable(out);
    }

    private static void recordField(String path, Field field, Resolved result, Object line,
                                    List<Diagnostic> diagnostics, List<Claim> claims) {
        if (result.value == UNKNOWN) {
            diagnostics.add(new Diagnostic(path, result.why, line));
        } else if (claims != null) {
            for (At at : result.values) {
                if (at.extent.end > at.extent.start) {
                    claims.add(claim(path, field.name, "field", field.locator, result.type, at));
                }
            }
            for (At at : result.anchors) {
                if (at.extent.end > at.extent.start) {
                    claims.add(claim(path, field.name, "anchor", field.locator, "", at));
                }
            }
        }
    }

    private static Claim claim(String path, String field, String kind, String rule, String type, At at) {
        Extent e = at.extent;
        String text = at.row.text;
        return new Claim(path, field, kind, rule, type, text.substring(e.start, e.end), at.row.line,
                GbText.codePointCount(text, 0, e.start), GbText.codePointCount(text, e.start, e.end));
    }

    public static Trace trace(String reportText, String specText) {
        Evaluation evaluation = evaluate(reportText, specText, true);
        Result r = evaluation.result;
        if (!r.ok) {
            return new Trace(r, List.of(), List.of(), 0, 0, UNKNOWN, null, List.of(), null, UNKNOWN, null);
        }
        Map<Integer, List<Claim>> byLine = new LinkedHashMap<>();
        for (Claim c : evaluation.claims) {
            byLine.computeIfAbsent(c.line, key -> new ArrayList<>()).add(c);
        }
        List<Unclaimed> unclaimed = new ArrayList<>();
        int content = 0;
        int claimed = 0;
        for (Grid row : evaluation.grid) {
            int[] offsets = GbText.characterOffsets(row.text);
            int lineChars = 0;
            for (int i = 0; i < offsets.length - 1; i++) {
                if (!blank(GbText.codeAt(row.text, offsets[i]))) {
                    lineChars++;
                }
            }
            content += lineChars;
            List<Claim> lineClaims = byLine.getOrDefault(row.line, List.of());
            int start = -1;
            int end = 0;
            int chars = 0;
            for (int i = 0; i < offsets.length - 1; i++) {
                if (blank(GbText.codeAt(row.text, offsets[i]))) {
                    continue;
                }
                int at = i;
                if (lineClaims.stream().anyMatch(c -> c.start <= at && at < c.start + c.length)) {
                    claimed++;
                    if (start >= 0) {
                        unclaimed.add(unclaimed(row, offsets, start, end, chars, lineChars));
                        start = -1;
                        chars = 0;
                    }
                } else {
                    if (start < 0) {
                        start = i;
                    }
                    end = i + 1;
                    chars++;
                }
            }
            if (start >= 0) {
                unclaimed.add(unclaimed(row, offsets, start, end, chars, lineChars));
            }
        }

        List<Collision> collisions = new ArrayList<>();
        Set<String> hits = new HashSet<>();
        for (List<Claim> line : byLine.values()) {
            for (int i = 0; i < line.size(); i++) {
                Claim a = line.get(i);
                for (int j = i + 1; j < line.size(); j++) {
                    Claim b = line.get(j);
                    if (a.path.equals(b.path) || !a.kind.equals("field") && !b.kind.equals("field")) {
                        continue;
                    }
                    int start = Math.max(a.start, b.start);
                    int end = Math.min(a.start + a.length, b.start + b.length);
                    if (start < end) {
                        int from = GbText.offsetByCodePoints(a.text, 0, start - a.start);
                        int to = GbText.offsetByCodePoints(a.text, from, end - start);
                        collisions.add(new Collision(a.line, start, end - start, a.text.substring(from, to),
                                List.of(a.path, b.path)));
                        hits.add(a.path);
                        hits.add(b.path);
                    }
                }
            }
        }
        int values = 0;
        int involved = 0;
        for (Claim c : evaluation.claims) {
            if (c.kind.equals("field")) {
                values++;
                if (hits.contains(c.path)) {
                    involved++;
                }
            }
        }
        return new Trace(r, evaluation.claims, List.copyOf(unclaimed), content, claimed,
                fraction(claimed, content), COVERAGE_IS, List.copyOf(collisions), involved,
                fraction(involved, values), COLLISIONS_ARE);
    }

    private static boolean blank(int point) {
        return point == ' ' || point < 32;
    }

    private static Unclaimed unclaimed(Grid row, int[] offsets, int start, int end, int chars, int lineChars) {
        return new Unclaimed(row.line, start, end - start, row.text.substring(offsets[start], offsets[end]), chars, lineChars);
    }

    private static Object fraction(int numerator, int denominator) {
        return denominator == 0 ? UNKNOWN : GbNumber.integer(numerator).divide(GbNumber.integer(denominator));
    }

    private static <K, V> Map<K, V> immutable(Map<K, V> map) {
        return Collections.unmodifiableMap(new LinkedHashMap<>(map));
    }

    private static <K, V> Map<K, V> ordered(Map<K, V> values, List<K> keys) {
        Map<K, V> map = new LinkedHashMap<>();
        keys.forEach(key -> map.put(key, values.get(key)));
        return immutable(map);
    }
}
