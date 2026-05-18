package com.booknest.cart.dto.response;

import com.booknest.cart.entity.CartItem;
import com.booknest.cart.entity.ItemType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CartItemResponseDTO {
    private int itemId;
    private Integer bookId;          // Changed to Integer to support null (Mystery Box)
    private String bookTitle;
    private double price;
    private int quantity;
    private double subtotal;

    // --- Mystery Box fields ---
    private ItemType itemType;
    private List<Integer> boxBookIds;

    public static CartItemResponseDTO from(CartItem item) {
        return CartItemResponseDTO.builder()
            .itemId(item.getItemId())
            .bookId(item.getBookId())
            .bookTitle(item.getBookTitle())
            .price(item.getPrice())
            .quantity(item.getQuantity())
            .subtotal(item.getPrice() * item.getQuantity())
            .itemType(item.getItemType())
            .boxBookIds(item.getBoxBookIds())
            .build();
    }
}
