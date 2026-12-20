package org.gbasic.migration.runtime;

import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.StringJoiner;
import java.util.regex.Pattern;

public final class GbText {
    private static final Pattern WORD = Pattern.compile("\\S+");

    private GbText() {}

    public static String trim(String text) {
        int start = 0;
        int end = text.length();
        while (start < end && isAsciiSpace(text.charAt(start))) {
            start++;
        }
        while (end > start && isAsciiSpace(text.charAt(end - 1))) {
            end--;
        }
        return text.substring(start, end);
    }

    public static List<String> split(String text) {
        return WORD.matcher(text).results().map(match -> match.group()).toList();
    }

    public static List<String> split(String text, String separator) {
        if (separator.isEmpty()) {
            throw new IllegalArgumentException("split separator cannot be empty");
        }
        return List.of(text.split(Pattern.quote(separator), -1));
    }

    public static String chr(int scalar) {
        if (!Character.isValidCodePoint(scalar) || scalar >= 0xd800 && scalar <= 0xdfff) {
            throw new IllegalArgumentException("chr expects a Unicode scalar value");
        }
        return Character.toString(scalar);
    }

    public static int code(String text) {
        if (text.isEmpty()) {
            throw new IllegalArgumentException("code: string must not be empty");
        }
        return text.codePointAt(0);
    }

    public static OptionalInt find(String text, String needle) {
        int match = text.indexOf(needle);
        return match < 0 ? OptionalInt.empty() : OptionalInt.of(text.codePointCount(0, match));
    }

    public static OptionalInt find(List<String> items, String needle) {
        int match = items.indexOf(needle);
        return match < 0 ? OptionalInt.empty() : OptionalInt.of(match);
    }

    public static String join(List<?> elements) {
        return join(elements, " ");
    }

    public static String join(List<?> elements, String separator) {
        StringJoiner result = new StringJoiner(separator);
        int index = 0;
        for (Object element : elements) {
            if (element instanceof GbPrint.Missing missing) {
                throw new IllegalArgumentException("join's element " + index + " is " + missing
                        + ", which has no text; give a missing value one first, as in default(x, \"\")");
            }
            if (!(element instanceof String || element instanceof GbNumber || element instanceof Integer
                    || element instanceof Long || element instanceof Double || element instanceof Boolean
                    || element instanceof GbDateTime || element instanceof GbDuration || element instanceof Money)) {
                String kind = element instanceof Map ? "a record" : element instanceof List ? "an array" : "unsupported";
                throw new IllegalArgumentException("join's element " + index + " is " + kind
                        + "; join takes text and simple values (a number, a date, money, a duration, true or false),"
                        + " so turn it into text first");
            }
            result.add(GbPrint.format(element));
            index++;
        }
        return result.toString();
    }

    private static boolean isAsciiSpace(char value) {
        return value == ' ' || (value >= '\t' && value <= '\r');
    }
}
