package org.gbasic.migration.stdlib;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import org.gbasic.migration.runtime.GbCodec;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbPrint.Missing;
import org.gbasic.migration.runtime.GbValues;
import org.gbasic.migration.runtime.GbWebClient;
import org.junit.jupiter.api.Test;

/** tests/soap/soap_test.bas, line for line, against the native run's stdout (fixtures/soap/soap_test.out). */
class SoapClientTest {
    @Test
    void soapEscapeEncodesAttributeAndTextMetacharacters() {
        assertEquals("&lt;&amp;&quot;&apos;&gt;", Soap.escape("<&\"'>"));
    }

    private final List<String> out = new ArrayList<>();
    private int checks;
    private int mismatches;
    private Soap soap;
    private SoapReplay replay;

    private void check(String label, Object got, Object want) {
        checks++;
        if (Objects.equals(String.valueOf(got), String.valueOf(want))) {
            out.add("ok   " + label);
        } else {
            mismatches++;
            out.add("MISMATCH " + label + ": got " + got + ", want " + want);
        }
    }

    private record Attempt(Object value, String raised, Map<String, Object> details) {}

    private Attempt attempt(Map<String, Object> c, String action, Object body) {
        try {
            return new Attempt(soap.values(soap.call(c, action, body, Missing.UNKNOWN)), null, null);
        } catch (Soap.Fault f) {
            return new Attempt(null, f.getMessage(), f.details());
        } catch (GbError e) {
            return new Attempt(null, e.getMessage(), Map.of());
        }
    }

    private String el(String name, Object content) {
        return soap.element(name, content, GbValues.record("ns", "urn:gbasic.soap.test"));
    }

    private static String refusal(Supplier<Object> f) {
        try {
            f.get();
            return "no refusal";
        } catch (GbError e) {
            return e.getMessage();
        }
    }

