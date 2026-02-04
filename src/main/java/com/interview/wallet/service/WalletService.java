package com.interview.wallet.service;

import com.interview.wallet.dto.RequestDTOs;
import com.interview.wallet.dto.ResponseDTOs;
import com.interview.wallet.entity.Wallet;
import com.interview.wallet.exception.WalletExceptions;
import com.interview.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Wallet Service
 * 
 * Manages wallet lifecycle operations:
 * - Creating new wallets
 * - Retrieving wallet details
 * - Providing wallet access to other services
 * 
 * This service does NOT handle transactions or transfers.
 * Those are delegated to TransactionService and TransferService respectively.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class WalletService {

    private final WalletRepository walletRepository;

    /**
     * Create a new wallet
     * 
     * @param request Create wallet request with optional initial balance
     * @return Created wallet details
     */
    @Transactional
    public ResponseDTOs.WalletResponse createWallet(RequestDTOs.CreateWalletRequest request) {
        log.info("Creating new wallet with initial balance: {}", request.initialBalance());

        Wallet wallet = new Wallet();
        if (request.initialBalance() != null) {
            wallet.setBalance(request.initialBalance());
        }

        wallet = walletRepository.save(wallet);
        log.info("Wallet created successfully with ID: {}", wallet.getId());

        return mapToResponse(wallet);
    }

    /**
     * Get wallet details by ID
     * 
     * @param walletId Wallet ID
     * @return Wallet details
     * @throws WalletExceptions.WalletNotFoundException if wallet doesn't exist
     */
    @Transactional(readOnly = true)
    public ResponseDTOs.WalletResponse getWallet(Long walletId) {
        log.info("Retrieving wallet: {}", walletId);
        
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new WalletExceptions.WalletNotFoundException(walletId));

        return mapToResponse(wallet);
    }

    /**
     * Find and lock wallet for update.
     * 
     * Used internally by TransactionService and TransferService to acquire
     * pessimistic locks before modifying wallet balance.
     * 
     * @param walletId Wallet ID
     * @return Locked wallet entity
     * @throws WalletExceptions.WalletNotFoundException if wallet doesn't exist
     */
    public Wallet findAndLockWallet(Long walletId) {
        log.debug("Locking wallet: {}", walletId);
        return walletRepository.findByIdWithLock(walletId)
                .orElseThrow(() -> new WalletExceptions.WalletNotFoundException(walletId));
    }

    /**
     * Save wallet changes.
     * 
     * Used by TransactionService and TransferService to persist balance updates.
     * 
     * @param wallet Wallet to save
     * @return Saved wallet
     */
    public Wallet saveWallet(Wallet wallet) {
        log.debug("Saving wallet: {}", wallet.getId());
        return walletRepository.save(wallet);
    }

    /**
     * Map Wallet entity to response DTO
     */
    private ResponseDTOs.WalletResponse mapToResponse(Wallet wallet) {
        return new ResponseDTOs.WalletResponse(
                wallet.getId(),
                wallet.getBalance(),
                wallet.getCreatedAt(),
                wallet.getUpdatedAt()
        );
    }
}
