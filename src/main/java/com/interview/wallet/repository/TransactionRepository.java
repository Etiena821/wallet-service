package com.interview.wallet.repository;

import com.interview.wallet.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Transaction Repository
 * 
 * Data access layer for Transaction entity.
 * Supports idempotency checks for safe transaction retries.
 */
@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    /**
     * Check if transaction with given idempotency key exists
     * 
     * @param idempotencyKey Unique transaction key
     * @return true if exists, false otherwise
     */
    boolean existsByIdempotencyKey(String idempotencyKey);

    /**
     * Find transaction by idempotency key
     * 
     * @param idempotencyKey Unique transaction key
     * @return Transaction if found
     */
    Optional<Transaction> findByIdempotencyKey(String idempotencyKey);
}
