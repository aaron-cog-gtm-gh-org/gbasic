package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRecord;
import org.gbasic.migration.runtime.GbRecord.Field;

public final class RecordTest {
    private RecordTest() {}

    static GbRecord customer() {
        return GbRecord.of(new Field("name", "Ada"), new Field("age", 37L),
                new Field("balance", GbNumber.parse("120.00")));
    }

    public static void main(String[] args) {
        GbRecord customer = customer();
        GbPrint.print(customer.get("name"));
        customer = customer.with("name", "Grace");
        GbPrint.print(customer.get("name"));

        String field = "age";
        GbPrint.print(customer.get(field));
    }
}
