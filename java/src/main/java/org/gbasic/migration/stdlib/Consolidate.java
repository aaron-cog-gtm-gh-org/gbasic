package org.gbasic.migration.stdlib;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.gbasic.migration.runtime.GbConsole;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbUnicodeCase;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.gbasic.migration.runtime.GbValues.number;
import static org.gbasic.migration.runtime.GbValues.record;

public final class Consolidate {
    private static final Pattern NOT_NAME = Pattern.compile("[^a-z0-9]");
    private static final Pattern MONEY_CLEAN = Pattern.compile("[$,\\s]");
    private static final Pattern NUMBER_CLEAN = Pattern.compile("[,\\s]");
    private static final Pattern PERCENT_CLEAN = Pattern.compile("[%\\s,]");
    private static final Pattern UNSIGNED = Pattern.compile("[0-9]+(?:\\.[0-9]+)?");
    private static final Pattern SIGNED = Pattern.compile("-?[0-9]+(?:\\.[0-9]+)?");
    private static final String FRACTION = "fraction";
    private static final String WHOLE = "whole";

    private Consolidate() {}

    public static String normalizeName(Object value) {
        return NOT_NAME.matcher(GbUnicodeCase.lower(GbPrint.format(value))).replaceAll("");
    }

    public static List<String> findColumns(List<String> columns, String canonical, List<?> aliases, boolean exact) {
        var wanted = new ArrayList<Object>(aliases);
        if (!exact || wanted.isEmpty()) {
            wanted.add(canonical);
        }
        return columns.stream().filter(column -> wanted.stream().anyMatch(alias -> exact
                ? column.equals(GbPrint.format(alias)) : normalizeName(column).equals(normalizeName(alias)))).toList();
    }

    public static Object findColumn(List<String> columns, String canonical, List<?> aliases) {
        var wanted = new ArrayList<Object>(aliases);
        wanted.add(canonical);
        for (Object alias : wanted) {
            for (String column : columns) {
                if (normalizeName(column).equals(normalizeName(alias))) {
                    return column;
                }
            }
        }
        return UNKNOWN;
    }

    public static Object toMoney(Object value) {
        if (value == UNKNOWN || isNumber(value)) {
            return value;
        }
        String text = GbConsole.trim(GbPrint.format(value));
        boolean negative = false;
        if (text.startsWith("(") && text.endsWith(")")) {
            negative = true;
            text = text.substring(1, text.length() - 1);
        }
        if (text.endsWith("-")) {
            negative = true;
            text = text.substring(0, text.length() - 1);
        }
        if (text.startsWith("-")) {
            negative = true;
            text = text.substring(1);
        }
        text = MONEY_CLEAN.matcher(text).replaceAll("");
        if (!UNSIGNED.matcher(text).matches()) {
            return UNKNOWN;
        }
        return number(negative ? "-" + text : text);
    }

    public static Object toPercent(Object value, Object scale) {
        if (value instanceof String text) {
            Object parsed = parseSigned(PERCENT_CLEAN.matcher(text).replaceAll(""));
            return parsed == UNKNOWN ? UNKNOWN : applyScale(parsed, text.contains("%") ? WHOLE : scale);
        }
        return isNumber(value) ? applyScale(value, scale) : UNKNOWN;
    }

    private static Object applyScale(Object value, Object scale) {
        return WHOLE.equals(scale) ? asNumber(value).divide(num(100)) : value;
    }

    public static Map<String, Object> inferPercentScale(List<?> values) {
        boolean seen = false;
        boolean overOne = false;
        boolean sign = false;
        for (Object value : values) {
            if (value instanceof String text) {
                sign |= text.contains("%");
                value = parseSigned(PERCENT_CLEAN.matcher(text).replaceAll(""));
            }
            if (isNumber(value)) {
                seen = true;
                GbNumber numeric = asNumber(value);
                overOne |= numeric.compare(num(1)) == GbNumber.Order.GREATER
                        || numeric.compare(num(-1)) == GbNumber.Order.LESS;
            }
        }
        if (!seen) {
            return scale(FRACTION, false, "no numeric values to judge");
        }
        if (sign) {
            return scale(WHOLE, true, "the values carry a written % sign");
        }
        if (overOne) {
            return scale(WHOLE, true, "a value exceeds 1, which no fraction rate can");
        }
        return scale(FRACTION, false,
                "every value is at or below 1: fractions, or whole percents under 1% -- declare `scale` to be sure");
    }

    private static Map<String, Object> scale(String scale, boolean certain, String why) {
        return record("scale", scale, "certain", certain, "why", why);
    }

    public static Object toText(Object value) {
        return value == UNKNOWN ? UNKNOWN : GbConsole.trim(GbPrint.format(value));
    }

    public static Object toNumber(Object value) {
        return value == UNKNOWN || isNumber(value) ? value
                : parseSigned(NUMBER_CLEAN.matcher(GbConsole.trim(GbPrint.format(value))).replaceAll(""));
    }

