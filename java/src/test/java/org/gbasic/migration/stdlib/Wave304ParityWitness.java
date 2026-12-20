package org.gbasic.migration.stdlib;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;

/**
 * CLI witness for side-by-side native vs Java parity diffs on {@link FinioAll} and {@link Credit}.
 */
public final class Wave304ParityWitness {
    private Wave304ParityWitness() {}

    public static void main(String[] args) {
        if (args.length == 0) {
            throw new IllegalArgumentException("mode required: finio_all | credit_repro | credit_summary");
        }
        switch (args[0]) {
            case "finio_all" -> runFinioAll();
            case "credit_repro" -> runCreditRepro();
            case "credit_summary" -> runCreditSummary();
            default -> throw new IllegalArgumentException("unknown mode: " + args[0]);
        }
    }

    private static void runFinioAll() {
        GbPrint.print("ids=" + String.join(",", FinioAll.ids()));
        GbPrint.print("count=" + FinioAll.adapters().size());
        Finio.Registry reg = FinioAll.registry();
        for (String id : FinioAll.ids()) {
            GbPrint.print("found=" + Finio.findAdapter(reg, id).id());
        }
    }

    private static void runCreditRepro() {
        GbDateTime a = GbDateTime.parseCivil("2026-01-05");
        GbDateTime b = GbDateTime.parseCivil("2026-03-25");
        Map<String, Object> pfSpec = new LinkedHashMap<>();
        pfSpec.put("from", a);
        pfSpec.put("to", b);
        pfSpec.put("currency", "USD");
        pfSpec.put("median", GbNumber.integer(20000));
        pfSpec.put("sigma", GbNumber.parse("0.4"));
        pfSpec.put("terms", List.of(GbNumber.integer(36)));
        List<Map<String, Object>> specs = Fake.portfolio(101, 12, pfSpec);

        List<Map<String, Object>> book = new ArrayList<>();
        for (Map<String, Object> s : specs) {
            Map<String, Object> loanSpec = new LinkedHashMap<>();
            loanSpec.put("principal", s.get("principal"));
            Object rawRate = s.get("rate");
            loanSpec.put("rate", rawRate instanceof GbNumber ? rawRate : GbNumber.parse(rawRate.toString()));
            loanSpec.put("term", s.get("term"));
            loanSpec.put("opened", s.get("opened"));
            loanSpec.put("basis", "amortized");
            loanSpec.put("waterfall", "fees_interest_principal");
            loanSpec.put("day_count", "30/360");
            Map<String, Object> l = Lending.loan(loanSpec);
            Money pmt = Lending.payment(l);
            GbDateTime opened = (GbDateTime) l.get("opened");
            List<Map<String, Object>> evs = new ArrayList<>();
            for (int k = 1; k <= 6; k++) {
                Map<String, Object> ev = new LinkedHashMap<>();
                ev.put("on", opened.plus(GbDuration.fromTotals(k, 0)));
                ev.put("kind", "payment");
                ev.put("amount", pmt);
                evs.add(ev);
            }
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("id", s.get("id"));
            entry.put("loan", l);
            entry.put("events", evs);
            book.add(entry);
        }

        List<GbDateTime> obs = new ArrayList<>();
        GbDateTime anchor = GbDateTime.parseCivil("2026-01-01");
        for (int k = 0; k <= 15; k++) {
            obs.add(anchor.plus(GbDuration.fromTotals(k, 0)));
        }
        for (Map<String, Object> r : Credit.observe(book, obs, "mba")) {
            GbPrint.print(GbPrint.format(r.get("id")) + "|" + GbPrint.format(r.get("as_of"))
                    + "|" + GbPrint.format(r.get("status")) + "|" + ((Money) r.get("balance")).text(2));
        }
        GbPrint.print(GbPrint.format(Fake.sample(4242, 20, 4)));
    }

    private static void runCreditSummary() {
        GbDateTime o = GbDateTime.parseCivil("2026-01-01");
        GbDateTime t1 = GbDateTime.parseCivil("2026-03-01");
        GbDateTime t2 = GbDateTime.parseCivil("2026-04-01");
        GbDateTime t3 = GbDateTime.parseCivil("2026-05-01");
        List<Map<String, Object>> tbl = List.of(
                row("A", o, t1, "current", "1000.00", null),
                row("A", o, t2, "dpd_30", "1000.00", null),
                row("B", o, t1, "dpd_30", "900.00", null),
                row("B", o, t2, "charged_off", "900.00", null),
                row("B", o, t3, "charged_off", "900.00", "250.00"),
                row("C", o, t1, "current", "500.00", null),
                row("C", o, t2, "paid_off", "0.00", null),
                row("D", o, t1, "dpd_60", "700.00", null));
        Map<String, Object> m = Credit.migration(tbl, t1, t2);
        Map<String, Object> r = Credit.rollRates(tbl, t1, t2);
        Map<String, Object> v = Credit.vintage(tbl, Map.of("basis", "outstanding", "cohort_by", "quarter"));
        Map<String, Object> l = Credit.losses(tbl, Map.of("cohort_by", "quarter"));
        GbPrint.print("migration=" + GbPrint.format(m.get("total")) + "/" + GbPrint.format(m.get("observed")) + "/" + GbPrint.format(m.get("entered")));
        @SuppressWarnings("unchecked")
        Map<String, Object> unobs = (Map<String, Object>) r.get("unobserved");
        GbPrint.print("unobs_dpd60=" + GbPrint.format(unobs.get("dpd_60")) + " unobs_dpd90=" + GbPrint.format(unobs.get("dpd_90")));
        GbPrint.print("vintage_cohorts=" + GbPrint.format(v.get("cohorts")));
        @SuppressWarnings("unchecked")
        Map<String, Map<String, Object>> byCohort = (Map<String, Map<String, Object>>) l.get("by_cohort");
        Map<String, Object> q1 = byCohort.get("2026-Q1");
        GbPrint.print("losses=" + GbPrint.format(l.get("count")) + "|" + GbPrint.format(q1.get("gross"))
                + "|" + GbPrint.format(q1.get("recoveries")) + "|" + GbPrint.format(q1.get("net")));
    }

    private static Map<String, Object> row(String id, GbDateTime opened, GbDateTime asOf, String status, String bal, String rec) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", id);
        r.put("opened", opened);
        r.put("as_of", asOf);
        r.put("status", status);
        r.put("balance", Money.of("USD", bal));
        if (rec != null) {
            r.put("recovery", Money.of("USD", rec));
        }
        return r;
    }
}
