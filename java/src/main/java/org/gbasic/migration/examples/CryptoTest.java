package org.gbasic.migration.examples;

import java.nio.charset.StandardCharsets;
import java.util.function.Supplier;

import org.gbasic.migration.runtime.GbCrypto;
import org.gbasic.migration.runtime.GbPrint;

public final class CryptoTest {
    private CryptoTest() {}

    public static void main(String[] args) {
        byte[] message = utf8("hello world");
        GbPrint.print("b64 " + GbCrypto.base64(message));
        GbPrint.print("b64rt " + text(GbCrypto.unbase64(GbCrypto.base64(message))));
        GbPrint.print("hex " + GbCrypto.hex(message));
        GbPrint.print("hexrt " + text(GbCrypto.unhex(GbCrypto.hex(message))));

        byte[] raw = {(byte) 255, (byte) 254, (byte) 253, 0, 16};
        String url = GbCrypto.base64Url(raw);
        GbPrint.print("b64url " + url);
        GbPrint.print("b64url_rt " + GbCrypto.hex(GbCrypto.unbase64(url)));
        GbPrint.print("b64_cross " + GbCrypto.hex(GbCrypto.unbase64(url)));
        GbPrint.print("b64_empty [" + GbCrypto.base64(new byte[0]) + "]");
        GbPrint.print("hex_empty [" + GbCrypto.hex(new byte[0]) + "]");

        GbPrint.print("sha256 " + GbCrypto.hex(GbCrypto.digest("SHA-256", message)));
        GbPrint.print("sha512 " + GbCrypto.hex(GbCrypto.digest("SHA-512", message)));
        GbPrint.print("sha1 " + GbCrypto.hex(GbCrypto.digest("SHA-1", message)));
        GbPrint.print("md5 " + GbCrypto.hex(GbCrypto.digest("MD5", message)));
        GbPrint.print("sha256_empty " + GbCrypto.hex(GbCrypto.digest("SHA-256", new byte[0])));
        GbPrint.print("hmac256 " + GbCrypto.hex(GbCrypto.hmac("HmacSHA256", utf8("key"), message)));
        GbPrint.print("hmac512 " + GbCrypto.hex(GbCrypto.hmac("HmacSHA512", utf8("key"), message)));
        GbPrint.print("eq_same " + GbCrypto.byteEqual(utf8("secret"), utf8("secret")));
        GbPrint.print("eq_diff " + GbCrypto.byteEqual(utf8("secret"), utf8("secrduh")));
        GbPrint.print("eq_len " + GbCrypto.byteEqual(utf8("secret"), utf8("secret!")));
        GbPrint.print("eq_dig " + GbCrypto.byteEqual(GbCrypto.digest("SHA-256", message),
                GbCrypto.digest("SHA-256", utf8("hello world"))));
        GbPrint.print("rb16 " + GbCrypto.randomBytes(16).length);
        GbPrint.print("rb1 " + GbCrypto.randomBytes(1).length);

        printDecodeError("bad_b64", () -> GbCrypto.unbase64("@@@@"));
        printDecodeError("bad_hex_odd", () -> GbCrypto.unhex("abc"));
        printDecodeError("bad_hex_char", () -> GbCrypto.unhex("zz"));
        GbPrint.print("good_b64 " + text(GbCrypto.unbase64(GbCrypto.base64(utf8("hi")))));
        GbPrint.print("good_hex " + text(GbCrypto.unhex(GbCrypto.hex(utf8("hi")))));
    }

    private static byte[] utf8(String input) {
        return input.getBytes(StandardCharsets.UTF_8);
    }

    private static String text(byte[] input) {
        return new String(input, StandardCharsets.UTF_8);
    }

    private static void printDecodeError(String label, Supplier<byte[]> decode) {
        String message = "";
        try {
            decode.get();
        } catch (IllegalArgumentException refused) {
            message = refused.getMessage();
        }
        GbPrint.print(label + " " + message);
    }
}
