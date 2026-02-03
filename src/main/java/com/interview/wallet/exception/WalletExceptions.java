package com.interview.wallet.exception;

/**
 * Custom exceptions for wallet operations
 */
public class WalletExceptions {

    private WalletExceptions() {
    }

    /**
     * Thrown when a wallet is not found
     */
    public static class WalletNotFoundException extends RuntimeException {
        public WalletNotFoundException(Long walletId) {
            super("Wallet not found: " + walletId);
        }
    }

    /**
     * Thrown when insufficient balance for a debit operation
     */
    public static class InsufficientBalanceException extends RuntimeException {
        public InsufficientBalanceException(Long walletId, Long required, Long available) {
            super(String.format("Insufficient balance in wallet %d. Required: %d, Available: %d",
                    walletId, required, available));
        }
    }

    /**
     * Thrown when attempting to reuse an idempotency key
     */
    public static class DuplicateIdempotencyKeyException extends RuntimeException {
        public DuplicateIdempotencyKeyException(String key) {
            super("Duplicate idempotency key: " + key);
        }
    }

    /**
     * Thrown for invalid transaction operations
     */
    public static class InvalidTransactionException extends RuntimeException {
        public InvalidTransactionException(String message) {
            super(message);
        }
    }
}
