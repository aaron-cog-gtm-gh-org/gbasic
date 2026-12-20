package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbOps;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.IntStream;
import javax.xml.stream.XMLStreamException;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbXml;
import org.gbasic.migration.runtime.GbXmlException;
import org.gbasic.migration.runtime.Money;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class FinioPain001 {
    private static final String ID = "iso20022.pain001";
    private static final String ROOT = "CstmrCdtTrfInitn";

    private FinioPain001() {}

    public static List<String> revisions() {
        return List.of("pain.001.001.03");
    }

    public static Map<String, Object> recognise(Finio.Raw text) {
        if (text.bytes().length == 0) return rec("classification", "unknown", "reasons", List.of("the source is empty"));
        String msg = FinioIso20022.declaredMessage(text);
        if (msg.isEmpty()) return rec("classification", "unknown", "reasons", List.of("no ISO 20022 namespace in this source"));
        if (!FinioIso20022.isFamily(msg, "pain.001")) return rec("classification", "unknown",
                "reasons", List.of("the document declares " + msg + ", which is not pain.001"));
        String source = text.toString();
        String stated = "the document namespace declares " + msg;
        if (!source.contains("<Document")) return rec("classification", "possible", "revision", msg,
                "reasons", List.of(stated, "but there is no <Document> root element"));
        if (!source.contains("<" + ROOT)) return rec("classification", "strong", "revision", msg,
                "reasons", List.of(stated, "but no <CstmrCdtTrfInitn>, which pain.001 requires"));
        return rec("classification", "exact", "revision", msg, "reasons", List.of(stated, "carrying <CstmrCdtTrfInitn>"));
    }

    private record Field(String concept, String path, char type) {
        Field(String concept, String path) { this(concept, path, 's'); }
    }

    private static final List<Field> HEADER = List.of(new Field("message_id", "MsgId"),
            new Field("created", "CreDtTm"), new Field("number_of_transactions", "NbOfTxs", 'n'),
            new Field("control_sum", "CtrlSum"), new Field("initiating_party", "InitgPty/Nm"));
    private static final List<Field> PAYMENT = List.of(new Field("payment_info_id", "PmtInfId"),
            new Field("payment_method", "PmtMtd"), new Field("batch_booking", "BtchBookg"),
            new Field("number_of_transactions", "NbOfTxs", 'n'), new Field("control_sum", "CtrlSum"),
            new Field("service_level", "PmtTpInf/SvcLvl/Cd"), new Field("requested_execution_date", "ReqdExctnDt"),
            new Field("debtor", "Dbtr/Nm"), new Field("debtor_iban", "DbtrAcct/Id/IBAN"),
            new Field("debtor_bic", "DbtrAgt/FinInstnId/BIC"), new Field("charge_bearer", "ChrgBr"));
    private static final List<Field> TRANSFER = List.of(new Field("instruction_id", "PmtId/InstrId"),
            new Field("end_to_end_id", "PmtId/EndToEndId"), new Field("amount", "Amt/InstdAmt", 'm'),
            new Field("creditor", "Cdtr/Nm"), new Field("creditor_iban", "CdtrAcct/Id/IBAN"),
            new Field("creditor_bic", "CdtrAgt/FinInstnId/BIC"), new Field("remittance", "RmtInf/Ustrd"));

    public static Map<String, Object> readSource(Finio.Source src, Object revision) {
        String text = src.text().toString();
        Map<String, Object> xml;
        try {
            xml = GbXml.parse(text);
            if (text.indexOf('\ufffd') >= 0) validateXmlEncoding(src.text().bytes());
        } catch (GbXmlException e) {
            String message = e.getMessage();
            if (text.isEmpty()) {
                message = "xml: Document is empty (line 1, column 1)";
            } else if (text.chars().allMatch(c -> c == ' ' || c == '\t' || c == '\n' || c == '\r')
                    && e.getCause() instanceof XMLStreamException streamError && streamError.getLocation() != null) {
                var end = streamError.getLocation();
                message = "xml: Start tag expected, '<' not found (line " + end.getLineNumber()
                        + ", column " + end.getColumnNumber() + ")";
            }
            throw new GbRuntimeException(5001, message, "stdlib/finio_pain001.bas", 82, 5);
        }
        List<Map<String, Object>> records = new ArrayList<>();
        List<Map<String, Object>> blocks = new ArrayList<>();
        String gp = ROOT + "/GrpHdr";
        Object gh = GbXml.find(xml, gp);
        Object header = UNKNOWN;
        if (!GbXml.isUnknown(gh)) {
            header = records.size();
            records.add(readRecord(gh, gp, "group_header", 0, records.size(), HEADER));
        }
        String p = ROOT + "/PmtInf";
        int bi = 0;
        for (var pi : GbXml.findAll(xml, p)) {
            int index = records.size();
            records.add(readRecord(pi, p, "payment_info", bi++, index, PAYMENT));
            List<Integer> txs = new ArrayList<>();
            int ti = 0;
            for (var tx : GbXml.findAll(pi, "CdtTrfTxInf")) {
                int txIndex = records.size();
                records.add(readRecord(tx, p + "/CdtTrfTxInf", "transaction", ti++, txIndex, TRANSFER));
                txs.add(txIndex);
            }
            blocks.add(rec("payment_info", index, "transactions", txs));
        }
        return rec("records", records, "entities", rec("header", header, "blocks", blocks), "loss", List.of());
    }

    private static void validateXmlEncoding(byte[] bytes) {
        var input = ByteBuffer.wrap(bytes);
        var output = CharBuffer.allocate(1024);
        var decoder = StandardCharsets.UTF_8.newDecoder();
        var result = decoder.decode(input, output, true);
        while (result.isOverflow()) {
            output.clear();
            result = decoder.decode(input, output, true);
        }
        if (!result.isError()) return;
        int offset = input.position();
        String prefix = new String(bytes, 0, offset, StandardCharsets.UTF_8)
                .replace("\r\n", "\n").replace('\r', '\n');
        int start = prefix.lastIndexOf('\n') + 1;
        if (start == 0 && prefix.startsWith("\ufeff")) start++;
        var message = new StringBuilder("xml: Input is not proper UTF-8, indicate encoding !\nBytes:");
        for (int i = offset; i < Math.min(offset + 4, bytes.length); i++)
            message.append(String.format(Locale.ROOT, " 0x%02X", bytes[i] & 255));
        throw new GbXmlException(message + " (line " + (prefix.chars().filter(c -> c == '\n').count() + 1)
                + ", column " + (prefix.codePointCount(start, prefix.length()) + 1) + ")");
    }

    private static Map<String, Object> readRecord(Object node, String path, String kind, int occurrence,
                                                  int index, List<Field> layout) {
        Map<String, Object> fields = new LinkedHashMap<>();
        for (Field f : layout) {
            String full = path + "/" + f.path;
            fields.put(f.concept, switch (f.type) {
                case 'n' -> FinioIso20022.numberField(node, f.path, full, occurrence);
                case 'm' -> FinioIso20022.amountField(node, f.path, full, occurrence);
                default -> FinioIso20022.textField(node, f.path, full, occurrence);
            });
        }
        return rec("index", index, "kind", kind, "path", path, "occurrence", occurrence, "fields", fields);
    }

    public static List<Map<String, Object>> validateDoc(Finio.Document doc) {
        return validateDoc((Object) doc);
    }

    public static List<Map<String, Object>> validateDoc(Object doc) {
        List<Map<String, Object>> issues = new ArrayList<>();
        Object recs = Finio.documentField(doc, "records", painSite(154, 15), painSite(154, 5));
        Object ent = Finio.documentField(doc, "entities", painSite(155, 15), painSite(155, 5));
        Object header = GbOps.field(ent, "header", painSite(156, 22), painSite(156, 5));
        if (header == UNKNOWN) issues.add(rec("code", "missing_group_header", "severity", "error", "message", "the message has no GrpHdr"));
        Object blocks = GbOps.field(ent, "blocks", painSite(160, 18), painSite(160, 5));
        if (GbOps.count(blocks, painSite(160, 26)) == 0) issues.add(rec("code", "no_payment_information", "severity", "error", "message",
                "the message carries no PmtInf block, so it instructs nothing"));
        long nt = 0;
        Money total = null;
        String currency = "";
        boolean usable = true;
        for (Object block : GbOps.iterable(blocks, painSite(168, 5))) {
            Object idx = GbOps.field(block, "payment_info", painSite(169, 21), painSite(169, 9));
            Map<?, ?> pf = (Map<?, ?>) fieldAt(recs, idx, 169, 18, 35);
            int index = index(idx);
            List<?> records = (List<?>) recs;
            Object transactions = GbOps.field(block, "transactions", painSite(171, 42), painSite(171, 9));
            int txCount = GbOps.count(transactions, painSite(171, 33));
            List<?> txs = GbOps.iterable(transactions, painSite(233, 5));
            BlockTotal t = blockTotal(records, txs);
            nt += txCount;
            issues.addAll(t.problems);
            if (!t.usable) usable = false;
            checkCount(issues, pf, txs.size(), index, "block_transaction_count", "this payment block counts");
            if (t.usable) {
                checkSum(issues, pf, t.total, t.currency, index, "block_control_sum", "this payment block's control sum is");
                if (total == null) {
                    total = t.total;
                    currency = t.currency;
                } else if (currency.equals(t.currency)) total = addMoney(total, t.total, 188);
                else {
                    usable = false;
                    issues.add(issue("mixed_currency_message", index, "this payment block is in " + t.currency
                            + " and an earlier one is in " + currency + ", so the message control sum totals two currencies"));
                }
            }
            for (Object transaction : txs) {
                int ti = index(transaction);
                Map<?, ?> f = fields(records, ti);
                if (!ok(field(f, "end_to_end_id"))) issues.add(issue("missing_end_to_end_id", ti,
                        "the transaction at " + location(field(f, "amount"))
                                + " carries no EndToEndId, so what clears cannot be matched to what was sent"));
                if (!ok(field(f, "creditor_iban")))
                    issues.add(issue("missing_creditor_account", ti, "a transaction names no creditor account"));
            }
        }
        if (header != UNKNOWN) {
            Map<?, ?> hf = (Map<?, ?>) fieldAt(recs, header, 217, 18, 31);
            int h = index(header);
            checkCount(issues, hf, nt, h, "message_transaction_count", "the group header counts");
            if (usable && total != null)
                checkSum(issues, hf, total, currency, h, "message_control_sum", "the group header's control sum is");
        }
        return issues;
    }

    private record BlockTotal(Money total, String currency, boolean usable, List<Map<String, Object>> problems) {}

    public static Map<String, Object> blockTotal(List<?> records, Map<String, ?> block) {
        BlockTotal t = blockTotal(records, (List<?>) block.get("transactions"));
        return rec("total", t.total == null ? UNKNOWN : t.total, "currency", t.currency,
                "usable", t.usable, "problems", t.problems);
    }

    private static BlockTotal blockTotal(List<?> records, List<?> txs) {
        List<Map<String, Object>> problems = new ArrayList<>();
        Money total = null;
        String ccy = "";
        boolean usable = true;
        for (Object tx : txs) {
            int i = index(tx);
            Map<?, ?> a = field(fields(records, i), "amount");
            if (!ok(a)) {
                usable = false;
                problems.add(issue("unreadable_amount", i, "the amount at " + location(a)
                        + " cannot be read, so this block's control sum cannot be checked"));
            } else if (ccy.isEmpty()) {
                ccy = (String) a.get("currency");
                total = (Money) a.get("value");
            } else if (!ccy.equals(a.get("currency"))) {
                usable = false;
                problems.add(issue("mixed_currency_block", i, "this payment block mixes " + ccy + " and "
                        + GbPrint.format(a.get("currency"))
                        + ", and a control sum carries no currency of its own -- so it can total only one"));
            } else total = addMoney(total, (Money) a.get("value"), 251);
        }
        return new BlockTotal(total, ccy, usable, problems);
    }

    private static Money addMoney(Money left, Money right, int line) {
        try {
            return left.add(right);
        } catch (ArithmeticException ex) {
            throw new GbRuntimeException(1003, ex.getMessage(), "stdlib/finio_pain001.bas", line, 35);
        }
    }

    private static void checkCount(List<Map<String, Object>> issues, Map<?, ?> f, long want, int i, String code, String phrase) {
        String concept = "number_of_transactions";
        Map<?, ?> got = field(f, concept);
        if (!ok(got)) issues.add(detail(code, i, concept, phrase + " nothing readable; there are " + want,
                Long.toString(want), GbPrint.format(got.get("raw"))));
        else {
            String found = GbPrint.format(got.get("value"));
            if (!Long.toString(want).equals(found)) issues.add(detail(code, i, concept, phrase + " " + found
                    + "; there are " + want + " (" + location(got) + ")", Long.toString(want), found));
        }
    }

    private static void checkSum(List<Map<String, Object>> issues, Map<?, ?> f, Money want, String currency,
                                 int i, String code, String phrase) {
        String concept = "control_sum";
        Map<?, ?> got = field(f, concept);
        if (!ok(got)) {
            String expected = moneyText(want);
            issues.add(detail(code, i, concept, phrase + " missing; the transactions give " + expected, expected, ""));
            return;
        }
        String found = GbPrint.format(got.get("value"));
        Object stated = FinioIso20022.moneyOf(currency, found);
        if (!(stated instanceof Money m)) {
            issues.add(rec("code", code, "severity", "error", "record", i, "concept", concept,
                    "message", phrase + " '" + found + "', which is not a decimal amount", "found", found));
        } else if (want == null || m.compareTo(want) != 0) {
            String expected = moneyText(want);
            issues.add(detail(code, i, concept, phrase + " " + m.text(2) + "; the transactions give "
                    + expected + " (" + location(got) + ")", expected, m.text(2)));
        }
    }

    private static String moneyText(Money amount) {
        return amount == null ? GbPrint.format(UNKNOWN) : amount.text(2);
    }

    public static Map<String, Object> schemeLimits() {
        return rec("creditor_name", 70, "debtor_name", 70, "remittance", 140, "end_to_end_id", 35,
                "instruction_id", 35, "payment_info_id", 35, "message_id", 35);
    }

    public static Map<String, Object> classifyWrite(Finio.Document doc) {
        return classifyWrite((Object) doc);
    }

    public static Map<String, Object> classifyWrite(Object doc) {
        List<Map<String, Object>> losses = new ArrayList<>(), impossible = new ArrayList<>();
        Object records = Finio.documentField(doc, "records", writeSite(339, 15), writeSite(339, 5));
        Object entities = Finio.documentField(doc, "entities", writeSite(341, 14), writeSite(341, 5));
        Object h = writeField(entities, "header", 349, 26, 5);
        if (h != UNKNOWN) tooLong(losses, recordFields(records, h, 350, 45, 57), h, "message_id", 35);
        for (Object block : GbOps.iterable(writeField(entities, "blocks", 352, 22, 5), writeSite(352, 5))) {
            Object pi = writeField(block, "payment_info", 353, 20, 9);
            Object pf = recordFields(records, pi, 353, 18, 35);
            tooLong(losses, pf, pi, "payment_info_id", 35);
            tooLong(losses, pf, pi, "debtor", 70);
            for (Object ti : GbOps.iterable(writeField(block, "transactions", 356, 25, 9), writeSite(356, 9))) {
                Object f = recordFields(records, ti, 357, 21, 25);
                tooLong(losses, f, ti, "creditor", 70);
                tooLong(losses, f, ti, "remittance", 140);
                tooLong(losses, f, ti, "end_to_end_id", 35);
                tooLong(losses, f, ti, "instruction_id", 35);
                var amount = writeField(f, "amount", 366, 18, 13);
                var conditionSite = writeSite(367, 13);
                Object ok = GbOps.compare(GbOps.Comparison.EQ, writeField(amount, "status", 367, 17, 25), "ok", writeSite(367, 25));
                Object unsupported = GbOps.and(ok, () -> {
                    Object currency = writeField(amount, "currency", 367, 52, 13);
                    return currency == UNKNOWN ? false : GbOps.compare(GbOps.Comparison.NE, currency, "EUR", writeSite(367, 78));
                }, conditionSite);
                if (GbOps.condition(unsupported, conditionSite)) {
                    Object currency = writeField(amount, "currency", 370, 56, 17);
                    impossible.add(rec("record", ti, "concept", "amount", "why",
                            "the SEPA credit transfer scheme carries EUR and this amount is in "
                                    + GbPrint.format(currency) + "; no truncation makes it representable"));
                }
            }
        }
        String cls = !impossible.isEmpty() ? "impossible" : !losses.isEmpty() ? "lossy" : "representable";
        List<String> parts = new ArrayList<>();
        for (var item : impossible) parts.add((String) item.get("why"));
        for (var item : losses) parts.add((String) item.get("why"));
        return rec("classification", cls, "losses", losses, "impossible", impossible, "why",
                parts.isEmpty() ? "every value fits what the scheme carries" : String.join("; ", parts));
    }

    private static void tooLong(List<Map<String, Object>> losses, Object fields, Object i, String concept, int limit) {
        if (!GbOps.has(fields, concept, writeSite(399, 5))) return;
        Object f = GbOps.index(fields, concept, writeSite(402, 15));
        if (writeCondition(GbOps.Comparison.NE, writeField(f, "status", 403, 9, 17), "ok", 403, 17, 5)) return;
        String s = GbPrint.format(writeField(f, "value", 406, 21, 5));
        int n = s.codePointCount(0, s.length());
        if (n > limit) losses.add(rec("record", i, "concept", concept, "length", n, "limit", limit,
                "why", concept + " is " + n + " characters and the scheme carries " + limit
                        + "; writing it would truncate " + (n - limit)));
    }

    public static Map<String, Object> writeDoc(Finio.Document doc) {
        return writeDoc((Object) doc);
    }

    public static Map<String, Object> writeDoc(Object doc) {
        var c = classifyWrite(doc);
        if ("impossible".equals(c.get("classification"))) throw new GbRuntimeException(2000,
                "finio_pain001: this document cannot be written under the SEPA credit transfer scheme -- " + c.get("why"),
                "stdlib/finio_pain001.bas", 446, 9);
        List<Map<String, Object>> notes = new ArrayList<>();
        for (Object obj : (List<?>) c.get("losses")) {
            Map<?, ?> l = (Map<?, ?>) obj;
            notes.add(Finio.lossNote("narrowed", rec("record", l.get("record"), "concept", l.get("concept"), "why", l.get("why"))));
        }
        return rec("text", Finio.documentSourceText(doc, writeSite(453, 23), writeSite(453, 30), writeSite(453, 5)), "loss", notes);
    }

    private static Object recordFields(Object records, Object index, int line, int indexColumn, int fieldColumn) {
        return writeField(GbOps.index(records, index, writeSite(line, indexColumn)), "fields", line, fieldColumn, 13);
    }

    private static GbOps.Site writeSite(int line, int column) {
        return new GbOps.Site("stdlib/finio_pain001.bas", line, column);
    }

    private static Object writeField(Object record, String key, int line, int column, int statement) {
        return GbOps.field(record, key, writeSite(line, column), writeSite(line, statement));
    }

    private static boolean writeCondition(GbOps.Comparison operator, Object left, Object right, int line, int column, int statement) {
        return GbOps.condition(GbOps.compare(operator, left, right, writeSite(line, column)), writeSite(line, statement));
    }

    public static Map<String, Object> registryEntry() {
        return rec("id", ID, "name", "ISO 20022 pain.001 customer credit transfer initiation", "family", "payments",
                "domain", "corporate-to-bank payment instruction", "authority", "ISO 20022 Registration Management Group",
                "description", "XML payment initiation: a group header stating a transaction count and control sum, then payment information blocks each carrying the debtor, the account to draw on, an execution date and its own count and control sum, and one credit transfer transaction per beneficiary.",
                "representation", "hierarchical XML, namespaced by message version", "transport", "file or message, delivered to the executing bank",
                "known_revisions", IntStream.rangeClosed(2, 12).mapToObj(i -> "pain.001.001." + (i < 10 ? "0" : "") + i).toList(),
                "specification_sources", List.of(
                        rec("source_type", "standards_body", "source_url_or_reference", "ISO 20022 message definitions catalogue: https://www.iso20022.org/iso-20022-message-definitions",
                                "date_retrieved", "2026-09-15", "note", "message definitions and XSDs published without charge. The CATALOGUE was retrieved; no schema was downloaded and nothing here has been validated against one."),
                        rec("source_type", "public_sample", "source_url_or_reference", "https://github.com/SynapticaSolution/sepa-pain001-examples -- SEPA credit transfer examples",
                                "date_retrieved", "2026-09-15", "note", "MIT-licensed, CBI-compliant SEPA samples, read BEFORE this adapter was written. They carry pain.001.001.03 and a pain.008 direct debit, which is what established that this family's revision lives in the namespace exactly as camt's does.")),
                "acquisition_class", "OPEN", "spec_public", true,
                "spec_acquisition_method", "Free download from the ISO 20022 catalogue; no registration, purchase or membership.",
                "implementation_allowed", true, "spec_redistribution_allowed", false, "sample_redistribution_allowed", false,
                "state", "researched", "recognition_status", "implemented", "read_status", "implemented",
                "write_status", "re-emission with a §16 write classification; this adapter does not originate a payment run",
                "validation_status", "implemented",
                "test_vectors", List.of(
                        vector("tests/finio/pain/*.xml", "generated by tools/make_pain001_fixture.py in this repository",
                                "Apache-2.0 (this project)", "written here. Supplies what the foreign corpus cannot: a message with SEVERAL payment blocks, so the group control sum is a real total rather than a copy of the one block's; and the scheme violations no publisher ships on purpose."),
                        vector("tests/finio/foreign_pain/*.xml", "https://github.com/SynapticaSolution/sepa-pain001-examples",
                                "MIT", "redistributed with the licence alongside. Read BEFORE the adapter was written.")),
                "known_variants", List.of("every bank publishes its own implementation guideline narrowing which optional elements it accepts, so a document valid against the schema is routinely rejected by a bank -- which is why §16's classification here checks the SCHEME's limits rather than the schema's"),
                "known_extensions", List.of("pain.008 direct debit is a sibling message in the same family and is NOT implemented; it is recognised as not-pain.001 and refused rather than read"),
                "maintenance_priority", "active", "watch_sources", List.of(rec("kind", "version_catalogue",
                        "reference", "https://www.iso20022.org/iso-20022-message-definitions",
                        "watching", "a new pain.001 version, which arrives yearly and changes which elements banks accept")),
                "last_reviewed", "2026-09-15", "next_review_due", "2027-09-15");
    }

    private static Map<String, Object> vector(String name, String source, String licence, String note) {
        return rec("name", name, "source_url_or_reference", source, "date_retrieved", "2026-09-15",
                "licence", licence, "usage", "permitted", "redistribution", "permitted", "note", note);
    }

    public static Finio.Adapter adapter() {
        return Finio.adapter(new Finio.Adapter(ID, revisions(), FinioPain001::recognise, FinioPain001::readSource,
                FinioPain001::validateDoc, FinioPain001::writeDoc, FinioPain001::classifyWrite, registryEntry(), true, true)
                .withDocuments(FinioPain001::validateDoc, FinioPain001::writeDoc, FinioPain001::classifyWrite));
    }

    private static int index(Object value) {
        return (int) GbOps.number(value).doubleValue();
    }

    private static Object fieldAt(Object records, Object index, int line, int subscript, int field) {
        return GbOps.field(GbOps.index(records, index, painSite(line, subscript)), "fields",
                painSite(line, field), painSite(line, 9));
    }

    private static GbOps.Site painSite(int line, int column) {
        return new GbOps.Site("stdlib/finio_pain001.bas", line, column);
    }

    private static Map<?, ?> fields(List<?> records, int index) {
        return (Map<?, ?>) ((Map<?, ?>) records.get(index)).get("fields");
    }

    private static Map<?, ?> field(Map<?, ?> fields, String concept) {
        return (Map<?, ?>) fields.get(concept);
    }

    private static boolean ok(Map<?, ?> field) {
        return "ok".equals(field.get("status"));
    }

    @SuppressWarnings("unchecked")
    private static String location(Map<?, ?> field) {
        return Finio.describeLocation((Map<String, ?>) field.get("location"));
    }

    private static Map<String, Object> issue(String code, int i, String message) {
        return rec("code", code, "severity", "error", "record", i, "message", message);
    }

    private static Map<String, Object> detail(String code, int i, String concept, String message, String expected, String found) {
        return rec("code", code, "severity", "error", "record", i, "concept", concept, "message", message,
                "expected", expected, "found", found);
    }

    private static Map<String, Object> rec(Object... fields) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < fields.length; i += 2) result.put((String) fields[i], fields[i + 1]);
        return result;
    }
}
