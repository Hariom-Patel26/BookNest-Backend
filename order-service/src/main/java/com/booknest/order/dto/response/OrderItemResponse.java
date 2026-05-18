package com.booknest.order.dto.response;

import com.booknest.order.entity.OrderItem;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderItemResponse {
    private int orderItemId;
    private int bookId;
    private String bookTitle;
    private double price;
    private int quantity;
    private double subtotal;

    public static OrderItemResponse from(OrderItem item) {
        return OrderItemResponse.builder()
            .orderItemId(item.getOrderItemId())
            .bookId(item.getBookId())
            .bookTitle(item.getBookTitle())
            .price(item.getPrice())
            .quantity(item.getQuantity())
            .subtotal(item.getPrice() * item.getQuantity())
            .build();
    }
}
