package com.booknest.order.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int orderId;

    @Column(nullable = false)
    private int userId;

    @Column(nullable = false)
    private LocalDate orderDate;

    private double amountPaid;

    @Enumerated(EnumType.STRING)
    private PaymentMode modeOfPayment;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private OrderStatus orderStatus = OrderStatus.PLACED;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Builder.Default
    private List<OrderItem> items = new ArrayList<>();

    @ManyToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "address_id")
    private Address shippingAddress;

    // ─── Razorpay payment tracking (nullable; only used when modeOfPayment = RAZORPAY) ──
    @Column(name = "razorpay_order_id", length = 64)
    private String razorpayOrderId;

    @Column(name = "razorpay_payment_id", length = 64)
    private String razorpayPaymentId;

    @Column(name = "razorpay_signature", length = 256)
    private String razorpaySignature;

    @Builder.Default
    private boolean isRefunded = false;

    @Builder.Default
    private boolean isStockRestored = false;

    public enum OrderStatus {
        PLACED, CONFIRMED, DISPATCHED, DELIVERED, CANCELLED
    }

    public enum PaymentMode {
        CASH_ON_DELIVERY, ONLINE_WALLET, RAZORPAY
    }
}
