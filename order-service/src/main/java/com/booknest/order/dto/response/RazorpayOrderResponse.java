package com.booknest.order.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response handed to the frontend after creating a Razorpay order.
 * The frontend uses these fields to open the Razorpay checkout widget.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RazorpayOrderResponse {
    private String razorpayOrderId;
    private String currency;
    private Long amount;        // in paise
    private String receipt;
    private String keyId;       // public key for the JS SDK
    private String status;
}
