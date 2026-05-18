package com.booknest.order.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlaceOrderRequest {
    @NotNull private Integer userId;
    @NotNull private String paymentMode;   // CASH_ON_DELIVERY | ONLINE_WALLET
    private AddressRequest address;
    private List<OrderItemRequest> items;
    private double totalAmount;
}
