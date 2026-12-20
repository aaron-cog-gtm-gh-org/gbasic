package org.gbasic.migration.runtime;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import org.gbasic.migration.runtime.GbDateTime.Precision;
import org.gbasic.migration.runtime.GbPrint.Missing;

/**
 * The {date}/{datetime}/{time} modifiers, lenses, dot fields, exact comparison and civil
 * arithmetic of gBASIC datetimes (src/eval.c parse_date_value_why, datetime_apply_lens,
 * datetime_compare_exact, datetime_field_value, add_duration_to_datetime). A gBASIC datetime is
 * civil: no zone, and arithmetic never consults the local zone.
 */
public final class GbCalendar {
    static final String[] MONTH_LONG = {"January", "February", "March", "April", "May", "June", "July",
        "August", "September", "October", "November", "December"};
    private static final String[] ISO_DAY_NAMES = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday",
        "Saturday", "Sunday"};

    private GbCalendar() {}

    /** {@code {date}= text}: an ISO-like date at the precision written; an offset converts to UTC. */
    public static GbDateTime parseDate(String text) {
        return parseDateLike(text, "date", "date");
    }

    /** {@code {datetime}= text}: the same reading as {date}, then forced to second precision. */
    public static GbDateTime parseDateTime(String text) {
        GbDateTime parsed = parseDateLike(text, "datetime", "date-time");
        return new GbDateTime(parsed.value(), Precision.SECOND, false);
    }

    /** {@code {time}= text}: {@code HH}, {@code HH:MM} or {@code HH:MM:SS}. */
    public static GbDateTime parseTime(String text) {
        StringBuilder why = new StringBuilder();
        GbDateTime parsed = text == null ? null : readTime(text, why);
        if (parsed == null) {
            throw parseFailure("time", "time", text, why);
        }
        return parsed;
    }

    private static GbDateTime parseDateLike(String text, String who, String noun) {
        StringBuilder why = new StringBuilder();
        GbDateTime parsed = text == null ? null : readDate(text, why);
        if (parsed == null) {
            throw parseFailure(who, noun, text, why);
        }
        return parsed;
    }

    private static GbTimeError parseFailure(String who, String noun, String text, CharSequence why) {
        if (why.length() > 0) {
            String subject = text.length() > 48 ? text.substring(0, 48) : text;
            return new GbTimeError("`" + subject + "` is not a real " + noun + " -- " + why, "datetime");
        }
        return new GbTimeError(who + " modifier expects an ISO-like " + noun + " string", "datetime");
    }

    /** datetime_strip_zone + parse_date_value_strict; null when the text does not parse. */
    static GbDateTime readDate(String text, StringBuilder why) {
        int len = text.length();
        if (len == 0 || len >= 64) {
            return null;
        }
        long offset = 0;
        String body = text;
        if (len > 10 && (text.charAt(10) == ' ' || text.charAt(10) == 'T')) {
            body = text.substring(0, 10) + ' ' + text.substring(11);
            char last = body.charAt(len - 1);
            if (len > 11 && (last == 'Z' || last == 'z')) {
                body = body.substring(0, len - 1);
            } else {
                for (int i = len; i > 11; i--) {
                    char c = body.charAt(i - 1);
                    if (c != '+' && c != '-') {
                        continue;
                    }
                    String zone = body.substring(i);
                    int hh = -1;
                    int mm = 0;
                    if (zone.length() == 2 && digits(zone, 0, 2)) {
                        hh = Integer.parseInt(zone);
                    } else if (zone.length() == 4 && digits(zone, 0, 4)) {
                        hh = Integer.parseInt(zone.substring(0, 2));
                        mm = Integer.parseInt(zone.substring(2, 4));
                    } else if (zone.length() == 5 && digits(zone, 0, 2) && zone.charAt(2) == ':'
                            && digits(zone, 3, 2)) {
                        hh = Integer.parseInt(zone.substring(0, 2));
                        mm = Integer.parseInt(zone.substring(3, 5));
                    }
                    if (hh < 0 || hh > 23 || mm > 59) {
                        return null;
                    }
                    offset = (hh * 3600L + mm * 60L) * (c == '-' ? -1 : 1);
                    body = body.substring(0, i - 1);
                    break;
                }
            }
        }
        GbDateTime civil = readStrict(body, why);
        if (civil == null || offset == 0) {
            return civil;
        }
        return new GbDateTime(civil.value().minusSeconds(offset), civil.precision(), false);
    }

    private static GbDateTime readStrict(String t, StringBuilder why) {
        int len = t.length();
        if (len < 4 || !digits(t, 0, 4)) {
            return null;
        }
        int year = span(t, 0, 4);
        if (len == 4) {
            return civil(year, 1, 1, 0, 0, 0, Precision.YEAR, why);
        }
        if (len < 7 || t.charAt(4) != '-' || !digits(t, 5, 2)) {
            return null;
        }
        int month = span(t, 5, 2);
        if (len == 7) {
            return civil(year, month, 1, 0, 0, 0, Precision.MONTH, why);
        }
        if (len < 10 || t.charAt(7) != '-' || !digits(t, 8, 2)) {
            return null;
        }
        int day = span(t, 8, 2);
        if (len == 10) {
            return civil(year, month, day, 0, 0, 0, Precision.DAY, why);
        }
        if (len < 13 || t.charAt(10) != ' ' || !digits(t, 11, 2)) {
            return null;
        }
        int hour = span(t, 11, 2);
        if (len == 13) {
            return civil(year, month, day, hour, 0, 0, Precision.HOUR, why);
        }
        if (len < 16 || t.charAt(13) != ':' || !digits(t, 14, 2)) {
            return null;
        }
        int minute = span(t, 14, 2);
        if (len == 16) {
            return civil(year, month, day, hour, minute, 0, Precision.MINUTE, why);
        }
        if (len != 19 || t.charAt(16) != ':' || !digits(t, 17, 2)) {
            return null;
        }
        return civil(year, month, day, hour, minute, span(t, 17, 2), Precision.SECOND, why);
    }

    static GbDateTime readTime(String t, StringBuilder why) {
        int len = t.length();
        if (len < 2 || !digits(t, 0, 2)) {
            return null;
        }
        int hour = span(t, 0, 2);
        Precision precision = Precision.HOUR;
        int minute = 0;
        int second = 0;
        if (len != 2) {
            if (len < 5 || t.charAt(2) != ':' || !digits(t, 3, 2)) {
                return null;
            }
            minute = span(t, 3, 2);
            precision = Precision.MINUTE;
            if (len != 5) {
                if (len != 8 || t.charAt(5) != ':' || !digits(t, 6, 2)) {
                    return null;
                }
                second = span(t, 6, 2);
                precision = Precision.SECOND;
            }
        }
        if (clockFault(hour, minute, second, precision, why)) {
            return null;
        }
        return new GbDateTime(LocalDateTime.of(1970, 1, 1, hour, minute, second), precision, true);
    }

    /** date_parts_fault: names which calendar rule a date-shaped text broke. */
    private static GbDateTime civil(int year, int month, int day, int hour, int minute, int second,
                                    Precision precision, StringBuilder why) {
        if (month < 1 || month > 12) {
            why.append("a month is 1 to 12, not ").append(month);
            return null;
        }
        if (precision.compareTo(Precision.DAY) >= 0) {
            int limit = daysInMonth(year, month);
            if (day < 1) {
                why.append("a day of the month is 1 or more, not ").append(day);
                return null;
            }
            if (day > limit) {
                if (month == 2 && day == 29) {
                    why.append(year).append(" was not a leap year, so February ").append(year)
                            .append(" has 28 days");
                } else {
                    why.append(MONTH_LONG[month - 1]).append(' ').append(year).append(" has ").append(limit)
                            .append(" days");
                }
                return null;
            }
        }
        if (clockFault(hour, minute, second, precision, why)) {
            return null;
        }
        return new GbDateTime(LocalDateTime.of(year, month, day, hour, minute, second), precision, false);
    }

    private static boolean clockFault(int hour, int minute, int second, Precision precision, StringBuilder why) {
        if (precision.compareTo(Precision.HOUR) >= 0 && hour > 23) {
            why.append("an hour is 0 to 23, not ").append(hour);
            return true;
        }
        if (precision.compareTo(Precision.MINUTE) >= 0 && minute > 59) {
            why.append("a minute is 0 to 59, not ").append(minute);
            return true;
        }
        if (precision == Precision.SECOND && second > 59) {
            why.append("a second is 0 to 59, not ").append(second);
            return true;
        }
        return false;
    }

    private static boolean digits(String t, int start, int count) {
        for (int i = start; i < start + count; i++) {
            char c = t.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }

    private static int span(String t, int start, int count) {
        return Integer.parseInt(t.substring(start, start + count));
    }

    static int daysInMonth(int year, int month) {
        return LocalDate.of(year, month, 1).lengthOfMonth();
    }

    /** {@code {year}}..{@code {second}} lens: truncates to the lens precision. */
    public static GbDateTime lens(GbDateTime dt, Precision lens) {
        String name = lens.name().toLowerCase(java.util.Locale.ROOT);
        if (dt.timeOnly() && lens.compareTo(Precision.HOUR) < 0) {
            throw new GbTimeError(name + " lens cannot be applied to a time-only value", "datetime");
        }
        if (dt.precision().compareTo(lens) < 0) {
            throw new GbTimeError(name + " lens requires sufficient date/time precision", "datetime");
        }
        LocalDateTime v = dt.value();
        LocalDateTime truncated = switch (lens) {
            case YEAR -> LocalDateTime.of(v.getYear(), 1, 1, 0, 0);
            case MONTH -> LocalDateTime.of(v.getYear(), v.getMonthValue(), 1, 0, 0);
            case DAY -> v.truncatedTo(ChronoUnit.DAYS);
            case HOUR -> v.truncatedTo(ChronoUnit.HOURS);
            case MINUTE -> v.truncatedTo(ChronoUnit.MINUTES);
            case SECOND -> v;
        };
        return new GbDateTime(truncated, lens, dt.timeOnly());
    }

    /** {@code left {lens}= right}: both sides seen through the lens, then compared exactly. */
    public static boolean equalThrough(GbDateTime left, GbDateTime right, Precision lens) {
        return compare(lens(left, lens), lens(right, lens)) == 0;
    }

    /** datetime_compare_exact: time-only after dated, then the fields, then the precision. */
    public static int compare(GbDateTime left, GbDateTime right) {
        int cmp = Boolean.compare(left.timeOnly(), right.timeOnly());
        if (cmp != 0) {
            return cmp;
        }
        cmp = left.timeOnly() ? left.value().toLocalTime().compareTo(right.value().toLocalTime())
                : left.value().compareTo(right.value());
        if (cmp != 0) {
            return Integer.signum(cmp);
        }
        return Integer.signum(left.precision().compareTo(right.precision()));
    }

    /** {@code dt + duration}: years/months first, the day clamped, then the exact parts. */
    public static GbDateTime plus(GbDateTime dt, GbDuration duration) {
        return dt.plus(duration);
    }

    /** {@code dt - duration}: the same rule with every component negated. */
    public static GbDateTime minus(GbDateTime dt, GbDuration duration) {
        return dt.plus(GbDurations.negate(duration));
    }

    /** {@code left - right}: the civil difference as an exact duration. */
    public static GbDuration between(GbDateTime left, GbDateTime right) {
        if (left.timeOnly() != right.timeOnly()) {
            throw new GbTimeError("cannot subtract a time-only value and a date", "datetime");
        }
        return GbDurations.fromTotals(0, ChronoUnit.SECONDS.between(right.value(), left.value()));
    }

    /** ISO weekday, Monday=1 .. Sunday=7. */
    public static int weekday(GbDateTime dt) {
        return dt.value().getDayOfWeek().getValue();
    }

    /**
     * Dot fields. A field finer than the value's precision is absent information and answers
     * {@link Missing#UNKNOWN}; an unknown field name raises.
     */
    public static Object field(GbDateTime dt, String name) {
        boolean hasDate = !dt.timeOnly();
        Precision p = dt.precision();
        LocalDateTime v = dt.value();
        boolean day = hasDate && p.compareTo(Precision.DAY) >= 0;
        return switch (name) {
            case "precision" -> p.name().toLowerCase(java.util.Locale.ROOT);
            case "year" -> hasDate ? known(v.getYear()) : Missing.UNKNOWN;
            case "month" -> hasDate && p.compareTo(Precision.MONTH) >= 0 ? known(v.getMonthValue()) : Missing.UNKNOWN;
            case "day" -> day ? known(v.getDayOfMonth()) : Missing.UNKNOWN;
            case "hour" -> p.compareTo(Precision.HOUR) >= 0 ? known(v.getHour()) : Missing.UNKNOWN;
            case "minute" -> p.compareTo(Precision.MINUTE) >= 0 ? known(v.getMinute()) : Missing.UNKNOWN;
            case "second" -> p == Precision.SECOND ? known(v.getSecond()) : Missing.UNKNOWN;
            case "weekday" -> day ? known(weekday(dt)) : Missing.UNKNOWN;
            case "dayname" -> day ? ISO_DAY_NAMES[weekday(dt) - 1] : Missing.UNKNOWN;
            case "day_of_year" -> day ? known(v.getDayOfYear()) : Missing.UNKNOWN;
            case "time" -> p.compareTo(Precision.HOUR) >= 0
                    ? GbDurations.fromTotals(0, v.toLocalTime().toSecondOfDay()) : Missing.UNKNOWN;
            default -> throw new GbTimeError("datetime has no field '" + name + "'", "datetime");
        };
    }

    private static Object known(int value) {
        return (long) value;
    }
}
