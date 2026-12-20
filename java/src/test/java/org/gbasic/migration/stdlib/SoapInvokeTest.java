package org.gbasic.migration.stdlib;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint.Missing;
import org.gbasic.migration.runtime.GbValues;
import org.junit.jupiter.api.Test;

/** tests/soap/invoke_test.bas, line for line, against the native run's stdout (fixtures/soap/invoke_test.out). */
class SoapInvokeTest {
    private final List<String> out = new ArrayList<>();
    private int checks;
    private int bad;

    private void check(String what, Object got, Object want) {
        checks++;
        if (Objects.equals(String.valueOf(got), String.valueOf(want))) {
            out.add("ok   " + what);
        } else {
            bad++;
            out.add("MISMATCH " + what + ": got " + got + ", want " + want);
        }
    }

    private void said(String what, Supplier<Object> f, String words) {
        checks++;
        try {
            f.get();
            bad++;
            out.add("MISMATCH " + what + ": nothing was raised");
        } catch (GbError e) {
            if (e.getMessage().equals(words)) {
                out.add("ok   " + what);
            } else {
                bad++;
                out.add("MISMATCH " + what + ": got " + e.getMessage());
            }
        }
    }

    private static Map<String, Object> rec(Object... kv) {
        return GbValues.record(kv);
    }

