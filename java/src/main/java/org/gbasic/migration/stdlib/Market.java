package org.gbasic.migration.stdlib;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

/** Daily price frames from Stooq CSV or Tiingo JSON (stdlib/market.bas). */
public final class Market {
    private static final List<String> COLUMNS = List.of("date", "open", "high", "low", "close", "volume");

    private Market() {}

    public record Handle(String provider, boolean adjusted, String key, double timeout,
                         Path offlineDir, Transport transport) {
        @Override
        public String toString() {
            return "Market.Handle[" + provider + "]";
        }
    }

    public record Request(String url, String symbol) {
        @Override
        public String toString() {
            return "Market.Request[" + symbol + "]";
        }
    }

    public record Response(int status, String body) {}

    public record Result(boolean ok, Object frame, boolean adjusted, String message) {}

    @FunctionalInterface
    public interface Transport {
        Response fetch(Handle handle, Request request) throws IOException, InterruptedException;
    }

    public static Handle stooq() {
        return new Handle("stooq", false, "", 30, null, null);
    }

    public static Handle tiingo(String key) {
        return new Handle("tiingo", true, key, 30, null, null);
    }

    public static Handle offline(Handle m, Path dir) {
        return new Handle(m.provider, m.adjusted, m.key, m.timeout, dir, m.transport);
    }

    public static Handle withTransport(Handle m, Transport transport) {
        return new Handle(m.provider, m.adjusted, m.key, m.timeout, m.offlineDir, transport);
    }

    public static Handle withTimeout(Handle m, double seconds) {
        return new Handle(m.provider, m.adjusted, m.key, seconds, m.offlineDir, m.transport);
    }

