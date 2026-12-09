package com.wiremit.transfers.recipient;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "recipients")
public class Recipient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    protected Recipient() {
    }

    public Long getId() { return id; }
    public Long getCustomerId() { return customerId; }
    public String getFullName() { return fullName; }
    public Instant getCreatedAt() { return createdAt; }
}