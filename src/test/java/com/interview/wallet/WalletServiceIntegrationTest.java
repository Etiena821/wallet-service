package com.interview.wallet;

import com.interview.wallet.dto.RequestDTOs;
import com.interview.wallet.dto.ResponseDTOs;
import com.interview.wallet.entity.Wallet;
import com.interview.wallet.repository.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration Tests for Wallet Service
 * 
 * Tests all three controllers and their interactions:
 * - WalletController
 * - TransactionController
 * - TransferController
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class WalletServiceIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private WalletRepository walletRepository;

    private String baseUrl;

    @BeforeEach
    void setUp() {
        baseUrl = "http://localhost:" + port + "/api";
        walletRepository.deleteAll();
    }

    // ==================== WALLET CONTROLLER TESTS ====================

    @Test
    void testCreateWallet() {
        RequestDTOs.CreateWalletRequest request = new RequestDTOs.CreateWalletRequest(5000L);

        ResponseEntity<ResponseDTOs.ApiResponse> response = restTemplate.postForEntity(
                baseUrl + "/wallets",
                request,
                ResponseDTOs.ApiResponse.class
        );

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertTrue(response.getBody().success());
        assertNotNull(response.getBody().data());
    }

    @Test
    void testGetWallet() {
        // Create a wallet first
        Wallet wallet = new Wallet();
        wallet.setBalance(1000L);
        wallet = walletRepository.save(wallet);

        // Fetch the wallet
        ResponseEntity<ResponseDTOs.ApiResponse> response = restTemplate.getForEntity(
                baseUrl + "/wallets/" + wallet.getId(),
                ResponseDTOs.ApiResponse.class
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody().success());
    }

    @Test
    void testGetNonExistentWallet() {
        ResponseEntity<ResponseDTOs.ErrorResponse> response = restTemplate.getForEntity(
                baseUrl + "/wallets/99999",
                ResponseDTOs.ErrorResponse.class
        );

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertFalse(response.getBody().success());
    }

    // ==================== TRANSACTION CONTROLLER TESTS ====================

    @Test
    void testCreditTransaction() {
        // Create a wallet
        Wallet wallet = new Wallet();
        wallet.setBalance(1000L);
        wallet = walletRepository.save(wallet);

        // Credit transaction
        RequestDTOs.TransactionRequest request = new RequestDTOs.TransactionRequest(
                wallet.getId(),
                RequestDTOs.TransactionType.CREDIT,
                500L,
                "credit-key-1",
                "Test credit"
        );

        ResponseEntity<ResponseDTOs.ApiResponse> response = restTemplate.postForEntity(
                baseUrl + "/transactions",
                request,
                ResponseDTOs.ApiResponse.class
        );

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertTrue(response.getBody().success());

        // Verify balance
        Wallet updated = walletRepository.findById(wallet.getId()).orElseThrow();
        assertEquals(1500L, updated.getBalance());
    }

    @Test
    void testDebitTransaction() {
        // Create a wallet with balance
        Wallet wallet = new Wallet();
        wallet.setBalance(1000L);
        wallet = walletRepository.save(wallet);

        // Debit transaction
        RequestDTOs.TransactionRequest request = new RequestDTOs.TransactionRequest(
                wallet.getId(),
                RequestDTOs.TransactionType.DEBIT,
                300L,
                "debit-key-1",
                "Test debit"
        );

        ResponseEntity<ResponseDTOs.ApiResponse> response = restTemplate.postForEntity(
                baseUrl + "/transactions",
                request,
                ResponseDTOs.ApiResponse.class
        );

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertTrue(response.getBody().success());

        // Verify balance
        Wallet updated = walletRepository.findById(wallet.getId()).orElseThrow();
        assertEquals(700L, updated.getBalance());
    }

    @Test
    void testInsufficientBalance() {
        // Create a wallet with low balance
        Wallet wallet = new Wallet();
        wallet.setBalance(100L);
        wallet = walletRepository.save(wallet);

        // Try to debit more than balance
        RequestDTOs.TransactionRequest request = new RequestDTOs.TransactionRequest(
                wallet.getId(),
                RequestDTOs.TransactionType.DEBIT,
                500L,
                "debit-key-2",
                "Test insufficient"
        );

        ResponseEntity<ResponseDTOs.ErrorResponse> response = restTemplate.postForEntity(
                baseUrl + "/transactions",
                request,
                ResponseDTOs.ErrorResponse.class
        );

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertFalse(response.getBody().success());
    }

    @Test
    void testTransactionIdempotency() {
        // Create a wallet
        Wallet wallet = new Wallet();
        wallet.setBalance(1000L);
        wallet = walletRepository.save(wallet);

        String idempotencyKey = "idempotent-key-1";

        // First transaction
        RequestDTOs.TransactionRequest request = new RequestDTOs.TransactionRequest(
                wallet.getId(),
                RequestDTOs.TransactionType.CREDIT,
                500L,
                idempotencyKey,
                "Test idempotency"
        );

        ResponseEntity<ResponseDTOs.ApiResponse> response1 = restTemplate.postForEntity(
                baseUrl + "/transactions",
                request,
                ResponseDTOs.ApiResponse.class
        );

        assertEquals(HttpStatus.CREATED, response1.getStatusCode());

        // Second transaction with same key
        ResponseEntity<ResponseDTOs.ApiResponse> response2 = restTemplate.postForEntity(
                baseUrl + "/transactions",
                request,
                ResponseDTOs.ApiResponse.class
        );

        assertEquals(HttpStatus.CREATED, response2.getStatusCode());

        // Verify balance was only credited once
        Wallet updated = walletRepository.findById(wallet.getId()).orElseThrow();
        assertEquals(1500L, updated.getBalance());
    }

    // ==================== TRANSFER CONTROLLER TESTS ====================

    @Test
    void testTransfer() {
        // Create two wallets
        Wallet sourceWallet = new Wallet();
        sourceWallet.setBalance(1000L);
        sourceWallet = walletRepository.save(sourceWallet);

        Wallet targetWallet = new Wallet();
        targetWallet.setBalance(500L);
        targetWallet = walletRepository.save(targetWallet);

        // Transfer
        RequestDTOs.TransferRequest request = new RequestDTOs.TransferRequest(
                sourceWallet.getId(),
                targetWallet.getId(),
                300L,
                "transfer-key-1",
                "Test transfer"
        );

        ResponseEntity<ResponseDTOs.ApiResponse> response = restTemplate.postForEntity(
                baseUrl + "/transfers",
                request,
                ResponseDTOs.ApiResponse.class
        );

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertTrue(response.getBody().success());

        // Verify balances
        Wallet updatedSource = walletRepository.findById(sourceWallet.getId()).orElseThrow();
        Wallet updatedTarget = walletRepository.findById(targetWallet.getId()).orElseThrow();

        assertEquals(700L, updatedSource.getBalance());
        assertEquals(800L, updatedTarget.getBalance());
    }

    @Test
    void testTransferWithInsufficientBalance() {
        // Create two wallets
        Wallet sourceWallet = new Wallet();
        sourceWallet.setBalance(100L);
        sourceWallet = walletRepository.save(sourceWallet);

        Wallet targetWallet = new Wallet();
        targetWallet.setBalance(500L);
        targetWallet = walletRepository.save(targetWallet);

        // Try to transfer more than available
        RequestDTOs.TransferRequest request = new RequestDTOs.TransferRequest(
                sourceWallet.getId(),
                targetWallet.getId(),
                300L,
                "transfer-key-2",
                "Test transfer fail"
        );

        ResponseEntity<ResponseDTOs.ErrorResponse> response = restTemplate.postForEntity(
                baseUrl + "/transfers",
                request,
                ResponseDTOs.ErrorResponse.class
        );

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertFalse(response.getBody().success());

        // Verify balances unchanged
        Wallet updatedSource = walletRepository.findById(sourceWallet.getId()).orElseThrow();
        Wallet updatedTarget = walletRepository.findById(targetWallet.getId()).orElseThrow();

        assertEquals(100L, updatedSource.getBalance());
        assertEquals(500L, updatedTarget.getBalance());
    }

    @Test
    void testTransferToSameWallet() {
        // Create a wallet
        Wallet wallet = new Wallet();
        wallet.setBalance(1000L);
        wallet = walletRepository.save(wallet);

        // Try to transfer to same wallet
        RequestDTOs.TransferRequest request = new RequestDTOs.TransferRequest(
                wallet.getId(),
                wallet.getId(),
                300L,
                "transfer-key-3",
                "Test same wallet"
        );

        ResponseEntity<ResponseDTOs.ErrorResponse> response = restTemplate.postForEntity(
                baseUrl + "/transfers",
                request,
                ResponseDTOs.ErrorResponse.class
        );

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertFalse(response.getBody().success());
    }

    @Test
    void testTransferIdempotency() {
        // Create two wallets
        Wallet sourceWallet = new Wallet();
        sourceWallet.setBalance(1000L);
        sourceWallet = walletRepository.save(sourceWallet);

        Wallet targetWallet = new Wallet();
        targetWallet.setBalance(500L);
        targetWallet = walletRepository.save(targetWallet);

        String idempotencyKey = "transfer-idempotent-1";

        RequestDTOs.TransferRequest request = new RequestDTOs.TransferRequest(
                sourceWallet.getId(),
                targetWallet.getId(),
                300L,
                idempotencyKey,
                "Test transfer idempotency"
        );

        // First transfer
        ResponseEntity<ResponseDTOs.ApiResponse> response1 = restTemplate.postForEntity(
                baseUrl + "/transfers",
                request,
                ResponseDTOs.ApiResponse.class
        );

        assertEquals(HttpStatus.CREATED, response1.getStatusCode());

        // Second transfer with same key
        ResponseEntity<ResponseDTOs.ApiResponse> response2 = restTemplate.postForEntity(
                baseUrl + "/transfers",
                request,
                ResponseDTOs.ApiResponse.class
        );

        assertEquals(HttpStatus.CREATED, response2.getStatusCode());

        // Verify balances reflect only one transfer
        Wallet updatedSource = walletRepository.findById(sourceWallet.getId()).orElseThrow();
        Wallet updatedTarget = walletRepository.findById(targetWallet.getId()).orElseThrow();

        assertEquals(700L, updatedSource.getBalance());
        assertEquals(800L, updatedTarget.getBalance());
    }

    // ==================== END-TO-END SCENARIO TESTS ====================

    @Test
    void testCompleteWorkflow() {
        // Create two wallets
        Wallet wallet1 = new Wallet();
        wallet1.setBalance(10000L);
        wallet1 = walletRepository.save(wallet1);

        Wallet wallet2 = new Wallet();
        wallet2.setBalance(5000L);
        wallet2 = walletRepository.save(wallet2);

        // Credit wallet1
        RequestDTOs.TransactionRequest creditRequest = new RequestDTOs.TransactionRequest(
                wallet1.getId(),
                RequestDTOs.TransactionType.CREDIT,
                3000L,
                "workflow-credit-1",
                "Salary payment"
        );
        restTemplate.postForEntity(baseUrl + "/transactions", creditRequest, ResponseDTOs.ApiResponse.class);

        // Debit wallet1
        RequestDTOs.TransactionRequest debitRequest = new RequestDTOs.TransactionRequest(
                wallet1.getId(),
                RequestDTOs.TransactionType.DEBIT,
                2000L,
                "workflow-debit-1",
                "Bill payment"
        );
        restTemplate.postForEntity(baseUrl + "/transactions", debitRequest, ResponseDTOs.ApiResponse.class);

        // Transfer from wallet1 to wallet2
        RequestDTOs.TransferRequest transferRequest = new RequestDTOs.TransferRequest(
                wallet1.getId(),
                wallet2.getId(),
                3000L,
                "workflow-transfer-1",
                "Monthly contribution"
        );
        restTemplate.postForEntity(baseUrl + "/transfers", transferRequest, ResponseDTOs.ApiResponse.class);

        // Verify final balances
        Wallet finalWallet1 = walletRepository.findById(wallet1.getId()).orElseThrow();
        Wallet finalWallet2 = walletRepository.findById(wallet2.getId()).orElseThrow();

        // Wallet1: 10000 + 3000 - 2000 - 3000 = 8000
        assertEquals(8000L, finalWallet1.getBalance());
        
        // Wallet2: 5000 + 3000 = 8000
        assertEquals(8000L, finalWallet2.getBalance());
    }
}
