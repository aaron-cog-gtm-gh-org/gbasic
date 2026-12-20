package org.gbasic.migration.runtime;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Month;
import java.time.Year;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.gbasic.migration.runtime.GbDateTime.Precision;

import static org.gbasic.migration.runtime.GbDateTime.Precision.*;

public final class GbDateTimeText {
    public enum Kind { DATE, DATETIME, TIME }

    private static final Pattern ISO_DATE = Pattern.compile(
            "([0-9]{4})(?:-([0-9]{2})(?:-([0-9]{2})(?:[ T]([0-9]{2})(?::([0-9]{2})(?::([0-9]{2}))?)?"
            + "(?:[Zz]|([+-])([0-9]{2})(?::?([0-9]{2}))?)?)?)?)?");
    private static final Pattern ISO_TIME = Pattern.compile("([0-9]{2})(?::([0-9]{2})(?::([0-9]{2}))?)?");
    private static final Pattern TOKENS = Pattern.compile("Y{1,4}|M{1,4}|D{1,4}|h{1,2}|m{1,2}|s{1,2}|[aApP][mM]|.");

    private GbDateTimeText() {}

    public static GbDateTime read(Kind kind, Object subject, String... layouts) {
        String name = kind.name().toLowerCase(Locale.ROOT);
        if (layouts.length == 0) {
            return readIso(kind, name, subject);
        }
        if (!(subject instanceof String text)) {
            String type = subject instanceof Number || subject instanceof GbNumber ? "number"
                    : subject instanceof Boolean ? "boolean" : GbPrint.format(subject);
            throw new IllegalArgumentException("`{" + name + "}` with a layout reads TEXT, and this is " + type);
        }
        String firstFault = null;
        String faultLayout = null;
        for (String layout : layouts) {
            Fields fields = readLayout(text, layout);
            if (fields == null) {
                continue;
            }
            String fault = fields.fault();
            if (fault == null) {
                return fields.value(kind, 0);
            }
            if (firstFault == null) {
                firstFault = fault;
                faultLayout = layout;
            }
        }
        if (firstFault != null) {
            String info = layouts.length == 1 ? "` is not a real date -- "
                    : "` is not a real date under any of the " + layouts.length + " layouts given to `{"
                    + name + "}` -- read as \"" + faultLayout + "\", ";
            throw new IllegalArgumentException("`" + excerpt(text) + info + firstFault);
        }
        String tried = Stream.of(layouts).map(l -> "\"" + l + "\"").collect(Collectors.joining(", "));
        throw new IllegalArgumentException("`" + text + "` does not fit any of the layouts given to `{"
                + name + "}`: " + tried);
    }

    private static GbDateTime readIso(Kind kind, String name, Object subject) {
        String noun = kind == Kind.DATETIME ? "date-time" : name;
        if (subject instanceof String text) {
            Matcher m = (kind == Kind.TIME ? ISO_TIME : ISO_DATE).matcher(text);
            if (m.matches()) {
                Fields fields = new Fields();
                int offset = 0;
                if (kind == Kind.TIME) {
                    fields.take("hh", m.group(1));
                    fields.take("mm", m.group(2));
                    fields.take("ss", m.group(3));
                } else {
                    String[] tokens = {"YYYY", "MM", "DD", "hh", "mm", "ss"};
                    for (int i = 0; i < tokens.length; i++) {
                        fields.take(tokens[i], m.group(i + 1));
                    }
                    if (m.group(7) != null) {
                        int hours = Integer.parseInt(m.group(8));
                        int minutes = m.group(9) == null ? 0 : Integer.parseInt(m.group(9));
                        if (hours > 23 || minutes > 59) {
                            throw malformed(name, noun);
                        }
                        offset = (m.group(7).equals("-") ? -1 : 1) * (hours * 3600 + minutes * 60);
                    }
                }
                String fault = fields.fault();
                if (fault != null) {
                    throw new IllegalArgumentException("`" + excerpt(text) + "` is not a real " + noun + " -- " + fault);
                }
                return fields.value(kind, offset);
            }
        }
        throw malformed(name, noun);
    }

