package org.gbasic.migration.examples;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import org.gbasic.migration.runtime.GbCodec;
import org.gbasic.migration.runtime.GbCrypto;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Crypto;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class CryptoComposeTest {
    private CryptoComposeTest() {}

    public static void main(String[] args) {
        run(Clock.systemUTC());
    }

    static void run(Clock clock) {
        byte[] secret = bytes("topsecret");
        GbPrint.print("sha256_hex " + Crypto.sha256Hex(bytes("hello world")));

        String cookie = Crypto.signCookie(bytes("user=42"), secret);
        GbPrint.print("cookie " + cookie);
        GbPrint.print("cookie_rt " + render(Crypto.verifyCookie(cookie, secret).map(CryptoComposeTest::text)));
        GbPrint.print("cookie_badsecret " + render(Crypto.verifyCookie(cookie, bytes("wrong")).map(CryptoComposeTest::text)));
        GbPrint.print("cookie_tamper " + render(Crypto.verifyCookie(cookie + "x", secret).map(CryptoComposeTest::text)));
        GbPrint.print("cookie_malformed " + render(Crypto.verifyCookie("nodot", secret).map(CryptoComposeTest::text)));

        byte[] session = bytes("sess-abc");
        String csrf = Crypto.csrfToken(secret, session);
        GbPrint.print("csrf " + csrf);
        GbPrint.print("csrf_ok " + Crypto.csrfCheck(csrf, secret, session));
        GbPrint.print("csrf_badsession " + Crypto.csrfCheck(csrf, secret, bytes("sess-xyz")));

        var claims = new LinkedHashMap<String, Object>();
        claims.put("sub", "1234567890");
        claims.put("name", "John Doe");
        claims.put("admin", true);
        var document = new LinkedHashMap<>(claims);
        document.put("age", 30);
        String json = GbCodec.jsonEncode(document);
        GbPrint.print("json " + json);
        var decoded = Crypto.jsonDecode(json).orElseGet(Map::of);
        GbPrint.print("json_rt " + fields(decoded) + " | " + field(decoded, "age"));
        GbPrint.print("json_bad " + render(Crypto.jsonDecode("{not json")));
        GbPrint.print("json_dialect " + render(Crypto.jsonDecode("{\"a\":nothing}")));
        GbPrint.print("json_inf " + render(Crypto.jsonDecode("{\"a\":inf}")));

        String token = render(Crypto.jwtEncode(claims, secret));
        GbPrint.print("jwt " + token);
        GbPrint.print("jwt_rt " + fields(Crypto.jwtVerify(token, secret, clock).orElseGet(Map::of)));
        GbPrint.print("jwt_badsecret " + render(Crypto.jwtVerify(token, bytes("nope"), clock)));
        GbPrint.print("jwt_malformed " + render(Crypto.jwtVerify("a.b", secret, clock)));
        GbPrint.print("jwt_nested " + render(Crypto.jwtEncode(Map.of("sub", "u1", "scope", Map.of("read", true)), secret)));
        GbPrint.print("jwt_unrepresentable " + render(Crypto.jwtEncode(Map.of("sub", "u1", "na", UNKNOWN), secret)));

        String live = expiryToken(4_000_000_000L, secret);
        GbPrint.print("jwt_exp_live " + field(Crypto.jwtVerify(live, secret, clock).orElseGet(Map::of), "sub"));
        String dead = expiryToken(1_000_000_000L, secret);
        GbPrint.print("jwt_exp_expired " + render(Crypto.jwtVerify(dead, secret, clock)));

        byte[] key = GbCrypto.unhex("000102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f");
        byte[] blob = Crypto.encrypt(key, bytes("the launch code is 0000")).orElseThrow();
        GbPrint.print("enc_len " + blob.length);
        GbPrint.print("dec " + render(Crypto.decrypt(key, blob).map(CryptoComposeTest::text)));
        byte[] wrong = GbCrypto.unhex("ffeeddccbbaa99887766554433221100ffeeddccbbaa99887766554433221100");
        GbPrint.print("dec_wrongkey " + render(Crypto.decrypt(wrong, blob).map(CryptoComposeTest::text)));
        GbPrint.print("dec_short " + render(Crypto.decrypt(key, bytes("tiny")).map(CryptoComposeTest::text)));
    }

    private static String expiryToken(long expiry, byte[] secret) {
        var payload = new LinkedHashMap<String, Object>();
        payload.put("sub", "u1");
        payload.put("exp", expiry);
        return render(Crypto.jwtEncode(payload, secret));
    }

    private static String fields(Map<String, Object> value) {
        return field(value, "sub") + " | " + field(value, "name") + " | " + field(value, "admin");
    }

    private static String field(Map<String, Object> value, String name) {
        return GbPrint.format(value.getOrDefault(name, UNKNOWN));
    }

    private static String render(Optional<?> value) {
        return value.map(GbPrint::format).orElseGet(() -> GbPrint.format(UNKNOWN));
    }

    private static byte[] bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    private static String text(byte[] value) {
        return new String(value, StandardCharsets.UTF_8);
    }
}
