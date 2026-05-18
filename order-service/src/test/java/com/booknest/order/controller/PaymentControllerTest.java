package com.booknest.order.controller;

import com.booknest.order.dto.request.CreatePaymentOrderRequest;
import com.booknest.order.dto.request.VerifyPaymentRequest;
import com.booknest.order.dto.response.OrderResponse;
import com.booknest.order.dto.response.RazorpayOrderResponse;
import com.booknest.order.entity.Order;
import com.booknest.order.service.RazorpayService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PaymentControllerTest {

    private RazorpayService razorpayService;
    private PaymentController controller;

    @BeforeEach
    void setUp() {
        razorpayService = mock(RazorpayService.class);
        controller = new PaymentController(razorpayService);
    }

    @Test
    void create_success() {
        CreatePaymentOrderRequest req = new CreatePaymentOrderRequest();
        RazorpayOrderResponse res = RazorpayOrderResponse.builder().razorpayOrderId("123").build();
        when(razorpayService.createPaymentOrder(req)).thenReturn(res);

        ResponseEntity<RazorpayOrderResponse> response = controller.create(req);
        
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(res);
    }

    @Test
    void verify_success() {
        VerifyPaymentRequest req = new VerifyPaymentRequest();
        Order mockOrder = new Order();
        mockOrder.setOrderId(1);
        when(razorpayService.verifyAndPlaceOrder(req)).thenReturn(mockOrder);

        ResponseEntity<OrderResponse> response = controller.verify(req);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().getOrderId()).isEqualTo(1);
    }
}
