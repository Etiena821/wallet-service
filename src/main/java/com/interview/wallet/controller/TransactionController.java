package com.interview.wallet.controller;

import com.interview.wallet.dto.RequestDTOs;
import com.interview.wallet.dto.ResponseDTOs;
import com.interview.wallet.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Transaction Controller
 * 
 * REST API endpoints for transaction operations:
 * - POST /api/transactions - Process credit or debit transaction
 * 
 * Delegates business logic to TransactionService.
 */
@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
@Slf4j
public class TransactionController {

    private final TransactionService transactionService;

    /**
     * Process a credit or debit transaction
     * 
     * POST /api/transactions
     * 
     * Request Body:
     * {
     *   "walletId": 1,
     *   "type": "CREDIT",  // or "DEBIT"
     *   "amount": 5000,    // amount in minor units (kobo/cents)
     *   "idempotencyKey": "unique-key-123",
     *   "description": "Payment received"  // optional
     * }
     * 
     * Rules:
     * - CREDIT: Adds funds to wallet
     * - DEBIT: Removes funds from wallet (requires sufficient balance)
     * - Idempotency: Same key returns original transaction without re-applying
     * 
     * @param request Transaction request
     * @return Transaction details with HTTP 201
     */
    @PostMapping
    public ResponseEntity<ResponseDTOs.ApiResponse<ResponseDTOs.TransactionResponse>> processTransaction(
            @Valid @RequestBody RequestDTOs.TransactionRequest request) {
        
        log.info("POST /api/transactions - {} transaction request for wallet {}", 
                request.type(), request.walletId());
        
        ResponseDTOs.TransactionResponse transaction = transactionService.processTransaction(request);
        
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ResponseDTOs.ApiResponse.success("Transaction processed successfully", transaction));
    }

    /**
     * Health check endpoint
     * 
     * GET /api/transactions/health
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Transaction API is running");
    }
}
