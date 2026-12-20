package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbXml;
import org.gbasic.migration.runtime.GbXmlException;
import org.gbasic.migration.runtime.Money;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class FinioCamt {
    private static final String NAMESPACE_PREFIX = "urn:iso:std:iso:20022:tech:xsd:camt.053.001.";
    private static final List<String> REVISIONS = List.of("camt.053.001.08");
    private static final List<String> TXDTLS_INTERPRETED = List.of(
            "Refs/EndToEndId", "Refs/AcctSvcrRef",
            "RltdPties/Dbtr/Pty/Nm", "RltdPties/Cdtr/Pty/Nm",
            "RmtInf/Ustrd", "RmtInf/Strd/RfrdDocInf/Nb");

    private FinioCamt() {}

    public static String namespacePrefix() {
        return NAMESPACE_PREFIX;
    }

    public static List<String> revisions() {
        return REVISIONS;
    }

    public static Map<String, Object> recognise(Finio.Raw text) {
        byte[] bytes = text.bytes();
        if (bytes.length == 0) {
            return mapOf("classification", "unknown", "reasons", List.of("the source is empty"));
        }
        byte[] prefix = NAMESPACE_PREFIX.getBytes(StandardCharsets.UTF_8);
        int at = FinioIso20022.indexOf(bytes, prefix, 0);
        if (at < 0) {
            return mapOf("classification", "unknown", "reasons", List.of("no camt.053 namespace in this source"));
        }
        String ver = versionAt(bytes, at + prefix.length);
        if (ver == null) {
            return mapOf("classification", "possible",
                    "reasons", List.of("the camt.053 namespace is present but carries no version number"));
        }
        List<String> reasons = new ArrayList<>();
        String rev = "camt.053.001." + ver;
        reasons.add("the document namespace declares " + rev);
        if (FinioIso20022.indexOf(bytes, "<Document".getBytes(StandardCharsets.UTF_8), 0) < 0) {
            reasons.add("but there is no <Document> root element");
            return mapOf("classification", "possible", "revision", rev, "reasons", reasons);
        }
        reasons.add("and the root element is <Document>");
        if (FinioIso20022.indexOf(bytes, "<BkToCstmrStmt".getBytes(StandardCharsets.UTF_8), 0) < 0) {
            reasons.add("but no <BkToCstmrStmt>, which camt.053 requires");
            return mapOf("classification", "strong", "revision", rev, "reasons", reasons);
        }
        reasons.add("carrying <BkToCstmrStmt>");
        return mapOf("classification", "exact", "revision", rev, "reasons", reasons);
    }

    private static String versionAt(byte[] bytes, int pos) {
        StringBuilder out = new StringBuilder();
        for (int i = pos; i < bytes.length; i++) {
            int c = bytes[i] & 0xFF;
            if (c < '0' || c > '9') {
                break;
            }
            out.append((char) c);
        }
        return out.isEmpty() ? null : out.toString();
    }

    public static Map<String, Object> readSource(Finio.Source src, Object revision) {
        String text = src.text().toString();
        Map<String, Object> doc;
        try {
            if (text.indexOf('\ufffd') >= 0) FinioPain001.validateXmlEncoding(src.text().bytes());
            doc = GbXml.parse(text, Map.of("positions", true));
        } catch (GbXmlException error) {
            throw new GbRuntimeException(5001, error.getMessage(), "stdlib/finio_camt.bas", 159, 5);
        }
        List<Map<String, Object>> records = new ArrayList<>();
        List<Map<String, Object>> loss = new ArrayList<>();
        List<Map<String, Object>> stmts = new ArrayList<>();
        Object hdr = UNKNOWN;

        Object gh = GbXml.find(doc, "BkToCstmrStmt/GrpHdr");
        if (!GbXml.isUnknown(gh)) {
            int hdrIdx = records.size();
            hdr = hdrIdx;
            records.add(mapOf(
                    "index", hdrIdx,
                    "kind", "group_header",
                    "path", "BkToCstmrStmt/GrpHdr",
                    "occurrence", 0,
                    "fields", mapOf(
                            "message_id", textField(gh, "MsgId", "BkToCstmrStmt/GrpHdr/MsgId", 0),
                            "created", textField(gh, "CreDtTm", "BkToCstmrStmt/GrpHdr/CreDtTm", 0),
                            "recipient", textField(gh, "MsgRcpt/Nm", "BkToCstmrStmt/GrpHdr/MsgRcpt/Nm", 0))));
        }

        int si = 0;
        for (Map<String, Object> st : GbXml.findAll(doc, "BkToCstmrStmt/Stmt")) {
            String base = "BkToCstmrStmt/Stmt";
            String ccy = textOf(st, "Acct/Ccy");
            int stmtIndex = records.size();
            records.add(mapOf(
                    "index", stmtIndex,
                    "kind", "statement",
                    "path", base,
                    "occurrence", si,
                    "fields", mapOf(
                            "statement_id", textField(st, "Id", base + "/Id", si),
                            "created", textField(st, "CreDtTm", base + "/CreDtTm", si),
                            "account_iban", textField(st, "Acct/Id/IBAN", base + "/Acct/Id/IBAN", si),
                            "account_other", textField(st, "Acct/Id/Othr/Id", base + "/Acct/Id/Othr/Id", si),
                            "currency", textField(st, "Acct/Ccy", base + "/Acct/Ccy", si),
                            "owner", textField(st, "Acct/Ownr/Nm", base + "/Acct/Ownr/Nm", si),
                            "servicer_bic", textField(st, "Acct/Svcr/FinInstnId/BICFI", base + "/Acct/Svcr/FinInstnId/BICFI", si),
                            "from_date", textField(st, "FrToDt/FrDtTm", base + "/FrToDt/FrDtTm", si),
                            "to_date", textField(st, "FrToDt/ToDtTm", base + "/FrToDt/ToDtTm", si))));

            List<Integer> balances = new ArrayList<>();
            int bi = 0;
            for (Map<String, Object> b : GbXml.findAll(st, "Bal")) {
                String bpath = base + "/Bal";
                int idx = records.size();
                records.add(mapOf(
                        "index", idx,
                        "kind", "balance",
                        "path", bpath,
                        "occurrence", bi,
                        "fields", mapOf(
                                "code", textField(b, "Tp/CdOrPrtry/Cd", bpath + "/Tp/CdOrPrtry/Cd", bi),
                                "amount", amountField(b, "Amt", bpath + "/Amt", bi),
                                "indicator", textField(b, "CdtDbtInd", bpath + "/CdtDbtInd", bi),
                                "date", textField(b, "Dt/Dt", bpath + "/Dt/Dt", bi))));
                balances.add(idx);
                bi++;
            }

            Object summary = UNKNOWN;
            Object sm = GbXml.find(st, "TxsSummry");
            if (!GbXml.isUnknown(sm)) {
                String spath = base + "/TxsSummry";
                int sumIdx = records.size();
                summary = sumIdx;
                records.add(mapOf(
                        "index", sumIdx,
                        "kind", "summary",
                        "path", spath,
                        "occurrence", si,
                        "fields", mapOf(
                                "total_entries", numberField(sm, "TtlNtries/NbOfNtries", spath + "/TtlNtries/NbOfNtries", si),
                                "credit_entries", numberField(sm, "TtlCdtNtries/NbOfNtries", spath + "/TtlCdtNtries/NbOfNtries", si),
                                "credit_sum", sumField(sm, "TtlCdtNtries/Sum", spath + "/TtlCdtNtries/Sum", si, ccy),
                                "debit_entries", numberField(sm, "TtlDbtNtries/NbOfNtries", spath + "/TtlDbtNtries/NbOfNtries", si),
                                "debit_sum", sumField(sm, "TtlDbtNtries/Sum", spath + "/TtlDbtNtries/Sum", si, ccy))));
            }

            List<Integer> entries = new ArrayList<>();
            int ei = 0;
            for (Map<String, Object> e : GbXml.findAll(st, "Ntry")) {
                String epath = base + "/Ntry";
                int idx = records.size();
                Map<String, Object> indicator = textField(e, "CdtDbtInd", epath + "/CdtDbtInd", ei);
                Map<String, Object> debtor = textField(e, "NtryDtls/TxDtls/RltdPties/Dbtr/Pty/Nm",
                        epath + "/NtryDtls/TxDtls/RltdPties/Dbtr/Pty/Nm", ei);
                Map<String, Object> creditor = textField(e, "NtryDtls/TxDtls/RltdPties/Cdtr/Pty/Nm",
                        epath + "/NtryDtls/TxDtls/RltdPties/Cdtr/Pty/Nm", ei);
                Map<String, Object> flds = mapOf(
                        "reference", textField(e, "NtryRef", epath + "/NtryRef", ei),
                        "amount", amountField(e, "Amt", epath + "/Amt", ei),
                        "indicator", indicator,
                        "status", textField(e, "Sts/Cd", epath + "/Sts/Cd", ei),
                        "booking_date", textField(e, "BookgDt/Dt", epath + "/BookgDt/Dt", ei),
                        "value_date", textField(e, "ValDt/Dt", epath + "/ValDt/Dt", ei),
                        "domain", textField(e, "BkTxCd/Domn/Cd", epath + "/BkTxCd/Domn/Cd", ei),
                        "family", textField(e, "BkTxCd/Domn/Fmly/Cd", epath + "/BkTxCd/Domn/Fmly/Cd", ei),
                        "end_to_end_id", textField(e, "NtryDtls/TxDtls/Refs/EndToEndId",
                                epath + "/NtryDtls/TxDtls/Refs/EndToEndId", ei),
                        "account_servicer_ref", textField(e, "NtryDtls/TxDtls/Refs/AcctSvcrRef",
                                epath + "/NtryDtls/TxDtls/Refs/AcctSvcrRef", ei),
                        "debtor", debtor,
                        "creditor", creditor,
                        "remittance", linesField(e, "NtryDtls/TxDtls/RmtInf/Ustrd",
                                epath + "/NtryDtls/TxDtls/RmtInf/Ustrd", ei),
                        "referred_documents", listField(e, "NtryDtls/TxDtls/RmtInf/Strd/RfrdDocInf/Nb",
                                epath + "/NtryDtls/TxDtls/RmtInf/Strd/RfrdDocInf/Nb", ei));
                if ("ok".equals(indicator.get("status")) && "CRDT".equals(indicator.get("value"))) {
                    flds.put("counterparty", debtor);
                } else if ("ok".equals(indicator.get("status")) && "DBIT".equals(indicator.get("value"))) {
                    flds.put("counterparty", creditor);
                } else {
                    flds.put("counterparty", mapOf("status", "unknown", "value", UNKNOWN, "raw", UNKNOWN,
                            "location", creditor.get("location")));
                }
                records.add(mapOf("index", idx, "kind", "entry", "path", epath, "occurrence", ei, "fields", flds));
                loss.addAll(txdtlsLoss(e, idx, epath));
                entries.add(idx);
                ei++;
            }

            stmts.add(mapOf("statement", stmtIndex, "balances", balances,
                    "summary", summary, "entries", entries, "currency", ccy));
            si++;
        }

        return mapOf("records", records,
                "entities", mapOf("header", hdr, "statements", stmts),
                "loss", loss);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> xmlLoc(String fullPath, int occurrence, Object n) {
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("path", fullPath);
        d.put("occurrence", occurrence);
        if (!GbXml.isUnknown(n) && n instanceof Map<?, ?> m) {
            if (m.containsKey("line")) {
                d.put("line", asInt(m.get("line")));
            }
            if (m.containsKey("byte_start") && m.containsKey("byte_end")) {
                int start = asInt(m.get("byte_start"));
                int end = asInt(m.get("byte_end"));
                d.put("byte_offset", start);
                d.put("byte_length", end - start);
            }
        }
        return Finio.location("xml", d);
    }

    private static int asInt(Object v) {
        if (v instanceof Number n) {
            return n.intValue();
        }
        return Integer.parseInt(String.valueOf(v));
    }

    private static Map<String, Object> textField(Object node, String path, String fullPath, int occurrence) {
        Object n = GbXml.find(node, path);
        Map<String, Object> loc = xmlLoc(fullPath, occurrence, n);
        if (GbXml.isUnknown(n)) {
            return mapOf("status", "unknown", "value", UNKNOWN, "raw", UNKNOWN, "location", loc);
        }
        String t = GbXml.text(n);
        String trimmed = FinioIso20022.trimAscii(t);
        if (trimmed.isEmpty()) {
            return mapOf("status", "unknown", "value", UNKNOWN, "raw", t, "location", loc);
        }
        return mapOf("status", "ok", "value", trimmed, "raw", t, "location", loc);
    }

    private static Map<String, Object> linesField(Object node, String path, String fullPath, int occurrence) {
        List<Map<String, Object>> found = GbXml.findAll(node, path);
        Object first = found.isEmpty() ? UNKNOWN : found.get(0);
        Map<String, Object> loc = xmlLoc(fullPath, occurrence, first);
        List<String> lines = new ArrayList<>();
        for (Map<String, Object> n : found) {
            String t = FinioIso20022.trimAscii(GbXml.text(n));
            if (!t.isEmpty()) {
                lines.add(t);
            }
        }
        if (lines.isEmpty()) {
            return mapOf("status", "unknown", "value", UNKNOWN, "raw", UNKNOWN, "location", loc);
        }
        String joined = String.join("\n", lines);
        return mapOf("status", "ok", "value", joined, "raw", joined, "location", loc);
    }

    private static Map<String, Object> listField(Object node, String path, String fullPath, int occurrence) {
        List<Map<String, Object>> found = findAllSteps(node, path);
        Object first = found.isEmpty() ? UNKNOWN : found.get(0);
        Map<String, Object> loc = xmlLoc(fullPath, occurrence, first);
        List<String> vals = new ArrayList<>();
        for (Map<String, Object> n : found) {
            String t = FinioIso20022.trimAscii(GbXml.text(n));
            if (!t.isEmpty()) {
                vals.add(t);
            }
        }
        if (vals.isEmpty()) {
            return mapOf("status", "unknown", "value", UNKNOWN, "raw", UNKNOWN, "location", loc);
        }
        return mapOf("status", "ok", "value", vals, "raw", vals, "location", loc);
    }

    private static List<Map<String, Object>> findAllSteps(Object node, String path) {
        List<Object> level = new ArrayList<>();
        level.add(node);
        for (String part : path.split("/")) {
            List<Object> nextLevel = new ArrayList<>();
            for (Object n : level) {
                nextLevel.addAll(GbXml.findAll(n, part));
            }
            level = nextLevel;
        }
        List<Map<String, Object>> out = new ArrayList<>(level.size());
        for (Object o : level) {
            @SuppressWarnings("unchecked")
            Map<String, Object> m = (Map<String, Object>) o;
            out.add(m);
        }
        return out;
    }

    private record Leaf(String path, String text, Map<String, Object> node) {}

    private static List<Map<String, Object>> txdtlsLoss(Object entry, int idx, String epath) {
        List<Map<String, Object>> out = new ArrayList<>();
        List<Map<String, Object>> all = GbXml.findAll(entry, "NtryDtls/TxDtls");
        if (all.isEmpty()) {
            return out;
        }
        if (all.size() > 1) {
            out.add(Finio.lossNote("uninterpreted", mapOf(
                    "record", idx,
                    "why", epath + "/NtryDtls holds " + all.size() + " TxDtls (a batched entry); only the first is read")));
        }
        for (Leaf leaf : leaves(all.get(0), "")) {
            if (!TXDTLS_INTERPRETED.contains(leaf.path)) {
                Map<String, Object> d = new LinkedHashMap<>();
                d.put("record", idx);
                d.put("raw", leaf.text);
                d.put("why", epath + "/NtryDtls/TxDtls/" + leaf.path + " is not interpreted by this reader; its text is kept here");
                if (leaf.node.containsKey("byte_start") && leaf.node.containsKey("byte_end")) {
                    int start = asInt(leaf.node.get("byte_start"));
                    int end = asInt(leaf.node.get("byte_end"));
                    d.put("byte_offset", start);
                    d.put("byte_length", end - start);
                }
                out.add(Finio.lossNote("uninterpreted", d));
            }
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private static List<Leaf> leaves(Map<String, Object> node, String prefix) {
        List<Leaf> out = new ArrayList<>();
        Object childrenObj = node.get("children");
        if (!(childrenObj instanceof List<?> children)) {
            return out;
        }
        for (Object co : children) {
            if (co instanceof Map<?, ?> cm) {
                Map<String, Object> c = (Map<String, Object>) cm;
                String name = String.valueOf(c.get("name"));
                String p = prefix.isEmpty() ? name : prefix + "/" + name;
                boolean hasChild = false;
                Object gcObj = c.get("children");
                if (gcObj instanceof List<?> gcs) {
                    for (Object g : gcs) {
                        if (g instanceof Map<?, ?>) {
                            hasChild = true;
                            break;
                        }
                    }
                }
                if (hasChild) {
                    out.addAll(leaves(c, p));
                } else {
                    String t = FinioIso20022.trimAscii(GbXml.text(c));
                    if (!t.isEmpty()) {
                        out.add(new Leaf(p, t, c));
                    }
                }
            }
        }
        return out;
    }

    private static Map<String, Object> numberField(Object node, String path, String fullPath, int occurrence) {
        Map<String, Object> f = textField(node, path, fullPath, occurrence);
        if (!"ok".equals(f.get("status"))) {
            return f;
        }
        String val = (String) f.get("value");
        if (!FinioIso20022.allDigits(val)) {
            return mapOf("status", "invalid", "value", UNKNOWN, "raw", f.get("raw"),
                    "location", f.get("location"), "why", "expected a count, found '" + val + "'");
        }
        return mapOf("status", "ok", "value", new BigInteger(val), "raw", f.get("raw"),
                "location", f.get("location"));
    }

    private static Map<String, Object> amountField(Object node, String path, String fullPath, int occurrence) {
        Object n = GbXml.find(node, path);
        Map<String, Object> loc = xmlLoc(fullPath, occurrence, n);
        if (GbXml.isUnknown(n)) {
            return mapOf("status", "unknown", "value", UNKNOWN, "raw", UNKNOWN, "location", loc, "currency", UNKNOWN);
        }
        String t = FinioIso20022.trimAscii(GbXml.text(n));
        String ccy = String.valueOf(GbXml.attr(n, "Ccy", ""));
        if (t.isEmpty()) {
            return mapOf("status", "unknown", "value", UNKNOWN, "raw", t, "location", loc, "currency", UNKNOWN);
        }
        if (ccy.isEmpty()) {
            return mapOf("status", "invalid", "value", UNKNOWN, "raw", t, "location", loc, "currency", UNKNOWN,
                    "why", "the amount carries no Ccy attribute, so it is a number in no currency");
        }
        if (!FinioIso20022.isDecimal(t)) {
            return mapOf("status", "invalid", "value", UNKNOWN, "raw", t, "location", loc, "currency", ccy,
                    "why", "'" + t + "' is not a decimal amount");
        }
        Object m = FinioIso20022.moneyOf(ccy, t);
        if (m == UNKNOWN) {
            return mapOf("status", "invalid", "value", UNKNOWN, "raw", t, "location", loc, "currency", ccy,
                    "why", "'" + ccy + "' is not a currency this build knows");
        }
        return mapOf("status", "ok", "value", m, "raw", t, "location", loc, "currency", ccy);
    }

    private static Map<String, Object> sumField(Object node, String path, String fullPath, int occurrence, String ccy) {
        Object n = GbXml.find(node, path);
        Map<String, Object> loc = xmlLoc(fullPath, occurrence, n);
        if (GbXml.isUnknown(n)) {
            return mapOf("status", "unknown", "value", UNKNOWN, "raw", UNKNOWN, "location", loc, "currency", UNKNOWN);
        }
        String t = FinioIso20022.trimAscii(GbXml.text(n));
        if (t.isEmpty()) {
            return mapOf("status", "unknown", "value", UNKNOWN, "raw", t, "location", loc, "currency", UNKNOWN);
        }
        if (ccy.isEmpty()) {
            return mapOf("status", "invalid", "value", UNKNOWN, "raw", t, "location", loc, "currency", UNKNOWN,
                    "why", "this summary total has no currency of its own and the statement declares no account currency");
        }
        if (!FinioIso20022.isDecimal(t)) {
            return mapOf("status", "invalid", "value", UNKNOWN, "raw", t, "location", loc, "currency", ccy,
                    "why", "'" + t + "' is not a decimal amount");
        }
        Object m = FinioIso20022.moneyOf(ccy, t);
        if (m == UNKNOWN) {
            return mapOf("status", "invalid", "value", UNKNOWN, "raw", t, "location", loc, "currency", ccy,
                    "why", "'" + ccy + "' is not a currency this build knows");
        }
        return mapOf("status", "ok", "value", m, "raw", t, "location", loc, "currency", ccy);
    }

    private static String textOf(Object node, String path) {
        Object n = GbXml.find(node, path);
        if (GbXml.isUnknown(n)) {
            return "";
        }
        return FinioIso20022.trimAscii(GbXml.text(n));
    }

    public static List<Map<String, Object>> validateDoc(Finio.Document doc) {
        return validateDoc((Object) doc);
    }

    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> validateDoc(Object doc) {
        return new FinioCamtValues().validate(doc);
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> entryTotals(List<Map<String, Object>> recs, Map<String, Object> st) {
        Money credits = null;
        Money debits = null;
        List<Map<String, Object>> unusable = new ArrayList<>();
        boolean usable = true;
        String ccy = (String) st.get("currency");
        List<Integer> entries = (List<Integer>) st.get("entries");

        for (int ei : entries) {
            Map<String, Object> f = (Map<String, Object>) recs.get(ei).get("fields");
            Map<String, Object> a = (Map<String, Object>) f.get("amount");
            Map<String, Object> ind = (Map<String, Object>) f.get("indicator");
            if (!"ok".equals(a.get("status")) || !"ok".equals(ind.get("status"))) {
                usable = false;
                unusable.add(mapOf("code", "unreadable_entry", "severity", "error", "record", ei,
                        "message", "the entry at " + Finio.describeLocation((Map<String, ?>) a.get("location"))
                                + " cannot be totalled: " + whyOf(a) + whyOf(ind)));
            } else if (!ccy.isEmpty() && a.get("currency") != UNKNOWN && !ccy.equals(a.get("currency"))) {
                usable = false;
                unusable.add(mapOf("code", "uncountable_entry", "severity", "error", "record", ei,
                        "message", "the entry at " + Finio.describeLocation((Map<String, ?>) a.get("location"))
                                + " is in " + a.get("currency") + " and the statement is in " + ccy
                                + ", so it is in neither total"));
            } else {
                String iv = String.valueOf(ind.get("value"));
                Money val = (Money) a.get("value");
                if ("CRDT".equals(iv)) {
                    credits = credits == null ? val : credits.add(val);
                }
                if ("DBIT".equals(iv)) {
                    debits = debits == null ? val : debits.add(val);
                }
            }
        }
        Object cOut = credits != null ? credits : zero(ccy);
        Object dOut = debits != null ? debits : zero(ccy);
        return mapOf("credits", cOut, "debits", dOut, "usable", usable, "unusable", unusable);
    }

    private static Object zero(String ccy) {
        if (ccy.isEmpty()) {
            return UNKNOWN;
        }
        return FinioIso20022.moneyOf(ccy, "0");
    }

    private static String whyOf(Map<String, Object> f) {
        if (f.containsKey("why")) {
            return f.get("why") + " ";
        }
        if ("unknown".equals(f.get("status"))) {
            return "the element is absent ";
        }
        return "";
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> balanceOf(List<Map<String, Object>> recs, Map<String, Object> st, String code) {
        List<Integer> balances = (List<Integer>) st.get("balances");
        for (int bi : balances) {
            Map<String, Object> f = (Map<String, Object>) recs.get(bi).get("fields");
            Map<String, Object> fc = (Map<String, Object>) f.get("code");
            Map<String, Object> fa = (Map<String, Object>) f.get("amount");
            if ("ok".equals(fc.get("status")) && code.equals(fc.get("value")) && "ok".equals(fa.get("status"))) {
                return mapOf("amount", fa.get("value"),
                        "record", bi,
                        "indicator", ((Map<String, Object>) f.get("indicator")).get("value"),
                        "date", ((Map<String, Object>) f.get("date")).get("value"));
            }
        }
        return null;
    }


    public static Map<String, Object> writeDoc(Finio.Document doc) {
        return writeDoc((Object) doc);
    }

    public static Map<String, Object> writeDoc(Object doc) {
        Object text = Finio.documentSourceText(doc, camtSite(848, 44), camtSite(848, 51), camtSite(848, 5));
        if (!(text instanceof String || text instanceof Finio.Raw)) {
            throw camtSite(848, 5).error(5001, "xml.parse expects a string");
        }
        String encoded;
        try {
            encoded = GbXml.encode(GbXml.parse(text.toString()), false);
        } catch (GbXmlException e) {
            throw camtSite(848, 5).error(5001, e.getMessage());
        }
        return mapOf("text", encoded,
                "loss", List.of(Finio.lossNote("narrowed", mapOf(
                        "why", "this document was re-serialized from its parsed form: "
                                + "attribute order, insignificant whitespace and the XML "
                                + "declaration are reconstructed, so the bytes differ from "
                                + "the source even where every value is preserved"))));
    }

    public static Map<String, Object> registryEntry() {
        return mapOf(
                "id", "iso20022.camt053",
                "name", "ISO 20022 camt.053 bank-to-customer statement",
                "family", "cash management",
                "domain", "bank account statements",
                "authority", "ISO 20022 Registration Management Group",
                "description", "XML statement: a group header, then one statement per account carrying the account's identification and currency, opening and closing balances, an optional transaction summary, and one entry per booked movement with its amount, currency, direction and dates.",
                "representation", "hierarchical XML, namespaced by message version",
                "transport", "file or message, delivered by the account servicer",
                "known_revisions", List.of(
                        "camt.053.001.02", "camt.053.001.03", "camt.053.001.04",
                        "camt.053.001.05", "camt.053.001.06", "camt.053.001.07",
                        "camt.053.001.08", "camt.053.001.09", "camt.053.001.10",
                        "camt.053.001.11", "camt.053.001.12", "camt.053.001.13",
                        "camt.053.001.14"),
                "specification_sources", List.of(
                        mapOf("source_type", "standards_body",
                                "source_url_or_reference", "ISO 20022 message definitions catalogue: https://www.iso20022.org/iso-20022-message-definitions?search=camt.053",
                                "date_retrieved", "2026-09-15",
                                "note", "confirms the message definitions and XSDs are published without charge, and lists camt.053 versions 001.02 through 001.14. THE CATALOGUE WAS RETRIEVED; NO SCHEMA WAS DOWNLOADED, and nothing in this adapter has been checked against one.")),
                "acquisition_class", "OPEN",
                "spec_public", true,
                "spec_acquisition_method", "Free download from the ISO 20022 catalogue; no registration, purchase or membership. Not yet done.",
                "implementation_allowed", true,
                "spec_redistribution_allowed", false,
                "sample_redistribution_allowed", false,
                "state", "discovered",
                "recognition_status", "implemented",
                "read_status", "implemented",
                "write_status", "re-serialization only; this adapter does not originate a statement",
                "validation_status", "implemented",
                "test_vectors", List.of(
                        mapOf("name", "tests/finio/camt/*.xml",
                                "source_url_or_reference", "generated by tools/make_camt_fixture.py in this repository",
                                "date_retrieved", "2026-09-14",
                                "licence", "Apache-2.0 (this project)",
                                "usage", "permitted", "redistribution", "permitted",
                                "note", "written here. NO FOREIGN camt.053 VECTOR HAS BEEN OBTAINED: the Goldman Sachs published samples returned HTTP 403 to an automated fetch on 2026-09-15, which is UNAVAILABILITY AND NOT A PROHIBITION -- a person may retrieve them by hand. Until one is read this adapter has still never met a bank's statement, which is why its recognition_status and read_status stay `implemented` where the NACHA adapter's are now `verified`.")),
                "known_variants", List.of(),
                "known_extensions", List.of(),
                "maintenance_priority", "active",
                "watch_sources", List.of(
                        mapOf("kind", "version_catalogue",
                                "reference", "https://www.iso20022.org/iso-20022-message-definitions",
                                "watching", "a camt.053 version beyond 001.14, or a change to the versions this adapter refuses by name")),
                "last_reviewed", "2026-09-14",
                "next_review_due", "2027-09-14");
    }

    public static Finio.Adapter adapter() {
        return Finio.adapter(new Finio.Adapter(
                "iso20022.camt053",
                revisions(),
                FinioCamt::recognise,
                FinioCamt::readSource,
                FinioCamt::validateDoc,
                FinioCamt::writeDoc,
                null,
                registryEntry(),
                false).withDocuments(FinioCamt::validateDoc, FinioCamt::writeDoc, null));
    }

    private static GbOps.Site camtSite(int line, int column) {
        return new GbOps.Site("stdlib/finio_camt.bas", line, column);
    }

    private static Map<String, Object> mapOf(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }
}
