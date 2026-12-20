package org.gbasic.migration.examples;

import java.util.HexFormat;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbPrint.quoteScalar;

public final class QuoteTest {
    private QuoteTest() {}

    public static void main(String[] args) {
        print(quoteScalar("hello"));
        print(quoteScalar("He said \"hi\""));
        print(quoteScalar("C:\\tmp\\game.bas"));
        print(quoteScalar(""));
        print(quoteScalar("line one\nline two"));
        print(quoteScalar("tab\there"));
        print(quoteScalar(decodeStringLiteral("\"carriage\\rreturn\"")));
        print(quoteScalar("already has \\n text"));
        print(decodeStringLiteral(quoteScalar("round\ntrip \"ok\" \\ done")));

        String text = "A room called \"Hall\".\nWater drips from C:\\caves.";
        String line = "description = " + quoteScalar(text);
        print(line);
        String copy = decodeStringLiteral(quoteScalar(text));
        print(copy);

        print(quoteScalar(GbNumber.integer(42)));
        print(quoteScalar(true));
        print(quoteScalar(GbPrint.Missing.NOTHING));
    }

    static String decodeStringLiteral(String literal) {
        if (literal.length() < 2 || literal.charAt(0) != '"') {
            throw new IllegalArgumentException("expected string");
        }
        StringBuilder text = new StringBuilder();
        for (int i = 1; i < literal.length(); i++) {
            char ch = literal.charAt(i);
            if (ch == '"' && i == literal.length() - 1) {
                return text.toString();
            }
            if (ch == '"') {
                throw new IllegalArgumentException("trailing content after string");
            }
            if (ch != '\\') {
                text.append(ch);
                continue;
            }
            if (++i == literal.length()) {
                throw new IllegalArgumentException("unterminated escape sequence");
            }
            char escape = literal.charAt(i);
            switch (escape) {
                case 'n' -> text.append('\n');
                case 'r' -> text.append('\r');
                case 't' -> text.append('\t');
                case 'b' -> text.append('\b');
                case 'f' -> text.append('\f');
                case '"', '\\', '/' -> text.append(escape);
                case 'u' -> {
                    if (i + 4 >= literal.length()) {
                        throw new IllegalArgumentException("incomplete unicode escape");
                    }
                    text.append((char) HexFormat.fromHexDigits(literal, i + 1, i + 5));
                    i += 4;
                }
                default -> throw new IllegalArgumentException("invalid escape sequence");
            }
        }
        throw new IllegalArgumentException("unterminated string");
    }
}