    private static Object parseSigned(String text) {
        return SIGNED.matcher(text).matches() ? number(text) : UNKNOWN;
    }

    private static boolean isNumber(Object value) {
        return value instanceof GbNumber || value instanceof Number;
    }

    private static GbNumber asNumber(Object value) {
        return value instanceof GbNumber number ? number : number(value.toString());
    }

    public static Map<String, Object> merge(List<? extends Map<String, ?>> sources, Map<String, ?> spec) {
        String sourceColumn = spec.containsKey("source_column") ? (String) spec.get("source_column") : "source";
        var rules = (Map<?, ?>) spec.get("columns");
        var rows = new ArrayList<Map<String, Object>>();
        var notes = new ArrayList<String>();
        var accepted = new ArrayList<String>();
        var rejected = new ArrayList<String>();
        var mappings = new LinkedHashMap<String, Map<String, String>>();
        var refused = new ArrayList<Map<String, Object>>();

        for (Map<String, ?> source : sources) {
            String name = (String) source.get("name");
            Frame frame = (Frame) source.get("frame");
            var mapping = new LinkedHashMap<String, String>();
            var missing = new ArrayList<String>();
            var twice = new ArrayList<String>();
            for (var entry : rules.entrySet()) {
                String canonical = (String) entry.getKey();
                var rule = (Map<?, ?>) entry.getValue();
                var aliases = rule.containsKey("from") ? (List<?>) rule.get("from")
                        : rule.containsKey("names") ? (List<?>) rule.get("names") : List.of();
                var found = findColumns(frame.columns(), canonical, aliases, Boolean.TRUE.equals(rule.get("exact")));
                if (found.size() > 1) {
                    twice.add(canonical + " (" + String.join(", ", found) + ")");
                } else if (!found.isEmpty()) {
                    mapping.put(canonical, found.get(0));
                } else if (Boolean.TRUE.equals(rule.get("required"))) {
                    missing.add(canonical);
                }
            }
            mappings.put(name, mapping);
            if (!twice.isEmpty()) {
                rejected.add(name);
                notes.add(name + ": REJECTED, two columns match one rule: " + String.join("; ", twice)
                        + " -- name one in `from` with `exact: true`");
                continue;
            }
            if (!missing.isEmpty()) {
                rejected.add(name);
                notes.add(name + ": REJECTED, missing required column(s) " + String.join(", ", missing));
                continue;
            }
            accepted.add(name);
            var scales = new LinkedHashMap<String, Object>();
            for (var link : mapping.entrySet()) {
                String canonical = link.getKey();
                var rule = (Map<?, ?>) rules.get(canonical);
                if (!"percent".equals(rule.get("kind"))) {
                    continue;
                }
                Object declared = rule.containsKey("scale") ? rule.get("scale") : "infer";
                String prefix = name + "." + canonical + ": ";
                if (!"infer".equals(declared)) {
                    scales.put(canonical, declared);
                    notes.add(prefix + "scale declared as " + GbPrint.format(declared));
                } else {
                    var guess = inferPercentScale(frame.values().get(link.getValue()));
                    scales.put(canonical, guess.get("scale"));
                    notes.add(prefix + (Boolean.TRUE.equals(guess.get("certain")) ? "inferred " : "AMBIGUOUS, assumed ")
                            + guess.get("scale") + " (" + guess.get("why") + ")");
                }
            }
            int previousRefused = refused.size();
            int rowIndex = 0;
            for (var row : frame.toRows()) {
                var out = record(sourceColumn, name);
                for (Object key : rules.keySet()) {
                    String canonical = (String) key;
                    String column = mapping.get(canonical);
                    if (column == null) {
                        out.put(canonical, UNKNOWN);
                        continue;
                    }
                    Object raw = row.get(column);
                    String kind = (String) ((Map<?, ?>) rules.get(canonical)).get("kind");
                    Object value;
                    String reason;
                    switch (kind) {
                        case "money" -> { value = toMoney(raw); reason = "not money"; }
                        case "percent" -> {
                            value = toPercent(raw, scales.getOrDefault(canonical, FRACTION));
                            reason = "not a percent";
                        }
                        case "number" -> { value = toNumber(raw); reason = "not a number"; }
                        default -> { value = toText(raw); reason = ""; }
                    }
                    out.put(canonical, value);
                    if (value == UNKNOWN && raw != UNKNOWN && !GbConsole.trim(GbPrint.format(raw)).isEmpty()) {
                        refused.add(record("source", name, "row", num(rowIndex), "column", column,
                                "canon", canonical, "value", raw, "why", reason));
                    }
                }
                rows.add(out);
                rowIndex++;
            }
            int count = refused.size() - previousRefused;
            if (count > 0) {
                notes.add(name + ": " + count + " value(s) could not be read and are unknown: see refused");
            }
        }
        return record("ok", rejected.isEmpty(), "frame", Frame.fromRows(rows), "accepted", accepted,
                "rejected", rejected, "notes", notes, "mapping", mappings, "refused", refused);
    }
}
