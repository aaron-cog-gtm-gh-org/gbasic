package org.gbasic.migration.runtime;

import java.util.List;
import java.util.Locale;

/** The source's text builtins: codepoint-indexed, zero-based, clamped (docs/reference.md). */
public final class GbText {
    private GbText() {}

    public static int len(String s) {
        return s.codePointCount(0, s.length());
    }

    public static String left(String s, long n) {
        return mid(s, 0, n);
    }

    public static String right(String s, long n) {
        int length = len(s);
        return n >= length ? s : mid(s, length - Math.max(0, n));
    }

    public static String mid(String s, long start) {
        return mid(s, start, Long.MAX_VALUE);
    }

    /** mid(text, start, length): `start` is zero-based; a span past either end is cut. */
    public static String mid(String s, long start, long length) {
        int count = len(s);
        long from = Math.max(0, Math.min(start, count));
        long to = Math.max(from, Math.min((long) count, length >= Long.MAX_VALUE - from ? count : from + length));
        int begin = s.offsetByCodePoints(0, (int) from);
        return s.substring(begin, s.offsetByCodePoints(begin, (int) (to - from)));
    }

    public static String repeat(String s, long n) {
        return n <= 0 ? "" : s.repeat((int) n);
    }

    /** trim(text): C isspace (space, \t, \n, \v, \f, \r) at either end. */
    public static String trim(String s) {
        int begin = 0;
        int end = s.length();
        while (begin < end && isSpace(s.charAt(begin))) {
            begin++;
        }
        while (end > begin && isSpace(s.charAt(end - 1))) {
            end--;
        }
        return s.substring(begin, end);
    }

    public static boolean isSpace(char ch) {
        return ch == ' ' || ch == '\t' || ch == '\n' || ch == 0x0b || ch == '\f' || ch == '\r';
    }

    public static String lower(String s) {
        return s.toLowerCase(Locale.ROOT);
    }

    /** {@code text + value}: the value as string() renders it (unknown is "unknown"). */
    public static String concat(Object... parts) {
        StringBuilder out = new StringBuilder();
        for (Object part : parts) {
            out.append(GbPrint.format(part));
        }
        return out.toString();
    }

    public static String join(List<String> items, String separator) {
        return String.join(separator, items);
    }
}
