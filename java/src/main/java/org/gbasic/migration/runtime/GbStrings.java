package org.gbasic.migration.runtime;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;

public final class GbStrings {
    private static final Pattern SPACE_RUN = Pattern.compile("\\s+");

    private GbStrings() {}

    public static String trim(String text) {
        int start = 0;
        int end = text.length();
        while (start < end && isSpace(text.charAt(start))) {
            start++;
        }
        while (end > start && isSpace(text.charAt(end - 1))) {
            end--;
        }
        return text.substring(start, end);
    }

    private static boolean isSpace(char ch) {
        return ch == ' ' || (ch >= '\t' && ch <= '\r');
    }

    public static List<String> splitWords(String text) {
        String trimmed = trim(text);
        return trimmed.isEmpty() ? List.of() : List.of(SPACE_RUN.split(trimmed));
    }

    public static List<String> split(String text, String separator) {
        if (separator.isEmpty()) {
            throw new IllegalArgumentException("split separator cannot be empty");
        }
        return List.of(Pattern.compile(separator, Pattern.LITERAL).split(text, -1));
    }

    public static String join(List<String> words, String separator) {
        return String.join(separator, words);
    }

    public static int length(String text) {
        return text.codePointCount(0, text.length());
    }

    public static long codepointLength(String text) {
        return text.codePointCount(0, text.length());
    }

    public static long byteCount(String text) {
        return text.getBytes(StandardCharsets.UTF_8).length;
    }

    public static String byteSlice(String text, long start, long length) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        if (length <= 0 || start >= bytes.length) {
            return "";
        }
        int from = (int) Math.max(0, start);
        int to = (int) Math.min(bytes.length, start + length);
        if (to <= from) {
            return "";
        }
        return new String(bytes, from, to - from, StandardCharsets.UTF_8);
    }

    public static String mid(String text, long start, long length) {
        int total = text.codePointCount(0, text.length());
        if (length <= 0 || start >= total) {
            return "";
        }
        int fromCp = (int) Math.max(0, start);
        int toCp = (int) Math.min(total, start + length);
        if (toCp <= fromCp) {
            return "";
        }
        int fromIdx = text.offsetByCodePoints(0, fromCp);
        int toIdx = text.offsetByCodePoints(fromIdx, toCp - fromCp);
        return text.substring(fromIdx, toIdx);
    }
}
