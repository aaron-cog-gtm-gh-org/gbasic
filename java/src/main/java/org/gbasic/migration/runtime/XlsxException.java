package org.gbasic.migration.runtime;

/**
 * Runtime error raised by XLSX workbook operations, preserving gBASIC's exact error messages.
 */
public class XlsxException extends RuntimeException {
    public XlsxException(String message) {
        super(message);
    }

    public XlsxException(String message, Throwable cause) {
        super(message, cause);
    }
}
