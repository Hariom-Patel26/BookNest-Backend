package com.booknest.wallet.dto.response;

import com.booknest.wallet.entity.Wallet;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WalletResponse {
    private int walletId;
    private int userId;
    private double currentBalance;
    private List<StatementResponse> statements;

    public static WalletResponse from(Wallet w) {
        return WalletResponse.builder()
            .walletId(w.getWalletId())
            .userId(w.getUserId())
            .currentBalance(w.getCurrentBalance())
            .statements(w.getStatements() == null ? List.of() :
                w.getStatements().stream().map(StatementResponse::from).toList())
            .build();
    }

    public static WalletResponse fromWithoutStatements(Wallet w) {
        return WalletResponse.builder()
            .walletId(w.getWalletId())
            .userId(w.getUserId())
            .currentBalance(w.getCurrentBalance())
            .statements(List.of())
            .build();
    }
}
