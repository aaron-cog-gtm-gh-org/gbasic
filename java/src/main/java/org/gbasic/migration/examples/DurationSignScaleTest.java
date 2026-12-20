package org.gbasic.migration.examples;

import java.util.List;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDateTimeText;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint.Missing;
import org.gbasic.migration.runtime.Money;

import static org.gbasic.migration.runtime.GbDateTimeText.Kind.DATE;
import static org.gbasic.migration.runtime.GbDurationModifier.read;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class DurationSignScaleTest {
    private DurationSignScaleTest() {}

    public static void main(String[] args) {
        print(read("2 hours").negate());
        print(read("90 minutes").negate());
        print(read("1 year").plus(read("2 days")).negate());
        print(read("1 month 3 days 4 hours 5 minutes 6 seconds").negate());
        GbDuration zero = read("0 seconds");
        print(zero.negate());
        print(read("3 weeks").negate().negate());
        GbDuration d = read("45 minutes");
        print(d.negate());
        print(read("1 day").plus(read("6 hours").negate()));

        var shapes = List.of(read("2 hours"), read("90 minutes"), read("1 year").plus(read("2 days")),
                read("1 month"), read("3 weeks"), zero, read("7 seconds").plus(read("1 minute").negate()));
        boolean allEqual = true;
        for (GbDuration shape : shapes) {
            if (!shape.negate().sameLength(zero.plus(shape.negate()))) {
                allEqual = false;
                print("differs: " + shape);
            }
            if (!shape.negate().negate().sameLength(shape)) {
                allEqual = false;
                print("twice differs: " + shape);
            }
        }
        print("-d = 0 seconds - d and -(-d) = d for each: " + allEqual);
        print(negate(Missing.UNKNOWN) == Missing.UNKNOWN);
        GbDateTime day = GbDateTimeText.read(DATE, "2026-03-10");
        print(day.plus(read("1 day").negate()));
        print(negate(Money.of("USD", "2.50")));

        print(scale("1 hour", "0.5", false));
        print(scale("1 hour", "3", true));
        print(scale("10 seconds", "0.1", false));
        print(scale("90 seconds", "2", false));
        print(scale("20 minutes", "3", false));
        print(scale("1 minute", "1.5", false));
        print(scale("1 month", "2", false));
        print(scale("1 day", "4", true));
        refusal("(1 second) * 2.5", "1 second", "2.5", false);
        refusal("(1 hour) / 7", "1 hour", "7", true);
        refusal("(1 minute) * 0.001", "1 minute", "0.001", false);
        refusal("(1 month) * 2.5", "1 month", "2.5", false);
        double n = 3600.0 / 7;
        print(read("1 second").scale(GbNumber.integer(Math.round(n)), false));
    }

    static Object negate(Object value) {
        if (value == Missing.UNKNOWN) {
            return Missing.UNKNOWN;
        }
        if (value instanceof Money money) {
            return money.multiply(GbNumber.integer(-1));
        }
        throw new IllegalArgumentException("Unary minus expects a number");
    }

    static GbDuration scale(String duration, String amount, boolean divide) {
        return read(duration).scale(GbNumber.parse(amount), divide);
    }

    private static void refusal(String label, String duration, String amount, boolean divide) {
        String message = "";
        try {
            scale(duration, amount, divide);
        } catch (IllegalArgumentException e) {
            message = e.getMessage();
        }
        print(label + ": " + message);
    }
}
