package org.gbasic.migration.examples;

import java.nio.charset.StandardCharsets;

import org.gbasic.migration.runtime.GbCrypto;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class CryptoFixtureParityTest {
    @Test
    void cfV01FoundationGolden() throws Exception {
        GoldenTestSupport.assertStdout("examples/crypto_test.bas", CryptoTest::main);
    }

    @Test
    void cfV02DecodingRefusesMalformedInputAndAcceptsValidBytes() {
        assertArrayEquals(new byte[]{(byte) 255, (byte) 254, (byte) 253, 0, 16}, GbCrypto.unbase64("__79ABA"));
        assertArrayEquals(new byte[0], GbCrypto.unbase64(""));
        assertArrayEquals(new byte[0], GbCrypto.unhex(""));
        assertEquals("base64_decode: not valid base64",
                assertThrows(IllegalArgumentException.class, () -> GbCrypto.unbase64("@@@@")).getMessage());
        for (String bad : new String[]{"abc", "zz"}) {
            assertEquals("hex_decode: not valid hexadecimal",
                    assertThrows(IllegalArgumentException.class, () -> GbCrypto.unhex(bad)).getMessage());
        }
        assertArrayEquals(utf8("hi"), GbCrypto.unbase64("aGk="));
        assertArrayEquals(utf8("hi"), GbCrypto.unhex("6869"));
    }

    @Test
    void cfV03ComparesBytesAndEnforcesRandomLength() {
        assertTrue(GbCrypto.byteEqual(utf8("secret"), utf8("secret")));
        assertFalse(GbCrypto.byteEqual(utf8("secret"), utf8("secrduh")));
        assertFalse(GbCrypto.byteEqual(utf8("secret"), utf8("secret!")));
        assertEquals(1, GbCrypto.randomBytes(1).length);
        assertEquals(16, GbCrypto.randomBytes(16).length);
        assertEquals(4096, GbCrypto.randomBytes(4096).length);
        assertThrows(IllegalArgumentException.class, () -> GbCrypto.randomBytes(0));
        assertThrows(IllegalArgumentException.class, () -> GbCrypto.randomBytes(4097));
    }

    @Test
    void ccV01CipherGolden() throws Exception {
        GoldenTestSupport.assertStdout("examples/crypto_cipher_test.bas", CryptoCipherTest::main);
    }

    @Test
    void ccV02AesRejectionsAndEmptyPlaintext() {
        byte[] key = GbCrypto.unhex("000102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f");
        byte[] nonce = GbCrypto.unhex("101112131415161718191a1b");
        byte[] data = utf8("attack at dawn");
        byte[] aad = utf8("hdr");
        byte[] blob = GbCrypto.aesGcmEncrypt(key, nonce, data, aad);
        byte[] tampered = blob.clone();
        tampered[0]++;
        String authError =
                "aes_gcm_decrypt: authentication failed -- wrong key, nonce or aad, or the data was tampered with";
        assertEquals(authError, assertThrows(IllegalArgumentException.class,
                () -> GbCrypto.aesGcmDecrypt(key, nonce, tampered, aad)).getMessage());
        assertEquals(authError, assertThrows(IllegalArgumentException.class,
                () -> GbCrypto.aesGcmDecrypt(key, nonce, blob, utf8("wrong"))).getMessage());
        String sizeError = "aes_gcm_encrypt failed -- check the key is 32 bytes and the nonce 12";
        assertEquals(sizeError, assertThrows(IllegalArgumentException.class,
                () -> GbCrypto.aesGcmEncrypt(utf8("short"), nonce, data, aad)).getMessage());
        assertEquals(sizeError, assertThrows(IllegalArgumentException.class,
                () -> GbCrypto.aesGcmEncrypt(key, utf8("bad"), data, aad)).getMessage());
        byte[] empty = new byte[0];
        byte[] tag = GbCrypto.aesGcmEncrypt(key, nonce, empty, empty);
        assertEquals(16, tag.length);
        assertArrayEquals(empty, GbCrypto.aesGcmDecrypt(key, nonce, tag, empty));
    }

    @Test
    void ccV03Ed25519UsesInteroperableRawKeysAndRefusesNonmatches() {
        // RFC 8032 §7.1 Test 1, using the same primitive as examples/crypto_cipher_test.bas:50–71.
        byte[] publicKey = GbCrypto.unhex("d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a");
        byte[] privateKey = GbCrypto.unhex("9d61b19deffd5a60ba844af492ec2cc44449c5697b326919703bac031cae7f60");
        byte[] signature = GbCrypto.unhex("e5564300c360ac729086e2cc806e828a84877f1eb8e5d974d873e06522490155"
                + "5fb8821590a33bacc61e39701cf9b46bd25bf5f0595bbe24655141438e7a100b");
        byte[] empty = new byte[0];
        assertArrayEquals(signature, GbCrypto.ed25519Sign(privateKey, empty));
        assertTrue(GbCrypto.ed25519Verify(publicKey, empty, signature));
        assertFalse(GbCrypto.ed25519Verify(publicKey, utf8("tampered"), signature));
        signature[0]++;
        assertFalse(GbCrypto.ed25519Verify(publicKey, empty, signature));
        assertFalse(GbCrypto.ed25519Verify(empty, empty, signature));
        assertEquals("ed25519_sign failed -- the private key must be 32 bytes",
                assertThrows(IllegalArgumentException.class,
                        () -> GbCrypto.ed25519Sign(utf8("short"), empty)).getMessage());
    }

    @Test
    void stV01SecureTokenGolden() throws Exception {
        GoldenTestSupport.assertStdout("examples/secure_token_test.bas", SecureTokenTest::main);
    }

    @Test
    void stV02AlphabetAndLengthPredicate() {
        assertTrue(SecureTokenTest.validToken("aZ0-_".repeat(6) + "aZ"));
        assertFalse(SecureTokenTest.validToken("a".repeat(31) + "+"));
        assertFalse(SecureTokenTest.validToken("a".repeat(31)));
    }

    @Test
    void stV03SecureTokenBounds() {
        assertEquals(1, GbCrypto.secureToken(1).length());
        assertEquals(64, GbCrypto.secureToken(64).length());
        assertEquals(4096, GbCrypto.secureToken(4096).length());
        assertThrows(IllegalArgumentException.class, () -> GbCrypto.secureToken(0));
        assertThrows(IllegalArgumentException.class, () -> GbCrypto.secureToken(4097));
        assertThrows(IllegalArgumentException.class, () -> GbCrypto.secureToken(1.5));
    }

    private static byte[] utf8(String input) {
        return input.getBytes(StandardCharsets.UTF_8);
    }
}
