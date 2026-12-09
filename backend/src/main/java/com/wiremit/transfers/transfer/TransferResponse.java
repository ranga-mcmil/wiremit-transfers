package com.wiremit.transfers.transfer;

import java.math.BigDecimal;
import java.time.Instant;

public record TransferResponse(
        Long id,
        Long customerId,
        Long recipientId,
        BigDecimal amount,
        BigDecimal fee,
        BigDecimal total,
        TransferStatus status,
        Instant createdAt
) {

    public static TransferResponse from(Transfer transfer) {
        return new TransferResponse(
                transfer.getId(),
                transfer.getCustomerId(),
                transfer.getRecipientId(),
                Money.toUsd(transfer.getAmountCents()),
                Money.toUsd(transfer.getFeeCents()),
                Money.toUsd(transfer.getTotalCents()),
                transfer.getStatus(),
                transfer.getCreatedAt());
    }
}