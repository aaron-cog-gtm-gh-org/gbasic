package org.gbasic.migration.runtime;

import java.util.HashMap;
import java.util.Map;

/** The gBASIC ISO catalog and the current run's registered units. */
public final class MoneyCurrencies {
    private static final Map<String, Money.Unit> ISO = isoUnits();
    private final Map<String, Money.Unit> registered = new HashMap<>();

    public Money.Unit unit(String code) {
        Money.Unit unit = registered.get(code);
        if (unit == null) {
            unit = ISO.get(code);
        }
        if (unit == null) {
            throw new IllegalArgumentException("unknown currency: " + code);
        }
        return unit;
    }

    public void register(String code, int minorDigits) {
        registered.put(code, new Money.Unit(code, minorDigits));
    }

    public int count() {
        return ISO.size() + registered.size();
    }

    private static Map<String, Money.Unit> isoUnits() {
        // src/currency_table.h: ISO alpha codes grouped by minor-unit exponent.
        String[] codesByExponent = {
            "BIF CLP DJF GNF ISK JPY KMF KRW PYG RWF UGX UYI VND VUV "
                + "XAF XAG XAU XBA XBB XBC XBD XDR XOF XPD XPF XPT XSU XTS XUA XXX",
            "",
            "AED AFN ALL AMD AOA ARS AUD AWG AZN BAM BBD BDT BMD BND "
                + "BOB BOV BRL BSD BTN BWP BYN BZD CAD CDF CHE CHF CHW CNY "
                + "COP COU CRC CUP CVE CZK DKK DOP DZD EGP ERN ETB EUR FJD "
                + "FKP GBP GEL GHS GIP GMD GTQ GYD HKD HNL HTG HUF IDR ILS "
                + "INR IRR JMD KES KGS KHR KPW KYD KZT LAK LBP LKR LRD LSL "
                + "MAD MDL MGA MKD MMK MNT MOP MRU MUR MVR MWK MXN MXV MYR "
                + "MZN NAD NGN NIO NOK NPR NZD PAB PEN PGK PHP PKR PLN QAR "
                + "RON RSD RUB SAR SBD SCR SDG SEK SGD SHP SLE SOS SRD SSP "
                + "STN SVC SYP SZL THB TJS TMT TOP TRY TTD TWD TZS UAH USD "
                + "USN UYU UZS VED VES WST XAD XCD XCG YER ZAR ZMW ZWG",
            "BHD IQD JOD KWD LYD OMR TND",
            "CLF UYW"
        };
        Map<String, Money.Unit> units = new HashMap<>();
        for (int exponent = 0; exponent < codesByExponent.length; exponent++) {
            String codes = codesByExponent[exponent];
            if (!codes.isEmpty()) {
                for (String code : codes.split(" ")) {
                    units.put(code, new Money.Unit(code, exponent));
                }
            }
        }
        return Map.copyOf(units);
    }
}
