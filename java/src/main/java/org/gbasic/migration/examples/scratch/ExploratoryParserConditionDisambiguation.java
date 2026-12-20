package org.gbasic.migration.examples.scratch;

import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.runtime.GbValues;

/**
 * examples/scratch/exploratory_parser_condition_disambiguation.bas: a call in
 * an IF condition, a {modifier}= comparison, and a function and a compare
 * modifier sharing the name `overlap`, each read as what it is.
 */
public final class ExploratoryParserConditionDisambiguation {
    /** A `modifier NAME for compare` body: it decides `left OPERATOR right`. */
    @FunctionalInterface
    interface CompareModifier {
        boolean compare(Object left, String operator, Object right);
    }

    /** :16-18 */
    static final CompareModifier LOWERED =
            (left, operator, right) -> compare(lower(left), operator, lower(right));
    /** :28-30 */
    static final CompareModifier OVERLAP = ExploratoryParserConditionDisambiguation::compare;

    private ExploratoryParserConditionDisambiguation() {}

    public static void main(String[] args) {
        String name = "Bob";
        String ageText = "18";
        if (GbText.len(name) > 0) {
            GbPrint.print("len call");
        }
        if (name.startsWith("B")) {
            GbPrint.print("starts_with call");
        }
        if (compare(GbValues.number(ageText), ">=", GbNumber.integer(18))) {
            GbPrint.print("number call");
        }
        if (LOWERED.compare(name, "=", "bob")) {
            GbPrint.print("lowered modifier");
        }
        if (compare(overlap(name), "=", "Bob")) {
            GbPrint.print("overlap function");
        }
        if (OVERLAP.compare(name, "=", "Bob")) {
            GbPrint.print("overlap modifier");
        }
    }

    /** :24-26 */
    static Object overlap(Object value) {
        return value;
    }

    static Object lower(Object value) {
        return value instanceof String s ? GbText.lower(s) : value;
    }

    /** compare(left, operator, right): strings by codepoint, numbers numerically. */
    static boolean compare(Object left, String operator, Object right) {
        int order;
        if (left instanceof String a && right instanceof String b) {
            order = Integer.signum(codepointOrder(a, b));
        } else if (left instanceof GbNumber a && right instanceof GbNumber b) {
            GbNumber.Order o = a.compare(b);
            if (o == GbNumber.Order.UNORDERED) {
                return operator.equals("!=");
            }
            order = o == GbNumber.Order.LESS ? -1 : o == GbNumber.Order.GREATER ? 1 : 0;
        } else {
            boolean same = left.equals(right);
            return switch (operator) {
                case "=" -> same;
                case "!=" -> !same;
                default -> throw new GbError("cannot order these values");
            };
        }
        return switch (operator) {
            case "=" -> order == 0;
            case "!=" -> order != 0;
            case "<" -> order < 0;
            case "<=" -> order <= 0;
            case ">" -> order > 0;
            case ">=" -> order >= 0;
            default -> throw new GbError("unknown compare operator " + operator);
        };
    }

    private static int codepointOrder(String a, String b) {
        int i = 0;
        int j = 0;
        while (i < a.length() && j < b.length()) {
            int x = a.codePointAt(i);
            int y = b.codePointAt(j);
            if (x != y) {
                return Integer.compare(x, y);
            }
            i += Character.charCount(x);
            j += Character.charCount(y);
        }
        return Integer.compare(a.length() - i, b.length() - j);
    }
}
