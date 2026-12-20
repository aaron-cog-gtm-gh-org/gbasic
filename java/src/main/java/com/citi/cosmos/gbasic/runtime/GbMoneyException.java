package com.citi.cosmos.gbasic.runtime;

/**
 * Runtime exception matching gBASIC money domain errors (error code 1003, source "money").
 */
public class GbMoneyException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public GbMoneyException(String message) {
        super(message);
    }
}
