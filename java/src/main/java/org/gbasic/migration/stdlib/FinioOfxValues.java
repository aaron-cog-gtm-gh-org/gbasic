package org.gbasic.migration.stdlib;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbText;

import static org.gbasic.migration.runtime.GbOps.Comparison.EQ;
import static org.gbasic.migration.runtime.GbOps.Comparison.NE;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.stdlib.FinioValues.record;

final class FinioOfxValues extends FinioValueValidator {
    FinioOfxValues() { super("ofx"); }

    @Override List<Map<String, Object>> validate(Object doc) {
        Object rows = field(doc, "records", 519, 15, 5);
        for (Object row : each(rows, 520, 5)) {
            if (!test(EQ, field(row, "kind", 521, 13, 19), "status", 521, 19, 9)) continue;
            Object fields = field(row, "fields", 522, 18, 13);
            if (!has(fields, "CODE", 523, 13)) {
                issue("status_missing_code", field(row, "index", 538, 86, 17), "a STATUS aggregate carries no CODE");
                continue;
            }
            Object code = field(fields, "CODE", 524, 21, 33);
            Object value = field(code, "value", 524, 26, 33);
            if (test(NE, value, "0", 524, 33, 17)) {
                String suffix = "";
                if (has(fields, "MESSAGE", 527, 21)) {
                    Object message = field(fields, "MESSAGE", 528, 46, 25);
                    suffix = " -- " + text(field(message, "value", 528, 54, 25));
                }
                Object rowIndex = field(row, "index", 530, 84, 21);
                String loc = location(field(code, "location", 532, 93, 64), 532, 71);
                issues.add(record("code", "status_not_ok", "severity", "error", "record", rowIndex,
                        "concept", "CODE", "message", "the response at " + loc + " carries status code "
                                + text(value) + ", not 0" + suffix, "found", text(value), "expected", "0"));
            }
        }
        Object entities = field(doc, "entities", 553, 23, 5);
        var statements = each(field(entities, "statements", 553, 32, 5), 553, 5);
        var attached = new HashSet<String>();
        for (Object st : statements) {
            for (Object i : each(field(st, "transactions", 554, 26, 9), 554, 9)) attached.add(text(i));
        }
        int orphans = 0;
        Object first = UNKNOWN;
        for (Object row : each(rows, 560, 5)) {
            if (test(EQ, field(row, "kind", 561, 13, 19), "transaction", 561, 19, 9)) {
                Object i = field(row, "index", 562, 42, 13);
                if (!attached.contains(text(i))) {
                    orphans++;
                    if (first == UNKNOWN) first = i;
                }
            }
        }
        if (orphans > 0) {
            issues.add(record("code", "unmodelled_statement", "severity", "error", "record", first,
                    "message", orphans + " transaction(s) sit inside a statement kind this adapter does not interpret"
                            + " -- their amounts are in no statement, and a reader taking this file as a bank statement"
                            + " sees an account with no activity", "found", text(orphans)));
        }
        for (Object st : statements) {
            var seen = new HashSet<String>();
            for (Object i : each(field(st, "transactions", 580, 26, 9), 580, 9)) {
                Object f = fields(rows, i, 581, 21, 25, 13);
                if (has(f, "FITID", 582, 13)) {
                    Object fitid = field(f, "FITID", 583, 30, 17);
                    String id = text(field(fitid, "value", 583, 36, 17));
                    if (!seen.add(id)) {
                        String loc = location(field(fitid, "location", 588, 80, 64), 588, 56);
                        issues.add(record("code", "duplicate_fitid", "severity", "error", "record", i,
                                "concept", "FITID", "message", "FITID '" + id + "' appears more than once in this statement ("
                                        + loc + "). A consumer deduplicating on it will drop one of them.", "found", id));
                    }
                } else {
                    issue("missing_fitid", i, "the transaction at " + text(i)
                            + " carries no FITID, so a consumer cannot tell it from one it has already imported");
                }
                if (!has(f, "TRNAMT", 599, 13)) {
                    issue("missing_amount", i, "a transaction carries no TRNAMT");
                } else {
                    Object amount = field(f, "TRNAMT", 608, 21, 36);
                    if (test(NE, field(amount, "status", 608, 28, 36), "ok", 608, 36, 17)) {
                        String raw = text(field(amount, "raw", 611, 68, 21));
                        String why = has(amount, "why", 644, 5) ? text(field(amount, "why", 645, 17, 9))
                                : "the field is absent or empty";
                        issues.add(record("code", "amount_not_decimal", "severity", "error", "record", i,
                                "concept", "TRNAMT", "message", "'" + raw + "' is not a usable amount: " + why, "found", raw));
                    }
                }
                Object periodIndex = field(st, "period", 620, 33, 13);
                if (periodIndex != UNKNOWN && has(f, "DTPOSTED", 620, 52)) {
                    Object p = fields(rows, periodIndex, 621, 25, 36, 17);
                    if (has(p, "DTSTART", 622, 17) && has(p, "DTEND", 622, 43)) {
                        byte[] posted = date(f, "DTPOSTED", 623);
                        byte[] start = date(p, "DTSTART", 624);
                        byte[] end = date(p, "DTEND", 625);
                        if (posted.length == 8 && start.length == 8 && end.length == 8
                                && (Arrays.compareUnsigned(posted, start) < 0 || Arrays.compareUnsigned(posted, end) > 0)) {
                            String d = GbText.decodeUtf8(posted);
                            issues.add(record("code", "posted_outside_period", "severity", "warning", "record", i,
                                    "concept", "DTPOSTED", "message", "a transaction posted " + d
                                            + " sits outside the list's declared period " + GbText.decodeUtf8(start)
                                            + ".." + GbText.decodeUtf8(end), "found", d));
                        }
                    }
                }
            }
        }
        return issues;
    }

    private byte[] date(Object fields, String name, int line) {
        Object value = field(field(fields, name, line, 32, 21), "value", line, 40, 21);
        byte[] bytes;
        if (value instanceof String s) bytes = GbText.encodeUtf8(s);
        else if (value instanceof Finio.Raw raw) bytes = raw.bytes();
        else throw site(651, 22).error(1003, "byte_count: argument must be a string");
        return bytes.length < 8 ? new byte[0] : Arrays.copyOf(bytes, 8);
    }
}
