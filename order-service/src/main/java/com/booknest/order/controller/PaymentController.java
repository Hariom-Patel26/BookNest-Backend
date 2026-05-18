package com.booknest.order.controller;

import com.booknest.order.dto.request.CreatePaymentOrderRequest;
import com.booknest.order.dto.request.VerifyPaymentRequest;
import com.booknest.order.dto.response.OrderResponse;
import com.booknest.order.dto.response.RazorpayOrderResponse;
import com.booknest.order.service.RazorpayService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Razorpay payment endpoints. Mounted under /api/v1/orders/payment so they share
 * the gateway's existing /api/v1/orders/** route — no gateway change needed.
 */
@RestController
@RequestMapping("/api/v1/orders/payment")
@RequiredArgsConstructor
@Tag(name = "Razorpay Payments",
     description = "Create a Razorpay order, then verify the signature returned by checkout.")
public class PaymentController {

    private final RazorpayService razorpayService;

    @Operation(summary = "Create a Razorpay order",
        description = "Returns the Razorpay order id, public key and amount the frontend "
                    + "needs to open the Razorpay checkout widget.")
    @PostMapping("/create-razorpay-order")
    public ResponseEntity<RazorpayOrderResponse> create(
            @Valid @RequestBody CreatePaymentOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(razorpayService.createPaymentOrder(request));
    }

    @Operation(summary = "Verify Razorpay payment & place order",
        description = "Verifies the HMAC-SHA256 signature returned by the Razorpay checkout. "
                    + "On success, persists a CONFIRMED order with paymentMode = RAZORPAY. "
                    + "On failure, returns 400 and no order is created.")
    @PostMapping("/verify")
    public ResponseEntity<OrderResponse> verify(
            @Valid @RequestBody VerifyPaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(OrderResponse.from(razorpayService.verifyAndPlaceOrder(request)));
    }
}
