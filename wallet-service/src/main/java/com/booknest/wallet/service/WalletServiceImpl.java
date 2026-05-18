package com.booknest.wallet.service;

import com.booknest.wallet.entity.Statement;
import com.booknest.wallet.entity.Wallet;
import com.booknest.wallet.exception.WalletException;
import com.booknest.wallet.repository.StatementsRepository;
import com.booknest.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class WalletServiceImpl implements WalletService {

    private final WalletRepository walletRepository;
    private final StatementsRepository statementsRepository;

    private static final String DEPOSIT   = "DEPOSIT";
    private static final String WITHDRAW  = "WITHDRAW";

    @Override
    public List<Wallet> getWallets() {
        return walletRepository.findAll();
    }

    @Override
    @Transactional
    public Wallet addWallet(int userId) {
        if (walletRepository.existsByUserId(userId)) {
            throw new WalletException.WalletAlreadyExistsException(
                "Wallet already exists for userId: " + userId);
        }
        Wallet wallet = Wallet.builder().userId(userId).currentBalance(0.0).build();
        Wallet saved = walletRepository.save(wallet);
        log.info("Wallet created for userId={}", userId);
        return saved;
    }

    @Override
    @Transactional
    public Wallet addMoney(int walletId, double amount, String remarks) {
        if (amount <= 0) throw new WalletException.InvalidAmountException("Amount must be positive");
        Wallet wallet = getById(walletId);
        wallet.setCurrentBalance(wallet.getCurrentBalance() + amount);

        Statement statement = Statement.builder()
            .transactionType(Statement.TransactionType.DEPOSIT)
            .amount(amount)
            .dateTime(LocalDateTime.now())
            .transactionRemarks(remarks != null ? remarks : "Wallet top-up")
            .wallet(wallet)
            .build();

        wallet.getStatements().add(statement);
        Wallet saved = walletRepository.save(wallet);
        log.info("Deposited {} to walletId={}, balance={}", amount, walletId, saved.getCurrentBalance());
        return saved;
    }

    @Override
    @Transactional
    public Wallet payMoney(int walletId, double amount, int orderId, String remarks) {
        if (amount <= 0) throw new WalletException.InvalidAmountException("Amount must be positive");
        Wallet wallet = getById(walletId);

        if (wallet.getCurrentBalance() < amount) {
            throw new WalletException.InsufficientBalanceException(
                String.format("Insufficient balance. Required: %.2f, Available: %.2f",
                    amount, wallet.getCurrentBalance()));
        }

        wallet.setCurrentBalance(wallet.getCurrentBalance() - amount);

        Statement statement = Statement.builder()
            .transactionType(Statement.TransactionType.WITHDRAW)
            .amount(amount)
            .dateTime(LocalDateTime.now())
            .orderId(orderId)
            .transactionRemarks(remarks != null ? remarks : "Order payment #" + orderId)
            .wallet(wallet)
            .build();

        wallet.getStatements().add(statement);
        Wallet saved = walletRepository.save(wallet);
        log.info("Deducted {} from walletId={} for orderId={}, balance={}",
            amount, walletId, orderId, saved.getCurrentBalance());
        return saved;
    }

    @Override
    public Wallet getById(int walletId) {
        return walletRepository.findById(walletId)
            .orElseThrow(() -> new WalletException.WalletNotFoundException(
                "Wallet not found: " + walletId));
    }

    @Override
    public Wallet getByUserId(int userId) {
        return walletRepository.findByUserId(userId)
            .orElseThrow(() -> new WalletException.WalletNotFoundException(
                "Wallet not found for userId: " + userId));
    }

    @Override
    public List<Statement> getStatementsById(int walletId) {
        return statementsRepository.findByWalletWalletId(walletId);
    }

    @Override
    public List<Statement> getStatements() {
        return statementsRepository.findAll();
    }

    @Override
    @Transactional
    public void deleteById(int walletId) {
        if (!walletRepository.existsById(walletId)) {
            throw new WalletException.WalletNotFoundException("Wallet not found: " + walletId);
        }
        walletRepository.deleteById(walletId);
        log.info("Wallet deleted: {}", walletId);
    }

    @Override
    public double getBalance(int walletId) {
        return getById(walletId).getCurrentBalance();
    }
}
