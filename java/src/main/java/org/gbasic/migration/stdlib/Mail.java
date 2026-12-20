package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbConsole;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbPrint;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.security.SecureRandom;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class Mail {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Pattern WORD = Pattern.compile("=\\?([^? ]+)\\?([BbQq])\\?([^? ]*)\\?=");
    private static final Pattern TOKEN = Pattern.compile("[a-zA-Z0-9-]+");
    private static final Pattern MEDIA = Pattern.compile("[a-z0-9!#$&^_.+-]+/[a-z0-9!#$&^_.+-]+");
    private static final Pattern SECTION = Pattern.compile("([^*]+)\\*(\\d*)(\\*?)");
    private static final Pattern IDS = Pattern.compile("<[^<>]*>");
    private static final Pattern DATE = Pattern.compile("^\\s*(?:[A-Za-z]+\\s*,\\s*)?([0-9]{1,2})\\s+([A-Za-z]+)\\s+([0-9]{2,4})\\s+"
            + "([0-9]{1,2}):([0-9]{2})(?::([0-9]{2}))?\\s*([+-][0-9]{4}|[A-Za-z]+)?\\s*(?:\\(.*\\))?\\s*$");
    private static final Map<String, String> ZONES = Map.ofEntries(Map.entry("ut", "+0000"), Map.entry("gmt", "+0000"),
            Map.entry("z", "+0000"), Map.entry("est", "-0500"), Map.entry("edt", "-0400"), Map.entry("cst", "-0600"),
            Map.entry("cdt", "-0500"), Map.entry("mst", "-0700"), Map.entry("mdt", "-0600"), Map.entry("pst", "-0800"), Map.entry("pdt", "-0700"));
    private static final Set<String> RESERVED = Set.of("from", "to", "cc", "bcc", "subject", "date", "message-id",
            "mime-version", "content-type", "content-transfer-encoding");
    private static final List<String> FIELDS = List.of("from", "to", "cc", "bcc", "reply_to", "subject", "body", "html",
            "attachments", "headers", "date", "zone");
    private static final DateTimeFormatter DATE_OUT = DateTimeFormatter.ofPattern("EEE, dd MMM uuuu HH:mm:ss xx", Locale.ENGLISH);

    private Mail() {}

    public record Address(String name, String address) {}
    public record Composed(String from, List<String> recipients, String messageId, String text) {}
    public record Header(String name, String value) {}
    public record Part(String path, String type, Map<String, String> params, String charset, String disposition,
                       String filename, String encoding, String contentId, List<Header> headers, byte[] body,
                       String text, boolean flowed, Message message) {
        public Part { body = body.clone(); }
        @Override public byte[] body() { return body.clone(); }
    }
    public record Message(List<Header> headers, Address from, List<Address> to, List<Address> cc, List<Address> replyTo,
                          String subject, GbDateTime date, GbDuration dateOffset, String messageId, List<String> inReplyTo,
                          List<String> references, String type, List<Part> parts, String text, String textPart,
                          String html, String htmlPart, List<Part> attachments, List<String> problems) {}

    public static boolean isAscii(String text) { return text.chars().allMatch(c -> c < 128); }
    private static IllegalArgumentException refuse(String why) { return new IllegalArgumentException("mail.compose: " + why); }

    private static void rejectControl(String field, String value) {
        if (value.indexOf('\r') >= 0 || value.indexOf('\n') >= 0) {
            throw refuse(field + " contains a line break, which would let it write its own headers; remove it -- headers cannot span lines");
        }
        if (value.indexOf(0) >= 0) throw refuse(field + " contains a NUL byte");
    }

    public static String encodeWord(String text) {
        return isAscii(text) ? text : "=?utf-8?B?" + Base64.getEncoder().encodeToString(text.getBytes(UTF_8)) + "?=";
    }

    public static String wrapBase64(String text) { return wrapBase64(text.getBytes(UTF_8)); }
    public static String wrapBase64(byte[] bytes) { return Base64.getMimeEncoder(76, new byte[]{'\n'}).encodeToString(bytes); }

    public static Address addressParts(String field, String address) {
        rejectControl(field, address);
        String text = GbConsole.trim(address), name = "", addr = text;
        if (text.isEmpty()) throw refuse(field + " is empty");
        int open = text.indexOf('<');
        if (open >= 0) {
            if (!text.endsWith(">")) throw refuse(field + " has '<' without a closing '>': " + text);
            name = GbConsole.trim(text.substring(0, open));
            addr = GbConsole.trim(text.substring(open + 1, text.length() - 1));
        }
        if (!addr.contains("@")) throw refuse(field + " is not an address (no '@'): " + addr);
        if (addr.contains(" ")) throw refuse(field + " has a space inside the address: " + addr);
        return new Address(name, addr);
    }

    public static String formatAddress(String field, String address) { return formatAddress(addressParts(field, address)); }
    private static String formatAddress(Address a) { return a.name.isEmpty() ? a.address : encodeWord(a.name) + " <" + a.address + ">"; }
    public static String formatDate(GbDateTime when) { return formatDate(when, "local"); }
    public static String formatDate(GbDateTime when, String zone) {
        return formatDate(when.value().toInstant(ZoneOffset.UTC), zone);
    }
    private static String formatDate(Instant when, String zone) {
        return DATE_OUT.format(when.atZone(zone.equals("local") ? ZoneId.systemDefault() : ZoneId.of(zone)));
    }

    private static String randomHex(int bytes) {
        byte[] random = new byte[bytes];
        RANDOM.nextBytes(random);
        return HexFormat.of().formatHex(random);
    }

    private static List<?> asList(Object value) {
        return value == null || value == UNKNOWN || value == NOTHING ? List.of()
                : value instanceof List<?> list ? list : List.of(value);
    }

    public static Composed compose(Map<String, ?> message) {
        for (String field : message.keySet()) {
            if (!FIELDS.contains(field)) throw refuse("unknown field '" + field + "'; expected one of " + String.join(", ", FIELDS));
        }
        if (!message.containsKey("from")) throw refuse("from is required");
        Address sender = addressParts("from", (String) message.get("from"));
        var recipients = new ArrayList<String>();
        var heads = new ArrayList<String>();
        heads.add("From: " + formatAddress(sender));
        for (String field : List.of("to", "cc", "bcc")) {
            var formatted = new ArrayList<String>();
            for (Object input : asList(message.get(field))) {
                Address address = addressParts(field, (String) input);
                recipients.add(address.address);
                formatted.add(formatAddress(address));
            }
            if (!formatted.isEmpty() && !field.equals("bcc")) heads.add((field.equals("to") ? "To: " : "Cc: ") + String.join(", ", formatted));
        }
        if (recipients.isEmpty()) throw refuse("no recipients (to, cc and bcc are all empty)");
        String subject = (String) fallback(message, "subject", "");
        rejectControl("subject", subject);
        String body = (String) fallback(message, "body", "");
        Object html = fallback(message, "html", UNKNOWN);
        Object when = fallback(message, "date", Instant.now());
        Instant instant = when instanceof GbDateTime d ? d.value().toInstant(ZoneOffset.UTC) : (Instant) when;
        String id = "<" + randomHex(16) + "@" + sender.address.substring(sender.address.indexOf('@') + 1) + ">";
        if (message.containsKey("reply_to")) heads.add("Reply-To: " + formatAddress("reply_to", (String) message.get("reply_to")));
        heads.add("Subject: " + encodeWord(subject));
        heads.add("Date: " + formatDate(instant, (String) fallback(message, "zone", "local")));
        heads.add("Message-ID: " + id);
        heads.add("MIME-Version: 1.0");
        if (message.containsKey("headers")) {
            if (!(message.get("headers") instanceof Map<?, ?> extra)) throw refuse("headers must be a record");
            for (var entry : extra.entrySet()) {
                String name = (String) entry.getKey();
                if (!TOKEN.matcher(name).matches()) throw refuse("'" + name + "' is not a valid header name -- letters, digits and '-' only");
                if (RESERVED.contains(lower(name))) throw refuse("'" + name + "' is written by mail.compose; supplying it would put the field in the message twice");
                String value = GbPrint.format(entry.getValue());
                rejectControl("header " + name, value);
                heads.add(name + ": " + value);
            }
        }
        String main = textPart(body, "text/plain");
        if (html != UNKNOWN) main = multipart("alternative", List.of(main, textPart((String) html, "text/html")));
        var attachments = asList(message.get("attachments"));
        if (!attachments.isEmpty()) {
            var parts = new ArrayList<String>();
            parts.add(main);
            for (Object item : attachments) parts.add(attachment(item));
            main = multipart("mixed", parts);
        }
        return new Composed(sender.address, List.copyOf(recipients), id, String.join("\n", heads) + "\n" + main + "\n");
    }

    private static Object fallback(Map<String, ?> values, String key, Object fallback) {
        return values.containsKey(key) ? values.get(key) : fallback;
    }

    private static String textPart(String content, String type) {
        if (!content.endsWith("\n")) content += "\n";
        boolean base64 = !isAscii(content) || content.indexOf(0) >= 0
                || Pattern.compile("\\n").splitAsStream(content).anyMatch(s -> s.length() >= 900);
        return "Content-Type: " + type + "; charset=\"utf-8\"\nContent-Transfer-Encoding: "
                + (base64 ? "base64\n\n" + wrapBase64(content) : "7bit\n\n" + content.substring(0, content.length() - 1));
    }

    private static String attachment(Object item) {
        if (!(item instanceof Map<?, ?> fields)) throw refuse("each attachment must be a record with name and content");
        if (!fields.containsKey("name") || !fields.containsKey("content")) throw refuse("each attachment needs a name and content");
        Object raw = fields.get("content");
        if (!(raw instanceof String || raw instanceof byte[])) throw refuse("attachment '" + fields.get("name") + "' content must be a string");
        String name = (String) fields.get("name"), kind = fields.containsKey("type") ? (String) fields.get("type") : "application/octet-stream";
        rejectControl("attachment name", name);
        rejectControl("attachment type", kind);
        return "Content-Type: " + kind + "; name=\"" + name + "\"\nContent-Transfer-Encoding: base64\n"
                + "Content-Disposition: attachment; filename=\"" + name + "\"\n\n"
                + wrapBase64(raw instanceof byte[] bytes ? bytes : ((String) raw).getBytes(UTF_8));
    }

    private static String multipart(String subtype, List<String> parts) {
        for (int i = 0; i < 8; i++) {
            String boundary = "=_gbasic_" + randomHex(12) + "_=";
            if (parts.stream().anyMatch(p -> p.contains(boundary))) continue;
            var result = new StringBuilder("Content-Type: multipart/" + subtype + "; boundary=\"" + boundary + "\"\n\n");
            for (String part : parts) result.append("--").append(boundary).append('\n').append(part).append("\n\n");
            return result.append("--").append(boundary).append("--").toString();
        }
        throw refuse("could not find an unused MIME boundary");
    }

    public static Message parse(String raw) { return parse(raw.getBytes(UTF_8)); }
    public static Message parse(byte[] raw) { return message(entity(wire(raw), 0, "text/plain", "", true)); }
    public static String header(Message m, String name) { return headersNamed(m, name).stream().findFirst().map(Header::value).orElse(null); }
    public static List<String> headerAll(Message m, String name) { return headersNamed(m, name).stream().map(Header::value).toList(); }
    public static List<Header> headersNamed(Message m, String name) { return m.headers.stream().filter(h -> h.name.equalsIgnoreCase(name)).toList(); }

    private static String wire(byte[] raw) { return new String(raw, ISO_8859_1); }
    private static byte[] bytes(String raw) { return raw.getBytes(ISO_8859_1); }
    private static boolean wsp(char c) { return c == ' ' || c == '\t'; }
    private static String lower(String value) { return value.toLowerCase(Locale.ROOT); }
    private static String chomp(String value) { return value.endsWith("\r") ? value.substring(0, value.length() - 1) : value; }
    private static String trimHeader(String raw) { return raw.replace("\r", "").replace("\n", "").replaceAll("^[ \t]+|[ \t]+$", ""); }

    private record Head(List<Header> headers, String body, List<String> problems) {}
    private static Head head(String raw, boolean top) {
        var headers = new ArrayList<Header>();
        var problems = new ArrayList<String>();
        int at = 0;
        boolean first = true;
        while (at < raw.length()) {
            int end = raw.indexOf('\n', at);
            int next = end < 0 ? raw.length() : end + 1;
            String line = chomp(raw.substring(at, end < 0 ? raw.length() : end));
            if (line.isEmpty()) return new Head(headers, raw.substring(next), problems);
            if (first && top && line.startsWith("From ")) { first = false; at = next; continue; }
            first = false;
            int colon = line.indexOf(':');
            if (wsp(line.charAt(0)) && !headers.isEmpty()) {
                int index = headers.size() - 1;
                Header last = headers.get(index);
                headers.set(index, new Header(last.name, last.value + line));
            } else if (colon > 0 && line.substring(0, colon).chars().allMatch(c -> c >= 33 && c <= 126)) {
                headers.add(new Header(line.substring(0, colon), line.substring(colon + 1)));
            } else {
                problems.add("a line in the headers is not a header (" + show(line) + "); the body is taken to begin there");
                break;
            }
            at = next;
        }
        return new Head(headers, raw.substring(at), problems);
    }

    private static String rawHeader(List<Header> headers, String name) {
        for (Header h : headers) if (h.name.equalsIgnoreCase(name)) return trimHeader(h.value);
        return null;
    }

    private record Read(String text, String problem) {}
    private static Read utf8(String raw, String charset) {
        String c = switch (lower(GbConsole.trim(charset))) {
            case "", "us-ascii", "ascii", "ansi_x3.4-1968" -> "us-ascii";
            case "utf-8", "utf8" -> "utf-8";
            case "iso-8859-1", "iso8859-1", "iso_8859-1", "latin1", "latin-1", "l1" -> "ISO-8859-1";
            case "windows-1252", "cp1252" -> "windows-1252";
            case "utf-16", "utf-16le", "utf-16be" -> lower(GbConsole.trim(charset));
            default -> null;
        };
        if (c == null) return new Read(null, "its charset '" + charset + "' is not one gBASIC reads "
                + "(us-ascii, utf-8, iso-8859-1, windows-1252, utf-16); its bytes are in the part's body");
        var buffer = ByteBuffer.wrap(bytes(raw));
        try {
            String text = Charset.forName(c.equals("us-ascii") ? "utf-8" : c).newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(buffer).toString();
            return new Read(text, c.equals("us-ascii") && !isAscii(text) ? "it is labelled us-ascii and holds UTF-8; it was read as UTF-8" : null);
        } catch (CharacterCodingException e) {
            return new Read(null, c.equals("utf-8") || c.equals("us-ascii") ? "it is labelled " + c + " and byte "
                    + buffer.position() + " is not UTF-8; its bytes are in the part's body" : "it does not read as " + charset + " (" + e.getMessage() + ")");
        }
    }

    private static String show(String raw) {
        String shortRaw = raw.length() > 60 ? raw.substring(0, 60) + "..." : raw;
        String text = utf8(shortRaw, "utf-8").text;
        return "'" + (text == null ? shortRaw : text).replace('\r', ' ').replace('\t', ' ') + "'";
    }
    private static Read headerBytes(String raw) {
        Read u = utf8(raw, "utf-8");
        return u.text == null ? new Read(raw, "holds bytes that are not UTF-8; they were read as Latin-1") : u;
    }

    private static Read base64(String text) {
        String s = text.replaceAll("[\r\n \t]", "");
        try {
            return new Read(wire(Base64.getDecoder().decode(s)), null);
        } catch (IllegalArgumentException e) {
            return new Read(null, "its base64 does not decode (base64_decode: not valid base64)");
        }
    }

    private static int hex(char c) {
        return c >= '0' && c <= '9' ? c - '0' : c >= 'A' && c <= 'F' ? c - 'A' + 10 : c >= 'a' && c <= 'f' ? c - 'a' + 10 : -1;
    }
    private static String quotedPrintable(String raw) {
        var out = new StringBuilder();
        String[] lines = raw.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = chomp(lines[i]).replaceFirst("[ \t]+$", "");
            if (line.endsWith("=")) out.append(unhex(line.substring(0, line.length() - 1)));
            else {
                out.append(unhex(line));
                if (i + 1 < lines.length) out.append(lines[i].endsWith("\r") ? "\r\n" : "\n");
            }
        }
        return out.toString();
    }

    private static String unhex(String s) {
        var out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '=' && i + 1 < s.length()) {
                if (i + 2 < s.length() && hex(s.charAt(i + 1)) >= 0 && hex(s.charAt(i + 2)) >= 0) {
                    out.append((char) (hex(s.charAt(i + 1)) * 16 + hex(s.charAt(i + 2))));
                    i += 2;
                    continue;
                }
            }
            out.append(c);
        }
        return out.toString();
    }

    private static Read encoded(String token) {
        var matcher = WORD.matcher(token);
        var result = new StringBuilder();
        int at = 0;
        while (at < token.length()) {
            matcher.region(at, token.length());
            if (!matcher.lookingAt()) return null;
            String charset = matcher.group(1).split("\\*", -1)[0], mode = matcher.group(2), data = matcher.group(3);
            if (charset.isEmpty()) return null;
            Read value = mode.equalsIgnoreCase("B") ? base64(data) : new Read(unhex(data.replace('_', ' ')), null);
            if (value.text != null) value = utf8(value.text, charset);
            if (value.text == null) return new Read(null, "the encoded word " + matcher.group() + ": " + value.problem);
            result.append(value.text);
            at = matcher.end();
        }
        return at == 0 ? null : new Read(result.toString(), null);
    }

    private static String decodeWords(String raw, List<String> problems) {
        if (!raw.contains("=?")) return note(headerBytes(raw), problems);
        var out = new StringBuilder();
        int at = 0;
        boolean prev = false;
        while (at < raw.length()) {
            int start = at;
            while (at < raw.length() && wsp(raw.charAt(at))) at++;
            String whitespace = raw.substring(start, at);
            start = at;
            while (at < raw.length() && !wsp(raw.charAt(at))) at++;
            String token = raw.substring(start, at);
            Read e = encoded(token);
            boolean good = e != null && e.text != null;
            if (!(prev && good)) out.append(whitespace);
            if (good) out.append(e.text);
            else {
                if (e != null) problems.add(e.problem);
                out.append(note(headerBytes(token), problems));
            }
            prev = good;
        }
        return out.toString();
    }

    private static String note(Read value, List<String> problems) {
        if (value.problem != null) problems.add(value.problem);
        return value.text;
    }

    private record Param(String name, String value) {}
    private record Parameters(String value, Map<String, String> params) {}
    private record Extended(int index, String value, boolean encoded) {}
    private static Parameters parameters(String raw, List<String> problems) {
        int pos = raw.indexOf(';');
        if (pos < 0) return new Parameters(lower(trimHeader(raw)), Map.of());
        String value = lower(trimHeader(raw.substring(0, pos++)));
        var items = new ArrayList<Param>();
        while (pos < raw.length()) {
            while (pos < raw.length() && (wsp(raw.charAt(pos)) || raw.charAt(pos) == ';')) pos++;
            int start = pos;
            while (pos < raw.length() && raw.charAt(pos) != '=' && raw.charAt(pos) != ';') pos++;
            if (pos == raw.length() || raw.charAt(pos) != '=') continue;
            String name = lower(trimHeader(raw.substring(start, pos++)));
            while (pos < raw.length() && wsp(raw.charAt(pos))) pos++;
            String content;
            if (pos < raw.length() && raw.charAt(pos) == '"') {
                pos++;
                var unquoted = new StringBuilder();
                while (pos < raw.length() && raw.charAt(pos) != '"') {
                    if (raw.charAt(pos) == '\\' && pos + 1 < raw.length()) pos++;
                    unquoted.append(raw.charAt(pos++));
                }
                if (pos < raw.length()) pos++;
                else problems.add("the parameter " + name + " has no closing quote");
                while (pos < raw.length() && raw.charAt(pos) != ';') pos++;
                content = unquoted.toString();
            } else {
                int end = raw.indexOf(';', pos);
                if (end < 0) end = raw.length();
                content = trimHeader(raw.substring(pos, end));
                pos = end;
            }
            if (!name.isEmpty()) items.add(new Param(name, content));
        }
        var simple = new LinkedHashMap<String, String>();
        var extended = new LinkedHashMap<String, List<Extended>>();
        for (Param item : items) {
            var section = SECTION.matcher(item.name);
            if (!section.matches()) {
                if (item.name.contains("*")) problems.add("the parameter " + item.name + " is not an RFC 2231 section");
                else simple.putIfAbsent(item.name, item.value);
                continue;
            }
            int index;
            try { index = section.group(2).isEmpty() ? 0 : Integer.parseInt(section.group(2)); }
            catch (NumberFormatException e) { problems.add("the parameter " + item.name + " is not an RFC 2231 section"); continue; }
            extended.computeIfAbsent(section.group(1), ignored -> new ArrayList<>())
                    .add(new Extended(index, item.value, section.group(2).isEmpty() || !section.group(3).isEmpty()));
        }
        var cooked = new LinkedHashMap<String, String>();
        simple.forEach((name, content) -> cooked.put(name, decodeWords(content, new ArrayList<>())));
        extended.forEach((name, segments) -> {
            var out = new StringBuilder();
            String charset = "";
            boolean first = true;
            segments.sort(java.util.Comparator.comparingInt(Extended::index));
            for (Extended piece : segments) {
                String p = piece.value;
                if (piece.encoded) {
                    int a = p.indexOf('\''), b = a < 0 ? -1 : p.indexOf('\'', a + 1);
                    if (first && b >= 0) { charset = p.substring(0, a); p = p.substring(b + 1); }
                    p = unhex(p.replace('%', '='));
                }
                out.append(p);
                first = false;
            }
            if (!charset.isEmpty()) {
                Read read = utf8(out.toString(), charset);
                if (read.text != null) { cooked.put(name, read.text); return; }
                problems.add("the parameter " + name + ": " + read.problem);
                cooked.put(name, out.toString());
            } else cooked.put(name, decodeWords(out.toString(), new ArrayList<>()));
        });
        return new Parameters(value, Collections.unmodifiableMap(cooked));
    }

    private record Pieces(List<String> parts, List<String> problems) {}
    private static Pieces splitParts(String body, String boundary) {
        var parts = new ArrayList<String>(); var problems = new ArrayList<String>();
        String delim = "--" + wire(boundary.getBytes(UTF_8));
        int pos = 0, start = -1;
        boolean closed = false;
        while (pos < body.length()) {
            int end = body.indexOf('\n', pos);
            if (end < 0) end = body.length();
            if (body.startsWith(delim, pos)) {
                String rest = chomp(body.substring(Math.min(pos + delim.length(), end), end));
                boolean closing = rest.startsWith("--");
                if (closing) rest = rest.substring(2);
                if (rest.chars().allMatch(c -> wsp((char) c))) {
                    if (start >= 0) {
                        int tail = pos > start ? pos - 1 : pos;
                        if (tail > start && body.charAt(tail - 1) == '\r') tail--;
                        parts.add(body.substring(start, tail));
                    }
                    if (closing) { closed = true; break; }
                    start = end + 1;
                }
            }
            pos = end + 1;
        }
        if (start < 0) problems.add("no line begins its boundary, so it has no parts");
        else if (!closed) {
            if (start < body.length()) parts.add(body.substring(start));
            problems.add("it ends without its closing boundary; the last part runs to the end");
        }
        return new Pieces(parts, problems);
    }

    private record Entity(String path, String type, Map<String, String> params, String charset, String disposition,
                          String filename, String encoding, String contentId, List<Header> headers, List<Header> rawHeaders,
                          String body, String text, List<Entity> children, Message message, List<String> problems) {
        boolean flowed() { return type.equals("text/plain") && "flowed".equalsIgnoreCase(params.get("format")); }
        String partPath() { return path.isEmpty() ? "1" : path; }
        Part part() { return new Part(partPath(), type, params, charset, disposition, filename, encoding, contentId,
                headers, bytes(body), text, flowed(), message); }
    }

    private static String where(String path) { return path.isEmpty() ? "" : "part " + path + ": "; }
    private static Entity entity(String raw, int depth, String defaultType, String path, boolean top) {
        Head head = head(raw, top);
        String place = where(path);
        var problems = new ArrayList<String>();
        head.problems.forEach(p -> problems.add(place + p));
        var headers = new ArrayList<Header>();
        for (Header h : head.headers) {
            var notes = new ArrayList<String>();
            headers.add(new Header(h.name, decodeWords(trimHeader(h.value), notes)));
            notes.forEach(p -> problems.add(place + "header " + h.name + ": " + p));
        }
        String type = defaultType, disposition = "", filename = null, text = null, body = head.body;
        Map<String, String> params = Map.of();
        String ct = rawHeader(head.headers, "content-type"), cd = rawHeader(head.headers, "content-disposition");
        var notes = new ArrayList<String>();
        if (ct != null) {
            Parameters parsed = parameters(ct, notes);
            notes.forEach(p -> problems.add(place + p));
            notes.clear();
            if (!MEDIA.matcher(parsed.value).matches()) {
                problems.add(place + "its Content-Type " + show(ct) + " is not a type; it is read as text/plain");
                type = "text/plain";
            } else { type = parsed.value; params = parsed.params; }
        }
        String charset = params.get("charset");
        if (charset != null) charset = lower(charset);
        if (cd != null) {
            Parameters parsed = parameters(cd, notes);
            notes.forEach(p -> problems.add(place + p));
            disposition = parsed.value;
            filename = parsed.params.get("filename");
        }
        if (filename == null) filename = params.get("name");
        String encoding = rawHeader(head.headers, "content-transfer-encoding");
        encoding = encoding == null ? "7bit" : lower(encoding);
        String contentId = rawHeader(head.headers, "content-id");
        List<Entity> children = null;
        Message embedded = null;
        if (type.startsWith("multipart/")) {
            children = new ArrayList<>();
            String boundary = params.get("boundary");
            if (boundary == null || boundary.isEmpty()) problems.add(place + "it is " + type + " with no boundary, so its parts cannot be found");
            else if (depth >= 32) problems.add(place + "it is nested 32 deep; nothing inside it was read");
            else {
                var pieces = splitParts(body, boundary);
                pieces.problems.forEach(p -> problems.add(place + p));
                String childType = type.equals("multipart/digest") ? "message/rfc822" : "text/plain";
                for (int i = 0; i < pieces.parts.size(); i++) {
                    Entity e = entity(pieces.parts.get(i), depth + 1, childType, (path.isEmpty() ? "" : path + ".") + (i + 1), false);
                    problems.addAll(e.problems);
                    children.add(e);
                }
            }
        } else {
            if (encoding.equals("base64")) {
                Read decoded = base64(body);
                if (decoded.text == null) problems.add(place + decoded.problem + "; its body is as sent");
                else body = decoded.text;
            } else if (encoding.equals("quoted-printable")) body = quotedPrintable(body);
            else if (!Set.of("7bit", "8bit", "binary").contains(encoding)) {
                problems.add(place + "its Content-Transfer-Encoding '" + encoding + "' is not one MIME defines; its body is as sent");
            }
            if (type.startsWith("text/")) {
                Read read = utf8(body, charset == null ? "us-ascii" : charset);
                if (read.problem != null) problems.add(place + read.problem);
                if (read.text != null) text = read.text.replace("\r\n", "\n");
            } else if (type.equals("message/rfc822") || type.equals("message/global")) {
                if (depth >= 32) problems.add(place + "it is nested 32 deep; the message inside was not read");
                else {
                    embedded = message(entity(body, depth + 1, "text/plain", "", false));
                    embedded.problems.forEach(p -> problems.add(place + "the message inside: " + p));
                }
            }
        }
        return new Entity(path, type, params, charset, disposition, filename, encoding, contentId, List.copyOf(headers),
                head.headers, body, text, children, embedded, List.copyOf(problems));
    }

    private record Phrase(String value, boolean quoted) {}
    private static boolean mailboxDelimiter(char c) { return wsp(c) || ",;(\"<:\r\n".indexOf(c) >= 0; }
    private static List<Address> addresses(String raw, String name, List<String> problems) {
        var parsed = new ArrayList<Address>(); var skipped = new ArrayList<String>();
        var phrase = new ArrayList<Phrase>(); var bare = new StringBuilder();
        String angle = null;
        for (int i = 0; i <= raw.length();) {
            char c = i == raw.length() ? ',' : raw.charAt(i);
            if (c == ',' || c == ';') {
                if (angle != null) parsed.add(new Address(phrase(phrase), headerBytes(angle).text));
                else if (!bare.isEmpty()) {
                    if (bare.indexOf("@") >= 0) parsed.add(new Address("", headerBytes(bare.toString()).text));
                    else skipped.add(bare.toString());
                }
                angle = null; phrase.clear(); bare.setLength(0); i++;
            } else if (c == ':') {
                phrase.clear(); bare.setLength(0); i++;
            } else if (wsp(c) || c == '\r' || c == '\n') i++;
            else if (c == '(') {
                int depth = 1;
                i++;
                while (i < raw.length() && depth > 0) {
                    char d = raw.charAt(i++);
                    if (d == '\\') i++;
                    else if (d == '(') depth++;
                    else if (d == ')') depth--;
                }
            } else if (c == '"') {
                var q = new StringBuilder();
                i++;
                while (i < raw.length() && raw.charAt(i) != '"') {
                    if (raw.charAt(i) == '\\' && i + 1 < raw.length()) i++;
                    q.append(raw.charAt(i++));
                }
                phrase.add(new Phrase(q.toString(), true)); bare.append('"').append(q).append('"');
                if (i < raw.length()) i++;
            } else if (c == '<') {
                int end = raw.indexOf('>', i + 1);
                if (end < 0) end = raw.length();
                angle = raw.substring(i + 1, end).replace(" ", "").replace("\t", "").replace("\r\n", "");
                if (angle.startsWith("@") && angle.contains(":")) angle = angle.substring(angle.indexOf(':') + 1);
                i = Math.min(end + 1, raw.length());
            } else {
                int start = i++;
                while (i < raw.length() && !mailboxDelimiter(raw.charAt(i))) i++;
                String atom = raw.substring(start, i);
                phrase.add(new Phrase(atom, false)); bare.append(atom);
            }
        }
        for (String word : skipped) problems.add("the " + name + " header holds " + show(word) + ", which is not an address");
        if (name.equals("From") && parsed.isEmpty() && skipped.isEmpty()) problems.add("the From header holds no address: " + show(raw));
        return parsed;
    }

    private static String phrase(List<Phrase> words) {
        var text = new StringBuilder();
        boolean prior = false;
        for (Phrase word : words) {
            Read decoded = word.quoted ? null : encoded(word.value);
            boolean good = decoded != null && decoded.text != null;
            if (!text.isEmpty() && !(prior && good)) text.append(' ');
            text.append(good ? decoded.text : headerBytes(word.value).text);
            prior = good;
        }
        return text.toString();
    }

    private record Date(GbDateTime time, GbDuration offset) {}
    private static Date readDate(String raw, List<String> problems) {
        var m = DATE.matcher(raw);
        if (!m.matches()) { problems.add("the Date header is not an RFC 5322 date: " + show(raw)); return new Date(null, null); }
        int month = 0;
        for (Month x : Month.values()) if (x.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).equalsIgnoreCase(m.group(2))) month = x.getValue();
        if (month == 0) { problems.add("the Date header names no month: " + show(raw)); return new Date(null, null); }
        String zone = m.group(7);
        if (zone == null) { problems.add("the Date header has no zone, so it names no instant: " + show(raw)); return new Date(null, null); }
        if (!(zone.startsWith("-") || zone.startsWith("+"))) {
            if (!ZONES.containsKey(lower(zone))) { problems.add("the Date header's zone '" + zone + "' is not one RFC 5322 names"); return new Date(null, null); }
            zone = ZONES.get(lower(zone));
        }
        int year = Integer.parseInt(m.group(3));
        if (m.group(3).length() == 2) year += year < 50 ? 2000 : 1900;
        else if (m.group(3).length() == 3) year += 1900;
        int minutes = Integer.parseInt(zone.substring(1, 3)) * 60 + Integer.parseInt(zone.substring(3));
        if (zone.startsWith("-")) minutes = -minutes;
        try {
            ZoneOffset offset = ZoneOffset.of(zone);
            var civil = LocalDateTime.of(year, month, Integer.parseInt(m.group(1)), Integer.parseInt(m.group(4)),
                    Integer.parseInt(m.group(5)), m.group(6) == null ? 0 : Integer.parseInt(m.group(6)));
            return new Date(GbDateTime.utc(civil.toInstant(offset)), new GbDuration(0, 0, 0, 0, 0, minutes, 0));
        } catch (DateTimeException e) {
            problems.add("the Date header is not a date that exists: " + show(raw));
            return new Date(null, null);
        }
    }

    private static List<String> ids(String raw) {
        return raw == null ? List.of() : IDS.matcher(raw).results().map(r -> r.group()).toList();
    }

    private static void leaves(Entity e, List<Part> parts) {
        if (e.children == null) parts.add(e.part());
        else e.children.forEach(child -> leaves(child, parts));
    }

    private static Entity find(Entity e, String type) {
        if (e.disposition.equals("attachment")) return null;
        if (e.type.equals(type)) return e;
        if (e.children == null || e.children.isEmpty()) return null;
        if (e.type.equals("multipart/related")) {
            String id = e.params.get("start");
            Entity child = id == null ? e.children.get(0)
                    : e.children.stream().filter(c -> id.equals(c.contentId)).findFirst().orElse(e.children.get(0));
            return find(child, type);
        }
        for (Entity child : e.children) {
            Entity match = find(child, type);
            if (match != null) return match;
        }
        return null;
    }

    private static Message message(Entity e) {
        var problems = new ArrayList<>(e.problems);
        String sender = rawHeader(e.rawHeaders, "from");
        var from = sender == null ? List.<Address>of() : addresses(sender, "From", problems);
        var recipients = new LinkedHashMap<String, List<Address>>();
        for (String name : List.of("to", "cc", "reply-to")) {
            var found = new ArrayList<Address>();
            for (Header h : e.rawHeaders) if (h.name.equalsIgnoreCase(name)) found.addAll(addresses(trimHeader(h.value), h.name, problems));
            recipients.put(name, List.copyOf(found));
        }
        String subject = e.headers.stream().filter(h -> h.name.equalsIgnoreCase("subject")).map(Header::value).findFirst().orElse("");
        String rawDate = rawHeader(e.rawHeaders, "date");
        Date date = rawDate == null ? new Date(null, null) : readDate(rawDate, problems);
        Entity plain = find(e, "text/plain"), html = find(e, "text/html");
        String text = plain == null ? null : plain.text;
        if (text != null && plain.flowed()) text = unflow(text, "yes".equalsIgnoreCase(plain.params.get("delsp")));
        var parts = new ArrayList<Part>();
        leaves(e, parts);
        return new Message(e.headers, from.isEmpty() ? null : from.get(0), recipients.get("to"), recipients.get("cc"),
                recipients.get("reply-to"), subject, date.time, date.offset, rawHeader(e.rawHeaders, "message-id"),
                ids(rawHeader(e.rawHeaders, "in-reply-to")), ids(rawHeader(e.rawHeaders, "references")), e.type,
                List.copyOf(parts), text, plain == null ? null : plain.partPath(), html == null ? null : html.text,
                html == null ? null : html.partPath(), parts.stream().filter(p -> p.disposition.equals("attachment") || p.filename != null).toList(),
                List.copyOf(problems));
    }

    public static String unflow(String text) { return unflow(text, false); }
    public static String unflow(String text, boolean delsp) {
        var out = new ArrayList<String>();
        String current = null;
        int currentDepth = 0;
        for (String line : text.split("\n", -1)) {
            int depth = 0;
            while (depth < line.length() && line.charAt(depth) == '>') depth++;
            String body = line.substring(depth);
            if (body.startsWith(" ")) body = body.substring(1);
            boolean soft = body.endsWith(" ") && !body.equals("-- ");
            if (current != null && currentDepth != depth) {
                out.add(quote(currentDepth) + current);
                current = null;
            }
            if (soft && delsp) body = body.substring(0, body.length() - 1);
            if (current == null) { current = body; currentDepth = depth; }
            else current += body;
            if (!soft) { out.add(quote(currentDepth) + current); current = null; }
        }
        if (current != null) out.add(quote(currentDepth) + current);
        return String.join("\n", out);
    }
    private static String quote(int depth) { return depth == 0 ? "" : ">".repeat(depth) + " "; }

    public record OwnText(String text, String quoted, String by, Integer line, String uncertain) {}
    public static OwnText ownText(String text) {
        List<String> lines = List.of(text.replace("\r\n", "\n").split("\n", -1));
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i), t = GbConsole.trim(line);
            String by = line.startsWith(">") ? "quote" : t.equals("-----Original Message-----") ? "original message"
                    : t.matches("On .+ wrote:") ? "attribution" : "";
            if (by.isEmpty()) continue;
            long below = by.equals("original message") ? 0 : lines.subList(i + 1, lines.size()).stream()
                    .filter(s -> !s.startsWith(">") && !GbConsole.trim(s).isEmpty()).count();
            return new OwnText(trimEnd(lines.subList(0, i)), String.join("\n", lines.subList(i, lines.size())), by,
                    i + 1, below == 0 ? "" : below + " unquoted line(s) below the quotation");
        }
        return new OwnText(trimEnd(lines), "", "", null, "");
    }
    private static String trimEnd(List<String> lines) {
        int end = lines.size();
        while (end > 0 && GbConsole.trim(lines.get(end - 1)).isEmpty()) end--;
        return String.join("\n", lines.subList(0, end));
    }
}
