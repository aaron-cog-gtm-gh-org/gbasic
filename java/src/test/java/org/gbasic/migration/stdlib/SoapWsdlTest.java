package org.gbasic.migration.stdlib;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import org.gbasic.migration.runtime.GbCodec;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint.Missing;
import org.gbasic.migration.runtime.GbValues;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * tests/soap/wsdl_test.bas, describe.bas and calls.bas against the native
 * runs' stdout: the WSDL read, each operation described, and 200 generated
 * typed calls (tests/soap/calls.py gen 200 20261130) whose requests must be
 * the bytes the native library sent and whose answers print the same.
 */
class SoapWsdlTest {
    private static final String DIR = "tests/soap/wsdl/";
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

    private void refused(String what, Supplier<Object> f, String words) {
        checks++;
        try {
            f.get();
            bad++;
            out.add("MISMATCH " + what + ": nothing was raised");
        } catch (GbError e) {
            if (e.getMessage().equals("soap.service: " + words)) {
                out.add("ok   " + what);
            } else {
                bad++;
                out.add("MISMATCH " + what + ": got " + e.getMessage());
            }
        }
    }

    private static Path file(String name) {
        return Path.of(DIR + name);
    }

    @Test
    void wsdlTestMatchesTheNativeRun() throws Exception {
        Soap soap = new SoapReplay(Set.of()).soap();
        String base = SoapReplay.BASE;
        out.add("-- an enumeration's values, which zeep does not read");
        String d = soap.describe(soap.service(file("dotnet.wsdl"), GbValues.record("port", "BasicHttpBinding_ICustomerService")));
        check("a named simple type's values", d.contains("}status : string (Active|Suspended|Closed) [0..1]"), true);
        d = soap.describe(soap.service(file("java.wsdl"), Missing.UNKNOWN));
        check("an anonymous attribute type's values", d.contains("@{}status : string (ok|held) required"), true);
        check("a list type", d.contains("{}codes : list of string [0..1]"), true);

        out.add("-- choosing a port");
        Soap.Service s = soap.service(file("dotnet.wsdl"), GbValues.record("version", "1.2"));
        check("by version", List.of(s.port(), s.version(), s.endpoint()),
                List.of("WSHttpBinding_ICustomerService", "1.2", "http://vendor.example/CustomerService.svc/ws"));
        s = soap.service(file("dotnet.wsdl"), GbValues.record("port", "BasicHttpBinding_ICustomerService"));
        check("by name", List.of(s.port(), s.version(), s.client().get("version")),
                List.of("BasicHttpBinding_ICustomerService", "1.1", "1.1"));
        s = soap.service(file("java.wsdl"), GbValues.record("endpoint", "http://127.0.0.1:9/elsewhere"));
        check("one port taken without asking; the endpoint given instead of its address",
                List.of(s.port(), s.endpoint(), s.client().get("endpoint")),
                List.of("PaymentsPort", "http://127.0.0.1:9/elsewhere", "http://127.0.0.1:9/elsewhere"));
        Map<?, ?> op0 = (Map<?, ?>) s.operations().get(0);
        check("the operations, by name and action", List.of(op0.get("name"), op0.get("action")), List.of("submitPayment", ""));

        out.add("-- where its imports are");
        String text = Files.readString(SoapReplay.ROOT.resolve(DIR + "relative.wsdl"), StandardCharsets.UTF_8);
        s = soap.service(text, GbValues.record("base", DIR + "relative.wsdl"));
        check("text with a base reads its relative import", soap.describe(s).contains("{urn:r}z : decimal [1..1]"), true);
        s = soap.service(base + "/files/dotnet.wsdl", GbValues.record("port", "BasicHttpBinding_ICustomerService"));
        check("a URL's relative imports are fetched beside it", s.operations().size(), 2);

        out.add("-- refused");
        refused("two ports and no choice", () -> soap.service(file("dotnet.wsdl"), Missing.UNKNOWN),
                "the WSDL has 2 SOAP ports, so say which with the option port or version: BasicHttpBinding_ICustomerService "
                        + "(SOAP 1.1), WSHttpBinding_ICustomerService (SOAP 1.2)");
        refused("a port that is not there", () -> soap.service(file("dotnet.wsdl"), GbValues.record("port", "Nope")),
                "no port matches; the SOAP ports are BasicHttpBinding_ICustomerService (SOAP 1.1), WSHttpBinding_ICustomerService (SOAP 1.2)");
        refused("text with a relative import and no base", () -> soap.service(text, Missing.UNKNOWN),
                "the WSDL text imports 'relative_types.xsd', which is relative to nothing; give the option base (the WSDL's own URL or file)");
        refused("rpc style", () -> soap.service(file("rpc.wsdl"), Missing.UNKNOWN),
                "operation op is rpc style, which is not read (document/literal is)");
        refused("SOAP encoding", () -> soap.service(file("encoded.wsdl"), Missing.UNKNOWN),
                "operation op is SOAP-encoded (use=\"encoded\"), which is not read (literal is)");
        refused("a type not defined", () -> soap.service(file("missing.wsdl"), Missing.UNKNOWN),
                "the type {urn:r}Nowhere is not defined in the WSDL or the schemas it imports");
        refused("a construct not read, with where", () -> soap.service(file("construct.wsdl"), Missing.UNKNOWN),
                "xs:assert in the type {urn:r}Odd is not read (tests/soap/wsdl/construct.wsdl)");
        refused("a prefix not declared", () -> soap.service(file("prefix.wsdl"), Missing.UNKNOWN),
                "the prefix 'zz' in 'zz:Thing' (tests/soap/wsdl/prefix.wsdl) is not declared");
        refused("WSDL 2.0", () -> soap.service(file("wsdl20.wsdl"), Missing.UNKNOWN),
                "tests/soap/wsdl/wsdl20.wsdl is WSDL 2.0, which is not read (WSDL 1.1 is what services publish)");
        refused("a file that is not there", () -> soap.service(file("nowhere.wsdl"), Missing.UNKNOWN),
                "there is no file tests/soap/wsdl/nowhere.wsdl");
        refused("not a URL, a file or WSDL text", () -> soap.service("vendor.example/x.wsdl", Missing.UNKNOWN),
                "'vendor.example/x.wsdl' is not a URL (http:// or https://), a {file}, or WSDL text");
        refused("an unknown option", () -> soap.service(file("java.wsdl"), GbValues.record("prot", "x")),
                "unknown option 'prot' (the options are: port, version, endpoint, base, headers, header, timeout, security)");
        refused("a URL that answers 404", () -> soap.service(base + "/files/nowhere.wsdl", Missing.UNKNOWN),
                "HTTP 404 fetching " + base + "/files/nowhere.wsdl");

        out.add("");
        out.add("checks: " + checks);
        out.add("mismatches: " + bad);
        assertEquals(SoapReplay.fixture("wsdl_test.out"), String.join("\n", out) + "\n");
    }

