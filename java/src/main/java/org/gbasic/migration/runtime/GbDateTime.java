package org.gbasic.migration.runtime;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record GbDateTime(LocalDateTime value, Precision precision, boolean timeOnly) {
    private static final Pattern DATE_TEXT = Pattern.compile("[0-9]{4}(?:-[0-9]{2}(?:-[0-9]{2})?)?");
    private static final Pattern TIMESTAMP_TEXT = Pattern.compile(
            "([0-9]{4}-[0-9]{2}-[0-9]{2})[ T]([0-9]{2}(?::[0-9]{2}(?::[0-9]{2})?)?)"
                    + "(?:[Zz]|([+-])([0-9]{2})(?::?([0-9]{2}))?)?");

    public enum Precision {
        YEAR("uuuu", null), MONTH("uuuu-MM", null), DAY("uuuu-MM-dd", null),
        HOUR("uuuu-MM-dd HH", "HH"), MINUTE("uuuu-MM-dd HH:mm", "HH:mm"),
        SECOND("uuuu-MM-dd HH:mm:ss", "HH:mm:ss");

        private final DateTimeFormatter dateFormat;
        private final DateTimeFormatter timeFormat;

        Precision(String dateFormat, String timeFormat) {
            this.dateFormat = DateTimeFormatter.ofPattern(dateFormat, Locale.ROOT);
            this.timeFormat = timeFormat == null ? null : DateTimeFormatter.ofPattern(timeFormat, Locale.ROOT);
        }
    }

    public GbDateTime {
        Objects.requireNonNull(precision);
        Objects.requireNonNull(value);
        if (timeOnly && precision.timeFormat == null) {
            throw new IllegalArgumentException("A clock needs hour, minute or second precision");
        }
    }

    public static GbDateTime date(LocalDate date, Precision precision) {
        return new GbDateTime(date.atStartOfDay(), precision, false);
    }

    public static GbDateTime time(LocalTime time, Precision precision) {
        return new GbDateTime(time.atDate(LocalDate.of(1970, 1, 1)), precision, true);
    }

    public static GbDateTime utc(Instant instant) {
        return new GbDateTime(LocalDateTime.ofInstant(instant, ZoneOffset.UTC), Precision.SECOND, false);
    }

    public GbDateTime lens(Precision target) {
        String name = target.name().toLowerCase(Locale.ROOT);
        if (timeOnly && target.ordinal() < Precision.HOUR.ordinal()) {
            throw new IllegalArgumentException(name + " lens cannot be applied to a time-only value");
        }
        if (precision.ordinal() < target.ordinal()) {
            throw new IllegalArgumentException(name + " lens requires sufficient date/time precision");
        }
        LocalDateTime narrowed = switch (target) {
            case YEAR -> value.toLocalDate().withDayOfYear(1).atStartOfDay();
            case MONTH -> value.toLocalDate().withDayOfMonth(1).atStartOfDay();
            case DAY -> value.toLocalDate().atStartOfDay();
            case HOUR -> value.withMinute(0).withSecond(0).withNano(0);
            case MINUTE -> value.withSecond(0).withNano(0);
            case SECOND -> value.withNano(0);
        };
        return new GbDateTime(narrowed, target, timeOnly);
    }

    public int compareExact(GbDateTime other) {
        int compared = Boolean.compare(timeOnly, other.timeOnly);
        if (compared == 0) {
            compared = timeOnly ? value.toLocalTime().compareTo(other.value.toLocalTime())
                    : value.compareTo(other.value);
        }
        return compared == 0 ? precision.compareTo(other.precision) : compared;
    }

    public boolean compare(String operator, GbDateTime other, Precision lens) {
        int order = lens == null ? compareExact(other) : lens(lens).compareExact(other.lens(lens));
        return switch (operator) {
            case "=" -> order == 0;
            case "!=" -> order != 0;
            case "<", "!>=" -> order < 0;
            case ">", "!<=" -> order > 0;
            case "<=", "!>" -> order <= 0;
            case ">=", "!<" -> order >= 0;
            default -> throw new IllegalArgumentException("Unknown comparison: " + operator);
        };
    }

    public static GbDateTime parseCivil(String text) {
        try {
            if (DATE_TEXT.matcher(text).matches()) {
                return switch (text.length()) {
                    case 4 -> date(LocalDate.parse(text + "-01-01"), Precision.YEAR);
                    case 7 -> date(LocalDate.parse(text + "-01"), Precision.MONTH);
                    default -> date(LocalDate.parse(text), Precision.DAY);
                };
            }
            Matcher timestamp = TIMESTAMP_TEXT.matcher(text);
            if (timestamp.matches()) {
                String time = timestamp.group(2);
                Precision precision = time.length() == 2 ? Precision.HOUR
                        : time.length() == 5 ? Precision.MINUTE : Precision.SECOND;
                LocalDateTime value = LocalDate.parse(timestamp.group(1)).atTime(
                        LocalTime.parse(precision == Precision.HOUR ? time + ":00" : time));
                if (timestamp.group(3) != null) {
                    int hours = Integer.parseInt(timestamp.group(4));
                    int minutes = timestamp.group(5) == null ? 0 : Integer.parseInt(timestamp.group(5));
                    if (hours > 23 || minutes > 59) {
                        throw new IllegalArgumentException("invalid civil date/time: " + text);
                    }
                    int offset = hours * 60 + minutes;
                    value = value.plusMinutes("-".equals(timestamp.group(3)) ? offset : -offset);
                }
                return new GbDateTime(value, precision, false);
            }
        } catch (DateTimeException error) {
            throw new IllegalArgumentException("invalid civil date/time: " + text, error);
        }
        throw new IllegalArgumentException("invalid civil date/time: " + text);
    }

    public GbDateTime truncate(Precision precision) {
        return lens(precision);
    }

    public int compareTo(GbDateTime right) {
        return compareExact(right);
    }

    public GbDuration subtract(GbDateTime right) {
        if (timeOnly || right.timeOnly) {
            throw new IllegalArgumentException("a time-only value has no epoch");
        }
        return GbDuration.exactSeconds(ChronoUnit.SECONDS.between(right.value, value));
    }

    public GbDateTime plus(GbDuration duration) {
        LocalDateTime result = value.plusMonths(12L * duration.years() + duration.months())
                .plusWeeks(duration.weeks()).plusDays(duration.days())
                .plusHours(duration.hours()).plusMinutes(duration.minutes()).plusSeconds(duration.seconds());
        Precision nextPrecision = duration.hours() != 0 || duration.minutes() != 0 || duration.seconds() != 0
                ? Precision.SECOND : precision;
        if (timeOnly) {
            return time(result.toLocalTime(), nextPrecision);
        }
        return new GbDateTime(result, nextPrecision, false);
    }

    @Override
    public String toString() {
        return (timeOnly ? precision.timeFormat : precision.dateFormat).format(value);
    }
}
