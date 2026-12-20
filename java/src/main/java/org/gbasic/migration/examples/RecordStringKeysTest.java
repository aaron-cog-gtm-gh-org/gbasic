package org.gbasic.migration.examples;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRecord;
import org.gbasic.migration.runtime.GbRecord.Field;

public final class RecordStringKeysTest {
    private RecordStringKeysTest() {}

    static GbRecord duplicatePlain() {
        return GbRecord.of(new Field("plain", 1L), new Field("plain", 2L));
    }

    static String encodeFlat(GbRecord record) {
        for (Object value : record.values()) {
            if (!(value instanceof String || value instanceof Long
                    || value instanceof GbNumber n && n.kind() == GbNumber.Kind.INTEGER)) {
                throw new IllegalArgumentException("Expected a flat record of strings and integers");
            }
        }
        return GbPrint.format(record);
    }

    static GbRecord decodeFlat(String encoded) {
        return new FlatRecordReader(encoded).read();
    }

    private static final class FlatRecordReader {
        private static final String STRING = "\"(?:[^\"\\\\\\x00-\\x1f]|\\\\(?:[\"\\\\nrt]|u[0-9a-fA-F]{4}))*+\"";
        private static final Pattern KEY = Pattern.compile(STRING);
        private static final Pattern VALUE = Pattern.compile(STRING + "|-?(?:0|[1-9][0-9]*)");

        private final String text;
        private int cursor;

        FlatRecordReader(String text) {
            this.text = text;
        }

        GbRecord read() {
            expect('{');
            List<Field> fields = new ArrayList<>();
            if (!take('}')) {
                do {
                    String key = unquote(token(KEY));
                    expect(':');
                    String value = token(VALUE);
                    fields.add(new Field(key, value.startsWith("\"") ? unquote(value)
                            : GbNumber.integer(Long.parseLong(value))));
                } while (take(','));
                expect('}');
            }
            if (cursor != text.length()) {
                throw invalid();
            }
            return GbRecord.of(fields.toArray(Field[]::new));
        }

        private String token(Pattern pattern) {
            Matcher matcher = pattern.matcher(text).region(cursor, text.length());
            if (!matcher.lookingAt()) {
                throw invalid();
            }
            cursor = matcher.end();
            return matcher.group();
        }

        private boolean take(char expected) {
            if (cursor == text.length() || text.charAt(cursor) != expected) {
                return false;
            }
            cursor++;
            return true;
        }

        private void expect(char expected) {
            if (!take(expected)) {
                throw invalid();
            }
        }

        private IllegalArgumentException invalid() {
            return new IllegalArgumentException("Invalid flat record text at offset " + cursor);
        }

        private static String unquote(String token) {
            StringBuilder result = new StringBuilder();
            for (int i = 1; i < token.length() - 1; i++) {
                char ch = token.charAt(i);
                if (ch != '\\') {
                    result.append(ch);
                    continue;
                }
                char escaped = token.charAt(++i);
                switch (escaped) {
                    case 'n' -> result.append('\n');
                    case 'r' -> result.append('\r');
                    case 't' -> result.append('\t');
                    case 'u' -> {
                        result.append((char) Integer.parseInt(token, i + 1, i + 5, 16));
                        i += 4;
                    }
                    default -> result.append(escaped);
                }
            }
            return result.toString();
        }
    }

    public static void main(String[] args) {
        GbRecord h = GbRecord.of(new Field("content-type", "text/html"), new Field("x y", 5L),
                new Field("plain", 1L), new Field("on", 2L));
        GbPrint.print(h.get("content-type"));
        GbPrint.print(h.get("x y"));
        GbPrint.print(h.get("plain"));
        GbPrint.print(h.get("on"));

        GbRecord r = GbRecord.of(new Field("plain", 10L));
        GbPrint.print(r.get("plain"));
        GbRecord r2 = duplicatePlain();
        GbPrint.print(r2.get("plain"));

        GbRecord e = GbRecord.of(new Field("a-b", 7L));
        GbPrint.print(e.get("a-b"));
        GbRecord q = GbRecord.of(new Field("say \"hi\"", true));
        GbPrint.print(q.get("say \"hi\""));
        GbRecord u = GbRecord.of(new Field("prix en €", 9L));
        GbPrint.print(u.get("prix en €"));

        String enc = encodeFlat(h);
        GbRecord back = decodeFlat(enc);
        GbPrint.print(back.get("content-type"));
        GbPrint.print(back.get("x y"));

        GbPrint.print(h.has("content-type"));
        GbPrint.print(h.keys().size());
        GbRecord h2 = h.removeKey("x y");
        GbPrint.print(h2.has("x y"));
    }
}
