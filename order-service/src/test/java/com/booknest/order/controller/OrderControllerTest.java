package com.booknest.order.controller;

import com.booknest.order.dto.request.*;
import com.booknest.order.entity.Address;
import com.booknest.order.entity.Order;
import com.booknest.order.entity.OrderItem;
import com.booknest.order.exception.OrderException;
import com.booknest.order.service.OrderService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(OrderController.class)
@AutoConfigureMockMvc(addFilters = false) // CRITICAL: Security bypass
class OrderControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockBean private OrderService orderService;
    @Autowired private ObjectMapper objectMapper;

    private Order mockOrder;
    private Address mockAddress;

    @BeforeEach
    void setUp() {
        mockAddress = Address.builder()
                .addressId(1).customerId(10).fullName("John Doe")
                .mobileNumber("9999999999").flatNumber("A-101")
                .city("Delhi").state("Delhi").pincode(110001).build();

        OrderItem item = OrderItem.builder()
                .orderItemId(1).bookId(100).bookTitle("Clean Code")
                .price(499.0).quantity(2).build();

        mockOrder = Order.builder()
                .orderId(1).userId(10).orderDate(LocalDate.of(2026, 5, 7))
                .amountPaid(998.0).modeOfPayment(Order.PaymentMode.CASH_ON_DELIVERY)
                .orderStatus(Order.OrderStatus.PLACED)
                .shippingAddress(mockAddress)
                .items(new ArrayList<>(List.of(item)))
                .build();
        item.setOrder(mockOrder);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // GET /api/v1/orders — get all orders
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenOrdersExist_whenGetAllOrders_thenReturnOk() throws Exception {
        // Given
        when(orderService.getAllOrders()).thenReturn(List.of(mockOrder));

        // When & Then
        mockMvc.perform(get("/api/v1/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].orderId").value(1))
                .andExpect(jsonPath("$[0].userId").value(10));
    }

    @Test
    void givenNoOrders_whenGetAllOrders_thenReturnOkWithEmptyList() throws Exception {
        // Given
        when(orderService.getAllOrders()).thenReturn(List.of());

        // When & Then
        mockMvc.perform(get("/api/v1/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // GET /api/v1/orders/{orderId} — get by ID
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenExistingId_whenGetOrderById_thenReturnOk() throws Exception {
        // Given
        when(orderService.getOrderById(1)).thenReturn(mockOrder);

        // When & Then
        mockMvc.perform(get("/api/v1/orders/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(1))
                .andExpect(jsonPath("$.orderStatus").value("PLACED"));
    }

    @Test
    void givenNonExistingId_whenGetOrderById_thenReturn404() throws Exception {
        // Given
        when(orderService.getOrderById(99))
                .thenThrow(new OrderException.OrderNotFoundException("Order not found: 99"));

        // When & Then
        mockMvc.perform(get("/api/v1/orders/99"))
                .andExpect(status().isNotFound());
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // GET /api/v1/orders/user/{userId} — get by user
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenUserId_whenGetOrdersByUser_thenReturnOk() throws Exception {
        // Given
        when(orderService.getOrderByUserId(10)).thenReturn(List.of(mockOrder));

        // When & Then
        mockMvc.perform(get("/api/v1/orders/user/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value(10));
    }

    @Test
    void givenNoOrdersForUser_whenGetOrdersByUser_thenReturnOkWithEmptyList() throws Exception {
        // Given
        when(orderService.getOrderByUserId(99)).thenReturn(List.of());

        // When & Then
        mockMvc.perform(get("/api/v1/orders/user/99"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // POST /api/v1/orders/place — COD order
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenValidRequest_whenPlaceOrder_thenReturnCreated() throws Exception {
        // Given
        PlaceOrderRequest req = PlaceOrderRequest.builder()
                .userId(10).paymentMode("CASH_ON_DELIVERY").totalAmount(998.0)
                .items(List.of(OrderItemRequest.builder().bookId(100).bookTitle("C").price(499).quantity(2).build()))
                .build();
        when(orderService.placeOrder(any(PlaceOrderRequest.class))).thenReturn(mockOrder);

        // When & Then
        mockMvc.perform(post("/api/v1/orders/place")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").value(1));
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // POST /api/v1/orders/online-payment — wallet order
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenValidRequest_whenOnlinePayment_thenReturnCreated() throws Exception {
        // Given
        PlaceOrderRequest req = PlaceOrderRequest.builder()
                .userId(10).paymentMode("ONLINE_WALLET").totalAmount(998.0)
                .items(List.of(OrderItemRequest.builder().bookId(100).bookTitle("C").price(499).quantity(2).build()))
                .build();
        when(orderService.onlinePayment(any(PlaceOrderRequest.class))).thenReturn(mockOrder);

        // When & Then
        mockMvc.perform(post("/api/v1/orders/online-payment")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").value(1));
    }

    @Test
    void givenPaymentFails_whenOnlinePayment_thenReturn402() throws Exception {
        // Given
        PlaceOrderRequest req = PlaceOrderRequest.builder()
                .userId(10).paymentMode("ONLINE_WALLET").totalAmount(998.0)
                .items(List.of(OrderItemRequest.builder().bookId(100).bookTitle("C").price(499).quantity(2).build()))
                .build();
        when(orderService.onlinePayment(any(PlaceOrderRequest.class)))
                .thenThrow(new OrderException.PaymentFailedException("Wallet payment failed"));

        // When & Then
        mockMvc.perform(post("/api/v1/orders/online-payment")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isPaymentRequired());
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // PUT /api/v1/orders/{orderId}/status — update status
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenValidStatus_whenChangeStatus_thenReturnOk() throws Exception {
        // Given
        StatusUpdateRequest req = StatusUpdateRequest.builder().status("CONFIRMED").build();
        doNothing().when(orderService).changeStatus("CONFIRMED", 1);

        // When & Then
        mockMvc.perform(put("/api/v1/orders/1/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Order status updated to CONFIRMED"));
    }

    @Test
    void givenInvalidStatus_whenChangeStatus_thenReturn400() throws Exception {
        // Given
        StatusUpdateRequest req = StatusUpdateRequest.builder().status("INVALID").build();
        doThrow(new OrderException.InvalidStatusException("Invalid status: INVALID"))
                .when(orderService).changeStatus("INVALID", 1);

        // When & Then
        mockMvc.perform(put("/api/v1/orders/1/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void givenCancelledOrder_whenChangeStatus_thenReturn400() throws Exception {
        // Given
        StatusUpdateRequest req = StatusUpdateRequest.builder().status("CONFIRMED").build();
        doThrow(new OrderException.OrderCancellationException("Cannot change status of a cancelled order"))
                .when(orderService).changeStatus("CONFIRMED", 1);

        // When & Then
        mockMvc.perform(put("/api/v1/orders/1/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // DELETE /api/v1/orders/{orderId} — delete order
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenExistingId_whenDeleteOrder_thenReturnOk() throws Exception {
        // Given
        doNothing().when(orderService).deleteOrder(1);

        // When & Then
        mockMvc.perform(delete("/api/v1/orders/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Order deleted"));
    }

    @Test
    void givenNonExistingId_whenDeleteOrder_thenReturn404() throws Exception {
        // Given
        doThrow(new OrderException.OrderNotFoundException("Order not found: 99"))
                .when(orderService).deleteOrder(99);

        // When & Then
        mockMvc.perform(delete("/api/v1/orders/99"))
                .andExpect(status().isNotFound());
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // POST /api/v1/orders/address — store address
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenValidAddress_whenStoreAddress_thenReturnCreated() throws Exception {
        // Given
        CreateAddressRequest req = CreateAddressRequest.builder()
                .customerId(10).fullName("John").mobileNumber("999")
                .flatNumber("A-1").city("Delhi").state("Delhi").pincode(110001).build();
        doNothing().when(orderService).storeAddress(any(Address.class));

        // When & Then
        mockMvc.perform(post("/api/v1/orders/address")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("Address saved"));
    }

    @Test
    void givenCustomerId_whenGetAddresses_thenReturnOk() throws Exception {
        // Given
        when(orderService.getAddressByCustomerId(10)).thenReturn(List.of(mockAddress));

        // When & Then
        mockMvc.perform(get("/api/v1/orders/address/customer/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].fullName").value("John Doe"));
    }

    @Test
    void givenNoAddresses_whenGetByCustomer_thenReturnOkWithEmptyList() throws Exception {
        // Given
        when(orderService.getAddressByCustomerId(99)).thenReturn(List.of());

        // When & Then
        mockMvc.perform(get("/api/v1/orders/address/customer/99"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // GET /api/v1/orders/address — get all addresses
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void whenGetAllAddresses_thenReturnOk() throws Exception {
        // Given
        when(orderService.getAllAddresses()).thenReturn(List.of(mockAddress));

        // When & Then
        mockMvc.perform(get("/api/v1/orders/address"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].city").value("Delhi"));
    }

    @Test
    void givenNoAddresses_whenGetAll_thenReturnOkWithEmptyList() throws Exception {
        // Given
        when(orderService.getAllAddresses()).thenReturn(List.of());

        // When & Then
        mockMvc.perform(get("/api/v1/orders/address"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }
}
