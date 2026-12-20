package org.gbasic.migration.stdlib;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.gbasic.migration.runtime.GbCrypto;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbPrint.Missing;

public final class Crypto {
    private static final byte[] EMPTY = {};
    private static final String JWT_HEADER = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
    private static final Pattern JSON_NUMBER =
            Pattern.compile("-?(?:0|[1-9][0-9]*)(?:\\.[0-9]+)?(?:[eE][+-]?[0-9]+)?");

    private Crypto() {}

    public static String sha256Hex(byte[] input) {
        return GbCrypto.hex(GbCrypto.digest("SHA-256", input));
    }

    public static String sha512Hex(byte[] input) {
        return GbCrypto.hex(GbCrypto.digest("SHA-512", input));
    }

    public static String randomHex(double length) {
        return GbCrypto.hex(GbCrypto.randomBytes(length));
    }

    public static String randomToken(double length) {
        return GbCrypto.base64Url(GbCrypto.randomBytes(length));
    }

    public static String signCookie(byte[] value, byte[] secret) {
        String encoded = GbCrypto.base64Url(value);
        return encoded + "." + mac(secret, encoded);
    }

    public static Optional<byte[]> verifyCookie(String signed, byte[] secret) {
        String[] parts = signed.split("\\.", -1);
        if (parts.length != 2 || !equalText(mac(secret, parts[0]), parts[1])) {
            return Optional.empty();
        }
        try {
            return Optional.of(GbCrypto.unbase64(parts[0]));
        } catch (IllegalArgumentException invalidEncoding) {
            return Optional.empty();
        }
    }

    public static String csrfToken(byte[] secret, byte[] session) {
        return GbCrypto.base64Url(GbCrypto.hmac("HmacSHA256", secret, session));
    }

    public static boolean csrfCheck(String token, byte[] secret, byte[] session) {
        return equalText(token, csrfToken(secret, session));
    }

    public static Optional<byte[]> encrypt(byte[] key, byte[] plaintext) {
        byte[] nonce = GbCrypto.randomBytes(12);
        try {
            byte[] body = GbCrypto.aesGcmEncrypt(key, nonce, plaintext, EMPTY);
            byte[] result = Arrays.copyOf(nonce, nonce.length + body.length);
            System.arraycopy(body, 0, result, nonce.length, body.length);
            return Optional.of(result);
        } catch (IllegalArgumentException refused) {
            return Optional.empty();
        }
    }

    public static Optional<byte[]> decrypt(byte[] key, byte[] blob) {
        if (blob.length < 12) {
            return Optional.empty();
        }
        try {
            return Optional.of(GbCrypto.aesGcmDecrypt(key, Arrays.copyOf(blob, 12),
                    Arrays.copyOfRange(blob, 12, blob.length), EMPTY));
        } catch (IllegalArgumentException refused) {
            return Optional.empty();
        }
    }

    public static Optional<Map<String, Object>> jsonDecode(Object input) {
        return input instanceof String text ? new FlatJson(text).parse() : Optional.empty();
    }

    public static Optional<String> jwtEncode(Object payload, byte[] secret) {
        if (!(payload instanceof Map<?, ?> fields)) {
            return Optional.empty();
        }
        StringJoiner body = new StringJoiner(",", "{", "}");
        for (var field : fields.entrySet()) {
            if (!(field.getKey() instanceof String key)) {
                return Optional.empty();
            }
            Object value = field.getValue();
            String encoded;
            if (value == Missing.NOTHING) {
                encoded = "null";
            } else if (value instanceof String text) {
                encoded = GbPrint.quote(text);
            } else if (value instanceof Boolean || value instanceof Integer || value instanceof Long
                    || value instanceof GbNumber n && Double.isFinite(n.doubleValue())
                    || value instanceof Double d && Double.isFinite(d)) {
                encoded = GbPrint.format(value);
            } else {
                return Optional.empty();
            }
            body.add(GbPrint.quote(key) + ":" + encoded);
        }
        String message = GbCrypto.base64Url(utf8(JWT_HEADER)) + "." + GbCrypto.base64Url(utf8(body.toString()));
        return Optional.of(message + "." + mac(secret, message));
    }

