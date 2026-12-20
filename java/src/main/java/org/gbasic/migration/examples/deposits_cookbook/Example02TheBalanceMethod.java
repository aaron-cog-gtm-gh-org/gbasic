package org.gbasic.migration.examples.deposits_cookbook;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Deposits;

/** Converted from examples/deposits_cookbook/02_the_balance_method.bas. */
public final class Example02TheBalanceMethod {
    private Example02TheBalanceMethod() {}

    public static void main(String[] args) {
        GbDateTime eom = GbDateTime.parseCivil("2026-01-31");
        GbDateTime mid = GbDateTime.parseCivil("2026-01-21");
        Money big = Money.of("USD", "9000.00");

        Map<String, Object> daily = acct("daily");
        Map<String, Object> average = acct("average_daily");
        Map<String, Object> lowest = acct("minimum");

        Map<String, Object> withdrawal = new LinkedHashMap<>();
        withdrawal.put("on", mid);
        withdrawal.put("kind", "withdrawal");
        withdrawal.put("amount", big);
        List<Map<String, Object>> events = List.of(withdrawal);

        Map<String, Object> d = Deposits.apply(daily, events, eom);
        Map<String, Object> a = Deposits.apply(average, events, eom);
        Map<String, Object> n = Deposits.apply(lowest, events, eom);

        Money dCredited = (Money) d.get("credited");
        Money aCredited = (Money) a.get("credited");
        Money nCredited = (Money) n.get("credited");

        GbPrint.print("10,000 held for 20 days, then 9,000 withdrawn:");
        GbPrint.print("  daily          " + GbPrint.format(dCredited));
        GbPrint.print("  average_daily  " + GbPrint.format(aCredited));
        GbPrint.print("  minimum        " + GbPrint.format(nCredited));
        GbPrint.print("");
        GbNumber ratio = GbNumber.parse(GbPrint.format(dCredited))
                .divide(GbNumber.parse(GbPrint.format(nCredited)))
                .round(1);
        GbPrint.print("minimum pays " + GbPrint.format(ratio) + " times less on identical activity.");

        GbPrint.print("");
        GbPrint.print("daily and average_daily are equal here: " + GbPrint.format(dCredited.compareTo(aCredited) == 0));
        GbPrint.print("  not a coincidence — simple interest is linear in the balance.");

        Map<String, Object> q = Deposits.apply(daily, List.of(), eom);
        Map<String, Object> r = Deposits.apply(lowest, List.of(), eom);
        Money qCredited = (Money) q.get("credited");
        Money rCredited = (Money) r.get("credited");
        GbPrint.print("");
        GbPrint.print("with no activity at all, daily and minimum agree: " + GbPrint.format(qCredited.compareTo(rCredited) == 0));
    }

    private static Map<String, Object> acct(String method) {
        Map<String, Object> spec = new LinkedHashMap<>();
        spec.put("opened", GbDateTime.parseCivil("2026-01-01"));
        spec.put("balance", Money.of("USD", "10000.00"));
        spec.put("rate", GbNumber.parse("0.05"));
        spec.put("day_count", "actual/365");
        spec.put("balance_method", method);
        spec.put("crediting", GbNumber.integer(30));
        return Deposits.account(spec);
    }
}
