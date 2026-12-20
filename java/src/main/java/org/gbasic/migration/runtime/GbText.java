package org.gbasic.migration.runtime;

import java.util.List;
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

    public static String join(List<String> parts) {
        return join(parts, " ");
    }

    public static String join(List<String> parts, String separator) {
        return String.join(separator, parts);
    }

    private static boolean isAsciiSpace(char value) {
        return value == ' ' || (value >= '\t' && value <= '\r');
    }
}
