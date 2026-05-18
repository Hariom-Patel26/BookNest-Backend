package com.booknest.order.dto.response;

import com.booknest.order.entity.Order;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderResponse {
    private int orderId;
    private int userId;
    private LocalDate orderDate;
    private double amountPaid;
    private String modeOfPayment;
    private String orderStatus;
    private List<OrderItemResponse> items;
    private AddressResponse shippingAddress;

    public static OrderResponse from(Order o) {
        return OrderResponse.builder()
            .orderId(o.getOrderId())
            .userId(o.getUserId())
            .orderDate(o.getOrderDate())
            .amountPaid(o.getAmountPaid())
            .modeOfPayment(o.getModeOfPayment() != null ? o.getModeOfPayment().name() : null)
            .orderStatus(o.getOrderStatus().name())
            .items(o.getItems().stream().map(OrderItemResponse::from).toList())
            .shippingAddress(AddressResponse.from(o.getShippingAddress()))
            .build();
    }
}
