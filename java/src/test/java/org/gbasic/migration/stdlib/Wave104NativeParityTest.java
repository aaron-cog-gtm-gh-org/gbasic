package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Exact byte-for-byte parity assertions pinned against native {@code ./gbasic}
 * execution of all 5 {@code wave-1-04-finance-data-io} stdlib libraries
 * (stdout, stderr=empty, exit=0 on happy/caught paths, and exact error messages).
 */
class Wave104NativeParityTest {

    private static final Path ROOT = Path.of("..");

    private static String sha256(String text) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] dig = md.digest(text.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder(dig.length * 2);
        for (byte b : dig) {
            sb.append(Character.forDigit((b >>> 4) & 0xF, 16));
            sb.append(Character.forDigit(b & 0xF, 16));
        }
        return sb.toString();
    }

    @Test
    @SuppressWarnings("unchecked")
    void exactNativeParityAcrossAllFiveLibraries() throws Exception {
        StringBuilder out = new StringBuilder();

        // === 1. FINIO_ISO20022 ===
        out.append("ISO:ns=").append(FinioIso20022.declaredMessage("<Document xmlns=\"urn:iso:std:iso:20022:tech:xsd:camt.053.001.08\"/>")).append('\n');
        out.append("ISO:ns_none=").append(FinioIso20022.declaredMessage("<Document/>")).append('\n');
        out.append("ISO:fam=").append(FinioIso20022.isFamily("camt.053.001.08", "camt.053")).append('\n');
        out.append("ISO:digits_ok=").append(FinioIso20022.allDigits("0123456789")).append('\n');
        out.append("ISO:digits_bad=").append(FinioIso20022.allDigits("12a")).append('\n');
        out.append("ISO:dec_ok=").append(FinioIso20022.isDecimal("-12.34")).append('\n');
        out.append("ISO:dec_bad=").append(FinioIso20022.isDecimal("1.2.3")).append('\n');
        out.append("ISO:money_ok=").append(((Money) FinioIso20022.moneyOf("USD", "12.34")).text(2)).append('\n');
        out.append("ISO:money_bad=").append(FinioIso20022.moneyOf("USD", "nope") == GbPrint.Missing.UNKNOWN).append('\n');

        // === 2. FINIO_BAI2 ===
        Finio.Registry regB = Finio.registry(List.of(FinioBai2.adapter()));
        String baiText = Files.readString(ROOT.resolve("tests/finio/bai2/statement.bai"), StandardCharsets.UTF_8);
        Map<String, Object> bRec = FinioBai2.recognise(new Finio.Raw(baiText.getBytes(StandardCharsets.UTF_8)));
        out.append("BAI2:class=").append(bRec.get("classification")).append(" rev=").append(bRec.get("revision")).append(" framing=").append(bRec.get("framing")).append('\n');
        Finio.Document bDoc = Finio.readFile(regB, ROOT.resolve("tests/finio/bai2/statement.bai"), Map.of());
        List<Map<String, Object>> bIss = Finio.validate(regB, bDoc);
        List<Map<String, Object>> bRecs = (List<Map<String, Object>>) bDoc.records();
        out.append("BAI2:recs=").append(bRecs.size()).append(" iss=").append(bIss.size()).append('\n');
        Map<String, Object> tx8Fields = (Map<String, Object>) bRecs.get(8).get("fields");
        out.append("BAI2:tx8=").append(((Map<String, Object>) tx8Fields.get("text")).get("value")).append('\n');
        Finio.Document bBad = Finio.readFile(regB, ROOT.resolve("tests/finio/bai2/bad_total.bai"), Map.of());
        List<Map<String, Object>> bBIss = Finio.validate(regB, bBad);
        out.append("BAI2:bad_iss=").append(bBIss.size()).append(" msg=").append(bBIss.get(0).get("message")).append('\n');
        Throwable bErr = assertThrows(RuntimeException.class,
                () -> Finio.readText(regB, new Finio.Raw("not,a,bai2,file\n".getBytes(StandardCharsets.UTF_8)), Map.of()));
        out.append("BAI2:err=").append(bErr.getMessage()).append('\n');

        // === 3. FINIO_CAMT ===
        Finio.Registry regC = Finio.registry(List.of(FinioCamt.adapter()));
        Finio.Document cDoc = Finio.readFile(regC, ROOT.resolve("tests/finio/camt/statement.xml"), Map.of());
        List<Map<String, Object>> cIss = Finio.validate(regC, cDoc);
        Map<String, Object> cEnt = (Map<String, Object>) cDoc.entities();
        List<Map<String, Object>> cRecs = (List<Map<String, Object>>) cDoc.records();
        List<Map<String, Object>> stmts = (List<Map<String, Object>>) cEnt.get("statements");
        List<Integer> entries0 = (List<Integer>) stmts.get(0).get("entries");
        out.append("CAMT:stmts=").append(stmts.size()).append(" entries0=").append(entries0.size()).append(" iss=").append(cIss.size()).append('\n');
        Map<String, Object> e0Fields = (Map<String, Object>) cRecs.get(entries0.get(0)).get("fields");
        Map<String, Object> e0Amt = (Map<String, Object>) e0Fields.get("amount");
        out.append("CAMT:entry0_amt=").append(((Money) e0Amt.get("value")).text(2)).append(" ccy=").append(e0Amt.get("currency")).append('\n');
        Finio.Document cCorrupt = Finio.readFile(regC, ROOT.resolve("tests/finio/camt/bad_balance.xml"), Map.of());
        List<Map<String, Object>> cCIss = Finio.validate(regC, cCorrupt);
        out.append("CAMT:corrupt_iss=").append(cCIss.size()).append(" msg=").append(cCIss.get(0).get("message")).append('\n');
        Throwable cErr = assertThrows(RuntimeException.class, () -> Finio.readFile(regC, ROOT.resolve("tests/finio/camt/older_version.xml"), Map.of()));
        out.append("CAMT:v2_err=").append(cErr.getMessage()).append('\n');

        // === 4. FINIO_NACHA ===
        Finio.Registry regN = Finio.registry(List.of(FinioNacha.adapter()));
        String nRaw = Files.readString(ROOT.resolve("tests/finio/nacha/payroll.ach"), StandardCharsets.UTF_8);
        Finio.Document nDoc = Finio.readFile(regN, ROOT.resolve("tests/finio/nacha/payroll.ach"), Map.of());
        List<Map<String, Object>> nIss = Finio.validate(regN, nDoc);
        List<Map<String, Object>> nRecs = (List<Map<String, Object>>) nDoc.records();
        Map<String, Object> nEnt = (Map<String, Object>) nDoc.entities();
        out.append("NACHA:recs=").append(nRecs.size())
                .append(" batches=").append(((List<?>) nEnt.get("batches")).size())
                .append(" pad=").append(nEnt.get("padding_records"))
                .append(" iss=").append(nIss.size()).append('\n');
        Finio.Document nCorrupt = Finio.readFile(regN, ROOT.resolve("tests/finio/nacha/bad_total.ach"), Map.of());
        List<Map<String, Object>> nCIss = Finio.validate(regN, nCorrupt);
        out.append("NACHA:corrupt_iss=").append(nCIss.size()).append(" msg=").append(nCIss.get(0).get("message")).append('\n');
        Finio.Written nW = Finio.writeText(regN, nDoc);
        out.append("NACHA:byte_eq=").append(nRaw.equals(nW.text().toString())).append(" fidelity=").append(nW.byteFidelity()).append('\n');
        Throwable nErr = assertThrows(RuntimeException.class, () -> FinioNacha.setField(nDoc, 2, "amount", "123"));
        out.append("NACHA:set_err=").append(nErr.getMessage()).append('\n');

        // === 5. ACCTEXPORT ===
        Map<String, Object> b = Acctexport.bundle(Map.of(
                "organization", Map.of("name", "Worksplicer Inc.", "rounding", "half_up"),
                "customers", List.of(Map.of(
                        "id", "c-1", "name", "Acme Corp", "email", "ap@acme.example",
                        "address", Map.of("line1", "1 Main St", "city", "Austin", "region", "TX",
                                "postal_code", "78701", "country", "US"),
                        "external", Map.of("crm", "CUST-9"))),
                "invoices", List.of(Map.of(
                        "id", "inv-1", "number", "INV-1001", "customer", "c-1",
                        "issue_date", LocalDate.of(2027, 1, 10), "due_date", LocalDate.of(2027, 2, 9),
                        "currency", "USD",
                        "lines", List.of(Map.ofEntries(
                                Map.entry("id", "l-1"), Map.entry("description", "Widget, Pro"),
                                Map.entry("quantity", 3), Map.entry("unit_price", Money.of("USD", "10.00")),
                                Map.entry("discount", Money.of("USD", "3.00")), Map.entry("amount", Money.of("USD", "27.00")),
                                Map.entry("tax", Money.of("USD", "2.70")), Map.entry("tax_code", "std"),
                                Map.entry("category", "sales"), Map.entry("item", "W1"),
                                Map.entry("service_from", LocalDate.of(2027, 1, 1)),
                                Map.entry("service_to", LocalDate.of(2027, 1, 31)))),
                        "total", Money.of("USD", "29.70"), "memo", "January order")),
                "credit_notes", List.of(Map.of(
                        "id", "cn-1", "number", "CN-1001", "customer", "c-1",
                        "issue_date", LocalDate.of(2027, 1, 12), "currency", "USD", "applies_to", "inv-1",
                        "lines", List.of(Map.of("description", "Partial credit", "quantity", 1,
                                "unit_price", Money.of("USD", "5.00"), "amount", Money.of("USD", "5.00"),
                                "tax_code", "none", "category", "sales")),
                        "total", Money.of("USD", "5.00"))),
                "payments", List.of(Map.of(
                        "id", "p-1", "customer", "c-1", "date", LocalDate.of(2027, 1, 15), "currency", "USD",
                        "amount", Money.of("USD", "24.70"), "method", "card", "reference", "CH-1", "processor", "stripe",
                        "allocations", List.of(Map.of("invoice", "inv-1", "amount", Money.of("USD", "24.70"))))),
                "refunds", List.of(Map.of(
                        "id", "r-1", "customer", "c-1", "date", LocalDate.of(2027, 1, 16), "currency", "USD",
                        "amount", Money.of("USD", "4.70"), "payment", "p-1", "reference", "RF-1", "processor", "stripe")),
                "fees", List.of(Map.of(
                        "id", "f-1", "date", LocalDate.of(2027, 1, 15), "currency", "USD",
                        "amount", Money.of("USD", "1.00"), "processor", "stripe", "payment", "p-1", "description", "Card fee")),
                "payouts", List.of(Map.of(
                        "id", "po-1", "date", LocalDate.of(2027, 1, 18), "currency", "USD",
                        "amount", Money.of("USD", "19.00"), "processor", "stripe", "reference", "PO-1",
                        "payments", List.of("p-1"), "refunds", List.of("r-1"), "fees", List.of("f-1")))));
        Map<String, Object> r = Acctexport.render(b, "general");
        List<Map<String, Object>> files = (List<Map<String, Object>>) r.get("files");
        out.append("AX:batch_id=").append(r.get("batch_id")).append(" files=").append(files.size()).append('\n');
        for (Map<String, Object> f : files) {
            String txt = (String) f.get("text");
            out.append("AX:file=").append(f.get("name"))
                    .append(" rows=").append(f.get("rows"))
                    .append(" bytes=").append(txt.getBytes(StandardCharsets.UTF_8).length)
                    .append(" sha=").append(sha256(txt)).append('\n');
        }
        Throwable axErr = assertThrows(RuntimeException.class, () -> Acctexport.bundle(Map.of(
                "organization", Map.of("name", "Co", "rounding", "half_up"),
                "payments", List.of(Map.of("id", "p1", "amout", Money.of("USD", "10.00"))))));
        out.append("AX:err=").append(axErr.getMessage()).append('\n');

        // Exact stdout captured from: GBASIC_PATH=stdlib ./gbasic /tmp/parity_wave1_04.bas (exit=0, stderr=empty)
        String expectedNative = """
                ISO:ns=camt.053.001.08
                ISO:ns_none=
                ISO:fam=true
                ISO:digits_ok=true
                ISO:digits_bad=false
                ISO:dec_ok=true
                ISO:dec_bad=false
                ISO:money_ok=12.34
                ISO:money_bad=true
                BAI2:class=exact rev=2 framing=terminated
                BAI2:recs=12 iss=0
                BAI2:tx8=FX USD/EUR SETTLEMENT
                BAI2:bad_iss=1 msg=the group trailer's control total is 9790000; the records give 9780000 (row 10, column 1)
                BAI2:err=finio.read_text: no registered adapter recognised this source -- the registry holds bai2. Pin one with { adapter: ... } if you know what it is.
                CAMT:stmts=2 entries0=5 iss=0
                CAMT:entry0_amt=1250.00 ccy=USD
                CAMT:corrupt_iss=1 msg=statement STMT-2026-09: the opening balance 10000.00 plus 5550.10 credited less 2103.44 debited gives 13446.66, and the closing balance says 13456.66
                CAMT:v2_err=finio.read_text: adapter 'iso20022.camt053' does not implement revision 'camt.053.001.02' -- it has camt.053.001.08
                NACHA:recs=140 batches=3 pad=6 iss=0
                NACHA:corrupt_iss=1 msg=the batch control's credit total is 4347.50; the entries give 4337.50
                NACHA:byte_eq=true fidelity=true
                NACHA:set_err=finio_nacha.set_field: 'amount' is 10 bytes and the value given is 3 -- pad or refuse, never truncate
                AX:batch_id=ax-78620d1f4a756082 files=13
                AX:file=customers.csv rows=1 bytes=145 sha=e09614d392450e6742d28587e57ddeb3274a3a5544a73cc56804007992ba0a62
                AX:file=invoices.csv rows=1 bytes=167 sha=157681add657313da1c714b9b4e1cd136d3438873b7d55664e31e6e6b2444fd2
                AX:file=invoice_lines.csv rows=1 bytes=213 sha=d0a68c075d542fb7a4c0134707b136ef4553b8bc494919f2115a3a3dad4d08d8
                AX:file=credit_notes.csv rows=1 bytes=172 sha=12cda7c91c59f70b4cdb68047090a04c66b46ce41d19d0cf402eadfbcebb995a
                AX:file=credit_note_lines.csv rows=1 bytes=187 sha=f783366251232ded5c92aedf67a0edbf59ad057209c4c8a201325ac0c5e6d67d
                AX:file=payments.csv rows=1 bytes=173 sha=f12f9297bc7b52bc359276ead244ace5480520178a0c3dec80c6d016b6eda3bb
                AX:file=payment_allocations.csv rows=1 bytes=60 sha=721885e1f3c11952188f8dc5ab023de29e64efc6dcbea7ae43fb6d8ff463fc7f
                AX:file=refunds.csv rows=1 bytes=151 sha=583637a258006a13380644c6568af37aafc77209cf084126616a5938680ded83
                AX:file=fees.csv rows=1 bytes=122 sha=bc8e247ee6d737d6e5aa665f61a28908a4b089d025ff563f3543862c0ac8f119
                AX:file=payouts.csv rows=1 bytes=139 sha=853232b221306395c5771d06d5d8f341c5da64064e6146ae4a80ae3ce79028fc
                AX:file=payout_items.csv rows=3 bytes=134 sha=9f40b44e4c938fa79fcdcd50845fc51290497de4509be8a6206a061102c79aff
                AX:file=external_references.csv rows=1 bytes=59 sha=9c2bff4e1e02312533b18c1a5bc7eadf7ca72ca86733073fa62c8651b09342f0
                AX:file=README.txt rows=0 bytes=907 sha=1a404b8e6ead199324611af7d3747a33056678366a781ea68a94cd3bfdab9576
                AX:err=acctexport.bundle: payment 1 has a field 'amout'; it takes id, customer, date, currency, amount, method, reference, processor, allocations, external
                """;
        assertEquals(expectedNative, out.toString());
    }

    @Test
    @SuppressWarnings("unchecked")
    void exactNativeParityForAllAcctexportTargetProfiles() throws Exception {
        Map<String, Object> b = Acctexport.bundle(Map.of(
                "organization", Map.of("name", "Worksplicer Inc.", "rounding", "half_up"),
                "customers", List.of(Map.of(
                        "id", "c-1", "name", "Acme Corp", "email", "ap@acme.example",
                        "address", Map.of("line1", "1 Main St", "city", "Austin", "region", "TX",
                                "postal_code", "78701", "country", "US"),
                        "external", Map.of("crm", "CUST-9"))),
                "invoices", List.of(Map.of(
                        "id", "inv-1", "number", "INV-1001", "customer", "c-1",
                        "issue_date", LocalDate.of(2027, 1, 10), "due_date", LocalDate.of(2027, 2, 9),
                        "currency", "USD",
                        "lines", List.of(Map.ofEntries(
                                Map.entry("id", "l-1"), Map.entry("description", "Widget, Pro"),
                                Map.entry("quantity", 3), Map.entry("unit_price", Money.of("USD", "10.00")),
                                Map.entry("discount", Money.of("USD", "3.00")), Map.entry("amount", Money.of("USD", "27.00")),
                                Map.entry("tax", Money.of("USD", "2.70")), Map.entry("tax_code", "std"),
                                Map.entry("category", "sales"), Map.entry("item", "W1"),
                                Map.entry("service_from", LocalDate.of(2027, 1, 1)),
                                Map.entry("service_to", LocalDate.of(2027, 1, 31)))),
                        "total", Money.of("USD", "29.70"), "memo", "January order")),
                "credit_notes", List.of(Map.of(
                        "id", "cn-1", "number", "CN-1001", "customer", "c-1",
                        "issue_date", LocalDate.of(2027, 1, 12), "currency", "USD", "applies_to", "inv-1",
                        "lines", List.of(Map.of("description", "Partial credit", "quantity", 1,
                                "unit_price", Money.of("USD", "5.00"), "amount", Money.of("USD", "5.00"),
                                "tax_code", "none", "category", "sales")),
                        "total", Money.of("USD", "5.00"))),
                "payments", List.of(Map.of(
                        "id", "p-1", "customer", "c-1", "date", LocalDate.of(2027, 1, 15), "currency", "USD",
                        "amount", Money.of("USD", "24.70"), "method", "card", "reference", "CH-1", "processor", "stripe",
                        "allocations", List.of(Map.of("invoice", "inv-1", "amount", Money.of("USD", "24.70"))))),
                "refunds", List.of(Map.of(
                        "id", "r-1", "customer", "c-1", "date", LocalDate.of(2027, 1, 16), "currency", "USD",
                        "amount", Money.of("USD", "4.70"), "payment", "p-1", "reference", "RF-1", "processor", "stripe")),
                "fees", List.of(Map.of(
                        "id", "f-1", "date", LocalDate.of(2027, 1, 15), "currency", "USD",
                        "amount", Money.of("USD", "1.00"), "processor", "stripe", "payment", "p-1", "description", "Card fee")),
                "payouts", List.of(Map.of(
                        "id", "po-1", "date", LocalDate.of(2027, 1, 18), "currency", "USD",
                        "amount", Money.of("USD", "19.00"), "processor", "stripe", "reference", "PO-1",
                        "payments", List.of("p-1"), "refunds", List.of("r-1"), "fees", List.of("f-1")))));

        Map<String, Object> ib = Acctexport.bundle(Map.of(
                "organization", Map.of("name", "Co", "rounding", "half_up"),
                "customers", List.of(Map.of("id", "c1", "name", "Acme")),
                "invoices", List.of(Map.of(
                        "id", "i1", "number", "INV-1", "customer", "c1",
                        "issue_date", LocalDate.of(2027, 1, 5), "due_date", LocalDate.of(2027, 2, 4), "currency", "USD",
                        "lines", List.of(Map.of("description", "Service", "quantity", 2,
                                "unit_price", Money.of("USD", "50.00"), "amount", Money.of("USD", "100.00"), "category", "sales")),
                        "total", Money.of("USD", "100.00"))),
                "payments", List.of(Map.of(
                        "id", "p1", "customer", "c1", "date", LocalDate.of(2027, 1, 6), "currency", "USD",
                        "amount", Money.of("USD", "100.00"), "processor", "stripe",
                        "allocations", List.of(Map.of("invoice", "i1", "amount", Money.of("USD", "100.00"))))),
                "fees", List.of(Map.of(
                        "id", "f1", "date", LocalDate.of(2027, 1, 6), "currency", "USD",
                        "amount", Money.of("USD", "3.00"), "processor", "stripe", "payment", "p1")),
                "payouts", List.of(Map.of(
                        "id", "po1", "date", LocalDate.of(2027, 1, 7), "currency", "USD",
                        "amount", Money.of("USD", "97.00"), "processor", "stripe",
                        "payments", List.of("p1"), "fees", List.of("f1")))));

        StringBuilder out = new StringBuilder();
        Map<String, Object> r1 = Acctexport.render(b, "qbo.invoices", Map.of(
                "region", "uk", "home_currency", "USD",
                "skip", List.of("credit_notes", "payments", "refunds", "fees", "payouts"),
                "mappings", Map.of("tax_codes", Map.of("std", "20% S")),
                "allow_lossy", List.of("tax_recomputed", "discount_folded", "service_period")));
        out.append("qbo.invoices:").append(r1.get("batch_id")).append(':').append(sha256((String) ((List<Map<String, Object>>) r1.get("files")).get(0).get("text"))).append('\n');

        Map<String, Object> r2 = Acctexport.render(b, "qbo.bank", Map.of(
                "account", "bank", "currency", "USD", "skip", List.of("invoices", "credit_notes")));
        out.append("qbo.bank:").append(r2.get("batch_id")).append(':').append(sha256((String) ((List<Map<String, Object>>) r2.get("files")).get(0).get("text"))).append('\n');

        Map<String, Object> r3 = Acctexport.render(b, "xero.invoices", Map.of(
                "skip", List.of("credit_notes", "payments", "refunds", "fees", "payouts"),
                "mappings", Map.of("accounts", Map.of("sales", "200"), "tax_types", Map.of("std", "OUTPUT")),
                "allow_lossy", List.of("service_period")));
        out.append("xero.invoices:").append(r3.get("batch_id")).append(':').append(sha256((String) ((List<Map<String, Object>>) r3.get("files")).get(0).get("text"))).append('\n');

        Map<String, Object> r4 = Acctexport.render(b, "xero.credit_notes", Map.of(
                "skip", List.of("invoices", "payments", "refunds", "fees", "payouts"),
                "mappings", Map.of("accounts", Map.of("sales", "200"), "tax_types", Map.of("none", "NONE"))));
        out.append("xero.credit_notes:").append(r4.get("batch_id")).append(':').append(sha256((String) ((List<Map<String, Object>>) r4.get("files")).get(0).get("text"))).append('\n');

        Map<String, Object> r5 = Acctexport.render(b, "xero.bank", Map.of(
                "account", "clearing", "currency", "USD", "skip", List.of("invoices", "credit_notes")));
        out.append("xero.bank:").append(r5.get("batch_id")).append(':').append(sha256((String) ((List<Map<String, Object>>) r5.get("files")).get(0).get("text"))).append('\n');

        Map<String, Object> r6 = Acctexport.render(ib, "qbd.iif", Map.of(
                "home_currency", "USD",
                "mappings", Map.of(
                        "accounts", Map.of("receivable", "AR", "undeposited_funds", "UF", "bank", "Checking", "processor_fees", "Fees"),
                        "income_accounts", Map.of("sales", "Sales")),
                "allow_lossy", List.of("payment_link")));
        out.append("qbd.iif:").append(r6.get("batch_id")).append(':').append(sha256((String) ((List<Map<String, Object>>) r6.get("files")).get(0).get("text"))).append('\n');

        String expectedNative = """
                qbo.invoices:ax-53bfe355234c81b7:f7d8ea07cd1d8ba765696d18ecba31d12f12d63eec57ff81c846782aecc6673e
                qbo.bank:ax-5677ec6b19ceb142:3dbc6fb799bbe04435cbd14b88faba714dbf837a5a3faa8a2c94fd32fa4e1f2b
                xero.invoices:ax-5c510c52118d7596:3760eb1f94f5509bf68fb1e9d8322d26bc26477957f109111d30f6766067185d
                xero.credit_notes:ax-465fac16ca0170fb:d4e97ea3c647384d114097a685949b998b84b00706b90df2ce7596bb987f831e
                xero.bank:ax-749bb59be40cf65c:8a476dcc852024e69ec33713840077414372fea155834d341558c842fd4aafff
                qbd.iif:ax-a85ad9ad4c629db7:63221ed14c57aeaabfb9b050ee7118165d2dfba582f6077aae8afccdecbc172c
                """;
        assertEquals(expectedNative, out.toString());
    }
}
