package org.gbasic.migration.runtime;

import java.math.BigInteger;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.SignatureException;
import java.security.interfaces.EdECPrivateKey;
import java.security.interfaces.EdECPublicKey;
import java.security.spec.EdECPoint;
import java.security.spec.EdECPrivateKeySpec;
import java.security.spec.EdECPublicKeySpec;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.NamedParameterSpec;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public final class GbCrypto {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final HexFormat HEX = HexFormat.of();
    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_";
    private static final String BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final String ENCRYPT_ERROR = "aes_gcm_encrypt failed -- check the key is 32 bytes and the nonce 12";
    private static final String DECRYPT_ERROR =
            "aes_gcm_decrypt: authentication failed -- wrong key, nonce or aad, or the data was tampered with";
    public record Ed25519KeyPair(byte[] publicKey, byte[] privateKey) {
        public Ed25519KeyPair {
            publicKey = publicKey.clone();
            privateKey = privateKey.clone();
        }

        @Override public byte[] publicKey() { return publicKey.clone(); }
        @Override public byte[] privateKey() { return privateKey.clone(); }
    }

    private GbCrypto() {}

    public static String hex(byte[] input) {
        return HEX.formatHex(input);
    }

    public static byte[] unhex(String input) {
        try {
            return HEX.parseHex(input);
        } catch (IllegalArgumentException badHex) {
            throw new IllegalArgumentException("hex_decode: not valid hexadecimal", badHex);
        }
    }

    public static String base64(byte[] input) {
        return Base64.getEncoder().encodeToString(input);
    }

    public static String base64Url(byte[] input) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(input);
    }

    public static byte[] unbase64(String input) {
        int pad = input.indexOf('=');
        String body = pad < 0 ? input : input.substring(0, pad);
        try {
            return Base64.getDecoder().decode(body.replace('-', '+').replace('_', '/'));
        } catch (IllegalArgumentException badEncoding) {
            throw new IllegalArgumentException("base64_decode: not valid base64", badEncoding);
        }
    }

    public static String base32(byte[] input) {
        StringBuilder result = new StringBuilder();
        int bits = 0;
        int buffer = 0;
        for (byte b : input) {
            buffer = (buffer << 8) | Byte.toUnsignedInt(b);
            bits += 8;
            while (bits >= 5) {
                bits -= 5;
                result.append(BASE32.charAt((buffer >>> bits) & 31));
            }
        }
        if (bits != 0) {
            result.append(BASE32.charAt((buffer << (5 - bits)) & 31));
        }
        while (result.length() % 8 != 0) {
            result.append('=');
        }
        return result.toString();
    }

    public static byte[] unbase32(String input) {
        byte[] result = new byte[(int) (input.length() * 5L / 8)];
        int count = 0;
        int bits = 0;
        int buffer = 0;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c == '=' || c == ' ' || c == '\t' || c == '\r' || c == '\n') {
                continue;
            }
            if (c >= 'a' && c <= 'z') {
                c -= 'a' - 'A';
            }
            int value = BASE32.indexOf(c);
            if (value < 0) {
                throw new IllegalArgumentException("base32_decode: not valid base32");
            }
            buffer = (buffer << 5) | value;
            bits += 5;
            if (bits >= 8) {
                bits -= 8;
                result[count++] = (byte) (buffer >>> bits);
            }
        }
        return Arrays.copyOf(result, count);
    }

    public static byte[] digest(String algorithm, byte[] input) {
        try {
            return MessageDigest.getInstance(algorithm).digest(input);
        } catch (GeneralSecurityException unavailable) {
            throw new IllegalStateException("Digest unavailable: " + algorithm, unavailable);
        }
    }

    public static byte[] hmac(String algorithm, byte[] key, byte[] input) {
        try {
            Mac mac = Mac.getInstance(algorithm);
            mac.init(new SecretKeySpec(key.length == 0 ? new byte[1] : key, algorithm));
            return mac.doFinal(input);
        } catch (GeneralSecurityException unavailable) {
            throw new IllegalStateException("HMAC unavailable: " + algorithm, unavailable);
        }
    }

    public static boolean byteEqual(byte[] left, byte[] right) {
        return left.length == right.length && MessageDigest.isEqual(left, right);
    }

    public static byte[] randomBytes(double length) {
        return randomBytes(length, "random_bytes");
    }

    public static String secureToken(double length) {
        byte[] random = randomBytes(length, "secure_token");
        StringBuilder token = new StringBuilder(random.length);
        for (byte b : random) {
            token.append(ALPHABET.charAt(b & 63));
        }
        return token.toString();
    }

    private static byte[] randomBytes(double length, String operation) {
        if (!Double.isFinite(length) || length != Math.floor(length)) {
            throw new IllegalArgumentException(operation + " length must be an integer");
        }
        if (length < 1 || length > 4096) {
            throw new IllegalArgumentException(operation + " length must be between 1 and 4096");
        }
        byte[] bytes = new byte[(int) length];
        RANDOM.nextBytes(bytes);
        return bytes;
    }

    public static byte[] aesGcmEncrypt(byte[] key, byte[] nonce, byte[] plaintext, byte[] aad) {
        return aesGcm(Cipher.ENCRYPT_MODE, key, nonce, plaintext, aad);
    }

    public static byte[] aesGcmDecrypt(byte[] key, byte[] nonce, byte[] body, byte[] aad) {
        return aesGcm(Cipher.DECRYPT_MODE, key, nonce, body, aad);
    }

    private static byte[] aesGcm(int mode, byte[] key, byte[] nonce, byte[] data, byte[] aad) {
        boolean encrypt = mode == Cipher.ENCRYPT_MODE;
        if ((key.length != 16 && key.length != 24 && key.length != 32) || nonce.length != 12
                || (!encrypt && data.length < 16)) {
            throw new IllegalArgumentException(encrypt ? ENCRYPT_ERROR : DECRYPT_ERROR);
        }
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(mode, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
            cipher.updateAAD(aad);
            return cipher.doFinal(data);
        } catch (AEADBadTagException rejected) {
            throw new IllegalArgumentException(DECRYPT_ERROR, rejected);
        } catch (GeneralSecurityException unavailable) {
            throw new IllegalStateException("AES-GCM unavailable", unavailable);
        }
    }

    public static Ed25519KeyPair ed25519KeyPair() {
        try {
            var pair = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
            EdECPoint point = ((EdECPublicKey) pair.getPublic()).getPoint();
            byte[] bigEndian = point.getY().toByteArray();
            byte[] raw = new byte[32];
            for (int i = 0; i < Math.min(32, bigEndian.length); i++) {
                raw[i] = bigEndian[bigEndian.length - 1 - i];
            }
            if (point.isXOdd()) {
                raw[31] |= (byte) 0x80;
            }
            return new Ed25519KeyPair(raw, ((EdECPrivateKey) pair.getPrivate()).getBytes().orElseThrow());
        } catch (GeneralSecurityException unavailable) {
            throw new IllegalStateException("Ed25519 unavailable", unavailable);
        }
    }

    public static byte[] ed25519Sign(byte[] privateKey, byte[] data) {
        if (privateKey.length != 32) {
            throw new IllegalArgumentException("ed25519_sign failed -- the private key must be 32 bytes");
        }
        try {
            var spec = new EdECPrivateKeySpec(NamedParameterSpec.ED25519, privateKey);
            Signature signer = Signature.getInstance("Ed25519");
            signer.initSign(KeyFactory.getInstance("Ed25519").generatePrivate(spec));
            signer.update(data);
            return signer.sign();
        } catch (GeneralSecurityException unavailable) {
            throw new IllegalStateException("Ed25519 signing unavailable", unavailable);
        }
    }

    public static boolean ed25519Verify(byte[] publicKey, byte[] data, byte[] signature) {
        if (publicKey.length != 32 || signature.length != 64) {
            return false;
        }
        byte[] bigEndian = new byte[32];
        for (int i = 0; i < bigEndian.length; i++) {
            bigEndian[i] = publicKey[31 - i];
        }
        boolean xOdd = (bigEndian[0] & 128) != 0;
        bigEndian[0] &= 127;
        var point = new EdECPoint(xOdd, new BigInteger(1, bigEndian));
        try {
            var spec = new EdECPublicKeySpec(NamedParameterSpec.ED25519, point);
            Signature verifier = Signature.getInstance("Ed25519");
            verifier.initVerify(KeyFactory.getInstance("Ed25519").generatePublic(spec));
            verifier.update(data);
            return verifier.verify(signature);
        } catch (InvalidKeySpecException | java.security.InvalidKeyException | SignatureException rejected) {
            return false;
        } catch (GeneralSecurityException unavailable) {
            throw new IllegalStateException("Ed25519 verification unavailable", unavailable);
        }
    }
}
