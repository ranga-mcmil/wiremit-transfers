package com.wiremit.transfers.transfer;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "transfers")
public class Transfer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_id", nullable = false, updatable = false)
    private Long customerId;

    @Column(name = "recipient_id", nullable = false, updatable = false)
    private Long recipientId;

    @Column(name = "amount_cents", nullable = false, updatable = false)
    private long amountCents;

    @Column(name = "fee_cents", nullable = false, updatable = false)
    private long feeCents;

    @Column(name = "total_cents", nullable = false, updatable = false)
    private long totalCents;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TransferStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Transfer() {
        // Required by JPA.
    }

    public Transfer(Long customerId, Long recipientId, long amountCents, long feeCents) {
        this.customerId = customerId;
        this.recipientId = recipientId;
        this.amountCents = amountCents;
        this.feeCents = feeCents;
        this.totalCents = amountCents + feeCents;
        this.status = TransferStatus.PENDING;
        // Postgres stores microseconds, so trim here to keep the API response
        // identical to what we read back later.
        this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public Long getId() { return id; }
    public Long getCustomerId() { return customerId; }
    public Long getRecipientId() { return recipientId; }
    public long getAmountCents() { return amountCents; }
    public long getFeeCents() { return feeCents; }
    public long getTotalCents() { return totalCents; }
    public TransferStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}