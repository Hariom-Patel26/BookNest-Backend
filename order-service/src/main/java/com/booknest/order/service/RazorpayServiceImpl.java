package com.booknest.order.service;

import com.booknest.order.config.RazorpayConfig;
import com.booknest.order.dto.request.AddressRequest;
import com.booknest.order.dto.request.CreatePaymentOrderRequest;
import com.booknest.order.dto.request.OrderItemRequest;
import com.booknest.order.dto.request.VerifyPaymentRequest;
import com.booknest.order.dto.response.RazorpayOrderResponse;
import com.booknest.order.entity.Address;
import com.booknest.order.entity.Order;
import com.booknest.order.entity.OrderItem;
import com.booknest.order.exception.OrderException;
import com.booknest.order.repository.OrderRepository;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.booknest.order.client.BookClient;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class RazorpayServiceImpl implements RazorpayService {

    private static final String HMAC_SHA256 = "HmacSHA256";

    private final RazorpayClient razorpayClient;
    private final RazorpayConfig razorpayConfig;
    private final OrderRepository orderRepository;
    private final NotificationPublisher notificationPublisher;
    private final BookClient bookClient;

    // ────────────────────────────────────────────────────────────────────────
    // Step 1 – Create a Razorpay order so the JS SDK can open the checkout.
    // ────────────────────────────────────────────────────────────────────────
    @Override
    public RazorpayOrderResponse createPaymentOrder(CreatePaymentOrderRequest request) {
        long amountInPaise = Math.round(request.getAmount() * 100.0);
        String receipt = (request.getReceipt() == null || request.getReceipt().isBlank())
            ? "rcpt_" + UUID.randomUUID().toString().substring(0, 12)
            : request.getReceipt();

        JSONObject payload = new JSONObject();
        payload.put("amount", amountInPaise);
        payload.put("currency", razorpayConfig.getCurrency());
        payload.put("receipt", receipt);
        payload.put("payment_capture", 1); // auto-capture

        try {
            com.razorpay.Order rzpOrder = razorpayClient.orders.create(payload);
            log.info("Razorpay order created: id={}, amount={} paise, userId={}",
                rzpOrder.get("id").toString(), amountInPaise, request.getUserId());

            return RazorpayOrderResponse.builder()
                .razorpayOrderId(rzpOrder.get("id").toString())
                .currency(rzpOrder.get("currency").toString())
                .amount(((Number) rzpOrder.get("amount")).longValue())
                .receipt(receipt)
                .keyId(razorpayConfig.getKeyId())
                .status(rzpOrder.get("status").toString())
                .build();
        } catch (RazorpayException e) {
            log.error("Razorpay order creation failed: {}", e.getMessage());
            throw new OrderException.PaymentFailedException(
                "Unable to create Razorpay order: " + e.getMessage());
        }
    }

    // ────────────────────────────────────────────────────────────────────────
    // Step 2 – Verify HMAC-SHA256 signature, then materialise the BookNest order.
    // ────────────────────────────────────────────────────────────────────────
    @Override
    @Transactional
    public Order verifyAndPlaceOrder(VerifyPaymentRequest request) {
        boolean valid = verifySignature(
            request.getRazorpayOrderId(),
            request.getRazorpayPaymentId(),
            request.getRazorpaySignature());

        if (!valid) {
            log.warn("Invalid Razorpay signature for orderId={} paymentId={}",
                request.getRazorpayOrderId(), request.getRazorpayPaymentId());
            throw new OrderException.PaymentVerificationException(
                "Razorpay signature verification failed");
        }

        Address address = buildAddress(request);
        List<OrderItem> orderItems = buildItems(request.getItems());

        // Update stock in book-service
        for (OrderItem item : orderItems) {
            if (item.getItemType() == com.booknest.order.entity.ItemType.MYSTERY_BOX) {
                // Decrement 1 from each of the books in the box
                for (Integer bookId : item.getBoxBookIds()) {
                    bookClient.decrementStock(bookId, 1);
                }
            } else {
                bookClient.decrementStock(item.getBookId(), item.getQuantity());
            }
        }

        Order order = Order.builder()
            .userId(request.getUserId())
            .orderDate(LocalDate.now())
            .amountPaid(request.getAmount())
            .modeOfPayment(Order.PaymentMode.RAZORPAY)
            .orderStatus(Order.OrderStatus.CONFIRMED)
            .shippingAddress(address)
            .razorpayOrderId(request.getRazorpayOrderId())
            .razorpayPaymentId(request.getRazorpayPaymentId())
            .razorpaySignature(request.getRazorpaySignature())
            .items(new ArrayList<>())
            .build();

        Order saved = orderRepository.save(order);
        orderItems.forEach(i -> i.setOrder(saved));
        saved.getItems().addAll(orderItems);
        Order result = orderRepository.save(saved);

        log.info("Razorpay order placed: orderId={}, userId={}, amount={}, rzpPaymentId={}",
            result.getOrderId(), result.getUserId(), result.getAmountPaid(), result.getRazorpayPaymentId());

        // Async notification — never blocks the flow.
        notificationPublisher.publishSafe(
            request.getUserId(),
            "PAYMENT_SUCCESS",
            "Payment of ₹" + request.getAmount() + " received for order #" + result.getOrderId());
        notificationPublisher.publishSafe(
            request.getUserId(),
            "ORDER_CONFIRMED",
            "Your order #" + result.getOrderId() + " has been confirmed.");

        return result;
    }

    // ────────────────────────────────────────────────────────────────────────
    // HMAC-SHA256 signature verification
    // signature = HMACSHA256(razorpay_order_id + "|" + razorpay_payment_id, key_secret)
    // ────────────────────────────────────────────────────────────────────────
    private boolean verifySignature(String orderId, String paymentId, String providedSignature) {
        try {
            String secret = razorpayConfig.getKeySecret();
            if (secret == null || secret.isBlank()) {
                throw new OrderException.PaymentFailedException(
                    "Razorpay secret is not configured on the server");
            }
            String payload = orderId + "|" + paymentId;
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
            byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            String expected = HexFormat.of().formatHex(hash);
            return constantTimeEquals(expected, providedSignature);
        } catch (Exception e) {
            log.error("Signature verification error: {}", e.getMessage());
            return false;
        }
    }

    /** Constant-time string comparison – avoids timing attacks. */
    private boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null || a.length() != b.length()) return false;
        int result = 0;
        for (int i = 0; i < a.length(); i++) {
            result |= a.charAt(i) ^ b.charAt(i);
        }
        return result == 0;
    }

    // ─── Helpers (mirrors OrderServiceImpl pattern) ─────────────────────────

    private Address buildAddress(VerifyPaymentRequest request) {
        if (request.getAddress() == null) return null;
        AddressRequest a = request.getAddress();
        return Address.builder()
            .customerId(request.getUserId())
            .fullName(a.getFullName())
            .mobileNumber(a.getMobileNumber())
            .flatNumber(a.getFlatNumber())
            .city(a.getCity())
            .state(a.getState())
            .pincode(a.getPincode())
            .build();
    }

    private List<OrderItem> buildItems(List<OrderItemRequest> items) {
        if (items == null) return new ArrayList<>();
        return items.stream()
            .map(i -> OrderItem.builder()
                .bookId(i.getBookId())
                .bookTitle(i.getBookTitle())
                .price(i.getPrice())
                .quantity(i.getQuantity())
                .itemType(i.getItemType() != null ? i.getItemType() : com.booknest.order.entity.ItemType.BOOK)
                .boxBookIds(i.getBoxBookIds() != null ? i.getBoxBookIds() : new ArrayList<>())
                .build())
            .toList();
    }
}