    private static IllegalArgumentException malformed(String name, String noun) {
        return new IllegalArgumentException(name + " modifier expects an ISO-like " + noun + " string");
    }

    private static String excerpt(String text) {
        return text.substring(0, Math.min(text.length(), 48));
    }

    private static Fields readLayout(String text, String layout) {
        List<String> tokens = new ArrayList<>();
        StringBuilder regex = new StringBuilder();
        for (String token : TOKENS.matcher(layout).results().map(m -> m.group()).toList()) {
            String fragment = switch (token) {
                case "YYYY" -> "[0-9]{4}";
                case "YY", "MM", "DD", "hh", "mm", "ss" -> "[0-9]{2}";
                case "M", "D", "h", "m", "s" -> "[0-9]{1,2}+";
                case "MMM", "MMMM" -> names(Month.values(), style(token));
                case "DDD", "DDDD" -> names(DayOfWeek.values(), style(token));
                default -> isMeridiem(token) ? "(?i:am|pm)" : null;
            };
            if (fragment != null) {
                tokens.add(token);
                regex.append('(').append(fragment).append(')');
            } else if (Character.isLetter(token.charAt(0))) {
                return null;
            } else {
                regex.append(Pattern.quote(token));
            }
        }
        Matcher m = Pattern.compile(regex.toString()).matcher(text);
        if (!m.matches()) {
            return null;
        }
        Fields fields = new Fields();
        for (int i = 0; i < tokens.size(); i++) {
            fields.take(tokens.get(i), m.group(i + 1));
        }
        if (fields.afternoon != null) {
            if (fields.hour < 1 || fields.hour > 12) {
                return null;
            }
            fields.hour = fields.hour % 12 + (fields.afternoon ? 12 : 0);
        }
        return fields;
    }

    private static TextStyle style(String token) {
        return token.length() == 3 ? TextStyle.SHORT : TextStyle.FULL;
    }

    private static String names(TemporalAccessor[] values, TextStyle style) {
        return Stream.of(values).map(v -> name(v, style)).collect(Collectors.joining("|", "(?i:", ")"));
    }

    private static String name(TemporalAccessor value, TextStyle style) {
        return value instanceof Month m ? m.getDisplayName(style, Locale.ENGLISH)
                : ((DayOfWeek) value).getDisplayName(style, Locale.ENGLISH);
    }

    private static boolean isMeridiem(String token) {
        return token.length() == 2 && "aApP".indexOf(token.charAt(0)) >= 0
                && "mM".indexOf(token.charAt(1)) >= 0;
    }

    public static String render(GbDateTime dateTime, String layout) {
        var v = dateTime.value();
        List<String> tokens = TOKENS.matcher(layout).results().map(m -> m.group()).toList();
        int hour = tokens.stream().anyMatch(GbDateTimeText::isMeridiem) ? (v.getHour() + 11) % 12 + 1 : v.getHour();
        StringBuilder result = new StringBuilder();
        for (String token : tokens) {
            if (dateTime.timeOnly() && "YMD".indexOf(token.charAt(0)) >= 0) {
                throw new IllegalArgumentException("`" + token.charAt(0) + "` needs a date and this is a time-only value");
            }
            result.append(switch (token) {
                case "YYYY" -> padded(v.getYear(), 4);
                case "YY" -> padded(v.getYear() % 100, 2);
                case "M" -> Integer.toString(v.getMonthValue());
                case "MM" -> padded(v.getMonthValue(), 2);
                case "MMM", "MMMM" -> name(v.getMonth(), style(token));
                case "D" -> Integer.toString(v.getDayOfMonth());
                case "DD" -> padded(v.getDayOfMonth(), 2);
                case "DDD", "DDDD" -> name(v.getDayOfWeek(), style(token));
                case "h" -> Integer.toString(hour);
                case "hh" -> padded(hour, 2);
                case "m" -> Integer.toString(v.getMinute());
                case "mm" -> padded(v.getMinute(), 2);
                case "s" -> Integer.toString(v.getSecond());
                case "ss" -> padded(v.getSecond(), 2);
                default -> {
                    if (isMeridiem(token)) {
                        String meridiem = v.getHour() >= 12 ? "pm" : "am";
                        yield token.charAt(1) == 'M' ? meridiem.toUpperCase(Locale.ROOT) : meridiem;
                    }
                    if (Character.isLetter(token.charAt(0))) {
                        throw new IllegalArgumentException("Unknown date/time layout token: " + token);
                    }
                    yield token;
                }
            });
        }
        return result.toString();
    }

