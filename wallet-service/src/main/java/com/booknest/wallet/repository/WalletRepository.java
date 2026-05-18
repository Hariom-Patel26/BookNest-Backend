package com.booknest.wallet.repository;

import com.booknest.wallet.entity.Wallet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WalletRepository extends JpaRepository<Wallet, Integer> {
    Optional<Wallet> findByUserId(int userId);
    List<Wallet> findAll();
    void deleteByWalletId(int walletId);
    boolean existsByUserId(int userId);
}
