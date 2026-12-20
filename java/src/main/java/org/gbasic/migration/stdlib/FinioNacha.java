package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.runtime.GbWarnings;
import org.gbasic.migration.runtime.Money;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class FinioNacha {
    private static final List<String> RECORD_KINDS = List.of(
            "file_header", "batch_header", "entry_detail", "addenda",
            "batch_control", "file_control", "padding");
    private static final List<String> RETURN_CODES = List.of("21", "26", "31", "36", "41", "46", "51", "56");
    private static final List<String> CREDIT_CODES = List.of(
            "22", "23", "24", "32", "33", "34", "42", "43", "44", "52", "53", "54",
            "21", "31", "41", "51");
    private static final List<String> DEBIT_CODES = List.of(
            "27", "28", "29", "37", "38", "39", "47", "48", "49", "55", "56",
            "26", "36", "46");
    private static final List<String> AMOUNT_CONCEPTS = List.of(
            "amount", "total_debit_amount", "total_credit_amount");
    private static final List<String> COUNT_CONCEPTS = List.of(
            "entry_addenda_count", "entry_hash", "batch_count", "block_count",
            "batch_number", "addenda_sequence_number", "entry_detail_sequence_number");
    private static final byte[] PADDING_94 = "9".repeat(94).getBytes(StandardCharsets.UTF_8);

    private FinioNacha() {}

    public static List<Finio.Field> layoutFileHeader() {
        return Finio.layout(List.of(
                new Finio.Field("record_type", 0, 1),
                new Finio.Field("priority_code", 1, 2),
                new Finio.Field("immediate_destination", 3, 10),
                new Finio.Field("immediate_origin", 13, 10),
                new Finio.Field("file_creation_date", 23, 6),
                new Finio.Field("file_creation_time", 29, 4),
                new Finio.Field("file_id_modifier", 33, 1),
                new Finio.Field("record_size", 34, 3),
                new Finio.Field("blocking_factor", 37, 2),
                new Finio.Field("format_code", 39, 1),
                new Finio.Field("immediate_destination_name", 40, 23),
                new Finio.Field("immediate_origin_name", 63, 23),
                new Finio.Field("reference_code", 86, 8)));
    }

    public static List<Finio.Field> layoutBatchHeader() {
        return Finio.layout(List.of(
                new Finio.Field("record_type", 0, 1),
                new Finio.Field("service_class_code", 1, 3),
                new Finio.Field("company_name", 4, 16),
                new Finio.Field("company_discretionary_data", 20, 20),
                new Finio.Field("company_identification", 40, 10),
                new Finio.Field("standard_entry_class_code", 50, 3),
                new Finio.Field("company_entry_description", 53, 10),
                new Finio.Field("company_descriptive_date", 63, 6),
                new Finio.Field("effective_entry_date", 69, 6),
                new Finio.Field("settlement_date", 75, 3),
                new Finio.Field("originator_status_code", 78, 1),
                new Finio.Field("originating_dfi_identification", 79, 8),
                new Finio.Field("batch_number", 87, 7)));
    }

    public static List<Finio.Field> layoutEntryDetail() {
        return Finio.layout(List.of(
                new Finio.Field("record_type", 0, 1),
                new Finio.Field("transaction_code", 1, 2),
                new Finio.Field("receiving_dfi_identification", 3, 8),
                new Finio.Field("check_digit", 11, 1),
                new Finio.Field("dfi_account_number", 12, 17),
                new Finio.Field("amount", 29, 10),
                new Finio.Field("individual_identification_number", 39, 15),
                new Finio.Field("individual_name", 54, 22),
                new Finio.Field("discretionary_data", 76, 2),
                new Finio.Field("addenda_record_indicator", 78, 1),
                new Finio.Field("trace_number", 79, 15)));
    }

    public static List<Finio.Field> layoutAddenda() {
        return Finio.layout(List.of(
                new Finio.Field("record_type", 0, 1),
                new Finio.Field("addenda_type_code", 1, 2),
                new Finio.Field("payment_related_information", 3, 80),
                new Finio.Field("addenda_sequence_number", 83, 4),
                new Finio.Field("entry_detail_sequence_number", 87, 7)));
    }

    public static List<Finio.Field> layoutAddendaReturn() {
        return Finio.layout(List.of(
                new Finio.Field("record_type", 0, 1),
                new Finio.Field("addenda_type_code", 1, 2),
                new Finio.Field("return_reason_code", 3, 3),
                new Finio.Field("original_entry_trace_number", 6, 15),
                new Finio.Field("date_of_death", 21, 6),
                new Finio.Field("original_receiving_dfi", 27, 8),
                new Finio.Field("addenda_information", 35, 44),
                new Finio.Field("trace_number", 79, 15)));
    }

    public static List<Finio.Field> layoutAddendaNoc() {
        return Finio.layout(List.of(
                new Finio.Field("record_type", 0, 1),
                new Finio.Field("addenda_type_code", 1, 2),
                new Finio.Field("change_code", 3, 3),
                new Finio.Field("original_entry_trace_number", 6, 15),
                new Finio.Field("reserved", 21, 6),
                new Finio.Field("original_receiving_dfi", 27, 8),
                new Finio.Field("corrected_data", 35, 29),
                new Finio.Field("reserved_2", 64, 15),
                new Finio.Field("trace_number", 79, 15)));
    }

    public static List<Finio.Field> addendaLayoutFor(Finio.Raw raw) {
        String t = byteSlice(raw.bytes(), 1, 2);
        return switch (t) {
            case "05" -> layoutAddenda();
            case "99" -> layoutAddendaReturn();
            case "98" -> layoutAddendaNoc();
            default -> null;
        };
    }

    public static List<Finio.Field> layoutBatchControl() {
        return Finio.layout(List.of(
                new Finio.Field("record_type", 0, 1),
                new Finio.Field("service_class_code", 1, 3),
                new Finio.Field("entry_addenda_count", 4, 6),
                new Finio.Field("entry_hash", 10, 10),
                new Finio.Field("total_debit_amount", 20, 12),
                new Finio.Field("total_credit_amount", 32, 12),
                new Finio.Field("company_identification", 44, 10),
                new Finio.Field("message_authentication_code", 54, 19),
                new Finio.Field("reserved", 73, 6),
                new Finio.Field("originating_dfi_identification", 79, 8),
                new Finio.Field("batch_number", 87, 7)));
    }

    public static List<Finio.Field> layoutFileControl() {
        return Finio.layout(List.of(
                new Finio.Field("record_type", 0, 1),
                new Finio.Field("batch_count", 1, 6),
                new Finio.Field("block_count", 7, 6),
                new Finio.Field("entry_addenda_count", 13, 8),
                new Finio.Field("entry_hash", 21, 10),
                new Finio.Field("total_debit_amount", 31, 12),
                new Finio.Field("total_credit_amount", 43, 12),
                new Finio.Field("reserved", 55, 39)));
    }

    public static List<String> recordKinds() {
        return RECORD_KINDS;
    }

    public static List<Finio.Field> layoutFor(String kind) {
        return layoutFor((Object) kind);
    }

    private static List<Finio.Field> layoutForKnownKind(String kind) {
        return switch (kind) {
            case "file_header" -> layoutFileHeader();
            case "batch_header" -> layoutBatchHeader();
            case "entry_detail" -> layoutEntryDetail();
            case "addenda" -> layoutAddenda();
            case "batch_control" -> layoutBatchControl();
            case "file_control" -> layoutFileControl();
            default -> throw new IllegalArgumentException("finio_nacha: no layout for record kind '" + kind + "'");
        };
    }

    public static List<Finio.Field> layoutFor(Object kind) {
        for (int i = 0; i < RECORD_KINDS.size() - 1; i++) {
            String candidate = RECORD_KINDS.get(i);
            int line = 193 + 3 * i;
            var site = new GbOps.Site("stdlib/finio_nacha.bas", line, 13);
            if (GbOps.condition(GbOps.compare(GbOps.Comparison.EQ, kind, candidate, site),
                    new GbOps.Site(site.source(), line, 5))) {
                return layoutForKnownKind(candidate);
            }
        }
        throw new GbOps.Site("stdlib/finio_nacha.bas", 211, 5)
                .error(2000, "finio_nacha: no layout for record kind '" + GbPrint.format(kind) + "'");
    }

    public static int recordLength() {
        return 94;
    }

    public static List<String> returnCodes() {
        return RETURN_CODES;
    }

    public static List<String> creditCodes() {
        return CREDIT_CODES;
    }

    public static List<String> debitCodes() {
        return DEBIT_CODES;
    }

    public static String directionOf(String code) {
        if (CREDIT_CODES.contains(code)) {
            return "credit";
        }
        if (DEBIT_CODES.contains(code)) {
            return "debit";
        }
        return "unknown";
    }

    public static Map<String, Object> recognise(Finio.Raw text) {
        List<String> reasons = new ArrayList<>();
        byte[] bytes = text.bytes();
        int total = bytes.length;
        if (total == 0) {
            return mapOf("classification", "unknown", "reasons", List.of("the source is empty"));
        }
        String framing = "lines";
        int reclen = 0;
        if (FinioIso20022.indexOf(bytes, new byte[]{'\n'}, 0) < 0) {
            if (total % 94 != 0) {
                return mapOf("classification", "unknown",
                        "reasons", List.of("no record separator and the length (" + total + ") is not a multiple of 94"));
            }
            framing = "fixed";
            reclen = 94;
            reasons.add("no record separator; " + (total / 94) + " blocked 94-byte records");
        }
        Finio.Source src = Finio.openText(text, Map.of(
                "format", "aba.nacha",
                "revision", "unresolved",
                "framing", framing,
                "record_length", reclen));
        List<Finio.Raw> recs = src.records();
        int n = recs.size();
        if (n == 0) {
            return mapOf("classification", "unknown", "framing", framing, "record_length", reclen,
                    "reasons", List.of("the source holds no records"));
        }
        if (recs.get(n - 1).bytes().length == 0) {
            n--;
        }
        if (n == 0) {
            return mapOf("classification", "unknown", "framing", framing, "record_length", reclen,
                    "reasons", List.of("the source holds no records"));
        }

        int shortCnt = 0;
        int overCnt = 0;
        int wideCnt = 0;
        for (int i = 0; i < n; i++) {
            byte[] rb = recs.get(i).bytes();
            int w = rb.length;
            if (w > 94) {
                overCnt++;
                if (codePointLength(rb) == 94) {
                    wideCnt++;
                }
            } else if (w < 94) {
                shortCnt++;
            }
        }
        if (overCnt - wideCnt > 0) {
            return mapOf("classification", "unknown", "framing", framing, "record_length", reclen,
                    "reasons", List.of((overCnt - wideCnt) + " of " + n
                            + " records are LONGER than 94 bytes and 94 codepoints, so this is not 94-byte framing"));
        }
        if (wideCnt > 0) {
            reasons.add(wideCnt + " record(s) hold non-ASCII bytes -- 94 codepoints but more than 94 bytes, which this format does not permit");
        }
        if (shortCnt > 0) {
            reasons.add(n + " records, " + shortCnt + " of them short of 94 bytes -- trailing blanks appear to have been stripped");
        } else {
            reasons.add(n + " records, every one 94 bytes");
        }

        byte[] first = recs.get(0).bytes();
        String firstType = byteSlice(first, 0, 1);
        if (!"1".equals(firstType)) {
            return mapOf("classification", "unknown", "framing", framing, "record_length", reclen,
                    "reasons", List.of("the first record is type '" + firstType + "', not a file header (1)"));
        }
        SeqResult seq = sequenceOk(recs, n);
        if (!seq.ok) {
            reasons.add(seq.message);
            return mapOf("classification", "possible", "framing", framing, "record_length", reclen, "reasons", reasons);
        }
        reasons.add("the record-type sequence is well formed");
        String size = byteSlice(first, 34, 3);
        String blocking = byteSlice(first, 37, 2);
        String fmt = byteSlice(first, 39, 1);
        if ("094".equals(size) && "10".equals(blocking) && "1".equals(fmt)) {
            reasons.add("the file header carries record size 094, blocking factor 10, format code 1");
            String cls = (shortCnt > 0 || wideCnt > 0) ? "strong" : "exact";
            return mapOf("classification", cls, "revision", UNKNOWN,
                    "framing", framing, "record_length", reclen, "reasons", reasons);
        }
        reasons.add("the file header's record size/blocking factor/format code are '" + size + "'/'" + blocking + "'/'" + fmt + "', not 094/10/1");
        return mapOf("classification", "strong", "revision", UNKNOWN,
                "framing", framing, "record_length", reclen, "reasons", reasons);
    }

    private record SeqResult(boolean ok, String message) {}

    private static SeqResult sequenceOk(List<Finio.Raw> recs, int n) {
        String state = "start";
        for (int i = 0; i < n; i++) {
            String t = byteSlice(recs.get(i).bytes(), 0, 1);
            switch (state) {
                case "start" -> {
                    if (!"1".equals(t)) {
                        return new SeqResult(false, "record " + i + " is type " + t + " where a file header was due");
                    }
                    state = "in_file";
                }
                case "in_file" -> {
                    if ("5".equals(t)) {
                        state = "in_batch";
                    } else if ("9".equals(t)) {
                        state = "after_file";
                    } else {
                        return new SeqResult(false, "record " + i + " is type " + t + " where a batch header or file control was due");
                    }
                }
                case "in_batch" -> {
                    if ("6".equals(t)) {
                        state = "in_entries";
                    } else if ("8".equals(t)) {
                        state = "in_file";
                    } else {
                        return new SeqResult(false, "record " + i + " is type " + t + " where an entry or batch control was due");
                    }
                }
                case "in_entries" -> {
                    if ("6".equals(t) || "7".equals(t)) {
                        state = "in_entries";
                    } else if ("8".equals(t)) {
                        state = "in_file";
                    } else {
                        return new SeqResult(false, "record " + i + " is type " + t + " where an entry, addenda or batch control was due");
                    }
                }
                default -> {
                    if (!"9".equals(t)) {
                        return new SeqResult(false, "record " + i + " is type " + t + " after the file control record");
                    }
                }
            }
        }
        if (!"after_file".equals(state)) {
            return new SeqResult(false, "the file ends without a file control record");
        }
        return new SeqResult(true, "");
    }

    public static Map<String, Object> readSource(Finio.Source src, Object revision) {
        List<Finio.Raw> recs = src.records();
        int n = recs.size();
        if (n > 0 && recs.get(n - 1).bytes().length == 0) {
            n--;
        }
        List<Map<String, Object>> out = new ArrayList<>();
        List<Map<String, Object>> loss = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Finio.Raw raw = recs.get(i);
            byte[] rb = raw.bytes();
            String kind = kindOf(rb);
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("index", i);
            entry.put("kind", kind);
            entry.put("raw", raw);
            entry.put("byte_offset", src.offsets().get(i));
            entry.put("byte_length", rb.length);
            entry.put("fields", new LinkedHashMap<String, Object>());
            if ("padding".equals(kind) || "unknown".equals(kind)) {
                if ("unknown".equals(kind)) {
                    loss.add(Finio.lossNote("uninterpreted", mapOf(
                            "record", i,
                            "byte_offset", src.offsets().get(i),
                            "byte_length", rb.length,
                            "raw", raw.toString(),
                            "why", "record type '" + byteSlice(rb, 0, 1) + "' is not one this adapter interprets; the bytes are kept")));
                }
            } else {
                List<Finio.Field> lay = layoutFor(kind);
                if ("addenda".equals(kind)) {
                    lay = addendaLayoutFor(raw);
                    if (lay == null) {
                        lay = Finio.layout(List.of(
                                new Finio.Field("record_type", 0, 1),
                                new Finio.Field("addenda_type_code", 1, 2)));
                        loss.add(Finio.lossNote("uninterpreted", mapOf(
                                "record", i,
                                "byte_offset", src.offsets().get(i),
                                "byte_length", rb.length,
                                "raw", raw.toString(),
                                "why", "addenda type '" + byteSlice(rb, 1, 2) + "' is not one this adapter interprets (it reads 05, 98 and 99); the bytes are kept")));
                    }
                }
                Map<String, Object> fields = new LinkedHashMap<>();
                for (Finio.Field f : lay) {
                    fields.put(f.concept(), parseField(rb, f));
                }
                entry.put("fields", fields);
            }
            out.add(entry);
        }
        return mapOf("records", out, "entities", entities(out), "loss", loss);
    }

    private static String kindOf(byte[] raw) {
        if (raw.length < 1) {
            return "unknown";
        }
        return switch ((char) (raw[0] & 0xFF)) {
            case '1' -> "file_header";
            case '5' -> "batch_header";
            case '6' -> "entry_detail";
            case '7' -> "addenda";
            case '8' -> "batch_control";
            case '9' -> Arrays.equals(raw, PADDING_94) ? "padding" : "file_control";
            default -> "unknown";
        };
    }

    private static Map<String, Object> parseField(byte[] raw, Finio.Field spec) {
        int have = raw.length;
        if (spec.offset() >= have) {
            return mapOf("status", "unknown", "value", UNKNOWN, "raw", "",
                    "why", "the record ends at byte " + have + ", before this field begins");
        }
        if (spec.offset() + spec.length() > have) {
            return mapOf("status", "invalid", "value", UNKNOWN,
                    "raw", byteSlice(raw, spec.offset(), have - spec.offset()),
                    "why", "the record ends at byte " + have + ", " + (spec.offset() + spec.length() - have)
                            + " bytes into this field -- a partial value is not a shorter value");
        }
        String text = byteSlice(raw, spec.offset(), spec.length());
        String body = FinioIso20022.trimAscii(text);
        if (body.isEmpty()) {
            return mapOf("status", "unknown", "value", UNKNOWN, "raw", text);
        }
        if (AMOUNT_CONCEPTS.contains(spec.concept())) {
            if (!FinioIso20022.allDigits(body)) {
                return mapOf("status", "invalid", "value", UNKNOWN, "raw", text,
                        "why", "an amount field must be digits");
            }
            return mapOf("status", "ok", "value", moneyFromCentsDigits(body), "raw", text,
                    "cents", Long.parseLong(body));
        }
        if (COUNT_CONCEPTS.contains(spec.concept())) {
            if (!FinioIso20022.allDigits(body)) {
                return mapOf("status", "invalid", "value", UNKNOWN, "raw", text,
                        "why", "a count field must be digits");
            }
            return mapOf("status", "ok", "value", Long.parseLong(body), "raw", text);
        }
        if ("transaction_code".equals(spec.concept())) {
            String d = directionOf(body);
            if ("unknown".equals(d)) {
                return mapOf("status", "ok", "value", body, "raw", text, "direction", "unknown",
                        "why", "this adapter holds no direction for transaction code '" + body + "'");
            }
            return mapOf("status", "ok", "value", body, "raw", text, "direction", d);
        }
        return mapOf("status", "ok", "value", body, "raw", text);
    }

    private static Money moneyFromCentsDigits(String digits) {
        String s = digits;
        while (s.length() < 3) {
            s = "0" + s;
        }
        int n = s.length();
        String t = s.substring(0, n - 2) + "." + s.substring(n - 2);
        return (Money) FinioIso20022.moneyOf("USD", t);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> entities(List<Map<String, Object>> records) {
        List<Map<String, Object>> batches = new ArrayList<>();
        Map<String, Object> current = null;
        Object header = UNKNOWN;
        Object control = UNKNOWN;
        int padding = 0;
        for (Map<String, Object> r : records) {
            String kind = (String) r.get("kind");
            int idx = (int) r.get("index");
            switch (kind) {
                case "file_header" -> header = idx;
                case "padding" -> padding++;
                case "file_control" -> control = idx;
                case "batch_header" -> current = mapOf("header", idx, "entries", new ArrayList<Map<String, Object>>(), "control", UNKNOWN);
                case "entry_detail" -> {
                    if (current != null) {
                        ((List<Map<String, Object>>) current.get("entries")).add(mapOf("entry", idx, "addenda", new ArrayList<Integer>()));
                    }
                }
                case "addenda" -> {
                    if (current != null) {
                        List<Map<String, Object>> entries = (List<Map<String, Object>>) current.get("entries");
                        if (!entries.isEmpty()) {
                            ((List<Integer>) entries.get(entries.size() - 1).get("addenda")).add(idx);
                        }
                    }
                }
                case "batch_control" -> {
                    if (current != null) {
                        current.put("control", idx);
                        batches.add(current);
                        current = null;
                    }
                }
                default -> {}
            }
        }
        if (current != null) {
            batches.add(current);
        }
        return mapOf("header", header, "batches", batches, "control", control, "padding_records", padding);
    }

    public static List<Map<String, Object>> validateDoc(Finio.Document doc) {
        return validateDoc((Object) doc);
    }

    public static List<Map<String, Object>> validateDoc(Object doc) {
        return validateRecords(Finio.documentField(doc, "records", validationSite(743, 15), validationSite(743, 5)),
                () -> Finio.documentField(doc, "entities", validationSite(799, 14), validationSite(799, 5)));
    }

    private static List<Map<String, Object>> validateRecords(Object records, java.util.function.Supplier<Object> entities) {
        List<Map<String, Object>> issues = new ArrayList<>();
        int n = GbOps.count(records, validationSite(744, 5));
        List<Finio.Raw> raws = new ArrayList<>(n);

        for (int i = 0; i < n; i++) {
            Object r = GbOps.index(records, i, validationSite(748, 17));
            Object length = validationField(r, "byte_length", 749, 13, 26);
            Object differs = GbOps.compare(GbOps.Comparison.NE, length, 94, validationSite(749, 26));
            Object broad = Boolean.FALSE;
            if (!Boolean.FALSE.equals(differs)) broad = wideRecord(r, length, 749, 9, 55, 70);
            Object needsIssue = Boolean.FALSE.equals(differs) || Boolean.TRUE.equals(broad) ? false
                    : differs == UNKNOWN || broad == UNKNOWN ? UNKNOWN : true;
            String byteLen = GbPrint.format(length);
            if (GbOps.condition(needsIssue, validationSite(749, 9))) {
                issues.add(mapOf("code", "record_length", "severity", "error", "record", i,
                        "message", "record " + i + " is " + byteLen + " bytes, not 94",
                        "expected", "94", "found", byteLen));
            }
            if (GbOps.condition(wideRecord(r, length, 754, 9, 26, 40), validationSite(754, 9))) {
                issues.add(mapOf("code", "non_ascii", "severity", "error", "record", i,
                        "message", "record " + i + " is 94 codepoints but " + byteLen
                                + " bytes: it holds non-ASCII, which this format does not permit, and the fields after it cannot be located by byte offset",
                        "expected", "94", "found", byteLen));
            }
            Object kind = validationField(r, "kind", 766, 13, 9);
            if (GbOps.condition(GbOps.compare(GbOps.Comparison.EQ, kind, "unknown", validationSite(766, 19)),
                    validationSite(766, 9))) {
                Finio.Raw raw = validationRaw(validationField(r, "raw", 768, 102, 13), 768, 13, "byte_slice");
                String t = byteSlice(raw.bytes(), 0, Math.min(raw.bytes().length, 1));
                issues.add(mapOf("code", "record_type", "severity", "error", "record", i,
                        "message", "record " + i + " has type '" + t + "', which is not an ACH record type",
                        "found", t));
            }
        }

        if (n % 10 != 0) {
            issues.add(mapOf("code", "blocking", "severity", "error",
                    "message", "the file holds " + n + " records, which is not a multiple of the blocking factor 10",
                    "expected", String.valueOf(((n / 10) + 1) * 10), "found", String.valueOf(n)));
        }

        for (Object row : GbOps.iterable(records, validationSite(404, 5))) {
            raws.add(validationRaw(validationField(row, "raw", 405, 22, 9), 415, 9, "byte_slice"));
        }
        SeqResult seq = sequenceOk(raws, n);
        if (!seq.ok) {
            issues.add(mapOf("code", "record_sequence", "severity", "error",
                    "message", "the record types do not run in a valid order: " + seq.message));
        }

        Object entValue = entities.get();
        Object header = validationField(entValue, "header", 800, 22, 5);
        Object control = validationField(entValue, "control", 804, 22, 5);
        if (header == UNKNOWN) {
            issues.add(mapOf("code", "missing_file_header", "severity", "error",
                    "message", "the file has no file header record (type 1)"));
        }
        if (control == UNKNOWN) {
            issues.add(mapOf("code", "missing_file_control", "severity", "error",
                    "message", "the file has no file control record (type 9)"));
        }

        if (header != UNKNOWN) {
            Object h = validationField(GbOps.index(records, header, validationSite(810, 17)), "fields", 810, 29, 9);
            for (String[] pair : new String[][]{{"record_size", "094"}, {"blocking_factor", "10"}, {"format_code", "1"}}) {
                Object got = GbOps.index(h, pair[0], validationSite(812, 20));
                Object valid = GbOps.compare(GbOps.Comparison.NE, validationField(got, "status", 813, 19, 27),
                        "ok", validationSite(813, 27));
                if (!Boolean.TRUE.equals(valid)) {
                    Object differs = validationComparison(GbOps.Comparison.NE, validationField(got, "value", 813, 41, 48),
                            pair[1], 813, 48);
                    valid = Boolean.TRUE.equals(differs) ? true : valid == UNKNOWN || differs == UNKNOWN ? UNKNOWN : false;
                }
                if (GbOps.condition(valid, validationSite(813, 13))) {
                    String value = GbPrint.format(validationField(got, "value", 816, 104, 17));
                    issues.add(mapOf("code", "header_declaration", "severity", "warning",
                            "record", header, "concept", pair[0],
                            "message", "the file header declares " + pair[0] + " '" + value + "', not '" + pair[1] + "'",
                            "expected", pair[1], "found", value));
                }
            }
        }

        Object fileEntries = 0;
        Object fileHash = 0;
        Object fileDebit = 0;
        Object fileCredit = 0;
        Object batchesValue = validationField(entValue, "batches", 826, 22, 5);
        List<?> batches = GbOps.iterable(batchesValue, validationSite(826, 5));
        for (Object b : batches) {
            Object bControl = validationField(b, "control", 827, 24, 9);
            Object bHeader;
            if (bControl == UNKNOWN) {
                bHeader = validationField(b, "header", 829, 39, 13);
                issues.add(mapOf("code", "missing_batch_control", "severity", "error", "record", bHeader,
                        "message", "the batch beginning at record " + GbPrint.format(bHeader) + " has no batch control record (type 8)"));
            } else {
                Map<String, Object> t = batchTotalsValue(records, b);
                Object c = indexedFields(records, bControl, 833, 21, 32, 13);
                bHeader = validationField(b, "header", 834, 25, 13);
                Object hdr = indexedFields(records, bHeader, 834, 23, 33, 13);
                Object bCnt = t.get("count"), bHash = t.get("hash"), bDebit = t.get("debit"), bCredit = t.get("credit");
                fileEntries = validationAdd(fileEntries, bCnt, 835, 41);
                fileHash = validationAdd(fileHash, bHash, 836, 35);
                fileDebit = validationAdd(fileDebit, bDebit, 837, 37);
                fileCredit = validationAdd(fileCredit, bCredit, 838, 39);
                issues.addAll(compareCount(c, "entry_addenda_count", bCnt, bControl, "batch_entry_count",
                        "the batch control counts"));
                issues.addAll(compareCount(c, "entry_hash", hash10(bHash), bControl, "batch_entry_hash",
                        "the batch control's entry hash is"));
                issues.addAll(compareAmount(c, "total_debit_amount", bDebit, bControl, "batch_debit_total",
                        "the batch control's debit total is"));
                issues.addAll(compareAmount(c, "total_credit_amount", bCredit, bControl, "batch_credit_total",
                        "the batch control's credit total is"));
                Object hdrSc = validationField(validationField(hdr, "service_class_code", 850, 19, 45), "value", 850, 38, 45);
                Object ctlSc = validationField(validationField(c, "service_class_code", 850, 49, 45), "value", 850, 68, 45);
                if (validationCompare(GbOps.Comparison.NE, hdrSc, ctlSc, 850, 45, 13)) {
                    issues.add(mapOf("code", "service_class", "severity", "error", "record", bControl,
                            "concept", "service_class_code",
                            "message", "the batch header says service class '" + GbPrint.format(hdrSc)
                                    + "' and its control record says '" + GbPrint.format(ctlSc) + "'",
                            "expected", GbPrint.format(hdrSc), "found", GbPrint.format(ctlSc)));
                }
            }
            if (bHeader != UNKNOWN && advanceBatch(records, bHeader)) {
                issues.add(mapOf("code", "unsupported_batch_kind", "severity", "error", "record", bHeader,
                        "concept", "service_class_code",
                        "message", "service class 280 is an ADV (automated accounting advice) batch, whose entry detail layout differs from the one this adapter implements -- its entries are read with the ordinary layout and any total derived from them is unreliable",
                        "found", "280"));
            }
            for (Object e : GbOps.iterable(validationField(b, "entries", 876, 23, 9), validationSite(876, 9))) {
                Object eIdx = validationField(e, "entry", 877, 26, 13);
                Object code = validationField(indexedFields(records, eIdx, 877, 24, 33, 13), "transaction_code", 877, 40, 13);
                if (validationHas(code, "direction", 878, 13) && validationCompare(GbOps.Comparison.EQ,
                        validationField(code, "direction", 879, 24, 36), "unknown", 879, 36, 17)) {
                    String value = GbPrint.format(validationField(code, "value", 882, 89, 21));
                    issues.add(mapOf("code", "unknown_transaction_code", "severity", "warning", "record", eIdx,
                            "concept", "transaction_code",
                            "message", "transaction code '" + value + "' has no direction in this adapter, so its amount is in neither total",
                            "found", value));
                }
            }
        }

        if (control != UNKNOWN) {
            Object fc = indexedFields(records, control, 890, 18, 31, 9);
            Object fControl = control;
            issues.addAll(compareCount(fc, "batch_count", batches.size(), fControl, "file_batch_count",
                    "the file control counts"));
            issues.addAll(compareCount(fc, "entry_addenda_count", fileEntries, fControl, "file_entry_count",
                    "the file control counts"));
            issues.addAll(compareCount(fc, "entry_hash", hash10(fileHash), fControl, "file_entry_hash",
                    "the file control's entry hash is"));
            issues.addAll(compareAmount(fc, "total_debit_amount", fileDebit, fControl, "file_debit_total",
                    "the file control's debit total is"));
            issues.addAll(compareAmount(fc, "total_credit_amount", fileCredit, fControl, "file_credit_total",
                    "the file control's credit total is"));
            issues.addAll(compareCount(fc, "block_count", (n + 9) / 10, fControl, "block_count",
                    "the file control counts"));
        }
        return issues;
    }

    private static GbOps.Site validationSite(int line, int column) {
        return new GbOps.Site("stdlib/finio_nacha.bas", line, column);
    }

    private static Object validationField(Object value, String key, int line, int column, int statement) {
        return GbOps.field(value, key, validationSite(line, column), validationSite(line, statement));
    }

    private static Finio.Raw validationRaw(Object value, int line, int column, String function) {
        if (value instanceof Finio.Raw raw) return raw;
        if (value instanceof String text) return new Finio.Raw(GbText.encodeUtf8(text));
        throw validationSite(line, column).error(1003, function + (!function.equals("byte_slice")
                ? ": argument must be a string" : ": expects a string, a number and an optional number"));
    }

    private static Object wideRecord(Object row, Object length, int line, int statement, int compare, int rawColumn) {
        Object wide = GbOps.compare(GbOps.Comparison.GT, length, 94, validationSite(line, compare));
        if (Boolean.FALSE.equals(wide)) return false;
        Finio.Raw raw = validationRaw(validationField(row, "raw", line, rawColumn, statement), line, statement, "len");
        if (codePointLength(raw.bytes()) != 94) return false;
        return wide;
    }

    private static Object indexedFields(Object records, Object index, int line, int bracket, int dot, int statement) {
        return validationField(GbOps.index(records, index, validationSite(line, bracket)), "fields", line, dot, statement);
    }

    private static boolean validationCompare(GbOps.Comparison op, Object a, Object b, int line, int col, int statement) {
        return GbOps.condition(validationComparison(op, a, b, line, col), validationSite(line, statement));
    }

    private static Object validationComparison(GbOps.Comparison op, Object a, Object b, int line, int col) {
        var site = validationSite(line, col);
        Object result = GbOps.compare(op, a, b, site);
        GbWarnings.numericTextComparison(site, a, b);
        return result;
    }

    private static Object validationAdd(Object a, Object b, int line, int col) {
        return GbOps.arithmetic(GbOps.Arithmetic.ADD, a, b, validationSite(line, col));
    }

    private static boolean validationHas(Object value, String field, int line, int col) {
        var record = Finio.asRecord(value);
        if (record == null) throw validationSite(line, col).error(1003, "has: first argument must be a record");
        return record.containsKey(field);
    }

    private static boolean advanceBatch(Object recs, Object header) {
        Object fields = indexedFields(recs, header, 868, 22, 32, 13);
        Object sc = validationField(fields, "service_class_code", 868, 39, 13);
        Object status = GbOps.compare(GbOps.Comparison.EQ,
                validationField(sc, "status", 869, 18, 26), "ok", validationSite(869, 26));
        if (Boolean.FALSE.equals(status)) return false;
        Object code = validationComparison(GbOps.Comparison.EQ,
                validationField(sc, "value", 869, 39, 46), "280", 869, 46);
        return GbOps.condition(Boolean.FALSE.equals(code) ? false : status == UNKNOWN || code == UNKNOWN ? UNKNOWN : true,
                validationSite(869, 13));
    }

    private static Map<String, Object> batchTotalsValue(Object recs, Object batch) {
        Object count = 0, hash = 0, debit = 0, credit = 0;
        for (Object entry : GbOps.iterable(validationField(batch, "entries", 935, 20, 5), validationSite(935, 5))) {
            Object index = validationField(entry, "entry", 936, 19, 9);
            Object fields = indexedFields(recs, index, 936, 17, 26, 9);
            Object addenda = validationField(entry, "addenda", 937, 32, 23);
            count = validationAdd(validationAdd(count, 1, 937, 19), GbOps.count(addenda, validationSite(937, 23)), 937, 23);
            Object rdfi = validationField(fields, "receiving_dfi_identification", 938, 17, 9);
            if (validationCompare(GbOps.Comparison.EQ, validationField(rdfi, "status", 939, 16, 24),
                    "ok", 939, 24, 9)) {
                Object value = validationField(rdfi, "value", 940, 32, 13);
                Finio.Raw digits = validationRaw(value, 632, 5, "byte_count");
                if (FinioIso20022.allDigits(digits.toString())) {
                    hash = validationAdd(hash, GbNumber.parse(digits.toString()), 941, 29);
                }
            }
            Object amount = validationField(fields, "amount", 944, 16, 9);
            Object tc = validationField(fields, "transaction_code", 946, 17, 9);
            Object dir = validationHas(tc, "direction", 946, 9)
                    ? validationField(tc, "direction", 947, 37, 13) : "unknown";
            if (validationCompare(GbOps.Comparison.EQ, validationField(amount, "status", 949, 15, 23),
                    "ok", 949, 23, 9)) {
                if (validationCompare(GbOps.Comparison.EQ, dir, "debit", 950, 20, 13)) {
                    debit = validationAdd(debit, validationField(amount, "cents", 951, 36, 31), 951, 31);
                }
                if (validationCompare(GbOps.Comparison.EQ, dir, "credit", 953, 20, 13)) {
                    credit = validationAdd(credit, validationField(amount, "cents", 954, 38, 33), 954, 33);
                }
            }
        }
        return mapOf("count", count, "hash", hash, "debit", debit, "credit", credit);
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> batchTotals(List<Map<String, Object>> recs, Map<String, Object> b) {
        long cnt = 0;
        long hash = 0;
        long debit = 0;
        long credit = 0;
        List<Map<String, Object>> entries = (List<Map<String, Object>>) b.get("entries");
        for (Map<String, Object> e : entries) {
            int eIdx = (int) e.get("entry");
            Map<String, Object> f = (Map<String, Object>) recs.get(eIdx).get("fields");
            cnt += 1 + ((List<?>) e.get("addenda")).size();
            Map<String, Object> rdfi = (Map<String, Object>) f.get("receiving_dfi_identification");
            if ("ok".equals(rdfi.get("status"))) {
                String v = String.valueOf(rdfi.get("value"));
                if (FinioIso20022.allDigits(v)) {
                    hash += Long.parseLong(v);
                }
            }
            Map<String, Object> amt = (Map<String, Object>) f.get("amount");
            Map<String, Object> tc = (Map<String, Object>) f.get("transaction_code");
            String dir = tc.containsKey("direction") ? String.valueOf(tc.get("direction")) : "unknown";
            if ("ok".equals(amt.get("status"))) {
                long cents = (long) amt.get("cents");
                if ("debit".equals(dir)) {
                    debit += cents;
                }
                if ("credit".equals(dir)) {
                    credit += cents;
                }
            }
        }
        return mapOf("count", cnt, "hash", hash, "debit", debit, "credit", credit);
    }

    private static Object hash10(Object total) {
        long divisor = 10_000_000_000L;
        Object quotient = GbOps.arithmetic(GbOps.Arithmetic.DIVIDE, total, divisor, validationSite(966, 32));
        Object partial = GbOps.arithmetic(GbOps.Arithmetic.MULTIPLY, GbOps.floor(quotient, validationSite(966, 20)),
                divisor, validationSite(966, 47));
        return GbOps.arithmetic(GbOps.Arithmetic.SUBTRACT, total, partial, validationSite(966, 18));
    }

    private static List<Map<String, Object>> compareCount(Object fields, String concept, Object want,
                                                          Object recordIndex, String code, String phrase) {
        Object got = GbOps.index(fields, concept, validationSite(970, 17));
        String expected = GbPrint.format(want);
        if (validationCompare(GbOps.Comparison.NE, validationField(got, "status", 971, 11, 19), "ok", 971, 19, 5)) {
            String found = formatValidationField(got, "raw", 973, 67, 9);
            return List.of(mapOf("code", code, "severity", "error", "record", recordIndex, "concept", concept,
                    "message", phrase + " unreadable ('" + found + "'); the entries give " + expected,
                    "expected", expected, "found", found));
        }
        Object value = validationField(got, "value", 976, 11, 18);
        if (validationCompare(GbOps.Comparison.EQ, value, want, 976, 18, 5)) return List.of();
        String found = GbPrint.format(value);
        return List.of(mapOf("code", code, "severity", "error", "record", recordIndex, "concept", concept,
                "message", phrase + " " + found + "; the entries give " + expected, "expected", expected, "found", found));
    }

    private static List<Map<String, Object>> compareAmount(Object fields, String concept, Object wantCents,
                                                           Object recordIndex, String code, String phrase) {
        Object got = GbOps.index(fields, concept, validationSite(985, 17));
        String expected = GbPrint.format(wantCents);
        if (validationCompare(GbOps.Comparison.NE, validationField(got, "status", 986, 11, 19), "ok", 986, 19, 5)) {
            String found = formatValidationField(got, "raw", 988, 67, 9);
            return List.of(mapOf("code", code, "severity", "error", "record", recordIndex, "concept", concept,
                    "message", phrase + " unreadable ('" + found + "'); the entries give " + validationMoney(wantCents),
                    "expected", expected, "found", found));
        }
        Object cents = validationField(got, "cents", 991, 11, 18);
        if (validationCompare(GbOps.Comparison.EQ, cents, wantCents, 991, 18, 5)) return List.of();
        return List.of(mapOf("code", code, "severity", "error", "record", recordIndex, "concept", concept,
                "message", phrase + " " + formatValidationField(got, "value", 995, 53, 5)
                        + "; the entries give " + validationMoney(wantCents),
                "expected", expected, "found", GbPrint.format(cents)));
    }

    private static String formatValidationField(Object record, String key, int line, int col, int statement) {
        Object value = validationField(record, key, line, col, statement);
        return value instanceof Finio.Raw raw ? raw.toString() : GbPrint.format(value);
    }

    private static Object validationMoney(Object cents) {
        String digits = GbPrint.format(GbOps.floor(cents, validationSite(1000, 5)));
        if (digits.length() > 12) throw validationSite(1005, 9).error(2000,
                "finio_nacha: " + digits + " does not fit a 12-digit field");
        return moneyFromCentsDigits("0".repeat(12 - digits.length()) + digits);
    }

    private static GbOps.Site nachaSite(int line, int col) {
        return new GbOps.Site("stdlib/finio_nacha.bas", line, col);
    }

    private static Map<String, Object> docView(Finio.Document doc) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("adapter", doc.adapter());
        m.put("revision", doc.revision());
        m.put("classification", doc.classification());
        m.put("reasons", doc.reasons());
        m.put("source", sourceView(doc.source()));
        m.put("records", doc.records());
        m.put("entities", doc.entities());
        m.put("loss", doc.loss());
        m.put("byte_fidelity", doc.byteFidelity());
        return m;
    }

    private static Map<String, Object> sourceView(Finio.Source src) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("text", src.text());
        m.put("terminators", src.terminators());
        m.put("format", src.format());
        m.put("revision", src.revision());
        m.put("framing", src.framing());
        m.put("record_length", src.recordLength());
        m.put("record_terminator", src.recordTerminator());
        m.put("origin", src.origin());
        return m;
    }

    private static byte[] rawOrFormattedBytes(Object value) {
        if (value instanceof Finio.Raw r) return r.bytes();
        if (value instanceof String s) return s.getBytes(StandardCharsets.UTF_8);
        return GbPrint.format(value).getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] rawByteSlice(byte[] bytes, int start, int length) {
        int s = Math.max(0, Math.min(start, bytes.length));
        int len = Math.max(0, Math.min(length, bytes.length - s));
        return Arrays.copyOfRange(bytes, s, s + len);
    }


    public static Map<String, Object> writeDoc(Object doc) {
        Object view = doc instanceof Finio.Document d ? docView(d) : doc;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Object src = GbOps.field(view, "source", nachaSite(1022, 14), nachaSite(1022, 5));
        if (src instanceof Finio.Source s) src = sourceView(s);
        Object recsVal = GbOps.field(view, "records", nachaSite(1024, 22), nachaSite(1024, 5));
        List<?> recs = GbOps.iterable(recsVal, nachaSite(1024, 5));
        for (int i = 0; i < recs.size(); i++) {
            Object r = recs.get(i);
            Object terms = GbOps.field(src, "terminators", nachaSite(1026, 25), nachaSite(1026, 14));
            int termCount = GbOps.count(terms, nachaSite(1026, 14));
            Object term = "";
            if (i < termCount) {
                term = GbOps.index(terms, GbNumber.integer(i), nachaSite(1027, 35));
            }
            Object rawVal = GbOps.field(r, "raw", nachaSite(1029, 22), nachaSite(1029, 19));
            out.writeBytes(rawOrFormattedBytes(rawVal));
            out.writeBytes(rawOrFormattedBytes(term));
        }
        return mapOf("text", new Finio.Raw(out.toByteArray()), "loss", List.of());
    }

    @SuppressWarnings("unchecked")
    public static Object setField(Object doc, Object recordIndex, Object concept, Object text) {
        Object view = doc instanceof Finio.Document d ? docView(d) : doc;
        Object lt0 = GbOps.compare(GbOps.Comparison.LT, recordIndex, GbNumber.integer(0), nachaSite(1039, 21));
        boolean outOfRange = GbOps.condition(lt0, nachaSite(1039, 5));
        Object recsVal = null;
        if (!outOfRange) {
            recsVal = GbOps.field(view, "records", nachaSite(1039, 53), nachaSite(1039, 41));
            int recCount = GbOps.count(recsVal, nachaSite(1039, 41));
            Object geCount = GbOps.compare(GbOps.Comparison.GE, recordIndex, GbNumber.integer(recCount), nachaSite(1039, 21));
            outOfRange = GbOps.condition(geCount, nachaSite(1039, 5));
        }
        if (outOfRange) {
            throw nachaSite(1040, 9).error(2000,
                    "finio_nacha.set_field: no record " + GbPrint.format(recordIndex) + " in this document");
        }
        Object r = GbOps.index(recsVal, recordIndex, nachaSite(1042, 20));
        Object kind = GbOps.field(r, "kind", nachaSite(1043, 9), nachaSite(1043, 15));
        boolean isPad = GbOps.condition(
                GbOps.compare(GbOps.Comparison.EQ, kind, "padding", nachaSite(1043, 15)), nachaSite(1043, 5));
        boolean isUnk = !isPad && GbOps.condition(
                GbOps.compare(GbOps.Comparison.EQ, kind, "unknown", nachaSite(1043, 35)), nachaSite(1043, 5));
        if (isPad || isUnk) {
            throw nachaSite(1044, 9).error(2000,
                    "finio_nacha.set_field: record " + GbPrint.format(recordIndex) + " is " + GbPrint.format(kind) + " and has no fields");
        }
        String kindStr = kind instanceof String s ? s : null;
        List<Finio.Field> lay;
        try {
            if (kindStr == null) throw new IllegalArgumentException();
            lay = layoutFor(kindStr);
        } catch (IllegalArgumentException e) {
            throw nachaSite(211, 5).error(2000,
                    "finio_nacha: no layout for record kind '" + GbPrint.format(kind) + "'");
        }
        if ("addenda".equals(kindStr)) {
            Object rawObj = GbOps.field(r, "raw", nachaSite(1048, 35), nachaSite(1048, 35));
            Finio.Raw rr = rawObj instanceof Finio.Raw fr ? fr
                    : rawObj instanceof String s ? new Finio.Raw(s.getBytes(StandardCharsets.UTF_8)) : null;
            lay = rr == null ? null : addendaLayoutFor(rr);
            if (lay == null) {
                throw nachaSite(1050, 9).error(2000,
                        "finio_nacha.set_field: record " + GbPrint.format(recordIndex)
                                + " is an addenda of a type this adapter does not interpret");
            }
        }
        Finio.Field spec = null;
        for (Finio.Field f : lay) {
            if (GbOps.condition(GbOps.compare(GbOps.Comparison.EQ, f.concept(), concept, nachaSite(1055, 22)),
                    nachaSite(1055, 9))) {
                spec = f;
            }
        }
        if (spec == null) {
            throw nachaSite(1060, 9).error(2000,
                    "finio_nacha.set_field: a " + GbPrint.format(kind) + " record has no concept '" + GbPrint.format(concept) + "'");
        }
        if (!(text instanceof String || text instanceof Finio.Raw)) {
            throw nachaSite(1062, 25).error(1003, "byte_count: argument must be a string");
        }
        byte[] replacement = text instanceof Finio.Raw fr ? fr.bytes() : ((String) text).getBytes(StandardCharsets.UTF_8);
        if (replacement.length != spec.length()) {
            throw nachaSite(1063, 9).error(2000,
                    "finio_nacha.set_field: '" + GbPrint.format(concept) + "' is " + spec.length()
                            + " bytes and the value given is " + replacement.length + " -- pad or refuse, never truncate");
        }
        Object rawVal = GbOps.field(r, "raw", nachaSite(1065, 24), nachaSite(1065, 24));
        if (!(rawVal instanceof Finio.Raw || rawVal instanceof String)) {
            throw nachaSite(1065, 45).error(1003, "byte_slice: expects a string, a number and an optional number");
        }
        byte[] oldBytes = rawVal instanceof Finio.Raw fr ? fr.bytes() : ((String) rawVal).getBytes(StandardCharsets.UTF_8);
        byte[] prefix = rawByteSlice(oldBytes, 0, spec.offset());
        byte[] suffix = rawByteSlice(oldBytes, spec.offset() + spec.length(), oldBytes.length - spec.offset() - spec.length());
        ByteArrayOutputStream assembled = new ByteArrayOutputStream(prefix.length + replacement.length + suffix.length);
        assembled.writeBytes(prefix);
        assembled.writeBytes(replacement);
        assembled.writeBytes(suffix);
        byte[] newBytes = assembled.toByteArray();

        Object fieldsVal = GbOps.field(r, "fields", nachaSite(1068, 5), nachaSite(1068, 5));
        if (!(fieldsVal instanceof Map<?, ?> fieldsMap)) {
            throw nachaSite(1068, 5).error(1003, "assignment index expects array[number] or record[string]");
        }
        int idx = GbOps.arrayIndex((List<?>) recsVal, recordIndex, nachaSite(1042, 20));
        Map<String, Object> updatedFields = new LinkedHashMap<>((Map<String, Object>) fieldsMap);
        updatedFields.put((String) concept, parseField(newBytes, spec));
        Map<String, Object> updatedRecord = new LinkedHashMap<>((Map<String, Object>) r);
        updatedRecord.put("raw", new Finio.Raw(newBytes));
        updatedRecord.put("fields", updatedFields);
        List<Object> updatedRecords = new ArrayList<>((List<?>) recsVal);
        updatedRecords.set(idx, updatedRecord);
        if (doc instanceof Finio.Document d) {
            return new Finio.Document(d.adapter(), d.revision(), d.classification(), d.reasons(),
                    d.source(), updatedRecords, d.entities(), d.loss(), d.byteFidelity());
        }
        Map<String, Object> updatedDoc = new LinkedHashMap<>((Map<String, Object>) view);
        updatedDoc.put("records", updatedRecords);
        return updatedDoc;
    }

    public static Map<String, Object> writeDoc(Finio.Document doc) {
        return writeDoc((Object) doc);
    }

    public static Finio.Document setField(Finio.Document doc, int recordIndex, String concept, String text) {
        return (Finio.Document) setField((Object) doc, GbNumber.integer(recordIndex), concept, text);
    }

    public static Map<String, Object> registryEntry() {
        return mapOf(
                "id", "aba.nacha",
                "name", "ACH file (NACHA record format)",
                "family", "payments",
                "domain", "US ACH origination and return files",
                "authority", "Nacha (National Automated Clearing House Association)",
                "description", "94-character fixed-width records: file header, batches of entry details with optional addenda, batch and file control records carrying counts, a routing-number hash and debit and credit totals.",
                "representation", "fixed-width, record-oriented, ASCII",
                "transport", "file, usually delivered to or from an originating depository financial institution",
                "known_revisions", List.of("unresolved"),
                "specification_sources", List.of(
                        mapOf("source_type", "implementation_guide",
                                "source_url_or_reference", "NACHA File Format - Formatting Guide, Regions Bank, dated 6/20/2019: https://www.regions.com/-/media/pdfs/treasury-management/NACHA_File_Layout_Guide.pdf",
                                "date_retrieved", "2026-09-15",
                                "note", "field-level positions for all six record types, 1-based inclusive. EVERY LAYOUT IN THIS ADAPTER WAS CHECKED AGAINST IT -- 61 fields, tests/finio/nacha_positions_test.bas -- which is the first statement of those positions that did not come from this project.")),
                "acquisition_class", "DE_FACTO",
                "spec_public", true,
                "spec_acquisition_method", "The RECORD LAYOUTS are freely published, both in bank ACH origination guides (retrieved, above) and in Nacha's own ACH Guide for Developers at achdevguide.nacha.org (found 2026-09-15, HTTP 403 to an automated fetch, not used). The NACHA OPERATING RULES are a different artefact: they govern participation in the ACH network rather than the file layout, they are a paid publication, and they are NOT held.",
                "implementation_allowed", true,
                "spec_redistribution_allowed", false,
                "sample_redistribution_allowed", false,
                "state", "researched",
                "recognition_status", "verified",
                "read_status", "verified",
                "write_status", "re-emission only; this adapter does not originate a file",
                "validation_status", "implemented",
                "test_vectors", List.of(
                        mapOf("name", "tests/finio/nacha/*.ach",
                                "source_url_or_reference", "generated by tools/make_nacha_fixture.py in this repository",
                                "date_retrieved", "2026-09-14",
                                "licence", "Apache-2.0 (this project)",
                                "usage", "permitted", "redistribution", "permitted",
                                "note", "written here, from this project's own model of the format -- which is exactly why the foreign vectors below were needed"),
                        mapOf("name", "tests/finio/nacha_positions.txt",
                                "source_url_or_reference", "field positions transcribed from the Regions Bank ACH layout guide cited in specification_sources",
                                "date_retrieved", "2026-09-15",
                                "licence", "not stated by the publisher",
                                "usage", "unstated", "redistribution", "unstated",
                                "note", "the DOCUMENT is not redistributed; what is kept is a table of byte offsets, which is a statement of fact about a wire format"),
                        mapOf("name", "tests/finio/foreign/*.ach",
                                "source_url_or_reference", "https://github.com/moov-io/ach test/testdata -- files produced by a DIFFERENT implementation of this format",
                                "date_retrieved", "2026-09-15",
                                "licence", "Apache-2.0, Copyright The Moov Authors",
                                "usage", "permitted", "redistribution", "permitted",
                                "note", "redistributed unmodified under section 4 with the licence alongside; provenance in tests/finio/foreign/PROVENANCE.txt. TEN FILES: two validate CLEAN, four read only once trailing-blank stripping was accommodated, one carries non-ASCII, one is an ADV batch this adapter does not interpret, and one declares five batches while holding four.")),
                "known_variants", List.of(
                        "trailing blanks stripped -- a file header at 75 bytes and a file control at exactly 55 are common, and nothing is lost because the missing tail is the blank part (4 of 10 foreign files)",
                        "not blocked -- real files arrive without their trailing 9-filler, so the record count is not a multiple of ten while the declared block count still counts the blocks the original occupied",
                        "non-ASCII in an ASCII format -- a record of 94 codepoints and 95 bytes, which the specification does not permit and which real producers emit anyway"),
                "known_extensions", List.of(
                        "ADV (service class 280) -- a different entry detail layout, NOT implemented; its entries are read with the ordinary layout and any total from them is unreliable, which validate now says",
                        "IAT -- addenda types 10 to 18 carry structured content this adapter keeps as opaque payment_related_information"),
                "maintenance_priority", "active",
                "watch_sources", List.of(
                        mapOf("kind", "document",
                                "reference", "https://achdevguide.nacha.org/ach-file-overview",
                                "watching", "Nacha's own developer guide becoming retrievable, which would move this entry from DE_FACTO to OPEN"),
                        mapOf("kind", "document",
                                "reference", "https://www.regions.com/-/media/pdfs/treasury-management/NACHA_File_Layout_Guide.pdf",
                                "watching", "a change to the published field positions, which would mean the record layout itself moved")),
                "last_reviewed", "2026-09-14",
                "next_review_due", "2027-09-14");
    }

    public static Finio.Adapter adapter() {
        return Finio.adapter(new Finio.Adapter(
                "aba.nacha",
                List.of("unresolved"),
                FinioNacha::recognise,
                FinioNacha::readSource,
                FinioNacha::validateDoc,
                FinioNacha::writeDoc,
                null,
                registryEntry(),
                true).withDocuments(FinioNacha::validateDoc, FinioNacha::writeDoc, null));
    }

    private static String byteSlice(byte[] bytes, int offset, int length) {
        if (offset >= bytes.length || length <= 0) {
            return "";
        }
        int end = Math.min(bytes.length, offset + length);
        return GbText.decodeUtf8(Arrays.copyOfRange(bytes, offset, end));
    }

    private static int codePointLength(byte[] bytes) {
        String s = new String(bytes, StandardCharsets.UTF_8);
        return s.codePointCount(0, s.length());
    }

    private static Map<String, Object> mapOf(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }
}
