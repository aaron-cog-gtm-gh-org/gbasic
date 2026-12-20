package org.gbasic.migration.examples.deposits_cookbook;

import java.util.LinkedHashMap;
import java.util.Map;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Deposits;

/** Converted from examples/deposits_cookbook/04_certificates.bas. */
public final class Example04Certificates {
    private Example04Certificates() {}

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
        spec.put("term_days", GbNumber.integer(365));
        spec.put("penalty_days", GbNumber.integer(90));
        Map<String, Object> cd = Deposits.certificate(spec);

        GbPrint.print("a 365-day certificate with a 90-day penalty");
        GbPrint.print("  matures on " + ymd((GbDateTime) Deposits.matures(cd)));

        GbDateTime early = GbDateTime.parseCivil("2026-02-01");
        Map<String, Object> r = Deposits.redeem(cd, early);
        Money rPrincipal = (Money) r.get("principal");
        Money rProceeds = (Money) r.get("proceeds");

        GbPrint.print("");
        GbPrint.print("redeemed early, on 2026-02-01:");
        GbPrint.print("  principal          " + GbPrint.format(rPrincipal));
        GbPrint.print("  interest earned    " + GbPrint.format(r.get("interest")) + "   (31 days)");
        GbPrint.print("  penalty            " + GbPrint.format(r.get("penalty")) + "  (90 days)");
        GbPrint.print("  proceeds           " + GbPrint.format(rProceeds));
        GbPrint.print("");
        GbPrint.print("  was it early?              " + GbPrint.format(r.get("early")));
        GbPrint.print("  did the penalty exceed the interest? " + GbPrint.format(r.get("principal_reduced")));
        GbPrint.print("  so the holder gets back less than they put in: ");
        GbPrint.print("    " + GbPrint.format(rProceeds.compareTo(rPrincipal) < 0));

        Map<String, Object> m = Deposits.redeem(cd, Deposits.matures(cd));
        Money mPrincipal = (Money) m.get("principal");
        Money mInterest = (Money) m.get("interest");
        Money mProceeds = (Money) m.get("proceeds");

        GbPrint.print("");
        GbPrint.print("redeemed at maturity:");
        GbPrint.print("  interest earned    " + GbPrint.format(mInterest));
        GbPrint.print("  penalty            " + GbPrint.format(m.get("penalty")));
        GbPrint.print("  proceeds           " + GbPrint.format(mProceeds));
        GbPrint.print("  was it early?      " + GbPrint.format(m.get("early")));
        GbPrint.print("  proceeds are principal plus interest: ");
        GbPrint.print("    " + GbPrint.format(mProceeds.compareTo(mPrincipal.add(mInterest)) == 0));

        GbDateTime late = GbDateTime.parseCivil("2026-10-01");
        Map<String, Object> l = Deposits.redeem(cd, late);
        Money lPrincipal = (Money) l.get("principal");
        Money lProceeds = (Money) l.get("proceeds");

        GbPrint.print("");
        GbPrint.print("redeemed early but late in the term, on 2026-10-01:");
        GbPrint.print("  interest earned    " + GbPrint.format(l.get("interest")));
        GbPrint.print("  penalty            " + GbPrint.format(l.get("penalty")));
        GbPrint.print("  proceeds           " + GbPrint.format(lProceeds));
        GbPrint.print("  principal intact?  " + GbPrint.format(lProceeds.compareTo(lPrincipal) > 0));
        GbPrint.print("  but worse than waiting: " + GbPrint.format(lProceeds.compareTo(mProceeds) < 0));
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
