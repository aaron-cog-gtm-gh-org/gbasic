package org.gbasic.migration.stdlib;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDecimalMath;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbValues;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.runtime.MoneyCurrencies;

import static java.math.BigDecimal.ONE;
import static java.math.BigDecimal.ZERO;
import static org.gbasic.migration.runtime.GbNumber.Operator.ADD;
import static org.gbasic.migration.runtime.GbNumber.Operator.MULTIPLY;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class Fake {
    private static final MathContext MC = MathContext.DECIMAL128;
    private static final BigDecimal BITS = BigDecimal.valueOf(1L << 53);
    private static final Set<Integer> SEED_WARNING_SITES = ConcurrentHashMap.newKeySet();
    private static final MoneyCurrencies ISO = new MoneyCurrencies();
    private static final List<String> GIVEN = words("Ada Bea Cyrus Dara Emil Fern Goro Hana Ivo Juno Kai Lena Milo Nadia Oren Petra Quinn Rosa Sven Tara Uma Viktor Wren Yara");
    private static final List<String> FAMILY = words("Achebe Bianchi Castillo Dvorak Eriksen Farrow Gagne Halloran Iqbal Jansen Kowal Lindqvist Mbeki Novak Okafor Pereira Quist Rahman Suzuki Tremblay Ueda Vasquez Whitlock Zhao");
    private static final List<String> HEADS = words("Alder Basalt Cedar Dovetail Ember Fathom Granite Harbour Ivory Juniper Kestrel Lantern Meridian Nimbus Onyx Pinnacle Quarry Ridge Summit Thistle Umber Verdant Willow Zephyr");
    private static final List<String> TAILS = words("Analytics Bindery Consulting Dynamics Engineering Foundry Group Holdings Industries Logistics Manufacturing Partners Systems Trading Works");
    private static final List<String> STREETS = words("Alder Beacon Cobble Dunlin Elmspar Fenmore Gullwing Hazelrig Ivyholt Jessamy Kirkwall Larkmead Marlow Netherby Ockham Pinfold");
    private static final List<String> STREET_TYPES = words("Street Avenue Lane Road Way Terrace");
    private static final List<String> KINDS = words("round_dollar just_under weekend duplicate sequence_gap");
    private static final List<Place> PLACES = List.of(new Place("Ashford", "OR", "97"), new Place("Brookvale", "MI", "49"),
            new Place("Calderwood", "PA", "15"), new Place("Draycott", "TX", "78"), new Place("Eastmere", "NY", "12"),
            new Place("Foxhollow", "CO", "80"), new Place("Glenmara", "WA", "98"), new Place("Hartsend", "GA", "30"));

    private Fake() {}

    private static GbError error(int line, int column, String message) {
        return new GbError(message, 2000, "stdlib/fake.bas", line, column);
    }

    private record Place(String city, String region, String zip) {}

    public record Plant(List<Map<String, Object>> rows, List<Map<String, Object>> planted) {}

    private static List<String> words(String text) {
        return List.of(text.split(" "));
    }

    private static Map<String, Object> record(Object... fields) {
        return Collections.unmodifiableMap(GbValues.record(fields));
    }

    private static BigDecimal number(Object value, int line, int column) {
        if (value instanceof GbNumber n) return n.kind() == GbNumber.Kind.INEXACT ? new BigDecimal(n.toString()) : n.exactValue();
        if (value instanceof BigDecimal n) return n;
        if (value instanceof Integer n) return BigDecimal.valueOf(n);
        if (value instanceof Long n) return BigDecimal.valueOf(n);
        throw runtimeError(line, column, "expected a number");
    }

    private static GbError runtimeError(int line, int column, String message) {
        return new GbError(message, 1003, "stdlib/fake.bas", line, column);
    }

    private static void warnSeedOverflow(int column, String operation) {
        if (SEED_WARNING_SITES.add(column)) {
            GbPrint.print(System.err, "warning: this " + operation
                    + " of two exact integers does not fit a whole number the runtime can hold,"
                    + " so the answer is approximate from here on at stdlib/fake.bas:29:" + column + " [2112]");
        }
    }

    private static long randomBits(long seed, long index, long salt) {
        GbNumber base = GbNumber.integer(seed).calculate(MULTIPLY, GbNumber.integer(1_000_003),
                code -> warnSeedOverflow(19, "product"));
        GbNumber i = GbNumber.integer(index).calculate(MULTIPLY, GbNumber.integer(10_007),
                code -> warnSeedOverflow(33, "product"));
        GbNumber subtotal = base.calculate(ADD, i, code -> warnSeedOverflow(29, "sum"));
        GbNumber field = GbNumber.integer(salt).calculate(MULTIPLY, GbNumber.integer(79),
                code -> warnSeedOverflow(48, "product"));
        long bits = Double.doubleToRawLongBits(subtotal.calculate(ADD, field, code -> warnSeedOverflow(41, "sum"))
                .doubleValue());
        long z = bits + 2 * 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z ^= z >>> 31;
        // src/eval.c: the first xoshiro256** output reads only state[1].
        long first = Long.rotateLeft(z * 5, 7) * 9;
        return first >>> 11;
    }

    private static BigDecimal at(long seed, long index, long salt) {
        return BigDecimal.valueOf(randomBits(seed, index, salt)).divide(BITS);
    }

    private static int draw(long seed, long index, long salt, int lo, int hi) {
        return lo + at(seed, index, salt).multiply(BigDecimal.valueOf((long) hi - lo + 1))
                .setScale(0, RoundingMode.FLOOR).intValue();
    }

    private static <T> T pickAt(long seed, long index, long salt, List<T> items) {
        return items.get(draw(seed, index, salt, 0, items.size() - 1));
    }

    public static int between(long seed, long index, int lo, int hi) {
        return draw(seed, index, 1, lo, hi);
    }

    public static <T> T pick(long seed, long index, List<T> items) {
        if (items == null || items.isEmpty()) throw error(51, 13, "fake.pick expects a non-empty array");
        return pickAt(seed, index, 2, items);
    }

    public static <T> T weighted(long seed, long index, List<T> items, List<?> weights) {
        if (items.size() != weights.size()) throw error(59, 13, "fake.weighted expects one weight per item");
        BigDecimal total = weights.stream().map(w -> number(w, 63, 27)).reduce(ZERO, BigDecimal::add);
        if (total.signum() <= 0) throw error(66, 13, "fake.weighted needs at least one positive weight");
        BigDecimal point = at(seed, index, 3).multiply(total);
        BigDecimal running = ZERO;
        for (int i = 0; i < weights.size(); i++) {
            running = running.add(number(weights.get(i), 71, 31));
            if (point.compareTo(running) < 0) return items.get(i);
        }
        return items.get(items.size() - 1);
    }

    public static GbNumber lognormal(long seed, long index, Object median, Object sigma) {
        BigDecimal m = positiveMedian(median);
        double total = 0;
        for (int k = 0; k <= 11; k++) total += randomBits(seed, index, 400 + k) * 0x1.0p-53;
        return GbNumber.inexact(m.doubleValue() * Math.exp((total - 6) * number(sigma, 98, 49).doubleValue()));
    }

    private static BigDecimal positiveMedian(Object median) {
        BigDecimal m = number(median, 95, 19);
        if (m.signum() <= 0) throw error(96, 13, "fake.lognormal needs a positive median");
        return m;
    }

    private static BigDecimal exactLognormal(long seed, long index, Object median, Object sigma) {
        BigDecimal m = positiveMedian(median);
        BigDecimal normal = BigDecimal.valueOf(-6);
        for (int k = 0; k <= 11; k++) normal = normal.add(at(seed, index, 400 + k));
        return m.multiply(GbDecimalMath.exp(normal.multiply(number(sigma, 98, 49), MC)), MC);
    }

    private static String lower(String value) {
        return value.toLowerCase(Locale.ROOT);
    }

    public static Map<String, Object> person(long seed, long index) {
        String given = pickAt(seed, index, 11, GIVEN), family = pickAt(seed, index, 12, FAMILY);
        return record("given", given, "family", family, "name", given + " " + family,
                "email", lower(given) + "." + lower(family) + "@example.com");
    }

    public static Map<String, Object> company(long seed, long index) {
        String head = pickAt(seed, index, 21, HEADS);
        return record("name", head + " " + pickAt(seed, index, 22, TAILS), "domain", lower(head) + ".example.com");
    }

    public static Map<String, Object> address(long seed, long index) {
        Place place = pickAt(seed, index, 41, PLACES);
        String line = draw(seed, index, 42, 1, 9899) + " " + pickAt(seed, index, 43, STREETS)
                + " " + pickAt(seed, index, 44, STREET_TYPES);
        return record("line1", line, "city", place.city, "region", place.region,
                "postcode", place.zip + draw(seed, index, 45, 100, 999));
    }

    public static String phone(long seed, long index) {
        return "+1 555 01" + padded(draw(seed, index, 31, 0, 99), 2);
    }

    private static GbDateTime plus(GbDateTime date, int days) {
        return date.plus(new GbDuration(0, 0, 0, days, 0, 0, 0));
    }

    private static int weekday(GbDateTime date) {
        return date.value().getDayOfWeek().getValue();
    }

    public static GbDateTime dateBetween(long seed, long index, GbDateTime start, GbDateTime finish) {
        int span = Dates.daysBetween(start, finish);
        if (span < 0) throw error(214, 13, "fake.date_between: the window ends before it starts");
        return plus(start, draw(seed, index, 41, 0, span));
    }

    public static GbDateTime businessDate(long seed, long index, GbDateTime start, GbDateTime finish) {
        GbDateTime date = dateBetween(seed, index, start, finish);
        return weekday(date) >= 6 ? plus(date, 5 - weekday(date)) : date;
    }

    private static Money money(BigDecimal value, Money.Unit currency) {
        return Money.of(currency, value.setScale(2, RoundingMode.HALF_UP).toPlainString());
    }

    public static Money amount(long seed, long index, String code, Object median, Object sigma) {
        BigDecimal value = exactLognormal(seed, index, median, sigma);
        return money(value, ISO.unit(code));
    }

    private static String padded(Object number, int width) {
        String text = GbPrint.format(number);
        return "0".repeat(Math.max(0, width - text.length())) + text;
    }

    private static String distinct(Set<String> seen, String candidate) {
        if (seen.add(candidate)) return candidate;
        int at = candidate.indexOf('@');
        for (int k = 2; k < 100000; k++) {
            String next = at < 0 ? candidate + " " + k : candidate.substring(0, at) + k + candidate.substring(at);
            if (seen.add(next)) return next;
        }
        throw error(316, 9, "fake: could not find a distinct value for " + candidate);
    }

    public static List<Map<String, Object>> customers(long seed, int count) {
        List<Map<String, Object>> rows = new ArrayList<>();
        Set<String> names = new HashSet<>(), emails = new HashSet<>();
        for (int i = 0; i < count; i++) {
            var company = company(seed, i);
            var person = person(seed, i);
            String name = distinct(names, (String) company.get("name"));
            String email = distinct(emails, lower((String) person.get("given")) + "." + lower((String) person.get("family"))
                    + "@" + company.get("domain"));
            rows.add(record("id", "C" + padded(i, 4), "name", name, "contact", person.get("name"), "email", email,
                    "country", weighted(seed, i, List.of("US", "CA", "GB"), List.of(70, 20, 10))));
        }
        return List.copyOf(rows);
    }

    public static List<Map<String, Object>> invoices(long seed, List<? extends Map<String, ?>> customers, int count,
            GbDateTime start, GbDateTime finish, String code) {
        if (customers.isEmpty()) throw error(345, 13, "fake.invoices needs at least one customer");
        List<Map<String, Object>> rows = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Object customer = pickAt(seed, i, 51, customers).get("id");
            GbDateTime when = businessDate(seed, i, start, finish);
            int lineCount = draw(seed, i, 52, 1, 4);
            List<Map<String, Object>> lines = new ArrayList<>();
            Money total = new Money(amount(seed, i * 97L, code, 1, new BigDecimal("0.01")).currency(), 0);
            for (int k = 0; k < lineCount; k++) {
                Money each = amount(seed, i * 97L + k, code, 1800, new BigDecimal("1.1"));
                lines.add(record("description", "Item " + (k + 1), "amount", each));
                total = total.add(each);
            }
            rows.add(record("id", "INV" + padded(i, 4), "customer", customer, "on_date", when, "lines", List.copyOf(lines),
                    "total", total));
        }
        return List.copyOf(rows);
    }

    private static Object get(Map<String, ?> spec, String key, Object fallback) {
        Object value = spec.get(key);
        return value == null || value == UNKNOWN ? fallback : value;
    }

    public static List<Integer> sample(long seed, int count, int selected) {
        return sample(seed, count, selected, List.of());
    }

    private static List<Integer> sample(long seed, int count, int selected, List<?> avoid) {
        Set<String> taken = new HashSet<>();
        avoid.forEach(value -> taken.add(GbPrint.format(value)));
        List<Integer> found = new ArrayList<>();
        for (int j = 0; j < selected; j++) {
            int index = draw(seed, j, 61, 0, count - 1), tries = 0;
            while (taken.contains(Integer.toString(index)) && tries <= count) {
                index = Math.floorMod(index + 1, count);
                tries++;
            }
            if (!taken.add(Integer.toString(index))) {
                throw error(478, 17, "fake.plant: not enough unclaimed rows to plant " + selected + " anomalies");
            }
            found.add(index);
        }
        Collections.sort(found);
        return List.copyOf(found);
    }

    public static Plant plant(List<? extends Map<String, ?>> rows, Map<String, ?> spec) {
        if (rows == null || rows.isEmpty()) throw error(404, 13, "fake.plant expects a non-empty array of rows");
        if (spec == null) throw error(407, 13, "fake.plant expects a spec record");
        Object kindValue = get(spec, "anomaly", UNKNOWN);
        if (!KINDS.contains(kindValue)) throw error(415, 13, "fake.plant: unknown anomaly " + GbPrint.format(kindValue)
                + " (known: " + String.join(", ", KINDS) + ")");
        String kind = (String) kindValue;
        BigDecimal count;
        try {
            count = number(get(spec, "count", UNKNOWN), 418, 9);
        } catch (GbError failure) {
            throw error(419, 13, "fake.plant: count must be a positive number");
        }
        if (count.compareTo(ONE) < 0) throw error(419, 13, "fake.plant: count must be a positive number");
        if (count.compareTo(BigDecimal.valueOf(rows.size())) > 0) throw error(422, 13, "fake.plant: asked for "
                + GbPrint.format(count) + " anomalies in " + rows.size() + " rows");
        Object seed = get(spec, "at", UNKNOWN);
        if (seed == UNKNOWN) throw error(426, 13, "fake.plant needs `at:`, the seed that decides which rows are planted");
        long base = number(seed, 29, 19).longValue();
        String amount = (String) get(spec, "amount_field", "total");
        String when = (String) get(spec, "date_field", "on_date");
        String id = (String) get(spec, "id_field", "id");
        List<Integer> picked = sample(base, rows.size(), count.intValue(), (List<?>) get(spec, "avoid", List.of()));
        Object limit = get(spec, "threshold", UNKNOWN);
        if (kind.equals("just_under") && limit == UNKNOWN) {
            throw error(440, 17, "fake.plant: `just_under` needs `threshold:`, the limit the amounts must fall under");
        }

        List<Map<String, Object>> output = new ArrayList<>(), report = new ArrayList<>();
        for (var row : rows) output.add(Collections.unmodifiableMap(new LinkedHashMap<>(row)));
        if (kind.equals("sequence_gap")) {
            for (int i = picked.size() - 1; i >= 0; i--) {
                Map<String, Object> row = output.remove((int) picked.get(i));
                report.add(report(kind, get(row, id, UNKNOWN), UNKNOWN, row, UNKNOWN, UNKNOWN));
            }
            Collections.reverse(report);
        } else if (kind.equals("duplicate")) {
            List<String> next = nextIds(rows, id, picked.size());
            for (int j = 0; j < picked.size(); j++) {
                int index = picked.get(j);
                var row = new LinkedHashMap<>(output.get(index));
                Object source = need(row, id, "duplicate");
                row.put(id, next.get(j));
                Object oldDate = get(row, when, UNKNOWN);
                if (oldDate != UNKNOWN) row.put(when, plus((GbDateTime) oldDate, draw(base, index, 64, 1, 9)));
                output.add(Collections.unmodifiableMap(row));
                report.add(report(kind, next.get(j), output.size() - 1, UNKNOWN, UNKNOWN, source));
            }
        } else {
            boolean weekend = kind.equals("weekend");
            String field = weekend ? when : amount;
            for (int index : picked) {
                var row = new LinkedHashMap<>(output.get(index));
                Object was = need(row, field, weekend ? "move onto a weekend" : "change");
                Object now;
                if (weekend) {
                    GbDateTime date = (GbDateTime) was;
                    int delta = 6 + draw(base, index, 63, 0, 1) - weekday(date);
                    now = plus(date, delta <= 0 ? delta + 7 : delta);
                } else {
                    if (!(was instanceof Money original)) throw runtimeError(556, 20, "money.currency expects money");
                    BigDecimal value;
                    if (kind.equals("round_dollar")) {
                        BigDecimal step = nextStep(original.amount());
                        value = original.amount().divide(step, 0, RoundingMode.HALF_UP).multiply(step).max(step);
                    } else {
                        value = justUnder(base, index, limit instanceof Money m ? m.amount() : number(limit, 534, 21));
                    }
                    now = money(value, original.currency());
                }
                row.put(field, now);
                output.set(index, Collections.unmodifiableMap(row));
                report.add(report(kind, get(row, id, UNKNOWN), index, was, now, UNKNOWN));
            }
        }
        return new Plant(List.copyOf(output), List.copyOf(report));
    }

    private static Object need(Map<String, ?> row, String field, String action) {
        Object value = get(row, field, UNKNOWN);
        if (value == UNKNOWN) throw error(493, 13, "fake.plant: a row has no `" + field + "` field to " + action);
        return value;
    }

    private static Map<String, Object> report(String kind, Object id, Object index, Object was, Object now, Object source) {
        return record("anomaly", kind, "id", id, "index", index, "was", was, "now", now, "source", source);
    }

    private static BigDecimal nextStep(BigDecimal value) {
        if (value.compareTo(BigDecimal.valueOf(1000)) >= 0) return BigDecimal.valueOf(1000);
        if (value.compareTo(BigDecimal.valueOf(100)) >= 0) return BigDecimal.valueOf(100);
        return BigDecimal.TEN;
    }

    private static BigDecimal justUnder(long seed, int index, BigDecimal limit) {
        BigDecimal gap = limit.multiply(new BigDecimal("0.005").add(at(seed, index, 62).multiply(new BigDecimal("0.045"))));
        BigDecimal grain = nextStep(limit).movePointLeft(2).max(ONE);
        BigDecimal value = limit.subtract(gap).divide(grain, 0, RoundingMode.FLOOR).multiply(grain);
        if (value.compareTo(limit) >= 0) value = limit.subtract(grain);
        if (value.signum() <= 0) throw error(544, 13, "fake.plant: the threshold is too small to sit just under");
        return value;
    }

    private static List<String> nextIds(List<? extends Map<String, ?>> rows, String field, int count) {
        Object last = get(rows.get(rows.size() - 1), field, UNKNOWN);
        if (!(last instanceof String id)) throw error(632, 13, "fake.plant: `duplicate` needs a text `" + field + "` on every row");
        int cut = id.length();
        while (cut > 0 && id.charAt(cut - 1) >= '0' && id.charAt(cut - 1) <= '9') cut--;
        if (cut == id.length()) throw error(639, 13, "fake.plant: `duplicate` needs ids ending in digits to continue the sequence (got " + id + ")");
        String prefix = id.substring(0, cut);
        int width = id.length() - cut;
        BigDecimal top = ZERO;
        for (var row : rows) {
            Object value = get(row, field, UNKNOWN);
            if (value instanceof String text && text.startsWith(prefix) && text.length() > cut) {
                try {
                    top = top.max(new BigDecimal(text.substring(cut)));
                } catch (NumberFormatException ignored) {
                    throw runtimeError(647, 21, "number conversion failed: invalid numeric string");
                }
            }
        }
        List<String> ids = new ArrayList<>();
        for (int i = 1; i <= count; i++) ids.add(prefix + padded(top.add(BigDecimal.valueOf(i)), width));
        return ids;
    }

    public static List<Map<String, Object>> portfolio(long seed, int count, Map<String, ?> spec) {
        if (spec == null) throw error(716, 13, "fake.portfolio expects a spec record");
        for (String field : List.of("from", "to", "currency")) {
            if (get(spec, field, UNKNOWN) == UNKNOWN) throw error(720, 17, "fake.portfolio needs a " + field);
        }
        Object median = get(spec, "median", 25000), sigma = get(spec, "sigma", new BigDecimal("0.6"));
        BigDecimal low = number(get(spec, "rate_low", new BigDecimal("0.05")), 728, 22);
        BigDecimal high = number(get(spec, "rate_high", new BigDecimal("0.18")), 728, 22);
        List<?> terms = (List<?>) get(spec, "terms", List.of(12, 24, 36, 60));
        if (high.compareTo(low) < 0) throw error(729, 13, "fake.portfolio: rate_high is below rate_low");
        List<Map<String, Object>> rows = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            GbDateTime opened = businessDate(seed, i, (GbDateTime) spec.get("from"), (GbDateTime) spec.get("to"));
            BigDecimal raw = low.add(at(seed, i, 71).multiply(high.subtract(low)));
            BigDecimal factor = BigDecimal.valueOf(400);
            BigDecimal rate = raw.multiply(factor).setScale(0, RoundingMode.HALF_UP).divide(factor);
            rows.add(record("id", "LN" + padded(i, 4), "opened", opened,
                    "principal", amount(seed, i * 131L, (String) spec.get("currency"), median, sigma),
                    "rate", rate, "term", pickAt(seed, i, 72, terms)));
        }
        return List.copyOf(rows);
    }
}