    private static GbNumber n(long v) {
        return GbValues.num(v);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> result(Object r) {
        return (Map<String, Object>) ((Map<String, Object>) r).get("orderResult");
    }

    @Test
    void invokeTestMatchesTheNativeRun() throws Exception {
        SoapReplay replay = new SoapReplay(Set.of());
        Soap soap = replay.soap();
        String base = SoapReplay.BASE;
        String wsdl = base + "/soap11?wsdl";
        Map<String, Object> one = rec("o", rec("id", n(1)));

        out.add("-- answers read by the WSDL's types");
        Map<String, Object> r = result(raw(soap, wsdl, "offset").call("order", one));
        check("a dateTime's offset applied: a UTC instant", r.get("placed"), "2027-01-02 01:04:05");
        check("a date's zone dropped", r.get("due"), "2027-01-02");
        check("a time's zone dropped", r.get("at"), "23:59:59");
        check("absent optional children are unknown", List.of(r.get("id") == Missing.UNKNOWN, r.get("items") == Missing.UNKNOWN),
                List.of(true, true));
        check("and no warning", replay.lastWarning() != null, false);
        r = result(raw(soap, wsdl, "months").call("order", one));
        check("a negative duration of years and months", r.get("wait"), "-1 year -2 months -3 days -4 hours -5 minutes -6 seconds");
        check("-INF and NaN", List.of(r.get("weight"), r.get("ratio")), List.of("-inf", "nan"));
        r = result(raw(soap, wsdl, "double").call("order", one));
        check("an xs:double is a double (an exact decimal would add to 0.3)",
                ((GbNumber) r.get("weight")).calculate(GbNumber.Operator.ADD, (GbNumber) r.get("ratio"), w -> { }),
                "0.30000000000000004");
        r = result(raw(soap, wsdl, "fraction").call("order", one));
        check("a fraction of a second is cut", r.get("placed"), "2027-01-02 03:04:05");
        check("and said", replay.lastWarning(), "soap: order.orderResult.placed has a fraction of a second (.1234567), "
                + "which was cut: gBASIC's times stop at whole seconds");
        r = result(raw(soap, wsdl, "nooffset").call("order", one));
        check("a dateTime with no offset is read as UTC", r.get("placed"), "2027-01-02 03:04:05");
        check("and said", replay.lastWarning(), "soap: order.orderResult.placed is 2027-01-02T03:04:05, with no offset; it was read as UTC");
        r = result(raw(soap, wsdl, "enum").call("order", one));
        check("a value outside the enumeration is kept", r.get("color"), "purple");
        check("and said", replay.lastWarning(), "soap: order.orderResult.color answered 'purple', which is not one of the WSDL's red, green, blue");
        r = result(raw(soap, wsdl, "extra").call("order", one));
        check("an element the WSDL lacks is left out", List.of(r.get("id"), r.containsKey("surprise")), List.of(1, false));
        check("and said", replay.lastWarning(), "soap: order.orderResult answered <t:surprise>, which the WSDL does not declare; it was left out");
        r = result(raw(soap, wsdl, "derived").call("order", one));
        check("xsi:type reads the derived type's fields", List.of(r.get("id"), r.get("reason")), List.of(9, "sub"));

        said("a value not of its type raises", () -> raw(soap, wsdl, "badint").call("order", one),
                "soap: order.orderResult.id answered '12x', which is not an xs:long");
        said("two where the WSDL allows one", () -> raw(soap, wsdl, "twice").call("order", one),
                "soap: order.orderResult answered 2 <id>, where the WSDL allows one");
        said("an answer that is another element", () -> raw(soap, wsdl, "wrongroot").call("order", one),
                "soap: order answered <other> in {urn:x}, where the WSDL says {urn:gbasic.soap.test}orderResponse");

        out.add("-- a bare call of two parts: its bytes");
        Soap.Service b = soap.service(Path.of("tests/soap/wsdl/bare.wsdl"), rec("endpoint", base + "/raw?case=empty"));
        Object rb = b.call("send", rec("target", rec("@rev", n(3), "iban", "DE00", "name", "Ann", "tag", GbValues.array("x", "y")),
                "count", n(7)));
        check("an empty answer is unknown", rb == Missing.UNKNOWN, true);
        String sent = replay.sentBody("/raw?case=empty");
        check("the parts in the message's order, each element in its namespace, the choice's one, the attribute",
                sent.contains("<soap:Body><count xmlns=\"urn:b\">7</count><target xmlns=\"urn:b\" rev=\"3\"><name>Ann</name>"
                        + "<iban>DE00</iban><tag>x</tag><tag>y</tag></target></soap:Body>"), true);
        check("the action as the binding names it", SoapReplay.header(replay.last.get("/raw?case=empty"), "SOAPAction"), "\"urn:b#send\"");

        out.add("-- refused before anything is sent");
        Soap.Service rb2 = soap.service(Path.of("tests/soap/wsdl/bare.wsdl"), rec("endpoint", base + "/raw?case=refused"));
        said("an operation that is not there", () -> rb2.call("sned", rec()),
                "soap: the service has no operation 'sned'; its operations are send");
        said("both of a choice", () -> rb2.call("send", rec("count", n(1), "target", rec("@rev", n(1), "name", "a", "card", "c", "iban", "i"))),
                "soap: send.target gives both 'card' and 'iban', which are a choice: give one");
        said("a required attribute", () -> rb2.call("send", rec("count", n(1), "target", rec("name", "a", "card", "c"))),
                "soap: send.target needs its attribute '@rev' (required by the WSDL)");
        said("a required child", () -> rb2.call("send", rec("count", n(1), "target", rec("@rev", n(1), "card", "c"))),
                "soap: send.target.name is required by the WSDL, and is not given");
        said("more than maxOccurs", () -> rb2.call("send", rec("count", n(1), "target", rec("@rev", n(1), "name", "a", "card", "c",
                "tag", GbValues.array("1", "2", "3")))), "soap: send.target.tag has 3 items; the WSDL allows at most 2");
        said("a field the WSDL lacks, with its near miss", () -> rb2.call("send", rec("count", n(1), "target",
                rec("@rev", n(1), "Name", "a", "card", "c"))),
                "soap: send.target has a field 'Name', which the WSDL does not; its fields are name, card, iban, tag, @rev -- did you mean 'name'?");
        said("a fraction for an xs:int", () -> rb2.call("send", rec("count", GbValues.number("1.5"), "target",
                rec("@rev", n(1), "name", "a", "card", "c"))), "soap: send.count is 1.5, and an xs:int is a whole number");
        said("outside an xs:int", () -> rb2.call("send", rec("count", n(3000000000L), "target", rec("@rev", n(1), "name", "a", "card", "c"))),
                "soap: send.count is 3000000000, outside an xs:int's range");
        said("text that is not a number", () -> rb2.call("send", rec("count", "seven", "target", rec("@rev", n(1), "name", "a", "card", "c"))),
                "soap: send.count is 'seven', which is not a number (xs:int)");
        said("a part that is not there", () -> rb2.call("send", rec("count", n(1), "targ", rec())), "soap: send has no part 'targ'");
        said("text where a record is", () -> rb2.call("send", rec("count", n(1), "target", "x")),
                "soap: send.target is a string, and the WSDL makes it a record of: name, card, iban, tag, @rev");
        Soap.Service s = soap.service(wsdl, rec("endpoint", base + "/raw?case=refused"));
        said("a value outside the enumeration", () -> s.call("order", rec("o", rec("color", "purple"))),
                "soap: order.o.color is 'purple', and the WSDL allows only red, green, blue");
        said("a required child in an array's item", () -> s.call("order", rec("o", rec("items", rec("Item", GbValues.array(rec("qty", n(1))))))),
                "soap: order.o.items.Item[0].sku is required by the WSDL, and is not given");
        said("text that is not a dateTime", () -> s.call("order", rec("o", rec("placed", "yesterday"))),
                "soap: order.o.placed is 'yesterday', which is not an xs:dateTime");
        said("a duration of mixed signs", () -> s.call("order", rec("o", rec("wait", new GbDuration(0, 1, 0, -1, 0, 0, 0)))),
                "soap: order.o.wait is 1 month -1 day, which mixes signs; an xs:duration has one");
        said("not a boolean", () -> s.call("order", rec("o", rec("rush", "yes"))),
                "soap: order.o.rush is yes, and an xs:boolean is true or false");
        check("none of the refused calls was sent", replay.last.containsKey("/raw?case=refused"), false);

        out.add("-- the forms of a value");
        Soap.Service e = soap.service(wsdl, rec("endpoint", base + "/raw?case=empty"));
        e.call("order", rec("o", rec("id", "+42", "weight", GbNumber.inexact(1e20), "ratio", GbValues.number("inf"), "rush", "1",
                "due", GbDateTime.utc(Instant.parse("2027-05-06T07:08:09Z")), "wait", new GbDuration(0, 0, 0, 0, 0, 0, 0),
                "count", GbValues.number("4294967295"))));
        check("numeric text, a boolean's 1, a date from a datetime", replay.sentBody("/raw?case=empty").contains("<id>42</id>"
                + "<count>4294967295</count><due>2027-05-06</due><wait>PT0S</wait><rush>true</rush><weight>1e+20</weight><ratio>INF</ratio>"), true);
        e.call("order", rec("o", rec("items", rec("Item", GbValues.array(rec("sku", "a", "price", GbNumber.inexact(1e21)))))));
        check("an xs:decimal never written with an exponent",
                replay.sentBody("/raw?case=empty").contains("<price>1000000000000000000000</price>"), true);
        e.call("order", rec("o", rec("items", rec("Item", GbValues.array(rec("sku", "a", "price", GbNumber.inexact(1e-9)))))));
        check("nor a small one", replay.sentBody("/raw?case=empty").contains("<price>0.000000001</price>"), true);
        soap.invoke(e, "order", rec("o", Missing.UNKNOWN), rec("header", "<h:auth xmlns:h=\"urn:h\">t</h:auth>"));
        check("soap.invoke with a header; an absent nillable child sent as nil", replay.sentBody("/raw?case=empty").contains(
                "<soap:Header><h:auth xmlns:h=\"urn:h\">t</h:auth></soap:Header><soap:Body><order xmlns=\"urn:gbasic.soap.test\">"
                        + "<o xsi:nil=\"true\""), true);

        out.add("");
        out.add("checks: " + checks);
        out.add("mismatches: " + bad);
        assertEquals(SoapReplay.fixture("invoke_test.out"), String.join("\n", out) + "\n");
    }

    private static Soap.Service raw(Soap soap, String wsdl, String kase) {
        return soap.service(wsdl, rec("endpoint", SoapReplay.BASE + "/raw?case=" + kase));
    }
}