    @ParameterizedTest
    @CsvSource({
        "0, http://127.0.0.1:18080/soap11?wsdl, -",
        "1, http://127.0.0.1:18080/soap12?wsdl, -",
        "2, tests/soap/wsdl/dotnet.wsdl, BasicHttpBinding_ICustomerService",
        "3, tests/soap/wsdl/dotnet.wsdl, WSHttpBinding_ICustomerService",
        "4, http://127.0.0.1:18080/files/dotnet.wsdl, BasicHttpBinding_ICustomerService",
        "5, tests/soap/wsdl/java.wsdl, -"})
    void describeMatchesTheNativeRun(int i, String wsdl, String port) throws Exception {
        Soap soap = new SoapReplay(Set.of()).soap();
        Map<String, Object> o = GbValues.record("endpoint", "http://127.0.0.1:1/unused");
        if (!port.equals("-")) {
            o.put("port", port);
        }
        Object w = wsdl.startsWith("http") ? wsdl : Path.of(wsdl);
        assertEquals(SoapReplay.fixture("describe_" + i + ".out"), soap.describe(soap.service(w, o)) + "\n");
    }

    @Test
    @SuppressWarnings("unchecked")
    void twoHundredTypedCallsSendAndReadAsTheNativeLibrary() throws Exception {
        Soap soap = new SoapReplay(Set.of()).soap();
        List<Object> cases = (List<Object>) GbCodec.decodeJson(SoapReplay.fixture("cases.json")).value();
        Map<String, Soap.Service> svcs = Map.of(
                "1.1", soap.service(SoapReplay.BASE + "/soap11?wsdl", Missing.UNKNOWN),
                "1.2", soap.service(SoapReplay.BASE + "/soap12?wsdl", Missing.UNKNOWN));
        StringBuilder got = new StringBuilder();
        int i = 0;
        for (Object c0 : cases) {
            Map<String, Object> c = (Map<String, Object>) c0;
            String op = (String) c.get("op");
            Map<String, Object> r = (Map<String, Object>) svcs.get((String) c.get("version"))
                    .call(op, GbValues.record("o", valueOf(c.get("o"))));
            got.append("ANSWER ").append(i).append(' ').append(canon(r.get(op + "Result"))).append('\n');
            i++;
        }
        assertEquals(SoapReplay.fixture("calls.out"), got.toString());
    }

