package com.interview.wallet.service;

import com.interview.wallet.dto.RequestDTOs;
import com.interview.wallet.dto.ResponseDTOs;
import com.interview.wallet.entity.Transfer;
import com.interview.wallet.entity.Wallet;
import com.interview.wallet.exception.WalletExceptions;
import com.interview.wallet.repository.TransferRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Transfer Service
 * 
 * Manages atomic transfers between two wallets:
 * - Validates source and target wallets
 * - Implements deadlock-free locking strategy (ordered by wallet ID)
 * - Ensures atomic debit from source and credit to target
 * - Implements idempotency for safe retries
 * - Records transfer history
 * 
 * Depends on WalletService for wallet access and locking.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TransferService {

    private final TransferRepository transferRepository;
    private final WalletService walletService;

    /**
     * Transfer funds between two wallets atomically
     * 
     * @param request Transfer request
     * @return Transfer details
     * @throws WalletExceptions.WalletNotFoundException if either wallet doesn't exist
     * @throws WalletExceptions.InsufficientBalanceException if source has insufficient balance
     * @throws WalletExceptions.InvalidTransactionException if source and target are the same
     */
    @Transactional
    public ResponseDTOs.TransferResponse transfer(RequestDTOs.TransferRequest request) {
        log.info("Processing transfer from wallet {} to wallet {}, amount: {}", 
                request.sourceWalletId(), request.targetWalletId(), request.amount());

        // Validate transfer request
        validateTransferRequest(request);

        // Check for duplicate idempotency key
        if (transferRepository.existsByIdempotencyKey(request.idempotencyKey())) {
            log.warn("Duplicate idempotency key detected: {}", request.idempotencyKey());
            return getExistingTransfer(request.idempotencyKey());
        }

        // Lock both wallets in consistent order (prevents deadlocks)
        WalletPair wallets = lockWalletsInOrder(request.sourceWalletId(), request.targetWalletId());

        // Validate sufficient balance
        validateSufficientBalance(wallets.source(), request.amount());

        // Execute atomic transfer
        executeTransfer(wallets.source(), wallets.target(), request.amount());

        // Save both wallets
        walletService.saveWallet(wallets.source());
        walletService.saveWallet(wallets.target());

        // Record transfer
        Transfer transfer = recordTransfer(request);
        
        log.info("Transfer completed successfully: {}", transfer.getId());
        return mapToResponse(transfer);
    }

    /**
     * Validate that source and target wallets are different
     */
    private void validateTransferRequest(RequestDTOs.TransferRequest request) {
        if (request.sourceWalletId().equals(request.targetWalletId())) {
            throw new WalletExceptions.InvalidTransactionException(
                    "Cannot transfer to the same wallet");
        }
    }

    /**
     * Lock both wallets in consistent order to prevent deadlocks.
     * 
     * Always locks wallets in ascending order of their IDs, regardless of
     * which is source and which is target. This ensures that if two transfers
     * involve the same wallets, they will always attempt to acquire locks in
     * the same order, preventing deadlocks.
     */
    private WalletPair lockWalletsInOrder(Long sourceId, Long targetId) {
        log.debug("Locking wallets in order: source={}, target={}", sourceId, targetId);
        
        // Lock in ascending order of IDs
        Long firstLockId = Math.min(sourceId, targetId);
        Long secondLockId = Math.max(sourceId, targetId);

        Wallet firstWallet = walletService.findAndLockWallet(firstLockId);
        Wallet secondWallet = walletService.findAndLockWallet(secondLockId);

        // Determine which locked wallet is source and which is target
        Wallet sourceWallet = sourceId.equals(firstLockId) ? firstWallet : secondWallet;
        Wallet targetWallet = targetId.equals(firstLockId) ? firstWallet : secondWallet;

        return new WalletPair(sourceWallet, targetWallet);
    }

    /**
     * Validate that source wallet has sufficient balance
     */
    private void validateSufficientBalance(Wallet sourceWallet, Long amount) {
        if (sourceWallet.hasSufficientBalance(amount)) {
            throw new WalletExceptions.InsufficientBalanceException(
                    sourceWallet.getId(), amount, sourceWallet.getBalance());
        }
    }

    /**
     * Execute the transfer: debit source, credit target
     */
    private void executeTransfer(Wallet source, Wallet target, Long amount) {
        log.debug("Executing transfer: {} from wallet {} to wallet {}", 
                amount, source.getId(), target.getId());
        
        source.debit(amount);
        target.credit(amount);
    }

    /**
     * Retrieve existing transfer for idempotent request
     */
    private ResponseDTOs.TransferResponse getExistingTransfer(String idempotencyKey) {
        Transfer existing = transferRepository.findByIdempotencyKey(idempotencyKey)
                .orElseThrow(() -> new WalletExceptions.DuplicateIdempotencyKeyException(idempotencyKey));
        
        log.info("Returning existing transfer: {}", existing.getId());
        return mapToResponse(existing);
    }

    /**
     * Record transfer in database
     */
    private Transfer recordTransfer(RequestDTOs.TransferRequest request) {
        Transfer transfer = new Transfer();
        transfer.setSourceWalletId(request.sourceWalletId());
        transfer.setTargetWalletId(request.targetWalletId());
        transfer.setAmount(request.amount());
        transfer.setIdempotencyKey(request.idempotencyKey());
        transfer.setDescription(request.description());
        
        return transferRepository.save(transfer);
    }

    /**
     * Map Transfer entity to response DTO
     */
    private ResponseDTOs.TransferResponse mapToResponse(Transfer transfer) {
        return new ResponseDTOs.TransferResponse(
                transfer.getId(),
                transfer.getSourceWalletId(),
                transfer.getTargetWalletId(),
                transfer.getAmount(),
                transfer.getIdempotencyKey(),
                transfer.getDescription(),
                transfer.getCreatedAt()
        );
    }

    /**
     * Helper record to hold source and target wallets
     */
    private record WalletPair(Wallet source, Wallet target) {}
}
