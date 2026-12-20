package org.gbasic.migration.runtime;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Conversions for the number, Boolean and serialized container examples. */
public final class GbConversions {
    private GbConversions() {}

    public static GbNumber number(String text) {
        try {
            if (!text.equals(text.stripTrailing())) {
                throw new NumberFormatException();
            }
            GbNumber value = GbNumber.parse(text);
            return text.equals(text.stripLeading()) ? value : GbNumber.inexact(value.doubleValue());
        } catch (NumberFormatException invalid) {
            throw new IllegalArgumentException("number conversion failed: invalid numeric string", invalid);
        }
    }

    public static GbNumber number(GbNumber value) {
        return value;
    }

    public static boolean bool(String value) {
        return switch (value) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException("boolean conversion failed: expected \"true\" or \"false\"");
        };
    }

    public static boolean bool(boolean value) {
        return value;
    }

    public static List<?> array(Object value) {
        Object decoded = value instanceof String text ? new Decoder(text).decode() : value;
        if (decoded instanceof List<?> array) {
            return array;
        }
        throw new IllegalArgumentException("array conversion failed: "
                + (value instanceof String ? "decoded value is not an array" : "unsupported type"));
    }

    public static Map<?, ?> record(Object value) {
        Object decoded = value instanceof String text ? new Decoder(text).decode() : value;
        if (decoded instanceof Map<?, ?> record) {
            return record;
        }
        throw new IllegalArgumentException("record conversion failed: "
                + (value instanceof String ? "decoded value is not a record" : "unsupported type"));
    }

    private static final class Decoder {
        private final String text;
        private int at;

        Decoder(String text) {
            this.text = text;
        }

        Object decode() {
            Object result = value(0);
            if (peek() != -1) {
                throw error("unexpected trailing text");
            }
            return result;
        }

        private Object value(int depth) {
            return switch (peek()) {
                case '[' -> array(depth + 1);
                case '{' -> record(depth + 1);
                case '"' -> string();
                default -> scalar();
            };
        }

        private Object scalar() {
            int start = at;
            while (at < text.length() && ",]} \t\r\n".indexOf(text.charAt(at)) < 0) {
                at++;
            }
            String token = text.substring(start, at);
            return switch (token) {
                case "true" -> true;
                case "false" -> false;
                case "null", "nothing" -> GbPrint.Missing.NOTHING;
                case "unknown" -> GbPrint.Missing.UNKNOWN;
                default -> {
                    try {
                        yield GbNumber.parse(token);
                    } catch (NumberFormatException invalid) {
                        throw error("expected value");
                    }
                }
            };
        }

        private List<Object> array(int depth) {
            open(depth);
            List<Object> result = new ArrayList<>();
            if (!take(']')) {
                do {
                    result.add(value(depth));
                } while (take(','));
                require(']');
            }
            return result;
        }

        private Map<String, Object> record(int depth) {
            open(depth);
            Map<String, Object> result = new LinkedHashMap<>();
            if (!take('}')) {
                do {
                    String key = string();
                    require(':');
                    if (result.putIfAbsent(key, value(depth)) != null) {
                        throw error("duplicate object key");
                    }
                } while (take(','));
                require('}');
            }
            return result;
        }

        private void open(int depth) {
            if (depth > 128) {
                throw error("maximum nesting depth exceeded");
            }
            at++;
        }

        private String string() {
            require('"');
            StringBuilder result = new StringBuilder();
            while (at < text.length()) {
                char c = text.charAt(at++);
                if (c == '"') {
                    return result.toString();
                }
                if (c == '\\' && at < text.length()) {
                    c = switch (text.charAt(at++)) {
                        case '"' -> '"';
                        case '\\' -> '\\';
                        case '/' -> '/';
                        case 'b' -> '\b';
                        case 'f' -> '\f';
                        case 'n' -> '\n';
                        case 'r' -> '\r';
                        case 't' -> '\t';
                        case 'u' -> unicode();
                        default -> throw error("invalid escape sequence");
                    };
                }
                result.append(c);
            }
            throw error("unterminated string");
        }

        private char unicode() {
            int code = 0;
            for (int i = 0; i < 4; i++) {
                int digit = at < text.length() ? Character.digit(text.charAt(at++), 16) : -1;
                if (digit < 0) {
                    throw error("invalid unicode escape");
                }
                code = code * 16 + digit;
            }
            return (char) code;
        }

        private int peek() {
            while (at < text.length() && " \t\r\n".indexOf(text.charAt(at)) >= 0) {
                at++;
            }
            return at == text.length() ? -1 : text.charAt(at);
        }

        private boolean take(char ch) {
            if (peek() == ch) {
                at++;
                return true;
            }
            return false;
        }

        private void require(char ch) {
            if (!take(ch)) {
                throw error("expected '" + ch + "'");
            }
        }

        private IllegalArgumentException error(String message) {
            return new IllegalArgumentException("decode error: " + message);
        }
    }
}
