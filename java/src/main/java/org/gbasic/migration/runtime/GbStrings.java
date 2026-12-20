package org.gbasic.migration.runtime;

import java.nio.charset.StandardCharsets;

public final class GbStrings {
    private GbStrings() {}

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
