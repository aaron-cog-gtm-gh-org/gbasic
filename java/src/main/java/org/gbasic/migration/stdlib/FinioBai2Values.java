package org.gbasic.migration.stdlib;

import java.util.List;
import java.util.Map;

import static org.gbasic.migration.runtime.GbOps.Comparison.EQ;
import static org.gbasic.migration.runtime.GbOps.Comparison.LE;
import static org.gbasic.migration.runtime.GbOps.Comparison.LT;
import static org.gbasic.migration.runtime.GbOps.Comparison.NE;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.stdlib.FinioValues.record;

final class FinioBai2Values extends FinioValueValidator {
    FinioBai2Values() { super("bai2"); }

    @Override List<Map<String, Object>> validate(Object doc) {
        Object rows = field(doc, "records", 559, 15, 5);
        int n = count(rows, 560, 5);
        Object entities = field(doc, "entities", 561, 14, 5);
        if (field(entities, "header", 562, 22, 5) == UNKNOWN)
            issue("missing_file_header", "the file has no file header record (01)");
        Object trailer = field(entities, "trailer", 566, 22, 5);
        if (trailer == UNKNOWN) issue("missing_file_trailer", "the file has no file trailer record (99)");
        for (Object row : each(rows, 570, 5)) {
            if (test(EQ, field(row, "kind", 571, 13, 19), "unknown", 571, 19, 9)) {
                Object i = field(row, "index", 572, 79, 13);
                Object code = field(row, "code", 573, 84, 13);
                issues.add(record("code", "record_code", "severity", "error", "record", i,
                        "message", "record " + text(i) + " carries code '" + text(code)
                                + "', which this format does not define", "found", code));
            }
        }
        Object fileTotal = 0;
        Object groups = field(entities, "groups", 580, 22, 5);
        for (Object group : each(groups, 580, 5)) {
            Object groupTrailer = field(group, "trailer", 581, 24, 9);
            if (groupTrailer == UNKNOWN) {
                Object start = field(group, "header", 583, 39, 13);
                issue("missing_group_trailer", start, "the group beginning at record " + text(start) + " has no trailer (98)");
            }
            Object groupTotal = 0;
            Object accounts = field(group, "accounts", 587, 24, 9);
            for (Object account : each(accounts, 587, 9)) {
                Object first = field(account, "identifier", 652, 24, 5);
                Object total = accountTotal(rows, account, first);
                Object end = field(account, "trailer", 589, 28, 13);
                if (end == UNKNOWN) {
                    issue("missing_account_trailer", first, "the account beginning at record " + text(first) + " has no trailer (49)");
                } else {
                    Object control = fields(rows, end, 594, 25, 36, 17);
                    groupTotal = add(groupTotal, total, 595, 43);
                    check(control, "account_control_total", total, end, "account_control_total", "the account trailer's control total is");
                    check(control, "number_of_records", counted(rows, first, end), end, "account_record_count", "the account trailer counts");
                }
            }
            if (groupTrailer != UNKNOWN) {
                Object control = fields(rows, groupTrailer, 603, 22, 33, 13);
                fileTotal = add(fileTotal, groupTotal, 604, 37);
                check(control, "group_control_total", groupTotal, groupTrailer, "group_control_total", "the group trailer's control total is");
                check(control, "number_of_accounts", count(accounts, 607, 60), groupTrailer, "group_account_count", "the group trailer counts");
                Object first = field(group, "header", 609, 68, 13);
                check(control, "number_of_records", counted(rows, first, groupTrailer), groupTrailer, "group_record_count", "the group trailer counts");
            }
        }
        if (trailer != UNKNOWN) {
            Object control = fields(rows, trailer, 614, 18, 31, 9);
            check(control, "file_control_total", fileTotal, trailer, "file_control_total", "the file trailer's control total is");
            check(control, "number_of_groups", count(groups, 617, 54), trailer, "file_group_count", "the file trailer counts");
            check(control, "number_of_records", counted(rows, 0, n - 1), trailer, "file_record_count", "the file trailer counts");
        }
        return issues;
    }

    private Object accountTotal(Object rows, Object account, Object first) {
        Object total = 0;
        Object summaries = field(fields(rows, first, 652, 22, 36, 5), "summaries", 652, 43, 5);
        for (Object summary : each(summaries, 652, 5)) {
            Object amount = field(summary, "amount", 653, 13, 29);
            if (test(EQ, field(amount, "status", 653, 20, 29), "ok", 653, 28, 9))
                total = add(total, field(amount, "cents", 654, 37, 27), 654, 27);
            else test(EQ, field(amount, "status", 657, 24, 32), "invalid", 657, 32, 13);
        }
        for (Object i : each(field(account, "transactions", 662, 21, 5), 662, 5)) {
            Object amount = field(fields(rows, i, 663, 19, 23, 9), "amount", 663, 30, 9);
            if (test(EQ, field(amount, "status", 664, 15, 23), "ok", 664, 23, 9))
                total = add(total, field(amount, "cents", 665, 32, 27), 665, 27);
            else test(EQ, field(amount, "status", 668, 19, 27), "invalid", 668, 27, 13);
        }
        return total;
    }

    private int counted(Object rows, Object first, Object last) {
        int count = 0;
        Object i = first;
        while (true) {
            Object inRange = compare(LE, i, last, 639, 13);
            if (Boolean.FALSE.equals(inRange) || !condition(and(inRange,
                    compare(LT, i, count(rows, 639, 37), 639, 27)), 639, 5)) return count;
            if (test(NE, field(index(rows, i, 640, 16), "kind", 640, 19, 25), "unknown", 640, 25, 9)) count++;
            i = add(i, 1, 643, 15);
        }
    }

    private void check(Object fields, String concept, Object want, Object row, String code, String phrase) {
        Object got = index(fields, concept, 677, 17);
        String expected = text(want);
        if (test(NE, field(got, "status", 678, 11, 19), "ok", 678, 19, 5)) {
            issues.add(record("code", code, "severity", "error", "record", row, "concept", concept,
                    "message", phrase + " unreadable; the records give " + expected, "expected", expected,
                    "found", text(field(got, "raw", 681, 64, 9))));
            return;
        }
        Object value = field(got, "value", 683, 11, 18);
        if (!test(EQ, value, want, 683, 18, 5)) {
            String found = text(value);
            issues.add(record("code", code, "severity", "error", "record", row, "concept", concept,
                    "message", phrase + " " + found + "; the records give " + expected + " ("
                            + location(field(got, "location", 688, 63, 16), 688, 36) + ")",
                    "expected", expected, "found", found));
        }
    }
}
