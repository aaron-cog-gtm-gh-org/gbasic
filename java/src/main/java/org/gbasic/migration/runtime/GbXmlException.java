package org.gbasic.migration.runtime;

public final class GbXmlException extends RuntimeException {
    public static final int ERROR_CODE = 5001;
    public static final String DOMAIN = "xml";

    public GbXmlException(String message) {
        super(message);
    }

    public GbXmlException(String message, Throwable cause) {
        super(message, cause);
    }

    public int errorCode() {
        return ERROR_CODE;
    }

    public String domain() {
        return DOMAIN;
    }
}