    private static String padded(int n, int width) {
        return String.format(Locale.ROOT, "%0" + width + "d", n);
    }

    private static final class Fields {
        private int year = 1;
        private int month = 1;
        private int day = 1;
        private int hour;
        private int minute;
        private int second;
        private DayOfWeek namedDay;
        private Boolean afternoon;
        private Precision precision = YEAR;
        private boolean sawDate;

        private void take(String token, String text) {
            if (text == null) {
                return;
            }
            Precision p = switch (token.charAt(0)) {
                case 'Y' -> YEAR;
                case 'M' -> MONTH;
                case 'D' -> token.length() <= 2 ? DAY : null;
                case 'h' -> HOUR;
                case 'm' -> MINUTE;
                case 's' -> SECOND;
                default -> null;
            };
            if (p != null) {
                sawDate |= p.ordinal() <= DAY.ordinal();
                if (precision.ordinal() < p.ordinal()) {
                    precision = p;
                }
            }
            switch (token) {
                case "YYYY" -> year = Integer.parseInt(text);
                case "YY" -> {
                    int yy = Integer.parseInt(text);
                    year = (yy <= 68 ? 2000 : 1900) + yy;
                }
                case "M", "MM" -> month = Integer.parseInt(text);
                case "MMM", "MMMM" -> month = Stream.of(Month.values())
                        .filter(m -> name(m, style(token)).equalsIgnoreCase(text)).findFirst().orElseThrow().getValue();
                case "D", "DD" -> day = Integer.parseInt(text);
                case "DDD", "DDDD" -> namedDay = Stream.of(DayOfWeek.values())
                        .filter(d -> name(d, style(token)).equalsIgnoreCase(text)).findFirst().orElseThrow();
                case "h", "hh" -> hour = Integer.parseInt(text);
                case "m", "mm" -> minute = Integer.parseInt(text);
                case "s", "ss" -> second = Integer.parseInt(text);
                default -> afternoon = text.equalsIgnoreCase("pm");
            }
        }

        private String fault() {
            if (month < 1 || month > 12) {
                return "a month is 1 to 12, not " + month;
            }
            Month m = Month.of(month);
            int limit = m.length(Year.isLeap(year));
            if (day < 1) {
                return "a day of the month is 1 or more, not " + day;
            }
            if (day > limit) {
                return month == 2 && day == 29
                        ? year + " was not a leap year, so February " + year + " has 28 days"
                        : name(m, TextStyle.FULL) + " " + year + " has " + limit + " days";
            }
            if (hour > 23) {
                return "an hour is 0 to 23, not " + hour;
            }
            if (minute > 59) {
                return "a minute is 0 to 59, not " + minute;
            }
            if (second > 59) {
                return "a second is 0 to 59, not " + second;
            }
            DayOfWeek actual = LocalDate.of(year, month, day).getDayOfWeek();
            if (namedDay != null && (sawDate || precision.ordinal() < HOUR.ordinal()) && actual != namedDay) {
                return day + " " + name(m, TextStyle.FULL) + " " + year + " was a "
                        + name(actual, TextStyle.FULL) + ", not a " + name(namedDay, TextStyle.FULL);
            }
            return null;
        }

        private GbDateTime value(Kind kind, int offset) {
            LocalTime time = LocalTime.of(hour, minute, second);
            Precision result = kind == Kind.DATETIME ? SECOND : precision;
            if ((kind == Kind.TIME || !sawDate) && result.ordinal() >= HOUR.ordinal()) {
                return GbDateTime.time(time, result);
            }
            return new GbDateTime(LocalDate.of(year, month, day).atTime(time).minusSeconds(offset), result, false);
        }
    }
}
