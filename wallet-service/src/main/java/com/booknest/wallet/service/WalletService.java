package com.booknest.wallet.service;

import com.booknest.wallet.entity.Statement;
import com.booknest.wallet.entity.Wallet;

import java.util.List;

public interface WalletService {
    List<Wallet> getWallets();
    Wallet addWallet(int userId);
    Wallet addMoney(int walletId, double amount, String remarks);
    Wallet payMoney(int walletId, double amount, int orderId, String remarks);
    Wallet getById(int walletId);
    Wallet getByUserId(int userId);
    List<Statement> getStatementsById(int walletId);
    List<Statement> getStatements();
    void deleteById(int walletId);
    double getBalance(int walletId);
}
