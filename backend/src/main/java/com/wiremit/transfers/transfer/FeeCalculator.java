package com.wiremit.transfers.transfer;

/**
 * Calculates the transfer fee: 3% of the amount, rounded half-up to the
 * nearest cent, with a minimum of USD 2.00.
 *
 * All amounts are in cents (USD 10.00 = 1000) to avoid floating point errors.
 */
public final class FeeCalculator {

    private static final long FEE_PERCENT = 3;
    private static final long MINIMUM_FEE_CENTS = 200;

    // Adding half of the divisor (100 / 2) before integer division
    // makes it round half-up instead of truncating.
    private static final long HALF_UP_OFFSET = 50;

    private FeeCalculator() {
        // Utility class: not meant to be instantiated.
    }

    public static long calculateFeeCents(long amountCents) {
        if (amountCents <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }

        long percentageFee = (amountCents * FEE_PERCENT + HALF_UP_OFFSET) / 100;

        return Math.max(percentageFee, MINIMUM_FEE_CENTS);
    }
}