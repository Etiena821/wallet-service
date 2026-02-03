package com.interview.wallet.exception;

import com.interview.wallet.dto.ResponseDTOs;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

/**
 * Global Exception Handler
 * 
 * Centralized error handling for all controllers.
 * Returns consistent error responses across the application.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(WalletExceptions.WalletNotFoundException.class)
    public ResponseEntity<ResponseDTOs.ErrorResponse> handleWalletNotFound(
            WalletExceptions.WalletNotFoundException ex) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ResponseDTOs.ErrorResponse.of("Wallet not found", ex.getMessage()));
    }

    @ExceptionHandler(WalletExceptions.InsufficientBalanceException.class)
    public ResponseEntity<ResponseDTOs.ErrorResponse> handleInsufficientBalance(
            WalletExceptions.InsufficientBalanceException ex) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ResponseDTOs.ErrorResponse.of("Insufficient balance", ex.getMessage()));
    }

    @ExceptionHandler(WalletExceptions.DuplicateIdempotencyKeyException.class)
    public ResponseEntity<ResponseDTOs.ErrorResponse> handleDuplicateIdempotencyKey(
            WalletExceptions.DuplicateIdempotencyKeyException ex) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ResponseDTOs.ErrorResponse.of("Duplicate request", ex.getMessage()));
    }

    @ExceptionHandler(WalletExceptions.InvalidTransactionException.class)
    public ResponseEntity<ResponseDTOs.ErrorResponse> handleInvalidTransaction(
            WalletExceptions.InvalidTransactionException ex) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ResponseDTOs.ErrorResponse.of("Invalid transaction", ex.getMessage()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ResponseDTOs.ErrorResponse> handleDataIntegrityViolation(
            DataIntegrityViolationException ex) {
        String message = "Database constraint violation";
        if (ex.getMessage() != null && ex.getMessage().contains("idempotency_key")) {
            message = "Duplicate idempotency key";
        }
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ResponseDTOs.ErrorResponse.of(message, ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationExceptions(
            MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });

        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", "Validation failed");
        response.put("errors", errors);

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(response);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ResponseDTOs.ErrorResponse> handleIllegalArgument(
            IllegalArgumentException ex) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ResponseDTOs.ErrorResponse.of("Invalid argument", ex.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ResponseDTOs.ErrorResponse> handleGenericException(Exception ex) {
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ResponseDTOs.ErrorResponse.of("Internal server error", ex.getMessage()));
    }
}
