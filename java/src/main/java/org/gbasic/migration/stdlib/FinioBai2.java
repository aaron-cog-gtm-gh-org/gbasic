package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbPrint;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class FinioBai2 {
    private static final List<String> RECORD_CODES = List.of("01", "02", "03", "16", "49", "88", "98", "99");

    private FinioBai2() {}

    public static List<String> recordCodes() {
        return RECORD_CODES;
    }

    public static String recordKind(String code) {
        return switch (code) {
            case "01" -> "file_header";
            case "02" -> "group_header";
            case "03" -> "account_identifier";
            case "16" -> "transaction_detail";
            case "49" -> "account_trailer";
            case "88" -> "continuation";
            case "98" -> "group_trailer";
            case "99" -> "file_trailer";
            default -> "unknown";
        };
    }

    public static Map<String, Object> recognise(Finio.Raw text) {
        if (text.bytes().length == 0) {
            return mapOf("classification", "unknown",
                    "reasons", List.of("the source is empty"));
        }
        Finio.Source src = Finio.openText(text, Map.of(
                "format", "bai2",
                "revision", "2",
                "framing", "terminated",
                "record_terminator", "/"));
        List<Folded> recs = fold(src.records(), src.terminators());
        if (recs.isEmpty()) {
            return mapOf("classification", "unknown",
                    "reasons", List.of("the source has no records"));
        }
        String first = codeOf(recs.get(0).text);
        if (!"01".equals(first)) {
            return mapOf("classification", "unknown",
                    "reasons", List.of("first record does not begin with a BAI2 file header code (01)"));
        }
        int known = 0;
        int unknownCodes = 0;
        for (Folded r : recs) {
            String c = codeOf(r.text);
            if (RECORD_CODES.contains(c)) {
                known++;
            } else {
                unknownCodes++;
            }
        }
        List<String> reasons = new ArrayList<>();
        reasons.add("begins with a BAI2 file header (01)");
        reasons.add(recs.size() + " records, " + known + " carrying a BAI2 record code");
        if (unknownCodes > 0) {
            reasons.add(unknownCodes + " record(s) carry a code this format does not define");
        }
        String last = codeOf(recs.get(recs.size() - 1).text);
        if (!"99".equals(last)) {
            reasons.add("the file does not end with a file trailer (99); the last record is '" + last + "'");
            return mapOf("classification", "possible",
                    "framing", "terminated",
                    "record_terminator", "/",
                    "reasons", reasons);
        }
        reasons.add("and it ends with a file trailer (99)");
        List<String> fields = splitFields(recs.get(0).text);
        String ver = fields.size() > 8 ? trimAscii(fields.get(8)) : "";
        if ("2".equals(ver)) {
            reasons.add("and the file header declares version 2");
            String cls = unknownCodes > 0 ? "strong" : "exact";
            return mapOf("classification", cls,
                    "revision", "2",
                    "framing", "terminated",
                    "record_terminator", "/",
                    "reasons", reasons);
        }
        reasons.add("but the file header declares version '" + ver + "', not 2");
        return mapOf("classification", "strong",
                "framing", "terminated",
                "record_terminator", "/",
                "reasons", reasons);
    }

    private record Folded(String text, int folded) {}

    private static String codeOf(String t) {
        int at = t.indexOf(',');
        if (at < 0) {
            return trimAscii(t);
        }
        return trimAscii(t.substring(0, at));
    }

    private static List<Folded> fold(List<Finio.Raw> raw, List<Finio.Raw> terminators) {
        List<Folded> out = new ArrayList<>();
        for (int i = 0; i < raw.size(); i++) {
            String piece = raw.get(i).toString();
            String c = codeOf(piece);
            boolean afterSlash = i > 0 && (i - 1) < terminators.size() && "/".equals(terminators.get(i - 1).toString());
            if (!out.isEmpty() && afterSlash && !RECORD_CODES.contains(c)) {
                int k = out.size() - 1;
                Folded prev = out.get(k);
                out.set(k, new Folded(prev.text + "/" + piece, prev.folded + 1));
            } else {
                out.add(new Folded(piece, 0));
            }
        }
        return out;
    }

    private static List<String> splitFields(String t) {
        List<String> out = new ArrayList<>();
        int n = t.length();
        int start = 0;
        for (int i = 0; i <= n; i++) {
            if (i == n) {
                out.add(t.substring(start, i));
            } else if (t.charAt(i) == ',') {
                out.add(t.substring(start, i));
                start = i + 1;
            }
        }
        return out;
    }

    private static String restFrom(String t, int index) {
        int n = t.length();
        int seen = 0;
        for (int i = 0; i < n; i++) {
            if (t.charAt(i) == ',') {
                seen++;
                if (seen == index) {
                    return t.substring(i + 1);
                }
            }
        }
        return "";
    }

    public static Map<String, Object> readSource(Finio.Source src, Object revision) {
        List<Folded> folded = fold(src.records(), src.terminators());
        List<Map<String, Object>> records = new ArrayList<>();
        List<Map<String, Object>> loss = new ArrayList<>();
        for (int i = 0; i < folded.size(); i++) {
            Folded fr = folded.get(i);
            String code = codeOf(fr.text);
            String kind = recordKind(code);
            Map<String, Object> rec = new LinkedHashMap<>();
            rec.put("index", i);
            rec.put("kind", kind);
            rec.put("code", code);
            rec.put("raw", fr.text);
            rec.put("folded", fr.folded);
            rec.put("continues", UNKNOWN);
            rec.put("fields", new LinkedHashMap<String, Object>());
            records.add(rec);
            if ("unknown".equals(kind)) {
                String snippet = fr.text.length() > 40 ? fr.text.substring(0, 40) : fr.text;
                loss.add(Finio.lossNote("uninterpreted", mapOf(
                        "record", i,
                        "raw", snippet,
                        "why", "record code '" + code + "' is not one this format defines; the text is kept")));
            }
        }
        for (int k = 0; k < records.size(); k++) {
            Map<String, Object> r = records.get(k);
            String kind = (String) r.get("kind");
            if (!"continuation".equals(kind) && !"unknown".equals(kind)) {
                List<String> fields = new ArrayList<>(splitFields((String) r.get("raw")));
                int j = k + 1;
                while (j < records.size() && "continuation".equals(records.get(j).get("kind"))) {
                    List<String> more = splitFields((String) records.get(j).get("raw"));
                    for (int m = 1; m < more.size(); m++) {
                        fields.add(more.get(m));
                    }
                    records.get(j).put("continues", k);
                    j++;
                }
                r.put("fields", fieldsFrom(kind, fields, (String) r.get("raw"), k));
            }
        }
        return mapOf("records", records, "entities", entities(records), "loss", loss);
    }

    private static Map<String, Object> at(int row, int column) {
        return Finio.location("delimited", Map.of("row", row, "column", column));
    }

    private static Map<String, Object> textField(List<String> fields, int idx, int row) {
        if (idx >= fields.size()) {
            return mapOf("status", "unknown", "value", UNKNOWN, "raw", UNKNOWN,
                    "location", at(row, idx),
                    "why", "the record has only " + fields.size() + " fields");
        }
        String raw = fields.get(idx);
        String body = trimAscii(raw);
        if (body.isEmpty()) {
            return mapOf("status", "unknown", "value", UNKNOWN, "raw", raw, "location", at(row, idx));
        }
        return mapOf("status", "ok", "value", body, "raw", raw, "location", at(row, idx));
    }

    private static Map<String, Object> amountField(List<String> fields, int idx, int row) {
        Map<String, Object> f = textField(fields, idx, row);
        if (!"ok".equals(f.get("status"))) {
            return f;
        }
        String value = (String) f.get("value");
        String body = value;
        boolean neg = false;
        if (body.startsWith("-")) {
            neg = true;
            body = body.substring(1);
        } else if (body.startsWith("+")) {
            body = body.substring(1);
        }
        if (!allDigits(body)) {
            return mapOf("status", "invalid", "value", UNKNOWN, "raw", f.get("raw"),
                    "location", f.get("location"),
                    "why", "'" + value + "' is not an amount in minor units");
        }
        BigInteger cents = new BigInteger(body);
        if (neg) {
            cents = cents.negate();
        }
        return mapOf("status", "ok", "value", cents, "raw", f.get("raw"),
                "location", f.get("location"), "cents", cents);
    }

    private static Map<String, Object> countField(List<String> fields, int idx, int row) {
        Map<String, Object> f = textField(fields, idx, row);
        if (!"ok".equals(f.get("status"))) {
            return f;
        }
        String value = (String) f.get("value");
        if (!allDigits(value)) {
            return mapOf("status", "invalid", "value", UNKNOWN, "raw", f.get("raw"),
                    "location", f.get("location"),
                    "why", "'" + value + "' is not a count");
        }
        return mapOf("status", "ok", "value", new BigInteger(value), "raw", f.get("raw"),
                "location", f.get("location"));
    }

    private static int fundsExtra(List<String> f, int idx, int row) {
        Map<String, Object> ft = textField(f, idx, row);
        if (!"ok".equals(ft.get("status"))) {
            return 0;
        }
        String v = (String) ft.get("value");
        if ("S".equals(v)) {
            return 3;
        }
        if ("V".equals(v)) {
            return 2;
        }
        if ("D".equals(v)) {
            Map<String, Object> nd = countField(f, idx + 1, row);
            if ("ok".equals(nd.get("status"))) {
                return 1 + ((BigInteger) nd.get("value")).intValueExact() * 2;
            }
            return 1;
        }
        return 0;
    }

    private static boolean allDigits(String s) {
        if (s.isEmpty()) {
            return false;
        }
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }

    private static Map<String, Object> fieldsFrom(String kind, List<String> f, String t, int row) {
        return switch (kind) {
            case "file_header" -> mapOf(
                    "sender_id", textField(f, 1, row),
                    "receiver_id", textField(f, 2, row),
                    "file_creation_date", textField(f, 3, row),
                    "file_creation_time", textField(f, 4, row),
                    "file_id", textField(f, 5, row),
                    "physical_record_length", countField(f, 6, row),
                    "block_size", countField(f, 7, row),
                    "version_number", textField(f, 8, row));
            case "group_header" -> mapOf(
                    "ultimate_receiver_id", textField(f, 1, row),
                    "originator_id", textField(f, 2, row),
                    "group_status", textField(f, 3, row),
                    "as_of_date", textField(f, 4, row),
                    "as_of_time", textField(f, 5, row),
                    "currency_code", textField(f, 6, row),
                    "as_of_date_modifier", textField(f, 7, row));
            case "account_identifier" -> {
                List<Map<String, Object>> summaries = new ArrayList<>();
                int j = 3;
                while (j < f.size()) {
                    Map<String, Object> tc = textField(f, j, row);
                    Map<String, Object> ft = textField(f, j + 3, row);
                    if ("ok".equals(tc.get("status"))) {
                        summaries.add(mapOf(
                                "type_code", tc,
                                "amount", amountField(f, j + 1, row),
                                "item_count", countField(f, j + 2, row),
                                "funds_type", ft));
                    }
                    j += 4 + fundsExtra(f, j + 3, row);
                }
                yield mapOf(
                        "customer_account_number", textField(f, 1, row),
                        "currency_code", textField(f, 2, row),
                        "summaries", summaries);
            }
            case "transaction_detail" -> {
                Map<String, Object> ft = textField(f, 3, row);
                int after = 4 + fundsExtra(f, 3, row);
                String rest = restFrom(t, after + 2);
                yield mapOf(
                        "type_code", textField(f, 1, row),
                        "amount", amountField(f, 2, row),
                        "funds_type", ft,
                        "bank_reference_number", textField(f, after, row),
                        "customer_reference_number", textField(f, after + 1, row),
                        "text", mapOf("status", "ok", "value", trimAscii(rest),
                                "raw", rest, "location", at(row, after + 2)));
            }
            case "account_trailer" -> mapOf(
                    "account_control_total", amountField(f, 1, row),
                    "number_of_records", countField(f, 2, row));
            case "group_trailer" -> mapOf(
                    "group_control_total", amountField(f, 1, row),
                    "number_of_accounts", countField(f, 2, row),
                    "number_of_records", countField(f, 3, row));
            case "file_trailer" -> mapOf(
                    "file_control_total", amountField(f, 1, row),
                    "number_of_groups", countField(f, 2, row),
                    "number_of_records", countField(f, 3, row));
            case "continuation" -> {
                String rest = restFrom(t, 1);
                yield mapOf("text", mapOf("status", "ok", "value", trimAscii(rest),
                        "raw", rest, "location", at(row, 1)));
            }
            default -> new LinkedHashMap<>();
        };
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> entities(List<Map<String, Object>> records) {
        Object header = UNKNOWN;
        Object trailer = UNKNOWN;
        List<Map<String, Object>> groups = new ArrayList<>();
        Map<String, Object> g = null;
        Map<String, Object> a = null;
        for (Map<String, Object> r : records) {
            String kind = (String) r.get("kind");
            int idx = (int) r.get("index");
            switch (kind) {
                case "file_header" -> header = idx;
                case "group_header" -> g = mapOf("header", idx, "accounts", new ArrayList<Map<String, Object>>(), "trailer", UNKNOWN);
                case "account_identifier" -> {
                    if (g != null) {
                        a = mapOf("identifier", idx, "transactions", new ArrayList<Integer>(), "trailer", UNKNOWN);
                    }
                }
                case "transaction_detail" -> {
                    if (a != null) {
                        ((List<Integer>) a.get("transactions")).add(idx);
                    }
                }
                case "account_trailer" -> {
                    if (a != null && g != null) {
                        a.put("trailer", idx);
                        ((List<Map<String, Object>>) g.get("accounts")).add(a);
                        a = null;
                    }
                }
                case "group_trailer" -> {
                    if (g != null) {
                        g.put("trailer", idx);
                        groups.add(g);
                        g = null;
                    }
                }
                case "file_trailer" -> trailer = idx;
                default -> {}
            }
        }
        if (a != null && g != null) {
            ((List<Map<String, Object>>) g.get("accounts")).add(a);
        }
        if (g != null) {
            groups.add(g);
        }
        return mapOf("header", header, "groups", groups, "trailer", trailer);
    }

    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> validateDoc(Finio.Document doc) {
        return validateDoc((Object) doc);
    }

    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> validateDoc(Object doc) {
        List<Map<String, Object>> issues = new ArrayList<>();
        Object records = Finio.documentField(doc, "records", baiSite(559, 15), baiSite(559, 5));
        int n = GbOps.count(records, baiSite(560, 5));
        Object ent = Finio.documentField(doc, "entities", baiSite(561, 15), baiSite(561, 5));
        if (GbOps.field(ent, "header", baiSite(562, 22), baiSite(562, 5)) == UNKNOWN) {
            issues.add(mapOf("code", "missing_file_header", "severity", "error",
                    "message", "the file has no file header record (01)"));
        }
        Object trailer = GbOps.field(ent, "trailer", baiSite(566, 22), baiSite(566, 5));
        if (trailer == UNKNOWN) {
            issues.add(mapOf("code", "missing_file_trailer", "severity", "error",
                    "message", "the file has no file trailer record (99)"));
        }
        List<?> rows = GbOps.iterable(records, baiSite(570, 5));
        for (Object row : rows) {
            Object kind = GbOps.field(row, "kind", baiSite(571, 14), baiSite(571, 19));
            if (GbOps.condition(GbOps.compare(GbOps.Comparison.EQ, kind, "unknown", baiSite(571, 19)), baiSite(571, 9))) {
                Object index = GbOps.field(row, "index", baiSite(573, 40), baiSite(572, 13));
                Object code = GbOps.field(row, "code", baiSite(574, 74), baiSite(572, 13));
                issues.add(mapOf("code", "record_code", "severity", "error",
                        "record", index,
                        "message", "record " + GbPrint.format(index) + " carries code '" + GbPrint.format(code)
                                + "', which this format does not define",
                        "found", code));
            }
        }
        BigInteger fileTotal = BigInteger.ZERO;
        List<Map<String, Object>> recs = (List<Map<String, Object>>) rows;
        List<?> groups = GbOps.iterable(GbOps.field(ent, "groups", baiSite(580, 23), baiSite(580, 5)), baiSite(580, 5));
        for (Object group : groups) {
            Object groupTrailer = GbOps.field(group, "trailer", baiSite(581, 24), baiSite(581, 9));
            Map<String, Object> g = (Map<String, Object>) group;
            if (groupTrailer == UNKNOWN) {
                Object header = GbOps.field(group, "header", baiSite(583, 39), baiSite(582, 13));
                issues.add(mapOf("code", "missing_group_trailer", "severity", "error",
                        "record", header,
                        "message", "the group beginning at record " + GbPrint.format(header) + " has no trailer (98)"));
            }
            BigInteger groupTotal = BigInteger.ZERO;
            List<Map<String, Object>> accounts = (List<Map<String, Object>>) g.get("accounts");
            for (Map<String, Object> a : accounts) {
                Map<String, Object> t = accountTotal(recs, a);
                if (a.get("trailer") == UNKNOWN) {
                    issues.add(mapOf("code", "missing_account_trailer", "severity", "error",
                            "record", a.get("identifier"),
                            "message", "the account beginning at record " + a.get("identifier") + " has no trailer (49)"));
                } else {
                    int aTrailer = (int) a.get("trailer");
                    int aIdent = (int) a.get("identifier");
                    Map<String, Object> c = (Map<String, Object>) recs.get(aTrailer).get("fields");
                    BigInteger acctTot = (BigInteger) t.get("total");
                    groupTotal = groupTotal.add(acctTot);
                    issues.addAll(compare(c, "account_control_total", acctTot, aTrailer,
                            "account_control_total", "the account trailer's control total is"));
                    issues.addAll(compare(c, "number_of_records", BigInteger.valueOf(counted(recs, aIdent, aTrailer)), aTrailer,
                            "account_record_count", "the account trailer counts"));
                }
            }
            if (g.get("trailer") != UNKNOWN) {
                int gTrailer = (int) g.get("trailer");
                int gHeader = (int) g.get("header");
                Map<String, Object> gc = (Map<String, Object>) recs.get(gTrailer).get("fields");
                fileTotal = fileTotal.add(groupTotal);
                issues.addAll(compare(gc, "group_control_total", groupTotal, gTrailer,
                        "group_control_total", "the group trailer's control total is"));
                issues.addAll(compare(gc, "number_of_accounts", BigInteger.valueOf(accounts.size()), gTrailer,
                        "group_account_count", "the group trailer counts"));
                issues.addAll(compare(gc, "number_of_records", BigInteger.valueOf(counted(recs, gHeader, gTrailer)), gTrailer,
                        "group_record_count", "the group trailer counts"));
            }
        }
        if (trailer != UNKNOWN) {
            GbOps.index(records, trailer, baiSite(614, 18));
            int fTrailer = (int) GbOps.number(trailer).doubleValue();
            Map<String, Object> fc = (Map<String, Object>) recs.get(fTrailer).get("fields");
            issues.addAll(compare(fc, "file_control_total", fileTotal, fTrailer,
                    "file_control_total", "the file trailer's control total is"));
            issues.addAll(compare(fc, "number_of_groups", BigInteger.valueOf(groups.size()), fTrailer,
                    "file_group_count", "the file trailer counts"));
            issues.addAll(compare(fc, "number_of_records", BigInteger.valueOf(counted(recs, 0, n - 1)), fTrailer,
                    "file_record_count", "the file trailer counts"));
        }
        return issues;
    }

    private static int counted(List<Map<String, Object>> recs, int first, int last) {
        int n = 0;
        for (int i = first; i <= last && i < recs.size(); i++) {
            if (!"unknown".equals(recs.get(i).get("kind"))) {
                n++;
            }
        }
        return n;
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> accountTotal(List<Map<String, Object>> recs, Map<String, Object> a) {
        BigInteger total = BigInteger.ZERO;
        int summed = 0;
        int unreadable = 0;
        int ident = (int) a.get("identifier");
        Map<String, Object> identFields = (Map<String, Object>) recs.get(ident).get("fields");
        List<Map<String, Object>> summaries = (List<Map<String, Object>>) identFields.get("summaries");
        for (Map<String, Object> s : summaries) {
            Map<String, Object> amt = (Map<String, Object>) s.get("amount");
            String status = (String) amt.get("status");
            if ("ok".equals(status)) {
                total = total.add((BigInteger) amt.get("cents"));
                summed++;
            } else if ("invalid".equals(status)) {
                unreadable++;
            }
        }
        List<Integer> txs = (List<Integer>) a.get("transactions");
        for (int ti : txs) {
            Map<String, Object> txFields = (Map<String, Object>) recs.get(ti).get("fields");
            Map<String, Object> amt = (Map<String, Object>) txFields.get("amount");
            String status = (String) amt.get("status");
            if ("ok".equals(status)) {
                total = total.add((BigInteger) amt.get("cents"));
                summed++;
            } else if ("invalid".equals(status)) {
                unreadable++;
            }
        }
        return mapOf("total", total, "amounts", summed, "unreadable", unreadable);
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> compare(Map<String, Object> fields, String concept, BigInteger want,
                                                     int recordIndex, String code, String phrase) {
        Map<String, Object> got = (Map<String, Object>) fields.get(concept);
        if (!"ok".equals(got.get("status"))) {
            return List.of(mapOf("code", code, "severity", "error", "record", recordIndex, "concept", concept,
                    "message", phrase + " unreadable; the records give " + want,
                    "expected", want.toString(), "found", String.valueOf(got.get("raw"))));
        }
        BigInteger val = (BigInteger) got.get("value");
        if (val.equals(want)) {
            return List.of();
        }
        return List.of(mapOf("code", code, "severity", "error", "record", recordIndex, "concept", concept,
                "message", phrase + " " + val + "; the records give " + want
                        + " (" + Finio.describeLocation((Map<String, ?>) got.get("location")) + ")",
                "expected", want.toString(), "found", val.toString()));
    }

    public static Map<String, Object> writeDoc(Finio.Document doc) {
        return writeDoc((Object) doc);
    }

    public static Map<String, Object> writeDoc(Object doc) {
        StringBuilder out = new StringBuilder();
        Object src = Finio.documentField(doc, "source", baiSite(716, 14), baiSite(716, 5));
        List<?> recs = GbOps.iterable(Finio.documentField(doc, "records", baiSite(718, 22), baiSite(718, 5)), baiSite(718, 5));
        for (int i = 0; i < recs.size(); i++) {
            Object terms = Finio.sourceField(src, "terminators", baiSite(720, 26), baiSite(720, 16));
            Object term = i < GbOps.count(terms, baiSite(720, 16)) ? GbOps.index(terms, i, baiSite(721, 35)) : "";
            Object raw = GbOps.field(recs.get(i), "raw", baiSite(723, 21), baiSite(723, 19));
            out.append(raw instanceof Finio.Raw r ? r.toString() : GbPrint.format(raw))
                    .append(term instanceof Finio.Raw r ? r.toString() : GbPrint.format(term));
        }
        return mapOf("text", out.toString(), "loss", List.of());
    }

    public static Map<String, Object> registryEntry() {
        return mapOf(
                "id", "bai2",
                "name", "BAI2 cash management balance reporting",
                "family", "cash management",
                "domain", "US bank balance and transaction reporting to corporate customers",
                "authority", "originally the Bank Administration Institute; the technical reference is now associated with ASC X9",
                "description", "Record-oriented and comma-delimited, hierarchical by file, group, account and transaction, with a numeric type-code vocabulary identifying each balance and activity kind, and a three-level control total.",
                "representation", "delimited text, variable-length records terminated by a slash, with continuation records",
                "transport", "file, delivered by the account servicer",
                "known_revisions", List.of("2"),
                "specification_sources", List.of(
                        mapOf("source_type", "standards_body",
                                "source_url_or_reference", "ASC X9 / BAI, Cash Management Balance Reporting Specifications Version 2 Technical Reference Manual (preview: https://webstore.ansi.org/preview-pages/ASCX9/preview_X9+BAI+Version+2-2009.pdf)",
                                "date_retrieved", "2026-09-15",
                                "note", "BAI no longer charges for the format specifications. The PREVIEW page was seen; the full manual was not retrieved."),
                        mapOf("source_type", "implementation_guide",
                                "source_url_or_reference", "Bank implementation guides published openly, e.g. HSBC (https://www.hsbcnet.com/-/media/hsbcnet/client-transition/bai2-ir-specs.pdf), East West Bank, Scotiabank, Bendigo Bank",
                                "date_retrieved", "2026-09-15",
                                "note", "several independent, freely downloadable field-level guides that agree"),
                        mapOf("source_type", "public_sample",
                                "source_url_or_reference", "the specification's own worked example, shipped by moov-io/bai2 as test/testdata/spec-section3.txt",
                                "date_retrieved", "2026-09-15",
                                "note", "SEVEN RECORDS WHOSE ARITHMETIC CAN BE CHECKED BY HAND: 500000 + 70000000 + 1500000 = 72000000, which is what its account trailer declares, and record counts of 3, 5 and 7 up the three levels. The structure and the control-total rule in this adapter were checked against it.")),
                "acquisition_class", "OPEN",
                "spec_public", true,
                "spec_acquisition_method", "Free. The format specifications are no longer charged for, and multiple banks publish complete field-level implementation guides.",
                "implementation_allowed", true,
                "spec_redistribution_allowed", false,
                "sample_redistribution_allowed", false,
                "state", "researched",
                "recognition_status", "implemented",
                "read_status", "implemented",
                "write_status", "re-emission only; this adapter does not originate a report",
                "validation_status", "implemented",
                "test_vectors", List.of(
                        mapOf("name", "tests/finio/bai2/*.bai",
                                "source_url_or_reference", "generated by tools/make_bai2_fixture.py in this repository",
                                "date_retrieved", "2026-09-15",
                                "licence", "Apache-2.0 (this project)",
                                "usage", "permitted", "redistribution", "permitted",
                                "note", "written here, from this project's model of the format"),
                        mapOf("name", "tests/finio/foreign_bai2/*.txt",
                                "source_url_or_reference", "https://github.com/moov-io/bai2 test/testdata -- files produced by a DIFFERENT implementation, plus the specification's own worked example",
                                "date_retrieved", "2026-09-15",
                                "licence", "Apache-2.0, Copyright The Moov Authors",
                                "usage", "permitted", "redistribution", "permitted",
                                "note", "redistributed unmodified under section 4 with the licence alongside. READ BEFORE THIS ADAPTER WAS WRITTEN, which is why the framing is right: they showed that the record separator is a slash rather than a newline, that a text-bearing record often has no terminator at all, and that text fields contain slashes.")),
                "known_variants", List.of(
                        "two whole records packed onto one physical line, separated by the slash terminator",
                        "text fields containing the slash terminator, which shatters a reader that splits on every slash",
                        "block padding: a record of fifteen 1s appears in one real sample",
                        "a continuation record using a colon instead of a comma after the code"),
                "known_extensions", List.of(),
                "maintenance_priority", "periodic",
                "watch_sources", List.of(
                        mapOf("kind", "registry_page",
                                "reference", "https://webstore.ansi.org/preview-pages/ASCX9/preview_X9+BAI+Version+2-2009.pdf",
                                "watching", "a version beyond 2 appearing, or the specification ceasing to be free")),
                "last_reviewed", "2026-09-15",
                "next_review_due", "2027-09-15");
    }

    public static Finio.Adapter adapter() {
        return Finio.adapter(new Finio.Adapter(
                "bai2",
                List.of("2"),
                FinioBai2::recognise,
                FinioBai2::readSource,
                FinioBai2::validateDoc,
                FinioBai2::writeDoc,
                null,
                registryEntry(),
                true).withDocuments(FinioBai2::validateDoc, FinioBai2::writeDoc, null));
    }

    private static GbOps.Site baiSite(int line, int column) {
        return new GbOps.Site("stdlib/finio_bai2.bas", line, column);
    }

    private static String trimAscii(String s) {
        return FinioIso20022.trimAscii(s);
    }

    private static Map<String, Object> mapOf(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }
}