    @SuppressWarnings("unchecked")
    private static Object valueOf(Object v) {
        if (v instanceof Map<?, ?> m && m.size() == 1) {
            String k = (String) m.keySet().iterator().next();
            Object x = m.get(k);
            switch (k) {
                case "int", "dec" -> {
                    return GbValues.number((String) x);
                }
                case "dbl" -> {
                    return GbNumber.inexact(GbValues.number((String) x).doubleValue());
                }
                case "dt" -> {
                    return GbDateTime.utc(Instant.parse((String) x));
                }
                case "date" -> {
                    return GbDateTime.date(LocalDate.parse((String) x), GbDateTime.Precision.DAY);
                }
                case "time" -> {
                    return GbDateTime.time(LocalTime.parse((String) x), GbDateTime.Precision.SECOND);
                }
                case "dur" -> {
                    long n = Long.parseLong((String) x);
                    return new GbDuration(0, 0, 0, (int) (n / 86400), (int) (n % 86400 / 3600), (int) (n % 3600 / 60),
                            (int) (n % 60));
                }
                case "bool", "text" -> {
                    return x;
                }
                case "hex" -> {
                    return HexFormat.of().parseHex((String) x);
                }
                default -> { }
            }
        }
        if (v instanceof Map<?, ?> m) {
            Map<String, Object> o = new java.util.LinkedHashMap<>();
            for (Map.Entry<?, ?> e : m.entrySet()) {
                o.put((String) e.getKey(), valueOf(e.getValue()));
            }
            return o;
        }
        if (v instanceof List<?> l) {
            List<Object> o = new ArrayList<>();
            for (Object x : l) {
                o.add(valueOf(x));
            }
            return o;
        }
        throw new AssertionError("calls.bas: an untagged value " + v);
    }

    private static String two(int n) {
        return n < 10 ? "0" + n : Integer.toString(n);
    }

    private static String canon(Object v) {
        if (v == null || v == Missing.UNKNOWN) {
            return "null";
        }
        if (v instanceof Boolean b) {
            return "bool:" + b;
        }
        if (v instanceof GbNumber n) {
            return "num:" + n;
        }
        if (v instanceof GbDateTime d) {
            var t = d.value();
            if (d.timeOnly()) {
                return "time:" + two(t.getHour()) + ":" + two(t.getMinute()) + ":" + two(t.getSecond());
            }
            String day = String.format("%04d", t.getYear()) + "-" + two(t.getMonthValue()) + "-" + two(t.getDayOfMonth());
            if (d.precision() == GbDateTime.Precision.DAY) {
                return "date:" + day;
            }
            return "dt:" + day + "T" + two(t.getHour()) + ":" + two(t.getMinute()) + ":" + two(t.getSecond()) + "Z";
        }
        if (v instanceof GbDuration d) {
            return "dur:" + d.totalSeconds();
        }
        if (v instanceof Map<?, ?> m) {
            List<String> parts = new ArrayList<>();
            for (Map.Entry<?, ?> e : m.entrySet()) {
                parts.add(e.getKey() + ":" + canon(e.getValue()));
            }
            return "{" + String.join(",", parts) + "}";
        }
        if (v instanceof List<?> l) {
            List<String> parts = new ArrayList<>();
            for (Object x : l) {
                parts.add(canon(x));
            }
            return "[" + String.join(",", parts) + "]";
        }
        byte[] b = v instanceof byte[] bytes ? bytes : ((String) v).getBytes(StandardCharsets.UTF_8);
        return "s:" + HexFormat.of().formatHex(b);
    }
}
