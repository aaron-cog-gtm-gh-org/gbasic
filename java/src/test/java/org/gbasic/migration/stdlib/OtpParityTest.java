package org.gbasic.migration.stdlib;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbCrypto;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class OtpParityTest {
    @Test
    void defaultOtpOptions() {
        assertEquals(Map.of("digits", 6, "period", 30, "algorithm", "sha1", "skew", 1, "t0", 0), Otp.defaults());
    }

    private static final String KEY = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ";

    @Test
    void oV01HotpVectorsAndValidation() {
        // tests/otp_test.bas:30–36; RFC 4226 Appendix D.
        String[] codes = {"755224", "287082", "359152", "969429", "338314",
                "254676", "287922", "162583", "399871", "520489"};
        for (int counter = 0; counter < codes.length; counter++) {
            assertEquals(codes[counter], Otp.hotp(KEY, counter));
        }
        assertEquals("755224", Otp.hotp("gezd gnbv gy3t qojq gezd gnbv gy3t qojq", 0, false));
        assertEquals("otp: the secret is not valid base32",
                assertThrows(IllegalArgumentException.class, () -> Otp.hotp("not!base32", 0)).getMessage());
        for (double invalid : new double[]{-1, 1.5}) {
            assertEquals("otp: the counter must be a whole number, zero or above",
                    assertThrows(IllegalArgumentException.class, () -> Otp.hotp(KEY, invalid)).getMessage());
        }
        assertEquals(7, Otp.hotp(KEY, 0, Map.of("digits", 7)).length());
    }

    @Test
    void oV02TotpVectorsAndOptionRefusals() {
        // tests/otp_test.bas:40–56; RFC 6238 Appendix B, with per-algorithm seeds.
        long[] at = {59, 1111111109, 1111111111, 1234567890, 2000000000, 20000000000L};
        String[][] expected = {
            {"94287082","07081804","14050471","89005924","69279037","65353130"},
            {"46119246","68084774","67062674","91819424","90698825","77737706"},
            {"90693936","25091201","99943326","93441116","38618901","47863826"}
        };
        String[] algorithms = {"sha1", "sha256", "sha512"};
        int[] lengths = {20, 32, 64};
        String seed = "1234567890".repeat(7);
        for (int a = 0; a < algorithms.length; a++) {
            String key = GbCrypto.base32(seed.substring(0, lengths[a]).getBytes(StandardCharsets.US_ASCII));
            for (int i = 0; i < at.length; i++) {
                assertEquals(expected[a][i], Otp.totp(key, at[i], Map.of("digits", 8, "algorithm", algorithms[a])));
            }
        }
        assertEquals(666666666, Otp.counterAt(20000000000L));
        assertEquals(2, Otp.counterAt(51, Map.of("t0", 5, "period", 20)));
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> Otp.counterAt("bad time", Map.of("algorithm", "md5"))).getMessage().contains("algorithm"));
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> Otp.counterAt("bad time")).getMessage().contains("epoch seconds"));
        for (var bad : List.of(Map.of("digits", 9), Map.of("period", 0), Map.of("skew", 11), Map.of("digets", 8))) {
            assertThrows(IllegalArgumentException.class, () -> Otp.hotp(KEY, 0, bad));
        }
    }

    @Test
    void oV03ReplaySkewAndMalformedAreDistinct() {
        long at = 1111111109;
        assertEquals(new Otp.CheckResult(false, 0, "malformed"), Otp.check("bad!", "0818", 0, "bad time"));
        assertEquals(new Otp.CheckResult(false, 0, "malformed"), Otp.check(KEY, 81804, 0, at));
        assertEquals(new Otp.CheckResult(false, 0, "no_match"), Otp.check(KEY, "000000", 0, at));
        var accepted = Otp.check(KEY, "081- 804", 0, at);
        assertEquals(new Otp.CheckResult(true, 37037036, "ok"), accepted);
        assertEquals(new Otp.CheckResult(false, 37037036, "replayed"),
                Otp.check(KEY, "081804", accepted.counter(), at));
        assertTrue(Otp.check(KEY, Otp.totp(KEY, at + 30), accepted.counter(), at + 30).ok());
        assertTrue(Otp.check(KEY, Otp.totp(KEY, at - 30), 0, at).ok());
        assertFalse(Otp.check(KEY, Otp.totp(KEY, at - 60), 0, at).ok());
        assertFalse(Otp.check(KEY, Otp.totp(KEY, at - 30), 0, at, Map.of("skew", 0)).ok());
        assertThrows(IllegalArgumentException.class, () -> Otp.check(KEY, "081804", -1, at));
    }

    @Test
    void oV04EnrollmentAndRecoveryBounds() {
        assertTrue(Otp.secret().matches("[A-Z2-7]{32}"));
        assertEquals(16, GbCrypto.unbase32(Otp.secret(16)).length);
        assertEquals(64, GbCrypto.unbase32(Otp.secret(64)).length);
        assertThrows(IllegalArgumentException.class, () -> Otp.secret(15));
        assertThrows(IllegalArgumentException.class, () -> Otp.secret(65));
        assertThrows(IllegalArgumentException.class, () -> Otp.secret(20.5));
        List<String> codes = Otp.recoveryCodes();
        assertEquals(10, codes.size());
        assertTrue(codes.stream().allMatch(code -> code.matches("[a-f0-9]{10}")));
        assertEquals(1, Otp.recoveryCodes(1).size());
        assertEquals(50, Otp.recoveryCodes(50).size());
        assertThrows(IllegalArgumentException.class, () -> Otp.recoveryCodes(0));
        assertThrows(IllegalArgumentException.class, () -> Otp.recoveryCodes(51));
    }

    @Test
    void oV05EnrollmentUriAndValidationOrder() {
        assertEquals("otpauth://totp/Example%20Inc:a%2Bb?secret=ABC&issuer=Example%20Inc&algorithm=SHA1&digits=6&period=30",
                Otp.uri(Map.of("issuer", "Example Inc", "account", "a+b", "secret", "ABC")));
        assertEquals("otpauth://totp/%C3%A9:a?secret=ABC&issuer=%C3%A9&algorithm=SHA256&digits=8&period=60",
                Otp.uri(Map.of("issuer", "é", "account", "a", "secret", "ABC",
                        "algorithm", "sha256", "digits", 8, "period", 60)));
        assertEquals("otp: uri expects a record",
                assertThrows(IllegalArgumentException.class, () -> Otp.uri("wrong")).getMessage());
        assertEquals("otp: uri needs secret", assertThrows(IllegalArgumentException.class,
                () -> Otp.uri(Map.of("issuer", "a", "account", "b"))).getMessage());
        assertEquals("otp: uri's issuer must be a non-empty string", assertThrows(IllegalArgumentException.class,
                () -> Otp.uri(Map.of("issuer", "", "account", "b", "secret", KEY))).getMessage());
    }
}
