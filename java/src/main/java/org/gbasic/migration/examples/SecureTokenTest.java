package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbCrypto;
import org.gbasic.migration.runtime.GbPrint;

public final class SecureTokenTest {
    private static final String ALLOWED = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_";

    private SecureTokenTest() {}

    public static void main(String[] args) {
        GbPrint.print(validToken(GbCrypto.secureToken(32)));
        GbPrint.print(GbCrypto.secureToken(1).length());
        GbPrint.print(GbCrypto.secureToken(64).length());
    }

    static boolean validToken(String token) {
        boolean valid = token.length() == 32;
        for (int i = 0; i < token.length(); i++) {
            if (ALLOWED.indexOf(token.charAt(i)) < 0) {
                valid = false;
            }
        }
        return valid;
    }
}
