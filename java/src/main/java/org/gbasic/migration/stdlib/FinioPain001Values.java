package org.gbasic.migration.stdlib;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.Money;

import static org.gbasic.migration.runtime.GbOps.Comparison.EQ;
import static org.gbasic.migration.runtime.GbOps.Comparison.NE;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.stdlib.Finio.record;

final class FinioPain001Values extends FinioValueValidator {
    FinioPain001Values() { super("pain001"); }

    @Override List<Map<String, Object>> validate(Object doc) {
        Object rows = field(doc, "records", 154, 15, 5);
        Object entities = field(doc, "entities", 155, 14, 5);
        Object header = field(entities, "header", 156, 22, 5);
        if (header == UNKNOWN) issue("missing_group_header", "the message has no GrpHdr");
        Object blocks = field(entities, "blocks", 160, 17, 26);
        if (count(blocks, 160, 26) == 0)
            issue("no_payment_information", "the message carries no PmtInf block, so it instructs nothing");
        Object totalCount = 0, total = UNKNOWN, currency = "";
        boolean usable = true;
        for (Object block : each(blocks, 168, 5)) {
            Object payment = field(block, "payment_info", 169, 20, 9);
            Object paymentFields = fields(rows, payment, 169, 18, 34, 9);
            Object txs = transactions(block);
            var t = totalTransactions(rows, txs);
            int size = count(txs, 171, 31);
            totalCount = add(totalCount, size, 171, 31);
            issues.addAll(t.problems());
            if (!t.usable()) usable = false;
            checkCount(paymentFields, size, payment, "block_transaction_count", "this payment block counts");
            if (t.usable()) {
                checkSum(paymentFields, t.total(), t.currency(), payment, "block_control_sum", "this payment block's control sum is");
                if (total == UNKNOWN) {
                    total = t.total();
                    currency = t.currency();
                } else if (test(EQ, currency, t.currency(), 187, 30, 17)) {
                    total = add(total, t.total(), 188, 35);
                } else {
                    usable = false;
                    issue("mixed_currency_message", payment, "this payment block is in " + text(t.currency())
                            + " and an earlier one is in " + text(currency) + ", so the message control sum totals two currencies");
                }
            }
            for (Object i : each(txs, 203, 9)) {
                Object f = fields(rows, i, 204, 21, 25, 13);
                Object id = field(f, "end_to_end_id", 205, 17, 39);
                if (test(NE, field(id, "status", 205, 31, 39), "ok", 205, 39, 13)) {
                    Object amount = field(f, "amount", 207, 90, 81);
                    issue("missing_end_to_end_id", i, "the transaction at "
                            + location(field(amount, "location", 207, 97, 81), 207, 70)
                            + " carries no EndToEndId, so what clears cannot be matched to what was sent");
                }
                Object iban = field(f, "creditor_iban", 210, 17, 40);
                if (test(NE, field(iban, "status", 210, 32, 40), "ok", 210, 40, 13))
                    issue("missing_creditor_account", i, "a transaction names no creditor account");
            }
        }
        if (header != UNKNOWN) {
            Object hf = fields(rows, header, 217, 18, 30, 9);
            checkCount(hf, totalCount, header, "message_transaction_count", "the group header counts");
            if (usable && total != UNKNOWN)
                checkSum(hf, total, currency, header, "message_control_sum", "the group header's control sum is");
        }
        return issues;
    }

    record Total(Object total, Object currency, boolean usable, List<Map<String, Object>> problems) {}

    Total blockTotal(Object rows, Object block) {
        return totalTransactions(rows, transactions(block));
    }

    private Object transactions(Object block) {
        return field(block, "transactions", 233, 21, 5);
    }

    private Total totalTransactions(Object rows, Object txs) {
        Object total = UNKNOWN, currency = "";
        boolean usable = true;
        var problems = new ArrayList<Map<String, Object>>();
        for (Object i : each(txs, 233, 5)) {
            Object a = field(fields(rows, i, 234, 17, 21, 9), "amount", 234, 28, 9);
            if (test(NE, field(a, "status", 235, 13, 21), "ok", 235, 21, 9)) {
                usable = false;
                problems.add(record("code", "unreadable_amount", "severity", "error", "record", i,
                        "message", "the amount at " + location(field(a, "location", 238, 86, 78), 238, 63)
                                + " cannot be read, so this block's control sum cannot be checked"));
            } else if (byteCount(currency, 241, 32) == 0) {
                currency = field(a, "currency", 242, 24, 17);
                total = field(a, "value", 243, 26, 17);
            } else {
                Object ccy = field(a, "currency", 245, 29, 22);
                if (test(NE, currency, ccy, 245, 25, 17)) {
                    usable = false;
                    problems.add(record("code", "mixed_currency_block", "severity", "error", "record", i,
                            "message", "this payment block mixes " + text(currency) + " and " + text(ccy)
                                    + ", and a control sum carries no currency of its own -- so it can total only one"));
                } else {
                    total = add(total, field(a, "value", 251, 39, 37), 251, 35);
                }
            }
        }
        return new Total(total, currency, usable, problems);
    }

    private void checkCount(Object fields, Object want, Object row, String code, String phrase) {
        String concept = "number_of_transactions";
        Object got = index(fields, concept, 260, 17);
        String expected = text(want);
        if (test(NE, field(got, "status", 261, 11, 19), "ok", 261, 19, 5)) {
            detail(code, row, concept, phrase + " nothing readable; there are " + expected, expected,
                    text(field(got, "raw", 264, 64, 9)));
        } else {
            Object value = field(got, "value", 266, 11, 18);
            if (!test(EQ, value, want, 266, 18, 5)) {
                String found = text(value);
                detail(code, row, concept, phrase + " " + found + "; there are " + expected
                        + " (" + location(field(got, "location", 271, 63, 16), 271, 36) + ")", expected, found);
            }
        }
    }

    private void checkSum(Object fields, Object want, Object currency, Object row, String code, String phrase) {
        String concept = "control_sum";
        Object got = index(fields, concept, 276, 17);
        if (test(NE, field(got, "status", 277, 11, 19), "ok", 277, 19, 5)) {
            String expected = moneyText(want, 279, 73);
            detail(code, row, concept, phrase + " missing; the transactions give " + expected, expected, "");
        } else {
            Object value = field(got, "value", 282, 34, 5);
            Object stated = isText(currency) && isText(value)
                    ? FinioIso20022.moneyOf(text(currency), text(value)) : UNKNOWN;
            if (stated == UNKNOWN) {
                issues.add(record("code", code, "severity", "error", "record", row, "concept", concept,
                        "message", phrase + " '" + text(value) + "', which is not a decimal amount", "found", text(value)));
            } else if (!test(EQ, stated, want, 288, 15, 5)) {
                String found = moneyText(stated, 292, 48);
                String expected = moneyText(want, 293, 38);
                detail(code, row, concept, phrase + " " + found + "; the transactions give " + expected
                        + " (" + location(field(got, "location", 293, 94, 16), 293, 67) + ")", expected, found);
            }
        }
    }

    private String moneyText(Object value, int line, int column) {
        if (value instanceof Money money) return money.text(2);
        throw site(line, column).error(1003, "money.text expects money");
    }

    private static boolean isText(Object value) {
        return value instanceof String || value instanceof Finio.Raw;
    }

    private void detail(String code, Object row, String concept, String message, String expected, String found) {
        issues.add(record("code", code, "severity", "error", "record", row, "concept", concept,
                "message", message, "expected", expected, "found", found));
    }
}
