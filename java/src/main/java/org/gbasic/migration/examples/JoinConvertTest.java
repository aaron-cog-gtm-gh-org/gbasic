package org.gbasic.migration.examples;

import java.time.LocalDate;
import java.util.List;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.runtime.Money;

public final class JoinConvertTest {
    private JoinConvertTest() {}

    public static void main(String[] args) {
        GbNumber decimalSum = GbNumber.parse("0.1").calculate(GbNumber.Operator.ADD, GbNumber.parse("0.2"),
                code -> GbPrint.print(System.err, "warning: exactness [" + code + "]"));
        GbPrint.print(GbText.join(List.of(1, GbNumber.parse("2.5"), GbNumber.parse("1e20"),
                GbNumber.integer(9007199254740993L), decimalSum), ", "));
        GbDateTime date = GbDateTime.date(LocalDate.of(2026, 11, 28), GbDateTime.Precision.DAY);
        GbPrint.print(GbText.join(List.of("id", 7, true, false, date,
                new GbDuration(0, 0, 0, 0, 0, 90, 0), Money.of("USD", "12.5")), "|"));
        GbPrint.print(GbText.join(List.of(), ",") + "<");
        GbPrint.print(GbText.join(List.of(3), ","));
        GbPrint.print(GbText.join(List.of(1, 2)).equals(GbText.join(List.of("1", "2"))));
        String withNul = "a" + GbText.chr(0) + "b";
        GbPrint.print(GbText.join(List.of(withNul, 3), "-").equals(withNul + "-3"));
        List<Integer> ids = List.of(17, 4, 2026);
        GbPrint.print("ids: " + GbText.join(ids, ", "));
        for (Object x : List.of(1, GbNumber.parse("2.5"), true, date, Money.of("USD", "3"))) {
            GbPrint.print(GbText.join(List.of(x), "").equals(GbPrint.format(x)));
        }
    }
}
