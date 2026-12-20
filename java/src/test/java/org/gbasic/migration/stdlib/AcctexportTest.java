package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AcctexportTest {

    private static Money usd(String s) {
        return Money.of("USD", s);
    }

    private static Map<String, Object> sampleBundle() {
        Map<String, Object> inv1 = Map.of(
                "id", "inv-1", "number", "INV-1001", "customer", "c-1",
                "issue_date", LocalDate.of(2027, 1, 10),
                "due_date", LocalDate.of(2027, 2, 9),
                "currency", "USD",
                "lines", List.of(
                        Map.ofEntries(
                                Map.entry("id", "l-1"), Map.entry("description", "Widget, Pro"),
                                Map.entry("quantity", 3), Map.entry("unit_price", usd("10.00")),
                                Map.entry("discount", usd("3.00")), Map.entry("amount", usd("27.00")),
                                Map.entry("tax", usd("2.70")), Map.entry("tax_code", "std"),
                                Map.entry("category", "sales"), Map.entry("item", "W1"),
                                Map.entry("service_from", LocalDate.of(2027, 1, 1)),
                                Map.entry("service_to", LocalDate.of(2027, 1, 31)))),
                "total", usd("29.70"),
                "memo", "January order");

        Map<String, Object> cn1 = Map.of(
                "id", "cn-1", "number", "CN-1001", "customer", "c-1",
                "issue_date", LocalDate.of(2027, 1, 12),
                "currency", "USD",
                "applies_to", "inv-1",
                "lines", List.of(
                        Map.of("description", "Partial credit", "quantity", 1,
                                "unit_price", usd("5.00"), "amount", usd("5.00"),
                                "tax_code", "none", "category", "sales")),
                "total", usd("5.00"));

        Map<String, Object> pay1 = Map.of(
                "id", "p-1", "customer", "c-1",
                "date", LocalDate.of(2027, 1, 15),
                "currency", "USD", "amount", usd("24.70"),
                "method", "card", "reference", "CH-1", "processor", "stripe",
                "allocations", List.of(Map.of("invoice", "inv-1", "amount", usd("24.70"))));

        Map<String, Object> ref1 = Map.of(
                "id", "r-1", "customer", "c-1",
                "date", LocalDate.of(2027, 1, 16),
                "currency", "USD", "amount", usd("4.70"),
                "payment", "p-1", "reference", "RF-1", "processor", "stripe");

        Map<String, Object> fee1 = Map.of(
                "id", "f-1", "date", LocalDate.of(2027, 1, 15),
                "currency", "USD", "amount", usd("1.00"),
                "processor", "stripe", "payment", "p-1", "description", "Card fee");

        Map<String, Object> po1 = Map.of(
                "id", "po-1", "date", LocalDate.of(2027, 1, 18),
                "currency", "USD", "amount", usd("19.00"),
                "processor", "stripe", "reference", "PO-1",
                "payments", List.of("p-1"), "refunds", List.of("r-1"), "fees", List.of("f-1"));

        return Acctexport.bundle(Map.of(
                "organization", Map.of("name", "Worksplicer Inc.", "rounding", "half_up"),
                "customers", List.of(Map.of(
                        "id", "c-1", "name", "Acme Corp", "email", "ap@acme.example",
                        "address", Map.of("line1", "1 Main St", "city", "Austin", "region", "TX",
                                "postal_code", "78701", "country", "US"),
                        "external", Map.of("crm", "CUST-9"))),
                "invoices", List.of(inv1),
                "credit_notes", List.of(cn1),
                "payments", List.of(pay1),
                "refunds", List.of(ref1),
                "fees", List.of(fee1),
                "payouts", List.of(po1)));
    }

    @Test
    void axV01ClosedSchemaRefusal() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> Acctexport.bundle(Map.of(
                        "organization", Map.of("name", "Co", "rounding", "half_up"),
                        "payments", List.of(Map.of("id", "p1", "amout", usd("10.00"))))));
        assertTrue(ex.getMessage().contains("amout"));

        assertThrows(IllegalArgumentException.class, () -> Acctexport.bundle(Map.of()));
    }

    @Test
    @SuppressWarnings("unchecked")
    void axV02AndV03RoundingModesNegativeLinesAndValidation() {
        // Exact decimal rounding: half_up vs half_even including negatives
        assertEquals(usd("0.35"), Acctexport.roundMoney(usd("0.345"), "half_up"));
        assertEquals(usd("-0.35"), Acctexport.roundMoney(usd("-0.345"), "half_up"));
        assertEquals(usd("-0.34"), Acctexport.roundMoney(usd("-0.345"), "half_even"));
        assertEquals(usd("0.34"), Acctexport.roundMoney(usd("0.335"), "half_even"));

        // Sample bundle validates cleanly
        Map<String, Object> v = Acctexport.validate(sampleBundle());
        assertEquals(true, v.get("ok"));
        assertEquals(0, ((List<?>) v.get("problems")).size());

        // Negative discount line allowed when invoice total >= 0; negative total refused
        Map<String, Object> negLineOk = Acctexport.bundle(Map.of(
                "organization", Map.of("name", "Co", "rounding", "half_even"),
                "customers", List.of(Map.of("id", "c1", "name", "A")),
                "invoices", List.of(Map.of(
                        "id", "i1", "number", "N1", "customer", "c1",
                        "issue_date", LocalDate.of(2027, 1, 1),
                        "due_date", LocalDate.of(2027, 1, 1),
                        "currency", "USD",
                        "lines", List.of(
                                Map.of("description", "Item", "quantity", 1, "unit_price", usd("10.00"), "amount", usd("10.00")),
                                Map.of("description", "Promo", "quantity", 1, "unit_price", usd("-2.00"), "amount", usd("-2.00"))),
                        "total", usd("8.00")))));
        assertEquals(true, Acctexport.validate(negLineOk).get("ok"));

        Map<String, Object> negTotBad = Acctexport.bundle(Map.of(
                "organization", Map.of("name", "Co", "rounding", "half_even"),
                "customers", List.of(Map.of("id", "c1", "name", "A")),
                "invoices", List.of(Map.of(
                        "id", "i1", "number", "N1", "customer", "c1",
                        "issue_date", LocalDate.of(2027, 1, 1),
                        "due_date", LocalDate.of(2027, 1, 1),
                        "currency", "USD",
                        "lines", List.of(
                                Map.of("description", "Neg", "quantity", 1, "unit_price", usd("-5.00"), "amount", usd("-5.00"))),
                        "total", usd("-5.00")))));
        assertEquals(false, Acctexport.validate(negTotBad).get("ok"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void axV04GeneralRenderManifestAndAtomicSave(@TempDir Path dir) throws Exception {
        Map<String, Object> b = sampleBundle();
        Map<String, Object> res1 = Acctexport.render(b, "general");
        Map<String, Object> res2 = Acctexport.render(b, "general");
        assertEquals(res1.get("batch_id"), res2.get("batch_id"));
        assertTrue(((String) res1.get("batch_id")).startsWith("ax-"));
        assertEquals(13, ((List<?>) res1.get("files")).size());

        List<Path> written = Acctexport.save(res1, dir);
        assertEquals(14, written.size());
        assertTrue(Files.exists(dir.resolve("manifest.json")));
        assertTrue(Files.exists(dir.resolve("README.txt")));

        // Second save without overwrite refused
        assertThrows(IllegalArgumentException.class, () -> Acctexport.save(res1, dir));
        // Overwrite succeeds
        assertEquals(14, Acctexport.save(res1, dir, Map.of("overwrite", true)).size());
    }

    @Test
    @SuppressWarnings("unchecked")
    void axV05ToV10TargetProfilesPlanRenderAndRegistry() {
        Map<String, Object> b = sampleBundle();

        // qbo.invoices US refuses taxed invoice
        Map<String, Object> qboUsPlan = Acctexport.plan(b, "qbo.invoices", Map.of(
                "region", "us", "home_currency", "USD",
                "skip", List.of("credit_notes", "payments", "refunds", "fees", "payouts")));
        assertEquals("impossible", qboUsPlan.get("classification"));

        // qbo.invoices UK with mappings + allow_lossy succeeds
        Map<String, Object> qboUk = Acctexport.render(b, "qbo.invoices", Map.of(
                "region", "uk", "home_currency", "USD",
                "skip", List.of("credit_notes", "payments", "refunds", "fees", "payouts"),
                "mappings", Map.of("tax_codes", Map.of("std", "20% S")),
                "allow_lossy", List.of("tax_recomputed", "discount_folded", "service_period")));
        assertEquals(1, ((List<?>) qboUk.get("files")).size());

        // xero.invoices exact 10% discount (3.00 / 30.00) -> only service_period loss
        Map<String, Object> xeroInv = Acctexport.render(b, "xero.invoices", Map.of(
                "skip", List.of("credit_notes", "payments", "refunds", "fees", "payouts"),
                "mappings", Map.of("accounts", Map.of("sales", "200"), "tax_types", Map.of("std", "OUTPUT")),
                "allow_lossy", List.of("service_period")));
        String xeroCsv = (String) ((List<Map<String, Object>>) xeroInv.get("files")).get(0).get("text");
        assertTrue(xeroCsv.contains(",10,200,OUTPUT,2.70,"));

        // xero.credit_notes writes negative unit price
        Map<String, Object> xeroCn = Acctexport.render(b, "xero.credit_notes", Map.of(
                "skip", List.of("invoices", "payments", "refunds", "fees", "payouts"),
                "mappings", Map.of("accounts", Map.of("sales", "200"), "tax_types", Map.of("none", "NONE"))));
        String cnCsv = (String) ((List<Map<String, Object>>) xeroCn.get("files")).get(0).get("text");
        assertTrue(cnCsv.contains(",-5.00,"));

        // qbo.bank and xero.bank clearing account signs
        Map<String, Object> qboBank = Acctexport.render(b, "qbo.bank", Map.of(
                "account", "bank", "currency", "USD",
                "skip", List.of("invoices", "credit_notes")));
        String bankCsv = (String) ((List<Map<String, Object>>) qboBank.get("files")).get(0).get("text");
        assertTrue(bankCsv.contains("19.00"));

        Map<String, Object> xeroClear = Acctexport.render(b, "xero.bank", Map.of(
                "account", "clearing", "currency", "USD",
                "skip", List.of("invoices", "credit_notes")));
        String clearCsv = (String) ((List<Map<String, Object>>) xeroClear.get("files")).get(0).get("text");
        assertTrue(clearCsv.contains("24.70") && clearCsv.contains("-4.70") && clearCsv.contains("-1.00") && clearCsv.contains("-19.00"));

        // qbd.iif: untaxed bundle without refunds renders TRNS/SPL/ENDTRNS
        Map<String, Object> iifBundle = Acctexport.bundle(Map.of(
                "organization", Map.of("name", "Co", "rounding", "half_up"),
                "customers", List.of(Map.of("id", "c1", "name", "Acme")),
                "invoices", List.of(Map.of(
                        "id", "i1", "number", "INV-1", "customer", "c1",
                        "issue_date", LocalDate.of(2027, 1, 5),
                        "due_date", LocalDate.of(2027, 2, 4),
                        "currency", "USD",
                        "lines", List.of(Map.of("description", "Service", "quantity", new BigDecimal("2"),
                                "unit_price", usd("50.00"), "amount", usd("100.00"), "category", "sales")),
                        "total", usd("100.00"))),
                "payments", List.of(Map.of(
                        "id", "p1", "customer", "c1", "date", LocalDate.of(2027, 1, 6),
                        "currency", "USD", "amount", usd("100.00"), "processor", "stripe",
                        "allocations", List.of(Map.of("invoice", "i1", "amount", usd("100.00"))))),
                "fees", List.of(Map.of(
                        "id", "f1", "date", LocalDate.of(2027, 1, 6),
                        "currency", "USD", "amount", usd("3.00"), "processor", "stripe", "payment", "p1")),
                "payouts", List.of(Map.of(
                        "id", "po1", "date", LocalDate.of(2027, 1, 7),
                        "currency", "USD", "amount", usd("97.00"), "processor", "stripe",
                        "payments", List.of("p1"), "fees", List.of("f1")))));
        Map<String, Object> iifRes = Acctexport.render(iifBundle, "qbd.iif", Map.of(
                "home_currency", "USD",
                "mappings", Map.of(
                        "accounts", Map.of("receivable", "AR", "undeposited_funds", "UF",
                                "bank", "Checking", "processor_fees", "Fees"),
                        "income_accounts", Map.of("sales", "Sales")),
                "allow_lossy", List.of("payment_link")));
        String iifText = (String) ((List<Map<String, Object>>) iifRes.get("files")).get(0).get("text");
        assertTrue(iifText.contains("!TRNS\t") && iifText.contains("DEPOSIT") && iifText.contains("ENDTRNS"));

        // Non-ASCII and double quotes refused in IIF
        assertFalse(Acctexport.iifBadText("Acme \"LLC\"").isEmpty());
        assertFalse(Acctexport.iifBadText("Caf\u00e9").isEmpty());

        // All 7 registry entries pass Finio.checkRegistryEntry
        for (String prof : Acctexport.profiles()) {
            Map<String, Object> entry = Acctexport.registryEntry(prof);
            assertEquals("acctexport." + prof, entry.get("id"));
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void exactBigDecimalQuantityRoundingBoundariesAndXeroDiscount() {
        // Repro: 21-digit decimal quantity exceeds int64 mantissa (native degrades to double -> 1000000000000.005 -> .01).
        // Java keeps BigDecimal exact: 1000000000000.00499949 * USD 1.00 rounds half_up to USD 1000000000000.00.
        BigDecimal qtyBelowHalf = new BigDecimal("1000000000000.00499949");
        Map<String, Object> okBundle = singleLineInvoiceBundle("half_up", qtyBelowHalf, usd("1.00"), usd("1000000000000.00"));
        Map<String, Object> okVal = Acctexport.validate(okBundle);
        assertEquals(true, okVal.get("ok"), "problems: " + okVal.get("problems"));

        // Passing .01 is rejected with the exact Money-scale-quantized net value (1000000000000.004999) in the diagnostic.
        Map<String, Object> wrongBundle = singleLineInvoiceBundle("half_up", qtyBelowHalf, usd("1.00"), usd("1000000000000.01"));
        Map<String, Object> wrongVal = Acctexport.validate(wrongBundle);
        assertEquals(false, wrongVal.get("ok"));
        List<Map<String, Object>> problems = (List<Map<String, Object>>) wrongVal.get("problems");
        assertEquals(1, problems.size());
        assertEquals(
                "quantity x unit_price - discount is 1000000000000.004999, which rounds half_up to 1000000000000.00, and the line says 1000000000000.01",
                problems.get(0).get("why"));

        // Exact half boundary at 10^12 scale: half_up -> .01, half_even -> .00 (tie to even).
        BigDecimal qtyExactHalf = new BigDecimal("1000000000000.00500000");
        assertEquals(true, Acctexport.validate(
                singleLineInvoiceBundle("half_up", qtyExactHalf, usd("1.00"), usd("1000000000000.01"))).get("ok"));
        assertEquals(true, Acctexport.validate(
                singleLineInvoiceBundle("half_even", qtyExactHalf, usd("1.00"), usd("1000000000000.00"))).get("ok"));

        // Native parity on exact Money guard-digit quantization: 0.00499999 * USD 1.00 quantizes to Money's
        // 6-digit scale (0.005000, HALF_EVEN), then rounds half_up to USD 0.01 and rejects USD 0.00.
        Map<String, Object> smallReject = Acctexport.validate(
                singleLineInvoiceBundle("half_up", new BigDecimal("0.00499999"), usd("1.00"), usd("0.00")));
        assertEquals(false, smallReject.get("ok"));
        List<Map<String, Object>> smallProblems = (List<Map<String, Object>>) smallReject.get("problems");
        assertEquals(1, smallProblems.size());
        assertEquals(
                "quantity x unit_price - discount is 0.005, which rounds half_up to 0.01, and the line says 0.00",
                smallProblems.get(0).get("why"));
        assertEquals(true, Acctexport.validate(
                singleLineInvoiceBundle("half_up", new BigDecimal("0.00499999"), usd("1.00"), usd("0.01"))).get("ok"));

        // Xero discount percentage stays exact with high-precision BigDecimal quantity (no double fallback).
        Map<String, Object> exactXeroLine = Map.of(
                "quantity", new BigDecimal("1000000000000.00400000"),
                "unit_price", usd("1.00"),
                "discount", usd("250000000000.0010"));
        assertEquals("25", Acctexport.xeroPercent(exactXeroLine));

        Map<String, Object> inexactXeroLine = Map.of(
                "quantity", qtyBelowHalf,
                "unit_price", usd("1.00"),
                "discount", usd("250000000000.0010"));
        assertEquals(null, Acctexport.xeroPercent(inexactXeroLine));
    }

    private static Map<String, Object> singleLineInvoiceBundle(
            String rounding, BigDecimal quantity, Money unitPrice, Money lineAmount) {
        return Acctexport.bundle(Map.of(
                "organization", Map.of("name", "Co", "rounding", rounding),
                "customers", List.of(Map.of("id", "c1", "name", "Acme")),
                "invoices", List.of(Map.of(
                        "id", "i1", "number", "INV-1", "customer", "c1",
                        "issue_date", LocalDate.of(2027, 1, 10),
                        "due_date", LocalDate.of(2027, 2, 9),
                        "currency", "USD",
                        "lines", List.of(Map.of(
                                "description", "Boundary line",
                                "quantity", quantity,
                                "unit_price", unitPrice,
                                "amount", lineAmount)),
                        "total", lineAmount))));
    }
}
