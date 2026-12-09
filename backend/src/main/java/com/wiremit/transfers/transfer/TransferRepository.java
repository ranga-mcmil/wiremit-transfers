package com.wiremit.transfers.transfer;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransferRepository extends JpaRepository<Transfer, Long> {

    /**
     * Atomically changes the status, but only if it currently has the expected value.
     * Returns the number of rows updated: 1 on success, 0 if the status had already changed.
     */
    @Modifying(clearAutomatically = true)
    @Query("update Transfer t set t.status = :newStatus "
            + "where t.id = :id and t.status = :expectedStatus")
    int updateStatusIfCurrent(@Param("id") Long id,
                              @Param("expectedStatus") TransferStatus expectedStatus,
                              @Param("newStatus") TransferStatus newStatus);

    List<Transfer> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<Transfer> findByCustomerIdAndStatusOrderByCreatedAtDesc(Long customerId, TransferStatus status);
}