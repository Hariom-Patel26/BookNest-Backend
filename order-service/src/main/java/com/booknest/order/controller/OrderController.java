package com.booknest.order.controller;

import com.booknest.order.dto.request.PlaceOrderRequest;
import com.booknest.order.dto.request.StatusUpdateRequest;
import com.booknest.order.dto.response.AddressResponse;
import com.booknest.order.dto.response.OrderResponse;
import com.booknest.order.entity.Address;
import com.booknest.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private static final String MESSAGE_KEY = "message";

    private final OrderService orderService;

    // ─── Get all orders (admin) ───────────────────────────────────────────────
    @GetMapping
    public ResponseEntity<List<OrderResponse>> getAllOrders() {
        return ResponseEntity.ok(orderService.getAllOrders().stream()
            .map(OrderResponse::from).toList());
    }

    // ─── Get order by ID ──────────────────────────────────────────────────────
    @GetMapping("/{orderId}")
    public ResponseEntity<OrderResponse> getOrderById(@PathVariable int orderId) {
        return ResponseEntity.ok(OrderResponse.from(orderService.getOrderById(orderId)));
    }

    // ─── Get orders by user ───────────────────────────────────────────────────
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<OrderResponse>> getOrdersByUser(@PathVariable int userId) {
        return ResponseEntity.ok(orderService.getOrderByUserId(userId).stream()
            .map(OrderResponse::from).toList());
    }

    // ─── Place COD order ──────────────────────────────────────────────────────
    @PostMapping("/place")
    public ResponseEntity<OrderResponse> placeOrder(
            @Valid @RequestBody PlaceOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(OrderResponse.from(orderService.placeOrder(request)));
    }

    // ─── Place online (wallet) order ──────────────────────────────────────────
    @PostMapping("/online-payment")
    public ResponseEntity<OrderResponse> onlinePayment(
            @Valid @RequestBody PlaceOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(OrderResponse.from(orderService.onlinePayment(request)));
    }

    // ─── Update order status (admin) ──────────────────────────────────────────
    @PutMapping("/{orderId}/status")
    public ResponseEntity<Map<String,String>> changeStatus(
            @PathVariable int orderId,
            @Valid @RequestBody StatusUpdateRequest request) {
        orderService.changeStatus(request.getStatus(), orderId);
        return ResponseEntity.ok(Map.of(MESSAGE_KEY, "Order status updated to " + request.getStatus()));
    }

    // ─── Delete/Cancel order ──────────────────────────────────────────────────
    @DeleteMapping("/{orderId}")
    public ResponseEntity<Map<String,String>> deleteOrder(@PathVariable int orderId) {
        orderService.deleteOrder(orderId);
        return ResponseEntity.ok(Map.of(MESSAGE_KEY, "Order deleted"));
    }

    // ─── Address endpoints ─────────────────────────────────────────────────────
    @PostMapping("/address")
    public ResponseEntity<Map<String,String>> storeAddress(@RequestBody com.booknest.order.dto.request.CreateAddressRequest request) {
        Address address = Address.builder()
            .customerId(request.getCustomerId())
            .fullName(request.getFullName())
            .mobileNumber(request.getMobileNumber())
            .flatNumber(request.getFlatNumber())
            .city(request.getCity())
            .state(request.getState())
            .pincode(request.getPincode())
            .build();
        orderService.storeAddress(address);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(MESSAGE_KEY, "Address saved"));
    }

    @GetMapping("/address/customer/{customerId}")
    public ResponseEntity<List<AddressResponse>> getAddressByCustomer(@PathVariable int customerId) {
        return ResponseEntity.ok(orderService.getAddressByCustomerId(customerId).stream()
            .map(AddressResponse::from).toList());
    }

    @GetMapping("/address")
    public ResponseEntity<List<AddressResponse>> getAllAddresses() {
        return ResponseEntity.ok(orderService.getAllAddresses().stream()
            .map(AddressResponse::from).toList());
    }
}
