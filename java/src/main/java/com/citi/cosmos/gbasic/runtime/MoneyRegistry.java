package com.citi.cosmos.gbasic.runtime;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * ISO 4217 currency registry matching gBASIC src/currency_table.h (178 built-in currencies)
 * plus runtime registration via {@code money.register(code, exponent)}.
 */
public final class MoneyRegistry {
    private static final Map<String, CurrencySpec> BUILTIN;

    static {
        Map<String, CurrencySpec> m = new LinkedHashMap<>(256);
        m.put("AED", new CurrencySpec("AED", 2));
        m.put("AFN", new CurrencySpec("AFN", 2));
        m.put("ALL", new CurrencySpec("ALL", 2));
        m.put("AMD", new CurrencySpec("AMD", 2));
        m.put("AOA", new CurrencySpec("AOA", 2));
        m.put("ARS", new CurrencySpec("ARS", 2));
        m.put("AUD", new CurrencySpec("AUD", 2));
        m.put("AWG", new CurrencySpec("AWG", 2));
        m.put("AZN", new CurrencySpec("AZN", 2));
        m.put("BAM", new CurrencySpec("BAM", 2));
        m.put("BBD", new CurrencySpec("BBD", 2));
        m.put("BDT", new CurrencySpec("BDT", 2));
        m.put("BHD", new CurrencySpec("BHD", 3));
        m.put("BIF", new CurrencySpec("BIF", 0));
        m.put("BMD", new CurrencySpec("BMD", 2));
        m.put("BND", new CurrencySpec("BND", 2));
        m.put("BOB", new CurrencySpec("BOB", 2));
        m.put("BOV", new CurrencySpec("BOV", 2));
        m.put("BRL", new CurrencySpec("BRL", 2));
        m.put("BSD", new CurrencySpec("BSD", 2));
        m.put("BTN", new CurrencySpec("BTN", 2));
        m.put("BWP", new CurrencySpec("BWP", 2));
        m.put("BYN", new CurrencySpec("BYN", 2));
        m.put("BZD", new CurrencySpec("BZD", 2));
        m.put("CAD", new CurrencySpec("CAD", 2));
        m.put("CDF", new CurrencySpec("CDF", 2));
        m.put("CHE", new CurrencySpec("CHE", 2));
        m.put("CHF", new CurrencySpec("CHF", 2));
        m.put("CHW", new CurrencySpec("CHW", 2));
        m.put("CLF", new CurrencySpec("CLF", 4));
        m.put("CLP", new CurrencySpec("CLP", 0));
        m.put("CNY", new CurrencySpec("CNY", 2));
        m.put("COP", new CurrencySpec("COP", 2));
        m.put("COU", new CurrencySpec("COU", 2));
        m.put("CRC", new CurrencySpec("CRC", 2));
        m.put("CUP", new CurrencySpec("CUP", 2));
        m.put("CVE", new CurrencySpec("CVE", 2));
        m.put("CZK", new CurrencySpec("CZK", 2));
        m.put("DJF", new CurrencySpec("DJF", 0));
        m.put("DKK", new CurrencySpec("DKK", 2));
        m.put("DOP", new CurrencySpec("DOP", 2));
        m.put("DZD", new CurrencySpec("DZD", 2));
        m.put("EGP", new CurrencySpec("EGP", 2));
        m.put("ERN", new CurrencySpec("ERN", 2));
        m.put("ETB", new CurrencySpec("ETB", 2));
        m.put("EUR", new CurrencySpec("EUR", 2));
        m.put("FJD", new CurrencySpec("FJD", 2));
        m.put("FKP", new CurrencySpec("FKP", 2));
        m.put("GBP", new CurrencySpec("GBP", 2));
        m.put("GEL", new CurrencySpec("GEL", 2));
        m.put("GHS", new CurrencySpec("GHS", 2));
        m.put("GIP", new CurrencySpec("GIP", 2));
        m.put("GMD", new CurrencySpec("GMD", 2));
        m.put("GNF", new CurrencySpec("GNF", 0));
        m.put("GTQ", new CurrencySpec("GTQ", 2));
        m.put("GYD", new CurrencySpec("GYD", 2));
        m.put("HKD", new CurrencySpec("HKD", 2));
        m.put("HNL", new CurrencySpec("HNL", 2));
        m.put("HTG", new CurrencySpec("HTG", 2));
        m.put("HUF", new CurrencySpec("HUF", 2));
        m.put("IDR", new CurrencySpec("IDR", 2));
        m.put("ILS", new CurrencySpec("ILS", 2));
        m.put("INR", new CurrencySpec("INR", 2));
        m.put("IQD", new CurrencySpec("IQD", 3));
        m.put("IRR", new CurrencySpec("IRR", 2));
        m.put("ISK", new CurrencySpec("ISK", 0));
        m.put("JMD", new CurrencySpec("JMD", 2));
        m.put("JOD", new CurrencySpec("JOD", 3));
        m.put("JPY", new CurrencySpec("JPY", 0));
        m.put("KES", new CurrencySpec("KES", 2));
        m.put("KGS", new CurrencySpec("KGS", 2));
        m.put("KHR", new CurrencySpec("KHR", 2));
        m.put("KMF", new CurrencySpec("KMF", 0));
        m.put("KPW", new CurrencySpec("KPW", 2));
        m.put("KRW", new CurrencySpec("KRW", 0));
        m.put("KWD", new CurrencySpec("KWD", 3));
        m.put("KYD", new CurrencySpec("KYD", 2));
        m.put("KZT", new CurrencySpec("KZT", 2));
        m.put("LAK", new CurrencySpec("LAK", 2));
        m.put("LBP", new CurrencySpec("LBP", 2));
        m.put("LKR", new CurrencySpec("LKR", 2));
        m.put("LRD", new CurrencySpec("LRD", 2));
        m.put("LSL", new CurrencySpec("LSL", 2));
        m.put("LYD", new CurrencySpec("LYD", 3));
        m.put("MAD", new CurrencySpec("MAD", 2));
        m.put("MDL", new CurrencySpec("MDL", 2));
        m.put("MGA", new CurrencySpec("MGA", 2));
        m.put("MKD", new CurrencySpec("MKD", 2));
        m.put("MMK", new CurrencySpec("MMK", 2));
        m.put("MNT", new CurrencySpec("MNT", 2));
        m.put("MOP", new CurrencySpec("MOP", 2));
        m.put("MRU", new CurrencySpec("MRU", 2));
        m.put("MUR", new CurrencySpec("MUR", 2));
        m.put("MVR", new CurrencySpec("MVR", 2));
        m.put("MWK", new CurrencySpec("MWK", 2));
        m.put("MXN", new CurrencySpec("MXN", 2));
        m.put("MXV", new CurrencySpec("MXV", 2));
        m.put("MYR", new CurrencySpec("MYR", 2));
        m.put("MZN", new CurrencySpec("MZN", 2));
        m.put("NAD", new CurrencySpec("NAD", 2));
        m.put("NGN", new CurrencySpec("NGN", 2));
        m.put("NIO", new CurrencySpec("NIO", 2));
        m.put("NOK", new CurrencySpec("NOK", 2));
        m.put("NPR", new CurrencySpec("NPR", 2));
        m.put("NZD", new CurrencySpec("NZD", 2));
        m.put("OMR", new CurrencySpec("OMR", 3));
        m.put("PAB", new CurrencySpec("PAB", 2));
        m.put("PEN", new CurrencySpec("PEN", 2));
        m.put("PGK", new CurrencySpec("PGK", 2));
        m.put("PHP", new CurrencySpec("PHP", 2));
        m.put("PKR", new CurrencySpec("PKR", 2));
        m.put("PLN", new CurrencySpec("PLN", 2));
        m.put("PYG", new CurrencySpec("PYG", 0));
        m.put("QAR", new CurrencySpec("QAR", 2));
        m.put("RON", new CurrencySpec("RON", 2));
        m.put("RSD", new CurrencySpec("RSD", 2));
        m.put("RUB", new CurrencySpec("RUB", 2));
        m.put("RWF", new CurrencySpec("RWF", 0));
        m.put("SAR", new CurrencySpec("SAR", 2));
        m.put("SBD", new CurrencySpec("SBD", 2));
        m.put("SCR", new CurrencySpec("SCR", 2));
        m.put("SDG", new CurrencySpec("SDG", 2));
        m.put("SEK", new CurrencySpec("SEK", 2));
        m.put("SGD", new CurrencySpec("SGD", 2));
        m.put("SHP", new CurrencySpec("SHP", 2));
        m.put("SLE", new CurrencySpec("SLE", 2));
        m.put("SOS", new CurrencySpec("SOS", 2));
        m.put("SRD", new CurrencySpec("SRD", 2));
        m.put("SSP", new CurrencySpec("SSP", 2));
        m.put("STN", new CurrencySpec("STN", 2));
        m.put("SVC", new CurrencySpec("SVC", 2));
        m.put("SYP", new CurrencySpec("SYP", 2));
        m.put("SZL", new CurrencySpec("SZL", 2));
        m.put("THB", new CurrencySpec("THB", 2));
        m.put("TJS", new CurrencySpec("TJS", 2));
        m.put("TMT", new CurrencySpec("TMT", 2));
        m.put("TND", new CurrencySpec("TND", 3));
        m.put("TOP", new CurrencySpec("TOP", 2));
        m.put("TRY", new CurrencySpec("TRY", 2));
        m.put("TTD", new CurrencySpec("TTD", 2));
        m.put("TWD", new CurrencySpec("TWD", 2));
        m.put("TZS", new CurrencySpec("TZS", 2));
        m.put("UAH", new CurrencySpec("UAH", 2));
        m.put("UGX", new CurrencySpec("UGX", 0));
        m.put("USD", new CurrencySpec("USD", 2));
        m.put("USN", new CurrencySpec("USN", 2));
        m.put("UYI", new CurrencySpec("UYI", 0));
        m.put("UYU", new CurrencySpec("UYU", 2));
        m.put("UYW", new CurrencySpec("UYW", 4));
        m.put("UZS", new CurrencySpec("UZS", 2));
        m.put("VED", new CurrencySpec("VED", 2));
        m.put("VES", new CurrencySpec("VES", 2));
        m.put("VND", new CurrencySpec("VND", 0));
        m.put("VUV", new CurrencySpec("VUV", 0));
        m.put("WST", new CurrencySpec("WST", 2));
        m.put("XAD", new CurrencySpec("XAD", 2));
        m.put("XAF", new CurrencySpec("XAF", 0));
        m.put("XAG", new CurrencySpec("XAG", 0));
        m.put("XAU", new CurrencySpec("XAU", 0));
        m.put("XBA", new CurrencySpec("XBA", 0));
        m.put("XBB", new CurrencySpec("XBB", 0));
        m.put("XBC", new CurrencySpec("XBC", 0));
        m.put("XBD", new CurrencySpec("XBD", 0));
        m.put("XCD", new CurrencySpec("XCD", 2));
        m.put("XCG", new CurrencySpec("XCG", 2));
        m.put("XDR", new CurrencySpec("XDR", 0));
        m.put("XOF", new CurrencySpec("XOF", 0));
        m.put("XPD", new CurrencySpec("XPD", 0));
        m.put("XPF", new CurrencySpec("XPF", 0));
        m.put("XPT", new CurrencySpec("XPT", 0));
        m.put("XSU", new CurrencySpec("XSU", 0));
        m.put("XTS", new CurrencySpec("XTS", 0));
        m.put("XUA", new CurrencySpec("XUA", 0));
        m.put("XXX", new CurrencySpec("XXX", 0));
        m.put("YER", new CurrencySpec("YER", 2));
        m.put("ZAR", new CurrencySpec("ZAR", 2));
        m.put("ZMW", new CurrencySpec("ZMW", 2));
        m.put("ZWG", new CurrencySpec("ZWG", 2));
        BUILTIN = Collections.unmodifiableMap(m);
    }

    private final Map<String, CurrencySpec> currencies;

    public MoneyRegistry() {
        this.currencies = new LinkedHashMap<>(BUILTIN);
    }

    public CurrencySpec get(String code) {
        return require(code, "unknown currency: " + code);
    }

    public CurrencySpec require(String code, String missingMessage) {
        if (code == null) {
            throw new GbMoneyException(missingMessage);
        }
        CurrencySpec spec = currencies.get(code);
        if (spec == null) {
            throw new GbMoneyException(missingMessage);
        }
        return spec;
    }

    public CurrencySpec register(String code, int minorExponent) {
        CurrencySpec spec = new CurrencySpec(code, minorExponent);
        currencies.put(code, spec);
        return spec;
    }

    public Set<String> currencies() {
        return Collections.unmodifiableSet(currencies.keySet());
    }
}
