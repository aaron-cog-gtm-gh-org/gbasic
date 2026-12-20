package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRecord;
import org.gbasic.migration.runtime.GbRecord.Field;
import org.gbasic.migration.runtime.GbRecord.Method;

public final class RecordMethodDispatchTest {
    private RecordMethodDispatchTest() {}

    private static Object greet(GbRecord receiver, Object... args) {
        return "hi " + receiver.get("name");
    }

    static GbRecord person() {
        return GbRecord.of(new Field("name", "ada"),
                new Field("address", GbRecord.of(new Field("city", "london"))));
    }

    static GbRecord renameAndMove(GbRecord person) {
        return person.with("name", "grace")
                .with("address", ((GbRecord) person.get("address")).with("city", "baltimore"));
    }

    static GbRecord attachGreeting(GbRecord person) {
        return person.with("hello", (Method) RecordMethodDispatchTest::greet);
    }

    static Object city(GbRecord person) {
        return ((GbRecord) person.get("address")).get("city");
    }

    public static void main(String[] args) {
        GbRecord person = person();
        GbPrint.print(person.get("name"));
        GbPrint.print(city(person));

        person = renameAndMove(person);
        GbPrint.print(person.get("name"));
        GbPrint.print(city(person));

        person = attachGreeting(person);
        GbPrint.print(person.call("hello"));
    }
}
