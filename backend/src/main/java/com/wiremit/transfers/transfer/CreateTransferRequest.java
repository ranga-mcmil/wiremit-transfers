package com.wiremit.transfers.transfer;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreateTransferRequest(

        @NotNull(message = "is required")
        Long customerId,

        @NotNull(message = "is required")
        Long recipientId,

        @NotNull(message = "is required")
        @DecimalMin(value = TransferRules.MIN_AMOUNT_USD,
                message = "must be at least " + TransferRules.MIN_AMOUNT_USD)
        @DecimalMax(value = TransferRules.MAX_AMOUNT_USD,
                message = "must be at most " + TransferRules.MAX_AMOUNT_USD)
        @Digits(integer = 10, fraction = 2, message = "must have at most 2 decimal places")
        BigDecimal amount
) {
}