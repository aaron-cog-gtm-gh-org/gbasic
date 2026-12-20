package org.gbasic.migration.examples.scratch;

import java.time.LocalDate;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDateTime.Precision;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbPrint;

/**
 * examples/scratch/exploratory_precision_equality.bas: dates of different
 * precision are never `=` (a year is not equal to a day inside it); `!=`
 * is its negation.
 */
public final class ExploratoryPrecisionEquality {
    private ExploratoryPrecisionEquality() {}

    public static void main(String[] args) {
        GbDateTime yearValue = date("2026");
        GbDateTime mayValue = date("2026-05-15");
        GbDateTime juneValue = date("2026-06-20");
        if (same(yearValue, mayValue)) {
            GbPrint.print("year equals may");
        }
        if (same(yearValue, juneValue)) {
            GbPrint.print("year equals june");
        }
        if (!same(mayValue, juneValue)) {
            GbPrint.print("may differs from june");
        }
    }

    /** `x{date}= "text"`: the precision is what the text writes. */
    static GbDateTime date(String text) {
        try {
            return switch (text.length()) {
                case 4 -> GbDateTime.date(LocalDate.of(Integer.parseInt(text), 1, 1), Precision.YEAR);
                case 7 -> GbDateTime.date(LocalDate.parse(text + "-01"), Precision.MONTH);
                case 10 -> GbDateTime.date(LocalDate.parse(text), Precision.DAY);
                default -> throw new GbError("invalid date: " + text);
            };
        } catch (RuntimeException e) {
            if (e instanceof GbError g) {
                throw g;
            }
            throw new GbError("invalid date: " + text, e);
        }
    }

    /** gBASIC `=` on dates: the same moment AND the same precision. */
    static boolean same(GbDateTime a, GbDateTime b) {
        return a.equals(b);
    }
}
