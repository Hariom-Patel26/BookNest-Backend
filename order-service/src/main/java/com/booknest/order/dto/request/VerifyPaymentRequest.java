package com.booknest.order.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Payload returned by the Razorpay checkout JS callback.
 * Server verifies the HMAC-SHA256 signature, then materialises the order.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VerifyPaymentRequest {

    @NotBlank
    private String razorpayOrderId;

    @NotBlank
    private String razorpayPaymentId;

    @NotBlank
    private String razorpaySignature;

    /** BookNest user placing the order — kept on the request so we don't trust JWT alone. */
    @NotNull
    private Integer userId;

    @NotNull
    private Double amount;

    private AddressRequest address;
    private List<OrderItemRequest> items;
}
