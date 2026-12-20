package org.gbasic.migration.examples.deposits_cookbook;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Deposits;

/** Converted from examples/deposits_cookbook/01_a_savings_account.bas. */
public final class Example01ASavingsAccount {
    private Example01ASavingsAccount() {}

    public static void main(String[] args) {
        GbDateTime opened = GbDateTime.parseCivil("2026-01-01");
        Money balance = Money.of("USD", "10000.00");

        Map<String, Object> spec = new LinkedHashMap<>();
        spec.put("opened", opened);
        spec.put("balance", balance);
        spec.put("rate", GbNumber.parse("0.05"));
        spec.put("day_count", "actual/365");
        spec.put("balance_method", "daily");
        spec.put("crediting", GbNumber.integer(30));
        Map<String, Object> acct = Deposits.account(spec);

        GbDateTime yearEnd = GbDateTime.parseCivil("2026-12-31");
        Map<String, Object> st = Deposits.apply(acct, List.of(), yearEnd);

        Money stBalance = (Money) st.get("balance");
        Money stCredited = (Money) st.get("credited");
        Money stAccrued = (Money) st.get("accrued");
        Money stAvailable = (Money) st.get("available");
        GbDateTime lastCredited = (GbDateTime) st.get("last_credited");

        GbPrint.print("opening balance:     " + GbPrint.format(acct.get("balance")));
        GbPrint.print("credited over 2026:  " + GbPrint.format(stCredited));
        GbPrint.print("closing balance:     " + GbPrint.format(stBalance));
        GbPrint.print("");
        GbPrint.print("last crediting date: " + ymd(lastCredited));
        GbPrint.print("  earned since then, not yet paid: " + GbPrint.format(stAccrued));
        GbPrint.print("available today:     " + GbPrint.format(stAvailable));
        GbPrint.print("  which is balance + accrued: " + GbPrint.format(stAvailable.compareTo(stBalance.add(stAccrued)) == 0));

        Money simple = Money.of("USD", "500.00");
        GbPrint.print("");
        GbPrint.print("simple interest would be:  " + GbPrint.format(simple));
        GbPrint.print("credited interest was:     " + GbPrint.format(stCredited));
        GbPrint.print("compounding is worth:      " + GbPrint.format(stCredited.subtract(simple)));

        GbDateTime mar = GbDateTime.parseCivil("2026-03-01");
        GbDateTime sep = GbDateTime.parseCivil("2026-09-01");
        Money paycheck = Money.of("USD", "2500.00");
        Money rent = Money.of("USD", "1800.00");
        Map<String, Object> active = Deposits.apply(
                acct,
                List.of(
                        event(mar, "deposit", paycheck),
                        event(sep, "withdrawal", rent)),
                yearEnd);
        Money activeBalance = (Money) active.get("balance");
        Money activeCredited = (Money) active.get("credited");
        GbPrint.print("");
        GbPrint.print("with a 2,500 deposit in March and an 1,800 withdrawal in September:");
        GbPrint.print("  closing balance:  " + GbPrint.format(activeBalance));
        GbPrint.print("  interest credited " + GbPrint.format(activeCredited));
        GbPrint.print("  more than idle:   " + GbPrint.format(activeCredited.compareTo(stCredited) > 0));
    }

    private static Map<String, Object> event(GbDateTime on, String kind, Money amount) {
        Map<String, Object> e = new LinkedHashMap<>();
        e.put("on", on);
        e.put("kind", kind);
        e.put("amount", amount);
        return e;
    }

    static String ymd(GbDateTime d) {
        return d.value().getYear() + "-" + two(d.value().getMonthValue()) + "-" + two(d.value().getDayOfMonth());
    }

    static String two(int n) {
        if (n < 10) {
            return "0" + n;
        }
        return Integer.toString(n);
    }
}
