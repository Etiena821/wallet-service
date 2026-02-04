package com.interview.wallet.controller;

import com.interview.wallet.dto.RequestDTOs;
import com.interview.wallet.dto.ResponseDTOs;
import com.interview.wallet.service.WalletService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Wallet Controller
 * 
 * REST API endpoints for wallet operations:
 * - POST /api/wallets - Create new wallet
 * - GET /api/wallets/{id} - Get wallet details
 * 
 * Delegates business logic to WalletService.
 */
@RestController
@RequestMapping("/api/wallets")
@RequiredArgsConstructor
@Slf4j
public class WalletController {

    private final WalletService walletService;

    /**
     * Create a new wallet
     * 
     * POST /api/wallets
     * 
     * Request Body (optional):
     * {
     *   "initialBalance": 10000  // amount in minor units (kobo/cents)
     * }
     * 
     * @param request Create wallet request with optional initial balance
     * @return Created wallet details with HTTP 201
     */
    @PostMapping
    public ResponseEntity<ResponseDTOs.ApiResponse<ResponseDTOs.WalletResponse>> createWallet(
            @RequestBody(required = false) RequestDTOs.CreateWalletRequest request) {
        
        log.info("POST /api/wallets - Create wallet request received");
        
        // Default to zero balance if no request body
        if (request == null) {
            request = new RequestDTOs.CreateWalletRequest(0L);
        }
        
        ResponseDTOs.WalletResponse wallet = walletService.createWallet(request);
        
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ResponseDTOs.ApiResponse.success("Wallet created successfully", wallet));
    }

    /**
     * Get wallet details
     * 
     * GET /api/wallets/{id}
     * 
     * @param id Wallet ID
     * @return Wallet details with HTTP 200
     */
    @GetMapping("/{id}")
    public ResponseEntity<ResponseDTOs.ApiResponse<ResponseDTOs.WalletResponse>> getWallet(
            @PathVariable Long id) {
        
        log.info("GET /api/wallets/{} - Get wallet request received", id);
        
        ResponseDTOs.WalletResponse wallet = walletService.getWallet(id);
        
        return ResponseEntity.ok(
                ResponseDTOs.ApiResponse.success(wallet));
    }

    /**
     * Health check endpoint
     * 
     * GET /api/wallets/health
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Wallet API is running");
    }
}
