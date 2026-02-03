package com.interview.wallet.dto;

import java.time.LocalDateTime;

/**
 * Response DTOs using Java Records for immutability
 */
public class ResponseDTOs {

    /**
     * Wallet details response
     */
    public record WalletResponse(
            Long id,
            Long balance,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }

    /**
     * Transaction response
     */
    public record TransactionResponse(
            Long id,
            Long walletId,
            String type,
            Long amount,
            String idempotencyKey,
            String description,
            LocalDateTime createdAt
    ) {
    }

    /**
     * Transfer response
     */
    public record TransferResponse(
            Long id,
            Long sourceWalletId,
            Long targetWalletId,
            Long amount,
            String idempotencyKey,
            String description,
            LocalDateTime createdAt
    ) {
    }

    /**
     * Generic API response wrapper
     */
    public record ApiResponse<T>(
            boolean success,
            String message,
            T data
    ) {
        public static <T> ApiResponse<T> success(T data) {
            return new ApiResponse<>(true, "Operation successful", data);
        }

        public static <T> ApiResponse<T> success(String message, T data) {
            return new ApiResponse<>(true, message, data);
        }

        public static <T> ApiResponse<T> error(String message) {
            return new ApiResponse<>(false, message, null);
        }
    }

    /**
     * Error response
     */
    public record ErrorResponse(
            boolean success,
            String message,
            String error,
            LocalDateTime timestamp
    ) {
        public static ErrorResponse of(String message, String error) {
            return new ErrorResponse(false, message, error, LocalDateTime.now());
        }
    }
}
