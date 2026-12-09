package com.wiremit.transfers.recipient;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RecipientRepository extends JpaRepository<Recipient, Long> {

    boolean existsByIdAndCustomerId(Long id, Long customerId);
}