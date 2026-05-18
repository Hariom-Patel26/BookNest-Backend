package com.booknest.wallet.dto.response;

import com.booknest.wallet.entity.Statement;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class StatementResponseTest {

    @Test
    void from_mapsStatementToResponse() {
        Statement stmt = Statement.builder()
                .statementId(1)
                .transactionType(Statement.TransactionType.WITHDRAW)
                .amount(250.0)
                .dateTime(LocalDateTime.of(2026, 5, 15, 10, 30))
                .orderId(42)
                .transactionRemarks("Payment for order")
                .build();

        StatementResponse response = StatementResponse.from(stmt);

        assertThat(response.getStatementId()).isEqualTo(1);
        assertThat(response.getTransactionType()).isEqualTo("WITHDRAW");
        assertThat(response.getAmount()).isEqualTo(250.0);
        assertThat(response.getDateTime()).isEqualTo(LocalDateTime.of(2026, 5, 15, 10, 30));
        assertThat(response.getOrderId()).isEqualTo(42);
        assertThat(response.getTransactionRemarks()).isEqualTo("Payment for order");
    }

    @Test
    void from_depositType_mapsCorrectly() {
        Statement stmt = Statement.builder()
                .statementId(2)
                .transactionType(Statement.TransactionType.DEPOSIT)
                .amount(100.0)
                .dateTime(LocalDateTime.now())
                .orderId(0)
                .transactionRemarks("Top up")
                .build();

        StatementResponse response = StatementResponse.from(stmt);
        assertThat(response.getTransactionType()).isEqualTo("DEPOSIT");
    }
}
