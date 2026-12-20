package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;
import java.time.YearMonth;

public final class ComparisonLensTest {
    enum Operator {
        EQ, NE, LT, LE, GT, GE, NOT_GT, NOT_LT
    }

    private ComparisonLensTest() {}

    public static void main(String[] args) {
        String name = "Bob";
        if (caseless(name, "bob")) {
            GbPrint.print("caseless equals");
        }
        if (!caseless(name, "alice")) {
            GbPrint.print("caseless not equals");
        }

        GbNumber amount = GbNumber.parse("1.234");
        GbNumber expected = GbNumber.parse("1.23");
        GbNumber larger = GbNumber.parse("1.24");

        if (rounded(amount, expected, 2, Operator.EQ)) {
            GbPrint.print("rounded equals");
        }
        if (rounded(amount, expected, 2, Operator.LE)) {
            GbPrint.print("rounded less or equal");
        }
        if (rounded(amount, expected, 2, Operator.GE)) {
            GbPrint.print("rounded greater or equal");
        }
        if (rounded(amount, larger, 2, Operator.LT)) {
            GbPrint.print("rounded less");
        }
        if (rounded(larger, amount, 2, Operator.GT)) {
            GbPrint.print("rounded to greater");
        }
        if (rounded(amount, expected, 2, Operator.NOT_GT)) {
            GbPrint.print("rounded not greater");
        }
        if (rounded(larger, amount, 2, Operator.NOT_LT)) {
            GbPrint.print("rounded not less");
        }

        GbDateTime d = date("2026-05-15 14:30:20");
        GbDateTime later = date("2026-05-16");
        GbDateTime nextMonth = date("2026-06");
        GbDateTime nextYear = date("2027");

        if (day(d).equals(day(date("2026-05-15")))) {
            GbPrint.print("same day");
        }
        if (day(d).isBefore(day(later))) {
            GbPrint.print("day less");
        }
        if (month(d).equals(month(date("2026-05")))) {
            GbPrint.print("same month");
        }
        if (month(d).isBefore(month(nextMonth))) {
            GbPrint.print("month less");
        }
        if (year(d).equals(year(date("2026")))) {
            GbPrint.print("same year");
        }
        if (year(d).isBefore(year(nextYear))) {
            GbPrint.print("year less");
        }
    }

    static boolean caseless(String left, String right) {
        return left.equalsIgnoreCase(right);
    }

    // examples/comparison_lens_test.bas:1–7: both modifier spellings use the same body.
    static boolean rounded(GbNumber left, GbNumber right, int places, Operator op) {
        int order = round(left, places).compareTo(round(right, places));
        return switch (op) {
            case EQ -> order == 0;
            case NE -> order != 0;
            case LT -> order < 0;
            case LE, NOT_GT -> order <= 0;
            case GT -> order > 0;
            case GE, NOT_LT -> order >= 0;
        };
    }

    static BigDecimal round(GbNumber input, int places) {
        return input.exactValue().setScale(places, RoundingMode.HALF_UP);
    }

    static GbDateTime date(String text) {
        return switch (text.length()) {
            case 4 -> GbDateTime.date(Year.parse(text).atDay(1), GbDateTime.Precision.YEAR);
            case 7 -> GbDateTime.date(YearMonth.parse(text).atDay(1), GbDateTime.Precision.MONTH);
            case 10 -> GbDateTime.date(LocalDate.parse(text), GbDateTime.Precision.DAY);
            default -> new GbDateTime(LocalDateTime.parse(text.replace(' ', 'T')),
                    GbDateTime.Precision.SECOND, false);
        };
    }

    static LocalDate day(GbDateTime value) {
        return value.value().toLocalDate();
    }

    static YearMonth month(GbDateTime value) {
        return YearMonth.from(value.value());
    }

    static Year year(GbDateTime value) {
        return Year.from(value.value());
    }
}
