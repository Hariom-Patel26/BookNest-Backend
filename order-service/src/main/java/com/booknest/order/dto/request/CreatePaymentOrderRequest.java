package com.booknest.order.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Request to create a Razorpay order on the gateway side.
 * The actual BookNest order is only persisted after payment is verified
 * via {@link VerifyPaymentRequest}.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreatePaymentOrderRequest {

    @NotNull
    private Integer userId;

    /** Amount in rupees (will be converted to paise internally). */
    @NotNull
    @Positive
    private Double amount;

    /** Optional shipping address — captured here so we can reuse it in /verify. */
    private AddressRequest address;

    /** Items the user is paying for — used to materialise the Order on success. */
    private List<OrderItemRequest> items;

    /** Optional client-supplied receipt id; if blank we auto-generate one. */
    private String receipt;
}
