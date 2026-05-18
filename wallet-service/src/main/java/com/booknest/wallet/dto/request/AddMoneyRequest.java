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
public class AddMoneyRequest {
    @NotNull
    @DecimalMin(value = "1.0", message = "Minimum deposit is 1.0")
    private Double amount;
    private String remarks;
}
