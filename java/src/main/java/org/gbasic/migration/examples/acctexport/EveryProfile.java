package org.gbasic.migration.examples.acctexport;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Acctexport;

/**
 * Port of {@code examples/acctexport/every_profile.bas}.
 */
public final class EveryProfile {
    private EveryProfile() {}

    public static Map<String, Object> month() {
        GbDateTime feb1 = GbDateTime.parseCivil("2027-02-01");
        GbDateTime feb15 = GbDateTime.parseCivil("2027-02-15");
        GbDateTime feb3 = GbDateTime.parseCivil("2027-02-03");
        GbDateTime feb5 = GbDateTime.parseCivil("2027-02-05");

        Map<String, Object> spec = new LinkedHashMap<>();
        spec.put("organization", rec("name", "Worksplicer Inc.", "rounding", "half_up"));
        spec.put("customers", List.of(
                rec("id", "cus_1", "name", "Plain Co", "email", "ap@plain.example")));
        spec.put("invoices", List.of(
                rec("id", "inv_1", "number", "WS-1", "customer", "cus_1",
                        "issue_date", feb1, "due_date", feb15,
                        "currency", "USD", "total", Money.of("USD", "120.00"),
                        "lines", List.of(rec(
                                "description", "Team plan, 2 seats",
                                "quantity", GbNumber.integer(2),
                                "unit_price", Money.of("USD", "60.00"),
                                "amount", Money.of("USD", "120.00"),
                                "category", "subscriptions")))));
        spec.put("payments", List.of(
                rec("id", "pay_1", "customer", "cus_1", "date", feb3,
                        "currency", "USD", "amount", Money.of("USD", "120.00"),
                        "processor", "Stripe", "reference", "ch_1",
                        "allocations", List.of(rec("invoice", "inv_1", "amount", Money.of("USD", "120.00"))))));
        spec.put("fees", List.of(
                rec("id", "fee_1", "date", feb3, "currency", "USD",
                        "amount", Money.of("USD", "3.78"), "processor", "Stripe", "payment", "pay_1")));
        spec.put("payouts", List.of(
                rec("id", "po_1", "date", feb5, "currency", "USD",
                        "amount", Money.of("USD", "116.22"), "processor", "Stripe",
                        "reference", "po_X", "payments", List.of("pay_1"), "fees", List.of("fee_1"))));
        return Acctexport.bundle(spec);
    }

    @SuppressWarnings("unchecked")
    public static void main(String[] args) {
        Map<String, Object> b = month();

        Map<String, Object> p = Acctexport.plan(b, "qbo.invoices",
                rec("region", "us", "home_currency", "USD"));
        GbPrint.print("qbo.invoices: " + p.get("classification"));
        for (Map<String, Object> u : (List<Map<String, Object>>) p.get("unsupported")) {
            GbPrint.print("  not carried: " + u.get("type") + " "
                    + GbText.join((List<?>) u.get("ids"), ", "));
        }

        Map<String, Object> q = Acctexport.render(b, "qbo.invoices",
                rec("region", "us", "home_currency", "USD",
                        "skip", List.of("payments", "fees", "payouts")));
        List<Map<String, Object>> qFiles = (List<Map<String, Object>>) q.get("files");
        GbPrint.print(qFiles.get(0).get("text"));
        Map<String, Object> qManifest = (Map<String, Object>) q.get("manifest");
        List<Map<String, Object>> qSkipped = (List<Map<String, Object>>) qManifest.get("skipped");
        GbPrint.print("skipped: " + qSkipped.get(0).get("type"));

        Map<String, Object> c = Acctexport.render(b, "qbo.bank",
                rec("account", "clearing", "currency", "USD", "skip", List.of("invoices")));
        List<Map<String, Object>> cFiles = (List<Map<String, Object>>) c.get("files");
        GbPrint.print(cFiles.get(0).get("text"));

        Map<String, Object> i = Acctexport.render(b, "qbd.iif",
                rec("home_currency", "USD",
                        "mappings", rec(
                                "accounts", rec(
                                        "receivable", "Accounts Receivable",
                                        "undeposited_funds", "Undeposited Funds",
                                        "bank", "Checking",
                                        "processor_fees", "Merchant Fees"),
                                "income_accounts", rec("subscriptions", "Subscription Income")),
                        "allow_lossy", List.of("payment_link")));
        Map<String, Object> iManifest = (Map<String, Object>) i.get("manifest");
        List<Map<String, Object>> iFiles = (List<Map<String, Object>>) iManifest.get("files");
        List<Map<String, Object>> iLosses = (List<Map<String, Object>>) iManifest.get("accepted_losses");
        GbPrint.print("iif: " + GbPrint.format(iFiles.get(0).get("rows"))
                + " records, losses accepted: " + iLosses.get(0).get("kind"));

        try {
            Acctexport.render(b, "qbd.iif", rec("home_currency", "USD"));
        } catch (RuntimeException ex) {
            GbPrint.print("refused: " + GbText.left(ex.getMessage(), 80) + "...");
        }
    }

    private static Map<String, Object> rec(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }
}
