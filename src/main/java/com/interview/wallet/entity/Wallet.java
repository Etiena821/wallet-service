package com.interview.wallet.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Wallet Entity
 * <p>
 * Represents a wallet account with balance stored in minor units (cents/kobo).
 * Uses optimistic locking (@Version) to handle concurrent modifications.
 */
@Entity
@Table(name = "wallets")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Wallet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Balance in minor units (cents/kobo) to avoid floating-point precision issues.
     * Example: $10.50 = 1050 cents, ₦100.00 = 10000 kobo
     */
    @Column(nullable = false)
    private Long balance = 0L;

    /**
     * Version for optimistic locking.
     * Prevents lost updates in concurrent scenarios.
     */
    @Version
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /**
     * Credit the wallet
     */
    public void credit(Long amount) {
        this.balance += amount;
    }

    /**
     * Debit the wallet
     * Note: Caller must validate sufficient balance before calling this
     */
    public void debit(Long amount) {
        this.balance -= amount;
    }

    /**
     * Check if wallet has sufficient balance
     */
    public boolean hasSufficientBalance(Long amount) {
        return this.balance < amount;
    }
}
