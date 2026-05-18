package com.booknest.wallet;

import com.booknest.wallet.entity.Statement;
import com.booknest.wallet.entity.Wallet;
import com.booknest.wallet.exception.WalletException;
import com.booknest.wallet.repository.StatementsRepository;
import com.booknest.wallet.repository.WalletRepository;
import com.booknest.wallet.service.WalletServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

    @Mock WalletRepository walletRepository;
    @Mock StatementsRepository statementsRepository;
    @InjectMocks WalletServiceImpl walletService;

    private Wallet mockWallet;

    @BeforeEach
    void setUp() {
        mockWallet = Wallet.builder()
            .walletId(1).userId(10).currentBalance(500.0)
            .statements(new ArrayList<>()).build();
    }

    // ─── Get Wallets ─────────────────────────────────────────────────

    @Test
    void getWallets_returnsList() {
        when(walletRepository.findAll()).thenReturn(List.of(mockWallet));
        List<Wallet> result = walletService.getWallets();
        assertThat(result).hasSize(1);
    }

    @Test
    void getWallets_emptyList() {
        when(walletRepository.findAll()).thenReturn(List.of());
        assertThat(walletService.getWallets()).isEmpty();
    }

    // ─── Add Wallet ──────────────────────────────────────────────────

    @Test
    void addWallet_success() {
        when(walletRepository.existsByUserId(10)).thenReturn(false);
        when(walletRepository.save(any())).thenReturn(mockWallet);
        Wallet result = walletService.addWallet(10);
        assertThat(result.getUserId()).isEqualTo(10);
    }

    @Test
    void addWallet_alreadyExists_throws() {
        when(walletRepository.existsByUserId(10)).thenReturn(true);
        assertThatThrownBy(() -> walletService.addWallet(10))
            .isInstanceOf(WalletException.WalletAlreadyExistsException.class);
    }

    // ─── Add Money ───────────────────────────────────────────────────

    @Test
    void addMoney_success() {
        when(walletRepository.findById(1)).thenReturn(Optional.of(mockWallet));
        when(walletRepository.save(any())).thenReturn(mockWallet);
        walletService.addMoney(1, 200.0, "Top up");
        assertThat(mockWallet.getCurrentBalance()).isEqualTo(700.0);
        assertThat(mockWallet.getStatements()).hasSize(1);
    }

    @Test
    void addMoney_nullRemarks_usesDefault() {
        when(walletRepository.findById(1)).thenReturn(Optional.of(mockWallet));
        when(walletRepository.save(any())).thenReturn(mockWallet);
        walletService.addMoney(1, 100.0, null);
        assertThat(mockWallet.getStatements().get(0).getTransactionRemarks()).isEqualTo("Wallet top-up");
    }

    @Test
    void addMoney_negativeAmount_throws() {
        assertThatThrownBy(() -> walletService.addMoney(1, -50.0, "bad"))
            .isInstanceOf(WalletException.InvalidAmountException.class);
    }

    @Test
    void addMoney_zeroAmount_throws() {
        assertThatThrownBy(() -> walletService.addMoney(1, 0.0, "zero"))
            .isInstanceOf(WalletException.InvalidAmountException.class);
    }

    // ─── Pay Money ───────────────────────────────────────────────────

    @Test
    void payMoney_success() {
        when(walletRepository.findById(1)).thenReturn(Optional.of(mockWallet));
        when(walletRepository.save(any())).thenReturn(mockWallet);
        walletService.payMoney(1, 100.0, 42, "Order payment");
        assertThat(mockWallet.getCurrentBalance()).isEqualTo(400.0);
        assertThat(mockWallet.getStatements()).hasSize(1);
        assertThat(mockWallet.getStatements().get(0).getTransactionType())
            .isEqualTo(Statement.TransactionType.WITHDRAW);
    }

    @Test
    void payMoney_nullRemarks_usesDefault() {
        when(walletRepository.findById(1)).thenReturn(Optional.of(mockWallet));
        when(walletRepository.save(any())).thenReturn(mockWallet);
        walletService.payMoney(1, 50.0, 10, null);
        assertThat(mockWallet.getStatements().get(0).getTransactionRemarks())
            .isEqualTo("Order payment #10");
    }

    @Test
    void payMoney_insufficientBalance_throws() {
        when(walletRepository.findById(1)).thenReturn(Optional.of(mockWallet));
        assertThatThrownBy(() -> walletService.payMoney(1, 1000.0, 1, ""))
            .isInstanceOf(WalletException.InsufficientBalanceException.class);
    }

    @Test
    void payMoney_negativeAmount_throws() {
        assertThatThrownBy(() -> walletService.payMoney(1, -10.0, 1, "bad"))
            .isInstanceOf(WalletException.InvalidAmountException.class);
    }

    @Test
    void payMoney_zeroAmount_throws() {
        assertThatThrownBy(() -> walletService.payMoney(1, 0.0, 1, "zero"))
            .isInstanceOf(WalletException.InvalidAmountException.class);
    }

    @Test
    void payMoney_exactBalance_success() {
        when(walletRepository.findById(1)).thenReturn(Optional.of(mockWallet));
        when(walletRepository.save(any())).thenReturn(mockWallet);
        walletService.payMoney(1, 500.0, 99, "Full balance");
        assertThat(mockWallet.getCurrentBalance()).isEqualTo(0.0);
    }

    // ─── Get By Id ───────────────────────────────────────────────────

    @Test
    void getById_success() {
        when(walletRepository.findById(1)).thenReturn(Optional.of(mockWallet));
        Wallet result = walletService.getById(1);
        assertThat(result.getWalletId()).isEqualTo(1);
    }

    @Test
    void getById_notFound_throws() {
        when(walletRepository.findById(99)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> walletService.getById(99))
            .isInstanceOf(WalletException.WalletNotFoundException.class);
    }

    // ─── Get By User Id ──────────────────────────────────────────────

    @Test
    void getByUserId_success() {
        when(walletRepository.findByUserId(10)).thenReturn(Optional.of(mockWallet));
        Wallet result = walletService.getByUserId(10);
        assertThat(result.getUserId()).isEqualTo(10);
    }

    @Test
    void getByUserId_notFound_throws() {
        when(walletRepository.findByUserId(99)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> walletService.getByUserId(99))
            .isInstanceOf(WalletException.WalletNotFoundException.class);
    }

    // ─── Statements ──────────────────────────────────────────────────

    @Test
    void getStatementsById_returnsList() {
        Statement stmt = Statement.builder().statementId(1)
            .transactionType(Statement.TransactionType.DEPOSIT).amount(100.0).build();
        when(statementsRepository.findByWalletWalletId(1)).thenReturn(List.of(stmt));
        List<Statement> result = walletService.getStatementsById(1);
        assertThat(result).hasSize(1);
    }

    @Test
    void getStatementsById_emptyList() {
        when(statementsRepository.findByWalletWalletId(99)).thenReturn(List.of());
        assertThat(walletService.getStatementsById(99)).isEmpty();
    }

    @Test
    void getStatements_returnsList() {
        when(statementsRepository.findAll()).thenReturn(List.of(
            Statement.builder().statementId(1).amount(100).build()));
        assertThat(walletService.getStatements()).hasSize(1);
    }

    // ─── Delete ──────────────────────────────────────────────────────

    @Test
    void deleteById_success() {
        when(walletRepository.existsById(1)).thenReturn(true);
        walletService.deleteById(1);
        verify(walletRepository).deleteById(1);
    }

    @Test
    void deleteById_notFound_throws() {
        when(walletRepository.existsById(99)).thenReturn(false);
        assertThatThrownBy(() -> walletService.deleteById(99))
            .isInstanceOf(WalletException.WalletNotFoundException.class);
    }

    // ─── Get Balance ─────────────────────────────────────────────────

    @Test
    void getBalance_success() {
        when(walletRepository.findById(1)).thenReturn(Optional.of(mockWallet));
        double balance = walletService.getBalance(1);
        assertThat(balance).isEqualTo(500.0);
    }

    @Test
    void getBalance_notFound_throws() {
        when(walletRepository.findById(99)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> walletService.getBalance(99))
            .isInstanceOf(WalletException.WalletNotFoundException.class);
    }
}
