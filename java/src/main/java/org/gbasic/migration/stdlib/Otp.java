package org.gbasic.migration.stdlib;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.gbasic.migration.runtime.GbCrypto;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

public final class Otp {
    private static final List<String> ALGORITHMS = List.of("sha1", "sha256", "sha512");
    private static final List<String> REQUIRED_FIELDS = List.of("issuer", "account", "secret");
    private static final HexFormat UPPER_HEX = HexFormat.of().withUpperCase();

    private Otp() {}

    public record CheckResult(boolean ok, double counter, String code) {}

    public static Map<String, Object> defaults() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("digits", 6);
        result.put("period", 30);
        result.put("algorithm", "sha1");
        result.put("skew", 1);
        result.put("t0", 0);
        return result;
    }

    public static String hotp(String secret, Object counter) {
        return hotp(secret, counter, null);
    }

    public static String hotp(String secret, Object counter, Object options) {
        return hotpCode(secret, counter, options(options));
    }

    private static String hotpCode(String secret, Object counter, Options options) {
        if (!wholeInRange(counter, 0, Double.MAX_VALUE)) {
            throw new IllegalArgumentException("otp: the counter must be a whole number, zero or above");
        }
        byte[] key;
        try {
            key = GbCrypto.unbase32(secret);
        } catch (IllegalArgumentException malformed) {
            throw new IllegalArgumentException("otp: the secret is not valid base32", malformed);
        }
        String algorithm = switch (options.algorithm()) {
            case "sha1" -> "HmacSHA1";
            case "sha256" -> "HmacSHA256";
            default -> "HmacSHA512";
        };
        byte[] mac = GbCrypto.hmac(algorithm, key, counterBytes(counter));
        int offset = mac[mac.length - 1] & 15;
        int value = ((mac[offset] & 127) << 24) | ((mac[offset + 1] & 255) << 16)
                | ((mac[offset + 2] & 255) << 8) | (mac[offset + 3] & 255);
        int modulus = switch (options.digits()) {
            case 6 -> 1_000_000;
            case 7 -> 10_000_000;
            default -> 100_000_000;
        };
        String code = Integer.toString(value % modulus);
        return "0".repeat(options.digits() - code.length()) + code;
    }

    private static byte[] counterBytes(Object counter) {
        byte[] bytes = new byte[Long.BYTES];
        double remaining = numeric(counter);
        for (int i = bytes.length - 1; i >= 0; i--) {
            double quotient = Math.floor(remaining / 256);
            bytes[i] = (byte) (remaining - quotient * 256);
            remaining = quotient;
        }
        // stdlib/otp.bas:84–85 applies exact mod before the first inexact division.
        if (counter instanceof GbNumber n && n.kind() == GbNumber.Kind.INTEGER) {
            bytes[7] = n.exactValue().byteValue();
        } else if (counter instanceof Long n) {
            bytes[7] = n.byteValue();
        }
        return bytes;
    }

    public static String totp(String secret, Object at) {
        return totp(secret, at, null);
    }

    public static String totp(String secret, Object at, Object options) {
        Options opts = options(options);
        return hotpCode(secret, counterAt(at, opts), opts);
    }

    public static double counterAt(Object at) {
        return counterAt(at, (Object) null);
    }

    public static double counterAt(Object at, Object options) {
        return counterAt(at, options(options));
    }

    private static double counterAt(Object at, Options options) {
        if (!isNumber(at)) {
            throw new IllegalArgumentException("otp: `at` must be epoch seconds (use to_epoch(now()))");
        }
        if (!isNumber(options.t0())) {
            throw new IllegalArgumentException("subtraction expects numbers");
        }
        double elapsed = gbNumber(at).calculate(GbNumber.Operator.SUBTRACT, gbNumber(options.t0()),
                code -> {}).doubleValue();
        return Math.floor(elapsed / options.period());
    }

    public static CheckResult check(String secret, Object typed, Object lastCounter, Object at) {
        return check(secret, typed, lastCounter, at, null);
    }

    public static CheckResult check(String secret, Object typed, Object lastCounter, Object at, Object options) {
        Options opts = options(options);
        if (!wholeInRange(lastCounter, 0, Double.MAX_VALUE)) {
            throw new IllegalArgumentException("otp: last_counter must be a whole number; pass 0 when nothing has been accepted yet");
        }
        double last = numeric(lastCounter);
        String given = typed instanceof String s ? s.replace(" ", "").replace("-", "") : "";
        if (given.codePointCount(0, given.length()) != opts.digits()) {
            return new CheckResult(false, last, "malformed");
        }

        double here = counterAt(at, opts);
        double first = Math.max(0, here - opts.skew());
        double end = here + opts.skew();
        byte[] givenBytes = given.getBytes(StandardCharsets.UTF_8);
        double matched = -1;
        for (int i = 0; i <= opts.skew() * 2 && first + i <= end; i++) {
            double candidate = first + i;
            if (GbCrypto.byteEqual(hotpCode(secret, candidate, opts).getBytes(StandardCharsets.US_ASCII), givenBytes)) {
                matched = candidate;
            }
        }
        if (matched < 0) {
            return new CheckResult(false, last, "no_match");
        }
        if (matched <= last) {
            return new CheckResult(false, last, "replayed");
        }
        return new CheckResult(true, matched, "ok");
    }

    public static String secret() {
        return secret(20);
    }

    public static String secret(Object bytesWanted) {
        double length = numeric(bytesWanted);
        if (!isNumber(bytesWanted) || length < 16 || length > 64) {
            throw new IllegalArgumentException("otp: a secret must be between 16 and 64 bytes");
        }
        return GbCrypto.base32(GbCrypto.randomBytes(length));
    }

    public static String uri(Object spec) {
        if (!(spec instanceof Map<?, ?> fields)) {
            throw new IllegalArgumentException("otp: uri expects a record");
        }
        for (String field : REQUIRED_FIELDS) {
            if (!fields.containsKey(field)) {
                throw new IllegalArgumentException("otp: uri needs " + field);
            }
            if (!(fields.get(field) instanceof String value) || value.isEmpty()) {
                throw new IllegalArgumentException("otp: uri's " + field + " must be a non-empty string");
            }
        }
        Map<String, Object> opts = defaults();
        opts.replaceAll((key, value) -> fields.containsKey(key) ? fields.get(key) : value);
        Options config = options(opts);
        String issuer = percent((String) fields.get("issuer"));
        String account = percent((String) fields.get("account"));
        return "otpauth://totp/" + issuer + ":" + account + "?secret=" + fields.get("secret")
                + "&issuer=" + issuer + "&algorithm=" + config.algorithm().toUpperCase(Locale.ROOT)
                + "&digits=" + GbPrint.format(opts.get("digits")) + "&period=" + GbPrint.format(opts.get("period"));
    }

    private static String percent(String input) {
        StringBuilder encoded = new StringBuilder();
        for (byte b : input.getBytes(StandardCharsets.UTF_8)) {
            int c = Byte.toUnsignedInt(b);
            if (c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z' || c >= '0' && c <= '9'
                    || "-._~".indexOf(c) >= 0) {
                encoded.append((char) c);
            } else {
                encoded.append('%').append(UPPER_HEX.toHexDigits(b));
            }
        }
        return encoded.toString();
    }

    public static List<String> recoveryCodes() {
        return recoveryCodes(10);
    }

    public static List<String> recoveryCodes(Object howMany) {
        double count = numeric(howMany);
        if (!isNumber(howMany) || count < 1 || count > 50) {
            throw new IllegalArgumentException("otp: recovery_codes takes between 1 and 50");
        }
        List<String> codes = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            codes.add(GbCrypto.hex(GbCrypto.randomBytes(5)));
        }
        return codes;
    }

    private record Options(int digits, double period, String algorithm, int skew, Object t0) {}

    private static Options options(Object input) {
        Map<String, Object> merged = defaults();
        if (input instanceof Map<?, ?> fields) {
            for (var field : fields.entrySet()) {
                if (!(field.getKey() instanceof String key) || !merged.containsKey(key)) {
                    throw new IllegalArgumentException("otp: no option '" + field.getKey() + "'; it takes "
                            + String.join(", ", merged.keySet()));
                }
                merged.put(key, field.getValue());
            }
        }
        if (!(merged.get("algorithm") instanceof String algorithm) || !ALGORITHMS.contains(algorithm)) {
            throw new IllegalArgumentException("otp: algorithm must be sha1, sha256 or sha512 (most authenticator apps only do sha1)");
        }
        if (!wholeInRange(merged.get("digits"), 6, 8)) {
            throw new IllegalArgumentException("otp: digits must be 6, 7 or 8");
        }
        if (!wholeInRange(merged.get("period"), 1, Double.MAX_VALUE)) {
            throw new IllegalArgumentException("otp: period must be a whole number of seconds");
        }
        if (!wholeInRange(merged.get("skew"), 0, 10)) {
            throw new IllegalArgumentException("otp: skew must be between 0 and 10 steps; a wider window is a weaker factor, fix the clock instead");
        }
        return new Options((int) numeric(merged.get("digits")), numeric(merged.get("period")),
                algorithm, (int) numeric(merged.get("skew")), merged.get("t0"));
    }

    private static boolean wholeInRange(Object value, double min, double max) {
        double n = numeric(value);
        if (value instanceof GbNumber gb && gb.kind() != GbNumber.Kind.INEXACT
                && gb.exactValue().stripTrailingZeros().scale() > 0) {
            return false;
        }
        return n >= min && n <= max && n == Math.floor(n);
    }

    private static boolean isNumber(Object value) {
        return value instanceof GbNumber || value instanceof Integer || value instanceof Long || value instanceof Double;
    }

    private static double numeric(Object value) {
        return isNumber(value) ? gbNumber(value).doubleValue() : Double.NaN;
    }

    private static GbNumber gbNumber(Object value) {
        if (value instanceof GbNumber n) {
            return n;
        }
        if (value instanceof Double n) {
            return GbNumber.inexact(n);
        }
        return GbNumber.integer(((Number) value).longValue());
    }
}