    @Test
    void soapTestMatchesTheNativeRun() throws Exception {
        replay = new SoapReplay(Set.of());
        soap = replay.soap();
        String base = SoapReplay.BASE;
        List<String> texts = List.of("a<b", "x & y", "it's \"quoted\"", "  spaced  ", "ünïcödé €", "line\none", "]]>", "");
        for (String version : List.of("1.1", "1.2")) {
            String path = version.equals("1.2") ? "/soap12" : "/soap11";
            Map<String, Object> c = soap.client(base + path, GbValues.record("version", version));
            out.add("-- SOAP " + version);
            for (int i = 0; i < texts.size(); i++) {
                Attempt r = attempt(c, "echo", el("echo", GbValues.record("s", texts.get(i))));
                check(version + " echo " + i + " back exactly", r.value(), GbValues.record("echoResult", texts.get(i)));
                answer(version, "echo" + i, r.value());
            }
            Attempt r = attempt(c, "add", el("add", GbValues.record("a", GbValues.num(2), "b", GbValues.num(40))));
            check(version + " add", r.value(), GbValues.record("addResult", "42"));
            answer(version, "add", r.value());
            r = attempt(c, "quote", el("quote", GbValues.record("symbol", "ACME")));
            check(version + " a complex answer", r.value(), GbValues.record("quoteResult", GbValues.record("symbol", "ACME",
                    "price", "12.50", "tags", GbValues.record("string", GbValues.array("blue", "chip & dip")))));
            answer(version, "quote", r.value());
            r = attempt(c, "nothing", el("nothing", List.of()));
            check(version + " an answer left out: the empty wrapper's \"\"", r.value(), "");
            answer(version, "nothing", r.value());
            r = attempt(c, "fail", el("fail", GbValues.record("kind", "client")));
            check(version + " a fault raises", r.raised() != null, true);
            check(version + "   its reason", r.details().get("reason"), "bad input: client");
            check(version + "   the HTTP status", r.details().get("status"), 500);
            check(version + "   and its detail, as XML", ((String) r.details().get("detail")).contains("kind client"), true);
            answer(version, "fail_client", GbValues.record("fault", r.details().get("fault"), "subfault",
                    r.details().get("subfault"), "reason", r.details().get("reason"), "detail",
                    ((String) r.details().get("detail")).contains("kind client")));
            r = attempt(c, "fail", el("fail", GbValues.record("kind", "server")));
            check(version + " a server fault", r.details().get("reason"), "the back end is down");
            answer(version, "fail_server", GbValues.record("fault", r.details().get("fault"), "subfault",
                    r.details().get("subfault"), "reason", r.details().get("reason")));
            r = attempt(c, "add", el("add", GbValues.record("a", GbValues.num(2), "b", GbValues.num(40), "c", GbValues.num(1))));
            check(version + " an element the schema lacks is refused by spyne", r.raised() != null, true);
            r = attempt(c, "add", soap.element("add", GbValues.record("a", GbValues.num(2), "b", GbValues.num(40)),
                    GbValues.record("ns", "urn:gbasic.soap.test", "qualify", false)));
            check(version + " so are unqualified children, which this schema does not take", r.raised() != null, true);
        }

        out.add("");
        out.add("-- what is sent, as /raw recorded it");
        Map<String, Object> c = soap.client(base + "/raw?case=empty", GbValues.record("version", "1.1", "headers",
                GbValues.record("Authorization", "Basic dTpw"), "header", "<t:Token xmlns:t=\"urn:t\">abc</t:Token>"));
        Object r0 = soap.call(c, "urn:x#Op", el("Op", GbValues.record("v", "1")),
                GbValues.record("header", GbValues.array("<t:Trace xmlns:t=\"urn:t\">9</t:Trace>")));
        check("an empty Body answers unknown", r0 == Missing.UNKNOWN, true);
        GbWebClient.Request got = replay.last.get("/raw?case=empty");
        check("1.1: SOAPAction quoted", SoapReplay.header(got, "SOAPAction"), "\"urn:x#Op\"");
        check("1.1: the content type", SoapReplay.header(got, "Content-Type"), "text/xml; charset=utf-8");
        check("the client's HTTP headers", SoapReplay.header(got, "Authorization"), "Basic dTpw");
        check("the envelope, the client's Header block then the call's", got.body(), "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\"><soap:Header><t:Token xmlns:t=\"urn:t\">"
                + "abc</t:Token><t:Trace xmlns:t=\"urn:t\">9</t:Trace></soap:Header><soap:Body><m:Op xmlns:m=\"urn:gbasic.soap.test\">"
                + "<m:v>1</m:v></m:Op></soap:Body></soap:Envelope>");
        Map<String, Object> c12 = soap.client(base + "/raw?case=fault12", GbValues.record("version", "1.2"));
        Attempt r = attempt(c12, "urn:x#Op", el("Op", List.of()));
        got = replay.last.get("/raw?case=fault12");
        check("1.2: the action in the content type", SoapReplay.header(got, "Content-Type"),
                "application/soap+xml; charset=utf-8; action=\"urn:x#Op\"");
        check("1.2: no SOAPAction header", SoapReplay.header(got, "SOAPAction") != null, false);
        check("a 1.2 fault: its code", r.details().get("fault"), "e:Sender");
        check("  its subcode", r.details().get("subfault"), "m:BadSymbol");
        check("  its reason", r.details().get("reason"), "no such symbol");
        check("  its node", r.details().get("actor"), "urn:edge");
        check("  its detail", r.details().get("detail"), "<m:sym xmlns:m=\"urn:m\">ZZZ</m:sym>");
        check("  the message", r.raised(), "soap.call: " + base + "/raw?case=fault12 answered a fault: e:Sender: no such symbol");

        out.add("");
        out.add("-- answers that are not what was asked, each said");
        check("an HTML 404", raw("html404", "1.1").raised(), "soap.call: HTTP 404 from " + base
                + "/raw?case=html404, and not a SOAP envelope: <html><body><h1>Not Found</h1></body></html>");
        check("text that is not XML", raw("notxml", "1.1").raised(), "soap.call: the answer from " + base
                + "/raw?case=notxml is not XML: this is not xml");
        check("a 1.2 envelope to a 1.1 client", raw("v12", "1.1").raised(), "soap.call: " + base
                + "/raw?case=v12 answered a SOAP 1.2 envelope to a SOAP 1.1 request; give the client { version: \"1.2\" }");
        check("a fault with HTTP 200 is still a fault", raw("fault200", "1.1").details().get("reason"), "at 200");
        check("an envelope with no Body", raw("nobody", "1.1").raised(), "soap.call: the envelope from " + base
                + "/raw?case=nobody has no Body");
        check("XML that is not an envelope", raw("notenvelope", "1.1").raised(), "soap.call: HTTP 200 from " + base
                + "/raw?case=notenvelope, and not a SOAP envelope: <answer>42</answer>");

        out.add("");
        out.add("-- refusals, each beside the call that works above");
        check("a version there is none of", refusal(() -> soap.client(base, GbValues.record("version", "2"))),
                "soap.client: version is \"1.1\" or \"1.2\", not 2");
        check("a misspelt option", refusal(() -> soap.client(base, GbValues.record("verison", "1.2"))),
                "soap.client: unknown option 'verison' (the options are: version, headers, header, timeout, security)");
        check("a NUL in a value", refusal(() -> el("echo", GbValues.record("s", "a\0"))),
                "soap: a value holds a NUL byte, which XML cannot carry");
        check("an element name XML has no such", refusal(() -> el("1st", "x")), "soap.element: '1st' is not an XML element name");
        check("a body that is not XML text", refusal(() -> soap.call(soap.client(base + "/soap11", Missing.UNKNOWN), "echo",
                GbValues.record("s", "x"), Missing.UNKNOWN)), "soap.call: the body is XML text, such as soap.element makes, not record");
        check("an action holding a quote", refusal(() -> soap.call(soap.client(base + "/soap11", Missing.UNKNOWN), "a\"b", "<x/>",
                Missing.UNKNOWN)), "soap.call: the action cannot hold a quote or a line break");

        out.add("checks: " + checks);
        out.add("mismatches: " + mismatches);
        assertEquals(SoapReplay.fixture("soap_test.out"), String.join("\n", out) + "\n");
    }

    private void answer(String version, String op, Object value) {
        out.add("ANSWER " + version + " " + op + " " + GbCodec.jsonEncode(value));
    }

    private Attempt raw(String kase, String version) {
        return attempt(soap.client(SoapReplay.BASE + "/raw?case=" + kase, GbValues.record("version", version)), "a", "<x/>");
    }
}
