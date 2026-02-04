package com.interview.wallet.controller;

import com.interview.wallet.dto.RequestDTOs;
import com.interview.wallet.dto.ResponseDTOs;
import com.interview.wallet.service.TransferService;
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
 * Transfer Controller
 * 
 * REST API endpoints for wallet-to-wallet transfer operations:
 * - POST /api/transfers - Transfer funds between two wallets
 * 
 * Delegates business logic to TransferService.
 */
@RestController
@RequestMapping("/api/transfers")
@RequiredArgsConstructor
@Slf4j
public class TransferController {

    private final TransferService transferService;

    /**
     * Transfer funds between two wallets atomically
     * 
     * POST /api/transfers
     * 
     * Request Body:
     * {
     *   "sourceWalletId": 1,
     *   "targetWalletId": 2,
     *   "amount": 3000,    // amount in minor units (kobo/cents)
     *   "idempotencyKey": "unique-key-456",
     *   "description": "Payment to supplier"  // optional
     * }
     * 
     * Rules:
     * - Debits source wallet and credits target wallet atomically
     * - Source must have sufficient balance
     * - Source and target must be different wallets
     * - Idempotency: Same key returns original transfer without re-applying
     * - Deadlock-free: Wallets locked in consistent order
     * 
     * @param request Transfer request
     * @return Transfer details with HTTP 201
     */
    @PostMapping
    public ResponseEntity<ResponseDTOs.ApiResponse<ResponseDTOs.TransferResponse>> transfer(
            @Valid @RequestBody RequestDTOs.TransferRequest request) {
        
        log.info("POST /api/transfers - Transfer request from wallet {} to wallet {}", 
                request.sourceWalletId(), request.targetWalletId());
        
        ResponseDTOs.TransferResponse transfer = transferService.transfer(request);
        
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ResponseDTOs.ApiResponse.success("Transfer completed successfully", transfer));
    }

    /**
     * Health check endpoint
     * 
     * GET /api/transfers/health
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Transfer API is running");
    }
}
