package com.wiremit.transfers.transfer;

public final class TransferRules {

    // Strings because bean validation annotations take them as text.
    public static final String MIN_AMOUNT_USD = "10.00";
    public static final String MAX_AMOUNT_USD = "1000.00";

    private TransferRules() {
    }
}