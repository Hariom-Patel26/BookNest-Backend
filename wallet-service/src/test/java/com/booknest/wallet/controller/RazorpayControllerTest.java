package com.booknest.wallet.controller;

import com.booknest.wallet.config.RazorpayConfig;
import com.booknest.wallet.dto.request.RazorpayOrderRequest;
import com.booknest.wallet.dto.request.RazorpayVerifyRequest;
import com.booknest.wallet.entity.Wallet;
import com.booknest.wallet.service.WalletService;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.lang.reflect.Field;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RazorpayControllerTest {

    private RazorpayClient razorpayClient;
    private RazorpayConfig razorpayConfig;
    private WalletService walletService;
    private RazorpayController controller;
    private com.razorpay.OrderClient orderClient;

    @BeforeEach
    void setUp() throws Exception {
        razorpayClient = mock(RazorpayClient.class);
        razorpayConfig = mock(RazorpayConfig.class);
        walletService = mock(WalletService.class);
        orderClient = mock(com.razorpay.OrderClient.class);

        // RazorpayClient has a public field `orders`
        Field ordersField = RazorpayClient.class.getField("orders");
        ordersField.set(razorpayClient, orderClient);

        controller = new RazorpayController(razorpayClient, razorpayConfig, walletService);
    }

    @Test
    void createOrder_success() throws Exception {
        RazorpayOrderRequest req = new RazorpayOrderRequest();
        req.setAmount(100.0);

        when(walletService.getById(1)).thenReturn(new Wallet());
        when(razorpayConfig.getKeyId()).thenReturn("key_123");

        Order mockOrder = new Order(new JSONObject("{\"id\":\"order_123\",\"amount\":10000,\"currency\":\"INR\"}"));
        when(orderClient.create(any(JSONObject.class))).thenReturn(mockOrder);

        ResponseEntity<Map<String, Object>> response = controller.createOrder(1, req);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsEntry("orderId", "order_123");
        assertThat(response.getBody()).containsEntry("amount", 10000);
        assertThat(response.getBody()).containsEntry("currency", "INR");
        assertThat(response.getBody()).containsEntry("keyId", "key_123");
    }

    @Test
    void createOrder_razorpayException() throws Exception {
        RazorpayOrderRequest req = new RazorpayOrderRequest();
        req.setAmount(100.0);

        when(walletService.getById(1)).thenReturn(new Wallet());
        when(orderClient.create(any(JSONObject.class))).thenThrow(new RazorpayException("Error"));

        ResponseEntity<Map<String, Object>> response = controller.createOrder(1, req);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().get("message").toString()).contains("Failed to create payment order");
    }

    @Test
    void verifyPayment_success() throws Exception {
        RazorpayVerifyRequest req = new RazorpayVerifyRequest();
        req.setRazorpayOrderId("order_123");
        req.setRazorpayPaymentId("pay_123");
        req.setRazorpaySignature("sig_123");

        when(razorpayConfig.getKeySecret()).thenReturn("secret");

        Order mockOrder = new Order(new JSONObject("{\"id\":\"order_123\",\"amount\":10000,\"currency\":\"INR\"}"));
        when(orderClient.fetch("order_123")).thenReturn(mockOrder);

        Wallet mockWallet = new Wallet();
        mockWallet.setWalletId(1);
        mockWallet.setCurrentBalance(100.0);
        when(walletService.addMoney(anyInt(), anyDouble(), anyString())).thenReturn(mockWallet);

        try (MockedStatic<Utils> utils = Mockito.mockStatic(Utils.class)) {
            utils.when(() -> Utils.verifyPaymentSignature(any(JSONObject.class), anyString())).thenReturn(true);
            
            ResponseEntity<Object> response = controller.verifyPayment(1, req);
            
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        }
    }

    @Test
    void verifyPayment_invalidSignature() {
        RazorpayVerifyRequest req = new RazorpayVerifyRequest();
        req.setRazorpayOrderId("order_123");
        
        when(razorpayConfig.getKeySecret()).thenReturn("secret");

        try (MockedStatic<Utils> utils = Mockito.mockStatic(Utils.class)) {
            utils.when(() -> Utils.verifyPaymentSignature(any(JSONObject.class), anyString())).thenReturn(false);
            
            ResponseEntity<Object> response = controller.verifyPayment(1, req);
            
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        }
    }

    @Test
    void verifyPayment_razorpayException() throws Exception {
        RazorpayVerifyRequest req = new RazorpayVerifyRequest();
        req.setRazorpayOrderId("order_123");
        
        when(razorpayConfig.getKeySecret()).thenReturn("secret");

        try (MockedStatic<Utils> utils = Mockito.mockStatic(Utils.class)) {
            utils.when(() -> Utils.verifyPaymentSignature(any(JSONObject.class), anyString())).thenReturn(true);
            when(orderClient.fetch(anyString())).thenThrow(new RazorpayException("Fetch Error"));
            
            ResponseEntity<Object> response = controller.verifyPayment(1, req);
            
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}
