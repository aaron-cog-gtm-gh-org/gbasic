package org.gbasic.migration.examples;

import java.util.LinkedHashMap;
import java.util.Map;

import org.gbasic.migration.runtime.GbFunction;
import org.gbasic.migration.runtime.GbFunctionCodec;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

public final class FunctionSerializeTest {
    static final GbFunction GREET = new GbFunction(new GbFunction.Name("greet", null), 1,
            call -> "hi " + GbPrint.format(call.argument(0)));
    static final GbFunction DESCRIBE = new GbFunction(new GbFunction.Name("describe", null), 0,
            call -> GbPrint.format(call.receiver().get("name")) + " has "
                    + GbPrint.format(call.receiver().get("balance")));

    private FunctionSerializeTest() {}

    static GbFunctionCodec codec() {
        return new GbFunctionCodec(Map.of(GREET.name(), GREET, DESCRIBE.name(), DESCRIBE));
    }

    static Map<String, Object> account(String name, GbNumber balance) {
        Map<String, Object> account = new LinkedHashMap<>();
        account.put("name", name);
        account.put("balance", balance);
        account.put("describe", DESCRIBE);
        return account;
    }

    public static void main(String[] args) {
        GbFunctionCodec codec = codec();
        GbFunction g = GREET;
        byte[] s = codec.serialize(g);
        GbFunction h = (GbFunction) codec.deserialize(s);
        GbPrint.print(h.type());
        GbPrint.print(h.invoke("bob"));
        GbPrint.print(h.equals(GREET));

        Map<String, Object> account = account("alice", GbNumber.integer(100));
        @SuppressWarnings("unchecked")
        Map<String, Object> copy = (Map<String, Object>) codec.deserialize(codec.serialize(account));
        GbPrint.print(GbFunction.invokeMethod(copy, "describe"));
    }
}
