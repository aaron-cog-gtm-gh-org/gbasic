package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbXml;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.runtime.MoneyCurrencies;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class FinioIso20022 {
    private static final String NAMESPACE_PREFIX = "urn:iso:std:iso:20022:tech:xsd:";
    private static final MoneyCurrencies CURRENCIES = new MoneyCurrencies();

    private FinioIso20022() {}

    public static String namespacePrefix() {
        return NAMESPACE_PREFIX;
    }

    public static String declaredMessage(Finio.Raw text) {
        return declaredMessage(text.bytes());
    }

    public static String declaredMessage(String text) {
        return declaredMessage(text.getBytes(StandardCharsets.UTF_8));
    }

    private static String declaredMessage(byte[] bytes) {
        byte[] prefix = NAMESPACE_PREFIX.getBytes(StandardCharsets.UTF_8);
        int at = indexOf(bytes, prefix, 0);
        if (at < 0) {
            return "";
        }
        int i = at + prefix.length;
        int n = bytes.length;
        StringBuilder out = new StringBuilder();
        while (i < n) {
            int b = bytes[i] & 0xFF;
            if ((b >= 'a' && b <= 'z') || (b >= '0' && b <= '9') || b == '.') {
                out.append((char) b);
                i++;
            } else {
                break;
            }
        }
        return out.toString();
    }

    public static boolean isFamily(String message, String family) {
        byte[] mb = message.getBytes(StandardCharsets.UTF_8);
        byte[] fb = family.getBytes(StandardCharsets.UTF_8);
        if (mb.length <= fb.length) {
            return false;
        }
        for (int i = 0; i < fb.length; i++) {
            if (mb[i] != fb[i]) {
                return false;
            }
        }
        return mb[fb.length] == '.';
    }

    public static Map<String, Object> textField(Object node, String path, String fullPath, int occurrence) {
        Object found = GbXml.find(node, path);
        Map<String, Object> loc = Finio.location("xml", Map.of("path", fullPath, "occurrence", occurrence));
        Map<String, Object> out = new LinkedHashMap<>();
        if (GbXml.isUnknown(found)) {
            out.put("status", "unknown");
            out.put("value", UNKNOWN);
            out.put("raw", UNKNOWN);
            out.put("location", loc);
            return out;
        }
        String raw = GbXml.text(found);
        String trimmed = trimAscii(raw);
        if (trimmed.isEmpty()) {
            out.put("status", "unknown");
            out.put("value", UNKNOWN);
            out.put("raw", raw);
            out.put("location", loc);
            return out;
        }
        out.put("status", "ok");
        out.put("value", trimmed);
        out.put("raw", raw);
        out.put("location", loc);
        return out;
    }

    public static Map<String, Object> numberField(Object node, String path, String fullPath, int occurrence) {
        Map<String, Object> f = textField(node, path, fullPath, occurrence);
        if (!"ok".equals(f.get("status"))) {
            return f;
        }
        String val = (String) f.get("value");
        Map<String, Object> out = new LinkedHashMap<>();
        if (!allDigits(val)) {
            out.put("status", "invalid");
            out.put("value", UNKNOWN);
            out.put("raw", f.get("raw"));
            out.put("location", f.get("location"));
            out.put("why", "expected a count, found '" + val + "'");
            return out;
        }
        out.put("status", "ok");
        out.put("value", parseExactInt(val));
        out.put("raw", f.get("raw"));
        out.put("location", f.get("location"));
        return out;
    }

    private static Number parseExactInt(String digits) {
        try {
            return Long.parseLong(digits);
        } catch (NumberFormatException ignored) {
            return new BigInteger(digits);
        }
    }

    public static Map<String, Object> amountField(Object node, String path, String fullPath, int occurrence) {
        Object found = GbXml.find(node, path);
        Map<String, Object> loc = Finio.location("xml", Map.of("path", fullPath, "occurrence", occurrence));
        Map<String, Object> out = new LinkedHashMap<>();
        if (GbXml.isUnknown(found)) {
            out.put("status", "unknown");
            out.put("value", UNKNOWN);
            out.put("raw", UNKNOWN);
            out.put("location", loc);
            out.put("currency", UNKNOWN);
            return out;
        }
        String t = trimAscii(GbXml.text(found));
        String ccy = String.valueOf(GbXml.attr(found, "Ccy", ""));
        if (t.isEmpty()) {
            out.put("status", "unknown");
            out.put("value", UNKNOWN);
            out.put("raw", t);
            out.put("location", loc);
            out.put("currency", UNKNOWN);
            return out;
        }
        if (ccy.isEmpty()) {
            out.put("status", "invalid");
            out.put("value", UNKNOWN);
            out.put("raw", t);
            out.put("location", loc);
            out.put("currency", UNKNOWN);
            out.put("why", "the amount carries no Ccy attribute, so it is a number in no currency");
            return out;
        }
        if (!isDecimal(t)) {
            out.put("status", "invalid");
            out.put("value", UNKNOWN);
            out.put("raw", t);
            out.put("location", loc);
            out.put("currency", ccy);
            out.put("why", "'" + t + "' is not a decimal amount");
            return out;
        }
        Object m = moneyOf(ccy, t);
        if (m == UNKNOWN) {
            out.put("status", "invalid");
            out.put("value", UNKNOWN);
            out.put("raw", t);
            out.put("location", loc);
            out.put("currency", ccy);
            out.put("why", "'" + ccy + "' is not a currency this build knows");
            return out;
        }
        out.put("status", "ok");
        out.put("value", m);
        out.put("raw", t);
        out.put("location", loc);
        out.put("currency", ccy);
        return out;
    }

    public static Map<String, Object> decimalField(Object node, String path, String fullPath, int occurrence, String ccy) {
        Map<String, Object> f = textField(node, path, fullPath, occurrence);
        if (!"ok".equals(f.get("status"))) {
            return f;
        }
        String val = (String) f.get("value");
        Map<String, Object> out = new LinkedHashMap<>();
        if (!isDecimal(val)) {
            out.put("status", "invalid");
            out.put("value", UNKNOWN);
            out.put("raw", f.get("raw"));
            out.put("location", f.get("location"));
            out.put("currency", ccy);
            out.put("why", "'" + val + "' is not a decimal amount");
            return out;
        }
        if (ccy == null || ccy.isEmpty()) {
            out.put("status", "invalid");
            out.put("value", UNKNOWN);
            out.put("raw", f.get("raw"));
            out.put("location", f.get("location"));
            out.put("currency", UNKNOWN);
            out.put("why", "this total has no currency of its own and its context declares none");
            return out;
        }
        Object m = moneyOf(ccy, val);
        if (m == UNKNOWN) {
            out.put("status", "invalid");
            out.put("value", UNKNOWN);
            out.put("raw", f.get("raw"));
            out.put("location", f.get("location"));
            out.put("currency", ccy);
            out.put("why", "'" + ccy + "' is not a currency this build knows");
            return out;
        }
        out.put("status", "ok");
        out.put("value", m);
        out.put("raw", f.get("raw"));
        out.put("location", f.get("location"));
        out.put("currency", ccy);
        return out;
    }

    public static Object moneyOf(String ccy, String text) {
        try {
            return Money.of(CURRENCIES.unit(ccy), text);
        } catch (RuntimeException ignored) {
            return UNKNOWN;
        }
    }

    public static boolean isDecimal(String s) {
        byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
        int n = bytes.length;
        if (n == 0) {
            return false;
        }
        int dots = 0;
        int digits = 0;
        for (int i = 0; i < n; i++) {
            int c = bytes[i] & 0xFF;
            if (c == '.') {
                dots++;
            } else if (c == '-' && i == 0) {
                // optional leading minus sign
            } else {
                if (c < '0' || c > '9') {
                    return false;
                }
                digits++;
            }
        }
        return dots <= 1 && digits > 0;
    }

    public static boolean allDigits(String s) {
        byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
        int n = bytes.length;
        if (n == 0) {
            return false;
        }
        for (int i = 0; i < n; i++) {
            int c = bytes[i] & 0xFF;
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }

    static String trimAscii(String s) {
        int lo = 0;
        int hi = s.length();
        while (lo < hi && isWs(s.charAt(lo))) {
            lo++;
        }
        while (hi > lo && isWs(s.charAt(hi - 1))) {
            hi--;
        }
        return s.substring(lo, hi);
    }

    private static boolean isWs(char c) {
        return c == ' ' || c == '\t' || c == '\n' || c == '\r';
    }

    static int indexOf(byte[] haystack, byte[] needle, int from) {
        if (needle.length == 0) {
            return from;
        }
        int limit = haystack.length - needle.length;
        outer:
        for (int i = Math.max(0, from); i <= limit; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (haystack[i + j] != needle[j]) {
                    continue outer;
                }
            }
            return i;
        }
        return -1;
    }
}
