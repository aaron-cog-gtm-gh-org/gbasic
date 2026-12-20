package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;

import static org.gbasic.migration.runtime.GbDurationModifier.read;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class DurationModifierTest {
    private DurationModifierTest() {}

    public static void main(String[] args) {
        GbNumber n = GbNumber.integer(15552000);
        GbDuration d = read(n);
        print(d);
        print(d.sameLength(read("1 second").scale(n, false)));
        print(d.totalSeconds() == n.doubleValue());
        print(read(GbNumber.integer(90)));
        print(read(GbNumber.integer(-90)));
        print(read(GbNumber.integer(0)));

        print(read("2 hours 30 minutes"));
        print(read("2 hours 30 minutes").totalSeconds());
        print(read("24 hours"));
        print(read("1 month 3 days"));
        GbDuration x = read("1 year").plus(read("2 weeks")).plus(read("5 seconds"));
        print(read(x.toString()).sameLength(x));
        print(read(read("45 minutes")));

        refusal("2.5", GbNumber.parse("2.5"));
        refusal("2 parsecs", "2 parsecs");
        refusal("1.5 hours", "1.5 hours");
        refusal("true", true);
        print(read(GbNumber.integer(Math.round(2.5))));
    }

    private static void refusal(String label, Object value) {
        String message = "";
        try {
            read(value);
        } catch (IllegalArgumentException e) {
            message = e.getMessage();
        }
        print(label + ": " + message);
    }
}
