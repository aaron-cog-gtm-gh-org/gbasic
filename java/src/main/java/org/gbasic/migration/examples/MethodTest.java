package org.gbasic.migration.examples;

import java.util.Locale;
import java.util.function.Function;
import java.util.function.IntConsumer;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

import static org.gbasic.migration.runtime.GbNumber.Operator.ADD;
import static org.gbasic.migration.runtime.GbNumber.integer;

public final class MethodTest {
    private MethodTest() {}

    public static void main(String[] args) {
        IntConsumer warning = code -> System.err.println("gBASIC warning " + code);
        Account account = new Account("checking", integer(0));
        GbPrint.print(account.deposit(integer(100), warning));
        GbPrint.print(account.deposit(integer(50), warning));
        GbPrint.print(account.describe());
        GbPrint.print(account.balance());

        Speaker a = new Speaker("Hello", MethodTest::loud);
        Speaker b = new Speaker("Hello", MethodTest::soft);
        GbPrint.print(a.say());
        GbPrint.print(b.say());

        Outer x = new Outer("X");
        Inner y = new Inner("Y");
        GbPrint.print(x.outer(y));

        LinkedBox shared = new LinkedBox("old");
        LinkedBox s1 = shared.instantiate();
        LinkedBox s2 = shared.instantiate();
        s1.setbox("new");
        GbPrint.print(s1.box());
        GbPrint.print(s2.box());

        CopiedName proto = new CopiedName("orig");
        CopiedName p1 = proto.instantiate();
        CopiedName p2 = proto.instantiate();
        p1.setname("changed");
        GbPrint.print(p1.name());
        GbPrint.print(p2.name());
    }

    static final class Account {
        private final String name;
        private GbNumber balance;

        Account(String name, GbNumber balance) {
            this.name = name;
            this.balance = balance;
        }

        GbNumber deposit(GbNumber amount, IntConsumer warning) {
            balance = balance.calculate(ADD, amount, warning);
            return balance;
        }

        String describe() {
            return name + ": " + GbPrint.format(balance);
        }

        GbNumber balance() {
            return balance;
        }
    }

    record Speaker(String text, Function<Speaker, String> method) {
        String say() {
            return method.apply(this);
        }
    }

    static String loud(Speaker receiver) {
        return receiver.text().toUpperCase(Locale.ROOT);
    }

    static String soft(Speaker receiver) {
        return receiver.text().toLowerCase(Locale.ROOT);
    }

    static class Inner {
        final String tag;

        Inner(String tag) {
            this.tag = tag;
        }

        String inner() {
            return tag;
        }
    }

    static final class Outer extends Inner {
        Outer(String tag) {
            super(tag);
        }

        String outer(Inner other) {
            return tag + "/" + other.inner();
        }
    }

    private static final class BoxSlot {
        private String value;

        private BoxSlot(String value) {
            this.value = value;
        }
    }

    static final class LinkedBox {
        private final BoxSlot slot;

        LinkedBox(String value) {
            this(new BoxSlot(value));
        }

        private LinkedBox(BoxSlot slot) {
            this.slot = slot;
        }

        LinkedBox instantiate() {
            return new LinkedBox(slot);
        }

        void setbox(String value) {
            slot.value = value;
        }

        String box() {
            return slot.value;
        }
    }

    static final class CopiedName {
        private String name;

        CopiedName(String name) {
            this.name = name;
        }

        CopiedName instantiate() {
            return new CopiedName(name);
        }

        void setname(String value) {
            name = value;
        }

        String name() {
            return name;
        }
    }
}
