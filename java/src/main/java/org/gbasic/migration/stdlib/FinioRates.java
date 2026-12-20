package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbCalendar;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbDurations;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbTimeError;
import org.gbasic.migration.runtime.GbValues;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.runtime.MoneyExchange;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

import static org.gbasic.migration.runtime.GbDateTime.Precision.DAY;
import static org.gbasic.migration.runtime.GbDateTime.Precision.SECOND;
import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class FinioRates {
    private static final String SOURCE = "stdlib/finio_rates.bas";
    private static final String NYFED = "Federal Reserve Bank of New York";
    private static final String NYFED_URL = "https://markets.newyorkfed.org/api/rates/";
    private static final List<Map<String, Object>> SOURCES = List.of(
            publisher("nyfed_sofr", "SOFR -- Secured Overnight Financing Rate", NYFED,
                    NYFED_URL + "secured/sofr/last/{n}.json", true),
            publisher("nyfed_effr", "EFFR -- Effective Federal Funds Rate", NYFED,
                    NYFED_URL + "unsecured/effr/last/{n}.json", true),
            publisher("nyfed_obfr", "OBFR -- Overnight Bank Funding Rate", NYFED,
                    NYFED_URL + "unsecured/obfr/last/{n}.json", true),
            publisher("treasury_avg_interest", "Average interest rates on US Treasury securities", "US Treasury (FiscalData)",
                    "https://api.fiscaldata.treasury.gov/services/api/fiscal_service/v2/accounting/od/avg_interest_rates", false),
            record("id", "ecb_fx", "name", "ECB euro foreign exchange reference rates", "publisher", "European Central Bank",
                    "keyless", true, "kind", "fx", "url",
                    "https://data-api.ecb.europa.eu/service/data/EXR/D..EUR.SP00.A?startPeriod={from}&endPeriod={to}&format=csvdata",
                    "revisions", false));
    private static final List<String> IDS = SOURCES.stream().map(item -> (String) item.get("id")).toList();
    private static final GbDuration WEEK = GbDurations.literal("7 days");

    private FinioRates() {}

    private static Map<String, Object> publisher(String id, String name, String publisher, String url, boolean revisions) {
        return record("id", id, "name", name, "publisher", publisher, "keyless", true, "url", url, "revisions", revisions);
    }

    public static List<Map<String, Object>> sources() { return SOURCES; }
    public static List<String> sourceIds() { return IDS; }

    public static Map<String, Object> source(Object id) {
        knownCondition(id, 109, 9);
        for (var source : SOURCES) {
            if (equalsValue(source.get("id"), id, 109, 17)) return source;
        }
        throw user(113, 5, "finio_rates: unknown source '" + text(id) + "' (known: " + String.join(", ", IDS) + ")");
    }

    public static Map<String, Object> defaultOptions() {
        return record("limit", 30, "offline_dir", NOTHING, "timeout", 30, "from", NOTHING, "to", NOTHING);
    }

    public static Map<String, Object> defaultFxOptions() { return record("max_age", WEEK); }
    public static Map<String, Object> offline(Object directory) {
        return record("offline_dir", directory instanceof Path path ? path.toString() : directory);
    }

    private static Map<String, Object> options(Object options, boolean fx) {
        var result = new LinkedHashMap<>(fx ? defaultFxOptions() : defaultOptions());
        if (options == NOTHING) return result;
        if (!(options instanceof Map<?, ?> fields)) {
            if (fx) throw fault(314, 5, "keys: argument must be a record");
            throw user(133, 9, "finio_rates: options must be a record");
        }
        for (var entry : fields.entrySet()) {
            if (!result.containsKey(entry.getKey())) {
                throw user(fx ? 316 : 138, 13, "finio_rates: unknown " + (fx ? "fx " : "") + "option '"
                        + entry.getKey() + "' (known: " + String.join(", ", result.keySet()) + ")");
            }
            result.put((String) entry.getKey(), entry.getValue());
        }
        return result;
    }

    @FunctionalInterface
    public interface Transport {
        Response get(URI uri, Duration timeout) throws IOException, InterruptedException;
    }

    public record Response(int status, String body) {}

    public static Map<String, Object> fetch(Object id) { return fetch(id, NOTHING); }

    public static Map<String, Object> fetch(Object id, Object options) {
        return fetch(id, options, Clock.systemDefaultZone(), FinioRates::httpGet, System.err::println);
    }

    public static Map<String, Object> fetch(Object id, Object options, Clock clock, Transport transport,
                                             Consumer<String> warnings) {
        var o = options(options, false);
        var s = source(id);
        if (s.containsKey("kind")) return fetchFx(s, o, clock, transport, warnings);
        String url = text(s.get("url")).replace("{n}", text(o.get("limit")));
        String body = fetchText(url, o, text(id), "json", transport);
        if (body.startsWith("\uFEFF")) {
            warnings.accept("warning: try_decode: the text begins with a UTF-8 byte-order mark (EF BB BF, written by Windows tools "
                    + "before the first character); it was skipped at " + SOURCE + ":199:5 [2132]");
        }
        Object parsed;
        try {
            parsed = PersistJson.decode(body.getBytes(StandardCharsets.UTF_8), FinioRates::decimalToken);
        } catch (PersistJson.Malformed error) {
            String message = error.getMessage();
            return record("ok", false, "source", s.get("id"), "publisher", s.get("publisher"), "observations", List.of(),
                    "message", "the publisher's response was not JSON: " + message.substring(0, message.lastIndexOf(" (line ")));
        }
        var obs = text(id).startsWith("nyfed_") ? nyfed(parsed) : treasury(parsed);
        return record("ok", true, "source", s.get("id"), "publisher", s.get("publisher"), "fetched_at", now(clock),
                "observations", obs);
    }

    private static GbDateTime now(Clock clock) {
        return new GbDateTime(LocalDateTime.now(clock).withNano(0), SECOND, false);
    }

    private static String fetchText(String url, Map<String, Object> o, String id, String extension, Transport transport) {
        Object directory = o.get("offline_dir");
        if (directory != NOTHING) {
            String name = text(directory) + "/" + id + "." + extension;
            try {
                Path path = Path.of(name);
                if (!Files.exists(path)) {
                    throw user(158, 13, "finio_rates: no recorded response for " + id + " (expected " + name + ")");
                }
                return Files.readString(path);
            } catch (InvalidPathException e) {
                throw user(158, 13, "finio_rates: no recorded response for " + id + " (expected " + name + ")");
            } catch (IOException e) {
                throw error(1004, 162, 9, "could not read file: " + name + " (" + e.getMessage() + ")");
            }
        }
        Duration timeout = timeout(o.get("timeout"));
        Response response;
        try {
            response = transport.get(URI.create(url), timeout);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw error(3001, 164, 5, "webclient request failed: interrupted");
        } catch (IOException e) {
            if (e instanceof BodyTooLarge) throw error(3001, 164, 5, "webclient response exceeds the 32 MiB limit");
            String message = e.getMessage();
            throw error(3001, 164, 5, "webclient request failed: " + (message == null ? e.getClass().getSimpleName() : message));
        } catch (IllegalArgumentException e) {
            throw error(3001, 164, 5, "webclient URL is malformed");
        }
        if (response.status() != 200) throw user(166, 9, "finio_rates: " + url + " answered " + response.status());
        return response.body();
    }

    private static Duration timeout(Object value) {
        String label = "webclient: the request's timeout";
        BigDecimal seconds = decimal(value);
        if (value instanceof GbDuration duration) {
            if (GbDurations.months(duration) != 0) {
                throw error(3001, 164, 5, label + " cannot be a month, which has no fixed length; give it in days or less");
            }
            seconds = BigDecimal.valueOf(GbDurations.seconds(duration));
        }
        if (seconds == null) throw error(3001, 164, 5, label + " is a number of seconds or a duration (30 seconds)");
        BigDecimal millis = seconds.movePointRight(3).setScale(0, RoundingMode.DOWN);
        if (seconds.signum() <= 0 || millis.compareTo(BigDecimal.valueOf(Long.MAX_VALUE)) > 0) {
            throw error(3001, 164, 5, label + " must be more than 0");
        }
        return Duration.ofMillis(Math.max(1, millis.longValueExact()));
    }

    private static final class BodyTooLarge extends IOException {}

    private static Response httpGet(URI uri, Duration timeout) throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(uri).timeout(timeout).GET().build();
        var client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(timeout).build();
        var response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
        try (var input = response.body()) {
            int limit = 32 * 1024 * 1024;
            byte[] bytes = input.readNBytes(limit + 1);
            if (bytes.length > limit) throw new BodyTooLarge();
            return new Response(response.statusCode(), new String(bytes, StandardCharsets.UTF_8));
        }
    }

    private static List<Map<String, Object>> nyfed(Object doc) {
        if (!has(doc, "refRates", 227, 12)) return List.of();
        var out = new ArrayList<Map<String, Object>>();
        int index = 0;
        for (Object item : array(field(doc, "refRates", 231, 22), 231, 5)) {
            Object revised = has(item, "revisionIndicator", 233, 12)
                    ? !trim(text(field(item, "revisionIndicator", 234, 38))).isEmpty() : UNKNOWN;
            Object percent = has(item, "percentRate", 242, 12) ? field(item, "percentRate", 242, 54) : NOTHING;
            Object value = percent == NOTHING ? UNKNOWN : percent;
            Object rate = value instanceof JsonDecimal number ? number.display() : percent == NOTHING ? UNKNOWN : text(value);
            if (value instanceof JsonDecimal number) value = decimalValue(number);
            out.add(record("date", text(field(item, "effectiveDate", 246, 37)), "rate", rate, "value", value,
                    "revised", revised, "location", Finio.location("json", record("json_pointer", "/refRates/" + index++))));
        }
        return List.copyOf(out);
    }

    private static List<Map<String, Object>> treasury(Object doc) {
        if (!has(doc, "data", 265, 12)) return List.of();
        var out = new ArrayList<Map<String, Object>>();
        int index = 0;
        for (Object item : array(field(doc, "data", 269, 22), 269, 5)) {
            Object rate = UNKNOWN, value = UNKNOWN;
            if (has(item, "avg_interest_rate_amt", 272, 12)) {
                String raw = trim(text(field(item, "avg_interest_rate_amt", 273, 33)));
                if (!raw.isEmpty()) {
                    rate = raw;
                    value = parseNumber(raw, 275, 17);
                }
            }
            out.add(record("date", text(field(item, "record_date", 280, 37)), "rate", rate, "value", value, "revised", UNKNOWN,
                    "security", text(field(item, "security_desc", 287, 41)),
                    "location", Finio.location("json", record("json_pointer", "/data/" + index++))));
        }
        return List.copyOf(out);
    }

    private static Map<String, Object> fetchFx(Map<String, Object> source, Map<String, Object> o, Clock clock,
                                                Transport transport, Consumer<String> warning) {
        GbDateTime last = o.get("to") == NOTHING ? GbCalendar.lens(now(clock), DAY) : date(o.get("to"), 329, 9);
        GbDateTime first;
        if (o.get("from") == NOTHING) {
            var limit = decimal(o.get("limit"));
            if (limit == null) throw fault(333, 22, "duration arithmetic requires a number");
            BigDecimal seconds = limit.multiply(BigDecimal.valueOf(86400));
            BigDecimal integral = seconds.setScale(0, RoundingMode.HALF_UP);
            if (seconds.subtract(integral).abs().compareTo(seconds.abs().max(BigDecimal.ONE).scaleByPowerOfTen(-9)) > 0) {
                BigDecimal shown = seconds.round(new MathContext(10, RoundingMode.HALF_EVEN)).stripTrailingZeros();
                throw fault(333, 22, "that duration would be " + shown.toPlainString()
                        + " seconds, and a duration holds whole seconds; round the seconds first, such as (1 second) * round(n)");
            }
            first = GbCalendar.minus(last, GbDurations.fromTotals(0, integral.longValue()));
        } else {
            first = date(o.get("from"), 335, 9);
        }
        String url = text(source.get("url")).replace("{from}", text(first)).replace("{to}", text(last));
        String body = fetchText(url, o, text(source.get("id")), "csv", transport);
        var csv = new RateCsv(body, warning);
        var observations = new ArrayList<Map<String, Object>>();
        var excluded = new LinkedHashSet<Object>();
        for (CsvRow row; (row = csv.next()) != null;) {
            var fields = row.fields();
            if (!fields.containsKey("OBS_VALUE") || !fields.containsKey("CURRENCY")) {
                return record("ok", false, "source", source.get("id"), "publisher", source.get("publisher"), "kind", "fx",
                        "observations", List.of(), "excluded", List.of(),
                        "message", "the publisher's response has no CURRENCY and OBS_VALUE columns");
            }
            Object quote = fields.get("CURRENCY");
            if ("Indicative rate".equals(field(fields, "OBS_COM", 357, 14))) {
                excluded.add(quote);
                continue;
            }
            String rate = trim(fields.get("OBS_VALUE"));
            if (rate.isEmpty()) continue;
            observations.add(record("date", field(fields, "TIME_PERIOD", 367, 30), "rate", rate,
                    "value", parseNumber(rate, 369, 30), "base", field(fields, "CURRENCY_DENOM", 370, 30), "quote", quote,
                    "derived", false, "revised", UNKNOWN, "location",
                    Finio.location("delimited", record("row", row.line(), "column", "OBS_VALUE"))));
        }
        return record("ok", true, "source", source.get("id"), "publisher", source.get("publisher"), "kind", "fx", "base", "EUR",
                "from", first, "to", last, "fetched_at", now(clock), "observations", List.copyOf(observations),
                "excluded", List.copyOf(excluded));
    }

    private record CsvRow(Map<String, String> fields, int line) {}

    private static final class RateCsv {
        private final String body;
        private final List<String> names;
        private final int unnamed;
        private int at;
        private int line = 1;
        private int number;

        RateCsv(String body, Consumer<String> warnings) {
            this.body = body;
            if (body.startsWith("\ufeff")) at = 1;
            RawRow header = read();
            if (header == null) {
                names = List.of();
                unnamed = 0;
                return;
            }
            if (header.afterQuote()) throw csv("the header on line " + header.line() + " has text after a closing quote");
            var cells = header.cells();
            int count = cells.size();
            while (count > 0 && trimName(cells.get(count - 1)).isEmpty()) count--;
            unnamed = cells.size() - count;
            var headerNames = new ArrayList<String>();
            boolean trimmed = false;
            for (int i = 0; i < count; i++) {
                String name = trimName(cells.get(i));
                trimmed |= !name.equals(cells.get(i));
                if (name.isEmpty()) {
                    throw csv("column " + (i + 1) + " of the header on line " + header.line()
                            + " has no name; give names: and header: false to name the columns yourself");
                }
                int previous = headerNames.indexOf(name);
                if (previous >= 0) {
                    throw csv("columns " + (previous + 1) + " and " + (i + 1) + " of the header on line " + header.line()
                            + " are both named '" + name.substring(0, Math.min(80, name.length())) + "'");
                }
                headerNames.add(name);
            }
            names = List.copyOf(headerNames);
            if (trimmed || unnamed > 0) {
                String adjustment = trimmed ? "had spaces around names, which were trimmed" : "";
                if (unnamed > 0) {
                    adjustment += (trimmed ? "; and it " : "") + "ends with " + unnamed + " unnamed column"
                            + (unnamed == 1 ? "" : "s") + " (a delimiter ending the line); "
                            + (unnamed == 1 ? "it is" : "they are") + " dropped, and a record with something there is refused";
                }
                warnings.accept("warning: csv.parse: the header on line " + header.line() + " " + adjustment
                        + " at " + SOURCE + ":351:5 [2133]");
            }
        }

        CsvRow next() {
            RawRow row = read();
            if (row == null) return null;
            String label = "line " + row.line() + " (record " + ++number + ")";
            if (row.afterQuote()) throw csv(label + " has text after a closing quote");
            var cells = row.cells();
            int count = names.size();
            if (count != 0 && cells.size() != count) {
                if (unnamed == 0 || cells.size() != count + unnamed) {
                    throw csv(label + " has " + cells.size() + " field" + (cells.size() == 1 ? "" : "s")
                            + " where the header has " + count);
                }
                for (int i = count; i < cells.size(); i++) {
                    String extra = cells.get(i);
                    if (!extra.isEmpty()) {
                        throw csv(label + " has '" + extra.substring(0, Math.min(40, extra.length())) + "' in column "
                                + (i + 1) + ", which the header does not name");
                    }
                }
            }
            var fields = new LinkedHashMap<String, String>();
            for (int i = 0; i < count; i++) fields.put(names.get(i), cells.get(i));
            return new CsvRow(fields, row.line());
        }

        private RawRow read() {
            while (at < body.length() && newline(body.charAt(at))) lineBreak();
            if (at == body.length()) return null;
            int row = line;
            var cells = new ArrayList<String>();
            boolean afterQuote = false;
            while (true) {
                var field = new StringBuilder();
                if (at < body.length() && body.charAt(at) == '"') {
                    int start = line;
                    at++;
                    while (true) {
                        if (at == body.length()) throw csv("the quote opened on line " + start + " is never closed");
                        char ch = body.charAt(at++);
                        if (ch == '"') {
                            if (at == body.length() || body.charAt(at) != '"') break;
                            at++;
                        }
                        if (ch == '\n' || ch == '\r' && (at == body.length() || body.charAt(at) != '\n')) line++;
                        field.append(ch);
                    }
                    afterQuote |= at < body.length() && !delimiter(body.charAt(at));
                }
                while (at < body.length() && !delimiter(body.charAt(at))) field.append(body.charAt(at++));
                cells.add(field.toString());
                if (at == body.length()) break;
                if (body.charAt(at) == ',') {
                    at++;
                    continue;
                }
                lineBreak();
                break;
            }
            return new RawRow(cells, row, afterQuote);
        }

        private void lineBreak() {
            if (body.charAt(at++) == '\r' && at < body.length() && body.charAt(at) == '\n') at++;
            line++;
        }

        private static String trimName(String name) { return name.replaceAll("^[ \\t]+|[ \\t]+$", ""); }
        private static boolean delimiter(char ch) { return ch == ',' || newline(ch); }
        private static boolean newline(char ch) { return ch == '\n' || ch == '\r'; }
        private static GbError csv(String reason) { return error(5101, 351, 5, "csv.parse: " + reason); }

        private record RawRow(List<String> cells, int line, boolean afterQuote) {}
    }

    private static Object published(Map<String, ?> series, Object quote, Object day) {
        for (Object ob : observations(series, 385)) {
            if (equalsValue(field(ob, "quote", 386, 15), quote, 386, 21)
                    && equalsValue(field(ob, "date", 386, 36), day, 386, 40)) return ob;
        }
        return UNKNOWN;
    }

    private static Object onDay(Map<String, ?> series, Object from, Object to, Object day) {
        if (equalsValue(from, to, 408, 17)) {
            return record("from", from, "to", to, "date", day, "rate", "1", "value", 1, "derived", false, "via", List.of());
        }
        Object base = field(series, "base", 412, 26);
        if (equalsValue(from, base, 412, 17)) {
            Object ob = published(series, to, day);
            if (ob == UNKNOWN) return UNKNOWN;
            return record("from", from, "to", to, "date", day, "rate", field(ob, "rate", 417, 59),
                    "value", field(ob, "value", 417, 75), "derived", false, "via", List.of(ob));
        }
        if (equalsValue(to, base, 420, 15)) {
            Object ob = published(series, from, day);
            if (ob == UNKNOWN) return UNKNOWN;
            String rate = derived(BigDecimal.ONE, field(ob, "value", 425, 35), 425, 31);
            return record("from", from, "to", to, "date", day, "rate", rate, "value", parseNumber(rate, 426, 73),
                    "derived", true, "how", "the inverse of " + text(base) + "/" + text(from), "via", List.of(ob));
        }
        Object a = published(series, from, day), b = published(series, to, day);
        if (a == UNKNOWN || b == UNKNOWN) return UNKNOWN;
        String rate = derived(field(b, "value", 435, 27), field(a, "value", 435, 37), 435, 33);
        return record("from", from, "to", to, "date", day, "rate", rate, "value", parseNumber(rate, 436, 69),
                "derived", true, "how", "a cross through " + text(base) + ": " + text(to) + " per " + text(base)
                        + " over " + text(from) + " per " + text(base), "via", List.of(a, b));
    }

    private static String derived(Object numerator, Object denominator, int line, int column) {
        BigDecimal a = decimal(numerator), b = decimal(denominator);
        if (a == null || b == null) {
            if (numerator == UNKNOWN || denominator == UNKNOWN) throw fault(398, 16, "log10: argument must be a number");
            throw fault(line, column, "arithmetic operator '/' expected number but got " + kind(a == null ? numerator : denominator));
        }
        if (b.signum() == 0) throw fault(line, column, "division by zero");
        if (a.signum() == 0 || a.signum() != b.signum()) throw fault(398, 16, "log10 of a non-positive number");
        int exponent = (a.precision() - a.scale()) - (b.precision() - b.scale());
        if (a.abs().compareTo(b.abs().scaleByPowerOfTen(exponent)) < 0) exponent--;
        int places = Math.max(0, 9 - exponent);
        BigDecimal rounded = a.divide(b, places, RoundingMode.HALF_UP).stripTrailingZeros();
        int magnitude = magnitude(rounded);
        return magnitude < -4 ? scientificText(rounded, magnitude) : rounded.toPlainString();
    }

    private static List<Object> dates(Map<String, ?> series) {
        var days = new ArrayList<Object>();
        for (Object ob : observations(series, 445)) {
            Object day = field(ob, "date", 446, 32);
            if (!days.contains(day)) days.add(day);
        }
        days.sort((a, b) -> {
            if (a == b) return 0;
            if (a == UNKNOWN || a == NOTHING) return 1;
            if (b == UNKNOWN || b == NOTHING) return -1;
            return order(a, b, 450, 12, 12);
        });
        return days;
    }

    public static Object fxOn(Map<String, ?> series, Object from, Object to, Object day) {
        return fxOn(series, from, to, day, NOTHING);
    }

    public static Object fxOn(Map<String, ?> series, Object from, Object to, Object day, Object options) {
        var o = options(options, true);
        GbDateTime want = date(day, 469, 5);
        Object best = UNKNOWN;
        for (Object published : dates(series)) {
            if (order(published, want.toString(), 472, 16, 9) <= 0) {
                Object candidate = onDay(series, from, to, published);
                if (candidate != UNKNOWN) best = candidate;
            }
        }
        if (best == UNKNOWN) return UNKNOWN;
        GbDateTime date = date(field(best, "date", 482, 27), 482, 5);
        GbDuration age;
        try {
            age = GbCalendar.between(want, date);
        } catch (GbTimeError e) {
            throw fault(483, 16, e.getMessage());
        }
        if (order(age, o.get("max_age"), 484, 12, 5) > 0) return UNKNOWN;
        var out = new LinkedHashMap<>(fields(best, 487, 5));
        out.put("on", want);
        out.put("age", age);
        return Collections.unmodifiableMap(out);
    }

    public static Map<String, Object> loadFx(Map<String, ?> series, List<? extends Map<String, ?>> pairs,
                                             MoneyExchange exchange) {
        int loaded = 0;
        var done = new ArrayList<Map<String, Object>>();
        var skipped = new ArrayList<Map<String, Object>>();
        for (var pair : pairs) {
            int count = 0;
            Object derived = false, how = "";
            String why = "";
            for (Object day : dates(series)) {
                Object from = field(pair, "from", 515, 41), to = field(pair, "to", 515, 49);
                Object rate = onDay(series, from, to, day);
                if (rate == UNKNOWN) continue;
                why = register(exchange, from, to, field(rate, "rate", 519, 50), day);
                if (!why.isEmpty()) break;
                count++;
                derived = field(rate, "derived", 524, 24);
                if (truth(derived)) how = field(rate, "how", 526, 25);
            }
            Object from = field(pair, "from", 530, 39), to = field(pair, "to", 530, 51);
            if (!why.isEmpty()) {
                skipped.add(record("from", from, "to", to, "why", why));
            } else if (count == 0) {
                skipped.add(record("from", from, "to", to, "why", "the series carries no publication with both currencies"));
            } else {
                loaded += count;
                done.add(record("from", from, "to", to, "derived", derived, "how", how, "dates", count));
            }
        }
        return record("loaded", loaded, "pairs", List.copyOf(done), "skipped", List.copyOf(skipped));
    }

    private static String register(MoneyExchange exchange, Object from, Object to, Object rate, Object day) {
        try {
            GbDateTime when = date(day, 546, 5);
            if (!(from instanceof String a) || !(to instanceof String b)) {
                return "money.rate expects currency codes as strings";
            }
            if (!knownCurrency(a)) return "no such currency in money.rate (first argument)";
            if (!knownCurrency(b)) return "no such currency in money.rate (second argument)";
            if (!(rate instanceof String text)) return "money.rate expects the rate as decimal text";
            exchange.rate(a, b, text, when);
            return "";
        } catch (GbError | IllegalArgumentException failure) {
            return failure.getMessage();
        }
    }

    private static boolean knownCurrency(String code) {
        // finio_rates.bas:498–500: BGN left the native ISO table when Bulgaria adopted EUR.
        if (code.equals("BGN")) return false;
        try {
            Money.Unit.iso(code);
            return true;
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    public static Object onDate(Map<String, ?> series, Object day) {
        String wanted = text(day);
        Object best = UNKNOWN;
        for (Object ob : observations(series, 568)) {
            Object current = field(ob, "date", 569, 15);
            if (order(current, wanted, 569, 20, 9) <= 0
                    && (best == UNKNOWN || order(current, field(best, "date", 573, 35), 573, 28, 17) > 0)) best = ob;
        }
        return best;
    }

    public static Object latest(Map<String, ?> series) {
        Object best = UNKNOWN;
        for (Object ob : observations(series, 584)) {
            if (best == UNKNOWN || order(field(ob, "date", 585, 35), field(best, "date", 585, 47), 585, 40, 9) > 0) {
                best = ob;
            }
        }
        return best;
    }

    public static List<Object> revisions(Map<String, ?> series) {
        var out = new ArrayList<>();
        for (Object ob : observations(series, 596)) {
            Object revised = field(ob, "revised", 597, 29);
            if (revised != UNKNOWN && truth(revised)) out.add(ob);
        }
        return List.copyOf(out);
    }

    private record JsonDecimal(BigDecimal value, String display) {}

    private static JsonDecimal decimalToken(String token) {
        String lower = token.toLowerCase(Locale.ROOT);
        BigDecimal value;
        if (lower.matches("[+-]?0x.*")) {
            String unsigned = lower.replaceFirst("^[+-]?0x", "");
            int p = unsigned.indexOf('p');
            int exponent = p < 0 ? 0 : Integer.parseInt(unsigned.substring(p + 1));
            String mantissa = p < 0 ? unsigned : unsigned.substring(0, p);
            int dot = mantissa.indexOf('.');
            if (dot >= 0) exponent = Math.subtractExact(exponent, Math.multiplyExact(4, mantissa.length() - dot - 1));
            if (exponent < -4096 || exponent > 4096) throw new NumberFormatException("exponent");
            BigInteger bits = new BigInteger(mantissa.replace(".", ""), 16);
            value = exponent >= 0 ? new BigDecimal(bits.shiftLeft(exponent))
                    : new BigDecimal(bits.multiply(BigInteger.valueOf(5).pow(-exponent)), -exponent);
            if (lower.startsWith("-")) value = value.negate();
        } else {
            value = new BigDecimal(token);
        }
        BigDecimal normalized = value.stripTrailingZeros();
        int exponent = magnitude(normalized);
        if (value.signum() != 0 && (exponent < -308 || exponent > 308
                || value.abs().compareTo(new BigDecimal("2.2250738585072014e-308")) < 0
                || value.abs().compareTo(new BigDecimal("1.7976931348623157e308")) > 0)) {
            throw new NumberFormatException("outside native numeric range");
        }
        String display = normalized.toPlainString();
        boolean scientific = lower.contains("e") || lower.contains("p") || lower.contains("x");
        if (value.signum() == 0 && token.startsWith("-")) {
            display = "-0";
        } else if (scientific && (exponent < -4 || (exponent >= normalized.precision()
                && normalized.abs().compareTo(new BigDecimal("9007199254740992")) >= 0))) {
            display = scientificText(normalized, exponent);
        }
        return new JsonDecimal(normalized, display);
    }

    private static Object parseNumber(String value, int line, int column) {
        try {
            return decimalValue(decimalToken(trim(value)));
        } catch (NumberFormatException | ArithmeticException e) {
            throw fault(line, column, "number conversion failed: invalid numeric string");
        }
    }

    private static Object decimalValue(JsonDecimal number) {
        return number.display().equals(number.value().toPlainString())
                ? number.value() : new GbPrint.ExactDecimal(number.value(), number.display());
    }

    private static int magnitude(BigDecimal value) {
        return value.precision() - value.scale() - 1;
    }

    private static String scientificText(BigDecimal value, int exponent) {
        return value.movePointLeft(exponent).toPlainString() + String.format(Locale.ROOT, "e%+03d", exponent);
    }

    private static BigDecimal decimal(Object value) {
        if (value instanceof BigDecimal decimal) return decimal;
        if (value instanceof GbPrint.ExactDecimal decimal) return decimal.value();
        if (value instanceof JsonDecimal number) return number.value();
        if (value instanceof Integer number) return BigDecimal.valueOf(number.longValue());
        if (value instanceof Long number) return BigDecimal.valueOf(number);
        if (value instanceof GbNumber number && number.kind() != GbNumber.Kind.INEXACT) return number.exactValue();
        return null;
    }

    private static boolean truth(Object value) {
        if (value == NOTHING) return false;
        if (value instanceof Boolean b) return b;
        if (value instanceof String s) return !s.isEmpty() && s.charAt(0) != 0;
        if (value instanceof List<?> l) return !l.isEmpty();
        if (value instanceof Map<?, ?> m) return !m.isEmpty();
        if (value instanceof Money m) return m.units() != 0;
        if (value instanceof GbDuration d) return !d.isZero();
        BigDecimal number = decimal(value);
        return number == null || number.signum() != 0;
    }

    private static GbDateTime date(Object value, int line, int column) {
        if (value instanceof GbDateTime date) return date;
        if (!(value instanceof String text)) {
            throw fault(line, column, "date modifier expects an ISO-like date string");
        }
        try {
            return GbCalendar.parseDate(text);
        } catch (GbTimeError e) {
            throw fault(line, column, e.getMessage());
        }
    }

    private static boolean equalsValue(Object a, Object b, int line, int column) {
        knownCondition(a, line, 9);
        knownCondition(b, line, 9);
        if ((a instanceof GbDateTime) != (b instanceof GbDateTime)) {
            throw fault(line, column, "date/time comparison requires date/time values");
        }
        if ((a instanceof Money) != (b instanceof Money)) throw fault(line, column, "money comparison requires money values");
        return Objects.equals(a, b);
    }

    private static int order(Object a, Object b, int line, int column, int condition) {
        knownCondition(a, line, condition);
        knownCondition(b, line, condition);
        if (a instanceof String x && b instanceof String y) {
            return Arrays.compareUnsigned(x.getBytes(StandardCharsets.UTF_8), y.getBytes(StandardCharsets.UTF_8));
        }
        if (a instanceof GbDuration x && b instanceof GbDuration y) {
            if (GbDurations.months(x) != 0 || GbDurations.months(y) != 0) {
                throw fault(line, column, "a month has no fixed length; compare exact durations or use dates.between");
            }
            return Long.compare(GbDurations.seconds(x), GbDurations.seconds(y));
        }
        if (a instanceof GbDateTime x && b instanceof GbDateTime y) return GbCalendar.compare(x, y);
        if (a instanceof GbDateTime || b instanceof GbDateTime) throw fault(line, column, "date/time comparison requires date/time values");
        if (a instanceof GbDuration || b instanceof GbDuration) throw fault(line, column, "duration comparison requires duration values");
        if (a instanceof Money || b instanceof Money) {
            if (a instanceof Money x && b instanceof Money y) {
                try {
                    return x.compareTo(y);
                } catch (IllegalArgumentException e) {
                    throw fault(line, column, e.getMessage());
                }
            }
            throw fault(line, column, "money comparison requires money values");
        }
        if (a instanceof List<?> || b instanceof List<?>) throw fault(line, column, "arrays support only = and !=");
        if (a instanceof Map<?, ?> || b instanceof Map<?, ?>) throw fault(line, column, "records support only = and !=");
        if (a == NOTHING || b == NOTHING) throw fault(line, column, "unknown and nothing support only = and !=");
        if (a instanceof String || b instanceof String) {
            throw fault(line, column, "a string and a " + kind(a instanceof String ? b : a)
                    + " have no order; = and != answer, the ordering operators do not");
        }
        BigDecimal x = a instanceof Boolean bool ? BigDecimal.valueOf(bool ? 1 : 0) : decimal(a);
        BigDecimal y = b instanceof Boolean bool ? BigDecimal.valueOf(bool ? 1 : 0) : decimal(b);
        if (x != null && y != null) return x.compareTo(y);
        throw fault(line, column, "values have no order");
    }

    private static void knownCondition(Object value, int line, int col) {
        if (value == UNKNOWN) throw fault(line, col, "unknown cannot be used as a condition");
    }

    private static boolean has(Object record, String key, int line, int column) {
        if (!(record instanceof Map<?, ?> map)) throw fault(line, column, "has: first argument must be a record");
        return map.containsKey(key);
    }

    private static List<?> observations(Map<String, ?> series, int line) {
        return array(field(series, "observations", line, 27), line, 5);
    }

    private static List<?> array(Object value, int line, int col) {
        if (value instanceof List<?> list) return list;
        throw fault(line, col, "for in expects an array, a file, an sql block or a csv source");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> fields(Object value, int line, int column) {
        if (value instanceof Map<?, ?> map) return (Map<String, Object>) map;
        throw fault(line, column, "field access expects a record");
    }

    private static Object field(Object value, String key, int line, int column) {
        var record = fields(value, line, column);
        if (!record.containsKey(key)) throw fault(line, column, "unknown record field: " + key);
        return record.get(key);
    }

    private static String kind(Object value) { return value instanceof String ? "string" : Frame.type(value); }
    private static String trim(String text) { return text.replaceAll("^[ \\t\\n\\r\\f\\x0b]+|[ \\t\\n\\r\\f\\x0b]+$", ""); }
    private static String text(Object value) {
        return value instanceof JsonDecimal decimal ? decimal.display() : GbPrint.format(value);
    }

    private static Map<String, Object> record(Object... fields) {
        return Collections.unmodifiableMap(GbValues.record(fields));
    }

    private static GbError user(int line, int col, String message) { return error(2000, line, col, message); }
    private static GbError fault(int line, int col, String message) { return error(1003, line, col, message); }
    private static GbError error(int code, int line, int col, String message) {
        return new GbError(message, code, SOURCE, line, col);
    }
}
