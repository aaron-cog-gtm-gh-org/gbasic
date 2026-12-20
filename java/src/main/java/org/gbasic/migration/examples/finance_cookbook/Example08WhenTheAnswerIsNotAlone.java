package org.gbasic.migration.examples.finance_cookbook;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Finance;

/** Converted from examples/finance_cookbook/08_when_the_answer_is_not_alone.bas. */
public final class Example08WhenTheAnswerIsNotAlone {
    private Example08WhenTheAnswerIsNotAlone() {}

    public static void main(String[] args) {
        Money a = Money.of("USD", "-1000.00");
        Money b = Money.of("USD", "600.00");
        GbNumber conventional = Finance.irr(List.of(a, b, b));
        GbNumber convPercent = conventional.calculate(GbNumber.Operator.MULTIPLY, GbNumber.integer(100), code -> {});
        GbPrint.print("conventional project: " + GbPrint.format(convPercent.round(2)) + "%");

        GbPrint.print("");
        Money m0 = Money.of("USD", "-1000.00");
        Money m1 = Money.of("USD", "5000.00");
        Money m2 = Money.of("USD", "-6000.00");
        // 08_when_the_answer_is_not_alone.bas:19-28 intercepts warning [2100] with `on warning goto next`.
        AtomicReference<String> warningMessage = new AtomicReference<>("");
        GbNumber r = Finance.irr(List.of(m0, m1, m2), warningMessage::set);
        GbNumber rPercent = r.calculate(GbNumber.Operator.MULTIPLY, GbNumber.integer(100), code -> {});
        GbPrint.print("two sign changes: a rate comes back (" + GbPrint.format(rPercent.round(2)) + "%)");
        GbPrint.print("and gBASIC says so:");
        GbPrint.print("  " + warningMessage.get());

        GbPrint.print("");
        GbPrint.print("npv at 100%: " + GbPrint.format(Finance.npv(GbNumber.parse("1.0"), List.of(m1, m2)).add(m0)));
        GbPrint.print("npv at 200%: " + GbPrint.format(Finance.npv(GbNumber.parse("2.0"), List.of(m1, m2)).add(m0)));

        GbPrint.print("");
        runNoRootCheck(List.of(b, b));
    }

    static void runNoRootCheck(List<Money> flows) {
        // 08_when_the_answer_is_not_alone.bas:37-43 captures GbError under `on error goto next`.
        GbError captured = null;
        try {
            Finance.irr(flows);
        } catch (GbError error) {
            captured = error;
        }
        if (captured != null) {
            GbPrint.print("all-positive flows: " + captured.getMessage());
        }
    }
}
