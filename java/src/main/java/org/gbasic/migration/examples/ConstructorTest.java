package org.gbasic.migration.examples;

import java.util.function.Consumer;
import org.gbasic.migration.runtime.GbNumber;

import static org.gbasic.migration.runtime.GbNumber.Operator.ADD;
import static org.gbasic.migration.runtime.GbNumber.integer;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class ConstructorTest {
    private ConstructorTest() {}

    static final class Prototype {
        String name = "";
        GbNumber opening = integer(0);
        GbNumber balance = integer(0);
        String label = "";
        String kind = "";
        GbNumber x;
        Consumer<Prototype> constructor;

        Prototype derive(String nameOverride, GbNumber openingOverride, Consumer<Prototype> constructorOverride) {
            var next = new Prototype();
            next.name = nameOverride == null ? name : nameOverride;
            next.opening = openingOverride == null ? opening : openingOverride;
            next.balance = balance;
            next.label = label;
            next.kind = kind;
            next.x = x;
            next.constructor = constructorOverride == null ? constructor : constructorOverride;
            if (next.constructor != null) {
                next.constructor.accept(next);
            }
            return next;
        }

        GbNumber deposit(GbNumber amount) {
            balance = balance.calculate(ADD, amount, code -> System.err.println("warning " + code));
            return balance;
        }
    }

    static void initializeAccount(Prototype self) {
        self.balance = self.opening;
        self.label = "acct:" + self.name;
    }

    private static void baseConstructor(Prototype self) {
        self.kind = "base";
    }

    private static void derivedConstructor(Prototype self) {
        self.kind = "derived";
    }

    public static void main(String[] args) {
        var account = new Prototype();
        account.constructor = ConstructorTest::initializeAccount;

        var a = account.derive("alice", integer(100), null);
        print(a.balance);
        print(a.label);

        var b = account.derive("bob", integer(50), null);
        print(b.balance);
        print(b.label);

        var account2 = new Prototype();
        account2.constructor = ConstructorTest::initializeAccount;
        var c = account2.derive("carol", integer(10), null);
        print(c.deposit(integer(5)));

        var base = new Prototype();
        base.constructor = ConstructorTest::baseConstructor;
        print(base.derive(null, null, null).kind);
        var derived = base.derive(null, null, ConstructorTest::derivedConstructor);
        print(derived.derive(null, null, null).kind);

        var plain = new Prototype();
        plain.x = integer(1);
        print(plain.derive(null, null, null).x);
    }
}
