package com.interview.wallet.service;

import com.interview.wallet.dto.RequestDTOs;
import com.interview.wallet.dto.ResponseDTOs;
import com.interview.wallet.entity.Transaction;
import com.interview.wallet.entity.Wallet;
import com.interview.wallet.exception.WalletExceptions;
import com.interview.wallet.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Transaction Service
 * 
 * Manages credit and debit operations on individual wallets:
 * - Processing credit transactions
 * - Processing debit transactions with balance validation
 * - Implementing idempotency for safe retries
 * - Recording transaction history
 * 
 * Depends on WalletService for wallet access and locking.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final WalletService walletService;

    /**
     * Process a credit or debit transaction
     * 
     * @param request Transaction request (CREDIT or DEBIT)
     * @return Transaction details
     * @throws WalletExceptions.WalletNotFoundException if wallet doesn't exist
     * @throws WalletExceptions.InsufficientBalanceException if debit exceeds balance
     */
    @Transactional
    public ResponseDTOs.TransactionResponse processTransaction(RequestDTOs.TransactionRequest request) {
        log.info("Processing {} transaction for wallet: {}, amount: {}", 
                request.type(), request.walletId(), request.amount());

        // Check for duplicate idempotency key
        if (transactionRepository.existsByIdempotencyKey(request.idempotencyKey())) {
            log.warn("Duplicate idempotency key detected: {}", request.idempotencyKey());
            return getExistingTransaction(request.idempotencyKey());
        }

        // Lock wallet and validate
        Wallet wallet = walletService.findAndLockWallet(request.walletId());

        // Process based on transaction type
        switch (request.type()) {
            case CREDIT -> processCredit(wallet, request.amount());
            case DEBIT -> processDebit(wallet, request.amount());
        }

        // Save wallet with updated balance
        walletService.saveWallet(wallet);

        // Record transaction
        Transaction transaction = recordTransaction(request);
        
        log.info("Transaction processed successfully: {}", transaction.getId());
        return mapToResponse(transaction);
    }

    /**
     * Process credit (add funds to wallet)
     */
    private void processCredit(Wallet wallet, Long amount) {
        log.debug("Crediting wallet {} with amount: {}", wallet.getId(), amount);
        wallet.credit(amount);
    }

    /**
     * Process debit (remove funds from wallet)
     * Validates sufficient balance before debiting
     */
    private void processDebit(Wallet wallet, Long amount) {
        log.debug("Debiting wallet {} with amount: {}", wallet.getId(), amount);
        
        if (wallet.hasSufficientBalance(amount)) {
            throw new WalletExceptions.InsufficientBalanceException(
                    wallet.getId(), amount, wallet.getBalance());
        }
        
        wallet.debit(amount);
    }

    /**
     * Retrieve existing transaction for idempotent request
     */
    private ResponseDTOs.TransactionResponse getExistingTransaction(String idempotencyKey) {
        Transaction existing = transactionRepository.findByIdempotencyKey(idempotencyKey)
                .orElseThrow(() -> new WalletExceptions.DuplicateIdempotencyKeyException(idempotencyKey));
        
        log.info("Returning existing transaction: {}", existing.getId());
        return mapToResponse(existing);
    }

    /**
     * Record transaction in database
     */
    private Transaction recordTransaction(RequestDTOs.TransactionRequest request) {
        Transaction transaction = new Transaction();
        transaction.setWalletId(request.walletId());
        transaction.setType(Transaction.TransactionType.valueOf(request.type().name()));
        transaction.setAmount(request.amount());
        transaction.setIdempotencyKey(request.idempotencyKey());
        transaction.setDescription(request.description());
        
        return transactionRepository.save(transaction);
    }

    /**
     * Map Transaction entity to response DTO
     */
    private ResponseDTOs.TransactionResponse mapToResponse(Transaction transaction) {
        return new ResponseDTOs.TransactionResponse(
                transaction.getId(),
                transaction.getWalletId(),
                transaction.getType().name(),
                transaction.getAmount(),
                transaction.getIdempotencyKey(),
                transaction.getDescription(),
                transaction.getCreatedAt()
        );
    }
}
