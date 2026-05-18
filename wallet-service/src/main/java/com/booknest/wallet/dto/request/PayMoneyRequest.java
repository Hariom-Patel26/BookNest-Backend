package com.booknest.wallet.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PayMoneyRequest {
    @NotNull
    @DecimalMin(value = "0.01")
    private Double amount;
    private int orderId;
    private String remarks;
}
