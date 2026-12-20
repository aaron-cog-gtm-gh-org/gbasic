package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbStrings;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.StringJoiner;

public final class ModifierEscapeTest {
    private ModifierEscapeTest() {}

    public static void main(String[] args) {
        PrintStream out = System.out;
        List<String> pair = List.of("a", "b");

        GbPrint.print(out, "-- every escape, through a modifier clause and through a literal");
        joinReport(out, pair, "newline  ", "\\n", "\n");
        joinReport(out, pair, "tab      ", "\\t", "\t");
        joinReport(out, pair, "quote    ", "\\\"", "\"");
        joinReport(out, pair, "backslash", "\\\\", "\\");
        joinReport(out, pair, "u+263A   ", "\\u{263A}", "☺");
        joinReport(out, pair, "u+1F600  ", "\\u{1F600}", "😀");
        joinReport(out, pair, "plain    ", "plain", "plain");
        joinReport(out, pair, "mixed    ", "x\\ny\\tz", "x\ny\tz");
        joinReport(out, pair, "all four ", "q\\\"r\\\\s\\nt", "q\"r\\s\nt");

        GbPrint.print(out, "-- the reported case: split on a real newline");
        String text = "one\ntwo\nthree";
        List<String> clause = GbStrings.split(text, decodeClause("\\n"));
        GbPrint.print(out, "clause split count=" + clause.size());
        String sep = "\n";
        List<String> variable = GbStrings.split(text, sep);
        GbPrint.print(out, "variable split count=" + variable.size());
        GbPrint.print(out, "agree=" + (clause.size() == variable.size()));
        GbPrint.print(out, "first=" + clause.get(0) + " last=" + clause.get(2));

        GbPrint.print(out, "-- a separator that is itself a quote or a backslash");
        GbPrint.print(out, "quote sep count=" + GbStrings.split("a\"b", decodeClause("\\\"")).size());
        GbPrint.print(out, "backslash sep count=" + GbStrings.split("a\\b", decodeClause("\\\\")).size());

        GbPrint.print(out, "-- escapes still work in the trailing position and alone");
        joinReport(out, pair, "two nl   ", "\\n\\n", "\n\n");
    }

    private static void joinReport(PrintStream out, List<String> pair, String label, String clause, String literal) {
        report(out, label, GbStrings.join(pair, decodeClause(clause)), pair.get(0) + literal + pair.get(1));
    }

    static void report(PrintStream out, String label, String fromClause, String fromLiteral) {
        String a = codes(fromClause);
        String b = codes(fromLiteral);
        GbPrint.print(out, label + " clause=[" + a + "] literal=[" + b + "] identical=" + a.equals(b));
    }

    static String codes(String text) {
        var codes = new StringJoiner(",");
        for (byte b : text.getBytes(StandardCharsets.UTF_8)) {
            codes.add(Integer.toString(Byte.toUnsignedInt(b)));
        }
        return codes.toString();
    }

    static String decodeClause(String raw) {
        var decoded = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char current = raw.charAt(i);
            if (current != '\\') {
                decoded.append(current);
                continue;
            }
            if (++i == raw.length()) {
                throw new IllegalArgumentException("unterminated escape sequence");
            }
            char escape = raw.charAt(i);
            switch (escape) {
                case 'n' -> decoded.append('\n');
                case 't' -> decoded.append('\t');
                case 'r' -> decoded.append('\r');
                case 'f' -> decoded.append('\f');
                case '\\', '"' -> decoded.append(escape);
                case 'u' -> {
                    int open = i + 1;
                    int close = raw.indexOf('}', open);
                    if (close < 0 || raw.charAt(open) != '{') {
                        throw new IllegalArgumentException("invalid braced Unicode escape");
                    }
                    String digits = raw.substring(open + 1, close);
                    if (!digits.matches("[0-9a-fA-F]{1,6}")) {
                        throw new IllegalArgumentException("invalid Unicode escape digits");
                    }
                    int code = Integer.parseInt(digits, 16);
                    if (code == 0 || !Character.isValidCodePoint(code) || (code >= 0xD800 && code <= 0xDFFF)) {
                        throw new IllegalArgumentException("invalid Unicode scalar in escape");
                    }
                    decoded.appendCodePoint(code);
                    i = close;
                }
                default -> decoded.append('\\').append(escape);
            }
        }
        return decoded.toString();
    }
}