    public static Result daily(Handle m, Object symbol, LocalDate from, LocalDate to)
            throws IOException, InterruptedException {
        if (!(symbol instanceof String name) || name.trim().isEmpty()) {
            return fail("market.daily needs a non-empty symbol");
        }
        if (from.isAfter(to)) {
            return fail("market.daily: from_date is after to_date");
        }
        Request request = new Request(url(m, name, from, to), name.trim().toUpperCase(Locale.ROOT));
        Response response = fetch(m, request);
        String provider = "market: " + m.provider;
        switch (response.status) {
            case 404: return fail("market: no data for symbol '" + name + "' from " + m.provider);
            case 401, 403: return fail(provider + " refused the request (HTTP " + response.status
                    + ") -- check the API key");
            case 429: return fail(provider + " rate-limited this request (HTTP 429) -- wait, or use a provider with an API key");
            case 200: break;
            default: return fail(provider + " returned status " + response.status);
        }
        String body = response.body;
        String head = lower(body.substring(0, body.offsetByCodePoints(0,
                Math.min(400, body.codePointCount(0, body.length())))).trim());
        if (head.startsWith("<!doctype") || head.startsWith("<html")) {
            String page = lower(body);
            String hint = page.contains("javascript") || page.contains("verify your browser")
                    ? " (an anti-bot challenge that needs a real browser -- this provider is not usable from an HTTP client; use one with an API key)"
                    : " (it may require an API key)";
            return fail(provider + " returned a web page rather than data" + hint);
        }

        List<Map<String, Object>> rows;
        if (m.provider.equals("tiingo")) {
            rows = jsonRows(body);
        } else {
            try {
                rows = csvRows(body);
            } catch (IllegalArgumentException e) {
                return fail(provider + " sent CSV that does not read: " + e.getMessage());
            }
        }
        if (rows.isEmpty()) {
            return fail(provider + " returned no rows for '" + name + "'");
        }
        List<List<Object>> dated = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            if (!row.containsKey("date")) {
                continue;
            }
            String stamp = GbPrint.format(row.get("date")).trim();
            int time = stamp.indexOf('T');
            LocalDate date = LocalDate.parse(time < 0 ? stamp : stamp.substring(0, time));
            List<Object> cells = new ArrayList<>();
            cells.add(GbDateTime.date(date, GbDateTime.Precision.DAY));
            for (String column : COLUMNS.subList(1, COLUMNS.size())) {
                String adjusted = "adj" + column;
                cells.add(number(m.adjusted && row.containsKey(adjusted)
                        ? row.get(adjusted) : row.get(column)));
            }
            dated.add(cells);
        }
        if (dated.isEmpty()) {
            return fail(provider + " rows carried no date column");
        }
        dated.sort(Comparator.comparing(row -> ((GbDateTime) row.get(0)).value()));
        Map<String, List<Object>> frame = new LinkedHashMap<>();
        for (int i = 0; i < COLUMNS.size(); i++) {
            int column = i;
            frame.put(COLUMNS.get(i), dated.stream().map(row -> row.get(column)).toList());
        }
        return new Result(true, Collections.unmodifiableMap(frame), m.adjusted, "");
    }

    public static Object closes(Handle m, Object symbol, LocalDate from, LocalDate to)
            throws IOException, InterruptedException {
        Result result = daily(m, symbol, from, to);
        return result.ok ? ((Map<?, ?>) result.frame).get("close") : UNKNOWN;
    }

    private static Result fail(String message) {
        return new Result(false, UNKNOWN, false, message);
    }

    private static String lower(String value) {
        return value.toLowerCase(Locale.ROOT);
    }

    private static String url(Handle m, String symbol, LocalDate from, LocalDate to) {
        String s = lower(symbol);
        return switch (m.provider) {
            case "stooq" -> "https://stooq.com/q/d/l/?s=" + (s.contains(".") ? s : s + ".us")
                    + "&d1=" + from.toString().replace("-", "") + "&d2=" + to.toString().replace("-", "") + "&i=d";
            case "tiingo" -> "https://api.tiingo.com/tiingo/daily/" + s + "/prices?startDate=" + from
                    + "&endDate=" + to + "&token=" + m.key;
            default -> throw new IllegalArgumentException("market: unknown provider '" + m.provider + "'");
        };
    }

    private static Response fetch(Handle m, Request request) throws IOException, InterruptedException {
        if (m.transport != null) {
            return m.transport.fetch(m, request);
        }
        if (m.offlineDir != null) {
            String ext = m.provider.equals("tiingo") ? "json" : "csv";
            Path root = m.offlineDir.toAbsolutePath().normalize();
            Path file = root.resolve(m.provider + "_" + request.symbol + "." + ext).normalize();
            if (!file.startsWith(root)) {
                return new Response(404, "");
            }
            try {
                return new Response(200, String.join("\n", Files.readAllLines(file, StandardCharsets.UTF_8)));
            } catch (NoSuchFileException e) {
                return new Response(404, "");
            }
        }
        try {
            if (!Double.isFinite(m.timeout) || m.timeout <= 0) {
                throw new IllegalArgumentException("invalid timeout");
            }
            HttpRequest http = HttpRequest.newBuilder(URI.create(request.url))
                    .timeout(Duration.ofMillis((long) Math.ceil(m.timeout * 1000))).GET().build();
            HttpResponse<String> result = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build().send(http,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return new Response(result.statusCode(), result.body());
        } catch (IOException | IllegalArgumentException e) {
            throw new IOException("market: " + m.provider + " request failed");
        }
    }

    private static Object number(Object value) {
        if (value instanceof GbNumber) {
            return value;
        }
        if (value instanceof String text) {
            String t = text.trim();
            if (!t.isEmpty() && !t.equals("null") && !t.equals("N/A")) {
                return GbNumber.parse(t);
            }
        }
        return UNKNOWN;
    }

    private static List<Map<String, Object>> csvRows(String body) {
        List<Map<String, Object>> rows = new ArrayList<>();
        List<String> header = null;
        int at = body.startsWith("\ufeff") ? 1 : 0;
        int line = 1;
        int record = 0;
        while (at < body.length()) {
            while (at < body.length() && "\r\n".indexOf(body.charAt(at)) >= 0) {
                if (body.charAt(at++) == '\r' && at < body.length() && body.charAt(at) == '\n') {
                    at++;
                }
                line++;
            }
            if (at == body.length()) {
                break;
            }
            int recordLine = line;
            record++;
            List<String> cells = new ArrayList<>();
            while (true) {
                StringBuilder field = new StringBuilder();
                if (at < body.length() && body.charAt(at) == '"') {
                    int opened = line;
                    at++;
                    boolean closed = false;
                    while (at < body.length()) {
                        char c = body.charAt(at++);
                        if (c == '"') {
                            if (at == body.length() || body.charAt(at) != '"') {
                                closed = true;
                                break;
                            }
                            at++;
                        }
                        if (c == '\n' || (c == '\r' && (at == body.length() || body.charAt(at) != '\n'))) {
                            line++;
                        }
                        field.append(c);
                    }
                    if (!closed) {
                        throw new IllegalArgumentException("csv.parse: the quote opened on line " + opened + " is never closed");
                    }
                    if (at < body.length() && ",\r\n".indexOf(body.charAt(at)) < 0) {
                        throw new IllegalArgumentException("csv.parse: line " + recordLine + " (record "
                                + record + ") has text after a closing quote");
                    }
                } else {
                    while (at < body.length() && ",\r\n".indexOf(body.charAt(at)) < 0) {
                        field.append(body.charAt(at++));
                    }
                }
                cells.add(field.toString().trim());
                if (at == body.length()) {
                    break;
                }
                char delimiter = body.charAt(at++);
                if (delimiter == ',') {
                    continue;
                }
                if (delimiter == '\r' && at < body.length() && body.charAt(at) == '\n') {
                    at++;
                }
                line++;
                break;
            }
            if (header == null) {
                header = cells.stream().map(Market::lower).toList();
            } else {
                if (cells.size() != header.size()) {
                    throw new IllegalArgumentException("line " + recordLine + " has " + cells.size()
                            + " fields where the header has " + header.size());
                }
                Map<String, Object> row = new LinkedHashMap<>();
                for (int i = 0; i < cells.size(); i++) {
                    row.put(header.get(i), cells.get(i));
                }
                rows.add(row);
            }
        }
        return rows;
    }

    private static List<Map<String, Object>> jsonRows(String body) {
        List<Map<String, Object>> rows = new ArrayList<>();
        try {
            Json parser = new Json(body);
            Object value = parser.read(0);
            parser.space();
            if (parser.at != body.length() || !(value instanceof List<?> list)) {
                return List.of();
            }
            for (Object item : list) {
                if (item instanceof Map<?, ?> map) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    map.forEach((k, v) -> row.put(lower((String) k), v));
                    rows.add(row);
                }
            }
        } catch (IllegalArgumentException e) {
            return List.of();
        }
        return rows;
    }

    private static final class Json {
        private static final Pattern NUMBER = Pattern.compile("-?(?:0|[1-9][0-9]*)(?:\\.[0-9]+)?(?:[eE][+-]?[0-9]+)?");
        private final String text;
        private int at;

        Json(String text) {
            this.text = text;
        }

        void space() {
            while (at < text.length() && " \r\n\t".indexOf(text.charAt(at)) >= 0) {
                at++;
            }
        }

        boolean take(char c) {
            space();
            if (at < text.length() && text.charAt(at) == c) {
                at++;
                return true;
            }
            return false;
        }

        void require(char c) {
            if (!take(c)) {
                throw new IllegalArgumentException("invalid JSON");
            }
        }

        Object read(int depth) {
            if (depth > 256) {
                throw new IllegalArgumentException("JSON nesting limit");
            }
            if (take('{')) {
                Map<String, Object> map = new LinkedHashMap<>();
                if (!take('}')) {
                    do {
                        require('"');
                        String key = string();
                        require(':');
                        map.put(key, read(depth + 1));
                    } while (take(','));
                    require('}');
                }
                return map;
            }
            if (take('[')) {
                List<Object> list = new ArrayList<>();
                if (!take(']')) {
                    do {
                        list.add(read(depth + 1));
                    } while (take(','));
                    require(']');
                }
                return list;
            }
            if (take('"')) {
                return string();
            }
            for (String literal : List.of("true", "false", "null")) {
                if (text.startsWith(literal, at)) {
                    at += literal.length();
                    return literal.equals("null") ? GbPrint.Missing.NOTHING : Boolean.valueOf(literal);
                }
            }
            Matcher match = NUMBER.matcher(text).region(at, text.length());
            if (match.lookingAt()) {
                at = match.end();
                return GbNumber.parse(match.group());
            }
            throw new IllegalArgumentException("invalid JSON");
        }

        String string() {
            StringBuilder result = new StringBuilder();
            while (at < text.length()) {
                char c = text.charAt(at++);
                if (c == '"') {
                    return result.toString();
                }
                if (c < 32) {
                    break;
                }
                if (c == '\\') {
                    if (at == text.length()) {
                        break;
                    }
                    c = text.charAt(at++);
                    switch (c) {
                        case '"', '\\', '/': break;
                        case 'b': c = '\b'; break;
                        case 'f': c = '\f'; break;
                        case 'n': c = '\n'; break;
                        case 'r': c = '\r'; break;
                        case 't': c = '\t'; break;
                        case 'u':
                            if (at + 4 > text.length()) {
                                throw new IllegalArgumentException("incomplete JSON escape");
                            }
                            c = (char) Integer.parseInt(text.substring(at, at + 4), 16);
                            at += 4;
                            break;
                        default: throw new IllegalArgumentException("invalid JSON escape");
                    }
                }
                result.append(c);
            }
            throw new IllegalArgumentException("invalid JSON string");
        }
    }
}
