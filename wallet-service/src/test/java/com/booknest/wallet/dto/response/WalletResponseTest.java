package com.booknest.wallet.dto.response;

import com.booknest.wallet.entity.Statement;
import com.booknest.wallet.entity.Wallet;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WalletResponseTest {

    @Test
    void from_mapsWalletWithStatements() {
        Statement stmt = Statement.builder()
                .statementId(1)
                .transactionType(Statement.TransactionType.DEPOSIT)
                .amount(100.0)
                .dateTime(LocalDateTime.now())
                .orderId(0)
                .transactionRemarks("Top up")
                .build();

        Wallet wallet = Wallet.builder()
                .walletId(1).userId(10).currentBalance(500.0)
                .statements(new ArrayList<>(List.of(stmt)))
                .build();

        WalletResponse response = WalletResponse.from(wallet);

        assertThat(response.getWalletId()).isEqualTo(1);
        assertThat(response.getUserId()).isEqualTo(10);
        assertThat(response.getCurrentBalance()).isEqualTo(500.0);
        assertThat(response.getStatements()).hasSize(1);
        assertThat(response.getStatements().get(0).getTransactionType()).isEqualTo("DEPOSIT");
    }

    @Test
    void from_nullStatements_returnsEmptyList() {
        Wallet wallet = Wallet.builder()
                .walletId(1).userId(10).currentBalance(100.0)
                .statements(null)
                .build();

        WalletResponse response = WalletResponse.from(wallet);
        assertThat(response.getStatements()).isEmpty();
    }

    @Test
    void fromWithoutStatements_returnsEmptyStatements() {
        Wallet wallet = Wallet.builder()
                .walletId(1).userId(10).currentBalance(500.0)
                .statements(new ArrayList<>())
                .build();

        WalletResponse response = WalletResponse.fromWithoutStatements(wallet);

        assertThat(response.getWalletId()).isEqualTo(1);
        assertThat(response.getUserId()).isEqualTo(10);
        assertThat(response.getCurrentBalance()).isEqualTo(500.0);
        assertThat(response.getStatements()).isEmpty();
    }
}
