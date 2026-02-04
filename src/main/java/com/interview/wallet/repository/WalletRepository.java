package com.interview.wallet.repository;

import com.interview.wallet.entity.Wallet;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Wallet Repository
 * 
 * Data access layer for Wallet entity.
 * Provides pessimistic locking for concurrent transaction safety.
 */
@Repository
public interface WalletRepository extends JpaRepository<Wallet, Long> {

    /**
     * Find wallet with pessimistic write lock.
     * 
     * This prevents concurrent modifications by acquiring a database-level lock.
     * Used during transactions and transfers to ensure data consistency.
     * 
     * @param id Wallet ID
     * @return Locked wallet if found
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT w FROM Wallet w WHERE w.id = :id")
    Optional<Wallet> findByIdWithLock(@Param("id") Long id);
}
