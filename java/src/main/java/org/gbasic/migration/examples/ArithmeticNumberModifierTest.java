package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

public final class ArithmeticNumberModifierTest {
    private ArithmeticNumberModifierTest() {}

    public static void main(String[] args) {
        GbPrint.print(birthYear("42"));
    }

    static GbNumber birthYear(String text) {
        GbNumber age;
        try {
            age = GbNumber.parse(text);
        } catch (NumberFormatException invalid) {
            throw new IllegalArgumentException("number modifier expects a valid number string", invalid);
        }
        return GbNumber.integer(2026).calculate(GbNumber.Operator.SUBTRACT, age, System.err::println);
    }
}
