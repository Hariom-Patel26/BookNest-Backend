package com.booknest.wallet.controller;

import com.booknest.wallet.config.RazorpayConfig;
import com.booknest.wallet.dto.request.RazorpayOrderRequest;
import com.booknest.wallet.dto.request.RazorpayVerifyRequest;
import com.booknest.wallet.dto.response.WalletResponse;
import com.booknest.wallet.service.WalletService;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Razorpay integration for secure wallet top-ups.
 *
 * Flow:
 *   1. Frontend calls POST /create-order with the desired amount.
 *   2. Backend creates a Razorpay Order and returns order_id + key_id.
 *   3. Frontend opens Razorpay Checkout with that order_id.
 *   4. On success, Razorpay returns payment_id + signature to the frontend.
 *   5. Frontend calls POST /verify-payment with all three fields.
 *   6. Backend verifies the HMAC-SHA256 signature and credits the wallet.
 */
@RestController
@RequestMapping("/api/v1/wallet/{walletId}/razorpay")
@RequiredArgsConstructor
@Slf4j
public class RazorpayController {

    private final RazorpayClient razorpayClient;
    private final RazorpayConfig razorpayConfig;
    private final WalletService walletService;

    private static final String AMOUNT = "amount";
    private static final String CURRENCY = "currency";
    private static final String MESSAGE = "message";

    /**
     * Step 1 — Create a Razorpay Order for the given top-up amount.
     * Returns the order ID and the publishable key that the frontend needs.
     */
    @PostMapping("/create-order")
    public ResponseEntity<Map<String, Object>> createOrder(
            @PathVariable int walletId,
            @Valid @RequestBody RazorpayOrderRequest request) {

        // Make sure the wallet exists before creating an order
        walletService.getById(walletId);

        try {
            JSONObject options = new JSONObject();
            // Razorpay expects amount in paise (smallest currency unit)
            options.put(AMOUNT, (int) (request.getAmount() * 100));
            options.put(CURRENCY, "INR");
            options.put("receipt", "wallet_topup_" + walletId + "_" + System.currentTimeMillis());
            options.put("payment_capture", 1); // auto-capture

            Order order = razorpayClient.orders.create(options);

            log.info("Razorpay order created: {} for walletId={} amount={}",
                    order.get("id"), walletId, request.getAmount());

            return ResponseEntity.ok(Map.<String, Object>of(
                "orderId",    order.get("id"),
                AMOUNT,       order.get(AMOUNT),
                CURRENCY,     order.get(CURRENCY),
                "keyId",      razorpayConfig.getKeyId()
            ));
        } catch (RazorpayException e) {
            log.error("Failed to create Razorpay order for walletId={}: {}", walletId, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(MESSAGE, "Failed to create payment order: " + e.getMessage()));
        }
    }

    /**
     * Step 2 — Verify the Razorpay payment signature and credit the wallet.
     * This ensures money was actually received before updating the balance.
     */
    @PostMapping("/verify-payment")
    public ResponseEntity<Object> verifyPayment(
            @PathVariable int walletId,
            @Valid @RequestBody RazorpayVerifyRequest request) {
        try {
            // Build the attributes map Razorpay expects for signature verification
            JSONObject attributes = new JSONObject();
            attributes.put("razorpay_order_id", request.getRazorpayOrderId());
            attributes.put("razorpay_payment_id", request.getRazorpayPaymentId());
            attributes.put("razorpay_signature", request.getRazorpaySignature());

            boolean isValid = Utils.verifyPaymentSignature(attributes, razorpayConfig.getKeySecret());

            if (!isValid) {
                log.warn("Invalid Razorpay signature for walletId={}, orderId={}",
                        walletId, request.getRazorpayOrderId());
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of(MESSAGE, "Payment verification failed — invalid signature"));
            }

            // Fetch the order from Razorpay to get the verified amount
            Order order = razorpayClient.orders.fetch(request.getRazorpayOrderId());
            // Amount is in paise, convert back to rupees
            Object amountObj = order.get(AMOUNT);
            double amountInRupees = ((Number) amountObj).doubleValue() / 100.0;

            // Now safely credit the wallet
            var wallet = walletService.addMoney(
                    walletId,
                    amountInRupees,
                    "Razorpay top-up | Payment: " + request.getRazorpayPaymentId()
            );

            log.info("Wallet {} credited with ₹{} via Razorpay payment {}",
                    walletId, amountInRupees, request.getRazorpayPaymentId());

            return ResponseEntity.ok(WalletResponse.fromWithoutStatements(wallet));

        } catch (RazorpayException e) {
            log.error("Razorpay verification error for walletId={}: {}", walletId, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(MESSAGE, "Payment verification error: " + e.getMessage()));
        }
    }
}
