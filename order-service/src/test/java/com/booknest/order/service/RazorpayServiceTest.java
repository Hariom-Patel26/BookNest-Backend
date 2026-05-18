package com.booknest.order.service;

import com.booknest.order.client.BookClient;
import com.booknest.order.config.RazorpayConfig;
import com.booknest.order.dto.request.AddressRequest;
import com.booknest.order.dto.request.CreatePaymentOrderRequest;
import com.booknest.order.dto.request.OrderItemRequest;
import com.booknest.order.dto.request.VerifyPaymentRequest;
import com.booknest.order.dto.response.RazorpayOrderResponse;
import com.booknest.order.entity.ItemType;
import com.booknest.order.entity.Order;
import com.booknest.order.exception.OrderException;
import com.booknest.order.repository.OrderRepository;
import com.razorpay.OrderClient;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RazorpayServiceTest {

    @Mock private RazorpayClient razorpayClient;
    @Mock private RazorpayConfig razorpayConfig;
    @Mock private OrderRepository orderRepository;
    @Mock private NotificationPublisher notificationPublisher;
    @Mock private BookClient bookClient;
    @Mock private OrderClient orderClient;

    @InjectMocks private RazorpayServiceImpl razorpayService;

    private static final String SECRET = "test_secret_key";
    private static final String ORDER_ID = "order_abc123";
    private static final String PAYMENT_ID = "pay_xyz789";

    @BeforeEach
    void setUp() {
        // RazorpayClient.orders is a public field — inject the mock OrderClient
        ReflectionTestUtils.setField(razorpayClient, "orders", orderClient);
    }

    /** Compute a valid HMAC-SHA256 signature for testing. */
    private String computeSignature(String orderId, String paymentId) throws Exception {
        String payload = orderId + "|" + paymentId;
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(hash);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // createPaymentOrder
    // ═══════════════════════════════════════════════════════════════════════════

    @Nested
    class CreatePaymentOrderTests {

        @Test
        void givenValidRequest_whenCreatePaymentOrder_thenReturnRazorpayOrderResponse() throws Exception {
            // Given
            CreatePaymentOrderRequest request = CreatePaymentOrderRequest.builder()
                    .userId(10).amount(499.0).receipt("rcpt_custom").build();

            when(razorpayConfig.getCurrency()).thenReturn("INR");
            when(razorpayConfig.getKeyId()).thenReturn("rzp_test_123");

            JSONObject rzpJson = new JSONObject();
            rzpJson.put("id", "order_123abc");
            rzpJson.put("currency", "INR");
            rzpJson.put("amount", 49900L);
            rzpJson.put("status", "created");
            com.razorpay.Order rzpOrder = new com.razorpay.Order(rzpJson);
            when(orderClient.create(any(JSONObject.class))).thenReturn(rzpOrder);

            // When
            RazorpayOrderResponse response = razorpayService.createPaymentOrder(request);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getRazorpayOrderId()).isEqualTo("order_123abc");
            assertThat(response.getCurrency()).isEqualTo("INR");
            assertThat(response.getAmount()).isEqualTo(49900L);
            assertThat(response.getReceipt()).isEqualTo("rcpt_custom");
            assertThat(response.getKeyId()).isEqualTo("rzp_test_123");
        }

        @Test
        void givenBlankReceipt_whenCreatePaymentOrder_thenAutoGenerateReceipt() throws Exception {
            // Given — null receipt triggers auto-generation
            CreatePaymentOrderRequest request = CreatePaymentOrderRequest.builder()
                    .userId(10).amount(100.0).receipt(null).build();

            when(razorpayConfig.getCurrency()).thenReturn("INR");
            when(razorpayConfig.getKeyId()).thenReturn("rzp_test_123");

            JSONObject rzpJson = new JSONObject();
            rzpJson.put("id", "order_auto");
            rzpJson.put("currency", "INR");
            rzpJson.put("amount", 10000L);
            rzpJson.put("status", "created");
            com.razorpay.Order rzpOrder = new com.razorpay.Order(rzpJson);
            when(orderClient.create(any(JSONObject.class))).thenReturn(rzpOrder);

            // When
            RazorpayOrderResponse response = razorpayService.createPaymentOrder(request);

            // Then — receipt should start with "rcpt_"
            assertThat(response.getReceipt()).startsWith("rcpt_");
        }

        @Test
        void givenRazorpayException_whenCreatePaymentOrder_thenThrowPaymentFailed() throws Exception {
            // Given
            CreatePaymentOrderRequest request = CreatePaymentOrderRequest.builder()
                    .userId(10).amount(100.0).build();

            when(razorpayConfig.getCurrency()).thenReturn("INR");
            when(orderClient.create(any(JSONObject.class)))
                    .thenThrow(new RazorpayException("Gateway error"));

            // When & Then
            assertThatThrownBy(() -> razorpayService.createPaymentOrder(request))
                    .isInstanceOf(OrderException.PaymentFailedException.class)
                    .hasMessageContaining("Unable to create Razorpay order");
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // verifyAndPlaceOrder
    // ═══════════════════════════════════════════════════════════════════════════

    @Nested
    class VerifyAndPlaceOrderTests {

        @Test
        void givenInvalidSignature_whenVerifyAndPlaceOrder_thenThrowVerificationException() {
            // Given
            when(razorpayConfig.getKeySecret()).thenReturn(SECRET);
            VerifyPaymentRequest request = VerifyPaymentRequest.builder()
                    .razorpayOrderId(ORDER_ID).razorpayPaymentId(PAYMENT_ID)
                    .razorpaySignature("invalid_sig_xxx")
                    .userId(10).amount(499.0).build();

            // When & Then
            assertThatThrownBy(() -> razorpayService.verifyAndPlaceOrder(request))
                    .isInstanceOf(OrderException.PaymentVerificationException.class)
                    .hasMessageContaining("Razorpay signature verification failed");
        }

        @Test
        void givenValidSignatureWithBookItems_whenVerifyAndPlaceOrder_thenCreateOrder() throws Exception {
            // Given
            String validSig = computeSignature(ORDER_ID, PAYMENT_ID);
            when(razorpayConfig.getKeySecret()).thenReturn(SECRET);
            when(bookClient.decrementStock(anyInt(), anyInt())).thenReturn(Map.of());

            Order savedOrder = Order.builder()
                    .orderId(1).userId(10).amountPaid(499.0)
                    .orderStatus(Order.OrderStatus.CONFIRMED)
                    .items(new ArrayList<>()).build();
            when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);

            VerifyPaymentRequest request = VerifyPaymentRequest.builder()
                    .razorpayOrderId(ORDER_ID).razorpayPaymentId(PAYMENT_ID)
                    .razorpaySignature(validSig)
                    .userId(10).amount(499.0)
                    .items(List.of(OrderItemRequest.builder()
                            .bookId(100).bookTitle("Test").price(499).quantity(1).build()))
                    .address(AddressRequest.builder().fullName("John").city("Delhi").build())
                    .build();

            // When
            Order result = razorpayService.verifyAndPlaceOrder(request);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getOrderId()).isEqualTo(1);
            verify(bookClient).decrementStock(100, 1);
            verify(notificationPublisher).publishSafe(eq(10), eq("PAYMENT_SUCCESS"), anyString());
            verify(notificationPublisher).publishSafe(eq(10), eq("ORDER_CONFIRMED"), anyString());
        }

        @Test
        void givenValidSignatureWithMysteryBox_whenVerifyAndPlaceOrder_thenDecrementEachBook() throws Exception {
            // Given
            String validSig = computeSignature(ORDER_ID, PAYMENT_ID);
            when(razorpayConfig.getKeySecret()).thenReturn(SECRET);
            when(bookClient.decrementStock(anyInt(), anyInt())).thenReturn(Map.of());

            Order savedOrder = Order.builder()
                    .orderId(2).userId(10).amountPaid(300.0)
                    .orderStatus(Order.OrderStatus.CONFIRMED)
                    .items(new ArrayList<>()).build();
            when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);

            VerifyPaymentRequest request = VerifyPaymentRequest.builder()
                    .razorpayOrderId(ORDER_ID).razorpayPaymentId(PAYMENT_ID)
                    .razorpaySignature(validSig)
                    .userId(10).amount(300.0)
                    .items(List.of(OrderItemRequest.builder()
                            .bookTitle("Mystery Box")
                            .price(300).quantity(1)
                            .itemType(ItemType.MYSTERY_BOX)
                            .boxBookIds(List.of(10, 20, 30)).build()))
                    .build();

            // When
            Order result = razorpayService.verifyAndPlaceOrder(request);

            // Then
            assertThat(result).isNotNull();
            verify(bookClient).decrementStock(10, 1);
            verify(bookClient).decrementStock(20, 1);
            verify(bookClient).decrementStock(30, 1);
        }

        @Test
        void givenNullAddress_whenVerifyAndPlaceOrder_thenAddressIsNull() throws Exception {
            // Given
            String validSig = computeSignature(ORDER_ID, PAYMENT_ID);
            when(razorpayConfig.getKeySecret()).thenReturn(SECRET);

            Order savedOrder = Order.builder()
                    .orderId(3).userId(10).items(new ArrayList<>()).build();
            when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);

            VerifyPaymentRequest request = VerifyPaymentRequest.builder()
                    .razorpayOrderId(ORDER_ID).razorpayPaymentId(PAYMENT_ID)
                    .razorpaySignature(validSig)
                    .userId(10).amount(100.0)
                    .items(null).address(null).build();

            // When
            Order result = razorpayService.verifyAndPlaceOrder(request);

            // Then
            assertThat(result).isNotNull();
            verify(bookClient, never()).decrementStock(anyInt(), anyInt());
        }

        @Test
        void givenNullSecret_whenVerifyAndPlaceOrder_thenThrowVerificationException() {
            // Given — null secret triggers PaymentFailedException inside verifySignature catch
            when(razorpayConfig.getKeySecret()).thenReturn(null);

            VerifyPaymentRequest request = VerifyPaymentRequest.builder()
                    .razorpayOrderId(ORDER_ID).razorpayPaymentId(PAYMENT_ID)
                    .razorpaySignature("some_sig")
                    .userId(10).amount(100.0).build();

            // When & Then — verifySignature returns false → throws verification exception
            assertThatThrownBy(() -> razorpayService.verifyAndPlaceOrder(request))
                    .isInstanceOf(OrderException.PaymentVerificationException.class);
        }

        @Test
        void givenBlankSecret_whenVerifyAndPlaceOrder_thenThrowVerificationException() {
            // Given — blank secret triggers PaymentFailedException inside verifySignature
            when(razorpayConfig.getKeySecret()).thenReturn("   ");

            VerifyPaymentRequest request = VerifyPaymentRequest.builder()
                    .razorpayOrderId(ORDER_ID).razorpayPaymentId(PAYMENT_ID)
                    .razorpaySignature("some_sig")
                    .userId(10).amount(100.0).build();

            // When & Then
            assertThatThrownBy(() -> razorpayService.verifyAndPlaceOrder(request))
                    .isInstanceOf(OrderException.PaymentVerificationException.class);
        }
    }
}
