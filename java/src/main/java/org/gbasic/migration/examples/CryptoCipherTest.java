package org.gbasic.migration.examples;

import java.nio.charset.StandardCharsets;
import java.util.function.Supplier;

import org.gbasic.migration.runtime.GbCrypto;
import org.gbasic.migration.runtime.GbPrint;

public final class CryptoCipherTest {
    private CryptoCipherTest() {}

    public static void main(String[] args) {
        byte[] key = GbCrypto.unhex("000102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f");
        byte[] nonce = GbCrypto.unhex("101112131415161718191a1b");
        byte[] plaintext = utf8("attack at dawn");
        byte[] aad = utf8("hdr");
        byte[] blob = GbCrypto.aesGcmEncrypt(key, nonce, plaintext, aad);
        GbPrint.print("aes_ct " + GbCrypto.hex(blob));
        GbPrint.print("aes_rt " + text(GbCrypto.aesGcmDecrypt(key, nonce, blob, aad)));

        byte[] tampered = blob.clone();
        tampered[0]++;
        printError("aes_tamper", () -> GbCrypto.aesGcmDecrypt(key, nonce, tampered, aad));
        printError("aes_badaad", () -> GbCrypto.aesGcmDecrypt(key, nonce, blob, utf8("wrong")));
        printError("aes_badkey", () -> GbCrypto.aesGcmEncrypt(utf8("short"), nonce, plaintext, aad));
        printError("aes_badnonce", () -> GbCrypto.aesGcmEncrypt(key, utf8("bad"), plaintext, aad));

        byte[] empty = new byte[0];
        byte[] tag = GbCrypto.aesGcmEncrypt(key, nonce, empty, empty);
        GbPrint.print("aes_empty_len " + tag.length + " rt [" + text(GbCrypto.aesGcmDecrypt(key, nonce, tag, empty)) + "]");
        byte[] shortKey = GbCrypto.unhex("000102030405060708090a0b0c0d0e0f");
        byte[] shortKeyBlob = GbCrypto.aesGcmEncrypt(shortKey, nonce, plaintext, aad);
        GbPrint.print("aes128_rt " + text(GbCrypto.aesGcmDecrypt(shortKey, nonce, shortKeyBlob, aad)));

        GbCrypto.Ed25519KeyPair pair = GbCrypto.ed25519KeyPair();
        byte[] publicKey = pair.publicKey();
        byte[] privateKey = pair.privateKey();
        GbPrint.print("ed_keylen " + publicKey.length + " " + privateKey.length);
        byte[] message = utf8("sign me");
        byte[] signature = GbCrypto.ed25519Sign(privateKey, message);
        GbPrint.print("ed_siglen " + signature.length);
        GbPrint.print("ed_ok " + GbCrypto.ed25519Verify(publicKey, message, signature));
        GbPrint.print("ed_badmsg " + GbCrypto.ed25519Verify(publicKey, utf8("tampered"), signature));
        byte[] badSignature = signature.clone();
        badSignature[0]++;
        GbPrint.print("ed_badsig " + GbCrypto.ed25519Verify(publicKey, message, badSignature));
        printError("ed_badkey", () -> GbCrypto.ed25519Sign(utf8("short"), message));
    }

    private static byte[] utf8(String input) {
        return input.getBytes(StandardCharsets.UTF_8);
    }

    private static String text(byte[] input) {
        return new String(input, StandardCharsets.UTF_8);
    }

    private static void printError(String label, Supplier<byte[]> operation) {
        String message = "";
        try {
            operation.get();
        } catch (IllegalArgumentException refused) {
            message = refused.getMessage();
        }
        GbPrint.print(label + " " + message);
    }
}
