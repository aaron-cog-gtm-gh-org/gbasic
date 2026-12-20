package org.gbasic.migration.runtime;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class GbDurationModifier {
    private static final String[] UNITS = {"year", "month", "week", "day", "hour", "minute", "second"};
    private static final Pattern PART = Pattern.compile("[ \t]*([+-]?[0-9]+)([.,]?)[ \t]*([a-zA-Z]*)");

    private GbDurationModifier() {}

    public static GbDuration read(Object value) {
        if (value instanceof GbDuration duration) {
            return duration;
        }
        if (value instanceof GbNumber number) {
            double n = number.doubleValue();
            if (!GbDuration.whole(n) || Math.abs(n) > 9.2e18) {
                throw new IllegalArgumentException("`{duration}` from a number takes whole seconds, and this is "
                        + GbDuration.decimal(n) + "; round it first, such as {duration}round(n)");
            }
            return GbDuration.fromTotals(0, GbDuration.round(n));
        }
        if (value instanceof String text) {
            return readText(text);
        }
        String type = value instanceof Boolean ? "boolean" : GbPrint.format(value);
        throw new IllegalArgumentException("`{duration}` takes a number of seconds or a duration's text, and this is "
                + type);
    }

    private static GbDuration readText(String text) {
        int[] fields = new int[UNITS.length];
        boolean[] seen = new boolean[UNITS.length];
        Matcher parts = PART.matcher(text);
        int cursor = 0;
        while (cursor < text.length()) {
            int start = cursor;
            while (start < text.length() && (text.charAt(start) == ' ' || text.charAt(start) == '\t')) {
                start++;
            }
            if (start == text.length()) {
                break;
            }
            if (!parts.region(cursor, text.length()).lookingAt()) {
                throw badText(text, "expected a whole number at '" + text.substring(start, Math.min(start + 40, text.length())) + "'");
            }
            int n;
            try {
                n = Integer.parseInt(parts.group(1));
                if (n == Integer.MIN_VALUE) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException e) {
                throw badText(text, "a part is past the largest amount a duration field holds");
            }
            if (!parts.group(2).isEmpty()) {
                throw badText(text, "a part is not a whole number, and each part of a duration is");
            }
            String word = parts.group(3);
            int unit = 0;
            while (unit < UNITS.length && !word.equals(UNITS[unit]) && !word.equals(UNITS[unit] + "s")) {
                unit++;
            }
            if (unit == UNITS.length) {
                String unknown = word.isEmpty() && parts.end() < text.length()
                        ? text.substring(parts.end(), parts.end() + 1) : word;
                throw badText(text, "'" + unknown + "' is not a unit (year, month, week, day, hour, minute, second)");
            }
            if (seen[unit]) {
                throw badText(text, UNITS[unit] + "s are given twice");
            }
            seen[unit] = true;
            fields[unit] = n;
            cursor = parts.end();
        }
        if (cursor == 0) {
            throw badText(text, "the text is empty (no duration is '0 seconds')");
        }
        return new GbDuration(fields[0], fields[1], fields[2], fields[3], fields[4], fields[5], fields[6]);
    }

    private static IllegalArgumentException badText(String text, String cause) {
        return new IllegalArgumentException("`{duration}` could not read '" + text.substring(0, Math.min(60, text.length()))
                + "': " + cause);
    }
}
