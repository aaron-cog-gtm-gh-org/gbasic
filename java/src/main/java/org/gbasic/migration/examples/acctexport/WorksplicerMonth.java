package org.gbasic.migration.examples.acctexport;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Acctexport;

/**
 * Port of {@code examples/acctexport/worksplicer_month.bas}.
 */
public final class WorksplicerMonth {
    private WorksplicerMonth() {}

    public static void main(String[] args) {
        try {
            run(args);
        } catch (GbRuntimeException error) {
            GbPrint.print(System.err, error.diagnostic());
            System.exit(1);
        }
    }

    @SuppressWarnings("unchecked")
    static void run(String[] args) {
        GbDateTime jan1 = GbDateTime.parseCivil("2027-01-01");
        GbDateTime jan31 = GbDateTime.parseCivil("2027-01-31");
        GbDateTime feb1 = GbDateTime.parseCivil("2027-02-01");
        GbDateTime feb3 = GbDateTime.parseCivil("2027-02-03");
        GbDateTime feb5 = GbDateTime.parseCivil("2027-02-05");
        Money price = Money.of("USD", "49.00");
        GbNumber seats = GbNumber.integer(3);
        Money amount = Money.of("USD", "147.00");
        Money feeAmt = Money.of("USD", "4.56");
        Money net = Money.of("USD", "142.44");

        Map<String, Object> b = Acctexport.bundle(rec(
                "organization", rec("name", "Worksplicer Inc.", "rounding", "half_up"),
                "customers", List.of(rec(
                        "id", "cus_1001",
                        "name", "\u0141\u00f3d\u017a Print House",
                        "email", "ap@lodzprint.example",
                        "address", rec(
                                "line1", "ul. Piotrkowska 1",
                                "city", "\u0141\u00f3d\u017a",
                                "postal_code", "90-001",
                                "country", "PL"))),
                "invoices", List.of(rec(
                        "id", "inv_2027_0001",
                        "number", "WS-2027-0001",
                        "customer", "cus_1001",
                        "issue_date", feb1,
                        "due_date", feb1,
                        "currency", "USD",
                        "total", amount,
                        "memo", "Team plan, January 2027",
                        "lines", List.of(rec(
                                "id", "li_1",
                                "description", "Team plan, per seat\nJanuary 2027",
                                "quantity", seats,
                                "unit_price", price,
                                "amount", amount,
                                "category", "subscriptions",
                                "item", "TEAM-SEAT",
                                "service_from", jan1,
                                "service_to", jan31)),
                        "external", rec("billing_system", "sub_77"))),
                "payments", List.of(rec(
                        "id", "pay_9001",
                        "customer", "cus_1001",
                        "date", feb3,
                        "currency", "USD",
                        "amount", amount,
                        "method", "card",
                        "reference", "ch_3Q",
                        "processor", "Stripe",
                        "allocations", List.of(rec("invoice", "inv_2027_0001", "amount", amount)))),
                "fees", List.of(rec(
                        "id", "fee_9001",
                        "date", feb3,
                        "currency", "USD",
                        "amount", feeAmt,
                        "processor", "Stripe",
                        "payment", "pay_9001",
                        "description", "card processing fee")),
                "payouts", List.of(rec(
                        "id", "po_501",
                        "date", feb5,
                        "currency", "USD",
                        "amount", net,
                        "processor", "Stripe",
                        "reference", "po_1Q",
                        "payments", List.of("pay_9001"),
                        "fees", List.of("fee_9001")))));

        Map<String, Object> v = Acctexport.validate(b);
        GbPrint.print("valid: " + GbPrint.format(v.get("ok")));

        Map<String, Object> r = Acctexport.render(b, "general", rec("batch_id", "worksplicer-2027-02"));
        List<Map<String, Object>> rFiles = (List<Map<String, Object>>) r.get("files");
        GbPrint.print("general: batch " + r.get("batch_id") + ", " + rFiles.size() + " files");
        Map<String, Object> rManifest = (Map<String, Object>) r.get("manifest");
        for (Map<String, Object> f : (List<Map<String, Object>>) rManifest.get("files")) {
            GbPrint.print("  " + f.get("name") + "  rows " + GbPrint.format(f.get("rows"))
                    + "  sha256 " + GbText.left(String.valueOf(f.get("sha256")), 12));
        }
        for (Map<String, Object> t : (List<Map<String, Object>>) rManifest.get("totals")) {
            GbPrint.print("  total " + t.get("type") + " " + t.get("currency") + " " + t.get("amount"));
        }

        try {
            Acctexport.render(b, "xero.invoices", rec("skip", List.of("payments", "fees", "payouts")));
        } catch (RuntimeException ex) {
            GbPrint.print("xero without mappings: " + GbText.left(ex.getMessage(), 95) + "...");
        }

        Map<String, Object> x = Acctexport.render(b, "xero.invoices", rec(
                "skip", List.of("payments", "fees", "payouts"),
                "mappings", rec(
                        "accounts", rec("subscriptions", "200"),
                        "tax_types", rec("none", "Tax Exempt (0%)")),
                "allow_lossy", List.of("service_period")));
        List<Map<String, Object>> xFiles = (List<Map<String, Object>>) x.get("files");
        Map<String, Object> xManifest = (Map<String, Object>) x.get("manifest");
        List<?> xLosses = (List<?>) xManifest.get("accepted_losses");
        GbPrint.print("xero: " + xFiles.get(0).get("name") + ", accepted losses: " + xLosses.size());

        Map<String, Object> s = Acctexport.render(b, "xero.bank", rec(
                "account", "bank", "currency", "USD", "skip", List.of("invoices")));
        List<Map<String, Object>> sFiles = (List<Map<String, Object>>) s.get("files");
        GbPrint.print("bank statement:");
        GbPrint.print(sFiles.get(0).get("text"));

        if (args != null && args.length > 0) {
            List<Path> paths = Acctexport.save(r, args[0]);
            GbPrint.print("wrote " + paths.size() + " files to " + args[0]);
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