    public static Optional<Map<String, Object>> jwtVerify(String token, byte[] secret) {
        return jwtVerify(token, secret, Clock.systemUTC());
    }

    public static Optional<Map<String, Object>> jwtVerify(String token, byte[] secret, Clock clock) {
        String[] parts = token.split("\\.", -1);
        if (parts.length != 3 || !equalText(mac(secret, parts[0] + "." + parts[1]), parts[2])) {
            return Optional.empty();
        }
        byte[] body;
        try {
            body = GbCrypto.unbase64(parts[1]);
        } catch (IllegalArgumentException invalidEncoding) {
            return Optional.empty();
        }
        return jsonDecode(new String(body, StandardCharsets.UTF_8)).filter(payload -> {
            Object exp = payload.get("exp");
            return !(exp instanceof GbNumber number)
                    || number.compare(GbNumber.integer(clock.instant().getEpochSecond())) != GbNumber.Order.LESS;
        });
    }

    private static String mac(byte[] secret, String message) {
        return GbCrypto.base64Url(GbCrypto.hmac("HmacSHA256", secret, utf8(message)));
    }

    private static boolean equalText(String left, String right) {
        return GbCrypto.byteEqual(utf8(left), utf8(right));
    }

    private static byte[] utf8(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private static final class FlatJson {
        private final String text;
        private int index;

        FlatJson(String text) {
            this.text = text;
        }

        Optional<Map<String, Object>> parse() {
            skipSpace();
            if (!consume('{')) {
                return Optional.empty();
            }
            Map<String, Object> record = new LinkedHashMap<>();
            skipSpace();
            if (consume('}')) {
                return Optional.of(record);
            }
            while (index < text.length()) {
                skipSpace();
                String key = string();
                if (key == null) {
                    return Optional.empty();
                }
                skipSpace();
                if (!consume(':')) {
                    return Optional.empty();
                }
                Object value = value();
                if (value == null) {
                    return Optional.empty();
                }
                record.put(key, value);
                skipSpace();
                if (consume('}')) {
                    return Optional.of(record);
                }
                if (!consume(',')) {
                    return Optional.empty();
                }
            }
            return Optional.empty();
        }

        private Object value() {
            skipSpace();
            if (index == text.length()) {
                return null;
            }
            return switch (text.charAt(index)) {
                case '"' -> string();
                case 't' -> literal("true", true);
                case 'f' -> literal("false", false);
                case 'n' -> literal("null", Missing.UNKNOWN);
                default -> number();
            };
        }

        private Object literal(String spelling, Object literal) {
            if (!text.startsWith(spelling, index)) {
                return null;
            }
            index += spelling.length();
            return literal;
        }

        private GbNumber number() {
            Matcher matcher = JSON_NUMBER.matcher(text).region(index, text.length());
            if (!matcher.lookingAt()) {
                return null;
            }
            GbNumber value = GbNumber.parse(matcher.group());
            index = matcher.end();
            return Double.isFinite(value.doubleValue()) ? value : null;
        }

        private String string() {
            if (!consume('"')) {
                return null;
            }
            StringBuilder result = new StringBuilder();
            while (index < text.length()) {
                char ch = text.charAt(index++);
                if (ch == '"') {
                    return result.toString();
                }
                if (ch == '\\') {
                    if (index == text.length()) {
                        return null;
                    }
                    ch = switch (text.charAt(index++)) {
                        case 'n' -> '\n';
                        case 't' -> '\t';
                        case 'r' -> '\r';
                        default -> text.charAt(index - 1);
                    };
                }
                result.append(ch);
            }
            return null;
        }

        private void skipSpace() {
            while (index < text.length() && " \n\t\r".indexOf(text.charAt(index)) >= 0) {
                index++;
            }
        }

        private boolean consume(char expected) {
            if (index == text.length() || text.charAt(index) != expected) {
                return false;
            }
            index++;
            return true;
        }
    }
}
