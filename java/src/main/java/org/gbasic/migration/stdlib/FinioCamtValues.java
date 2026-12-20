package org.gbasic.migration.stdlib;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.gbasic.migration.runtime.GbOps.Comparison.EQ;
import static org.gbasic.migration.runtime.GbOps.Comparison.NE;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.stdlib.FinioValues.record;

final class FinioCamtValues extends FinioValueValidator {
    FinioCamtValues() { super("camt"); }

    @Override List<Map<String, Object>> validate(Object doc) {
        Object rows = field(doc, "records", 596, 15, 5);
        Object entities = field(doc, "entities", 597, 23, 5);
        for (Object statement : each(field(entities, "statements", 597, 32, 5), 597, 5)) {
            Object i = field(statement, "statement", 598, 21, 9);
            Object row = index(rows, i, 598, 18);
            Object fields = field(row, "fields", 599, 26, 17);
            Object id = field(fields, "statement_id", 599, 33, 17);
            String label = "statement " + text(field(id, "value", 599, 46, 17));
            Object ccy = field(statement, "currency", 600, 17, 9);
            Balance opening = balance(rows, statement, "OPBD");
            Balance closing = balance(rows, statement, "CLBD");
            if (opening == null) issue("missing_opening_balance", i, label + " carries no OPBD (opening) balance");
            if (closing == null) issue("missing_closing_balance", i, label + " carries no CLBD (closing) balance");
            var total = entryTotals(rows, statement);
            issues.addAll(total.problems());
            if (opening != null && closing != null && total.usable()) {
                Object expected = subtract(add(opening.amount(), total.credits(), 618, 39), total.debits(), 618, 51);
                if (test(NE, expected, closing.amount(), 619, 25, 13)) {
                    issues.add(record("code", "balance_movement", "severity", "error", "record", i,
                            "message", label + ": the opening balance " + text(opening.amount()) + " plus " + text(total.credits())
                                    + " credited less " + text(total.debits()) + " debited gives " + text(expected)
                                    + ", and the closing balance says " + text(closing.amount()),
                            "expected", text(expected), "found", text(closing.amount())));
                }
            }
            Object summary = field(statement, "summary", 634, 29, 9);
            if (summary != UNKNOWN) {
                Object sm = fields(rows, summary, 635, 22, 34, 13);
                Object entries = field(statement, "entries", 636, 64, 13);
                check(sm, "total_entries", count(entries, 636, 50), summary, "summary_entry_count", label + ": the summary counts", 773);
                if (total.usable()) {
                    check(sm, "credit_sum", total.credits(), summary, "summary_credit_total", label + ": the summary's credit total is", 788);
                    check(sm, "debit_sum", total.debits(), summary, "summary_debit_total", label + ": the summary's debit total is", 788);
                }
            }
            for (Object entry : each(field(statement, "entries", 646, 23, 9), 646, 9)) {
                Object a = field(fields(rows, entry, 647, 21, 25, 13), "amount", 647, 32, 13);
                if (test(EQ, field(a, "status", 648, 17, 25), "ok", 648, 25, 13)) {
                    Object currency = field(a, "currency", 649, 37, 17);
                    if (currency != UNKNOWN && byteCount(ccy, 649, 66) > 0
                            && test(NE, currency, ccy, 649, 85, 17)) {
                        issues.add(record("code", "entry_currency", "severity", "error", "record", entry,
                                "concept", "amount", "message", label + " is held in " + text(ccy)
                                        + " and the entry at " + location(field(a, "location", 653, 90, 77), 653, 66)
                                        + " is in " + text(currency), "expected", ccy, "found", currency));
                    }
                }
                Object ind = field(fields(rows, entry, 658, 23, 27, 13), "indicator", 658, 34, 13);
                if (test(NE, field(ind, "status", 659, 19, 27), "ok", 659, 27, 13)) {
                    issues.add(record("code", "missing_indicator", "severity", "error", "record", entry,
                            "concept", "indicator", "message", "the entry at "
                                    + location(field(ind, "location", 662, 97, 82), 662, 69)
                                    + " has no CdtDbtInd, so its direction is unstated"));
                } else {
                    Object value = field(ind, "value", 665, 54, 17);
                    if (!List.of("CRDT", "DBIT").contains(value)) {
                        issues.add(record("code", "unknown_indicator", "severity", "error", "record", entry,
                                "concept", "indicator", "message", "'" + text(value) + "' is not CRDT or DBIT", "found", text(value)));
                    }
                }
            }
        }
        return issues;
    }

    private record Balance(Object amount) {}

