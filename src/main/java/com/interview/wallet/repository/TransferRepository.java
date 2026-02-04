package com.interview.wallet.repository;

import com.interview.wallet.entity.Transfer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Transfer Repository
 * 
 * Data access layer for Transfer entity.
 * Supports idempotency checks for safe transfer retries.
 */
@Repository
public interface TransferRepository extends JpaRepository<Transfer, Long> {

    /**
     * Check if transfer with given idempotency key exists
     * 
     * @param idempotencyKey Unique transfer key
     * @return true if exists, false otherwise
     */
    boolean existsByIdempotencyKey(String idempotencyKey);

    /**
     * Find transfer by idempotency key
     * 
     * @param idempotencyKey Unique transfer key
     * @return Transfer if found
     */
    Optional<Transfer> findByIdempotencyKey(String idempotencyKey);
}
