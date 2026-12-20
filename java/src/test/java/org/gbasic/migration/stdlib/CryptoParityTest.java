package org.gbasic.migration.stdlib;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbCrypto;
import org.gbasic.migration.runtime.GbPrint.Missing;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class CryptoParityTest {
    @Test
    void sha256OfEmptyInputUsesTheStandardDigest() {
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", Crypto.sha256Hex(new byte[0]));
    }

    @Test
    void cV01DigestsAndRandomEncodings() {
        assertEquals("b94d27b9934d3e08a52e52d7da7dabfac484efe37a5380ee9088f7ace2efcde9",
                Crypto.sha256Hex(utf8("hello world")));
        assertEquals("309ecc489c12d6eb4cc40f50c902f2b4d0ed77ee511a7c7a9bcd3ca86d4cd86f"
                        + "989dd35bc5ff499670da34255b45b0cfd830e81f605dcf7dc5542e93ae9cd76f",
                Crypto.sha512Hex(utf8("hello world")));
        assertTrue(Crypto.randomHex(8).matches("[0-9a-f]{16}"));
        assertTrue(Crypto.randomToken(8).matches("[A-Za-z0-9_-]{11}"));
    }

    @Test
    void cV02SignedCookieAndCsrfRefusals() {
        // examples/crypto_compose_test.bas:12–23 and its unchanged golden.
        byte[] secret = utf8("topsecret");
        String signed = Crypto.signCookie(utf8("user=42"), secret);
        assertEquals("dXNlcj00Mg.KtbohuFpwClaJuxGdFCX1tBPE7K3Vecnbb6YAruTJJE", signed);
        assertArrayEquals(utf8("user=42"), Crypto.verifyCookie(signed, secret).orElseThrow());
        assertTrue(Crypto.verifyCookie(signed, utf8("wrong")).isEmpty());
        assertTrue(Crypto.verifyCookie("missing-separator", secret).isEmpty());
        assertArrayEquals(new byte[0], Crypto.verifyCookie(Crypto.signCookie(new byte[0], secret), secret).orElseThrow());
        String csrf = Crypto.csrfToken(secret, utf8("sess-abc"));
        assertEquals("7LKjJ0QkNDcHb5YPQdx4vOAPwfFUyF8uhCGHWtEjKK4", csrf);
        assertTrue(Crypto.csrfCheck(csrf, secret, utf8("sess-abc")));
        assertFalse(Crypto.csrfCheck(csrf, secret, utf8("sess-xyz")));
    }

    @Test
    void cV03NoncePackedEncryptionAndRefusals() {
        byte[] key = new byte[32];
        byte[] content = GbCrypto.unhex("00ff01");
        byte[] blob = Crypto.encrypt(key, content).orElseThrow();
        assertEquals(31, blob.length);
        assertArrayEquals(content, Crypto.decrypt(key, blob).orElseThrow());
        byte[] wrong = new byte[32];
        wrong[0] = 1;
        assertTrue(Crypto.decrypt(wrong, blob).isEmpty());
        assertTrue(Crypto.decrypt(key, new byte[11]).isEmpty());
        assertTrue(Crypto.decrypt(key, new byte[12]).isEmpty());
        assertTrue(Crypto.encrypt(new byte[15], content).isEmpty());
        assertArrayEquals(new byte[0],
                Crypto.decrypt(key, Crypto.encrypt(key, new byte[0]).orElseThrow()).orElseThrow());
    }

    @Test
    void cV04JsonFlatParserBranches() {
        assertTrue(Crypto.jsonDecode(1).isEmpty());
        assertEquals(Map.of(), Crypto.jsonDecode(" \r{\t}\n").orElseThrow());
        var result = Crypto.jsonDecode("{\"s\":\"a\\n\\t\\r\\\"\\\\b\",\"n\":-1.5,\"t\":true,\"f\":false,\"u\":null}")
                .orElseThrow();
        assertEquals(List.of("s", "n", "t", "f", "u"), new ArrayList<>(result.keySet()));
        assertEquals("a\n\t\r\"\\b", result.get("s"));
        assertEquals("-1.5", result.get("n").toString());
        assertEquals(true, result.get("t"));
        assertEquals(false, result.get("f"));
        assertEquals(Missing.UNKNOWN, result.get("u"));
        assertEquals("2000", Crypto.jsonDecode("{\"n\":2e3}").orElseThrow().get("n").toString());
        for (String bad : List.of(" ", "[]", "{", "{a:1}", "{\"x", "{\"x\"", "{\"x\" 1}",
                "{\"x\":", "{\"x\":tru}", "{\"x\":fals}", "{\"x\":nul}", "{\"x\":-}", "{\"x\":01}",
                "{\"x\":1.}", "{\"x\":1e+}", "{\"x\":1e400}", "{\"x\":1", "{\"x\":1;}", "{\"x\":1,}",
                "{\"x\":\"abc\\")) {
            assertTrue(Crypto.jsonDecode(bad).isEmpty(), bad);
        }
    }

    @Test
    void cV05JwtKnownAnswerAndExpirationBranches() {
        // examples/crypto_compose_test.bas:42–56 and its unchanged golden.
        byte[] secret = utf8("topsecret");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("sub", "1234567890");
        body.put("name", "John Doe");
        body.put("admin", true);
        String jwt = Crypto.jwtEncode(body, secret).orElseThrow();
        assertEquals("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9."
                + "eyJzdWIiOiIxMjM0NTY3ODkwIiwibmFtZSI6IkpvaG4gRG9lIiwiYWRtaW4iOnRydWV9."
                + "WJv8NgRmcqKX5Ds8ROF7YLPFHJNxM3Gy8XJfW3C5quM", jwt);
        assertEquals(body, Crypto.jwtVerify(jwt, secret).orElseThrow());
        assertTrue(Crypto.jwtVerify(jwt, utf8("wrong")).isEmpty());
        assertTrue(Crypto.jwtVerify("a.b", secret).isEmpty());
        assertTrue(Crypto.jwtEncode("not a record", secret).isEmpty());
        assertTrue(Crypto.jwtEncode(Map.of("nested", Map.of()), secret).isEmpty());
        assertTrue(Crypto.jwtEncode(Map.of("x", Missing.UNKNOWN), secret).isEmpty());
        Clock clock = Clock.fixed(Instant.ofEpochSecond(1_000), ZoneOffset.UTC);
        for (int exp : List.of(999, 1_000, 1_001)) {
            String expiring = Crypto.jwtEncode(Map.of("exp", exp), secret).orElseThrow();
            assertEquals(exp >= 1_000, Crypto.jwtVerify(expiring, secret, clock).isPresent());
        }
    }

    private static byte[] utf8(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }
}
