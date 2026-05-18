package com.booknest.order.service;

import com.booknest.order.dto.request.CreatePaymentOrderRequest;
import com.booknest.order.dto.request.VerifyPaymentRequest;
import com.booknest.order.dto.response.RazorpayOrderResponse;
import com.booknest.order.entity.Order;

public interface RazorpayService {

    /** Creates a Razorpay order on Razorpay's servers and returns the data the JS SDK needs. */
    RazorpayOrderResponse createPaymentOrder(CreatePaymentOrderRequest request);

    /**
     * Verifies the HMAC-SHA256 signature returned by Razorpay's checkout, and on success
     * materialises a BookNest Order with payment-mode RAZORPAY and status CONFIRMED.
     *
     * @throws com.booknest.order.exception.OrderException.PaymentVerificationException
     *         if the signature is invalid.
     */
    Order verifyAndPlaceOrder(VerifyPaymentRequest request);
}
