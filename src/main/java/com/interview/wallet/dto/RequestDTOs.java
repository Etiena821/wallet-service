package com.interview.wallet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Request DTOs using Java Records for immutability
 */
public class RequestDTOs {

    /**
     * Request to create a new wallet
     */
    public record CreateWalletRequest(
            Long initialBalance
    ) {
        public CreateWalletRequest {
            if (initialBalance != null && initialBalance < 0) {
                throw new IllegalArgumentException("Initial balance cannot be negative");
            }
        }
    }

    /**
     * Request to credit or debit a wallet
     */
    public record TransactionRequest(
            @NotNull(message = "Wallet ID is required")
            Long walletId,

            @NotNull(message = "Transaction type is required")
            TransactionType type,

            @NotNull(message = "Amount is required")
            @Positive(message = "Amount must be positive")
            Long amount,

            @NotBlank(message = "Idempotency key is required")
            String idempotencyKey,

            String description
    ) {
    }

    /**
     * Request to transfer between two wallets
     * <p>
     * Note: Business rule validation (same wallet check) is handled in TransferService,
     * not here in the DTO. This allows proper error handling through the REST API.
     */
    public record TransferRequest(
            @NotNull(message = "Source wallet ID is required")
            Long sourceWalletId,

            @NotNull(message = "Target wallet ID is required")
            Long targetWalletId,

            @NotNull(message = "Amount is required")
            @Positive(message = "Amount must be positive")
            Long amount,

            @NotBlank(message = "Idempotency key is required")
            String idempotencyKey,

            String description
    ) {
    }

    public enum TransactionType {
        CREDIT,
        DEBIT
    }
}
