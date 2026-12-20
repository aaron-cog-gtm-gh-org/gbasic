package org.gbasic.migration.examples;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Crypto;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class CryptoJsonHostileTest {
    private CryptoJsonHostileTest() {}

    public static void main(String[] args) {
        run(Crypto::jsonDecode);
    }

    static void run(Function<String, Optional<Map<String, Object>>> decode) {
        var hostile = List.of(
                "{\"a\":inf}", "{\"a\":nan}", "{\"a\":-inf}", "{\"a\":Infinity}",
                "{\"a\":}", "{\"a\":]", "{\"a\":x}", "{\"a\":+1}", "{\"a\":-}",
                "{\"a\":.}", "{\"a\":1.}", "{\"a\":1e}", "{\"a\":1e+}", "{\"a\":1.2.3}",
                "{\"a\":01}", "{\"a\":--5}", "{\"a\":0x10}", "{\"a\":1_000}",
                "{\"a\":\"x}", "{\"a\"}", "{\"a\":1,}", "{", "}", "", "   ",
                "[1,2]", "null", "{\"a\":tru}", "{\"a\":fals}", "{\"a\":nul}",
                "{\"a\":nothing}", "{\"a\":unknown}");
        int escaped = 0;
        for (String input : hostile) {
            var result = decode.apply(input);
            if (result.isPresent()) {
                escaped++;
                GbPrint.print("ESCAPED: " + input + " -> " + GbPrint.format(result.get()));
            }
        }
        GbPrint.print("hostile inputs: " + hostile.size() + ", escaped: " + escaped);

        GbPrint.print("1e400:  " + decode.apply("{\"a\":1e400}").isEmpty());
        GbPrint.print("-1e400: " + decode.apply("{\"a\":-1e400}").isEmpty());

        var ok = decode.apply("{\"z\":0,\"n\":-1.5,\"e\":2e3,\"m\":-0.5E-2,\"b\":1234567890,"
                + "\"s\":\"t\",\"t\":true,\"f\":false,\"u\":null}").orElseGet(Map::of);
        GbPrint.print("zero:     " + GbPrint.format(ok.get("z")));
        GbPrint.print("negfrac:  " + GbPrint.format(ok.get("n")));
        GbPrint.print("exp:      " + GbPrint.format(ok.get("e")));
        GbPrint.print("signedexp:" + GbPrint.format(ok.get("m")));
        GbPrint.print("big:      " + GbPrint.format(ok.get("b")));
        GbPrint.print("string:   " + GbPrint.format(ok.get("s")));
        GbPrint.print("true:     " + GbPrint.format(ok.get("t")));
        GbPrint.print("false:    " + GbPrint.format(ok.get("f")));
        GbPrint.print("null:     " + (ok.get("u") == UNKNOWN));
    }
}