    private Balance balance(Object rows, Object statement, String code) {
        for (Object i : each(field(statement, "balances", 760, 22, 5), 760, 5)) {
            Object f = fields(rows, i, 761, 17, 21, 9);
            Object concept = field(f, "code", 762, 13, 26);
            Object ok = compare(EQ, field(concept, "status", 762, 18, 26), "ok", 762, 26);
            if (Boolean.FALSE.equals(ok) || !condition(and(ok,
                    compare(EQ, field(concept, "value", 762, 43, 50), code, 762, 50)), 762, 9)) continue;
            Object amount = field(f, "amount", 763, 17, 32);
            if (test(EQ, field(amount, "status", 763, 24, 32), "ok", 763, 32, 13)) {
                Object value = field(amount, "value", 764, 43, 17);
                field(field(f, "indicator", 765, 38, 17), "value", 765, 48, 17);
                field(field(f, "date", 765, 63, 17), "value", 765, 68, 17);
                return new Balance(value);
            }
        }
        return null;
    }

    private record Totals(Object credits, Object debits, boolean usable, List<Map<String, Object>> problems) {}

    private Totals entryTotals(Object rows, Object statement) {
        Object credits = UNKNOWN, debits = UNKNOWN;
        boolean usable = true;
        var problems = new ArrayList<Map<String, Object>>();
        for (Object i : each(field(statement, "entries", 686, 22, 5), 686, 5)) {
            Object f = fields(rows, i, 687, 17, 21, 9);
            Object a = field(f, "amount", 688, 14, 9);
            Object ind = field(f, "indicator", 689, 16, 9);
            Object bad = compare(NE, field(a, "status", 690, 13, 21), "ok", 690, 21);
            if (!Boolean.TRUE.equals(bad)) {
                Object badDirection = compare(NE, field(ind, "status", 690, 35, 43), "ok", 690, 43);
                bad = Boolean.TRUE.equals(badDirection) ? true : bad == UNKNOWN || badDirection == UNKNOWN ? UNKNOWN : false;
            }
            if (condition(bad, 690, 9)) {
                usable = false;
                problems.add(record("code", "unreadable_entry", "severity", "error", "record", i,
                        "message", "the entry at " + location(field(a, "location", 693, 83, 75), 693, 60)
                                + " cannot be totalled: " + why(a) + why(ind)));
                continue;
            }
            Object ccy = field(statement, "currency", 697, 26, 12);
            if (byteCount(ccy, 697, 37) > 0) {
                Object current = field(a, "currency", 697, 60, 9);
                if (current != UNKNOWN && test(NE, current, ccy, 697, 85, 9)) {
                    usable = false;
                    problems.add(record("code", "uncountable_entry", "severity", "error", "record", i,
                            "message", "the entry at " + location(field(a, "location", 709, 83, 75), 709, 60)
                                    + " is in " + text(current) + " and the statement is in " + text(ccy) + ", so it is in neither total"));
                    continue;
                }
            }
            Object direction = field(ind, "value", 713, 19, 26);
            if (test(EQ, direction, "CRDT", 713, 26, 13)) {
                Object value = field(a, "value", credits == UNKNOWN ? 715 : 717, credits == UNKNOWN ? 33 : 43, 21);
                credits = credits == UNKNOWN ? value : add(credits, value, 717, 40);
            }
            if (test(EQ, direction, "DBIT", 720, 26, 13)) {
                Object value = field(a, "value", debits == UNKNOWN ? 722 : 724, debits == UNKNOWN ? 32 : 41, 21);
                debits = debits == UNKNOWN ? value : add(debits, value, 724, 38);
            }
        }
        if (credits == UNKNOWN) credits = zero(field(statement, "currency", 734, 28, 9));
        if (debits == UNKNOWN) debits = zero(field(statement, "currency", 737, 27, 9));
        return new Totals(credits, debits, usable, problems);
    }

    private String why(Object f) {
        if (has(f, "why", 750, 5)) return text(field(f, "why", 751, 24, 9)) + " ";
        return test(EQ, field(f, "status", 753, 9, 17), "unknown", 753, 17, 5) ? "the element is absent " : "";
    }

    private Object zero(Object currency) {
        if (byteCount(currency, 743, 24) == 0) return UNKNOWN;
        Object zero = FinioIso20022.moneyOf(text(currency), "0");
        if (zero == UNKNOWN) throw site(746, 5).error(1003, "money.of: " + text(currency) + " is not a known currency");
        return zero;
    }

    private void check(Object fields, String concept, Object want, Object row, String code, String phrase, int line) {
        Object got = index(fields, concept, line, 17);
        String expected = text(want);
        String message, found;
        if (test(NE, field(got, "status", line + 1, 11, 19), "ok", line + 1, 19, 5)) {
            message = phrase + " nothing readable; the entries give " + expected;
            found = text(field(got, "raw", line + 4, 64, 9));
        } else {
            Object value = field(got, "value", line + 6, 11, 18);
            if (test(EQ, value, want, line + 6, 18, 5)) return;
            found = text(value);
            message = phrase + " " + found + "; the entries give " + expected;
        }
        issues.add(record("code", code, "severity", "error", "record", row, "concept", concept,
                "message", message, "expected", expected, "found", found));
    }
}
