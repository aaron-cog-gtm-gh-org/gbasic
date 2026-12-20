package org.gbasic.migration.examples;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.IntConsumer;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;

public final class MethodAttachTest {
    private static final IntConsumer WARN = code -> System.err.println("warning " + code
            + " in examples/method_attach_test.bas");

    private MethodAttachTest() {}

    @FunctionalInterface
    interface MethodBody {
        Object invoke(RecordValue receiver, GbNumber... args);
    }

    record Method(String name, int arity, MethodBody body) {
        Object invoke(RecordValue receiver, GbNumber... args) {
            GbRuntimeException.requireArity(name, arity, args.length);
            if (receiver == null) {
                throw new GbRuntimeException(1003, "this is only bound inside a method call");
            }
            return body.invoke(receiver, args);
        }
    }

    static final class RecordValue {
        private final Map<String, Object> fields;

        RecordValue() {
            this(new LinkedHashMap<>());
        }

        private RecordValue(Map<String, Object> fields) {
            this.fields = fields;
        }

        Object get(String field) {
            return fields.get(field);
        }

        void put(String field, Object value) {
            fields.put(field, value);
        }

        RecordValue derive() {
            return new RecordValue(new LinkedHashMap<>(fields));
        }

        Object call(String name, GbNumber... args) {
            Object field = get(name);
            if (!(field instanceof Method method)) {
                throw new GbRuntimeException(1003, name + " is not a function field");
            }
            return method.invoke(this, args);
        }
    }

    static void attach(Object target, Method method) {
        if (!(target instanceof RecordValue record)) {
            throw new GbRuntimeException(1003, "field assignment target expects a record");
        }
        record.put(method.name(), method);
    }

    static RecordValue account() {
        RecordValue account = new RecordValue();
        account.put("name", "checking");
        account.put("balance", GbNumber.integer(0));
        return account;
    }

    static RecordValue prototype() {
        RecordValue proto = new RecordValue();
        proto.put("tag", "P");
        return proto;
    }

    static GbNumber pct(GbNumber n, GbNumber p) {
        return n.calculate(GbNumber.Operator.MULTIPLY, p, WARN).divide(GbNumber.integer(100));
    }

    static Method deposit() {
        return new Method("deposit", 1, (receiver, args) -> addToBalance(receiver, args[0]));
    }

    static Method tip() {
        return new Method("tip", 0, (receiver, args) -> pct(balance(receiver), GbNumber.integer(10)));
    }

    static Method who() {
        return new Method("who", 0, (receiver, args) -> receiver.get("tag"));
    }

    static Method replacementDeposit() {
        return new Method("deposit", 1, (receiver, args) -> addToBalance(receiver,
                args[0].calculate(GbNumber.Operator.MULTIPLY, GbNumber.integer(2), WARN)));
    }

    private static GbNumber balance(RecordValue receiver) {
        return (GbNumber) receiver.get("balance");
    }

    private static GbNumber addToBalance(RecordValue receiver, GbNumber amount) {
        GbNumber updated = balance(receiver).calculate(GbNumber.Operator.ADD, amount, WARN);
        receiver.put("balance", updated);
        return updated;
    }

    public static void main(String[] args) {
        RecordValue account = account();
        attach(account, deposit());
        attach(account, tip());
        GbPrint.print(account.call("deposit", GbNumber.integer(200)));
        GbPrint.print(account.call("tip"));
        GbPrint.print(account.get("deposit") instanceof Method ? "function" : "unknown");

        RecordValue proto = prototype();
        attach(proto, who());
        RecordValue inst = proto.derive();
        GbPrint.print(inst.call("who"));

        // examples/method_attach_test.bas:35-40: this replaces the field only when reached.
        attach(account, replacementDeposit());
        GbPrint.print(account.call("deposit", GbNumber.integer(10)));
    }
}
