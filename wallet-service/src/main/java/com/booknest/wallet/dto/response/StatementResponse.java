package com.booknest.wallet.dto.response;

import com.booknest.wallet.entity.Statement;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StatementResponse {
    private int statementId;
    private String transactionType;
    private double amount;
    private LocalDateTime dateTime;
    private int orderId;
    private String transactionRemarks;

    public static StatementResponse from(Statement s) {
        return StatementResponse.builder()
            .statementId(s.getStatementId())
            .transactionType(s.getTransactionType().name())
            .amount(s.getAmount())
            .dateTime(s.getDateTime())
            .orderId(s.getOrderId())
            .transactionRemarks(s.getTransactionRemarks())
            .build();
    }
}
