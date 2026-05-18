package com.booknest.wallet.repository;

import com.booknest.wallet.entity.Statement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StatementsRepository extends JpaRepository<Statement, Integer> {
    Optional<Statement> findByStatementId(int statementId);
    List<Statement> findByWalletWalletId(int walletId);
    List<Statement> findByTransactionType(Statement.TransactionType type);
    List<Statement> findByOrderId(int orderId);
}
