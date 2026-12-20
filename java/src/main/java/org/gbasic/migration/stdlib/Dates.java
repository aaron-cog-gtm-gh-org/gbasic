package org.gbasic.migration.stdlib;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;

import static org.gbasic.migration.runtime.GbDateTime.Precision.DAY;
import static org.gbasic.migration.runtime.GbDateTime.Precision.MONTH;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class Dates {
    private static final List<String> CALENDAR_FIELDS = List.of("weekend", "holidays", "observe", "hours");
    private static final List<String> SELECTOR_FIELDS = List.of("weekday", "day", "month", "kind", "except",
            "nth", "within", "after", "on_or_after", "before", "on_or_before", "roll", "at", "every", "when");
    private static final List<String> PERIOD_UNITS = List.of("week", "month", "quarter", "year");
    private static final String NO_WORKING_DAY = "dates: no business day within 10 years; is the calendar empty?";
    private static final String HOURS_LIMIT = "dates: business-hours arithmetic exceeded 10000 working days";
    private static final int BUSINESS_DAY_GUARD = 3700;
    private static final int SERIES_LIMIT = 10000;
    private static final BigDecimal MINUTES_PER_HOUR = BigDecimal.valueOf(60);
    private static final BigDecimal SECONDS_PER_HOUR = BigDecimal.valueOf(3600);
    private static final BigDecimal DURATION_TOLERANCE = new BigDecimal("1e-9");
    private static final MathContext DURATION_DIAGNOSTIC_PRECISION = new MathContext(10, RoundingMode.HALF_EVEN);

    private Dates() {}

    public static Object dayname(GbDateTime date) {
        if (date.timeOnly() || date.precision().compareTo(DAY) < 0) {
            return UNKNOWN;
        }
        return date.value().getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
    }

    public static int daysBetween(Object a, Object b) {
        return day(b).subtract(day(a)).days();
    }

    public static GbDateTime endOfMonth(Object date) {
        return monthEdge(date, 1);
    }

    public static GbDateTime startOfMonth(Object date) {
        return monthEdge(date, -1);
    }

    public static GbDateTime nextMonday(Object date) { return adjacentWeekday(date, "Monday", 1); }
    public static GbDateTime nextTuesday(Object date) { return adjacentWeekday(date, "Tuesday", 1); }
    public static GbDateTime nextWednesday(Object date) { return adjacentWeekday(date, "Wednesday", 1); }
    public static GbDateTime nextThursday(Object date) { return adjacentWeekday(date, "Thursday", 1); }
    public static GbDateTime nextFriday(Object date) { return adjacentWeekday(date, "Friday", 1); }
    public static GbDateTime nextSaturday(Object date) { return adjacentWeekday(date, "Saturday", 1); }
    public static GbDateTime nextSunday(Object date) { return adjacentWeekday(date, "Sunday", 1); }

    public static GbDateTime previousMonday(Object date) { return adjacentWeekday(date, "Monday", -1); }
    public static GbDateTime previousTuesday(Object date) { return adjacentWeekday(date, "Tuesday", -1); }
    public static GbDateTime previousWednesday(Object date) { return adjacentWeekday(date, "Wednesday", -1); }
    public static GbDateTime previousThursday(Object date) { return adjacentWeekday(date, "Thursday", -1); }
    public static GbDateTime previousFriday(Object date) { return adjacentWeekday(date, "Friday", -1); }
    public static GbDateTime previousSaturday(Object date) { return adjacentWeekday(date, "Saturday", -1); }
    public static GbDateTime previousSunday(Object date) { return adjacentWeekday(date, "Sunday", -1); }

    private static GbDateTime monthEdge(Object date, int direction) {
        GbDateTime current = day(date);
        GbDateTime month = current.truncate(MONTH);
        while (true) {
            GbDateTime candidate = shiftDays(current, direction);
            if (candidate.truncate(MONTH).compareTo(month) != 0) {
                return current;
            }
            current = candidate;
        }
    }

    private static GbDateTime adjacentWeekday(Object date, String target, int direction) {
        GbDateTime current = day(date);
        do {
            current = shiftDays(current, direction);
        } while (!target.equals(dayname(current)));
        return current;
    }

    public static Map<String, Object> calendar(Object input) {
        Map<?, ?> spec = checkFields(input, "dates.calendar", CALENDAR_FIELDS);
        List<String> weekend = new ArrayList<>();
        if (spec.containsKey("weekend")) {
            for (Object value : array(field(spec, "weekend"))) {
                weekend.add(lower(value));
            }
        } else {
            weekend.addAll(List.of("saturday", "sunday"));
        }
        List<GbDateTime> holidays = new ArrayList<>();
        if (spec.containsKey("holidays")) {
            for (Object value : array(field(spec, "holidays"))) {
                holidays.add(day(value));
            }
        }
        if (spec.containsKey("observe")) {
            Object observe = field(spec, "observe");
            if (!"nearest".equals(observe) && !"forward".equals(observe)) {
                throw error("dates: observe must be nearest or forward");
            }
            holidays = observe(holidays, weekend, "nearest".equals(observe));
        }
        return calendarRecord(weekend, holidays,
                spec.containsKey("hours") ? field(record(field(spec, "hours")), "open") : UNKNOWN,
                spec.containsKey("hours") ? field(record(field(spec, "hours")), "close") : UNKNOWN,
                spec.containsKey("hours"));
    }

    private static List<GbDateTime> observe(List<GbDateTime> holidays, List<String> weekend, boolean nearest) {
        List<GbDateTime> observed = new ArrayList<>(holidays);
        for (GbDateTime holiday : holidays) {
            if (weekend.contains(lower(dayname(holiday)))) {
                for (int distance = 1; distance <= 30; distance++) {
                    GbDateTime forward = shiftDays(holiday, distance);
                    if (!weekend.contains(lower(dayname(forward))) && !observed.contains(forward)) {
                        observed.add(forward);
                        break;
                    }
                    if (nearest) {
                        GbDateTime backward = shiftDays(holiday, -distance);
                        if (!weekend.contains(lower(dayname(backward))) && !observed.contains(backward)) {
                            observed.add(backward);
                            break;
                        }
                    }
                }
            }
        }
        return observed;
    }

    public static boolean isBusinessDay(Object date, Map<?, ?> calendar) {
        GbDateTime d = day(date);
        return !array(field(calendar, "weekend")).contains(lower(dayname(d)))
                && !array(field(calendar, "holidays")).contains(d);
    }

    private static GbDateTime stepBusiness(Object date, Map<?, ?> calendar, int direction) {
        GbDateTime d = day(date);
        for (int guard = 0; guard < BUSINESS_DAY_GUARD; guard++) {
            d = shiftDays(d, direction);
            if (isBusinessDay(d, calendar)) {
                return d;
            }
        }
        throw error(NO_WORKING_DAY);
    }

    public static GbDateTime nextBusinessDay(Object date, Map<?, ?> calendar) {
        return stepBusiness(date, calendar, 1);
    }

    public static GbDateTime previousBusinessDay(Object date, Map<?, ?> calendar) {
        return stepBusiness(date, calendar, -1);
    }

    public static GbDateTime addBusinessDays(Object date, double count, Map<?, ?> calendar) {
        GbDateTime d = day(date);
        while (count > 0) {
            d = nextBusinessDay(d, calendar);
            count--;
        }
        while (count < 0) {
            d = previousBusinessDay(d, calendar);
            count++;
        }
        return d;
    }

    public static int businessDaysBetween(Object a, Object b, Map<?, ?> calendar) {
        GbDateTime start = day(a);
        GbDateTime end = day(b);
        if (end.compareTo(start) < 0) {
            return -businessDaysBetween(b, a, calendar);
        }
        int total = 0;
        for (GbDateTime d = start; d.compareTo(end) < 0; ) {
            d = shiftDays(d, 1);
            if (isBusinessDay(d, calendar)) {
                total++;
            }
        }
        return total;
    }

    public static Map<String, Object> merge(List<?> calendars) {
        List<String> weekend = new ArrayList<>();
        List<Object> holidays = new ArrayList<>();
        Object open = UNKNOWN;
        Object close = UNKNOWN;
        for (Object item : calendars) {
            Map<?, ?> calendar = record(item);
            for (Object entry : array(field(calendar, "weekend"))) {
                String weekday = lower(entry);
                if (!weekend.contains(weekday)) {
                    weekend.add(weekday);
                }
            }
            for (Object holiday : array(field(calendar, "holidays"))) {
                if (!holidays.contains(holiday)) {
                    holidays.add(holiday);
                }
            }
            if (calendar.containsKey("hours")) {
                Map<?, ?> hours = record(field(calendar, "hours"));
                Object candidateOpen = field(hours, "open");
                Object candidateClose = field(hours, "close");
                if (open == UNKNOWN) {
                    open = candidateOpen;
                    close = candidateClose;
                } else {
                    if (timeMinutes(candidateOpen).compareTo(timeMinutes(open)) > 0) {
                        open = candidateOpen;
                    }
                    if (timeMinutes(candidateClose).compareTo(timeMinutes(close)) < 0) {
                        close = candidateClose;
                    }
                }
            }
        }
        return calendarRecord(weekend, holidays, open, close, open != UNKNOWN);
    }

    private static Map<String, Object> calendarRecord(List<?> weekend, List<?> holidays,
            Object open, Object close, boolean hasHours) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("weekend", List.copyOf(weekend));
        result.put("holidays", List.copyOf(holidays));
        if (hasHours) {
            Map<String, Object> hours = new LinkedHashMap<>();
            hours.put("open", open);
            hours.put("close", close);
            result.put("hours", Collections.unmodifiableMap(hours));
        }
        return Collections.unmodifiableMap(result);
    }

    private static BigDecimal timeMinutes(Object time) {
        String[] parts = splitTime(time);
        return part(parts, 0).multiply(MINUTES_PER_HOUR).add(part(parts, 1));
    }

    public static GbNumber between(Object a, Object b, String unit) {
        GbDateTime start = day(a, 389);
        GbDateTime end = day(b, 390);
        if ("days".equals(unit)) {
            return GbNumber.inexact(end.subtract(start).totalSeconds() / 86400.0);
        }
        if ("months".equals(unit) || "years".equals(unit)) {
            if (end.compareTo(start) < 0) {
                return GbNumber.integer(-(long) between(b, a, unit).doubleValue());
            }
            int k = (end.value().getYear() * 12 + end.value().getMonthValue())
                    - (start.value().getYear() * 12 + start.value().getMonthValue());
            if (start.plus(months(k)).compareTo(end) > 0) {
                k--;
            }
            return GbNumber.integer("years".equals(unit) ? k / 12 : k);
        }
        throw error("dates.between: unit must be days, months, or years");
    }

    private static GbDateTime makeDay(int year, int month, Object date) {
        return GbDateTime.parseCivil(year + "-" + pad2(month) + "-" + pad2(date));
    }

    private static String pad2(Object value) {
        return (numeric(value) < 10 ? "0" : "") + GbPrint.format(value);
    }

    private record Scope(GbDateTime first, GbDateTime last) {}

    private static Scope scope(GbDateTime date, Object within) {
        int year = date.value().getYear();
        int month = date.value().getMonthValue();
        if ("month".equals(within)) {
            GbDateTime first = makeDay(year, month, 1);
            return new Scope(first, shiftDays(first.plus(months(1)), -1));
        }
        if ("quarter".equals(within)) {
            GbDateTime first = makeDay(year, (month - 1) / 3 * 3 + 1, 1);
            return new Scope(first, shiftDays(first.plus(months(3)), -1));
        }
        if ("year".equals(within)) {
            return new Scope(makeDay(year, 1, 1), makeDay(year, 12, 31));
        }
        if ("week".equals(within)) {
            GbDateTime d = day(date);
            GbDateTime first = shiftDays(d, 1 - d.value().getDayOfWeek().getValue());
            return new Scope(first, shiftDays(first, 6));
        }
        throw error("dates: within must be week, month, quarter, or year");
    }

    private static GbDuration timeOfDay(Object t, boolean located) {
        if (t instanceof GbDuration duration) {
            return duration;
        }
        String[] parts;
        try {
            parts = splitTime(t);
        } catch (IllegalArgumentException e) {
            throw clockError(e.getMessage(), 465, 9, located);
        }
        BigDecimal seconds = clockPart(parts, 0, 466, 33, located).multiply(SECONDS_PER_HOUR)
                .add(clockPart(parts, 1, 466, 59, located).multiply(MINUTES_PER_HOUR));
        if (parts.length > 2) {
            seconds = seconds.add(clockPart(parts, 2, 468, 25, located));
        }
        BigDecimal whole = seconds.setScale(0, RoundingMode.HALF_UP);
        BigDecimal tolerance = seconds.abs().max(BigDecimal.ONE).multiply(DURATION_TOLERANCE);
        if (seconds.subtract(whole).abs().compareTo(tolerance) > 0
                || whole.compareTo(BigDecimal.valueOf(Long.MIN_VALUE)) < 0
                || whole.compareTo(BigDecimal.valueOf(Long.MAX_VALUE)) > 0) {
            throw clockError("that duration would be " + durationDiagnosticSeconds(seconds)
                    + " seconds, and a duration holds whole seconds; round the seconds first, such as (1 second) * round(n)",
                    470, 9, located);
        }
        return GbDuration.exactSeconds(whole.longValueExact());
    }

    private static String durationDiagnosticSeconds(BigDecimal seconds) {
        BigDecimal rounded = seconds.round(DURATION_DIAGNOSTIC_PRECISION).stripTrailingZeros();
        int exponent = rounded.precision() - rounded.scale() - 1;
        return exponent < -4 || exponent >= DURATION_DIAGNOSTIC_PRECISION.getPrecision()
                ? rounded.movePointLeft(exponent).toPlainString() + String.format(Locale.ROOT, "e%+03d", exponent)
                : rounded.toPlainString();
    }

    private static BigDecimal clockPart(String[] parts, int index, int line, int column, boolean located) {
        try {
            return part(parts, index);
        } catch (IllegalArgumentException e) {
            throw clockError(e.getMessage(), line, index >= parts.length ? 54 : column, located);
        }
    }

    private static RuntimeException clockError(String message, int line, int column, boolean located) {
        return located ? new GbError(message, 1003, "stdlib/dates.bas", line, column) : error(message);
    }

    public static GbDateTime at(Object date, Object time) {
        return day(date).plus(timeOfDay(time, false));
    }

    static GbDateTime atLocated(GbDateTime date, Object time) {
        return day(date).plus(timeOfDay(time, true));
    }

    private static double nth(Object value) {
        return value instanceof String ? -1 : numeric(value);
    }

    private static boolean weekdayMatches(GbDateTime date, Object weekdays) {
        String name = lower(dayname(date));
        if (weekdays instanceof List<?> list) {
            for (Object value : list) {
                if (lower(value).equals(name)) {
                    return true;
                }
            }
            return false;
        }
        return lower(weekdays).equals(name);
    }

    private static Map<?, ?> checkSpec(Object input, String who) {
        Map<?, ?> spec = checkFields(input, who, SELECTOR_FIELDS);
        if (spec.containsKey("when")) {
            checkSpec(field(spec, "when"), who + " (when:)");
        }
        return spec;
    }

    private static Map<?, ?> checkFields(Object input, String who, List<String> known) {
        if (!(input instanceof Map<?, ?> map)) {
            throw error(who + ": spec must be a record");
        }
        for (Object key : map.keySet()) {
            if (!known.contains(key)) {
                throw error(who + ": unknown spec field '" + key + "' -- the vocabulary is "
                        + String.join(", ", known));
            }
        }
        return map;
    }

    private static boolean excepted(GbDateTime date, Map<?, ?> spec) {
        if (spec.containsKey("except")) {
            for (Object value : array(field(spec, "except"))) {
                if (day(value).compareTo(date) == 0) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean candidate(GbDateTime date, Map<?, ?> spec, Map<?, ?> calendar) {
        if (spec.containsKey("weekday") && !weekdayMatches(date, field(spec, "weekday"))) {
            return false;
        }
        if (spec.containsKey("day") && !isNumber(field(spec, "day"), date.value().getDayOfMonth())) {
            return false;
        }
        if (spec.containsKey("month")) {
            Object month = field(spec, "month");
            int current = date.value().getMonthValue();
            if (month instanceof List<?> list) {
                if (list.stream().noneMatch(value -> isNumber(value, current))) {
                    return false;
                }
            } else if (!isNumber(month, current)) {
                return false;
            }
        }
        if ("business".equals(field(spec, "kind")) && !isBusinessDay(date, calendar)) {
            return false;
        }
        return !excepted(date, spec);
    }

    private static GbDateTime bound(Object value, GbDateTime ref) {
        if (value instanceof Map<?, ?> record) {
            return makeDay(ref.value().getYear(), ref.value().getMonthValue(), field(record, "day"));
        }
        return day(value);
    }

    private static GbDateTime roll(GbDateTime date, Map<?, ?> spec, Map<?, ?> calendar) {
        if (!spec.containsKey("roll") || isBusinessDay(date, calendar)) {
            return date;
        }
        Object direction = field(spec, "roll");
        if ("forward".equals(direction)) {
            return nextBusinessDay(date, calendar);
        }
        if ("backward".equals(direction)) {
            return previousBusinessDay(date, calendar);
        }
        if ("modified".equals(direction)) {
            GbDateTime forward = nextBusinessDay(date, calendar);
            return forward.value().getMonthValue() == date.value().getMonthValue()
                    ? forward : previousBusinessDay(date, calendar);
        }
        throw error("dates: roll must be forward, backward, or modified");
    }

    private static GbDateTime finish(GbDateTime date, Map<?, ?> spec, Map<?, ?> calendar) {
        GbDateTime rolled = roll(date, spec, calendar);
        return spec.containsKey("at") ? at(rolled, field(spec, "at")) : rolled;
    }

    public static boolean matches(Object input, Object selector, Map<?, ?> calendar) {
        Map<?, ?> spec = checkSpec(selector, "dates.matches");
        GbDateTime date = day(input);
        if (!candidate(date, spec, calendar)
                || (spec.containsKey("after") && date.compareTo(bound(field(spec, "after"), date)) <= 0)
                || (spec.containsKey("on_or_after") && date.compareTo(bound(field(spec, "on_or_after"), date)) < 0)
                || (spec.containsKey("before") && date.compareTo(bound(field(spec, "before"), date)) >= 0)
                || (spec.containsKey("on_or_before") && date.compareTo(bound(field(spec, "on_or_before"), date)) > 0)) {
            return false;
        }
        if (!spec.containsKey("nth")) {
            return true;
        }
        Scope scope = scope(date, fieldOr(spec, "within", "month"));
        int total = 0;
        int position = 0;
        for (GbDateTime current = scope.first(); current.compareTo(scope.last()) <= 0; current = shiftDays(current, 1)) {
            if (candidate(current, spec, calendar)) {
                total++;
                if (current.compareTo(date) == 0) {
                    position = total;
                }
            }
        }
        double n = nth(field(spec, "nth"));
        return position == (n > 0 ? n : total + 1 + n);
    }

    public static Object select(Object selector, Object input, Map<?, ?> calendar) {
        Map<?, ?> spec = checkSpec(selector, "dates.select");
        GbDateTime anchor = day(input);
        double n = spec.containsKey("nth") ? nth(field(spec, "nth")) : 1;
        int direction = 0;
        GbDateTime bound = anchor;
        boolean inclusive = false;
        if (spec.containsKey("after")) {
            direction = 1;
            bound = bound(field(spec, "after"), anchor);
        }
        if (spec.containsKey("on_or_after")) {
            direction = 1;
            inclusive = true;
            bound = bound(field(spec, "on_or_after"), anchor);
        }
        if (spec.containsKey("before")) {
            // stdlib/dates.bas:712-715 changes direction without resetting inclusivity.
            direction = -1;
            bound = bound(field(spec, "before"), anchor);
        }
        if (spec.containsKey("on_or_before")) {
            direction = -1;
            inclusive = true;
            bound = bound(field(spec, "on_or_before"), anchor);
        }
        if (direction == 0 && !spec.containsKey("nth") && !spec.containsKey("within")) {
            direction = 1;
        }
        if (direction != 0) {
            if (n < 1) {
                throw error("dates.select: nth must be positive when searching from an anchor");
            }
            GbDateTime date = inclusive ? bound : shiftDays(bound, direction);
            int seen = 0;
            for (int guard = 0; guard <= BUSINESS_DAY_GUARD; guard++) {
                if (candidate(date, spec, calendar) && ++seen == n) {
                    return finish(date, spec, calendar);
                }
                date = shiftDays(date, direction);
            }
            return UNKNOWN;
        }
        if (!spec.containsKey("nth")) {
            throw error("dates.select: nth is required with within (or use after/before)");
        }
        List<GbDateTime> found = candidatesIn(spec, scope(anchor, fieldOr(spec, "within", "month")), calendar);
        double index = n < 0 ? found.size() + 1 + n : n;
        return index < 1 || index > found.size() ? UNKNOWN : finish(found.get((int) (index - 1)), spec, calendar);
    }

    private static List<GbDateTime> candidatesIn(Map<?, ?> spec, Scope scope, Map<?, ?> calendar) {
        List<GbDateTime> found = new ArrayList<>();
        for (GbDateTime date = scope.first(); date.compareTo(scope.last()) <= 0; date = shiftDays(date, 1)) {
            if (candidate(date, spec, calendar)) {
                found.add(date);
            }
        }
        return found;
    }

    private static GbDateTime stepTo(GbDateTime start, Object every, int k, GbDateTime previous, Map<?, ?> calendar) {
        if (every instanceof GbDuration duration) {
            return start.plus(duration.scale(k));
        }
        if ("business day".equals(every)) {
            return nextBusinessDay(previous, calendar);
        }
        if ("day".equals(every)) {
            return shiftDays(start, k);
        }
        if (PERIOD_UNITS.contains(every)) {
            return start.plus(period(every, k));
        }
        throw error("dates.series: every must be a duration or one of day, week, month, quarter, year, business day");
    }

    private static GbDuration period(Object unit, int step) {
        if ("week".equals(unit)) {
            return days(7L * step);
        }
        if ("month".equals(unit)) {
            return months(step);
        }
        if ("quarter".equals(unit)) {
            return months(3 * step);
        }
        return months(12 * step);
    }

    public static List<GbDateTime> series(Object selector, Map<?, ?> bounds, Map<?, ?> calendar) {
        Map<?, ?> spec = checkSpec(selector, "dates.series");
        GbDateTime start = day(field(bounds, "from"));
        double want = numeric(fieldOr(bounds, "count", -1));
        GbDateTime through = bounds.containsKey("through") ? day(field(bounds, "through")) : null;
        if (through == null && want < 1) {
            throw error("dates.series: bounds need through: or count:");
        }
        Object every = field(spec, "every");
        if (spec.containsKey("when")) {
            return seriesByPeriod(spec, start, through, want, every, calendar);
        }
        if (!spec.containsKey("every")) {
            throw error("dates.series: spec needs every: (or when: with every:)");
        }
        if (every instanceof GbDuration duration && duration.isZero()) {
            throw error("dates.series: every cannot be zero");
        }
        GbDateTime date = "business day".equals(every) && !isBusinessDay(start, calendar)
                ? nextBusinessDay(start, calendar) : start;
        List<GbDateTime> out = new ArrayList<>();
        for (int k = 0; k < SERIES_LIMIT; k++) {
            if (through != null && date.compareTo(through) > 0) {
                break;
            }
            if (!excepted(date, spec)) {
                out.add(finish(date, spec, calendar));
                if (want > 0 && out.size() >= want) {
                    break;
                }
            }
            date = stepTo(start, every, k + 1, date, calendar);
        }
        return out;
    }

    private static List<GbDateTime> seriesByPeriod(Map<?, ?> spec, GbDateTime start, GbDateTime through,
            double want, Object every, Map<?, ?> calendar) {
        if (!PERIOD_UNITS.contains(every)) {
            throw error("dates.series: when: needs every: week, month, quarter, or year");
        }
        Map<Object, Object> sub = new LinkedHashMap<>(record(field(spec, "when")));
        sub.put("within", every);
        GbDateTime first = scope(start, every).first();
        List<GbDateTime> out = new ArrayList<>();
        for (int k = 0; k < SERIES_LIMIT; k++) {
            GbDateTime anchor = first.plus(period(every, k));
            if (through != null && anchor.compareTo(through) > 0) {
                return out;
            }
            List<?> picked = sub.containsKey("nth") ? List.of(select(sub, anchor, calendar))
                    : candidatesIn(sub, scope(anchor, every), calendar);
            for (Object item : picked) {
                if (item == UNKNOWN) {
                    continue;
                }
                GbDateTime date = day(item);
                if (date.compareTo(start) >= 0) {
                    if (through != null && date.compareTo(through) > 0) {
                        return out;
                    }
                    if (!excepted(date, spec)) {
                        out.add(finish(date, spec, calendar));
                        if (want > 0 && out.size() >= want) {
                            return out;
                        }
                    }
                }
            }
        }
        return out;
    }

    private static Map<?, ?> needHours(Map<?, ?> calendar) {
        if (!calendar.containsKey("hours")) {
            throw error("dates: business-hours arithmetic needs a calendar with hours: { open:, close: }");
        }
        return record(field(calendar, "hours"));
    }

    private static GbDateTime clock(GbDateTime date, Map<?, ?> hours, String edge) {
        return at(date, field(hours, edge));
    }

    public static boolean isBusinessTime(GbDateTime date, Map<?, ?> calendar) {
        Map<?, ?> hours = needHours(calendar);
        return isBusinessDay(date, calendar) && date.compareTo(clock(date, hours, "open")) >= 0
                && date.compareTo(clock(date, hours, "close")) < 0;
    }

    private static GbDateTime clockForward(GbDateTime date, Map<?, ?> calendar, Map<?, ?> hours) {
        if (isBusinessDay(date, calendar)) {
            GbDateTime open = clock(date, hours, "open");
            if (date.compareTo(open) < 0) {
                return open;
            }
            if (date.compareTo(clock(date, hours, "close")) < 0) {
                return date;
            }
        }
        return clock(nextBusinessDay(date, calendar), hours, "open");
    }

    private static GbDateTime clockBackward(GbDateTime date, Map<?, ?> calendar, Map<?, ?> hours) {
        if (isBusinessDay(date, calendar)) {
            GbDateTime close = clock(date, hours, "close");
            if (date.compareTo(close) > 0) {
                return close;
            }
            if (date.compareTo(clock(date, hours, "open")) > 0) {
                return date;
            }
        }
        return clock(previousBusinessDay(date, calendar), hours, "close");
    }

    public static GbDateTime addBusinessHours(GbDateTime date, GbDuration duration, Map<?, ?> calendar) {
        Map<?, ?> hours = needHours(calendar);
        if (duration.years() != 0 || duration.months() != 0) {
            throw error("dates: business-hours arithmetic needs an exact duration; a month has no fixed length");
        }
        long remaining = duration.totalSeconds();
        boolean forward = remaining >= 0;
        if (!forward) {
            remaining = -remaining;
        }
        GbDateTime current = forward ? clockForward(date, calendar, hours) : clockBackward(date, calendar, hours);
        for (int guard = 0; guard < SERIES_LIMIT; guard++) {
            long room = forward ? clock(current, hours, "close").subtract(current).totalSeconds()
                    : current.subtract(clock(current, hours, "open")).totalSeconds();
            if (remaining <= room) {
                return current.plus(GbDuration.exactSeconds(forward ? remaining : -remaining));
            }
            remaining -= room;
            current = forward ? clock(nextBusinessDay(current, calendar), hours, "open")
                    : clock(previousBusinessDay(current, calendar), hours, "close");
        }
        throw error(HOURS_LIMIT);
    }

    public static GbDuration businessHoursBetween(GbDateTime a, GbDateTime b, Map<?, ?> calendar) {
        Map<?, ?> hours = needHours(calendar);
        if (b.compareTo(a) < 0) {
            return businessHoursBetween(b, a, calendar).scale(-1);
        }
        long total = 0;
        GbDateTime last = day(b);
        GbDateTime date = day(a);
        for (int guard = 0; guard < SERIES_LIMIT && date.compareTo(last) <= 0; guard++) {
            if (isBusinessDay(date, calendar)) {
                GbDateTime start = clock(date, hours, "open");
                if (a.compareTo(start) > 0) {
                    start = a;
                }
                GbDateTime end = clock(date, hours, "close");
                if (b.compareTo(end) < 0) {
                    end = b;
                }
                if (end.compareTo(start) > 0) {
                    total += end.subtract(start).totalSeconds();
                }
            }
            date = shiftDays(date, 1);
        }
        return GbDuration.exactSeconds(total);
    }

    private static GbDuration months(int months) {
        return new GbDuration(0, months, 0, 0, 0, 0, 0);
    }

    private static GbDuration days(long days) {
        return GbDuration.exactSeconds(days * 86400);
    }

    private static GbDateTime shiftDays(GbDateTime date, int count) {
        return date.plus(days(count));
    }

    private static GbDateTime day(Object value) {
        GbDateTime date;
        if (value instanceof GbDateTime time) {
            date = time;
        } else if (value instanceof String text) {
            try {
                date = GbDateTime.parseCivil(text);
            } catch (IllegalArgumentException error) {
                throw error("day lens expects a date/time value");
            }
        } else {
            throw error("day lens expects a date/time value");
        }
        return date.truncate(DAY);
    }

    private static GbDateTime day(Object value, int line) {
        try {
            return day(value);
        } catch (IllegalArgumentException error) {
            throw new GbRuntimeException(1003, error.getMessage(), "stdlib/dates.bas", line, 9);
        }
    }

    private static Object field(Map<?, ?> map, String key) {
        return fieldOr(map, key, UNKNOWN);
    }

    private static Object fieldOr(Map<?, ?> map, String key, Object fallback) {
        return map.containsKey(key) ? map.get(key) : fallback;
    }

    private static Map<?, ?> record(Object value) {
        if (value instanceof Map<?, ?> map) {
            return map;
        }
        throw error("expected a record");
    }

    private static List<?> array(Object value) {
        if (value instanceof List<?> list) {
            return list;
        }
        throw error("expected an array");
    }

    private static String lower(Object value) {
        if (value instanceof String text) {
            return text.toLowerCase(Locale.ROOT);
        }
        throw error("lower expects a string");
    }

    private static String[] splitTime(Object value) {
        if (value instanceof String text) {
            return text.split(":", -1);
        }
        throw error("split expects a string");
    }

    private static BigDecimal part(String[] parts, int index) {
        if (index >= parts.length) {
            throw error("array index out of range");
        }
        try {
            return new BigDecimal(parts[index].strip());
        } catch (NumberFormatException error) {
            throw error("number conversion failed: invalid numeric string");
        }
    }

    private static boolean isNumber(Object value, int expected) {
        return (value instanceof Number || value instanceof GbNumber) && numeric(value) == expected;
    }

    private static double numeric(Object value) {
        if (value instanceof GbNumber number) {
            return number.doubleValue();
        }
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        throw error("expected a number");
    }

    private static IllegalArgumentException error(String text) {
        return new IllegalArgumentException(text);
    }
}
