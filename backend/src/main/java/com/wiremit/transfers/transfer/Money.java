package com.wiremit.transfers.transfer;

import java.math.BigDecimal;

/**
 * Converts between USD amounts (as used in the API) and integer cents
 * (as used in the database and fee calculation).
 */
public final class Money {

    private Money() {
    }

    /** USD 66.67 -> 6667. Throws ArithmeticException if the value has more than 2 decimals. */
    public static long toCents(BigDecimal usd) {
        return usd.movePointRight(2).longValueExact();
    }

    /** 6667 -> USD 66.67 (always with 2 decimal places, e.g. 200 -> 2.00). */
    public static BigDecimal toUsd(long cents) {
        return BigDecimal.valueOf(cents, 2);
    }
}