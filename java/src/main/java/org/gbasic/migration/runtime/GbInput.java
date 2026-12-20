package org.gbasic.migration.runtime;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class GbInput {
    private static final Pattern DECIMAL =
            Pattern.compile("[+-]?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)(?:[eE][+-]?[0-9]+)?");
    private static final Pattern HEX =
            Pattern.compile("[+-]?0x([0-9a-f]+(?:\\.[0-9a-f]*)?|\\.[0-9a-f]+)(?:p([+-]?[0-9]+))?");
    private static final Pattern NAN = Pattern.compile("[+-]?nan(?:\\([a-z0-9_]*\\))?");

    private GbInput() {}

    // src/eval.c:44504-44555: blank text and EOF are distinct; only LF ends the read.
    public static Optional<byte[]> readLine(InputStream input, PrintStream out, String prompt) {
        out.writeBytes(prompt.getBytes(StandardCharsets.UTF_8));
        out.flush();
        ByteArrayOutputStream line = new ByteArrayOutputStream();
        try {
            int ch;
            while ((ch = input.read()) != -1 && ch != '\n') {
                line.write(ch);
            }
            if (ch == -1 && line.size() == 0) {
                return Optional.empty();
            }
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
        byte[] bytes = line.toByteArray();
        return Optional.of(bytes.length > 0 && bytes[bytes.length - 1] == '\r'
                ? Arrays.copyOf(bytes, bytes.length - 1) : bytes);
    }

    public static byte[] trim(byte[] text) {
        int start = 0;
        int end = text.length;
        while (start < end && isSpace(text[start])) {
            start++;
        }
        while (end > start && isSpace(text[end - 1])) {
            end--;
        }
        return Arrays.copyOfRange(text, start, end);
    }

    public static GbNumber numberModifier(Optional<byte[]> line) {
        byte[] bytes = line.orElseThrow(() ->
                new NumberFormatException("number modifier expects a number or numeric string"));
        // src/eval.c:19914-19921: unlike trim(), the number modifier ends at the first NUL.
        int length = 0;
        while (length < bytes.length && bytes[length] != 0) {
            length++;
        }
        String text = new String(trim(Arrays.copyOf(bytes, length)), StandardCharsets.ISO_8859_1)
                .toLowerCase(Locale.ROOT);
        try {
            return parseNumber(text);
        } catch (NumberFormatException invalid) {
            throw new NumberFormatException("number modifier expects a valid number string");
        }
    }

    private static GbNumber parseNumber(String text) {
        if (DECIMAL.matcher(text).matches()) {
            GbNumber parsed = GbNumber.parse(text);
            if (parsed.kind() != GbNumber.Kind.INEXACT) {
                return parsed;
            }
            double value = parsed.doubleValue();
            if (Double.isInfinite(value) || value == 0.0 && hasNonzeroDecimalDigit(text)
                    || value != 0.0 && Math.abs(value) < Double.MIN_NORMAL
                    && new BigDecimal(text).compareTo(new BigDecimal(value)) != 0) {
                throw new NumberFormatException();
            }
            return parsed;
        }
        // The strtod fallback (src/eval.c:19943-19957) accepts hex, inf and nan.
        Matcher hex = HEX.matcher(text);
        if (hex.matches()) {
            double value = Double.parseDouble(hex.group(2) == null ? text + "p0" : text);
            if (Double.isInfinite(value) || Math.abs(value) < Double.MIN_NORMAL && !exactHex(hex, value)) {
                throw new NumberFormatException();
            }
            return GbNumber.inexact(value);
        }
        String unsigned = text.startsWith("-") || text.startsWith("+") ? text.substring(1) : text;
        if (unsigned.equals("inf") || unsigned.equals("infinity")) {
            return GbNumber.inexact(Math.copySign(Double.POSITIVE_INFINITY, text.startsWith("-") ? -1 : 1));
        }
        if (NAN.matcher(text).matches()) {
            return GbNumber.inexact(Math.copySign(Double.NaN, text.startsWith("-") ? -1 : 1));
        }
        throw new NumberFormatException();
    }

    private static boolean hasNonzeroDecimalDigit(String text) {
        for (int i = 0; i < text.length() && text.charAt(i) != 'e'; i++) {
            char ch = text.charAt(i);
            if (ch >= '1' && ch <= '9') {
                return true;
            }
        }
        return false;
    }

    private static boolean exactHex(Matcher hex, double value) {
        String significand = hex.group(1);
        int point = significand.indexOf('.');
        BigInteger digits = new BigInteger(significand.replace(".", ""), 16);
        if (digits.signum() == 0) {
            return true;
        }
        if (value == 0) {
            return false;
        }
        int exponent = hex.group(2) == null ? 0 : Integer.parseInt(hex.group(2));
        long shift = 1074L + exponent - (point < 0 ? 0L : 4L * (significand.length() - point - 1));
        return shift >= -digits.getLowestSetBit();
    }

    private static boolean isSpace(byte ch) {
        return ch == ' ' || ch >= '\t' && ch <= '\r';
    }
}
